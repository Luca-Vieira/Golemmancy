package com.golemmancy.network;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.golemmancy.Golemmancy;
import com.golemmancy.dev.DevValues;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Servidor → cliente: abre (ou atualiza) a tela de valores do desenvolvedor, com a lista de valores (padrões e
 * limites), os ajustes atuais e uma mensagem para o rodapé.
 */
public record DevOpenPayload(List<DevValues.Entry> entries, Map<String, Double> values, String message)
        implements CustomPacketPayload {
    public static final Type<DevOpenPayload> TYPE = new Type<>(Golemmancy.id("dev_open"));

    private static final StreamCodec<RegistryFriendlyByteBuf, DevValues.Entry> ENTRY = StreamCodec.of(
            (buf, e) -> {
                buf.writeUtf(e.key());
                buf.writeUtf(e.category());
                buf.writeBoolean(e.kind() == DevValues.Kind.INT);
                buf.writeDouble(e.def());
                buf.writeDouble(e.min());
                buf.writeDouble(e.max());
            },
            buf -> new DevValues.Entry(buf.readUtf(), buf.readUtf(),
                    buf.readBoolean() ? DevValues.Kind.INT : DevValues.Kind.DECIMAL,
                    buf.readDouble(), buf.readDouble(), buf.readDouble()));

    public static final StreamCodec<RegistryFriendlyByteBuf, DevOpenPayload> STREAM_CODEC = StreamCodec.composite(
            ENTRY.apply(ByteBufCodecs.list()), DevOpenPayload::entries,
            ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.DOUBLE), DevOpenPayload::values,
            ByteBufCodecs.STRING_UTF8, DevOpenPayload::message,
            DevOpenPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
