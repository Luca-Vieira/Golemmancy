package com.golemmancy.structure.upgrade;

import java.util.List;

import javax.annotation.Nullable;

import com.golemmancy.registry.ModBlockEntities;
import com.golemmancy.registry.ModFluids;
import com.golemmancy.structure.StationControllerBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Dados e reserva interna dos upgrades de bloco único (§9.1 / D103):
 * <ul>
 *   <li><b>Combustão:</b> guarda 1 espaço de combustível sólido (carvão, madeira...) para alimentar estruturas.</li>
 *   <li><b>Líquidos:</b> tanque interno de 8.000 mB (Água, Suco, Lava...) para buff de Suco, receitas avançadas ou queima.</li>
 *   <li><b>Energia:</b> bateria interna de 32.000 RF (carregada por Gerador acoplado ou Golems de Lã).</li>
 * </ul>
 * Regra de compartilhamento (§9.1): encostado em 1 estrutura trabalha a <b>100%</b>; encostado em 2 ou mais
 * estruturas trabalha com <b>50% de eficiência</b> em cada uma (rende metade ou consome o dobro).
 */
public class StructureUpgradeBlockEntity extends BlockEntity implements MenuProvider {
    public static final int FLUID_CAPACITY = 8_000;
    public static final int ENERGY_CAPACITY = 32_000;
    public static final int ENERGY_MAX_IO = 2_000;

    /** Quanto de tempo de queima (ticks) cada 100 mB de Lava ou Suco fornece ao Fornão a 100% de eficiência. */
    public static final int FURNACE_FLUID_STEP_MB = 100;
    public static final int LAVA_BURN_PER_STEP = 1600;
    public static final int JUICE_BURN_PER_STEP = 800;
    /** Quanto de RF o Fornão consome para 200 ticks de queima a 100% de eficiência. */
    public static final int FURNACE_RF_PER_STEP = 400;
    public static final int FURNACE_RF_BURN_TICKS = 200;

    public static final int DATA_KIND = 0;
    public static final int DATA_ATTACHED = 1;
    public static final int DATA_AMOUNT_LO = 2;
    public static final int DATA_AMOUNT_HI = 3;
    public static final int DATA_CAP_LO = 4;
    public static final int DATA_CAP_HI = 5;
    public static final int DATA_FLUID_KIND = 6;
    public static final int DATA_COUNT = 7;

    public static final int FLUID_EMPTY = 0;
    public static final int FLUID_WATER = 1;
    public static final int FLUID_JUICE = 2;
    public static final int FLUID_LAVA = 3;
    public static final int FLUID_OTHER = 4;

    private final ItemStackHandler fuelItems = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return isFuel(stack);
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final IItemHandler fuelPortHandler = new FuelPortHandler();

    private final FluidTank fluidTank = new FluidTank(FLUID_CAPACITY) {
        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };

