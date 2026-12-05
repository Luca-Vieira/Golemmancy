package com.golemmancy.storage;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Contas com inventários: contar, tirar e guardar um tipo de item. */
public final class StorageUtil {
    /** Soma o conteúdo do inventário no mapa. */
    public static void count(IItemHandler handler, Map<ItemKey, Long> into) {
        for (int i = 0; i < handler.getSlots(); i++) {
            ItemStack stack = handler.getStackInSlot(i);
            if (!stack.isEmpty()) into.merge(ItemKey.of(stack), (long) stack.getCount(), Long::sum);
        }
    }

    /** Quantos itens deste tipo o inventário tem. */
    public static int count(IItemHandler handler, ItemKey key) {
        int total = 0;
        for (int i = 0; i < handler.getSlots(); i++) {
            ItemStack stack = handler.getStackInSlot(i);
            if (!stack.isEmpty() && key.matches(stack)) total += stack.getCount();
        }
        return total;
    }

    /** Tira até {@code amount} itens deste tipo (no máximo um monte). */
    public static ItemStack extract(IItemHandler handler, ItemKey key, int amount, boolean simulate) {
        amount = Math.min(amount, key.stack().getMaxStackSize());
        ItemStack result = ItemStack.EMPTY;
        for (int i = 0; i < handler.getSlots() && amount > 0; i++) {
            ItemStack stack = handler.getStackInSlot(i);
            if (stack.isEmpty() || !key.matches(stack)) continue;
            ItemStack got = handler.extractItem(i, amount, simulate);
            if (got.isEmpty()) continue;
            if (result.isEmpty()) result = got.copy();
            else result.grow(got.getCount());
            amount -= got.getCount();
        }
        return result;
    }

    /** Guarda o que couber (juntando primeiro nos montes iguais). Devolve o que sobrou. */
    public static ItemStack insert(IItemHandler handler, ItemStack stack, boolean simulate) {
        return ItemHandlerHelper.insertItemStacked(handler, stack, simulate);
    }

    /** Lista de linhas para a tela. */
    public static List<StorageEntry> toEntries(Map<ItemKey, Long> contents) {
        List<StorageEntry> list = new ArrayList<>(contents.size());
        contents.forEach((key, count) -> list.add(new StorageEntry(key.stack(), count)));
        return list;
    }

    private StorageUtil() {}
}
