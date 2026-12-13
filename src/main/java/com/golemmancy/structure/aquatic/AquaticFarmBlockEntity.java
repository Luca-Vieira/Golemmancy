package com.golemmancy.structure.aquatic;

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
import net.minecraft.util.RandomSource;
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
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Farm Aquática (§8.3): gera recursos do mar continuamente (Alga, Bacalhau, Salmão, Saco de Tinta,
 * Fragmento/Cristal de Prismarinho, Concha de Náutilo e raro Coração do Mar) em 6 slots de saída.
 *
 * <ul>
 *   <li><b>Upgrade de Líquidos com Água (250 mB):</b> +50% velocidade.</li>
 *   <li><b>Upgrade de Líquidos com Suco (250 mB):</b> 2× drops por ciclo!</li>
 *   <li><b>Manivela (+50%)</b> e <b>Golem de Cobre (+25% em estações de líquidos)</b> acumulam.</li>
 * </ul>
 */
public class AquaticFarmBlockEntity extends StationControllerBlockEntity implements MenuProvider {
    public static final int OUTPUT_SLOTS = 6;
    public static final int BASE_TICKS = 110;
    public static final int FLUID_PER_CYCLE = 250;

    public static final int DATA_PROGRESS = 0;
    public static final int DATA_TOTAL = 1;
    public static final int DATA_STATUS = 2;
    public static final int DATA_UPGRADES = 3;
    public static final int DATA_COUNT = 4;

    private record Drop(Item item, int weight, int min, int max) {}

    private static final Drop[] DROPS = {
            new Drop(Items.KELP, 26, 2, 4),
            new Drop(Items.COD, 20, 1, 2),
            new Drop(Items.SALMON, 14, 1, 2),
            new Drop(Items.INK_SAC, 14, 1, 2),
            new Drop(Items.PRISMARINE_SHARD, 12, 1, 2),
            new Drop(Items.PRISMARINE_CRYSTALS, 8, 1, 2),
            new Drop(Items.NAUTILUS_SHELL, 4, 1, 1),
            new Drop(Items.HEART_OF_THE_SEA, 2, 1, 1)
    };
    private static final int TOTAL_WEIGHT = 100;

    private final ItemStackHandler outputs = new ItemStackHandler(OUTPUT_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final IItemHandler portHandler = new PortItemHandler();

    private int progress;
    private int workTotal = BASE_TICKS;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_PROGRESS -> progress;
                case DATA_TOTAL -> workTotal;
                case DATA_STATUS -> getStatus().ordinal();
                case DATA_UPGRADES -> getUpgradeSummaryMask();
                default -> 0;
            };
        }

        @Override public void set(int index, int value) {}
        @Override public int getCount() { return DATA_COUNT; }
    };

    public AquaticFarmBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.AQUATIC_FARM.get(), pos, state);
    }

    public ItemStackHandler getOutputs() {
        return outputs;
    }

    public ContainerData getData() {
        return data;
    }

    @Override
    protected StationStatus work() {
        if (level == null) return StationStatus.NOT_FORMED;

        // Só para se todos os 6 slots estiverem lotados (cheio = parar e esperar).
        if (isCompletelyFull()) {
            setLit(false);
            return StationStatus.OUTPUT_FULL;
        }

        var op = getOperatorGolem();
        if (op != null && (level.getGameTime() & 1L) == 0) op.drainWind(1);

        boolean hasFluid = hasUpgrade(StructureUpgradeBlock.Kind.FLUID);
        boolean juiceBoost = hasFluid && hasUpgradeFluid(ModFluids.JUICE.get(), FLUID_PER_CYCLE);
        boolean waterBoost = !juiceBoost && hasFluid && hasUpgradeFluid(Fluids.WATER, FLUID_PER_CYCLE);

        float speed = (op == null ? 1.0F : op.getFluidStationSpeedMultiplier())
                * getUpgradeSpeedMultiplier() * getFluidResearchMultiplier();
        if (waterBoost) speed *= 1.5F;
        workTotal = Math.max(20, Math.round(BASE_TICKS / speed));
        setLit(true);

        if (++progress >= workTotal) {
            progress = 0;
            int mult = 1;
            if (juiceBoost && consumeUpgradeFluid(ModFluids.JUICE.get(), FLUID_PER_CYCLE)) {
                mult = 2;
            } else if (waterBoost) {
                consumeUpgradeFluid(Fluids.WATER, FLUID_PER_CYCLE);
            }
            ItemStack drop = rollDrop(level.random, mult);
            ItemHandlerHelper.insertItemStacked(outputs, drop, false);
            setChanged();
        }
        return StationStatus.WORKING;
    }

    private ItemStack rollDrop(RandomSource random, int multiplier) {
        int roll = random.nextInt(TOTAL_WEIGHT);
        int acc = 0;
        for (Drop d : DROPS) {
            acc += d.weight();
            if (roll < acc) {
                int qty = d.min() + random.nextInt(d.max() - d.min() + 1);
                return new ItemStack(d.item(), qty * multiplier);
            }
        }
        return new ItemStack(Items.KELP, 2 * multiplier);
    }

    private boolean isCompletelyFull() {
        for (int i = 0; i < OUTPUT_SLOTS; i++) {
            ItemStack s = outputs.getStackInSlot(i);
            if (s.isEmpty() || s.getCount() < s.getMaxStackSize()) return false;
        }
        return true;
    }

    @Override
    protected void onIdle() {
        setLit(false);
    }

    @Nullable
    @Override
    public IItemHandler getPortItemHandler() {
        return isFormed() ? portHandler : null;
    }

    @Override
    public void dropContents() {
        if (level == null) return;
        for (int i = 0; i < outputs.getSlots(); i++) {
            ItemStack s = outputs.getStackInSlot(i);
            if (!s.isEmpty()) {
                Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), s);
                outputs.setStackInSlot(i, ItemStack.EMPTY);
            }
        }
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new AquaticFarmMenu(containerId, playerInventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Outputs", outputs.serializeNBT(registries));
        tag.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Outputs")) outputs.deserializeNBT(registries, tag.getCompound("Outputs"));
        progress = tag.getInt("Progress");
    }

    private class PortItemHandler implements IItemHandler {
        @Override public int getSlots() { return OUTPUT_SLOTS; }
        @Override public ItemStack getStackInSlot(int slot) { return outputs.getStackInSlot(slot); }
        @Override public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) { return stack; }
        @Override public ItemStack extractItem(int slot, int amount, boolean simulate) { return outputs.extractItem(slot, amount, simulate); }
        @Override public int getSlotLimit(int slot) { return outputs.getSlotLimit(slot); }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return false; }
    }
}
