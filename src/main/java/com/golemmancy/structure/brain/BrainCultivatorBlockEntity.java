package com.golemmancy.structure.brain;

import javax.annotation.Nullable;

import com.golemmancy.registry.ModBlockEntities;
import com.golemmancy.registry.ModBlocks;
import com.golemmancy.registry.ModFluids;
import com.golemmancy.registry.ModItems;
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
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.wrapper.RangedWrapper;

/**
 * Cultivador de Cérebros (§3.3 / §8.3): produz <b>Cérebro Simples</b> (nível 1) e <b>Cérebro Avançado</b> (nível 2).
 *
 * <ul>
 *   <li><b>Cérebro Simples:</b> 4 Papel + 4 Redstone + 2 Lingotes de Ouro + 500 mB de Suco (via Upgrade de Líquidos).</li>
 *   <li><b>Cérebro Avançado:</b> 1 Cérebro Simples + 2 Diamantes + 4 Pedras Luminosas + 1.000 mB de Suco + 2.000 RF (Upgrades de Líquidos e Energia).</li>
 *   <li><b>Sinergia com Pesquisa (§8.3):</b> construído ao lado (até 4 blocos) de uma <b>Bancada de Pesquisa</b>,
 *       trabalha <b>+50% mais rápido</b>! Acumula com Manivela e Argila/Ferro.</li>
 * </ul>
 */
public class BrainCultivatorBlockEntity extends StationControllerBlockEntity implements MenuProvider {
    public static final int INPUT_START = 0;
    public static final int INPUT_COUNT = 3;
    public static final int OUTPUT_SLOT = 3;
    public static final int SIZE = 4;

    public static final int MODE_SIMPLE = 0;
    public static final int MODE_ADVANCED = 1;

    public static final int SIMPLE_TICKS = 120;
    public static final int ADVANCED_TICKS = 180;
    public static final int SIMPLE_JUICE_MB = 500;
    public static final int ADVANCED_JUICE_MB = 1000;
    public static final int ADVANCED_RF = 2000;

    private static final int BENCH_CHECK_INTERVAL = 40;

    public static final int DATA_PROGRESS = 0;
    public static final int DATA_TOTAL = 1;
    public static final int DATA_STATUS = 2;
    public static final int DATA_MODE = 3;
    public static final int DATA_BENCH_BONUS = 4;
    public static final int DATA_UPGRADES = 5;
    public static final int DATA_COUNT = 6;

    private final ItemStackHandler items = new ItemStackHandler(SIZE) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final IItemHandler outputs = new RangedWrapper(items, OUTPUT_SLOT, OUTPUT_SLOT + 1);
    private final IItemHandler portHandler = new PortItemHandler();

    private int mode = MODE_SIMPLE;
    private int progress;
    private int workTotal = SIMPLE_TICKS;
    private int benchCooldown;
    private boolean nearResearchBench;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_PROGRESS -> progress;
                case DATA_TOTAL -> workTotal;
                case DATA_STATUS -> getStatus().ordinal();
                case DATA_MODE -> mode;
                case DATA_BENCH_BONUS -> nearResearchBench ? 1 : 0;
                case DATA_UPGRADES -> getUpgradeSummaryMask();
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

