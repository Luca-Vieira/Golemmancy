package com.golemmancy.storage;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/**
 * O que um conector aceita guardar, e com que prioridade.
 *
 * <ul>
 *   <li><b>Lista:</b> até {@link #SLOTS} itens. Em "permitir", só eles entram; em "bloquear", entra tudo menos
 *       eles. <b>Lista vazia = entra tudo.</b> Compara só o item (uma espada encantada conta como espada).</li>
 *   <li><b>Prioridade:</b> os itens vão primeiro para os inventários de maior prioridade
 *       (de {@link #MIN_PRIORITY} a {@link #MAX_PRIORITY}; o padrão é 0).</li>
 * </ul>
 * O filtro só vale para <b>guardar</b>: pedidos podem tirar itens de qualquer inventário da rede.
 */
public final class StorageFilter {
    public static final int SLOTS = 27;
    public static final int MIN_PRIORITY = -99;
    public static final int MAX_PRIORITY = 99;

    private final NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private boolean deny;
    private int priority;
    /** Quantos espaços da lista estão ocupados (0 = aceita tudo, sem olhar a lista). */
    private int listed;

    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    public void setItem(int slot, ItemStack stack) {
        if (slot < 0 || slot >= SLOTS) return;
        items.set(slot, stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1));
        recount();
    }

    /** Põe o item no primeiro espaço livre (se ainda não estiver na lista). */
    public void add(ItemStack stack) {
        if (stack.isEmpty()) return;
        for (ItemStack entry : items) if (ItemStack.isSameItem(entry, stack)) return;
        for (int i = 0; i < SLOTS; i++) {
            if (items.get(i).isEmpty()) {
                setItem(i, stack);
                return;
            }
        }
    }

    public void clear() {
        for (int i = 0; i < SLOTS; i++) items.set(i, ItemStack.EMPTY);
        listed = 0;
    }

    private void recount() {
        listed = 0;
        for (ItemStack entry : items) if (!entry.isEmpty()) listed++;
    }

    public boolean isDeny() {
        return deny;
    }

    public void setDeny(boolean deny) {
        this.deny = deny;
    }

    public int priority() {
        return priority;
    }

    public void setPriority(int priority) {
        this.priority = Mth.clamp(priority, MIN_PRIORITY, MAX_PRIORITY);
    }

    /** Este item pode ser guardado aqui? */
    public boolean accepts(ItemStack stack) {
        if (listed == 0) return true;
        boolean found = false;
        for (ItemStack entry : items) {
            if (!entry.isEmpty() && ItemStack.isSameItem(entry, stack)) {
                found = true;
                break;
            }
        }
        return found != deny;
    }

    public boolean isDefault() {
        return listed == 0 && !deny && priority == 0;
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        for (int i = 0; i < SLOTS; i++) {
            if (items.get(i).isEmpty()) continue;
            CompoundTag entry = new CompoundTag();
            entry.putByte("Slot", (byte) i);
            list.add(items.get(i).save(registries, entry));
        }
        tag.put("Items", list);
        if (deny) tag.putBoolean("Deny", true);
        if (priority != 0) tag.putInt("Priority", priority);
        return tag;
    }

    public void load(CompoundTag tag, HolderLookup.Provider registries) {
        clear();
        ListTag list = tag.getList("Items", Tag.TAG_COMPOUND);
        for (int n = 0; n < list.size(); n++) {
            CompoundTag entry = list.getCompound(n);
            int i = entry.getByte("Slot");
            if (i >= 0 && i < SLOTS) items.set(i, ItemStack.parseOptional(registries, entry));
        }
        recount();
        deny = tag.getBoolean("Deny");
        setPriority(tag.getInt("Priority"));
    }
}
