package com.golemmancy.structure.portal;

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

/** Menu da tela do Portal Dimensional (§8.4). */
public class DimensionalPortalMenu extends AbstractContainerMenu {
    public static final int BUTTON_CYCLE_TIER = 0;

    public static final int INPUT_X = 24;
    public static final int INPUT_Y = 44;
    public static final int INVENTORY_Y = 98;

    @Nullable private final DimensionalPortalBlockEntity portal;
    private final ContainerData data;

    public DimensionalPortalMenu(int containerId, Inventory playerInventory, DimensionalPortalBlockEntity portal) {
        this(containerId, playerInventory, portal, portal.getItems(), portal.getData());
    }

    public DimensionalPortalMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf buf) {
        this(containerId, playerInventory, null, new ItemStackHandler(DimensionalPortalBlockEntity.SIZE),
                new SimpleContainerData(DimensionalPortalBlockEntity.DATA_COUNT));
    }

    private DimensionalPortalMenu(int containerId, Inventory playerInventory,
                                  @Nullable DimensionalPortalBlockEntity portal,
                                  IItemHandler items, ContainerData data) {
        super(ModMenus.DIMENSIONAL_PORTAL.get(), containerId);
        this.portal = portal;
        this.data = data;

        addSlot(new SlotItemHandler(items, DimensionalPortalBlockEntity.INPUT_SLOT, INPUT_X, INPUT_Y));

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
        if (portal != null && id == BUTTON_CYCLE_TIER) {
            portal.cycleTier();
            return true;
        }
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        if (portal == null) return true;
        return !portal.isRemoved() && portal.isFormed()
                && player.distanceToSqr(portal.getBlockPos().getCenter()) < 64.0;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index == 0) {
            if (!moveItemStackTo(stack, 1, 37, true)) return ItemStack.EMPTY;
        } else if (DimensionalPortalBlockEntity.isCatalyst(stack)) {
            if (!moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY;
        } else if (index < 28) {
            if (!moveItemStackTo(stack, 28, 37, false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 1, 28, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return stack.getCount() == original.getCount() ? ItemStack.EMPTY : original;
    }
}
