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
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidUtil;

/**
 * Menu de configuração do Estoque de Líquidos (somente golems inserem/retiram líquidos).
 * O jogador pode clicar num tanque com um balde cheio para travar o filtro fantasma (sem gastar o balde),
 * ou clicar com botão direito para destravar.
 */
public class FluidStockMenu extends AbstractContainerMenu {
    public static final int ACTION_SET_OR_TOGGLE = 0;
    public static final int ACTION_CLEAR_LOCK = 1;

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

    public boolean isLocked(int tank) {
        return (data.get(FluidStockBlockEntity.DATA_LOCK_MASK) & (1 << tank)) != 0;
    }

    public static int encodeButton(int tank, int action) {
        return tank * 4 + action;
    }

    /** Só configura filtro fantasma de fluido — nunca consome nem enche baldes do jogador. */
    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (stock == null || stock.isRemoved()) return false;
        int tank = id / 4;
        int action = id % 4;
        if (tank < 0 || tank >= stock.getTankCount()) return false;

        if (action == ACTION_CLEAR_LOCK) {
            stock.setTankFilter(tank, Fluids.EMPTY);
            broadcastChanges();
            return true;
        }
        ItemStack carried = getCarried();
        if (!carried.isEmpty()) {
            var contained = FluidUtil.getFluidContained(carried);
            if (contained.isPresent() && !contained.get().isEmpty()) {
                stock.setTankFilter(tank, contained.get().getFluid());
            }
        } else {
            stock.toggleLock(tank);
        }
        broadcastChanges();
        return true;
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
