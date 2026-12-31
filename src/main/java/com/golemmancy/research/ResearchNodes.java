package com.golemmancy.research;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import com.golemmancy.Golemmancy;
import com.golemmancy.data.SyncedJsonData;
import com.golemmancy.entity.BaseGolem;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Árvore de pesquisa (§11.1), toda lida de arquivos de dados (editáveis por datapack):
 * <ul>
 *   <li>ramos: {@code data/<mod>/golemmancy_research_branch/<ramo>.json} (cor, ordem, golem pesquisador);</li>
 *   <li>projetos: {@code data/<mod>/golemmancy_research/<projeto>.json} (ramo, posição, pré-requisitos, amostras,
 *       tempo, suco, bônus e o que libera).</li>
 * </ul>
 * O servidor manda os arquivos ao cliente (Livro e Bancada mostram a mesma árvore).
 */
public final class ResearchNodes {
    public static final String BRANCH_FOLDER = "golemmancy_research_branch";
    public static final String NODE_FOLDER = "golemmancy_research";

    /** Um ramo: linha da árvore, cor e o golem que pesquisa os projetos dele. */
    public record Branch(String id, int order, int color, ResourceLocation researcher) {
        public Component label() {
            return Component.translatable("golemmancy.research.branch." + id);
        }

        public Component bonusLabel() {
            return Component.translatable("golemmancy.research.branch." + id + ".bonus");
        }

        public boolean matchesGolem(BaseGolem golem) {
            return BuiltInRegistries.ENTITY_TYPE.getKey(golem.getType()).equals(researcher);
        }
    }

    public record Sample(Item item, int count) {
        public ItemStack asStack() {
            return new ItemStack(item, count);
        }
    }

    /**
     * Um projeto. {@code juiceMb} é o suco pedido (0 = nenhum): entra no tanque da Bancada por golem com tanque
     * ou por balde na mão do jogador. {@code bonus} é o bônus passivo ao concluir (pode ser nenhum).
     */
    public record Node(String id, String branchId, int col, int row, List<String> prereqs, List<Sample> samples,
                       int workTicks, int juiceMb, ResearchSavedData.Bonuses bonus,
                       List<ResourceLocation> unlockStructures, List<ResourceLocation> unlockGolems,
                       List<String> unlockFeatures, boolean minigame) {
        public Branch branch() {
            Branch b = BRANCHES_BY_ID.get(branchId);
            return b != null ? b : new Branch(branchId, 99, 0x808080, ResourceLocation.withDefaultNamespace("air"));
        }

        public Component title() {
            return Component.translatable("golemmancy.research." + id);
        }

        public Component desc() {
            return Component.translatable("golemmancy.research." + id + ".desc");
        }

        /** Projetos com bônus passivo; os outros só liberam receitas ou estruturas. */
        public boolean givesBonus() {
            return !bonus.equals(ResearchSavedData.Bonuses.NONE);
        }

        public boolean isUnlockedBy(Set<String> completed) {
            for (String p : prereqs) {
                if (!completed.contains(p)) return false;
            }
            return true;
        }
    }

    private static volatile List<Branch> BRANCHES = List.of();
    private static volatile Map<String, Branch> BRANCHES_BY_ID = Map.of();
    private static volatile List<Node> ALL = List.of();
    private static volatile Map<String, Node> BY_ID = Map.of();

    private ResearchNodes() {}

    /** Registra as pastas de dados (ramos antes dos projetos). */
    public static void registerData() {
        SyncedJsonData.register(BRANCH_FOLDER, ResearchNodes::loadBranches);
        SyncedJsonData.register(NODE_FOLDER, ResearchNodes::loadNodes);
    }

    private static void loadBranches(Map<ResourceLocation, JsonObject> files) {
        List<Branch> list = new ArrayList<>();
        files.forEach((id, json) -> {
            try {
                String color = GsonHelper.getAsString(json, "color", "#808080");
                list.add(new Branch(id.getPath(), GsonHelper.getAsInt(json, "order", 99),
                        Integer.parseInt(color.replace("#", ""), 16),
                        ResourceLocation.parse(GsonHelper.getAsString(json, "researcher"))));
            } catch (Exception e) {
                Golemmancy.LOGGER.error("Ramo de pesquisa {} com erro: {}", id, e.getMessage());
            }
        });
        list.sort(Comparator.comparingInt(Branch::order).thenComparing(Branch::id));
        Map<String, Branch> map = new LinkedHashMap<>();
        for (Branch b : list) map.put(b.id(), b);
        BRANCHES = List.copyOf(list);
        BRANCHES_BY_ID = Collections.unmodifiableMap(map);
    }

