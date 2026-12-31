package com.golemmancy.network;

import com.golemmancy.Golemmancy;
import com.golemmancy.dev.DevRecipes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.List;

/**
 * Tela → servidor: ação no editor de receitas do desenvolvedor.
 * {@code action}: open (abre o editor), values (volta à tela de valores), save (grava {@code json} como a receita
 * {@code id}), disable (desliga uma receita do mod), restore (apaga o arquivo do desenvolvedor).
 */
public record DevRecipePayload(String action, String id, String json) implements CustomPacketPayload {
    public static final Type<DevRecipePayload> TYPE = new Type<>(Golemmancy.id("dev_recipe"));

    public static final StreamCodec<RegistryFriendlyByteBuf, DevRecipePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, DevRecipePayload::action,
            ByteBufCodecs.STRING_UTF8, DevRecipePayload::id,
            ByteBufCodecs.stringUtf8(262144), DevRecipePayload::json,
            DevRecipePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /**
     * Servidor → cliente: todas as receitas do mod em JSON (com a situação de cada uma), mensagem do rodapé e se é
     * para abrir o editor.
     */
    public record Reply(List<DevRecipes.Entry> entries, String message, boolean open) implements CustomPacketPayload {
        public static final Type<Reply> TYPE = new Type<>(Golemmancy.id("dev_recipe_reply"));

        public static final StreamCodec<RegistryFriendlyByteBuf, Reply> STREAM_CODEC = StreamCodec.composite(
                DevRecipes.Entry.STREAM_CODEC.apply(ByteBufCodecs.list()), Reply::entries,
                ByteBufCodecs.STRING_UTF8, Reply::message,
                ByteBufCodecs.BOOL, Reply::open,
                Reply::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }
}
