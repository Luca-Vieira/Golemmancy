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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Progresso da Árvore de Pesquisa salvo no mundo (Overworld), compartilhado pela base e sincronizado
 * com os clientes. Mantém um cache {@link Bonuses} recalculado somente quando uma pesquisa muda,
 * permitindo aplicar bônus passivos reais na fábrica com custo zero por tick.
 */
public class ResearchSavedData extends SavedData {
    private static final String FILE_NAME = "golemmancy_research";

    /** Bônus passivos acumulados pelas pesquisas concluídas na fábrica. */
    public record Bonuses(float stationSpeedBonus, float fluidSpeedBonus, float miningSpeedBonus,
                          int carryBonus, float combatDamageBonus) {
        public static final Bonuses NONE = new Bonuses(0.0F, 0.0F, 0.0F, 0, 0.0F);

        /** Soma os bônus dos projetos concluídos (cada projeto diz o seu, nos dados). */
        public static Bonuses compute(Set<String> completed) {
            if (completed.isEmpty()) return NONE;
            float station = 0, fluid = 0, mining = 0, combat = 0;
            int carry = 0;
            for (String id : completed) {
                ResearchNodes.Node node = ResearchNodes.byId(id);
                if (node == null) continue;
                Bonuses b = node.bonus();
                station += b.stationSpeedBonus();
                fluid += b.fluidSpeedBonus();
                mining += b.miningSpeedBonus();
                carry += b.carryBonus();
                combat += b.combatDamageBonus();
            }
            return new Bonuses(station, fluid, mining, carry, combat);
        }
    }

    /** Cache no lado cliente para o Livro de Pesquisa e telas. */
    private static Set<String> clientCompleted = Set.of();
    private static Bonuses clientBonuses = Bonuses.NONE;
    /** Cache ultra-leve no servidor, atualizado só em load/complete/uncomplete. */
    private static volatile Bonuses serverBonuses = Bonuses.NONE;

    private final Set<String> completed = new LinkedHashSet<>();

    public ResearchSavedData() {
    }

    public static ResearchSavedData get(ServerLevel level) {
        ServerLevel overworld = level.getServer().overworld();
        ResearchSavedData data = overworld.getDataStorage().computeIfAbsent(
                new Factory<>(ResearchSavedData::createEmpty, ResearchSavedData::load, null),
                FILE_NAME);
        return data;
    }

    /** Mundo sem pesquisa salva: começa do zero (e o cache de bônus também). */
    private static ResearchSavedData createEmpty() {
        serverBonuses = Bonuses.NONE;
        return new ResearchSavedData();
    }

    /**
     * Ao abrir um mundo: carrega a pesquisa dele já no começo. O cache de bônus é estático; sem isto, um
     * mundo novo aberto depois de outro (no mesmo jogo) herdava os bônus do mundo anterior.
     */
    public static void onServerStarted(MinecraftServer server) {
        serverBonuses = Bonuses.compute(get(server.overworld()).completed);
    }

    /** Ao fechar o mundo: zera o cache para não vazar para o próximo. */
    public static void onServerStopped() {
        serverBonuses = Bonuses.NONE;
    }

    public static Bonuses getBonuses(Level level) {
        return level.isClientSide ? clientBonuses : serverBonuses;
    }

    public static Bonuses getClientBonuses() {
        return clientBonuses;
    }

    public Set<String> getCompleted() {
        return Collections.unmodifiableSet(completed);
    }

    public boolean isCompleted(String id) {
        return completed.contains(id);
    }

    public boolean complete(MinecraftServer server, String id) {
        if (!completed.add(id)) return false;
        com.golemmancy.progress.ProgressSavedData.trigger(server.overworld(), "research");
        serverBonuses = Bonuses.compute(completed);
        setDirty();
        syncToAll(server);
        return true;
    }

    /** Comando de dev: conclui todos os projetos de uma vez (uma sincronização só). Devolve quantos eram novos. */
    public int completeAll(MinecraftServer server) {
        int added = 0;
        for (ResearchNodes.Node node : ResearchNodes.all()) {
            if (completed.add(node.id())) added++;
        }
        if (added > 0) {
            com.golemmancy.progress.ProgressSavedData.trigger(server.overworld(), "research");
            serverBonuses = Bonuses.compute(completed);
            setDirty();
            syncToAll(server);
        }
        return added;
    }

    /** Comando de dev: apaga toda a pesquisa feita. Devolve quantos projetos estavam concluídos. */
    public int resetAll(MinecraftServer server) {
        int n = completed.size();
        completed.clear();
        serverBonuses = Bonuses.compute(completed);
        setDirty();
        syncToAll(server);
        return n;
    }

    /** Remove um nó concluído (útil em testes para não vazar bônus para outros cenários). */
    public void uncompleteForTest(MinecraftServer server, String id) {
        if (completed.remove(id)) {
            serverBonuses = Bonuses.compute(completed);
            setDirty();
            syncToAll(server);
        }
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

    public static void setClientCompleted(List<String> ids) {
        clientCompleted = Set.copyOf(ids);
        clientBonuses = Bonuses.compute(clientCompleted);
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
        serverBonuses = Bonuses.compute(data.completed);
        return data;
    }
}
