package com.golemmancy.progress;

import com.golemmancy.network.ProgressSyncPayload;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Pontos de progresso já alcançados no mundo (como a pesquisa, vale para o mundo todo). Só muda quando um gatilho
 * acontece pela primeira vez; depois disso cada gatilho custa só uma consulta num conjunto.
 */
public class ProgressSavedData extends SavedData {
    private static final String FILE_NAME = "golemmancy_progress";
    private static Set<String> clientDone = Set.of();

    private final Set<String> done = new LinkedHashSet<>();

    public static ProgressSavedData get(ServerLevel level) {
        return level.getServer().overworld().getDataStorage().computeIfAbsent(
                new Factory<>(ProgressSavedData::new, ProgressSavedData::load, null), FILE_NAME);
    }

    /** Avisa que algo aconteceu no mundo; marca os objetivos ligados a esse gatilho. */
    public static void trigger(ServerLevel level, String trigger) {
        List<ProgressMilestones.Milestone> hits = ProgressMilestones.byTrigger(trigger);
        if (hits.isEmpty()) return;
        ProgressSavedData data = get(level);
        boolean changed = false;
        for (ProgressMilestones.Milestone m : hits) {
            if (data.done.add(m.id())) {
                changed = true;
                Component msg = Component.translatable("golemmancy.message.progress", m.title())
                        .withStyle(ChatFormatting.GOLD);
                for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) p.sendSystemMessage(msg);
            }
        }
        if (changed) {
            data.setDirty();
            data.syncToAll(level.getServer());
        }
    }

    public Set<String> getDone() {
        return Collections.unmodifiableSet(done);
    }

    /** Só para testes: apaga o progresso para um cenário começar do zero. */
    public void clearForTest(MinecraftServer server) {
        done.clear();
        setDirty();
        syncToAll(server);
    }

    public void syncToPlayer(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, new ProgressSyncPayload(List.copyOf(done)));
    }

    public void syncToAll(MinecraftServer server) {
        PacketDistributor.sendToAllPlayers(new ProgressSyncPayload(List.copyOf(done)));
    }

    public static void setClientDone(List<String> ids) {
        clientDone = Set.copyOf(ids);
    }

    public static Set<String> getClientDone() {
        return clientDone;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (String id : done) list.add(StringTag.valueOf(id));
        tag.put("Done", list);
        return tag;
    }

    private static ProgressSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        ProgressSavedData data = new ProgressSavedData();
        for (Tag t : tag.getList("Done", Tag.TAG_STRING)) data.done.add(t.getAsString());
        return data;
    }
}
