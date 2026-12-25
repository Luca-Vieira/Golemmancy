package com.golemmancy.network;

import com.golemmancy.Golemmancy;
import com.golemmancy.control.ControlChairBlockEntity;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** Comando remoto enviado pela tela da Cadeira de Controle ao servidor (§3.8). */
public record ControlChairPayload(BlockPos chairPos, int actionId, float yawDeg) implements CustomPacketPayload {
    public static final Type<ControlChairPayload> TYPE = new Type<>(Golemmancy.id("control_chair"));

    public static final StreamCodec<ByteBuf, ControlChairPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, ControlChairPayload::chairPos,
            ByteBufCodecs.VAR_INT, ControlChairPayload::actionId,
            ByteBufCodecs.FLOAT, ControlChairPayload::yawDeg,
            ControlChairPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ControlChairPayload payload, ServerPlayer player) {
        if (player.level().getBlockEntity(payload.chairPos()) instanceof ControlChairBlockEntity chair) {
            chair.executeCommand(player, ControlChairBlockEntity.Action.byId(payload.actionId()), payload.yawDeg());
        }
    }
}
