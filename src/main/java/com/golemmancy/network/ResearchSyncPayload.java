package com.golemmancy.network;

import java.util.List;

import com.golemmancy.Golemmancy;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Sincroniza as pesquisas já concluídas do servidor para o cliente (Livro de Pesquisa). */
public record ResearchSyncPayload(List<String> completed) implements CustomPacketPayload {
    public static final Type<ResearchSyncPayload> TYPE = new Type<>(Golemmancy.id("research_sync"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ResearchSyncPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), ResearchSyncPayload::completed,
            ResearchSyncPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
