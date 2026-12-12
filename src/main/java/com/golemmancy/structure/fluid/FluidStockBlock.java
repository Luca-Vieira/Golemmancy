package com.golemmancy.structure.fluid;

import com.golemmancy.structure.StationControllerBlock;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Controlador do Estoque de Líquidos: Pequeno (1 tipo, 64 baldes) ou Grande (4 tipos, 64 baldes cada).
 * Somente golems inserem e retiram líquidos pelos Portos de Golem; o jogador apenas configura os filtros na tela.
 */
public class FluidStockBlock extends StationControllerBlock {
    public static final MapCodec<FluidStockBlock> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    propertiesCodec(),
                    Codec.INT.optionalFieldOf("tanks", 1).forGetter(FluidStockBlock::getTankCount)
            ).apply(instance, FluidStockBlock::new));

    private final int tankCount;

    public FluidStockBlock(Properties properties, int tankCount) {
        super(properties);
        this.tankCount = Math.clamp(tankCount, 1, FluidStockBlockEntity.MAX_TANKS);
    }

    public int getTankCount() {
        return tankCount;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FluidStockBlockEntity(pos, state);
    }
}
