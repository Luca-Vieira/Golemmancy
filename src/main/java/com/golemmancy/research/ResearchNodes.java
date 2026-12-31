package com.golemmancy.research;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.entity.ClayGolem;
import com.golemmancy.entity.CopperGolem;
import com.golemmancy.entity.IronGolem;
import com.golemmancy.entity.StoneGolem;
import com.golemmancy.entity.WoodGolem;
import com.golemmancy.entity.WoolGolem;
import com.golemmancy.registry.ModBlocks;
import com.golemmancy.registry.ModItems;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Árvore de pesquisa expandida do Golemmancy (§11.1): 24 tecnologias em 6 ramos (4 níveis por ramo).
 * Cada ramo é pesquisado por um material de golem especialista equipado com Pena e Tinteiro e concede
 * bônus passivos reais na fábrica ao concluir cada projeto.
 */
public final class ResearchNodes {
    public enum Branch {
        FARMING("farming", 0x3E8E22),
        PRODUCTION("production", 0xA86430),
        FLUIDS("fluids", 0x2A78A8),
        MINING("mining", 0x5A626A),
        LOGISTICS("logistics", 0x7A42A8),
        COMBAT("combat", 0x8A2E2E);

        private final String id;
        private final int color;

        Branch(String id, int color) {
            this.id = id;
            this.color = color;
        }

        public String id() {
            return id;
        }

        public int color() {
            return color;
        }

        public Component label() {
            return Component.translatable("golemmancy.research.branch." + id);
        }

        public Component bonusLabel() {
            return Component.translatable("golemmancy.research.branch." + id + ".bonus");
        }

        public boolean matchesGolem(BaseGolem golem) {
            return switch (this) {
                case FARMING -> golem instanceof WoodGolem;
                case PRODUCTION -> golem instanceof ClayGolem;
                case FLUIDS -> golem instanceof CopperGolem;
                case MINING -> golem instanceof StoneGolem;
                case LOGISTICS -> golem instanceof WoolGolem;
                case COMBAT -> golem instanceof IronGolem;
            };
        }
    }

    public record Sample(Item item, int count) {
        public ItemStack asStack() {
            return new ItemStack(item, count);
        }
    }

    /**
     * Um projeto. {@code juiceMb} é o suco pedido (0 = nenhum): entra no tanque da Bancada por golem com tanque
     * ou por balde na mão do jogador.
     */
    public record Node(String id, Branch branch, int col, int row, List<String> prereqs,
                       List<Sample> samples, int workTicks, int juiceMb) {
        public Node(String id, Branch branch, int col, int row, List<String> prereqs, List<Sample> samples, int workTicks) {
            this(id, branch, col, row, prereqs, samples, workTicks, 0);
        }

        public Component title() {
            return Component.translatable("golemmancy.research." + id);
        }

        public Component desc() {
            return Component.translatable("golemmancy.research." + id + ".desc");
        }

        /**
         * Os 4 primeiros projetos de cada ramo dão bônus passivo; os de receita (colunas 4 e 5) só liberam
         * receitas da Mesa Avançada, para os tetos de bônus continuarem os mesmos.
         */
        public boolean givesBonus() {
            return col < RECIPE_COL;
        }

        public boolean isUnlockedBy(Set<String> completed) {
            for (String p : prereqs) {
                if (!completed.contains(p)) return false;
            }
            return true;
        }
    }

    /** Primeira coluna dos projetos que liberam receitas. */
    public static final int RECIPE_COL = 4;

    private static List<Node> ALL;
    private static Map<String, Node> BY_ID;

    private ResearchNodes() {}

