package com.golemmancy.item;

import java.util.List;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.registry.ModEntities;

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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;

/**
 * Chapéu de palha: o cérebro mais simples (nível 0).
 * Usado em cima de dois blocos empilhados, desperta um golem (criação manual):
 * <ul>
 *   <li>dois fardos de feno: golem de palha;</li>
 *   <li>dois troncos (de qualquer madeira): golem de madeira;</li>
 *   <li>dois blocos de lã (de qualquer cor): golem de lã.</li>
 * </ul>
 * Também encaixa na cabeça de um golem que perdeu o cérebro.
 */
public class StrawHatItem extends GolemPartItem {
    public StrawHatItem(Properties properties) {
        super(properties, PartSlot.HEAD, Stats.brain(0));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos clicked = context.getClickedPos();

        // Aceita clicar tanto no bloco de cima quanto no de baixo.
        // Materiais além da palha precisam do Coração de Despertar para acordar à mão (ou da Montadora).
        EntityType<? extends BaseGolem> advanced = AwakeningCoreItem.advancedGolemFor(level, clicked);
        if (advanced != null && (AwakeningCoreItem.advancedGolemFor(level, clicked.below()) == advanced
                || AwakeningCoreItem.advancedGolemFor(level, clicked.above()) == advanced)) {
            if (!level.isClientSide && context.getPlayer() != null) {
                context.getPlayer().displayClientMessage(Component.translatable("golemmancy.message.needs_awakening_core"), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        EntityType<? extends BaseGolem> type = golemFor(level, clicked);
        if (type == null) return InteractionResult.PASS;
        BlockPos top;
        if (golemFor(level, clicked.below()) == type) {
            top = clicked;
        } else if (golemFor(level, clicked.above()) == type) {
            top = clicked.above();
        } else {
            return InteractionResult.PASS;
        }

        if (level instanceof ServerLevel serverLevel) {
            BlockPos bottom = top.below();
            BaseGolem golem = type.create(serverLevel);
            if (golem == null) return InteractionResult.FAIL;

            // Some com os fardos (com partículas de bloco quebrando) e coloca o golem no lugar.
            for (BlockPos pos : new BlockPos[] {top, bottom}) {
                level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(level.getBlockState(pos)));
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }

            Player player = context.getPlayer();
            float yaw = player != null ? player.getYRot() + 180.0F : 0.0F;
            golem.moveTo(bottom.getX() + 0.5, bottom.getY(), bottom.getZ() + 0.5, yaw, 0.0F);
            golem.setYHeadRot(yaw);
            golem.setYBodyRot(yaw);
            serverLevel.addFreshEntity(golem);

            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    bottom.getX() + 0.5, bottom.getY() + 1.0, bottom.getZ() + 0.5, 12, 0.3, 0.5, 0.3, 0.0);
            level.playSound(null, bottom, SoundEvents.ALLAY_ITEM_TAKEN, SoundSource.NEUTRAL, 1.0F, 0.8F);

            if (player == null || !player.hasInfiniteMaterials()) {
                context.getItemInHand().shrink(1);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Que golem o Chapéu de Palha desperta no mundo (só a palha; os demais usam o Coração de Despertar). */
    @javax.annotation.Nullable
    private static EntityType<? extends BaseGolem> golemFor(Level level, BlockPos pos) {
        var state = level.getBlockState(pos);
        if (state.is(Blocks.HAY_BLOCK)) return ModEntities.STRAW_GOLEM.get();
        return null;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.golemmancy.straw_hat.tooltip").withStyle(ChatFormatting.GRAY));
        super.appendHoverText(stack, context, tooltip, flag);
    }
}
