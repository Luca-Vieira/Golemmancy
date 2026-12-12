package com.golemmancy.structure.fluid;

import com.golemmancy.structure.StationControllerBlock;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidUtil;

/** Controlador do Estoque de Líquidos: Pequeno (1 tipo, 64 baldes) ou Grande (4 tipos, 64 baldes cada). */
public class FluidStockBlock extends StationControllerBlock {
    public static final MapCodec<FluidStockBlock> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    propertiesCodec(),
                    Codec.INT.optionalFieldOf("tanks", 1).forGetter(FluidStockBlock::getTankCount)
            ).apply(instance, FluidStockBlock::new));

    private final int tankCount;

    public FluidStockBlock(Properties properties, int tankCount) {
        super(properties);
        this.tankCount = Math.clamp(tankCount, 1, FluidStockBlockEntity.MAX_TANKS);
    }

    public int getTankCount() {
        return tankCount;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FluidStockBlockEntity(pos, state);
    }

    /** Clique com balde enche ou esvazia diretamente o Estoque de Líquidos montado. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getCapability(Capabilities.FluidHandler.ITEM) != null
                && level.getBlockEntity(pos) instanceof FluidStockBlockEntity stock && stock.isFormed()) {
            if (!level.isClientSide && FluidUtil.interactWithFluidHandler(player, hand, stock.getPortFluidHandler())) {
                return ItemInteractionResult.CONSUME;
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
}
