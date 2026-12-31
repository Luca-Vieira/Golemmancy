package com.golemmancy.network;

import com.golemmancy.client.structure.StructureOverlay;
import com.golemmancy.item.CommandBatonItem;
import com.golemmancy.research.ResearchSavedData;
import com.golemmancy.storage.StorageInterfaceMenu;
import com.golemmancy.storage.StorageMenu;
import com.golemmancy.structure.MultiblockDefinitions;
import com.golemmancy.structure.assembler.GolemAssemblerMenu;
import com.golemmancy.structure.table.AdvancedTableMenu;

import net.minecraft.server.level.ServerPlayer;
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
        registrar.playToClient(JsonFolderPayload.TYPE, JsonFolderPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> com.golemmancy.data.SyncedJsonData.acceptFromServer(payload)));
        registrar.playToClient(StructureShapesPayload.TYPE, StructureShapesPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> StructureOverlay.setShapes(payload)));
        registrar.playToClient(StructureProblemsPayload.TYPE, StructureProblemsPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> StructureOverlay.setProblems(payload)));
        registrar.playToClient(ResearchSyncPayload.TYPE, ResearchSyncPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> ResearchSavedData.setClientCompleted(payload.completed())));
        registrar.playToClient(ProgressSyncPayload.TYPE, ProgressSyncPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> com.golemmancy.progress.ProgressSavedData.setClientDone(payload.done())));
        // Interface de desenvolvedor (/golemmancy dev).
        registrar.playToClient(DevValuesSyncPayload.TYPE, DevValuesSyncPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> com.golemmancy.dev.DevValues.setClientOverrides(payload.values())));
        registrar.playToServer(DevValuesSyncPayload.Save.TYPE, DevValuesSyncPayload.Save.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer p) com.golemmancy.dev.DevAccess.handleSave(p, payload.values());
                }));
        registrar.playToClient(DevOpenPayload.TYPE, DevOpenPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> com.golemmancy.client.dev.DevClient.openValues(payload)));
        registrar.playToServer(DevRecipePayload.TYPE, DevRecipePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer p) com.golemmancy.dev.DevAccess.handleRecipe(p, payload);
                }));
        registrar.playToServer(DevDataPayload.TYPE, DevDataPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer p) com.golemmancy.dev.DevAccess.handleData(p, payload);
                }));
        registrar.playToClient(DevDataPayload.Reply.TYPE, DevDataPayload.Reply.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> com.golemmancy.client.dev.DevClient.dataReply(payload)));
        registrar.playToClient(DevRecipePayload.Reply.TYPE, DevRecipePayload.Reply.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> com.golemmancy.client.dev.DevClient.recipeReply(payload)));
        registrar.playToServer(BatonModePayload.TYPE, BatonModePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> CommandBatonItem.cycleMode(context.player(), payload.direction())));
        registrar.playToServer(BatonClearPayload.TYPE, BatonClearPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> CommandBatonItem.clearSelection(context.player())));
        // A lista da tela de armazenamento vai para o menu aberto (o menu existe nos dois lados).
        registrar.playToClient(StorageContentsPayload.TYPE, StorageContentsPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player().containerMenu instanceof StorageMenu menu && menu.containerId == payload.containerId()) {
                        menu.setEntries(payload.entries());
                    }
                }));
        registrar.playToClient(StorageQueuePayload.TYPE, StorageQueuePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player().containerMenu instanceof StorageInterfaceMenu menu && menu.containerId == payload.containerId()) {
                        menu.setQueue(payload.entries());
                    }
                }));
        registrar.playToClient(StorageMessagePayload.TYPE, StorageMessagePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player().containerMenu instanceof StorageInterfaceMenu menu && menu.containerId == payload.containerId()) {
                        menu.showMessage(payload.message());
                    }
                }));
        registrar.playToServer(StoragePatternPayload.TYPE, StoragePatternPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player && player.containerMenu instanceof StorageInterfaceMenu menu
                            && menu.containerId == payload.containerId() && menu.stillValid(player)) {
                        menu.applyPattern(player, payload.pattern(), payload.crafts());
                    }
                }));
        registrar.playToServer(StorageActionPayload.TYPE, StorageActionPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player && player.containerMenu instanceof StorageMenu menu
                            && menu.containerId == payload.containerId() && menu.stillValid(player)) {
                        menu.handleAction(player, payload.item(), StorageMenu.Action.byId(payload.action()));
                    }
                }));
        registrar.playToServer(TablePatternPayload.TYPE, TablePatternPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player && player.containerMenu instanceof AdvancedTableMenu menu
                            && menu.containerId == payload.containerId() && menu.stillValid(player)) {
                        menu.applyPattern(payload.pattern());
                    }
                }));
        registrar.playToServer(TableAdvancedRecipePayload.TYPE, TableAdvancedRecipePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player && player.containerMenu instanceof AdvancedTableMenu menu
                            && menu.containerId == payload.containerId() && menu.stillValid(player)) {
                        menu.selectAdvancedRecipe(payload.recipeId());
                    }
                }));
        registrar.playToServer(AssemblerRecipePayload.TYPE, AssemblerRecipePayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player && player.containerMenu instanceof GolemAssemblerMenu menu
                            && menu.containerId == payload.containerId() && menu.stillValid(player)) {
                        menu.selectRecipe(payload.recipeId());
                    }
                }));
        registrar.playToServer(GolemSettingsPayload.TYPE, GolemSettingsPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        GolemSettingsPayload.handle(payload, player);
                    }
                }));
        registrar.playToServer(ControlChairPayload.TYPE, ControlChairPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        ControlChairPayload.handle(payload, player);
                    }
                }));
        registrar.playToServer(ProgramEditPayload.TYPE, ProgramEditPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        ProgramEditPayload.handle(payload, player);
                    }
                }));
        registrar.playBidirectional(DistantTransportPayload.TYPE, DistantTransportPayload.STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> {
                    if (context.player() instanceof ServerPlayer player) {
                        DistantTransportPayload.handleOnServer(payload, player);
                    } else {
                        DistantTransportPayload.handleOnClient(payload, context.player());
                    }
                }));
    }

    /** Ao entrar no mundo e a cada /reload: manda as formas dos multiblocos e o progresso de pesquisa. */
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        StructureShapesPayload payload = StructureShapesPayload.fromDefinitions(MultiblockDefinitions.all());
        var folders = com.golemmancy.data.SyncedJsonData.payloads();
        event.getRelevantPlayers().forEach(player -> {
            // As pastas de dados vão primeiro: o progresso de pesquisa e do Livro usa as listas delas.
            for (var f : folders) PacketDistributor.sendToPlayer(player, f);
            PacketDistributor.sendToPlayer(player, payload);
            ResearchSavedData.get(player.serverLevel()).syncToPlayer(player);
            com.golemmancy.progress.ProgressSavedData.get(player.serverLevel()).syncToPlayer(player);
        });
    }

    private ModNetwork() {}
}
