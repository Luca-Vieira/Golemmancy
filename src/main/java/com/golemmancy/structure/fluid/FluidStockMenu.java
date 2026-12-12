package com.golemmancy.structure.fluid;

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

/** Menu do Estoque de Líquidos (Pequeno = 1 tanque, Grande = 4 tanques). */
public class FluidStockMenu extends AbstractContainerMenu {
    @Nullable private final FluidStockBlockEntity stock;
    private final ContainerData data;
    private final BlockPos pos;

    public FluidStockMenu(int containerId, Inventory inventory, FluidStockBlockEntity stock) {
        this(containerId, inventory, stock, stock.getData(), stock.getBlockPos());
    }

    public FluidStockMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, inventory, buf.readBlockPos());
    }

    private FluidStockMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory,
                inventory.player.level().getBlockEntity(pos) instanceof FluidStockBlockEntity s ? s : null,
                new SimpleContainerData(FluidStockBlockEntity.DATA_COUNT), pos);
    }

    private FluidStockMenu(int containerId, Inventory inventory, @Nullable FluidStockBlockEntity stock,
                           ContainerData data, BlockPos pos) {
        super(ModMenus.FLUID_STOCK.get(), containerId);
        this.stock = stock;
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
        return stock != null && !stock.isRemoved()
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < 144.0;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
