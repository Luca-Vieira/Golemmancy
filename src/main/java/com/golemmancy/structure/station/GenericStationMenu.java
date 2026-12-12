package com.golemmancy.structure.station;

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

/** Tela informativa das estruturas multibloco prontas para montagem e futuras funcionalidades. */
public class GenericStationMenu extends AbstractContainerMenu {
    @Nullable private final GenericStationBlockEntity station;
    private final ContainerData data;
    private final BlockPos pos;

    /** Servidor. */
    public GenericStationMenu(int containerId, Inventory inventory, GenericStationBlockEntity station) {
        this(containerId, inventory, station, station.getData(), station.getBlockPos());
    }

    /** Cliente. */
    public GenericStationMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, inventory, buf.readBlockPos());
    }

    private GenericStationMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory,
                inventory.player.level().getBlockEntity(pos) instanceof GenericStationBlockEntity s ? s : null,
                new SimpleContainerData(GenericStationBlockEntity.DATA_COUNT), pos);
    }

    private GenericStationMenu(int containerId, Inventory inventory, @Nullable GenericStationBlockEntity station,
                               ContainerData data, BlockPos pos) {
        super(ModMenus.GENERIC_STATION.get(), containerId);
        this.station = station;
        this.data = data;
        this.pos = pos;

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 94 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, 152));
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
        return ItemStack.EMPTY;
    }
}