    private static void loadNodes(Map<ResourceLocation, JsonObject> files) {
        record Ordered(int order, Node node) {}
        List<Ordered> list = new ArrayList<>();
        files.forEach((id, json) -> {
            try {
                list.add(new Ordered(GsonHelper.getAsInt(json, "order", 1000), parseNode(id.getPath(), json)));
            } catch (Exception e) {
                Golemmancy.LOGGER.error("Projeto de pesquisa {} com erro: {}", id, e.getMessage());
            }
        });
        // A ordem importa: a Bancada guarda o número do projeto escolhido.
        list.sort(Comparator.comparingInt(Ordered::order).thenComparing(o -> o.node().id()));
        List<Node> nodes = new ArrayList<>();
        Map<String, Node> map = new LinkedHashMap<>();
        for (Ordered o : list) {
            nodes.add(o.node());
            map.put(o.node().id(), o.node());
        }
        ALL = List.copyOf(nodes);
        BY_ID = Collections.unmodifiableMap(map);
        ResearchLocks.rebuild(ALL);
        Golemmancy.LOGGER.info("{} projetos de pesquisa em {} ramos.", ALL.size(), BRANCHES.size());
    }

    /** Lê um projeto de um arquivo; erro = arquivo inválido (o editor de dev usa para conferir antes de gravar). */
    public static Node parseNode(String id, JsonObject json) {
        List<String> prereqs = new ArrayList<>();
        for (JsonElement e : GsonHelper.getAsJsonArray(json, "prereqs", new JsonArray())) prereqs.add(e.getAsString());
        List<Sample> samples = new ArrayList<>();
        for (JsonElement e : GsonHelper.getAsJsonArray(json, "samples", new JsonArray())) {
            JsonObject o = e.getAsJsonObject();
            ResourceLocation item = ResourceLocation.parse(GsonHelper.getAsString(o, "item"));
            Item it = BuiltInRegistries.ITEM.get(item);
            if (it == Items.AIR) throw new IllegalArgumentException("item desconhecido: " + item);
            samples.add(new Sample(it, GsonHelper.getAsInt(o, "count", 1)));
        }
        ResearchSavedData.Bonuses bonus = ResearchSavedData.Bonuses.NONE;
        if (json.has("bonus")) {
            JsonObject b = GsonHelper.getAsJsonObject(json, "bonus");
            bonus = new ResearchSavedData.Bonuses(
                    GsonHelper.getAsFloat(b, "station_speed", 0F), GsonHelper.getAsFloat(b, "fluid_speed", 0F),
                    GsonHelper.getAsFloat(b, "mining_speed", 0F), GsonHelper.getAsInt(b, "carry", 0),
                    GsonHelper.getAsFloat(b, "combat_damage", 0F));
        }
        List<ResourceLocation> structures = new ArrayList<>();
        List<ResourceLocation> golems = new ArrayList<>();
        List<String> features = new ArrayList<>();
        if (json.has("unlocks")) {
            JsonObject u = GsonHelper.getAsJsonObject(json, "unlocks");
            for (JsonElement e : GsonHelper.getAsJsonArray(u, "structures", new JsonArray())) structures.add(ResourceLocation.parse(e.getAsString()));
            for (JsonElement e : GsonHelper.getAsJsonArray(u, "golems", new JsonArray())) golems.add(ResourceLocation.parse(e.getAsString()));
            for (JsonElement e : GsonHelper.getAsJsonArray(u, "features", new JsonArray())) features.add(e.getAsString());
        }
        return new Node(id, GsonHelper.getAsString(json, "branch"), GsonHelper.getAsInt(json, "col", 0),
                GsonHelper.getAsInt(json, "row", 0), List.copyOf(prereqs), List.copyOf(samples),
                GsonHelper.getAsInt(json, "work_ticks", 120), GsonHelper.getAsInt(json, "juice_mb", 0), bonus,
                List.copyOf(structures), List.copyOf(golems), List.copyOf(features), readFlag(json, "minigame"));
    }

    /** {@code true}/{@code false} ou 1/0 (o editor de dev grava números). */
    private static boolean readFlag(JsonObject json, String key) {
        if (!json.has(key) || !json.get(key).isJsonPrimitive()) return false;
        var p = json.getAsJsonPrimitive(key);
        if (p.isBoolean()) return p.getAsBoolean();
        if (p.isNumber()) return p.getAsInt() != 0;
        String s = p.getAsString().trim();
        return s.equalsIgnoreCase("true") || s.equals("1");
    }

    public static List<Branch> branches() {
        return BRANCHES;
    }

    @Nullable
    public static Branch branch(String id) {
        return BRANCHES_BY_ID.get(id);
    }

    public static List<Node> all() {
        return ALL;
    }

    @Nullable
    public static Node byId(@Nullable String id) {
        return id == null ? null : BY_ID.get(id);
    }

    public static int indexOf(@Nullable String id) {
        if (id == null) return -1;
        List<Node> all = ALL;
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).id().equals(id)) return i;
        }
        return -1;
    }

    @Nullable
    public static Node byIndex(int index) {
        List<Node> all = ALL;
        return index >= 0 && index < all.size() ? all.get(index) : null;
    }
}
