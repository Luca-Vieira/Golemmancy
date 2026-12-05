package com.golemmancy.network;

import java.util.List;

import com.golemmancy.Golemmancy;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

/**
 * Troca a receita desenhada na grade da interface (o cursor fantasma ou o botão "+" do JEI).
 *
 * @param pattern os 9 itens da grade (vazio = espaço vazio)
 * @param crafts  quantos craftings pedir logo em seguida (0 = só desenhar)
 */
public record StoragePatternPayload(int containerId, List<ItemStack> pattern, int crafts) implements CustomPacketPayload {
    public static final Type<StoragePatternPayload> TYPE = new Type<>(Golemmancy.id("storage_pattern"));

    public static final StreamCodec<RegistryFriendlyByteBuf, StoragePatternPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, StoragePatternPayload::containerId,
            ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list(9)), StoragePatternPayload::pattern,
            ByteBufCodecs.VAR_INT, StoragePatternPayload::crafts,
            StoragePatternPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
