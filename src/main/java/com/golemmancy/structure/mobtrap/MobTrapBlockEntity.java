package com.golemmancy.structure.mobtrap;

import javax.annotation.Nullable;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.entity.IronGolem;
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
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Mobtrap (§8.3): gera espólios de monstros sem criar entidades no mundo (zero lag!).
 * Exige um <b>golem lutador</b> (qualquer arma nos braços; Golem de Ferro +25% mais rápido).
 *
 * <ul>
 *   <li><b>Modo 0 (Overworld):</b> Carne Podre, Osso, Flecha, Fio, Pólvora, Olho de Aranha (base).</li>
 *   <li><b>Modo 1 (Nether):</b> exige 500 RF ou 250 mB Suco → Vara de Blaze, Lágrima de Ghast, Creme de Magma, Carvão, Pepita de Ouro.</li>
 *   <li><b>Modo 2 (End / Raro):</b> exige 1.000 RF + 250 mB Suco → Pérola de Ender, Casco de Shulker, Membrana de Phantom, Bola de Slime.</li>
 * </ul>
 */
public class MobTrapBlockEntity extends StationControllerBlockEntity implements MenuProvider {
    public static final int OUTPUT_SLOTS = 6;
    public static final int MODE_OVERWORLD = 0;
    public static final int MODE_NETHER = 1;
    public static final int MODE_END = 2;
    public static final int MODE_COUNT = 3;

    public static final int BASE_TICKS = 100;
    public static final int NETHER_RF = 500;
    public static final int NETHER_JUICE = 250;
    public static final int END_RF = 1000;
    public static final int END_JUICE = 250;

    public static final int DATA_PROGRESS = 0;
    public static final int DATA_TOTAL = 1;
    public static final int DATA_STATUS = 2;
    public static final int DATA_MODE = 3;
    public static final int DATA_UPGRADES = 4;
    public static final int DATA_COUNT = 5;

    private record Drop(Item item, int weight, int min, int max) {}

    private static final Drop[] OVERWORLD_DROPS = {
            new Drop(Items.ROTTEN_FLESH, 24, 2, 4),
            new Drop(Items.BONE, 22, 1, 3),
            new Drop(Items.ARROW, 14, 2, 4),
            new Drop(Items.STRING, 16, 1, 3),
            new Drop(Items.GUNPOWDER, 14, 1, 2),
            new Drop(Items.SPIDER_EYE, 10, 1, 2)
    };
    private static final Drop[] NETHER_DROPS = {
            new Drop(Items.BLAZE_ROD, 28, 1, 2),
            new Drop(Items.MAGMA_CREAM, 24, 1, 2),
            new Drop(Items.GOLD_NUGGET, 22, 3, 6),
            new Drop(Items.COAL, 16, 1, 3),
            new Drop(Items.GHAST_TEAR, 10, 1, 1)
    };
    private static final Drop[] END_DROPS = {
            new Drop(Items.ENDER_PEARL, 35, 1, 2),
            new Drop(Items.SLIME_BALL, 25, 2, 4),
            new Drop(Items.PHANTOM_MEMBRANE, 22, 1, 2),
            new Drop(Items.SHULKER_SHELL, 18, 1, 1)
    };

