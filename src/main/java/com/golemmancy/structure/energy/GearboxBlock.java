package com.golemmancy.structure.energy;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Caixa de Engrenagens: transmite rotação em qualquer direção entre Geradores de Energia e
 * Estações de Carregamento.
 *
 * <p><b>Desempenho:</b> bloco comum, sem BlockEntity e sem tick. Só avisa a {@link RotationNetwork}
 * quando é colocada ou quebrada.
 */
public class GearboxBlock extends Block {
    public GearboxBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide && !oldState.is(state.getBlock())) {
            RotationNetwork.markTopologyDirty();
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!level.isClientSide && !state.is(newState.getBlock())) {
            RotationNetwork.markTopologyDirty();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
