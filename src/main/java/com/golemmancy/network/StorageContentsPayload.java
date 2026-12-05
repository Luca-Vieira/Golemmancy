package com.golemmancy.network;

import java.util.List;

import com.golemmancy.Golemmancy;
import com.golemmancy.storage.StorageEntry;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** A lista de itens de uma tela de armazenamento aberta (só é enviada quando muda). */
public record StorageContentsPayload(int containerId, List<StorageEntry> entries) implements CustomPacketPayload {
    public static final Type<StorageContentsPayload> TYPE = new Type<>(Golemmancy.id("storage_contents"));

    public static final StreamCodec<RegistryFriendlyByteBuf, StorageContentsPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, StorageContentsPayload::containerId,
            StorageEntry.STREAM_CODEC.apply(ByteBufCodecs.list()), StorageContentsPayload::entries,
            StorageContentsPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
