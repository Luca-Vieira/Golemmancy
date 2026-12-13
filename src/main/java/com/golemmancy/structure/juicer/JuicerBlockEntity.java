package com.golemmancy.structure.juicer;

import javax.annotation.Nullable;

import com.golemmancy.registry.ModBlockEntities;
import com.golemmancy.registry.ModFluids;
import com.golemmancy.structure.StationControllerBlockEntity;
import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.upgrade.StructureUpgradeBlock;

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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Suqueira (§8.3): combina 1 ou 2 itens (e opcionalmente um líquido via Upgrade de Líquidos)
 * e <b>sempre produz 1 líquido</b> no tanque interno (16.000 mB, drenável por golems com Tanque ou balde).
 *
 * <ul>
 *   <li><b>Modo 0 (Suco de Plantações):</b> 4 Trigos + 4 Canas-de-Açúcar → 500 mB Suco.</li>
 *   <li><b>Modo 1 (Suco Concentrado):</b> 2 Maçãs + 2 Açúcares + 500 mB Água (Upgrade) → 1.000 mB Suco.</li>
 *   <li><b>Modo 2 (Água de Algas):</b> 4 Algas → 1.000 mB Água.</li>
 *   <li><b>Modo 3 (Lava de Magma):</b> 2 Cremes de Magma + 4 Pedregulhos → 1.000 mB Lava.</li>
 * </ul>
 */
public class JuicerBlockEntity extends StationControllerBlockEntity implements MenuProvider {
    public static final int SLOT_A = 0;
    public static final int SLOT_B = 1;
    public static final int SIZE = 2;
    public static final int TANK_CAPACITY = 16_000;
    public static final int BASE_TICKS = 90;
    public static final int ENERGY_BOOST_RF = 300;
    public static final int RECIPE_COUNT = 4;

    public static final int DATA_PROGRESS = 0;
    public static final int DATA_TOTAL = 1;
    public static final int DATA_STATUS = 2;
    public static final int DATA_RECIPE = 3;
    public static final int DATA_FLUID_MB = 4;
    public static final int DATA_FLUID_KIND = 5; // 0=vazio, 1=Suco, 2=Água, 3=Lava
    public static final int DATA_UPGRADES = 6;
    public static final int DATA_COUNT = 7;

    public record JuicerRecipe(Item itemA, int countA, @Nullable Item itemB, int countB,
                               @Nullable Fluid inputFluid, int inputFluidMb,
                               Fluid outputFluid, int outputMb) {}

    public static JuicerRecipe recipeFor(int index) {
        return switch (Math.floorMod(index, RECIPE_COUNT)) {
            case 1 -> new JuicerRecipe(Items.APPLE, 2, Items.SUGAR, 2, Fluids.WATER, 500, ModFluids.JUICE.get(), 1000);
            case 2 -> new JuicerRecipe(Items.KELP, 4, null, 0, null, 0, Fluids.WATER, 1000);
            case 3 -> new JuicerRecipe(Items.MAGMA_CREAM, 2, Items.COBBLESTONE, 4, null, 0, Fluids.LAVA, 1000);
            default -> new JuicerRecipe(Items.WHEAT, 4, Items.SUGAR_CANE, 4, null, 0, ModFluids.JUICE.get(), 500);
        };
    }

    private final ItemStackHandler items = new ItemStackHandler(SIZE) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final FluidTank outputTank = new FluidTank(TANK_CAPACITY) {
        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };
    private final IItemHandler portItemHandler = new PortItemHandler();
    private final IFluidHandler portFluidHandler = new DrainOnlyFluidHandler();

