package com.golemmancy.network;

import java.util.List;

import com.golemmancy.Golemmancy;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Sincroniza os pontos de progresso alcançados para o cliente (aba Progresso do Livro). */
public record ProgressSyncPayload(List<String> done) implements CustomPacketPayload {
    public static final Type<ProgressSyncPayload> TYPE = new Type<>(Golemmancy.id("progress_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ProgressSyncPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), ProgressSyncPayload::done,
            ProgressSyncPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
