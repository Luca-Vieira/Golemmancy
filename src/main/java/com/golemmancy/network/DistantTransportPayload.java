package com.golemmancy.network;

import com.golemmancy.Golemmancy;
import com.golemmancy.structure.transport.DistantTransportBlockEntity;
import com.golemmancy.structure.transport.DistantTransportMenu;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Mensagem bidirecional da Estação de Transporte Distante:
 * <ul>
 *   <li>Cliente → servidor: salvar endereço/destino, alternar modo Envio/Recebimento ou ciclar destino;</li>
 *   <li>Servidor → cliente: sincronizar endereço e destino atualizados nos campos de texto.</li>
 * </ul>
 */
public record DistantTransportPayload(int containerId, int action, String stationName, String targetName)
        implements CustomPacketPayload {
    public static final int ACTION_SAVE_NAMES = 0;
    public static final int ACTION_TOGGLE_MODE = 1;
    public static final int ACTION_CYCLE_TARGET = 2;
    public static final int ACTION_SYNC_NAMES = 3;

    public static final Type<DistantTransportPayload> TYPE = new Type<>(Golemmancy.id("distant_transport"));

    public static final StreamCodec<ByteBuf, DistantTransportPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, DistantTransportPayload::containerId,
            ByteBufCodecs.VAR_INT, DistantTransportPayload::action,
            ByteBufCodecs.STRING_UTF8, DistantTransportPayload::stationName,
            ByteBufCodecs.STRING_UTF8, DistantTransportPayload::targetName,
            DistantTransportPayload::new);

    @Override
    public Type<DistantTransportPayload> type() {
        return TYPE;
    }

    public static void handleOnServer(DistantTransportPayload payload, ServerPlayer player) {
        if (!(player.containerMenu instanceof DistantTransportMenu menu) || menu.containerId != payload.containerId()
                || !menu.stillValid(player)) {
            return;
        }
        DistantTransportBlockEntity station = menu.getStation();
        if (station == null) return;

        if (payload.action() == ACTION_SAVE_NAMES) {
            station.setNames(payload.stationName(), payload.targetName());
        } else if (payload.action() == ACTION_TOGGLE_MODE) {
            station.toggleMode();
        } else if (payload.action() == ACTION_CYCLE_TARGET) {
            station.cycleTarget();
        }
        PacketDistributor.sendToPlayer(player, new DistantTransportPayload(
                menu.containerId, ACTION_SYNC_NAMES, station.getStationName(), station.getTargetName()));
    }

    public static void handleOnClient(DistantTransportPayload payload, Player player) {
        if (payload.action() == ACTION_SYNC_NAMES
                && player.containerMenu instanceof DistantTransportMenu menu
                && menu.containerId == payload.containerId()) {
            menu.applySyncedNames(payload.stationName(), payload.targetName());
        }
    }
}
