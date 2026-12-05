package com.golemmancy.network;

import com.golemmancy.Golemmancy;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

/**
 * Um clique na lista de uma tela de armazenamento.
 *
 * @param item   o item clicado (vazio = espaço vazio)
 * @param action qual {@link com.golemmancy.storage.StorageMenu.Action}
 */
public record StorageActionPayload(int containerId, ItemStack item, int action) implements CustomPacketPayload {
    public static final Type<StorageActionPayload> TYPE = new Type<>(Golemmancy.id("storage_action"));

    public static final StreamCodec<RegistryFriendlyByteBuf, StorageActionPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, StorageActionPayload::containerId,
            ItemStack.OPTIONAL_STREAM_CODEC, StorageActionPayload::item,
            ByteBufCodecs.VAR_INT, StorageActionPayload::action,
            StorageActionPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
