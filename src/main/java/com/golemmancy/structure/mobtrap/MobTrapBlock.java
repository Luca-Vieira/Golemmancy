package com.golemmancy.structure.mobtrap;

import com.golemmancy.structure.StationControllerBlock;
import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Controlador da Mobtrap (§8.3): sorteia drops de monstros sem spawnar entidades (zero lag). */
public class MobTrapBlock extends StationControllerBlock {
    public static final MapCodec<MobTrapBlock> CODEC = simpleCodec(MobTrapBlock::new);

    public MobTrapBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MobTrapBlockEntity(pos, state);
    }
}
