package com.golemmancy.structure.brain;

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

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BrainCultivatorBlockEntity(pos, state);
    }
}
