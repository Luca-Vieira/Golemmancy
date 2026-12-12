package com.golemmancy.item;

import java.util.List;

import com.golemmancy.entity.part.PartSlot;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * Uma peça que encaixa num golem: cérebro, braços, pernas ou coração.
 * Cada peça diz em que encaixe vai e o que muda no golem.
 *
 * <p>O modelo 3D da peça no golem fica em {@code models/entity/parts/<nome do item>.json}.
 */
public class GolemPartItem extends Item {
    /** Nível de cérebro de peças que não são cérebro. */
    public static final int NOT_A_BRAIN = -1;

    private final PartSlot slot;
    private final Stats stats;

    public GolemPartItem(Properties properties, PartSlot slot, Stats stats) {
        super(properties);
        this.slot = slot;
        this.stats = stats;
    }

    public PartSlot getSlot() {
        return slot;
    }

    public Stats getStats() {
        return stats;
    }

    public boolean isBrain() {
        return stats.brainTier() != NOT_A_BRAIN;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("golemmancy.part.slot", slot.displayName()).withStyle(ChatFormatting.GOLD));
        if (isBrain()) {
            tooltip.add(Component.translatable("golemmancy.part.brain_tier", stats.brainTier()).withStyle(ChatFormatting.BLUE));
        }
        if (stats.carryBonus() != 0) {
            tooltip.add(Component.translatable("golemmancy.part.carry", stats.carryBonus()).withStyle(ChatFormatting.BLUE));
        }
        if (stats.armor() != 0) {
            tooltip.add(Component.translatable("golemmancy.part.armor", stats.armor()).withStyle(ChatFormatting.BLUE));
        }
        if (stats.windBonus() != 0) {
            tooltip.add(Component.translatable("golemmancy.part.wind", stats.windBonus()).withStyle(ChatFormatting.BLUE));
        }
        if (stats == Stats.NONE) {
            // Ferramentas: uma linha dizendo o trabalho que a peça libera.
            tooltip.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
        }
    }

    /**
     * O que a peça muda no golem.
     *
     * @param brainTier  nível do cérebro (0 = chapéu de palha), ou {@link #NOT_A_BRAIN}
     * @param carryBonus itens a mais por viagem
     * @param armor      pontos de armadura
     * @param windBonus  corda máxima extra (baterias no encaixe de coração)
     */
    public record Stats(int brainTier, int carryBonus, int armor, int windBonus) {
        /** Peça que não muda os números do golem (ex.: ferramentas que só liberam um trabalho). */
        public static final Stats NONE = new Stats(NOT_A_BRAIN, 0, 0, 0);

        public static Stats brain(int tier) {
            return new Stats(tier, 0, 0, 0);
        }

        public static Stats carry(int bonus) {
            return new Stats(NOT_A_BRAIN, bonus, 0, 0);
        }

        public static Stats armor(int armor) {
            return new Stats(NOT_A_BRAIN, 0, armor, 0);
        }

        public static Stats wind(int windBonus) {
            return new Stats(NOT_A_BRAIN, 0, 0, windBonus);
        }
    }
}
