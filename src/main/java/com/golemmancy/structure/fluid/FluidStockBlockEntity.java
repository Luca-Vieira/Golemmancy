package com.golemmancy.structure.fluid;

import javax.annotation.Nullable;

import com.golemmancy.registry.ModBlockEntities;
import com.golemmancy.structure.StationControllerBlockEntity;
import com.golemmancy.structure.StationStatus;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Estoque de Líquidos (§8.7): Pequeno (1 tipo, 64.000 mB) ou Grande (4 tipos, 64.000 mB cada).
 * Não precisa de operador: golems com Tanque de Líquido entregam e retiram pelos Portos de Golem.
 */
public class FluidStockBlockEntity extends StationControllerBlockEntity implements MenuProvider {
    public static final int MAX_TANKS = 4;
    public static final int TANK_CAPACITY = 64000;

    // ContainerData: [tankCount, fluidId0..3, amount0..3]
    public static final int DATA_TANK_COUNT = 0;
    public static final int DATA_FLUID_START = 1;
    public static final int DATA_AMOUNT_START = 1 + MAX_TANKS;
    public static final int DATA_COUNT = 1 + MAX_TANKS * 2;

    private static final IItemHandler EMPTY_ITEMS = new ItemStackHandler(0);

    private final FluidTank[] tanks = new FluidTank[MAX_TANKS];
    private final IFluidHandler handler = new MultiTankHandler();

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            if (index == DATA_TANK_COUNT) return getTankCount();
            if (index >= DATA_FLUID_START && index < DATA_FLUID_START + MAX_TANKS) {
                FluidStack fs = tanks[index - DATA_FLUID_START].getFluid();
                return fs.isEmpty() ? -1 : BuiltInRegistries.FLUID.getId(fs.getFluid());
            }
            if (index >= DATA_AMOUNT_START && index < DATA_AMOUNT_START + MAX_TANKS) {
                return tanks[index - DATA_AMOUNT_START].getFluidAmount();
            }
            return 0;
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public FluidStockBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FLUID_STOCK.get(), pos, state);
        for (int i = 0; i < MAX_TANKS; i++) {
            tanks[i] = new FluidTank(TANK_CAPACITY) {
                @Override
                protected void onContentsChanged() {
                    setChanged();
                }
            };
        }
    }

    @Override
    public boolean needsOperator() {
        return false;
    }

    public int getTankCount() {
        return getBlockState().getBlock() instanceof FluidStockBlock block ? block.getTankCount() : 1;
    }

    public FluidTank getTank(int index) {
        return tanks[Math.clamp(index, 0, MAX_TANKS - 1)];
    }

    public ContainerData getData() {
        return data;
    }

    @Override
    protected StationStatus work() {
        return StationStatus.READY;
    }

    @Override
    public IItemHandler getPortItemHandler() {
        return EMPTY_ITEMS;
    }

    @Override
    public IFluidHandler getPortFluidHandler() {
        return handler;
    }

    @Override
    public void dropContents() {
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new FluidStockMenu(containerId, inventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag list = new ListTag();
        for (int i = 0; i < MAX_TANKS; i++) {
            CompoundTag t = new CompoundTag();
            tanks[i].writeToNBT(registries, t);
            list.add(t);
        }
        tag.put("Tanks", list);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ListTag list = tag.getList("Tanks", Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(MAX_TANKS, list.size()); i++) {
            tanks[i].readFromNBT(registries, list.getCompound(i));
        }
    }

    /** Multi-tanque inteligente: nunca duplica o mesmo líquido em dois tanques diferentes. */
    private class MultiTankHandler implements IFluidHandler {
        @Override
        public int getTanks() {
            return getTankCount();
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return tank >= 0 && tank < getTankCount() ? tanks[tank].getFluid() : FluidStack.EMPTY;
        }

        @Override
        public int getTankCapacity(int tank) {
            return TANK_CAPACITY;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return tank >= 0 && tank < getTankCount();
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            if (resource.isEmpty()) return 0;
            int count = getTankCount();
            // 1. Primeiro procura um tanque que já contenha esse mesmo líquido.
            for (int i = 0; i < count; i++) {
                if (!tanks[i].isEmpty() && FluidStack.isSameFluidSameComponents(tanks[i].getFluid(), resource)) {
                    return tanks[i].fill(resource, action);
                }
            }
            // 2. Senão, coloca no primeiro tanque vazio.
            for (int i = 0; i < count; i++) {
                if (tanks[i].isEmpty()) {
                    return tanks[i].fill(resource, action);
                }
            }
            return 0;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            if (resource.isEmpty()) return FluidStack.EMPTY;
            int count = getTankCount();
            for (int i = 0; i < count; i++) {
                if (!tanks[i].isEmpty() && FluidStack.isSameFluidSameComponents(tanks[i].getFluid(), resource)) {
                    return tanks[i].drain(resource, action);
                }
            }
            return FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            if (maxDrain <= 0) return FluidStack.EMPTY;
            int count = getTankCount();
            for (int i = 0; i < count; i++) {
                if (!tanks[i].isEmpty()) {
                    return tanks[i].drain(maxDrain, action);
                }
            }
            return FluidStack.EMPTY;
        }
    }
}
