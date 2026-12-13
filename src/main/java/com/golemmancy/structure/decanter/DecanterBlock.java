package com.golemmancy.structure.decanter;

import com.golemmancy.structure.StationControllerBlock;
import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Controlador do Decantador (§8.3): combina líquido (via Upgrade de Líquidos) + itens para produzir sempre 1 item. */
public class DecanterBlock extends StationControllerBlock {
    public static final MapCodec<DecanterBlock> CODEC = simpleCodec(DecanterBlock::new);

    public DecanterBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DecanterBlockEntity(pos, state);
    }
}
