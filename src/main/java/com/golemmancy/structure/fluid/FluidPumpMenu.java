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

/** Menu da Bomba de Líquidos: mostra status, tipo de fluido e nível do tanque interno. */
public class FluidPumpMenu extends AbstractContainerMenu {
    @Nullable private final FluidPumpBlockEntity pump;
    private final ContainerData data;
    private final BlockPos pos;

    public FluidPumpMenu(int containerId, Inventory inventory, FluidPumpBlockEntity pump) {
        this(containerId, inventory, pump, pump.getData(), pump.getBlockPos());
    }

    public FluidPumpMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, inventory, buf.readBlockPos());
    }

    private FluidPumpMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory,
                inventory.player.level().getBlockEntity(pos) instanceof FluidPumpBlockEntity p ? p : null,
                new SimpleContainerData(FluidPumpBlockEntity.DATA_COUNT), pos);
    }

    private FluidPumpMenu(int containerId, Inventory inventory, @Nullable FluidPumpBlockEntity pump,
                          ContainerData data, BlockPos pos) {
        super(ModMenus.FLUID_PUMP.get(), containerId);
        this.pump = pump;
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

    public int getData(int index) {
        return data.get(index);
    }

    @Override
    public boolean stillValid(Player player) {
        return pump != null && !pump.isRemoved()
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < 144.0;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
