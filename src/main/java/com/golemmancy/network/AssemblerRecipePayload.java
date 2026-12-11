package com.golemmancy.network;

import com.golemmancy.Golemmancy;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Seleciona uma receita na Montadora de Golems a partir do botão "+" do JEI. */
public record AssemblerRecipePayload(int containerId, ResourceLocation recipeId) implements CustomPacketPayload {
    public static final Type<AssemblerRecipePayload> TYPE = new Type<>(Golemmancy.id("assembler_recipe"));

    public static final StreamCodec<RegistryFriendlyByteBuf, AssemblerRecipePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, AssemblerRecipePayload::containerId,
            ResourceLocation.STREAM_CODEC, AssemblerRecipePayload::recipeId,
            AssemblerRecipePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
