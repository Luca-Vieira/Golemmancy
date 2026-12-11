package com.golemmancy.structure.assembler;

import com.golemmancy.structure.StationControllerBlock;
import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Controlador da Montadora de Golems: fabrica corpos de golems (mais baratos) e peças. */
public class GolemAssemblerBlock extends StationControllerBlock {
    public static final MapCodec<GolemAssemblerBlock> CODEC = simpleCodec(GolemAssemblerBlock::new);

    public GolemAssemblerBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GolemAssemblerBlockEntity(pos, state);
    }
}
