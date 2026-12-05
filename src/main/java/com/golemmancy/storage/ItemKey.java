package com.golemmancy.storage;

import net.minecraft.world.item.ItemStack;

/**
 * Um tipo de item (item + componentes, sem a quantidade), para usar como chave em mapas.
 * Dois montes de "espada encantada" diferentes são chaves diferentes.
 */
public final class ItemKey {
    private final ItemStack stack;
    private final int hash;

    private ItemKey(ItemStack stack) {
        this.stack = stack;
        this.hash = ItemStack.hashItemAndComponents(stack);
    }

    public static ItemKey of(ItemStack stack) {
        return new ItemKey(stack.copyWithCount(1));
    }

    /** Um exemplar (quantidade 1). Não modifique. */
    public ItemStack stack() {
        return stack;
    }

    public ItemStack toStack(int count) {
        return stack.copyWithCount(count);
    }

    public boolean matches(ItemStack other) {
        return ItemStack.isSameItemSameComponents(stack, other);
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof ItemKey other && hash == other.hash && ItemStack.isSameItemSameComponents(stack, other.stack);
    }

    @Override
    public int hashCode() {
        return hash;
    }
}