    private final ItemStackHandler outputs = new ItemStackHandler(OUTPUT_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final IItemHandler portHandler = new PortItemHandler();

    private int mode = MODE_OVERWORLD;
    private int progress;
    private int workTotal = BASE_TICKS;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_PROGRESS -> progress;
                case DATA_TOTAL -> workTotal;
                case DATA_STATUS -> getStatus().ordinal();
                case DATA_MODE -> mode;
                case DATA_UPGRADES -> getUpgradeSummaryMask();
                default -> 0;
            };
        }

        @Override public void set(int index, int value) {}
        @Override public int getCount() { return DATA_COUNT; }
    };

    public MobTrapBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MOB_TRAP.get(), pos, state);
    }

    public ItemStackHandler getOutputs() {
        return outputs;
    }

    public ContainerData getData() {
        return data;
    }

    public int getMode() {
        return mode;
    }

    public void setMode(int mode) {
        this.mode = Math.floorMod(mode, MODE_COUNT);
        this.progress = 0;
        setChanged();
    }

    public void cycleMode() {
        setMode(mode + 1);
    }

    /** Exige um golem lutador (com arma nos braços). */
    @Override
    public boolean canOperate(BaseGolem golem) {
        return golem.isFighter();
    }

    @Override
    protected StationStatus work() {
        if (level == null) return StationStatus.NOT_FORMED;
        if (isCompletelyFull()) {
            setLit(false);
            return StationStatus.OUTPUT_FULL;
        }

        if (mode == MODE_NETHER) {
            boolean hasE = hasUpgrade(StructureUpgradeBlock.Kind.ENERGY);
            boolean hasF = hasUpgrade(StructureUpgradeBlock.Kind.FLUID);
            if (!hasE && !hasF) {
                progress = 0;
                setLit(false);
                return StationStatus.MISSING_UPGRADE;
            }
            boolean okE = hasE && hasUpgradeEnergy(NETHER_RF);
            boolean okF = hasF && hasUpgradeFluid(ModFluids.JUICE.get(), NETHER_JUICE);
            if (!okE && !okF) {
                setLit(false);
                return hasE ? StationStatus.NO_ENERGY : StationStatus.NO_FLUID;
            }
        } else if (mode == MODE_END) {
            if (!hasUpgrade(StructureUpgradeBlock.Kind.ENERGY) || !hasUpgrade(StructureUpgradeBlock.Kind.FLUID)) {
                progress = 0;
                setLit(false);
                return StationStatus.MISSING_UPGRADE;
            }
            if (!hasUpgradeEnergy(END_RF)) {
                setLit(false);
                return StationStatus.NO_ENERGY;
            }
            if (!hasUpgradeFluid(ModFluids.JUICE.get(), END_JUICE)) {
                setLit(false);
                return StationStatus.NO_FLUID;
            }
        }

        var op = getOperatorGolem();
        if (op != null && (level.getGameTime() & 1L) == 0) op.drainWind(1);

        float speed = getUpgradeSpeedMultiplier();
        if (op instanceof IronGolem) speed *= 1.25F;
        workTotal = Math.max(20, Math.round(BASE_TICKS / speed));
        setLit(true);

        if (++progress >= workTotal) {
            progress = 0;
            if (mode == MODE_NETHER) {
                if (hasUpgradeEnergy(NETHER_RF)) consumeUpgradeEnergy(NETHER_RF);
                else consumeUpgradeFluid(ModFluids.JUICE.get(), NETHER_JUICE);
            } else if (mode == MODE_END) {
                consumeUpgradeEnergy(END_RF);
                consumeUpgradeFluid(ModFluids.JUICE.get(), END_JUICE);
            }
            ItemStack drop = rollDrop(level.random, mode);
            ItemHandlerHelper.insertItemStacked(outputs, drop, false);
            setChanged();
        }
        return StationStatus.WORKING;
    }

    private ItemStack rollDrop(RandomSource random, int mode) {
        Drop[] table = switch (mode) {
            case MODE_NETHER -> NETHER_DROPS;
            case MODE_END -> END_DROPS;
            default -> OVERWORLD_DROPS;
        };
        int roll = random.nextInt(100);
        int acc = 0;
        for (Drop d : table) {
            acc += d.weight();
            if (roll < acc) {
                int qty = d.min() + random.nextInt(d.max() - d.min() + 1);
                return new ItemStack(d.item(), qty);
            }
        }
        return new ItemStack(table[0].item(), table[0].min());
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
        return new MobTrapMenu(containerId, playerInventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Outputs", outputs.serializeNBT(registries));
        tag.putInt("Mode", mode);
        tag.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Outputs")) outputs.deserializeNBT(registries, tag.getCompound("Outputs"));
        mode = Math.floorMod(tag.getInt("Mode"), MODE_COUNT);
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
