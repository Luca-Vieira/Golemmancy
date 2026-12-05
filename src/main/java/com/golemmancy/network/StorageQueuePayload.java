package com.golemmancy.network;

import java.util.List;

import com.golemmancy.Golemmancy;
import com.golemmancy.storage.QueueEntry;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** A fila de pedidos da interface, para a aba "Fila" (só é mandada quando muda). */
public record StorageQueuePayload(int containerId, List<QueueEntry> entries) implements CustomPacketPayload {
    public static final Type<StorageQueuePayload> TYPE = new Type<>(Golemmancy.id("storage_queue"));

    public static final StreamCodec<RegistryFriendlyByteBuf, StorageQueuePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, StorageQueuePayload::containerId,
            QueueEntry.STREAM_CODEC.apply(ByteBufCodecs.list()), StorageQueuePayload::entries,
            StorageQueuePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
