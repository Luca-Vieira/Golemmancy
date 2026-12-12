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
import com.golemmancy.entity.WoodGolem;
import com.golemmancy.registry.ModItems;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Árvore de pesquisa do Golemmancy (§11.1): 12 tecnologias em 4 ramos, cada ramo operado por um
 * material de golem específico com Pena e Tinteiro (Madeira = Plantações, Argila = Produção,
 * Cobre = Líquidos, Ferro = Combate).
 */
public final class ResearchNodes {
    public enum Branch {
        FARMING("farming", 0x3E8E22),
        PRODUCTION("production", 0xA86430),
        FLUIDS("fluids", 0x2A78A8),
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

        public boolean matchesGolem(BaseGolem golem) {
            return switch (this) {
                case FARMING -> golem instanceof WoodGolem;
                case PRODUCTION -> golem instanceof ClayGolem;
                case FLUIDS -> golem instanceof CopperGolem;
                case COMBAT -> golem instanceof IronGolem;
            };
        }
    }

    public record Sample(Item item, int count) {
        public ItemStack asStack() {
            return new ItemStack(item, count);
        }
    }

    public record Node(String id, Branch branch, int col, int row, List<String> prereqs,
                       List<Sample> samples, int workTicks) {
        public Component title() {
            return Component.translatable("golemmancy.research." + id);
        }

        public Component desc() {
            return Component.translatable("golemmancy.research." + id + ".desc");
        }

        public boolean isUnlockedBy(Set<String> completed) {
            for (String p : prereqs) {
                if (!completed.contains(p)) return false;
            }
            return true;
        }
    }

    private static final List<Node> ALL = List.of(
            // Ramo Plantações (Madeira)
            new Node("harvest_basics", Branch.FARMING, 0, 0, List.of(),
                    List.of(new Sample(Items.WHEAT, 16), new Sample(Items.OAK_LOG, 16)), 100),
            new Node("forestry_mastery", Branch.FARMING, 1, 0, List.of("harvest_basics"),
                    List.of(new Sample(Items.OAK_LOG, 32), new Sample(Items.OAK_SAPLING, 8)), 140),
            new Node("botanical_growth", Branch.FARMING, 2, 0, List.of("forestry_mastery"),
                    List.of(new Sample(Items.BONE_MEAL, 32), new Sample(Items.SUGAR_CANE, 16)), 160),

            // Ramo Produção (Argila)
            new Node("workshop_foundations", Branch.PRODUCTION, 0, 1, List.of(),
                    List.of(new Sample(Items.BRICKS, 16), new Sample(Items.IRON_INGOT, 16)), 100),
            new Node("brain_cultivation", Branch.PRODUCTION, 1, 1, List.of("workshop_foundations"),
                    List.of(new Sample(Items.PAPER, 16), new Sample(Items.REDSTONE, 16), new Sample(Items.GOLD_INGOT, 4)), 140),
            new Node("industrial_automation", Branch.PRODUCTION, 2, 1, List.of("brain_cultivation"),
                    List.of(new Sample(Items.IRON_BLOCK, 4), new Sample(Items.DIAMOND, 4)), 180),

            // Ramo Líquidos (Cobre)
            new Node("fluid_dynamics", Branch.FLUIDS, 0, 2, List.of("workshop_foundations"),
                    List.of(new Sample(Items.COPPER_INGOT, 16), new Sample(Items.GLASS, 16)), 120),
            new Node("juice_alchemy", Branch.FLUIDS, 1, 2, List.of("fluid_dynamics"),
                    List.of(new Sample(Items.COPPER_INGOT, 8), new Sample(Items.REDSTONE, 16), new Sample(ModItems.JUICE_BUCKET.get(), 1)), 160),
            new Node("deep_extraction", Branch.FLUIDS, 2, 2, List.of("juice_alchemy"),
                    List.of(new Sample(Items.OBSIDIAN, 8), new Sample(Items.DIAMOND, 4)), 180),

            // Ramo Combate (Ferro)
            new Node("iron_forge", Branch.COMBAT, 0, 3, List.of("workshop_foundations"),
                    List.of(new Sample(Items.IRON_INGOT, 24), new Sample(Items.SMOOTH_STONE, 16)), 140),
            new Node("neural_command", Branch.COMBAT, 1, 3, List.of("iron_forge", "brain_cultivation"),
                    List.of(new Sample(ModItems.SIMPLE_BRAIN.get(), 2), new Sample(Items.DIAMOND, 4)), 180),
            new Node("mother_blueprint", Branch.COMBAT, 2, 3, List.of("neural_command", "deep_extraction", "industrial_automation"),
                    List.of(new Sample(ModItems.ADVANCED_BRAIN.get(), 2), new Sample(Items.ANCIENT_DEBRIS, 2)), 240)
    );

    private static final Map<String, Node> BY_ID = new LinkedHashMap<>();
    static {
        for (Node n : ALL) BY_ID.put(n.id(), n);
    }

    private ResearchNodes() {}

    public static List<Node> all() {
        return Collections.unmodifiableList(ALL);
    }

    @Nullable
    public static Node byId(@Nullable String id) {
        return id == null ? null : BY_ID.get(id);
    }

    public static int indexOf(@Nullable String id) {
        if (id == null) return -1;
        for (int i = 0; i < ALL.size(); i++) {
            if (ALL.get(i).id().equals(id)) return i;
        }
        return -1;
    }

    @Nullable
    public static Node byIndex(int index) {
        return index >= 0 && index < ALL.size() ? ALL.get(index) : null;
    }
}
