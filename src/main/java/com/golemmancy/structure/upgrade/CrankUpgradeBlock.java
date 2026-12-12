package com.golemmancy.structure.upgrade;

import com.golemmancy.structure.StationControllerBlock;
import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Controlador do Upgrade de Manivela (multibloco 2×2 — D103 / §9.1). */
public class CrankUpgradeBlock extends StationControllerBlock {
    public static final MapCodec<CrankUpgradeBlock> CODEC = simpleCodec(CrankUpgradeBlock::new);

    public CrankUpgradeBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CrankUpgradeBlockEntity(pos, state);
    }
}
