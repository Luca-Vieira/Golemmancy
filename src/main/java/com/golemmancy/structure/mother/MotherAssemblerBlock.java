package com.golemmancy.structure.mother;

import com.golemmancy.structure.StationControllerBlock;
import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Controlador do Montador da Golem Mãe (§10): recebe recursos em 4 estágios contínuos e desperta o chefe final. */
public class MotherAssemblerBlock extends StationControllerBlock {
    public static final MapCodec<MotherAssemblerBlock> CODEC = simpleCodec(MotherAssemblerBlock::new);

    public MotherAssemblerBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MotherAssemblerBlockEntity(pos, state);
    }
}
