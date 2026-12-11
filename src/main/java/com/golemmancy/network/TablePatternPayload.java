package com.golemmancy.network;

import java.util.List;

import com.golemmancy.Golemmancy;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

/** Envia a receita desenhada pelo botão "+" do JEI para a grade 3×3 da Mesa Avançada. */
public record TablePatternPayload(int containerId, List<ItemStack> pattern) implements CustomPacketPayload {
    public static final Type<TablePatternPayload> TYPE = new Type<>(Golemmancy.id("table_pattern"));

    public static final StreamCodec<RegistryFriendlyByteBuf, TablePatternPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, TablePatternPayload::containerId,
            ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list(9)), TablePatternPayload::pattern,
            TablePatternPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
