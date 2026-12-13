package com.golemmancy.structure.decanter;

import javax.annotation.Nullable;

import com.golemmancy.registry.ModMenus;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

/** Menu da tela do Decantador (§8.3). */
public class DecanterMenu extends AbstractContainerMenu {
    public static final int BUTTON_CYCLE_RECIPE = 0;

    public static final int SLOT_A_X = 24;
    public static final int SLOT_B_X = 46;
    public static final int OUTPUT_X = 128;
    public static final int SLOTS_Y = 44;
    public static final int INVENTORY_Y = 98;

    @Nullable private final DecanterBlockEntity station;
    private final ContainerData data;

    public DecanterMenu(int containerId, Inventory playerInventory, DecanterBlockEntity station) {
        this(containerId, playerInventory, station, station.getItems(), station.getData());
    }

    public DecanterMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf buf) {
        this(containerId, playerInventory, null, new ItemStackHandler(DecanterBlockEntity.SIZE),
                new SimpleContainerData(DecanterBlockEntity.DATA_COUNT));
    }

    private DecanterMenu(int containerId, Inventory playerInventory, @Nullable DecanterBlockEntity station,
                         IItemHandler items, ContainerData data) {
        super(ModMenus.DECANTER.get(), containerId);
        this.station = station;
        this.data = data;

        addSlot(new SlotItemHandler(items, DecanterBlockEntity.SLOT_A, SLOT_A_X, SLOTS_Y));
        addSlot(new SlotItemHandler(items, DecanterBlockEntity.SLOT_B, SLOT_B_X, SLOTS_Y));
        addSlot(new OutputSlot(items, DecanterBlockEntity.OUTPUT_SLOT, OUTPUT_X, SLOTS_Y));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col, 8 + col * 18, INVENTORY_Y + 58));
        }
        addDataSlots(data);
    }

    public int getData(int index) {
        return data.get(index);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (station != null && id == BUTTON_CYCLE_RECIPE) {
            station.cycleRecipe();
            return true;
        }
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        if (station == null) return true;
        return !station.isRemoved() && station.isFormed()
                && player.distanceToSqr(station.getBlockPos().getCenter()) < 64.0;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < 3) {
            if (!moveItemStackTo(stack, 3, 39, true)) return ItemStack.EMPTY;
        } else if (moveItemStackTo(stack, 0, 2, false)) {
            // Entrou no Decantador.
        } else if (index < 30) {
            if (!moveItemStackTo(stack, 30, 39, false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 3, 30, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return stack.getCount() == original.getCount() ? ItemStack.EMPTY : original;
    }

    private static class OutputSlot extends SlotItemHandler {
        OutputSlot(IItemHandler handler, int index, int x, int y) {
            super(handler, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }
    }
}
