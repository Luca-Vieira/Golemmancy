package com.golemmancy.network;

import com.golemmancy.Golemmancy;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Cliente → servidor: o jogador girou a rodinha com Shift segurando a Batuta (+1 ou -1). */
public record BatonModePayload(int direction) implements CustomPacketPayload {
    public static final Type<BatonModePayload> TYPE = new Type<>(Golemmancy.id("baton_mode"));

    public static final StreamCodec<RegistryFriendlyByteBuf, BatonModePayload> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.<RegistryFriendlyByteBuf>cast().map(BatonModePayload::new, BatonModePayload::direction);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
