package com.golemmancy.network;

import java.util.List;
import java.util.Optional;

import com.golemmancy.Golemmancy;
import com.golemmancy.structure.MultiblockDefinition;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/**
 * As formas dos multiblocos, do servidor para o cliente. As formas vêm dos arquivos de dados do servidor;
 * o cliente precisa delas para desenhar a silhueta antes de colocar o controlador.
 * Enviado ao entrar no mundo e a cada {@code /reload}.
 */
public record StructureShapesPayload(List<Shape> shapes) implements CustomPacketPayload {
    public static final Type<StructureShapesPayload> TYPE = new Type<>(Golemmancy.id("structure_shapes"));

    /** A forma de uma estrutura: o controlador, os blocos em volta (virada para o norte) e a peça exigida do operador. */
    public record Shape(Block controller, List<MultiblockDefinition.Entry> entries, Optional<Item> operatorPart) {}

    private static final StreamCodec<ByteBuf, MultiblockDefinition.Role> ROLE =
            ByteBufCodecs.VAR_INT.map(
                    i -> i >= 0 && i < MultiblockDefinition.Role.values().length
                            ? MultiblockDefinition.Role.values()[i] : MultiblockDefinition.Role.CASING,
                    Enum::ordinal);

    private static final StreamCodec<RegistryFriendlyByteBuf, MultiblockDefinition.Entry> ENTRY = StreamCodec.composite(
            BlockPos.STREAM_CODEC, MultiblockDefinition.Entry::offset,
            ByteBufCodecs.registry(Registries.BLOCK), MultiblockDefinition.Entry::block,
            ROLE, MultiblockDefinition.Entry::role,
            MultiblockDefinition.Entry::new);

    private static final StreamCodec<RegistryFriendlyByteBuf, Shape> SHAPE = StreamCodec.composite(
            ByteBufCodecs.registry(Registries.BLOCK), Shape::controller,
            ENTRY.apply(ByteBufCodecs.list()), Shape::entries,
            ByteBufCodecs.optional(ByteBufCodecs.registry(Registries.ITEM)), Shape::operatorPart,
            Shape::new);

    public static final StreamCodec<RegistryFriendlyByteBuf, StructureShapesPayload> STREAM_CODEC =
            SHAPE.apply(ByteBufCodecs.list()).map(StructureShapesPayload::new, StructureShapesPayload::shapes);

    public static StructureShapesPayload fromDefinitions(Iterable<MultiblockDefinition> definitions) {
        List<Shape> shapes = new java.util.ArrayList<>();
        for (MultiblockDefinition definition : definitions) {
            shapes.add(new Shape(definition.controller(), definition.entries(), Optional.ofNullable(definition.operatorPart())));
        }
        return new StructureShapesPayload(shapes);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
