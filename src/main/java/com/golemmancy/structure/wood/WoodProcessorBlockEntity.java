package com.golemmancy.structure.wood;

import java.util.Map;

import javax.annotation.Nullable;

import com.golemmancy.entity.WoodGolem;
import com.golemmancy.registry.ModBlockEntities;
import com.golemmancy.structure.StationControllerBlockEntity;
import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.upgrade.StructureUpgradeBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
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
 * Processador de Madeira (§8.3): serra qualquer tronco com <b>50% mais rendimento</b> que a bancada!
 *
 * <ul>
 *   <li><b>Modo 0 (Tábuas):</b> 1 tronco → <b>6 tábuas</b> + 25% de chance de 1 Papel.</li>
 *   <li><b>Modo 1 (Gravetos):</b> 1 tronco → <b>12 gravetos</b>.</li>
 *   <li><b>Modo 2 (Descascado):</b> 1 tronco → <b>1 tronco descascado</b> + 1 graveto.</li>
 *   <li><b>Modo 3 (Lajes):</b> 1 tronco → <b>12 lajes</b> daquela madeira.</li>
 *   <li><b>Bônus:</b> Golem de Madeira trabalha <b>+30% mais rápido</b>; Manivela +50%; Energia (200 RF) +50%.</li>
 * </ul>
 */
public class WoodProcessorBlockEntity extends StationControllerBlockEntity implements MenuProvider {
    public static final int INPUT_SLOT = 0;
    public static final int OUTPUT_MAIN = 1;
    public static final int OUTPUT_EXTRA = 2;
    public static final int SIZE = 3;

    public static final int MODE_PLANKS = 0;
    public static final int MODE_STICKS = 1;
    public static final int MODE_STRIPPED = 2;
    public static final int MODE_SLABS = 3;
    public static final int MODE_COUNT = 4;

    public static final int BASE_TICKS = 60;
    public static final int ENERGY_BOOST_RF = 200;

    public static final int DATA_PROGRESS = 0;
    public static final int DATA_TOTAL = 1;
    public static final int DATA_STATUS = 2;
    public static final int DATA_MODE = 3;
    public static final int DATA_UPGRADES = 4;
    public static final int DATA_COUNT = 5;

    private record WoodFamily(Item planks, Item stripped, Item slab) {}

    private static final Map<Item, WoodFamily> FAMILIES = Map.ofEntries(
            Map.entry(Items.OAK_LOG, new WoodFamily(Items.OAK_PLANKS, Items.STRIPPED_OAK_LOG, Items.OAK_SLAB)),
            Map.entry(Items.SPRUCE_LOG, new WoodFamily(Items.SPRUCE_PLANKS, Items.STRIPPED_SPRUCE_LOG, Items.SPRUCE_SLAB)),
            Map.entry(Items.BIRCH_LOG, new WoodFamily(Items.BIRCH_PLANKS, Items.STRIPPED_BIRCH_LOG, Items.BIRCH_SLAB)),
            Map.entry(Items.JUNGLE_LOG, new WoodFamily(Items.JUNGLE_PLANKS, Items.STRIPPED_JUNGLE_LOG, Items.JUNGLE_SLAB)),
            Map.entry(Items.ACACIA_LOG, new WoodFamily(Items.ACACIA_PLANKS, Items.STRIPPED_ACACIA_LOG, Items.ACACIA_SLAB)),
            Map.entry(Items.DARK_OAK_LOG, new WoodFamily(Items.DARK_OAK_PLANKS, Items.STRIPPED_DARK_OAK_LOG, Items.DARK_OAK_SLAB)),
            Map.entry(Items.MANGROVE_LOG, new WoodFamily(Items.MANGROVE_PLANKS, Items.STRIPPED_MANGROVE_LOG, Items.MANGROVE_SLAB)),
            Map.entry(Items.CHERRY_LOG, new WoodFamily(Items.CHERRY_PLANKS, Items.STRIPPED_CHERRY_LOG, Items.CHERRY_SLAB)),
            Map.entry(Items.CRIMSON_STEM, new WoodFamily(Items.CRIMSON_PLANKS, Items.STRIPPED_CRIMSON_STEM, Items.CRIMSON_SLAB)),
            Map.entry(Items.WARPED_STEM, new WoodFamily(Items.WARPED_PLANKS, Items.STRIPPED_WARPED_STEM, Items.WARPED_SLAB))
    );