    /** Inicializa sob demanda (após ModItems/ModBlocks registrados). */
    private static void ensureInit() {
        if (ALL != null) return;
        List<Node> list = List.of(
                // 0. Ramo Plantações (Madeira) — +5% velocidade geral das estações por pesquisa
                new Node("harvest_basics", Branch.FARMING, 0, 0, List.of(),
                        List.of(new Sample(Items.WHEAT, 32), new Sample(Items.OAK_LOG, 32), new Sample(Items.WHEAT_SEEDS, 16)), 120),
                new Node("forestry_mastery", Branch.FARMING, 1, 0, List.of("harvest_basics"),
                        List.of(new Sample(Items.OAK_LOG, 64), new Sample(Items.OAK_SAPLING, 16),
                                new Sample(Items.APPLE, 16), new Sample(ModItems.GOLEM_AXE.get(), 1)), 180),
                new Node("botanical_growth", Branch.FARMING, 2, 0, List.of("forestry_mastery"),
                        List.of(new Sample(Items.BONE_MEAL, 48), new Sample(Items.SUGAR_CANE, 32),
                                new Sample(Items.KELP, 16), new Sample(ModItems.PLANTER.get(), 1)), 220),
                new Node("agro_apex", Branch.FARMING, 3, 0, List.of("botanical_growth"),
                        List.of(new Sample(Items.HAY_BLOCK, 16), new Sample(Items.PAPER, 32),
                                new Sample(Items.INK_SAC, 16)), 260, 1000),

                // 1. Ramo Produção (Argila) — +6% velocidade em todas as estações por pesquisa
                new Node("workshop_foundations", Branch.PRODUCTION, 0, 1, List.of(),
                        List.of(new Sample(Items.BRICKS, 32), new Sample(Items.IRON_INGOT, 32), new Sample(Items.REDSTONE, 16)), 120),
                new Node("brain_cultivation", Branch.PRODUCTION, 1, 1, List.of("workshop_foundations"),
                        List.of(new Sample(Items.PAPER, 32), new Sample(Items.REDSTONE, 32),
                                new Sample(Items.GOLD_INGOT, 12), new Sample(Items.TERRACOTTA, 16)), 180),
                new Node("industrial_automation", Branch.PRODUCTION, 2, 1, List.of("brain_cultivation"),
                        List.of(new Sample(Items.IRON_BLOCK, 8), new Sample(Items.DIAMOND, 8),
                                new Sample(ModBlocks.GEARBOX.get().asItem(), 16), new Sample(ModItems.SIMPLE_BRAIN.get(), 1)), 240),
                new Node("master_assembly", Branch.PRODUCTION, 3, 1, List.of("industrial_automation"),
                        List.of(new Sample(Items.IRON_BLOCK, 12), new Sample(ModItems.ELECTRIFIED_INGOT.get(), 8),
                                new Sample(ModItems.ADVANCED_BRAIN.get(), 2), new Sample(Items.GOLD_BLOCK, 4)), 300),

                // 2. Ramo Líquidos (Cobre) — +8% velocidade em estações de líquidos por pesquisa
                new Node("fluid_dynamics", Branch.FLUIDS, 0, 2, List.of("workshop_foundations"),
                        List.of(new Sample(Items.COPPER_INGOT, 32), new Sample(Items.GLASS, 32), new Sample(Items.BUCKET, 4)), 140),
                new Node("juice_alchemy", Branch.FLUIDS, 1, 2, List.of("fluid_dynamics"),
                        List.of(new Sample(Items.COPPER_INGOT, 24), new Sample(Items.REDSTONE, 32),
                                new Sample(Items.SUGAR, 16)), 200, 1000),
                new Node("deep_extraction", Branch.FLUIDS, 2, 2, List.of("juice_alchemy"),
                        List.of(new Sample(Items.OBSIDIAN, 16), new Sample(Items.DIAMOND, 8),
                                new Sample(Items.LAVA_BUCKET, 1), new Sample(Items.QUARTZ, 16)), 240),
                new Node("hydro_mastery", Branch.FLUIDS, 3, 2, List.of("deep_extraction"),
                        List.of(new Sample(Items.PRISMARINE_SHARD, 16), new Sample(Items.GLOWSTONE_DUST, 24),
                                new Sample(ModItems.FLUID_TANK_PART.get(), 1)), 300, 1000),

                // 3. Ramo Mineração (Pedra) — +8% velocidade em Mineradoras por pesquisa
                new Node("quarry_basics", Branch.MINING, 0, 3, List.of("workshop_foundations"),
                        List.of(new Sample(Items.COBBLESTONE, 64), new Sample(Items.COAL, 32), new Sample(Items.IRON_INGOT, 16)), 140),
                new Node("deep_veins", Branch.MINING, 1, 3, List.of("quarry_basics"),
                        List.of(new Sample(Items.COBBLED_DEEPSLATE, 32), new Sample(Items.IRON_INGOT, 24),
                                new Sample(Items.LAPIS_LAZULI, 16), new Sample(ModItems.IRON_PICKAXE_PART.get(), 1)), 200),
                new Node("obsidian_drilling", Branch.MINING, 2, 3, List.of("deep_veins"),
                        List.of(new Sample(Items.OBSIDIAN, 16), new Sample(Items.DIAMOND, 12),
                                new Sample(Items.REDSTONE, 32), new Sample(ModItems.DIAMOND_PICKAXE_PART.get(), 1)), 260),
                new Node("nether_geology", Branch.MINING, 3, 3, List.of("obsidian_drilling", "deep_extraction"),
                        List.of(new Sample(Items.QUARTZ, 32), new Sample(Items.GLOWSTONE, 16),
                                new Sample(Items.ANCIENT_DEBRIS, 4), new Sample(ModItems.ELECTRIFIED_INGOT.get(), 4)), 320),

                // 4. Ramo Logística (Lã) — +2 itens de capacidade de carga para todos os golems por pesquisa
                new Node("route_basics", Branch.LOGISTICS, 0, 4, List.of(),
                        List.of(new Sample(Items.WHITE_WOOL, 32), new Sample(Items.CHEST, 16), new Sample(Items.REDSTONE, 16)), 120),
                new Node("smart_networks", Branch.LOGISTICS, 1, 4, List.of("route_basics", "brain_cultivation"),
                        List.of(new Sample(ModBlocks.CONNECTOR.get().asItem(), 16), new Sample(Items.PAPER, 24),
                                new Sample(ModItems.SIMPLE_BRAIN.get(), 1), new Sample(Items.GOLD_INGOT, 8)), 180),
                new Node("heavy_haul", Branch.LOGISTICS, 2, 4, List.of("smart_networks"),
                        List.of(new Sample(Items.BARREL, 16), new Sample(Items.LEATHER, 16),
                                new Sample(ModItems.BARREL_CORE.get(), 1), new Sample(ModItems.VACUUM_CORE.get(), 1)), 240),
                new Node("sky_corridors", Branch.LOGISTICS, 3, 4, List.of("heavy_haul", "fluid_dynamics"),
                        List.of(new Sample(ModItems.ASSEMBLED_WOOL_GOLEM.get(), 4), new Sample(Items.ENDER_PEARL, 8),
                                new Sample(ModItems.ELECTRIFIED_INGOT.get(), 4), new Sample(ModItems.COPPER_BATTERY.get(), 1)), 300),

                // 5. Ramo Combate (Ferro) — +8% dano de combate dos golems por pesquisa
                new Node("iron_forge", Branch.COMBAT, 0, 5, List.of("workshop_foundations"),
                        List.of(new Sample(Items.IRON_INGOT, 32), new Sample(Items.SMOOTH_STONE, 32), new Sample(Items.LEATHER, 16)), 160),
                new Node("neural_command", Branch.COMBAT, 1, 5, List.of("iron_forge", "brain_cultivation"),
                        List.of(new Sample(ModItems.SIMPLE_BRAIN.get(), 2), new Sample(Items.DIAMOND, 8),
                                new Sample(ModItems.GOLEM_SWORD.get(), 1), new Sample(ModItems.GOLEM_SHIELD.get(), 1)), 220),
                new Node("abyssal_studies", Branch.COMBAT, 2, 5, List.of("neural_command", "deep_extraction"),
                        List.of(new Sample(ModItems.BLOB_ESSENCE.get(), 16), new Sample(ModItems.BLOB_CORE.get(), 4),
                                new Sample(Items.BLAZE_ROD, 8), new Sample(ModItems.ELECTRIFIED_INGOT.get(), 8)), 280),
                new Node("mother_blueprint", Branch.COMBAT, 3, 5, List.of("abyssal_studies", "master_assembly", "nether_geology"),
                        List.of(new Sample(ModItems.ADVANCED_BRAIN.get(), 2), new Sample(Items.ANCIENT_DEBRIS, 4),
                                new Sample(ModItems.BLOB_CORE.get(), 8), new Sample(Items.DIAMOND_BLOCK, 4)), 360),

                // Projetos de receita (colunas 4 e 5): liberam receitas melhores na Mesa Avançada, sem bônus.
                // Ficam no fim da lista para não mudar o número dos projetos já escolhidos nas Bancadas.
                new Node("seed_vault", Branch.FARMING, 4, 0, List.of("forestry_mastery"),
                        List.of(new Sample(Items.WHEAT_SEEDS, 64), new Sample(Items.BONE_MEAL, 32),
                                new Sample(Items.HAY_BLOCK, 8)), 160),
                new Node("living_soil", Branch.FARMING, 5, 0, List.of("seed_vault", "botanical_growth"),
                        List.of(new Sample(Items.MOSS_BLOCK, 16), new Sample(Items.SUGAR_CANE, 32),
                                new Sample(ModItems.FEED_BASKET.get(), 1)), 220, 1000),
                new Node("mass_production", Branch.PRODUCTION, 4, 1, List.of("brain_cultivation"),
                        List.of(new Sample(Items.LEATHER, 32), new Sample(Items.STRING, 16),
                                new Sample(ModItems.LEATHER_GLOVES.get(), 1)), 180),
                new Node("precision_casting", Branch.PRODUCTION, 5, 1, List.of("mass_production", "industrial_automation"),
                        List.of(new Sample(Items.IRON_BLOCK, 8), new Sample(Items.REDSTONE_BLOCK, 4),
                                new Sample(ModItems.AWAKENING_CORE.get(), 2)), 260),
                new Node("pressure_vessels", Branch.FLUIDS, 4, 2, List.of("juice_alchemy"),
                        List.of(new Sample(Items.COPPER_BLOCK, 8), new Sample(Items.GLASS, 32),
                                new Sample(ModItems.FLUID_TANK_PART.get(), 1)), 200),
                new Node("sweet_synthesis", Branch.FLUIDS, 5, 2, List.of("pressure_vessels", "deep_extraction"),
                        List.of(new Sample(ModBlocks.SUGAR_BLOCK.get().asItem(), 8), new Sample(Items.HONEY_BOTTLE, 8),
                                new Sample(ModItems.WATERING_CAN.get(), 1)), 240, 1000),
                new Node("tempered_tools", Branch.MINING, 4, 3, List.of("deep_veins"),
                        List.of(new Sample(Items.IRON_BLOCK, 6), new Sample(Items.LAVA_BUCKET, 1),
                                new Sample(ModItems.IRON_PICKAXE_PART.get(), 1)), 220),
                new Node("diamond_lattice", Branch.MINING, 5, 3, List.of("tempered_tools", "obsidian_drilling"),
                        List.of(new Sample(Items.DIAMOND, 16), new Sample(Items.OBSIDIAN, 16),
                                new Sample(ModItems.DIAMOND_PICKAXE_PART.get(), 1)), 300),
                new Node("bulk_logistics", Branch.LOGISTICS, 4, 4, List.of("smart_networks"),
                        List.of(new Sample(ModBlocks.CONNECTOR.get().asItem(), 32), new Sample(Items.BARREL, 8),
                                new Sample(Items.WHITE_WOOL, 32)), 180),
                new Node("deep_pockets", Branch.LOGISTICS, 5, 4, List.of("bulk_logistics", "heavy_haul"),
                        List.of(new Sample(Items.HOPPER, 8), new Sample(Items.LEATHER, 24),
                                new Sample(ModItems.BARREL_CORE.get(), 1)), 240),
                new Node("forged_arms", Branch.COMBAT, 4, 5, List.of("neural_command"),
                        List.of(new Sample(Items.IRON_BLOCK, 8), new Sample(Items.GOLD_INGOT, 8),
                                new Sample(ModItems.GOLEM_SWORD.get(), 1)), 220),
                new Node("reactive_plating", Branch.COMBAT, 5, 5, List.of("forged_arms", "abyssal_studies"),
                        List.of(new Sample(Items.PACKED_ICE, 32), new Sample(ModItems.BLOB_ESSENCE.get(), 8),
                                new Sample(ModItems.ARMOR_PLATE.get(), 2)), 280, 1000)
        );
        Map<String, Node> map = new LinkedHashMap<>();
        for (Node n : list) map.put(n.id(), n);
        ALL = Collections.unmodifiableList(list);
        BY_ID = Collections.unmodifiableMap(map);
    }

    public static List<Node> all() {
        ensureInit();
        return ALL;
    }

    @Nullable
    public static Node byId(@Nullable String id) {
        ensureInit();
        return id == null ? null : BY_ID.get(id);
    }

    public static int indexOf(@Nullable String id) {
        ensureInit();
        if (id == null) return -1;
        for (int i = 0; i < ALL.size(); i++) {
            if (ALL.get(i).id().equals(id)) return i;
        }
        return -1;
    }

    @Nullable
    public static Node byIndex(int index) {
        ensureInit();
        return index >= 0 && index < ALL.size() ? ALL.get(index) : null;
    }
}
