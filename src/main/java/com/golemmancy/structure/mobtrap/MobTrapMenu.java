package com.golemmancy.structure.mobtrap;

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

/** Menu da tela da Mobtrap (§8.3). */
public class MobTrapMenu extends AbstractContainerMenu {
    public static final int BUTTON_CYCLE_MODE = 0;

    public static final int OUTPUT_X = 34;
    public static final int OUTPUT_Y = 50;
    public static final int INVENTORY_Y = 104;

    @Nullable private final MobTrapBlockEntity station;
    private final ContainerData data;

    public MobTrapMenu(int containerId, Inventory playerInventory, MobTrapBlockEntity station) {
        this(containerId, playerInventory, station, station.getOutputs(), station.getData());
    }

    public MobTrapMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf buf) {
        this(containerId, playerInventory, null, new ItemStackHandler(MobTrapBlockEntity.OUTPUT_SLOTS),
                new SimpleContainerData(MobTrapBlockEntity.DATA_COUNT));
    }

    private MobTrapMenu(int containerId, Inventory playerInventory, @Nullable MobTrapBlockEntity station,
                        IItemHandler outputs, ContainerData data) {
        super(ModMenus.MOB_TRAP.get(), containerId);
        this.station = station;
        this.data = data;

        for (int i = 0; i < MobTrapBlockEntity.OUTPUT_SLOTS; i++) {
            addSlot(new OutputSlot(outputs, i, OUTPUT_X + i * 18, OUTPUT_Y));
        }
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
        if (station != null && id == BUTTON_CYCLE_MODE) {
            station.cycleMode();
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

        if (index < MobTrapBlockEntity.OUTPUT_SLOTS) {
            if (!moveItemStackTo(stack, MobTrapBlockEntity.OUTPUT_SLOTS, 42, true)) return ItemStack.EMPTY;
        } else if (index < 33) {
            if (!moveItemStackTo(stack, 33, 42, false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, MobTrapBlockEntity.OUTPUT_SLOTS, 33, false)) {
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
