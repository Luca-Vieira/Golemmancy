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

    /** Controlador (caminho do bloco) → pesquisa exigida. */
    private static final Map<String, String> STRUCTURES = new LinkedHashMap<>();
    /** Golem (caminho da entidade) → pesquisa exigida para despertar ou soltar o golem montado. */
    private static final Map<String, String> GOLEMS = new LinkedHashMap<>();

    static {
        // Era 4 — Corrente (cobre)
        GOLEMS.put("copper_golem", "workshop_foundations");
        STRUCTURES.put("juicer", "fluid_dynamics");
        STRUCTURES.put("water_pump", "fluid_dynamics");
        STRUCTURES.put("juice_pump", "fluid_dynamics");
        STRUCTURES.put("lava_pump", "fluid_dynamics");
        STRUCTURES.put("decanter", "juice_alchemy");
        STRUCTURES.put("electrifier", "industrial_automation");
        // Era 5 — Profundezas (pedra)
        GOLEMS.put("stone_golem", "fluid_dynamics");
        STRUCTURES.put("basic_miner", "quarry_basics");
        STRUCTURES.put("medium_miner", "deep_veins");
        STRUCTURES.put("aquatic_farm", "botanical_growth");
        STRUCTURES.put("distant_transport", "heavy_haul");
        // Era 6 — Indústria (ferro)
        GOLEMS.put("iron_golem", "deep_veins");
        STRUCTURES.put("advanced_miner", "obsidian_drilling");
        STRUCTURES.put("mob_trap", "iron_forge");
        STRUCTURES.put("dimensional_portal", "neural_command");
        // Fim
        STRUCTURES.put("mother_assembler", "mother_blueprint");
    }

    private ResearchLocks() {}

    /** Só para carregar a classe cedo (registra a regra de jogo na inicialização do mod). */
    public static void init() {
        Golemmancy.LOGGER.debug("{} travas de pesquisa", STRUCTURES.size() + GOLEMS.size());
    }

    @Nullable
    public static String forStructure(Block controller) {
        return STRUCTURES.get(BuiltInRegistries.BLOCK.getKey(controller).getPath());
    }

    @Nullable
    public static String forGolem(EntityType<?> type) {
        return GOLEMS.get(BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath());
    }

    /** Pesquisa exigida por um gatilho da aba Progresso ({@code structure:<x>} ou {@code golem:<x>}). */
    @Nullable
    public static String forTrigger(String trigger) {
        if (trigger.startsWith("golem:")) return GOLEMS.get(trigger.substring(6));
        if (trigger.equals("structure:fluid_pump")) return STRUCTURES.get("water_pump");
        if (trigger.startsWith("structure:")) return STRUCTURES.get(trigger.substring(10));
        return null;
    }

    /** O que cada pesquisa libera (para o Livro e o JEI): nomes de blocos e entidades. */
    public static Map<String, String> structures() {
        return java.util.Collections.unmodifiableMap(STRUCTURES);
    }

    public static Map<String, String> golems() {
        return java.util.Collections.unmodifiableMap(GOLEMS);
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
