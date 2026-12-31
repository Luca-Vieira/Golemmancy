package com.golemmancy.structure.mother;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Uma Golem Mãe acordada por jogador (D91, 31/12/2026): guarda quem acordou cada Mãe viva. Um jogador só acorda
 * outra depois que a dele for vencida ou sumir. Fica no mundo principal (vale para todas as dimensões).
 */
public class MotherOwners extends SavedData {
    private static final String NAME = "golemmancy_mother_owners";
    /** Dono → Mãe viva. */
    private final Map<UUID, UUID> alive = new HashMap<>();

    public static MotherOwners get(ServerLevel level) {
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
                new Factory<>(MotherOwners::new, MotherOwners::load, null), NAME);
    }

    /** A Mãe viva deste jogador, ou {@code null}. */
    @Nullable
    public UUID motherOf(UUID owner) {
        return alive.get(owner);
    }

    public void set(UUID owner, UUID mother) {
        alive.put(owner, mother);
        setDirty();
    }

    /** A Mãe morreu ou sumiu: o dono pode acordar outra. */
    public void release(UUID owner, UUID mother) {
        if (mother.equals(alive.get(owner))) {
            alive.remove(owner);
            setDirty();
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag map = new CompoundTag();
        alive.forEach((owner, mother) -> map.putUUID(owner.toString(), mother));
        tag.put("Alive", map);
        return tag;
    }

    private static MotherOwners load(CompoundTag tag, HolderLookup.Provider registries) {
        MotherOwners data = new MotherOwners();
        CompoundTag map = tag.getCompound("Alive");
        for (String key : map.getAllKeys()) {
            try {
                data.alive.put(UUID.fromString(key), map.getUUID(key));
            } catch (IllegalArgumentException ignored) {
                // chave estragada: ignora
            }
        }
        return data;
    }
}
