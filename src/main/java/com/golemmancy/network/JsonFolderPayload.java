package com.golemmancy.network;

import java.util.List;

import com.golemmancy.Golemmancy;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Arquivos de uma pasta de dados, do servidor para o cliente ({@link com.golemmancy.data.SyncedJsonData}). */
public record JsonFolderPayload(String folder, List<String> ids, List<String> jsons) implements CustomPacketPayload {
    public static final Type<JsonFolderPayload> TYPE = new Type<>(Golemmancy.id("json_folder"));

    public static final StreamCodec<ByteBuf, JsonFolderPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, JsonFolderPayload::folder,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), JsonFolderPayload::ids,
            ByteBufCodecs.stringUtf8(262144).apply(ByteBufCodecs.list()), JsonFolderPayload::jsons,
            JsonFolderPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
