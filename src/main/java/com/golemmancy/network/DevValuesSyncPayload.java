package com.golemmancy.network;

import java.util.HashMap;
import java.util.Map;

import com.golemmancy.Golemmancy;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Ajustes da interface de desenvolvedor: servidor → cliente (todos) e tela → servidor (salvar). */
public record DevValuesSyncPayload(Map<String, Double> values) implements CustomPacketPayload {
    public static final Type<DevValuesSyncPayload> TYPE = new Type<>(Golemmancy.id("dev_values"));

    private static final StreamCodec<RegistryFriendlyByteBuf, Map<String, Double>> MAP =
            ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.DOUBLE);

    public static final StreamCodec<RegistryFriendlyByteBuf, DevValuesSyncPayload> STREAM_CODEC =
            MAP.map(DevValuesSyncPayload::new, DevValuesSyncPayload::values);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** O mesmo conteúdo, indo da tela para o servidor. */
    public record Save(Map<String, Double> values) implements CustomPacketPayload {
        public static final Type<Save> TYPE = new Type<>(Golemmancy.id("dev_values_save"));

        public static final StreamCodec<RegistryFriendlyByteBuf, Save> STREAM_CODEC = MAP.map(Save::new, Save::values);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