    public BrainCultivatorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BRAIN_CULTIVATOR.get(), pos, state);
    }

    public ItemStackHandler getItems() {
        return items;
    }

    public ContainerData getData() {
        return data;
    }

    public int getMode() {
        return mode;
    }

    public void setMode(int mode) {
        this.mode = mode == MODE_ADVANCED ? MODE_ADVANCED : MODE_SIMPLE;
        this.progress = 0;
        setChanged();
    }

    public void toggleMode() {
        setMode(mode == MODE_SIMPLE ? MODE_ADVANCED : MODE_SIMPLE);
    }

    public boolean isNearResearchBench() {
        return nearResearchBench;
    }

    @Override
    protected void onFormed() {
        benchCooldown = 0;
        refreshResearchBenchBonus();
    }

    @Override
    protected StationStatus work() {
        if (level == null) return StationStatus.NOT_FORMED;
        if (--benchCooldown <= 0) {
            benchCooldown = BENCH_CHECK_INTERVAL;
            refreshResearchBenchBonus();
        }

        boolean adv = mode == MODE_ADVANCED;
        if (!hasRequiredItems(adv)) {
            progress = 0;
            setLit(false);
            return StationStatus.NO_INPUT;
        }
        int juiceNeeded = adv ? ADVANCED_JUICE_MB : SIMPLE_JUICE_MB;
        if (!hasUpgrade(StructureUpgradeBlock.Kind.FLUID)) {
            progress = 0;
            setLit(false);
            return StationStatus.MISSING_UPGRADE;
        }
        if (!hasUpgradeFluid(ModFluids.JUICE.get(), juiceNeeded)) {
            setLit(false);
            return StationStatus.NO_FLUID;
        }
        if (adv) {
            if (!hasUpgrade(StructureUpgradeBlock.Kind.ENERGY)) {
                progress = 0;
                setLit(false);
                return StationStatus.MISSING_UPGRADE;
            }
            if (!hasUpgradeEnergy(ADVANCED_RF)) {
                setLit(false);
                return StationStatus.NO_ENERGY;
            }
        }

        ItemStack result = new ItemStack(adv ? ModItems.ADVANCED_BRAIN.get() : ModItems.SIMPLE_BRAIN.get());
        if (!ItemHandlerHelper.insertItemStacked(outputs, result.copy(), true).isEmpty()) {
            setLit(false);
            return StationStatus.OUTPUT_FULL;
        }

        var op = getOperatorGolem();
        if (op != null && (level.getGameTime() & 1L) == 0) {
            op.drainWind(1);
        }

        float speed = (op == null ? 1.0F : op.getStationSpeedMultiplier()) * getUpgradeSpeedMultiplier();
        if (nearResearchBench) speed *= 1.5F;
        workTotal = Math.max(1, Math.round((adv ? ADVANCED_TICKS : SIMPLE_TICKS) / speed));
        setLit(true);

        if (++progress >= workTotal) {
            progress = 0;
            consumeRequiredItems(adv);
            consumeUpgradeFluid(ModFluids.JUICE.get(), juiceNeeded);
            if (adv) consumeUpgradeEnergy(ADVANCED_RF);
            ItemHandlerHelper.insertItemStacked(outputs, result, false);
            setChanged();
        }
        return StationStatus.WORKING;
    }

    @Override
    protected void onIdle() {
        setLit(false);
    }

    private void refreshResearchBenchBonus() {
        if (level == null) {
            nearResearchBench = false;
            return;
        }
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -4; dx <= 4; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -4; dz <= 4; dz++) {
                    cursor.set(worldPosition.getX() + dx, worldPosition.getY() + dy, worldPosition.getZ() + dz);
                    if (level.isLoaded(cursor) && level.getBlockState(cursor).is(ModBlocks.RESEARCH_BENCH.get())) {
                        nearResearchBench = true;
                        return;
                    }
                }
            }
        }
        nearResearchBench = false;
    }

    private boolean hasRequiredItems(boolean adv) {
        if (!adv) {
            return countItem(Items.PAPER) >= 4 && countItem(Items.REDSTONE) >= 4 && countItem(Items.GOLD_INGOT) >= 2;
        }
        return countItem(ModItems.SIMPLE_BRAIN.get()) >= 1
                && countItem(Items.DIAMOND) >= 2
                && countItem(Items.GLOWSTONE_DUST) >= 4;
    }

    private void consumeRequiredItems(boolean adv) {
        if (!adv) {
            takeItem(Items.PAPER, 4);
            takeItem(Items.REDSTONE, 4);
            takeItem(Items.GOLD_INGOT, 2);
        } else {
            takeItem(ModItems.SIMPLE_BRAIN.get(), 1);
            takeItem(Items.DIAMOND, 2);
            takeItem(Items.GLOWSTONE_DUST, 4);
        }
    }

    private int countItem(Item item) {
        int total = 0;
        for (int i = INPUT_START; i < INPUT_START + INPUT_COUNT; i++) {
            ItemStack s = items.getStackInSlot(i);
            if (!s.isEmpty() && s.is(item)) total += s.getCount();
        }
        return total;
    }

    private void takeItem(Item item, int count) {
        int rem = count;
        for (int i = INPUT_START; i < INPUT_START + INPUT_COUNT && rem > 0; i++) {
            ItemStack s = items.getStackInSlot(i);
            if (s.isEmpty() || !s.is(item)) continue;
            int take = Math.min(rem, s.getCount());
            items.extractItem(i, take, false);
            rem -= take;
        }
    }

    @Override
    public IItemHandler getPortItemHandler() {
        return portHandler;
    }

    @Override
    public void dropContents() {
        if (level == null) return;
        for (int i = 0; i < SIZE; i++) {
            ItemStack s = items.getStackInSlot(i);
            if (s.isEmpty()) continue;
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), s);
            items.setStackInSlot(i, ItemStack.EMPTY);
        }
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new BrainCultivatorMenu(containerId, inventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        tag.putInt("Mode", mode);
        tag.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Items")) items.deserializeNBT(registries, tag.getCompound("Items"));
        mode = tag.getInt("Mode") == MODE_ADVANCED ? MODE_ADVANCED : MODE_SIMPLE;
        progress = tag.getInt("Progress");
    }

    private class PortItemHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return SIZE;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return isItemValid(slot, stack) ? items.insertItem(slot, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == OUTPUT_SLOT ? items.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (mode == MODE_SIMPLE) {
                return (slot == 0 && stack.is(Items.PAPER))
                        || (slot == 1 && stack.is(Items.REDSTONE))
                        || (slot == 2 && stack.is(Items.GOLD_INGOT));
            }
            return (slot == 0 && stack.is(ModItems.SIMPLE_BRAIN.get()))
                    || (slot == 1 && stack.is(Items.DIAMOND))
                    || (slot == 2 && stack.is(Items.GLOWSTONE_DUST));
        }
    }
}
