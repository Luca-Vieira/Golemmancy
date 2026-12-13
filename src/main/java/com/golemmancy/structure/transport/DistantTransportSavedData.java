package com.golemmancy.structure.transport;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * Registro global de estações de Transporte Distante e caixa de correio persistida no mundo (Overworld).
 * Permite enviar lotes mesmo para chunks descarregados ou outras dimensões sem nenhuma entidade voando:
 * os itens ficam guardados no correio do endereço de destino até a estação receptora puxá-los.
 */
public class DistantTransportSavedData extends SavedData {
    private static final String FILE_NAME = "golemmancy_distant_transport";

    /** Máximo de pilhas pendentes no correio por endereço (regra: cheio = parar e esperar). */
    public static final int MAX_MAIL_STACKS = 27;

    public record StationEntry(String name, String dimensionId, BlockPos pos) {}

    private final Map<String, StationEntry> stations = new LinkedHashMap<>();
    private final Map<String, List<ItemStack>> mailbox = new LinkedHashMap<>();

    public DistantTransportSavedData() {
    }

    public static DistantTransportSavedData get(ServerLevel level) {
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
                new Factory<>(DistantTransportSavedData::new, DistantTransportSavedData::load, null),
                FILE_NAME);
    }

    public static String normalizeKey(@Nullable String raw) {
        if (raw == null) return "";
        return raw.trim().toLowerCase(Locale.ROOT);
    }

    public static String sanitizeName(@Nullable String raw) {
        if (raw == null) return "";
        String cleaned = raw.trim();
        return cleaned.length() > 24 ? cleaned.substring(0, 24) : cleaned;
    }

    /** Registra (ou renomeia) uma estação formada nas coordenadas indicadas. */
    public void registerStation(String rawName, ServerLevel level, BlockPos pos) {
        String dim = level.dimension().location().toString();
        boolean changed = removeByLocation(dim, pos);
        String name = sanitizeName(rawName);
        if (!name.isEmpty()) {
            stations.put(normalizeKey(name), new StationEntry(name, dim, pos.immutable()));
            changed = true;
        }
        if (changed) setDirty();
    }

    /** Remove o registro da estação ao ser desmontada ou quebrada (nunca ao descarregar chunk). */
    public void unregisterStation(ServerLevel level, BlockPos pos) {
        String dim = level.dimension().location().toString();
        if (removeByLocation(dim, pos)) {
            setDirty();
        }
    }

    private boolean removeByLocation(String dim, BlockPos pos) {
        boolean removed = false;
        Iterator<Map.Entry<String, StationEntry>> it = stations.entrySet().iterator();
        while (it.hasNext()) {
            StationEntry e = it.next().getValue();
            if (e.dimensionId().equals(dim) && e.pos().equals(pos)) {
                it.remove();
                removed = true;
            }
        }
        return removed;
    }

    /** Nomes conhecidos de todas as estações registradas, ordenados alfabeticamente. */
    public List<String> listNames() {
        List<String> names = new ArrayList<>(stations.size());
        for (StationEntry e : stations.values()) {
            names.add(e.name());
        }
        names.sort(Comparator.comparing(s -> s.toLowerCase(Locale.ROOT)));
        return names;
    }

    @Nullable
    public StationEntry getStation(String rawName) {
        String key = normalizeKey(rawName);
        return key.isEmpty() ? null : stations.get(key);
    }

    public boolean canAcceptMail(String rawAddress) {
        String key = normalizeKey(rawAddress);
        if (key.isEmpty()) return false;
        List<ItemStack> stacks = mailbox.get(key);
        return stacks == null || stacks.size() < MAX_MAIL_STACKS;
    }

    public int getPendingItemCount(String rawAddress) {
        String key = normalizeKey(rawAddress);
        if (key.isEmpty()) return 0;
        List<ItemStack> stacks = mailbox.get(key);
        if (stacks == null) return 0;
        int total = 0;
        for (ItemStack s : stacks) total += s.getCount();
        return total;
    }

    /**
     * Enfileira um stack no correio do endereço de destino, mesclando pilhas compatíveis primeiro.
     * Retorna a sobra que não coube (vazia se entrou tudo).
     */
    public ItemStack enqueueMail(String rawAddress, ItemStack stack) {
        String key = normalizeKey(rawAddress);
        if (key.isEmpty() || stack.isEmpty()) return stack;
        List<ItemStack> list = mailbox.computeIfAbsent(key, k -> new ArrayList<>());
        ItemStack remaining = stack.copy();

        for (ItemStack existing : list) {
            if (remaining.isEmpty()) break;
            if (ItemStack.isSameItemSameComponents(existing, remaining)) {
                int space = existing.getMaxStackSize() - existing.getCount();
                if (space > 0) {
                    int move = Math.min(space, remaining.getCount());
                    existing.grow(move);
                    remaining.shrink(move);
                    setDirty();
                }
            }
        }

        while (!remaining.isEmpty() && list.size() < MAX_MAIL_STACKS) {
            int move = Math.min(remaining.getMaxStackSize(), remaining.getCount());
            list.add(remaining.copyWithCount(move));
            remaining.shrink(move);
            setDirty();
        }
        return remaining;
    }

    /** Retira do correio do endereço indicado o máximo que couber no inventário de saída da estação receptora. */
    public int dequeueToHandler(String rawAddress, IItemHandler target) {
        String key = normalizeKey(rawAddress);
        if (key.isEmpty()) return 0;
        List<ItemStack> list = mailbox.get(key);
        if (list == null || list.isEmpty()) return 0;

        int movedTotal = 0;
        Iterator<ItemStack> it = list.iterator();
        while (it.hasNext()) {
            ItemStack mail = it.next();
            if (mail.isEmpty()) {
                it.remove();
                continue;
            }
            int before = mail.getCount();
            ItemStack leftover = ItemHandlerHelper.insertItemStacked(target, mail.copy(), false);
            int moved = before - leftover.getCount();
            if (moved > 0) {
                movedTotal += moved;
                if (leftover.isEmpty()) {
                    it.remove();
                } else {
                    mail.setCount(leftover.getCount());
                }
            }
        }
        if (list.isEmpty()) {
            mailbox.remove(key);
        }
        if (movedTotal > 0) {
            setDirty();
        }
        return movedTotal;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag stationList = new ListTag();
        for (StationEntry e : stations.values()) {
            CompoundTag st = new CompoundTag();
            st.putString("Name", e.name());
            st.putString("Dim", e.dimensionId());
            st.putLong("Pos", e.pos().asLong());
            stationList.add(st);
        }
        tag.put("Stations", stationList);

        ListTag mailGroups = new ListTag();
        for (var entry : mailbox.entrySet()) {
            if (entry.getValue().isEmpty()) continue;
            CompoundTag group = new CompoundTag();
            group.putString("Key", entry.getKey());
            ListTag itemsTag = new ListTag();
            for (ItemStack s : entry.getValue()) {
                if (!s.isEmpty()) {
                    itemsTag.add(s.saveOptional(registries));
                }
            }
            group.put("Items", itemsTag);
            mailGroups.add(group);
        }
        tag.put("Mailbox", mailGroups);
        return tag;
    }

    private static DistantTransportSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        DistantTransportSavedData data = new DistantTransportSavedData();
        ListTag stationList = tag.getList("Stations", Tag.TAG_COMPOUND);
        for (int i = 0; i < stationList.size(); i++) {
            CompoundTag st = stationList.getCompound(i);
            String name = sanitizeName(st.getString("Name"));
            String dim = st.getString("Dim");
            BlockPos pos = BlockPos.of(st.getLong("Pos"));
            if (!name.isEmpty() && !dim.isEmpty()) {
                data.stations.put(normalizeKey(name), new StationEntry(name, dim, pos));
            }
        }

        ListTag mailGroups = tag.getList("Mailbox", Tag.TAG_COMPOUND);
        for (int i = 0; i < mailGroups.size(); i++) {
            CompoundTag group = mailGroups.getCompound(i);
            String key = normalizeKey(group.getString("Key"));
            if (key.isEmpty()) continue;
            ListTag itemsTag = group.getList("Items", Tag.TAG_COMPOUND);
            List<ItemStack> list = new ArrayList<>();
            for (int j = 0; j < itemsTag.size(); j++) {
                ItemStack stack = ItemStack.parseOptional(registries, itemsTag.getCompound(j));
                if (!stack.isEmpty()) list.add(stack);
            }
            if (!list.isEmpty()) {
                data.mailbox.put(key, list);
            }
        }
        return data;
    }
}
