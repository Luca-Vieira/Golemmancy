package com.golemmancy.network;

import com.golemmancy.Golemmancy;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Seleciona uma receita avançada (líquido/energia) na Mesa Avançada a partir do botão "+" do JEI. */
public record TableAdvancedRecipePayload(int containerId, ResourceLocation recipeId) implements CustomPacketPayload {
    public static final Type<TableAdvancedRecipePayload> TYPE = new Type<>(Golemmancy.id("table_advanced_recipe"));

    public static final StreamCodec<RegistryFriendlyByteBuf, TableAdvancedRecipePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, TableAdvancedRecipePayload::containerId,
            ResourceLocation.STREAM_CODEC, TableAdvancedRecipePayload::recipeId,
            TableAdvancedRecipePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
