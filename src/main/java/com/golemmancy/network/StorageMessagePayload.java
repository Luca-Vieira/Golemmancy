package com.golemmancy.network;

import com.golemmancy.Golemmancy;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Um aviso da interface (pedido feito, faltam ingredientes...), mostrado dentro da própria tela. */
public record StorageMessagePayload(int containerId, Component message) implements CustomPacketPayload {
    public static final Type<StorageMessagePayload> TYPE = new Type<>(Golemmancy.id("storage_message"));

    public static final StreamCodec<RegistryFriendlyByteBuf, StorageMessagePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, StorageMessagePayload::containerId,
            ComponentSerialization.STREAM_CODEC, StorageMessagePayload::message,
            StorageMessagePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
