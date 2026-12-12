package com.golemmancy.structure.station;

import com.golemmancy.structure.StationControllerBlock;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Controlador genérico de qualquer estrutura multibloco definida por {@link StationSpec}. */
public class GenericStationBlock extends StationControllerBlock {
    public static final MapCodec<GenericStationBlock> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    propertiesCodec(),
                    Codec.STRING.xmap(StationSpec::byId, StationSpec::id)
                            .fieldOf("spec")
                            .forGetter(GenericStationBlock::getSpec)
            ).apply(instance, GenericStationBlock::new));

    private final StationSpec spec;

    public GenericStationBlock(Properties properties, StationSpec spec) {
        super(properties);
        this.spec = spec;
    }

    public StationSpec getSpec() {
        return spec;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GenericStationBlockEntity(pos, state);
    }
}