    private int energy;
    private final IEnergyStorage energyStorage = new UpgradeEnergyStorage();

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            StructureUpgradeBlock.Kind kind = getKind();
            int amount = switch (kind) {
                case COMBUSTION -> fuelItems.getStackInSlot(0).getCount();
                case FLUID -> fluidTank.getFluidAmount();
                case ENERGY -> energy;
            };
            int cap = switch (kind) {
                case COMBUSTION -> 64;
                case FLUID -> FLUID_CAPACITY;
                case ENERGY -> ENERGY_CAPACITY;
            };
            return switch (index) {
                case DATA_KIND -> kind.ordinal();
                case DATA_ATTACHED -> getAttachedStationCount();
                case DATA_AMOUNT_LO -> amount & 0xFFFF;
                case DATA_AMOUNT_HI -> (amount >>> 16) & 0xFFFF;
                case DATA_CAP_LO -> cap & 0xFFFF;
                case DATA_CAP_HI -> (cap >>> 16) & 0xFFFF;
                case DATA_FLUID_KIND -> encodeFluidKind();
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public StructureUpgradeBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STRUCTURE_UPGRADE.get(), pos, state);
    }

    public StructureUpgradeBlock.Kind getKind() {
        return getBlockState().getBlock() instanceof StructureUpgradeBlock block
                ? block.getKind() : StructureUpgradeBlock.Kind.COMBUSTION;
    }

    public ItemStackHandler getFuelItems() {
        return fuelItems;
    }

    @Nullable
    public IItemHandler getPortItemHandler() {
        return getKind() == StructureUpgradeBlock.Kind.COMBUSTION ? fuelPortHandler : null;
    }

    public FluidTank getFluidTank() {
        return fluidTank;
    }

    @Nullable
    public IFluidHandler getPortFluidHandler() {
        return getKind() == StructureUpgradeBlock.Kind.FLUID ? fluidTank : null;
    }

    @Nullable
    public IEnergyStorage getEnergyStorage() {
        return getKind() == StructureUpgradeBlock.Kind.ENERGY ? energyStorage : null;
    }

    public int getEnergyStored() {
        return energy;
    }

    public ContainerData getData() {
        return data;
    }

    public static boolean isFuel(ItemStack stack) {
        return !stack.isEmpty() && stack.getBurnTime(RecipeType.SMELTING) > 0;
    }

    /** Quantas estruturas montadas distintas encostam neste upgrade por um Porto de Upgrade. */
    public int getAttachedStationCount() {
        if (level == null) return 0;
        List<StationControllerBlockEntity> attached = StructureUpgradeBlock.findAttachedStations(level, worldPosition);
        return attached.size();
    }

    /** Eficiência efetiva (§9.1): 100% em 1 estrutura; 50% quando dividido entre 2 ou mais estruturas. */
    public float getEfficiency() {
        return getAttachedStationCount() >= 2 ? 0.5F : 1.0F;
    }

    private int adjustedCost(int baseCost) {
        if (baseCost <= 0) return 0;
        return getEfficiency() < 1.0F ? baseCost * 2 : baseCost;
    }

    // ---------------------------------------------------------------- consumo pelas estruturas

    /** Consome 1 item de combustível (se for Upgrade de Combustão). Devolve ticks de queima ajustados pela eficiência, ou 0. */
    public int consumeCombustionFuel() {
        if (getKind() != StructureUpgradeBlock.Kind.COMBUSTION) return 0;
        ItemStack fuel = fuelItems.getStackInSlot(0);
        int burn = fuel.getBurnTime(RecipeType.SMELTING);
        if (burn <= 0) return 0;
        ItemStack remainder = fuel.getCraftingRemainingItem();
        fuelItems.extractItem(0, 1, false);
        if (fuelItems.getStackInSlot(0).isEmpty() && !remainder.isEmpty()) {
            fuelItems.setStackInSlot(0, remainder);
        }
        return Math.max(1, Math.round(burn * getEfficiency()));
    }

    /** Confere se há pelo menos {@code baseAmountMb} (ajustado pela eficiência) do fluido pedido. */
    public boolean hasFluid(Fluid required, int baseAmountMb) {
        if (getKind() != StructureUpgradeBlock.Kind.FLUID) return false;
        int needed = adjustedCost(baseAmountMb);
        FluidStack stored = fluidTank.getFluid();
        return !stored.isEmpty() && stored.getFluid() == required && stored.getAmount() >= needed;
    }

    /** Consome {@code baseAmountMb} (ajustado pela eficiência) do fluido pedido. */
    public boolean consumeFluid(Fluid required, int baseAmountMb) {
        if (!hasFluid(required, baseAmountMb)) return false;
        int needed = adjustedCost(baseAmountMb);
        FluidStack drained = fluidTank.drain(needed, IFluidHandler.FluidAction.EXECUTE);
        return drained.getAmount() >= needed;
    }

    /** Consome Lava ou Suco do Upgrade de Líquidos para aquecer o Fornão. Devolve ticks de queima ou 0. */
    public int consumeFurnaceFluid() {
        if (getKind() != StructureUpgradeBlock.Kind.FLUID) return 0;
        FluidStack stored = fluidTank.getFluid();
        if (stored.isEmpty() || stored.getAmount() < FURNACE_FLUID_STEP_MB) return 0;
        int baseBurn;
        if (stored.getFluid() == Fluids.LAVA) {
            baseBurn = LAVA_BURN_PER_STEP;
        } else if (stored.getFluid() == ModFluids.JUICE.get()) {
            baseBurn = JUICE_BURN_PER_STEP;
        } else {
            return 0;
        }
        FluidStack drained = fluidTank.drain(FURNACE_FLUID_STEP_MB, IFluidHandler.FluidAction.EXECUTE);
        if (drained.getAmount() < FURNACE_FLUID_STEP_MB) return 0;
        return Math.max(1, Math.round(baseBurn * getEfficiency()));
    }

    /** Confere se há RF suficiente (ajustado pela eficiência). */
    public boolean hasEnergy(int baseRf) {
        if (getKind() != StructureUpgradeBlock.Kind.ENERGY) return false;
        return energy >= adjustedCost(baseRf);
    }

    /** Consome RF (ajustado pela eficiência). */
    public boolean consumeEnergy(int baseRf) {
        if (!hasEnergy(baseRf)) return false;
        energy -= adjustedCost(baseRf);
        setChanged();
        return true;
    }

    /** Carrega este Upgrade de Energia a partir de um Gerador acoplado (respeitando eficiência compartilhada). */
    public int chargeFromGenerator(int baseRf) {
        if (getKind() != StructureUpgradeBlock.Kind.ENERGY || baseRf <= 0) return 0;
        int effective = Math.max(1, Math.round(baseRf * getEfficiency()));
        int accepted = Math.min(ENERGY_CAPACITY - energy, effective);
        if (accepted > 0) {
            energy += accepted;
            setChanged();
        }
        return accepted;
    }

    public void dropContents() {
        if (level == null || getKind() != StructureUpgradeBlock.Kind.COMBUSTION) return;
        ItemStack stack = fuelItems.getStackInSlot(0);
        if (!stack.isEmpty()) {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack);
            fuelItems.setStackInSlot(0, ItemStack.EMPTY);
        }
    }

    private int encodeFluidKind() {
        FluidStack stack = fluidTank.getFluid();
        if (stack.isEmpty()) return FLUID_EMPTY;
        if (stack.getFluid() == Fluids.WATER) return FLUID_WATER;
        if (stack.getFluid() == ModFluids.JUICE.get()) return FLUID_JUICE;
        if (stack.getFluid() == Fluids.LAVA) return FLUID_LAVA;
        return FLUID_OTHER;
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new StructureUpgradeMenu(containerId, inventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (getKind() == StructureUpgradeBlock.Kind.COMBUSTION) {
            tag.put("Fuel", fuelItems.serializeNBT(registries));
        } else if (getKind() == StructureUpgradeBlock.Kind.FLUID) {
            fluidTank.writeToNBT(registries, tag);
        } else if (getKind() == StructureUpgradeBlock.Kind.ENERGY) {
            tag.putInt("Energy", energy);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Fuel")) fuelItems.deserializeNBT(registries, tag.getCompound("Fuel"));
        fluidTank.readFromNBT(registries, tag);
        energy = Math.clamp(tag.getInt("Energy"), 0, ENERGY_CAPACITY);
    }

    /** Golems entregam combustível aqui e nunca puxam de volta. */
    private class FuelPortHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return fuelItems.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return isItemValid(slot, stack) ? fuelItems.insertItem(slot, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return fuelItems.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return isFuel(stack);
        }
    }

    /** Golems de Lã podem carregar e retirar RF deste Upgrade de Energia. */
    private class UpgradeEnergyStorage implements IEnergyStorage {
        @Override
        public int receiveEnergy(int toReceive, boolean simulate) {
            if (toReceive <= 0) return 0;
            int accepted = Math.min(ENERGY_CAPACITY - energy, Math.min(ENERGY_MAX_IO, toReceive));
            if (accepted > 0 && !simulate) {
                energy += accepted;
                setChanged();
            }
            return accepted;
        }

        @Override
        public int extractEnergy(int toExtract, boolean simulate) {
            if (toExtract <= 0) return 0;
            int extracted = Math.min(energy, Math.min(ENERGY_MAX_IO, toExtract));
            if (extracted > 0 && !simulate) {
                energy -= extracted;
                setChanged();
            }
            return extracted;
        }

        @Override
        public int getEnergyStored() {
            return energy;
        }

        @Override
        public int getMaxEnergyStored() {
            return ENERGY_CAPACITY;
        }

        @Override
        public boolean canExtract() {
            return true;
        }

        @Override
        public boolean canReceive() {
            return true;
        }
    }
}
