package com.golemmancy.structure.stock;

import com.golemmancy.structure.StationControllerBlock;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Controlador do Estoque de Itens: Pequeno (1 tipo, 4.096 itens) ou Grande (4 tipos, 4.096 itens cada). */
public class ItemStockBlock extends StationControllerBlock {
    public static final MapCodec<ItemStockBlock> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    propertiesCodec(),
                    Codec.INT.optionalFieldOf("slots", 1).forGetter(ItemStockBlock::getSlotCount)
            ).apply(instance, ItemStockBlock::new));

    private final int slotCount;

    public ItemStockBlock(Properties properties, int slotCount) {
        super(properties);
        this.slotCount = Math.clamp(slotCount, 1, ItemStockBlockEntity.MAX_SLOTS);
    }

    public int getSlotCount() {
        return slotCount;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ItemStockBlockEntity(pos, state);
    }
}
