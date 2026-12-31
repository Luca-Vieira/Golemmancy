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

        public static Bonuses compute(Set<String> completed) {
            if (completed.isEmpty()) return NONE;
            int farming = 0;
            int production = 0;
            int fluids = 0;
            int mining = 0;
            int logistics = 0;
            int combat = 0;
            for (String id : completed) {
                ResearchNodes.Node node = ResearchNodes.byId(id);
                if (node == null || !node.givesBonus()) continue;
                switch (node.branch()) {
                    case FARMING -> farming++;
                    case PRODUCTION -> production++;
                    case FLUIDS -> fluids++;
                    case MINING -> mining++;
                    case LOGISTICS -> logistics++;
                    case COMBAT -> combat++;
                }
            }
            return new Bonuses(
                    farming * 0.05F + production * 0.06F,
                    fluids * 0.08F,
                    mining * 0.08F,
                    logistics * 2,
                    combat * 0.08F
            );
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
