package com.golemmancy.storage;

import java.util.Map;

import javax.annotation.Nullable;

import com.golemmancy.registry.ModMenus;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;

/** Tela das Prateleiras: o jogador está na frente delas, então pega e guarda direto. */
public class ShelfMenu extends StorageMenu {
    public static final int ROWS = 6;

    @Nullable private final ShelfBlockEntity shelf;
    private final BlockPos pos;

    /** Servidor. */
    public ShelfMenu(int containerId, Inventory inventory, ShelfBlockEntity shelf) {
        super(ModMenus.SHELF.get(), containerId, inventory);
        this.shelf = shelf;
        this.pos = shelf.getBlockPos();
        addPlayerInventory(inventory);
    }

    /** Cliente. */
    public ShelfMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        super(ModMenus.SHELF.get(), containerId, inventory);
        this.shelf = null;
        this.pos = buf.readBlockPos();
        addPlayerInventory(inventory);
    }

    @Override
    public int gridRows() {
        return ROWS;
    }

    @Override
    public String hintKey() {
        return "golemmancy.screen.storage.hint.shelf";
    }

    @Nullable
    private IItemHandler storage() {
        return shelf == null || shelf.isRemoved() ? null : shelf.getStorage();
    }

    @Override
    protected Map<ItemKey, Long> computeContents() {
        Map<ItemKey, Long> contents = newContents();
        IItemHandler storage = storage();
        if (storage != null) StorageUtil.count(storage, contents);
        return contents;
    }

    @Override
    public void handleAction(ServerPlayer player, ItemStack item, Action action) {
        IItemHandler storage = storage();
        if (storage == null) return;
        switch (action) {
            case TAKE_STACK, TAKE_ONE -> {
                if (item.isEmpty()) return;
                ItemStack carried = getCarried();
                if (!carried.isEmpty() && !ItemStack.isSameItemSameComponents(carried, item)) return;
                int amount = action == Action.TAKE_ONE ? 1 : item.getMaxStackSize();
                if (!carried.isEmpty()) amount = Math.min(amount, carried.getMaxStackSize() - carried.getCount());
                if (amount <= 0) return;
                ItemStack taken = StorageUtil.extract(storage, ItemKey.of(item), amount, false);
                ItemStack rest = addToCarried(taken);
                if (!rest.isEmpty()) StorageUtil.insert(storage, rest, false);
            }
            case TAKE_TO_INVENTORY -> {
                if (item.isEmpty()) return;
                ItemStack taken = StorageUtil.extract(storage, ItemKey.of(item), item.getMaxStackSize(), false);
                player.getInventory().add(taken);
                if (!taken.isEmpty()) StorageUtil.insert(storage, taken, false);
            }
            case INSERT_CARRIED -> setCarried(StorageUtil.insert(storage, getCarried(), false));
            case INSERT_ONE -> {
                ItemStack carried = getCarried();
                if (carried.isEmpty()) return;
                if (StorageUtil.insert(storage, carried.copyWithCount(1), false).isEmpty()) carried.shrink(1);
            }
            default -> {
                return; // ações só da interface
            }
        }
        refreshSoon();
    }

    /** Shift + clique no inventário do jogador: guarda nas prateleiras. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        IItemHandler storage = storage();
        if (storage == null || !slot.hasItem()) return ItemStack.EMPTY;
        slot.set(StorageUtil.insert(storage, slot.getItem(), false));
        slot.setChanged();
        refreshSoon();
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        if (shelf == null) return true;
        return !shelf.isRemoved() && shelf.isFormed()
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }
}