    private final ItemStackHandler items = new ItemStackHandler(SIZE) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot != INPUT_SLOT || stack.is(ItemTags.LOGS);
        }
    };
    private final IItemHandler outputs = new RangedWrapper(items, OUTPUT_MAIN, SIZE);
    private final IItemHandler portHandler = new PortItemHandler();

    private int mode = MODE_PLANKS;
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

        @Override
        public void set(int index, int value) {}

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public WoodProcessorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.WOOD_PROCESSOR.get(), pos, state);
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
        this.mode = Math.floorMod(mode, MODE_COUNT);
        this.progress = 0;
        setChanged();
    }

    public void cycleMode() {
        setMode(mode + 1);
    }

    @Override
    protected StationStatus work() {
        if (level == null) return StationStatus.NOT_FORMED;
        ItemStack input = items.getStackInSlot(INPUT_SLOT);
        if (input.isEmpty() || !input.is(ItemTags.LOGS)) {
            progress = 0;
            setLit(false);
            return StationStatus.NO_INPUT;
        }

        ItemStack mainOut = outputFor(input, mode);
        if (mainOut.isEmpty()) {
            progress = 0;
            setLit(false);
            return StationStatus.NO_RECIPE;
        }
        if (!ItemHandlerHelper.insertItemStacked(outputs, mainOut.copy(), true).isEmpty()) {
            setLit(false);
            return StationStatus.OUTPUT_FULL;
        }

        var op = getOperatorGolem();
        if (op != null && (level.getGameTime() & 1L) == 0) op.drainWind(1);

        float speed = op == null ? 1.0F : op.getStationSpeedMultiplier();
        if (op instanceof WoodGolem) speed *= 1.3F;
        speed *= getUpgradeSpeedMultiplier();
        boolean rfBoost = hasUpgrade(StructureUpgradeBlock.Kind.ENERGY) && hasUpgradeEnergy(ENERGY_BOOST_RF);
        if (rfBoost) speed *= 1.5F;

        workTotal = Math.max(10, Math.round(BASE_TICKS / speed));
        setLit(true);

        if (++progress >= workTotal) {
            progress = 0;
            items.extractItem(INPUT_SLOT, 1, false);
            if (rfBoost) consumeUpgradeEnergy(ENERGY_BOOST_RF);
            ItemHandlerHelper.insertItemStacked(outputs, mainOut, false);
            ItemStack bonus = bonusFor(mode);
            if (!bonus.isEmpty()) {
                ItemHandlerHelper.insertItemStacked(outputs, bonus, false);
            }
            setChanged();
        }
        return StationStatus.WORKING;
    }

    private ItemStack outputFor(ItemStack log, int mode) {
        WoodFamily fam = FAMILIES.getOrDefault(log.getItem(),
                new WoodFamily(Items.OAK_PLANKS, Items.STRIPPED_OAK_LOG, Items.OAK_SLAB));
        return switch (mode) {
            case MODE_STICKS -> new ItemStack(Items.STICK, 12);
            case MODE_STRIPPED -> new ItemStack(fam.stripped(), 1);
            case MODE_SLABS -> new ItemStack(fam.slab(), 12);
            default -> new ItemStack(fam.planks(), 6);
        };
    }

    private ItemStack bonusFor(int mode) {
        if (mode == MODE_STRIPPED) return new ItemStack(Items.STICK, 1);
        if (mode == MODE_PLANKS && level != null && level.random.nextFloat() < 0.25F) {
            return new ItemStack(Items.PAPER, 1);
        }
        return ItemStack.EMPTY;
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
        for (int i = 0; i < items.getSlots(); i++) {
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
        return new WoodProcessorMenu(containerId, playerInventory, this);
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
        mode = Math.floorMod(tag.getInt("Mode"), MODE_COUNT);
        progress = tag.getInt("Progress");
    }

    private class PortItemHandler implements IItemHandler {
        @Override public int getSlots() { return SIZE; }
        @Override public ItemStack getStackInSlot(int slot) { return items.getStackInSlot(slot); }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot != INPUT_SLOT || !stack.is(ItemTags.LOGS)) return stack;
            return items.insertItem(INPUT_SLOT, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot < OUTPUT_MAIN) return ItemStack.EMPTY;
            return items.extractItem(slot, amount, simulate);
        }

        @Override public int getSlotLimit(int slot) { return items.getSlotLimit(slot); }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return slot == INPUT_SLOT && stack.is(ItemTags.LOGS); }
    }
}
