package com.golemmancy.item;

import java.util.List;

import javax.annotation.Nullable;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.registry.ModEntities;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;

/**
 * Coração de Despertar: item caro consumido ao despertar golems avançados à mão no mundo
 * (Madeira, Lã, Argila e futuros materiais). Para produzir em escala e mais barato, o jogador
 * automatiza a Montadora de Golems.
 */
public class AwakeningCoreItem extends Item {
    public AwakeningCoreItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos clicked = context.getClickedPos();
        Player player = context.getPlayer();

        // Se clicar em 2 fardos de feno, avisa que Palha usa o Chapéu de Palha (mais barato).
        if (level.getBlockState(clicked).is(Blocks.HAY_BLOCK)
                && (level.getBlockState(clicked.below()).is(Blocks.HAY_BLOCK)
                || level.getBlockState(clicked.above()).is(Blocks.HAY_BLOCK))) {
            if (!level.isClientSide && player != null) {
                player.displayClientMessage(Component.translatable("golemmancy.message.straw_uses_hat"), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        EntityType<? extends BaseGolem> type = advancedGolemFor(level, clicked);
        if (type == null) return InteractionResult.PASS;
        BlockPos top;
        if (advancedGolemFor(level, clicked.below()) == type) {
            top = clicked;
        } else if (advancedGolemFor(level, clicked.above()) == type) {
            top = clicked.above();
        } else {
            return InteractionResult.PASS;
        }

        String research = com.golemmancy.research.ResearchLocks.forGolem(type);
        if (!com.golemmancy.research.ResearchLocks.isUnlocked(level, research)) {
            if (!level.isClientSide && player != null) {
                player.displayClientMessage(com.golemmancy.research.ResearchLocks.lockedMessage(research), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (level instanceof ServerLevel serverLevel) {
            BlockPos bottom = top.below();
            BaseGolem golem = type.create(serverLevel);
            if (golem == null) return InteractionResult.FAIL;
            // O corpo copia o bloco de baixo (golem de bétula, balão de lã vermelha...).
            golem.setMaterialBlock(level.getBlockState(bottom).getBlock());

            for (BlockPos pos : new BlockPos[] {top, bottom}) {
                level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(level.getBlockState(pos)));
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            }

            float yaw = player != null ? player.getYRot() + 180.0F : 0.0F;
            golem.moveTo(bottom.getX() + 0.5, bottom.getY(), bottom.getZ() + 0.5, yaw, 0.0F);
            golem.setYHeadRot(yaw);
            golem.setYBodyRot(yaw);
            serverLevel.addFreshEntity(golem);

            serverLevel.sendParticles(ParticleTypes.ENCHANT,
                    bottom.getX() + 0.5, bottom.getY() + 1.0, bottom.getZ() + 0.5, 20, 0.35, 0.5, 0.35, 0.1);
            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    bottom.getX() + 0.5, bottom.getY() + 1.0, bottom.getZ() + 0.5, 10, 0.3, 0.5, 0.3, 0.0);
            level.playSound(null, bottom, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 1.0F, 1.1F);

            if (player == null || !player.hasInfiniteMaterials()) {
                context.getItemInHand().shrink(1);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Que golem avançado este bloco forma ao ser despertado com o Coração de Despertar. */
    @Nullable
    public static EntityType<? extends BaseGolem> advancedGolemFor(Level level, BlockPos pos) {
        var state = level.getBlockState(pos);
        if (state.is(BlockTags.LOGS)) return ModEntities.WOOD_GOLEM.get();
        if (state.is(BlockTags.WOOL)) return ModEntities.WOOL_GOLEM.get();
        if (state.is(BlockTags.TERRACOTTA)) return ModEntities.CLAY_GOLEM.get();
        if (state.is(Blocks.COPPER_BLOCK) || state.is(Blocks.CUT_COPPER)) return ModEntities.COPPER_GOLEM.get();
        if (state.is(Blocks.STONE) || state.is(Blocks.COBBLESTONE) || state.is(Blocks.SMOOTH_STONE)
                || state.is(Blocks.STONE_BRICKS) || state.is(Blocks.DEEPSLATE)) return ModEntities.STONE_GOLEM.get();
        if (state.is(Blocks.IRON_BLOCK)) return ModEntities.IRON_GOLEM.get();
        return null;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.golemmancy.awakening_core.tooltip.1").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.golemmancy.awakening_core.tooltip.2").withStyle(ChatFormatting.DARK_GRAY));
    }
}
