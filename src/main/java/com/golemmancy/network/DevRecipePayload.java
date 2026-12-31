package com.golemmancy.network;

import java.util.List;

import com.golemmancy.Golemmancy;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Tela → servidor: ação no editor de receitas da interface de desenvolvedor.
 * {@code action}: open, save, load, delete, clear. {@code kind}: shaped, shapeless, smelting. {@code id}: nome.
 */
public record DevRecipePayload(String action, String kind, String id) implements CustomPacketPayload {
    public static final Type<DevRecipePayload> TYPE = new Type<>(Golemmancy.id("dev_recipe"));

    public static final StreamCodec<RegistryFriendlyByteBuf, DevRecipePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, DevRecipePayload::action,
            ByteBufCodecs.STRING_UTF8, DevRecipePayload::kind,
            ByteBufCodecs.STRING_UTF8, DevRecipePayload::id,
            DevRecipePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /** Servidor → cliente: tipo atual ({@code kind}), receitas salvas e mensagem para o rodapé do editor. */
    public record Reply(String kind, List<String> recipes, String message) implements CustomPacketPayload {
        public static final Type<Reply> TYPE = new Type<>(Golemmancy.id("dev_recipe_reply"));

        public static final StreamCodec<RegistryFriendlyByteBuf, Reply> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, Reply::kind,
                ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), Reply::recipes,
                ByteBufCodecs.STRING_UTF8, Reply::message,
                Reply::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
