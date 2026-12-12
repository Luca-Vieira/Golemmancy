package com.golemmancy.research;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.golemmancy.network.ResearchSyncPayload;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Progresso da Árvore de Pesquisa salvo no mundo (Overworld), compartilhado pela base e sincronizado
 * com os clientes para o Livro de Pesquisa e Bancadas de Pesquisa.
 */
public class ResearchSavedData extends SavedData {
    private static final String FILE_NAME = "golemmancy_research";

    /** Cache no lado cliente para exibir o Livro de Pesquisa instantaneamente. */
    private static Set<String> clientCompleted = Set.of();

    private final Set<String> completed = new LinkedHashSet<>();

    public ResearchSavedData() {
    }

    public static ResearchSavedData get(ServerLevel level) {
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
                new Factory<>(ResearchSavedData::new, ResearchSavedData::load, null),
                FILE_NAME);
    }

    public Set<String> getCompleted() {
        return Collections.unmodifiableSet(completed);
    }

    public boolean isCompleted(String id) {
        return completed.contains(id);
    }

    public boolean complete(MinecraftServer server, String id) {
        if (!completed.add(id)) return false;
        setDirty();
        syncToAll(server);
        return true;
    }

    public void syncToPlayer(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new ResearchSyncPayload(List.copyOf(completed)));
    }

    public void syncToAll(MinecraftServer server) {
        ResearchSyncPayload payload = new ResearchSyncPayload(List.copyOf(completed));
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            PacketDistributor.sendToPlayer(player, payload);
        }
    }

    public static void setClientCompleted(java.util.List<String> ids) {
        clientCompleted = Set.copyOf(ids);
    }

    public static Set<String> getClientCompleted() {
        return clientCompleted;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (String id : completed) list.add(StringTag.valueOf(id));
        tag.put("Completed", list);
        return tag;
    }

    private static ResearchSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        ResearchSavedData data = new ResearchSavedData();
        ListTag list = tag.getList("Completed", Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            data.completed.add(list.getString(i));
        }
        return data;
    }
}
