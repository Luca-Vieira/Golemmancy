package com.golemmancy.network;

import com.golemmancy.client.structure.StructureOverlay;
import com.golemmancy.item.CommandBatonItem;
import com.golemmancy.structure.MultiblockDefinitions;

import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Mensagens entre servidor e cliente.
 *
 * <p>As mensagens para o cliente chamam {@link StructureOverlay}, que só existe no cliente. O código de
 * dentro das setas só é carregado quando a mensagem chega, o que nunca acontece num servidor dedicado.
 */
public final class ModNetwork {
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(StructureShapesPayload.TYPE, StructureShapesPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> StructureOverlay.setShapes(payload)));
        registrar.playToClient(StructureProblemsPayload.TYPE, StructureProblemsPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> StructureOverlay.setProblems(payload)));
        registrar.playToServer(BatonModePayload.TYPE, BatonModePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> CommandBatonItem.cycleMode(context.player(), payload.direction())));
        registrar.playToServer(BatonClearPayload.TYPE, BatonClearPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> CommandBatonItem.clearSelection(context.player())));
    }

    /** Ao entrar no mundo e a cada /reload: manda as formas dos multiblocos. */
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        StructureShapesPayload payload = StructureShapesPayload.fromDefinitions(MultiblockDefinitions.all());
        event.getRelevantPlayers().forEach(player -> PacketDistributor.sendToPlayer(player, payload));
    }

    private ModNetwork() {}
}
