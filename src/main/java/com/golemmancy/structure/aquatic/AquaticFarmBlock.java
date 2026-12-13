package com.golemmancy.structure.aquatic;

import com.golemmancy.structure.StationControllerBlock;
import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Controlador da Farm Aquática (§8.3): cultiva recursos marinhos continuamente sem entidades extras. */
public class AquaticFarmBlock extends StationControllerBlock {
    public static final MapCodec<AquaticFarmBlock> CODEC = simpleCodec(AquaticFarmBlock::new);

    public AquaticFarmBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AquaticFarmBlockEntity(pos, state);
    }
}
