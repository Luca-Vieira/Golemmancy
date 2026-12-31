package com.golemmancy.network;

import java.util.List;

import com.golemmancy.Golemmancy;
import com.golemmancy.dev.DevData;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Tela → servidor: ação na página "Progressão" do desenvolvedor. {@code action}: open, save (grava {@code json}
 * como a entrada {@code id} da aba {@code tab}) ou restore (volta ao original do mod).
 */
public record DevDataPayload(String action, String tab, String id, String json) implements CustomPacketPayload {
    public static final Type<DevDataPayload> TYPE = new Type<>(Golemmancy.id("dev_data"));

    public static final StreamCodec<RegistryFriendlyByteBuf, DevDataPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, DevDataPayload::action,
            ByteBufCodecs.STRING_UTF8, DevDataPayload::tab,
            ByteBufCodecs.STRING_UTF8, DevDataPayload::id,
            ByteBufCodecs.stringUtf8(65536), DevDataPayload::json,
            DevDataPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** Servidor → cliente: todas as entradas, a mensagem do rodapé e se é para abrir a página. */
    public record Reply(List<DevData.Entry> entries, String message, boolean open) implements CustomPacketPayload {
        public static final Type<Reply> TYPE = new Type<>(Golemmancy.id("dev_data_reply"));

        public static final StreamCodec<RegistryFriendlyByteBuf, Reply> STREAM_CODEC = StreamCodec.composite(
                DevData.Entry.STREAM_CODEC.apply(ByteBufCodecs.list()), Reply::entries,
                ByteBufCodecs.STRING_UTF8, Reply::message,
                ByteBufCodecs.BOOL, Reply::open,
                Reply::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
