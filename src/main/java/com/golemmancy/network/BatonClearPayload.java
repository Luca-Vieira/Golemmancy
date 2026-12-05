package com.golemmancy.network;

import com.golemmancy.Golemmancy;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Cliente → servidor: clique esquerdo com a Batuta (limpa a seleção do golem). */
public record BatonClearPayload() implements CustomPacketPayload {
    public static final BatonClearPayload INSTANCE = new BatonClearPayload();
    public static final Type<BatonClearPayload> TYPE = new Type<>(Golemmancy.id("baton_clear"));
    public static final StreamCodec<RegistryFriendlyByteBuf, BatonClearPayload> STREAM_CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
