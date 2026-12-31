package com.golemmancy.research;

import java.util.LinkedHashMap;
import java.util.Map;

import javax.annotation.Nullable;

import com.golemmancy.Golemmancy;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * Travas de pesquisa (decidido em 31/12/2026, "Travar o avançado"): as eras 1–3 ficam livres; da era 4 em diante,
 * cada estrutura e cada golem pede uma pesquisa do ramo certo. A ordem evita becos sem saída: a argila pesquisa o
 * que libera o cobre, o cobre o que libera a pedra, a pedra o que libera o ferro.
 *
 * <p>Estruturas já montadas antes da trava continuam funcionando; a trava só vale para montar de novo.
 * A regra de jogo {@code golemmancyResearchLocks} desliga tudo (os testes automáticos rodam sem travas).
 */
public final class ResearchLocks {
    public static final GameRules.Key<GameRules.BooleanValue> RULE =
            GameRules.register("golemmancyResearchLocks", GameRules.Category.MISC, GameRules.BooleanValue.create(true));

    /** Controlador da estrutura (id completo) → pesquisa exigida. Vem do campo {@code unlocks} dos projetos. */
    private static volatile Map<String, String> STRUCTURES = Map.of();
    /** Golem (id completo) → pesquisa exigida. */
    private static volatile Map<String, String> GOLEMS = Map.of();
    /** Recurso (ex.: {@code charger_rf}) → pesquisa exigida. */
    private static volatile Map<String, String> FEATURES = Map.of();

    /** Refaz as travas a partir dos projetos de pesquisa (dados). */
    static void rebuild(java.util.List<ResearchNodes.Node> nodes) {
        Map<String, String> structures = new LinkedHashMap<>();
        Map<String, String> golems = new LinkedHashMap<>();
        Map<String, String> features = new LinkedHashMap<>();
        for (ResearchNodes.Node n : nodes) {
            for (var id : n.unlockStructures()) structures.putIfAbsent(id.toString(), n.id());
            for (var id : n.unlockGolems()) golems.putIfAbsent(id.toString(), n.id());
            for (String f : n.unlockFeatures()) features.putIfAbsent(f, n.id());
        }
        FEATURES = java.util.Collections.unmodifiableMap(features);
        STRUCTURES = java.util.Collections.unmodifiableMap(structures);
        GOLEMS = java.util.Collections.unmodifiableMap(golems);
    }

    /** Só para carregar a classe cedo (registra a regra de jogo na inicialização do mod). */
    public static void init() {
        Golemmancy.LOGGER.debug("{} travas de pesquisa", STRUCTURES.size() + GOLEMS.size());
    }

    @Nullable
    public static String forStructure(Block controller) {
        return STRUCTURES.get(BuiltInRegistries.BLOCK.getKey(controller).toString());
    }

    @Nullable
    public static String forGolem(EntityType<?> type) {
        return GOLEMS.get(BuiltInRegistries.ENTITY_TYPE.getKey(type).toString());
    }

    /** Pesquisa que libera um recurso (ex.: {@code charger_rf}); {@code null} = livre. */
    @Nullable
    public static String forFeature(String feature) {
        return FEATURES.get(feature);
    }

    public static Map<String, String> features() {
        return FEATURES;
    }

    /** Pesquisa exigida por um gatilho da aba Progresso ({@code structure:<x>} ou {@code golem:<x>}). */
    @Nullable
    public static String forTrigger(String trigger) {
        if (trigger.startsWith("golem:")) return GOLEMS.get(full(trigger.substring(6)));
        if (trigger.equals("structure:fluid_pump")) return STRUCTURES.get(full("water_pump"));
        if (trigger.startsWith("structure:")) return STRUCTURES.get(full(trigger.substring(10)));
        return null;
    }

    private static String full(String id) {
        return id.contains(":") ? id : Golemmancy.MODID + ":" + id;
    }

    /** O que cada pesquisa libera (para o Livro e o JEI): ids completos de blocos e entidades. */
    public static Map<String, String> structures() {
        return STRUCTURES;
    }

    public static Map<String, String> golems() {
        return GOLEMS;
    }

    /** A pesquisa já foi feita (ou não há trava)? No cliente usa a lista sincronizada. */
    public static boolean isUnlocked(Level level, @Nullable String research) {
        if (research == null) return true;
        if (level.isClientSide) return ResearchSavedData.getClientCompleted().contains(research);
        if (!level.getGameRules().getBoolean(RULE)) return true;
        return ResearchSavedData.get((ServerLevel) level).isCompleted(research);
    }

    /** Mensagem de "precisa pesquisar", com o nome da pesquisa. */
    public static Component lockedMessage(String research) {
        ResearchNodes.Node node = ResearchNodes.byId(research);
        Component name = node != null ? node.title() : Component.literal(research);
        return Component.translatable("golemmancy.message.research_locked", name);
    }
}