    private int recipeIndex;
    private int progress;
    private int workTotal = BASE_TICKS;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_PROGRESS -> progress;
                case DATA_TOTAL -> workTotal;
                case DATA_STATUS -> getStatus().ordinal();
                case DATA_RECIPE -> recipeIndex;
                case DATA_FLUID_MB -> outputTank.getFluidAmount();
                case DATA_FLUID_KIND -> fluidKindCode(outputTank.getFluid());
                case DATA_UPGRADES -> getUpgradeSummaryMask();
                default -> 0;
            };
        }

        @Override public void set(int index, int value) {}
        @Override public int getCount() { return DATA_COUNT; }
    };

    public JuicerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.JUICER.get(), pos, state);
    }

    private static int fluidKindCode(FluidStack stack) {
        if (stack.isEmpty()) return 0;
        if (stack.getFluid().isSame(ModFluids.JUICE.get())) return 1;
        if (stack.getFluid().isSame(Fluids.WATER)) return 2;
        if (stack.getFluid().isSame(Fluids.LAVA)) return 3;
        return 1;
    }

    public ItemStackHandler getItems() {
        return items;
    }

    public FluidTank getOutputTank() {
        return outputTank;
    }

    public ContainerData getData() {
        return data;
    }

    public int getRecipeIndex() {
        return recipeIndex;
    }

    public void setRecipeIndex(int index) {
        this.recipeIndex = Math.floorMod(index, RECIPE_COUNT);
        this.progress = 0;
        setChanged();
    }

    public void cycleRecipe() {
        setRecipeIndex(recipeIndex + 1);
    }

    @Override
    protected StationStatus work() {
        if (level == null) return StationStatus.NOT_FORMED;
        JuicerRecipe r = recipeFor(recipeIndex);

        if (!hasInputs(r)) {
            progress = 0;
            setLit(false);
            return StationStatus.NO_INPUT;
        }
        if (r.inputFluid() != null) {
            if (!hasUpgrade(StructureUpgradeBlock.Kind.FLUID)) {
                progress = 0;
                setLit(false);
                return StationStatus.MISSING_UPGRADE;
            }
            if (!hasUpgradeFluid(r.inputFluid(), r.inputFluidMb())) {
                setLit(false);
                return StationStatus.NO_FLUID;
            }
        }

        FluidStack out = new FluidStack(r.outputFluid(), r.outputMb());
        if (outputTank.fill(out, IFluidHandler.FluidAction.SIMULATE) < r.outputMb()) {
            setLit(false);
            return StationStatus.OUTPUT_FULL;
        }

        var op = getOperatorGolem();
        if (op != null && (level.getGameTime() & 1L) == 0) op.drainWind(1);

        float speed = (op == null ? 1.0F : op.getFluidStationSpeedMultiplier())
                * getUpgradeSpeedMultiplier() * getFluidResearchMultiplier();
        boolean rfBoost = hasUpgrade(StructureUpgradeBlock.Kind.ENERGY) && hasUpgradeEnergy(ENERGY_BOOST_RF);
        if (rfBoost) speed *= 1.5F;

        workTotal = Math.max(15, Math.round(BASE_TICKS / speed));
        setLit(true);

        if (++progress >= workTotal) {
            progress = 0;
            consumeInputs(r);
            if (r.inputFluid() != null) consumeUpgradeFluid(r.inputFluid(), r.inputFluidMb());
            if (rfBoost) consumeUpgradeEnergy(ENERGY_BOOST_RF);
            outputTank.fill(out, IFluidHandler.FluidAction.EXECUTE);
            setChanged();
        }
        return StationStatus.WORKING;
    }

    private boolean hasInputs(JuicerRecipe r) {
        if (countItem(r.itemA()) < r.countA()) return false;
        return r.itemB() == null || countItem(r.itemB()) >= r.countB();
    }

    private void consumeInputs(JuicerRecipe r) {
        takeItem(r.itemA(), r.countA());
        if (r.itemB() != null) takeItem(r.itemB(), r.countB());
    }

    private int countItem(Item target) {
        int total = 0;
        for (int i = 0; i < SIZE; i++) {
            ItemStack s = items.getStackInSlot(i);
            if (s.is(target)) total += s.getCount();
        }
        return total;
    }

    private void takeItem(Item target, int amount) {
        int left = amount;
        for (int i = 0; i < SIZE && left > 0; i++) {
            ItemStack s = items.getStackInSlot(i);
            if (!s.is(target)) continue;
            int take = Math.min(left, s.getCount());
            items.extractItem(i, take, false);
            left -= take;
        }
    }

    @Override
    protected void onIdle() {
        setLit(false);
    }

    @Nullable
    @Override
    public IItemHandler getPortItemHandler() {
        return isFormed() ? portItemHandler : null;
    }

    @Nullable
    @Override
    public IFluidHandler getPortFluidHandler() {
        return isFormed() ? portFluidHandler : null;
    }

    @Override
    public void dropContents() {
        if (level == null) return;
        for (int i = 0; i < SIZE; i++) {
            ItemStack s = items.getStackInSlot(i);
            if (!s.isEmpty()) {
                Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), s);
                items.setStackInSlot(i, ItemStack.EMPTY);
            }
        }
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new JuicerMenu(containerId, playerInventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        tag.put("OutputTank", outputTank.writeToNBT(registries, new CompoundTag()));
        tag.putInt("RecipeIndex", recipeIndex);
        tag.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Items")) items.deserializeNBT(registries, tag.getCompound("Items"));
        if (tag.contains("OutputTank")) outputTank.readFromNBT(registries, tag.getCompound("OutputTank"));
        recipeIndex = Math.floorMod(tag.getInt("RecipeIndex"), RECIPE_COUNT);
        progress = tag.getInt("Progress");
    }

    private class PortItemHandler implements IItemHandler {
        @Override public int getSlots() { return SIZE; }
        @Override public ItemStack getStackInSlot(int slot) { return items.getStackInSlot(slot); }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            JuicerRecipe r = recipeFor(recipeIndex);
            if (slot == SLOT_A && stack.is(r.itemA())) return items.insertItem(SLOT_A, stack, simulate);
            if (slot == SLOT_B && r.itemB() != null && stack.is(r.itemB())) return items.insertItem(SLOT_B, stack, simulate);
            return stack;
        }

        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return ItemStack.EMPTY; }
        @Override public int getSlotLimit(int slot) { return items.getSlotLimit(slot); }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            JuicerRecipe r = recipeFor(recipeIndex);
            return (slot == SLOT_A && stack.is(r.itemA())) || (slot == SLOT_B && r.itemB() != null && stack.is(r.itemB()));
        }
    }

    private class DrainOnlyFluidHandler implements IFluidHandler {
        @Override public int getTanks() { return 1; }
        @Override public FluidStack getFluidInTank(int tank) { return outputTank.getFluid(); }
        @Override public int getTankCapacity(int tank) { return TANK_CAPACITY; }
        @Override public boolean isFluidValid(int tank, FluidStack stack) { return false; }
        @Override public int fill(FluidStack resource, FluidAction action) { return 0; }
        @Override public FluidStack drain(FluidStack resource, FluidAction action) { return outputTank.drain(resource, action); }
        @Override public FluidStack drain(int maxDrain, FluidAction action) { return outputTank.drain(maxDrain, action); }
    }
}
