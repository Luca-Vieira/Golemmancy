package com.golemmancy.structure.brain;

import net.neoforged.neoforge.fluids.FluidUtil;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.Level;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import com.golemmancy.structure.StationControllerBlock;
import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Controlador do Cultivador de Cérebros (§3.3 / §8.3): cultiva Cérebros Simples e Avançados. */
public class BrainCultivatorBlock extends StationControllerBlock {
    public static final MapCodec<BrainCultivatorBlock> CODEC = simpleCodec(BrainCultivatorBlock::new);

    public BrainCultivatorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    /** Balde de Suco na mão: despeja direto no tanque do Cultivador. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof BrainCultivatorBlockEntity cultivator
                && FluidUtil.interactWithFluidHandler(player, hand, cultivator.getFillHandler())) {
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BrainCultivatorBlockEntity(pos, state);
    }
}
