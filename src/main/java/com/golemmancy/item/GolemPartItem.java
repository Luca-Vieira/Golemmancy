package com.golemmancy.item;

import java.util.List;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.registry.ModEntities;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.EntityType;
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

    /**
     * Números da peça: vêm dos dados ({@code data/golemmancy/data_maps/item/part_stats.json}); os do código só valem
     * se os dados não tiverem esta peça.
     */
    public Stats getStats() {
        Stats data = builtInRegistryHolder().getData(com.golemmancy.registry.ModDataMaps.PART_STATS);
        return data != null ? data : stats;
    }

    public boolean isBrain() {
        return getStats().brainTier() != NOT_A_BRAIN;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("golemmancy.part.slot", slot.displayName()).withStyle(ChatFormatting.GOLD));
        if (isBrain()) {
            tooltip.add(Component.translatable("golemmancy.part.brain_tier", getStats().brainTier()).withStyle(ChatFormatting.BLUE));
        }
        if (getStats().carryBonus() != 0) {
            tooltip.add(Component.translatable("golemmancy.part.carry", getStats().carryBonus()).withStyle(ChatFormatting.BLUE));
        }
        if (getStats().armor() != 0) {
            tooltip.add(Component.translatable("golemmancy.part.armor", getStats().armor()).withStyle(ChatFormatting.BLUE));
        }
        if (getStats().windBonus() != 0) {
            tooltip.add(Component.translatable("golemmancy.part.wind", getStats().windBonus()).withStyle(ChatFormatting.BLUE));
        }
        if (getStats().inventory() != 0) {
            tooltip.add(Component.translatable("golemmancy.part.inventory", getStats().inventory()).withStyle(ChatFormatting.BLUE));
        }
        if (getStats().onlyWork()) {
            // Ferramentas: uma linha dizendo o trabalho que a peça libera.
            tooltip.add(Component.translatable(getDescriptionId() + ".desc").withStyle(ChatFormatting.GRAY));
        }
        // Peça que só alguns golems sabem usar: diz quais (D115). Em todos os outros ela não encaixa.
        MutableComponent users = null;
        boolean restricted = false;
        for (EntityType<?> type : golemTypes()) {
            if (stack.is(BaseGolem.cannotUseTag(type))) {
                restricted = true;
                continue;
            }
            Component name = type.getDescription();
            users = users == null ? name.copy() : users.append(", ").append(name);
        }
        if (restricted) {
            tooltip.add(users == null
                    ? Component.translatable("golemmancy.part.used_by_none").withStyle(ChatFormatting.RED)
                    : Component.translatable("golemmancy.part.used_by", users).withStyle(ChatFormatting.YELLOW));
        }
    }

    /** Os golems que o jogador monta, na ordem das eras. */
    private static List<EntityType<?>> golemTypes() {
        return List.of(ModEntities.STRAW_GOLEM.get(), ModEntities.WOOD_GOLEM.get(), ModEntities.WOOL_GOLEM.get(),
                ModEntities.CLAY_GOLEM.get(), ModEntities.COPPER_GOLEM.get(), ModEntities.STONE_GOLEM.get(),
                ModEntities.IRON_GOLEM.get());
    }

    /**
     * O que a peça muda no golem.
     *
     * @param brainTier  nível do cérebro (0 = chapéu de palha), ou {@link #NOT_A_BRAIN}
     * @param carryBonus itens a mais por viagem
     * @param armor      pontos de armadura
     * @param windBonus  corda máxima extra (baterias no encaixe de coração)
     */
    /**
     * Números da peça. {@code inventory}: inventário interno (D99, 31/12/2026) — espaço a mais para o que a
     * própria peça colhe, cava ou pega no mundo (1 pilha = 64 nas peças de trabalho).
     */
    public record Stats(int brainTier, int carryBonus, int armor, int windBonus, int inventory) {
        /** Peça que não muda os números do golem (ex.: ferramentas que só liberam um trabalho). */
        public static final Stats NONE = new Stats(NOT_A_BRAIN, 0, 0, 0, 0);

        public Stats(int brainTier, int carryBonus, int armor, int windBonus) {
            this(brainTier, carryBonus, armor, windBonus, 0);
        }

        /** Só libera um trabalho (sem cérebro, carga, armadura nem corda): a dica mostra a linha do trabalho. */
        public boolean onlyWork() {
            return brainTier == NOT_A_BRAIN && carryBonus == 0 && armor == 0 && windBonus == 0;
        }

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
