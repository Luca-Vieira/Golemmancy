package com.golemmancy.structure.station;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import net.minecraft.network.chat.Component;

/**
 * Especificação de cada estrutura multibloco restante do plano (§8.3, §8.7 e §9.1/D103).
 *
 * <p>Permite montar, testar a silhueta, o auto-build, os portos, o operador e o JEI de todas as
 * estruturas desde já. Quando a lógica específica de uma máquina entrar numa etapa futura, basta
 * trocar a classe de bloco/entidade mantendo o mesmo ID, forma JSON, receita e traduções.
 */
public enum StationSpec {
    // ---- Bombas (3)
    JUICE_PUMP("juice_pump", true, "op.wrench", "summary.juice_pump", "tip.juice_pump"),
    WATER_PUMP("water_pump", true, "op.any", "summary.water_pump", "tip.water_pump"),
    LAVA_PUMP("lava_pump", true, "op.any", "summary.lava_pump", "tip.lava_pump"),

    // ---- Mineradoras (3)
    BASIC_MINER("basic_miner", true, "op.pickaxe", "summary.basic_miner", "tip.basic_miner"),
    MEDIUM_MINER("medium_miner", true, "op.pickaxe", "summary.medium_miner", "tip.medium_miner"),
    ADVANCED_MINER("advanced_miner", true, "op.pickaxe", "summary.advanced_miner", "tip.advanced_miner"),

    // ---- Produção e Processamento (7)
    AQUATIC_FARM("aquatic_farm", true, "op.any", "summary.aquatic_farm", "tip.aquatic_farm"),
    JUICER("juicer", true, "op.any", "summary.juicer", "tip.juicer"),
    DECANTER("decanter", true, "op.any", "summary.decanter", "tip.decanter"),
    ELECTRIFIER("electrifier", true, "op.any", "summary.electrifier", "tip.electrifier"),
    WOOD_PROCESSOR("wood_processor", true, "op.any", "summary.wood_processor", "tip.wood_processor"),
    MOB_TRAP("mob_trap", true, "op.any", "summary.mob_trap", "tip.mob_trap"),
    BRAIN_CULTIVATOR("brain_cultivator", true, "op.any", "summary.brain_cultivator", "tip.brain_cultivator"),

    // ---- Avançadas e Fim de Jogo (3)
    DIMENSIONAL_PORTAL("dimensional_portal", true, "op.fighter", "summary.dimensional_portal", "tip.dimensional_portal"),
    DISTANT_TRANSPORT("distant_transport", true, "op.any", "summary.distant_transport", "tip.distant_transport"),
    MOTHER_ASSEMBLER("mother_assembler", true, "op.any", "summary.mother_assembler", "tip.mother_assembler"),

    // ---- Estoques Multibloco (6 — 2 tamanhos × 3 tipos)
    SMALL_ITEM_STOCK("small_item_stock", false, "op.none", "summary.small_item_stock", "tip.small_item_stock"),
    LARGE_ITEM_STOCK("large_item_stock", false, "op.none", "summary.large_item_stock", "tip.large_item_stock"),
    SMALL_FLUID_STOCK("small_fluid_stock", false, "op.none", "summary.small_fluid_stock", "tip.small_fluid_stock"),
    LARGE_FLUID_STOCK("large_fluid_stock", false, "op.none", "summary.large_fluid_stock", "tip.large_fluid_stock"),
    SMALL_ENERGY_STOCK("small_energy_stock", false, "op.none", "summary.small_energy_stock", "tip.small_energy_stock"),
    LARGE_ENERGY_STOCK("large_energy_stock", false, "op.none", "summary.large_energy_stock", "tip.large_energy_stock"),

    // ---- Upgrades Multibloco 2×2 (2 — D103)
    CRANK_UPGRADE("crank_upgrade", true, "op.ground", "summary.crank_upgrade", "tip.crank_upgrade"),
    NETHER_UPGRADE("nether_upgrade", false, "op.none", "summary.nether_upgrade", "tip.nether_upgrade");

    private static final Map<String, StationSpec> BY_ID = Arrays.stream(values())
            .collect(Collectors.toMap(StationSpec::id, Function.identity()));

    private final String id;
    private final boolean needsOperator;
    private final String operatorRuleKey;
    private final String summaryKey;
    private final String jeiTipKey;

    StationSpec(String id, boolean needsOperator, String operatorRuleSuffix, String summarySuffix, String jeiTipSuffix) {
        this.id = id;
        this.needsOperator = needsOperator;
        this.operatorRuleKey = "golemmancy.jei.multiblock." + operatorRuleSuffix;
        this.summaryKey = "golemmancy.station." + summarySuffix;
        this.jeiTipKey = "golemmancy.jei.multiblock." + jeiTipSuffix;
    }

    public String id() {
        return id;
    }

    public boolean needsOperator() {
        return needsOperator;
    }

    public boolean isUpgradeMultiblock() {
        return this == CRANK_UPGRADE || this == NETHER_UPGRADE;
    }

    public Component operatorRuleLabel() {
        return Component.translatable(operatorRuleKey);
    }

    public Component summaryLabel() {
        return Component.translatable(summaryKey);
    }

    public Component jeiTipLabel() {
        return Component.translatable(jeiTipKey);
    }

    public static StationSpec byId(String id) {
        return BY_ID.getOrDefault(id, JUICE_PUMP);
    }

    public static StationSpec byOrdinal(int ordinal) {
        StationSpec[] all = values();
        return ordinal >= 0 && ordinal < all.length ? all[ordinal] : JUICE_PUMP;
    }
}
