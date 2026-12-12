package com.golemmancy.structure.stock;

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

/** Menu do Estoque de Energia / RF (Pequeno = 100.000 RF, Grande = 500.000 RF). */
public class EnergyStockMenu extends AbstractContainerMenu {
    @Nullable private final EnergyStockBlockEntity stock;
    private final ContainerData data;
    private final BlockPos pos;

    public EnergyStockMenu(int containerId, Inventory inventory, EnergyStockBlockEntity stock) {
        this(containerId, inventory, stock, stock.getData(), stock.getBlockPos());
    }

    public EnergyStockMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, inventory, buf.readBlockPos());
    }

    private EnergyStockMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory,
                inventory.player.level().getBlockEntity(pos) instanceof EnergyStockBlockEntity s ? s : null,
                new SimpleContainerData(EnergyStockBlockEntity.DATA_COUNT), pos);
    }

    private EnergyStockMenu(int containerId, Inventory inventory, @Nullable EnergyStockBlockEntity stock,
                            ContainerData data, BlockPos pos) {
        super(ModMenus.ENERGY_STOCK.get(), containerId);
        this.stock = stock;
        this.data = data;
        this.pos = pos;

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

    public int getEnergy() {
        return (data.get(EnergyStockBlockEntity.DATA_ENERGY_LO) & 0xFFFF)
                | ((data.get(EnergyStockBlockEntity.DATA_ENERGY_HI) & 0xFFFF) << 16);
    }

    public int getCapacity() {
        return (data.get(EnergyStockBlockEntity.DATA_CAP_LO) & 0xFFFF)
                | ((data.get(EnergyStockBlockEntity.DATA_CAP_HI) & 0xFFFF) << 16);
    }

    public int getMaxTransfer() {
        return data.get(EnergyStockBlockEntity.DATA_IO) & 0xFFFF;
    }

    public EnergyStockBlockEntity.TransferMode getTransferMode() {
        return EnergyStockBlockEntity.TransferMode.byOrdinal(data.get(EnergyStockBlockEntity.DATA_MODE));
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (stock == null || stock.isRemoved()) return false;
        if (id == 0) {
            stock.cycleTransferMode();
            broadcastChanges();
            return true;
        }
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        return stock != null && !stock.isRemoved()
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < 144.0;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
