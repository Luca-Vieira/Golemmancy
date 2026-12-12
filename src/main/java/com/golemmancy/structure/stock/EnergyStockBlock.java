package com.golemmancy.structure.stock;

import com.golemmancy.structure.StationControllerBlock;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Controlador do Estoque de Energia (RF/FE): Pequeno (100.000 RF) ou Grande (500.000 RF). */
public class EnergyStockBlock extends StationControllerBlock {
    public static final MapCodec<EnergyStockBlock> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    propertiesCodec(),
                    Codec.BOOL.optionalFieldOf("large", false).forGetter(EnergyStockBlock::isLarge)
            ).apply(instance, EnergyStockBlock::new));

    private final boolean large;

    public EnergyStockBlock(Properties properties, boolean large) {
        super(properties);
        this.large = large;
    }

    public boolean isLarge() {
        return large;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EnergyStockBlockEntity(pos, state);
    }
}
