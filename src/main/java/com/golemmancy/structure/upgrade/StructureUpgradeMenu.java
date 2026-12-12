package com.golemmancy.structure.upgrade;

import javax.annotation.Nullable;

import com.golemmancy.registry.ModMenus;

import net.minecraft.core.BlockPos;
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

/** Menu dos upgrades de bloco único (Combustão, Líquidos e Energia). */
public class StructureUpgradeMenu extends AbstractContainerMenu {
    public static final int FUEL_SLOT_X = 80;
    public static final int FUEL_SLOT_Y = 34;
    public static final int INVENTORY_Y = 84;

    @Nullable private final StructureUpgradeBlockEntity upgrade;
    private final StructureUpgradeBlock.Kind kind;
    private final ContainerData data;
    private final BlockPos pos;
    private final boolean hasFuelSlot;

    /** Servidor. */
    public StructureUpgradeMenu(int containerId, Inventory inventory, StructureUpgradeBlockEntity upgrade) {
        this(containerId, inventory, upgrade, upgrade.getKind(), upgrade.getFuelItems(),
                upgrade.getData(), upgrade.getBlockPos());
    }

    /** Cliente. */
    public StructureUpgradeMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, inventory, buf.readBlockPos(),
                StructureUpgradeBlock.Kind.values()[Math.clamp(buf.readVarInt(), 0, StructureUpgradeBlock.Kind.values().length - 1)]);
    }

    private StructureUpgradeMenu(int containerId, Inventory inventory, BlockPos pos, StructureUpgradeBlock.Kind kind) {
        this(containerId, inventory,
                inventory.player.level().getBlockEntity(pos) instanceof StructureUpgradeBlockEntity be ? be : null,
                kind, new ItemStackHandler(1), new SimpleContainerData(StructureUpgradeBlockEntity.DATA_COUNT), pos);
    }

    private StructureUpgradeMenu(int containerId, Inventory inventory, @Nullable StructureUpgradeBlockEntity upgrade,
                                 StructureUpgradeBlock.Kind kind, IItemHandler fuelHandler, ContainerData data, BlockPos pos) {
        super(ModMenus.STRUCTURE_UPGRADE.get(), containerId);
        this.upgrade = upgrade;
        this.kind = kind;
        this.data = data;
        this.pos = pos;
        this.hasFuelSlot = kind == StructureUpgradeBlock.Kind.COMBUSTION;

        if (hasFuelSlot) {
            addSlot(new SlotItemHandler(fuelHandler, 0, FUEL_SLOT_X, FUEL_SLOT_Y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return StructureUpgradeBlockEntity.isFuel(stack);
                }
            });
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, INVENTORY_Y + 58));
        }
        addDataSlots(data);
    }

    public StructureUpgradeBlock.Kind getKind() {
        return kind;
    }

    public int getAttachedCount() {
        return data.get(StructureUpgradeBlockEntity.DATA_ATTACHED);
    }

    public int getAmount() {
        return (data.get(StructureUpgradeBlockEntity.DATA_AMOUNT_LO) & 0xFFFF)
                | ((data.get(StructureUpgradeBlockEntity.DATA_AMOUNT_HI) & 0xFFFF) << 16);
    }

    public int getCapacity() {
        return Math.max(1, (data.get(StructureUpgradeBlockEntity.DATA_CAP_LO) & 0xFFFF)
                | ((data.get(StructureUpgradeBlockEntity.DATA_CAP_HI) & 0xFFFF) << 16));
    }

    public int getFluidKind() {
        return data.get(StructureUpgradeBlockEntity.DATA_FLUID_KIND);
    }

    @Override
    public boolean stillValid(Player player) {
        return upgrade != null && !upgrade.isRemoved()
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < 144.0;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int playerStart = hasFuelSlot ? 1 : 0;
        int hotbarStart = playerStart + 27;
        int end = hotbarStart + 9;

        if (hasFuelSlot && index == 0) {
            if (!moveItemStackTo(stack, playerStart, end, true)) return ItemStack.EMPTY;
        } else if (hasFuelSlot && StructureUpgradeBlockEntity.isFuel(stack)) {
            if (!moveItemStackTo(stack, 0, 1, false)) return ItemStack.EMPTY;
        } else if (index < hotbarStart) {
            if (!moveItemStackTo(stack, hotbarStart, end, false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, playerStart, hotbarStart, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return original;
    }
}
