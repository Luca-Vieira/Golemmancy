package com.golemmancy.structure.electrifier;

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

/** Menu da tela do Eletrificador (§8.3). */
public class ElectrifierMenu extends AbstractContainerMenu {
    public static final int INPUT_X = 32;
    public static final int OUTPUT_X = 126;
    public static final int SLOTS_Y = 38;
    public static final int INVENTORY_Y = 96;

    @Nullable private final ElectrifierBlockEntity station;
    private final ContainerData data;

    public ElectrifierMenu(int containerId, Inventory playerInventory, ElectrifierBlockEntity station) {
        this(containerId, playerInventory, station, station.getItems(), station.getData());
    }

    public ElectrifierMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf buf) {
        this(containerId, playerInventory, null, new ItemStackHandler(ElectrifierBlockEntity.SIZE),
                new SimpleContainerData(ElectrifierBlockEntity.DATA_COUNT));
    }

    private ElectrifierMenu(int containerId, Inventory playerInventory, @Nullable ElectrifierBlockEntity station,
                            IItemHandler items, ContainerData data) {
        super(ModMenus.ELECTRIFIER.get(), containerId);
        this.station = station;
        this.data = data;

        addSlot(new SlotItemHandler(items, ElectrifierBlockEntity.INPUT_SLOT, INPUT_X, SLOTS_Y));
        addSlot(new OutputSlot(items, ElectrifierBlockEntity.OUTPUT_SLOT, OUTPUT_X, SLOTS_Y));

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

    public int getStoredCharge() {
        return (data.get(ElectrifierBlockEntity.DATA_CHARGE_LO) & 0xFFFF)
                | ((data.get(ElectrifierBlockEntity.DATA_CHARGE_HI) & 0xFFFF) << 16);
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

        if (index < 2) {
            if (!moveItemStackTo(stack, 2, 38, true)) return ItemStack.EMPTY;
        } else if (ElectrifierBlockEntity.findRecipe(player.level(), stack) != null) {
            if (!moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY;
        } else if (index < 29) {
            if (!moveItemStackTo(stack, 29, 38, false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 2, 29, false)) {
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
