package com.golemmancy.structure.electrifier;

import com.golemmancy.structure.StationControllerBlock;
import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Controlador do Eletrificador (§8.3): acumula carga do Upgrade de Energia, da chuva e dos raios para eletrificar itens. */
public class ElectrifierBlock extends StationControllerBlock {
    public static final MapCodec<ElectrifierBlock> CODEC = simpleCodec(ElectrifierBlock::new);

    public ElectrifierBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ElectrifierBlockEntity(pos, state);
    }
}
