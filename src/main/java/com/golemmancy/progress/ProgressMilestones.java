package com.golemmancy.progress;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import com.golemmancy.Golemmancy;
import com.golemmancy.data.SyncedJsonData;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Pontos de progresso da aba "Progresso" do Livro (decidido em 31/12/2026): objetivos agrupados por era, que se
 * marcam sozinhos quando acontecem e mostram o próximo passo. Não dão recompensa; servem para guiar.
 *
 * <p>Lidos de {@code data/<mod>/golemmancy_progress/<objetivo>.json} (editáveis por datapack): era, coluna,
 * pré-requisitos, ícone e <b>gatilhos</b> — {@code golem:<entidade>}, {@code structure:<controlador>},
 * {@code part:<item>}, {@code research} (primeira pesquisa) ou {@code mother_defeated}. Qualquer gatilho da lista marca
 * o objetivo (ex.: os 3 Carregadores contam como um).
 */
public final class ProgressMilestones {
    public static final String FOLDER = "golemmancy_progress";

    public record Milestone(String id, int era, int col, List<String> prereqs, Item icon, List<String> triggers) {
        public Component title() {
            return Component.translatable("golemmancy.progress." + id);
        }

        public Component hint() {
            return Component.translatable("golemmancy.progress." + id + ".hint");
        }

        public ItemStack iconStack() {
            return new ItemStack(icon);
        }

        /** O gatilho principal (para achar a pesquisa que trava o objetivo). */
        public String trigger() {
            return triggers.isEmpty() ? "" : triggers.getFirst();
        }

        public boolean isAvailable(Set<String> done) {
            for (String p : prereqs) if (!done.contains(p)) return false;
            return true;
        }
    }

    private static volatile List<Milestone> ALL = List.of();
    private static volatile Map<String, List<Milestone>> BY_TRIGGER = Map.of();
    /** Quantas eras (linhas da aba) há. Nomes em {@code golemmancy.progress.era.<n>}. */
    public static volatile int ERAS = 0;

    private ProgressMilestones() {}

    public static void registerData() {
        SyncedJsonData.register(FOLDER, ProgressMilestones::load);
    }

    private static void load(Map<ResourceLocation, JsonObject> files) {
        record Ordered(int order, Milestone m) {}
        List<Ordered> list = new ArrayList<>();
        files.forEach((id, json) -> {
            try {
                list.add(new Ordered(GsonHelper.getAsInt(json, "order", 1000), parse(id.getPath(), json)));
            } catch (Exception e) {
                Golemmancy.LOGGER.error("Objetivo de progresso {} com erro: {}", id, e.getMessage());
            }
        });
        list.sort(Comparator.comparingInt(Ordered::order).thenComparing(o -> o.m().id()));
        List<Milestone> all = new ArrayList<>();
        Map<String, List<Milestone>> byTrigger = new LinkedHashMap<>();
        int eras = 0;
        for (Ordered o : list) {
            all.add(o.m());
            eras = Math.max(eras, o.m().era() + 1);
            for (String t : o.m().triggers()) byTrigger.computeIfAbsent(t, k -> new ArrayList<>()).add(o.m());
        }
        ALL = List.copyOf(all);
        BY_TRIGGER = byTrigger;
        ERAS = eras;
    }

    /** Lê um objetivo de um arquivo; erro = arquivo inválido. */
    public static Milestone parse(String id, JsonObject json) {
        List<String> prereqs = new ArrayList<>();
        for (JsonElement e : GsonHelper.getAsJsonArray(json, "prereqs", new JsonArray())) prereqs.add(e.getAsString());
        List<String> triggers = new ArrayList<>();
        for (JsonElement e : GsonHelper.getAsJsonArray(json, "triggers", new JsonArray())) triggers.add(e.getAsString());
        if (triggers.isEmpty()) throw new IllegalArgumentException("sem gatilhos");
        ResourceLocation iconId = ResourceLocation.parse(GsonHelper.getAsString(json, "icon", "minecraft:book"));
        if (!BuiltInRegistries.ITEM.containsKey(iconId)) throw new IllegalArgumentException("ícone desconhecido: " + iconId);
        return new Milestone(id, GsonHelper.getAsInt(json, "era", 0), GsonHelper.getAsInt(json, "col", 0),
                List.copyOf(prereqs), BuiltInRegistries.ITEM.get(iconId), List.copyOf(triggers));
    }

    public static List<Milestone> all() {
        return ALL;
    }

    public static List<Milestone> byTrigger(String trigger) {
        return BY_TRIGGER.getOrDefault(trigger, List.of());
    }

    @Nullable
    public static Milestone byId(String id) {
        for (Milestone m : ALL) if (m.id().equals(id)) return m;
        return null;
    }

    /** Gatilho de uma estrutura montada: o nome do controlador (as variantes são listadas nos dados). */
    public static String structureTrigger(String controllerPath) {
        return "structure:" + controllerPath;
    }
}
