package com.golemmancy.structure.upgrade;

import com.golemmancy.structure.StationControllerBlock;
import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Controlador do Upgrade do Nether (multibloco 2×2 — D103 / §8.3): faz a Mineradora Avançada extrair recursos do Nether. */
public class NetherUpgradeBlock extends StationControllerBlock {
    public static final MapCodec<NetherUpgradeBlock> CODEC = simpleCodec(NetherUpgradeBlock::new);

    public NetherUpgradeBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new NetherUpgradeBlockEntity(pos, state);
    }
}
