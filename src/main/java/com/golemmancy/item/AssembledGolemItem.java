package com.golemmancy.item;

import java.util.List;
import java.util.function.Supplier;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.registry.ModDataComponents;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * Corpo de golem pronto, produzido na Montadora de Golems (mais barato que acordar à mão).
 * Clique direito num bloco coloca o golem no mundo, já com o chapéu de palha.
 */
public class AssembledGolemItem extends Item {
    private final Supplier<? extends EntityType<? extends BaseGolem>> entityType;

    public AssembledGolemItem(Properties properties, Supplier<? extends EntityType<? extends BaseGolem>> entityType) {
        super(properties);
        this.entityType = entityType;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos place = context.getClickedPos().relative(context.getClickedFace());
        String research = com.golemmancy.research.ResearchLocks.forGolem(entityType.get());
        if (!com.golemmancy.research.ResearchLocks.isUnlocked(level, research)) {
            if (!level.isClientSide && context.getPlayer() != null) {
                context.getPlayer().displayClientMessage(com.golemmancy.research.ResearchLocks.lockedMessage(research), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (level instanceof ServerLevel serverLevel) {
            BaseGolem golem = entityType.get().create(serverLevel);
            if (golem == null) return InteractionResult.FAIL;
            Player player = context.getPlayer();
            float yaw = player != null ? player.getYRot() + 180.0F : 0.0F;
            golem.moveTo(place.getX() + 0.5, place.getY(), place.getZ() + 0.5, yaw, 0.0F);
            golem.setYHeadRot(yaw);
            golem.setYBodyRot(yaw);
            int boost = context.getItemInHand().getOrDefault(ModDataComponents.GOLEM_BOOST.get(), 0);
            if (boost > 0) {
                golem.setBoostTier(boost);
                golem.setHealth(golem.getMaxHealth());
                golem.setWind(golem.getMaxWind());
            }
            serverLevel.addFreshEntity(golem);
            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    place.getX() + 0.5, place.getY() + 0.8, place.getZ() + 0.5, 10, 0.3, 0.4, 0.3, 0.0);
            if (boost > 0) {
                serverLevel.sendParticles(ParticleTypes.WAX_ON,
                        place.getX() + 0.5, place.getY() + 0.9, place.getZ() + 0.5, 16, 0.35, 0.45, 0.35, 0.05);
            }
            level.playSound(null, place, SoundEvents.ALLAY_ITEM_TAKEN, SoundSource.NEUTRAL, 0.9F, boost > 0 ? 1.25F : 1.0F);
            if (player == null || !player.hasInfiniteMaterials()) {
                context.getItemInHand().shrink(1);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.GOLEM_BOOST.get(), 0) > 0;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        int boost = stack.getOrDefault(ModDataComponents.GOLEM_BOOST.get(), 0);
        if (boost >= 2) {
            tooltip.add(Component.translatable("golemmancy.boost.supervigorous").withStyle(ChatFormatting.GREEN));
            tooltip.add(Component.translatable("golemmancy.boost.supervigorous.desc").withStyle(ChatFormatting.YELLOW));
        } else if (boost >= 1) {
            tooltip.add(Component.translatable("golemmancy.boost.vigorous").withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.translatable("golemmancy.boost.vigorous.desc").withStyle(ChatFormatting.YELLOW));
        }
        tooltip.add(Component.translatable("item.golemmancy.assembled_golem.tooltip").withStyle(ChatFormatting.GRAY));
    }
}
