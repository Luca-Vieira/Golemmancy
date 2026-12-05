package com.golemmancy.storage;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/** Uma linha da tela de armazenamento: um tipo de item e quanto existe dele. */
public record StorageEntry(ItemStack item, long count) {
    public static final StreamCodec<RegistryFriendlyByteBuf, StorageEntry> STREAM_CODEC = StreamCodec.composite(
            ItemStack.STREAM_CODEC, StorageEntry::item,
            ByteBufCodecs.VAR_LONG, StorageEntry::count,
            StorageEntry::new);
}
