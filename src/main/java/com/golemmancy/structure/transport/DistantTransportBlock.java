package com.golemmancy.structure.transport;

import com.golemmancy.structure.StationControllerBlock;
import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Controlador da Estação de Transporte Distante (balões de Golem de Lã entre bases e dimensões — §8.3). */
public class DistantTransportBlock extends StationControllerBlock {
    public static final MapCodec<DistantTransportBlock> CODEC = simpleCodec(DistantTransportBlock::new);

    public DistantTransportBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DistantTransportBlockEntity(pos, state);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof DistantTransportBlockEntity transport) {
            transport.unregisterFromGlobal();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
