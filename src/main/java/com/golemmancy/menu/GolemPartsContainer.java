package com.golemmancy.menu;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.entity.part.PartSlot;

import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Liga a tela de peças ao golem (no servidor): as peças (posições 0 a 5) e a carga que ele leva
 * (posição {@link #CARRIED_INDEX}). Toda mudança passa por {@link BaseGolem#setPart} e {@link BaseGolem#setCarried}.
 */
public class GolemPartsContainer implements Container {
    /** Posição da carga, logo depois das peças. */
    public static final int CARRIED_INDEX = PartSlot.TOTAL;
    public static final int SIZE = PartSlot.TOTAL + 1;

    private final BaseGolem golem;

    public GolemPartsContainer(BaseGolem golem) {
        this.golem = golem;
    }

    @Override
    public int getContainerSize() {
        return SIZE;
    }

    @Override
    public boolean isEmpty() {
        for (int i = 0; i < PartSlot.TOTAL; i++) {
            if (!golem.getPart(i).isEmpty()) return false;
        }
        return !golem.isCarrying();
    }

    @Override
    public ItemStack getItem(int slot) {
        return slot == CARRIED_INDEX ? golem.getCarried() : golem.getPart(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        if (slot == CARRIED_INDEX) {
            if (!golem.isCarrying() || amount <= 0) return ItemStack.EMPTY;
            ItemStack rest = golem.getCarried().copy();
            ItemStack taken = rest.split(amount);
            golem.setCarried(rest);
            return taken;
        }
        ItemStack part = golem.getPart(slot);
        if (part.isEmpty() || amount <= 0) return ItemStack.EMPTY;
        golem.setPart(slot, ItemStack.EMPTY);
        return part.copy();
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return removeItem(slot, slot == CARRIED_INDEX ? golem.getCarried().getCount() : 1);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (slot == CARRIED_INDEX) {
            golem.setCarried(stack);
            return;
        }
        golem.setPart(slot, stack);
    }

    @Override
    public void setChanged() {
    }

    @Override
    public boolean stillValid(Player player) {
        return golem.isAlive() && player.distanceToSqr(golem) < 8.0 * 8.0;
    }

    @Override
    public void clearContent() {
        for (int i = 0; i < PartSlot.TOTAL; i++) golem.setPart(i, ItemStack.EMPTY);
        golem.setCarried(ItemStack.EMPTY);
    }
}
