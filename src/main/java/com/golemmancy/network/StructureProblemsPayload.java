package com.golemmancy.network;

import java.util.List;

import com.golemmancy.Golemmancy;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * O que falta numa estrutura, para o cliente destacar no mundo por alguns segundos.
 * Listas vazias = apagar os destaques (a estrutura montou).
 *
 * @param controller o controlador da estrutura (se ele sumir, os destaques somem na hora)
 * @param missing    lugares vazios onde falta um bloco
 * @param obstructed lugares com um bloco errado no caminho
 * @param ports      quais dos lugares acima esperam um porto de golem (destacados com outra cor)
 */
public record StructureProblemsPayload(BlockPos controller, List<BlockPos> missing, List<BlockPos> obstructed, List<BlockPos> ports)
        implements CustomPacketPayload {
    public static final Type<StructureProblemsPayload> TYPE = new Type<>(Golemmancy.id("structure_problems"));

    public static final StreamCodec<RegistryFriendlyByteBuf, StructureProblemsPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, StructureProblemsPayload::controller,
            BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list()), StructureProblemsPayload::missing,
            BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list()), StructureProblemsPayload::obstructed,
            BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list()), StructureProblemsPayload::ports,
            StructureProblemsPayload::new);

    public static final StructureProblemsPayload CLEAR = new StructureProblemsPayload(BlockPos.ZERO, List.of(), List.of(), List.of());

    public boolean isEmpty() {
        return missing.isEmpty() && obstructed.isEmpty();
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
