package com.golemmancy.structure.energy;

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

/** Tela da Estação de Carregamento: barra de rotação e 3 espaços para ingredientes de conserto. */
public class ChargingStationMenu extends AbstractContainerMenu {
    public static final int[][] REPAIR_POS = {{62, 50}, {80, 50}, {98, 50}};

    private static final int PLAYER_START = ChargingStationBlockEntity.REPAIR_SLOTS;
    private static final int HOTBAR_START = PLAYER_START + 27;
    private static final int END = HOTBAR_START + 9;

    @Nullable private final ChargingStationBlockEntity station;
    private final ContainerData data;
    private final BlockPos pos;

    /** Servidor. */
    public ChargingStationMenu(int containerId, Inventory inventory, ChargingStationBlockEntity station) {
        this(containerId, inventory, station, station.getItems(), station.getData(), station.getBlockPos());
    }

    /** Cliente. */
    public ChargingStationMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, inventory, buf.readBlockPos());
    }

    private ChargingStationMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory,
                inventory.player.level().getBlockEntity(pos) instanceof ChargingStationBlockEntity s ? s : null,
                new ItemStackHandler(ChargingStationBlockEntity.REPAIR_SLOTS),
                new SimpleContainerData(ChargingStationBlockEntity.DATA_COUNT), pos);
    }

    private ChargingStationMenu(int containerId, Inventory inventory, @Nullable ChargingStationBlockEntity station,
                                IItemHandler items, ContainerData data, BlockPos pos) {
        super(ModMenus.CHARGING_STATION.get(), containerId);
        this.station = station;
        this.data = data;
        this.pos = pos;

        for (int i = 0; i < ChargingStationBlockEntity.REPAIR_SLOTS; i++) {
            addSlot(new SlotItemHandler(items, i, REPAIR_POS[i][0], REPAIR_POS[i][1]) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return ChargingStationBlockEntity.isRepairIngredient(stack);
                }
            });
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        }
        addDataSlots(data);
    }

    public int getData(int index) {
        return data.get(index);
    }

    @Override
    public boolean stillValid(Player player) {
        return station != null && !station.isRemoved()
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < 144.0;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < PLAYER_START) {
            if (!moveItemStackTo(stack, PLAYER_START, END, true)) return ItemStack.EMPTY;
        } else if (ChargingStationBlockEntity.isRepairIngredient(stack)
                && moveItemStackTo(stack, 0, PLAYER_START, false)) {
            // Foi para os ingredientes de conserto.
        } else if (index < HOTBAR_START) {
            if (!moveItemStackTo(stack, HOTBAR_START, END, false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, PLAYER_START, HOTBAR_START, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return original;
    }
}
