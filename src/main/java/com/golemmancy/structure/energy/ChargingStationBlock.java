package com.golemmancy.structure.energy;

import com.golemmancy.structure.StationControllerBlock;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Controlador da Estação de Carregamento: recarrega corda e conserta golems feridos.
 * Existe em três tamanhos: 1, 2 ou 4 vagas simultâneas.
 */
public class ChargingStationBlock extends StationControllerBlock {
    public static final MapCodec<ChargingStationBlock> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    propertiesCodec(),
                    Codec.INT.optionalFieldOf("capacity", 1).forGetter(ChargingStationBlock::getCapacity)
            ).apply(instance, ChargingStationBlock::new));

    private final int capacity;

    public ChargingStationBlock(Properties properties) {
        this(properties, 1);
    }

    public ChargingStationBlock(Properties properties, int capacity) {
        super(properties);
        this.capacity = Math.clamp(capacity, 1, ChargingStationBlockEntity.MAX_CAPACITY);
    }

    public int getCapacity() {
        return capacity;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ChargingStationBlockEntity(pos, state);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) return;
        double x = pos.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.6;
        double y = pos.getY() + 0.7 + random.nextDouble() * 0.4;
        double z = pos.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.6;
        level.addParticle(ParticleTypes.HAPPY_VILLAGER, x, y, z, 0, 0.02, 0);
    }
}
