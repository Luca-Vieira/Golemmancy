package com.golemmancy.logistics;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * O filtro de um ponto da rota (coleta ou entrega), editado pela Batuta.
 *
 * <ul>
 *   <li><b>Lista:</b> até {@link #MAX_SLOTS} itens. Em "permitir", só eles passam; em "bloquear", passa tudo
 *       menos eles. <b>Lista vazia = tudo passa.</b></li>
 *   <li><b>Quantidade:</b>
 *     <ul>
 *       <li>livre;</li>
 *       <li><b>por viagem:</b> leva no máximo X de cada vez;</li>
 *       <li><b>guardar X:</b> no ponto de coleta, <i>deixa</i> X na origem; no ponto de entrega,
 *           <i>mantém</i> no máximo X no destino.</li>
 *     </ul>
 *   </li>
 * </ul>
 * Por enquanto o filtro compara só o item (o filtro por encantamento, durabilidade, nome e grupo vem
 * com os golems avançados).
 */
public final class PointFilter {
    public static final int MAX_SLOTS = 9;
    public static final int MAX_AMOUNT = 9999;

    public enum Mode { ALLOW, DENY }

    public enum Amount { NONE, PER_TRIP, KEEP }

    private final NonNullList<ItemStack> items = NonNullList.withSize(MAX_SLOTS, ItemStack.EMPTY);
    private Mode mode = Mode.ALLOW;
    private Amount amountMode = Amount.NONE;
    private int amount = 16;

    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1));
    }

    public Mode mode() {
        return mode;
    }

    public void setMode(Mode mode) {
        this.mode = mode;
    }

    public Amount amountMode() {
        return amountMode;
    }

    public void setAmountMode(Amount amountMode) {
        this.amountMode = amountMode;
    }

    public int amount() {
        return amount;
    }

    public void setAmount(int amount) {
        this.amount = Math.max(1, Math.min(MAX_AMOUNT, amount));
    }

    public void clear() {
        for (int i = 0; i < MAX_SLOTS; i++) items.set(i, ItemStack.EMPTY);
    }

    /** O item passa pela lista? Só olha os primeiros {@code usableSlots} espaços (os que o golem consegue usar). */
    public boolean matches(ItemStack stack, int usableSlots) {
        boolean anyListed = false;
        boolean listed = false;
        for (int i = 0; i < Math.min(usableSlots, MAX_SLOTS); i++) {
            ItemStack entry = items.get(i);
            if (entry.isEmpty()) continue;
            anyListed = true;
            if (ItemStack.isSameItem(entry, stack)) {
                listed = true;
                break;
            }
        }
        if (!anyListed) return true;
        return mode == Mode.ALLOW ? listed : !listed;
    }

    /** Limite "por viagem" (ou o máximo se não houver). */
    public int perTripLimit() {
        return amountMode == Amount.PER_TRIP ? amount : Integer.MAX_VALUE;
    }

    public boolean isDefault() {
        if (mode != Mode.ALLOW || amountMode != Amount.NONE) return false;
        for (ItemStack stack : items) if (!stack.isEmpty()) return false;
        return true;
    }

    /** Quantos deste item há no inventário. */
    public static int count(IItemHandler inventory, ItemStack like) {
        int total = 0;
        for (int i = 0; i < inventory.getSlots(); i++) {
            ItemStack stack = inventory.getStackInSlot(i);
            if (ItemStack.isSameItemSameComponents(stack, like)) total += stack.getCount();
        }
        return total;
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        for (int i = 0; i < MAX_SLOTS; i++) {
            if (items.get(i).isEmpty()) continue;
            CompoundTag entry = new CompoundTag();
            entry.putByte("Slot", (byte) i);
            list.add(items.get(i).save(registries, entry));
        }
        tag.put("Items", list);
        tag.putString("Mode", mode.name());
        tag.putString("AmountMode", amountMode.name());
        tag.putInt("Amount", amount);
        return tag;
    }

    public static PointFilter load(CompoundTag tag, HolderLookup.Provider registries) {
        PointFilter filter = new PointFilter();
        ListTag list = tag.getList("Items", Tag.TAG_COMPOUND);
        for (int n = 0; n < list.size(); n++) {
            CompoundTag entry = list.getCompound(n);
            int i = entry.getByte("Slot");
            if (i >= 0 && i < MAX_SLOTS) filter.items.set(i, ItemStack.parseOptional(registries, entry));
        }
        try {
            filter.mode = Mode.valueOf(tag.getString("Mode"));
            filter.amountMode = Amount.valueOf(tag.getString("AmountMode"));
        } catch (IllegalArgumentException ignored) {
            // Valor desconhecido: fica o padrão.
        }
        filter.setAmount(tag.contains("Amount") ? tag.getInt("Amount") : 16);
        return filter;
    }
}
