package com.golemmancy.structure.wood;

import com.golemmancy.structure.StationControllerBlock;
import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Controlador do Processador de Madeira (§8.3): serra troncos com rendimento superior à bancada. */
public class WoodProcessorBlock extends StationControllerBlock {
    public static final MapCodec<WoodProcessorBlock> CODEC = simpleCodec(WoodProcessorBlock::new);

    public WoodProcessorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WoodProcessorBlockEntity(pos, state);
    }
}
