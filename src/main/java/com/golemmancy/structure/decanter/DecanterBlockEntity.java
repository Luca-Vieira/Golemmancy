package com.golemmancy.structure.decanter;

import com.golemmancy.structure.MachineRecipe;
import com.golemmancy.structure.MachineRecipes;
import javax.annotation.Nullable;

import com.golemmancy.registry.ModBlockEntities;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.wrapper.RangedWrapper;

/**
 * Decantador (§8.3): combina <b>Líquido</b> (via Upgrade de Líquidos) + <b>1 ou 2 itens</b>
 * para produzir sempre <b>1 item</b> na saída.
 *
 * <ul>
 *   <li><b>Modo 0 (Argila Hidratada):</b> 4 Terras + 250 mB Água → 8 Bolas de Argila.</li>
 *   <li><b>Modo 1 (Pedra Luminosa):</b> 4 Areias + 500 mB Suco → 4 Pós de Pedra Luminosa.</li>
 *   <li><b>Modo 2 (Obsidiana):</b> 4 Pedregulhos + 500 mB Lava → 2 Obsidianas.</li>
 *   <li><b>Modo 3 (Núcleo de Blob):</b> 2 Essências de Blob + 2 Quartzos + 500 mB Suco → 1 Núcleo de Blob.</li>
 * </ul>
 */
public class DecanterBlockEntity extends StationControllerBlockEntity implements MenuProvider {
    public static final int SLOT_A = 0;
    public static final int SLOT_B = 1;
    public static final int OUTPUT_SLOT = 2;
    public static final int SIZE = 3;
    public static final int BASE_TICKS = 90;
    public static final int ENERGY_BOOST_RF = 300;

    public static final int DATA_PROGRESS = 0;
    public static final int DATA_TOTAL = 1;
    public static final int DATA_STATUS = 2;
    public static final int DATA_RECIPE = 3;
    public static final int DATA_UPGRADES = 4;
    public static final int DATA_COUNT = 5;

    /** Processo escolhido (os processos vêm dos dados: {@code data/golemmancy/recipe/decanting/}). */
    @Nullable
    public MachineRecipe recipe() {
        return MachineRecipes.at(level, KIND, recipeIndex);
    }

    public static final MachineRecipe.Kind KIND = MachineRecipe.Kind.DECANTING;

    private final ItemStackHandler items = new ItemStackHandler(SIZE) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final IItemHandler outputs = new RangedWrapper(items, OUTPUT_SLOT, SIZE);
    private final IItemHandler portHandler = new PortItemHandler();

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
                case DATA_UPGRADES -> getUpgradeSummaryMask();
                default -> 0;
            };
        }

        @Override public void set(int index, int value) {}
        @Override public int getCount() { return DATA_COUNT; }
    };

    public DecanterBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DECANTER.get(), pos, state);
    }

    public ItemStackHandler getItems() {
        return items;
    }

    public ContainerData getData() {
        return data;
    }

    public int getRecipeIndex() {
        return recipeIndex;
    }

    public void setRecipeIndex(int index) {
        int count = MachineRecipes.count(level, KIND);
        this.recipeIndex = count == 0 ? 0 : Math.floorMod(index, count);
        this.progress = 0;
        setChanged();
    }

    public void cycleRecipe() {
        setRecipeIndex(recipeIndex + 1);
    }

    @Override
    protected StationStatus work() {
        if (level == null) return StationStatus.NOT_FORMED;
        MachineRecipe r = recipe();

        if (r == null || !hasInputs(r)) {
            progress = 0;
            setLit(false);
            return StationStatus.NO_INPUT;
        }
        boolean needsFluid = !r.fluid().isEmpty();
        if (needsFluid && !hasUpgrade(StructureUpgradeBlock.Kind.FLUID)) {
            progress = 0;
            setLit(false);
            return StationStatus.MISSING_UPGRADE;
        }
        if (needsFluid && !hasUpgradeFluid(r.fluid().getFluid(), r.fluid().getAmount())) {
            setLit(false);
            return StationStatus.NO_FLUID;
        }

        ItemStack out = r.result().copy();
        if (out.isEmpty()) {
            setLit(false);
            return StationStatus.NO_INPUT;
        }
        if (!ItemHandlerHelper.insertItemStacked(outputs, out.copy(), true).isEmpty()) {
            setLit(false);
            return StationStatus.OUTPUT_FULL;
        }

        var op = getOperatorGolem();
        if (op != null && (level.getGameTime() & 1L) == 0) op.drainWind(1);

        float speed = op == null ? 1.0F : Math.max(op.getStationSpeedMultiplier(), op.getFluidStationSpeedMultiplier());
        speed *= getUpgradeSpeedMultiplier() * getFluidResearchMultiplier();
        boolean rfBoost = hasUpgrade(StructureUpgradeBlock.Kind.ENERGY) && hasUpgradeEnergy(setting("energy_boost_rf", ENERGY_BOOST_RF));
        if (rfBoost) speed *= 1.5F;

        workTotal = Math.max(15, Math.round(setting("work_ticks", BASE_TICKS) / speed));
        setLit(true);

        if (++progress >= workTotal) {
            progress = 0;
            consumeInputs(r);
            if (needsFluid) consumeUpgradeFluid(r.fluid().getFluid(), r.fluid().getAmount());
            if (rfBoost) consumeUpgradeEnergy(setting("energy_boost_rf", ENERGY_BOOST_RF));
            ItemHandlerHelper.insertItemStacked(outputs, out, false);
            setChanged();
        }
        return StationStatus.WORKING;
    }

    private boolean hasInputs(MachineRecipe r) {
        for (var ing : r.ingredients()) {
            if (countItem(ing.ingredient()) < ing.count()) return false;
        }
        return true;
    }

    private void consumeInputs(MachineRecipe r) {
        for (var ing : r.ingredients()) takeItem(ing.ingredient(), ing.count());
    }

    private int countItem(net.minecraft.world.item.crafting.Ingredient target) {
        int total = 0;
        for (int i = 0; i < OUTPUT_SLOT; i++) {
            ItemStack s = items.getStackInSlot(i);
            if (!s.isEmpty() && target.test(s)) total += s.getCount();
        }
        return total;
    }

    private void takeItem(net.minecraft.world.item.crafting.Ingredient target, int amount) {
        int left = amount;
        for (int i = 0; i < OUTPUT_SLOT && left > 0; i++) {
            ItemStack s = items.getStackInSlot(i);
            if (s.isEmpty() || !target.test(s)) continue;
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
        return isFormed() ? portHandler : null;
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
        return new DecanterMenu(containerId, playerInventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        tag.putInt("RecipeIndex", recipeIndex);
        tag.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Items")) items.deserializeNBT(registries, tag.getCompound("Items"));
        recipeIndex = Math.max(0, tag.getInt("RecipeIndex"));
        progress = tag.getInt("Progress");
    }

    /** O espaço A recebe o 1º ingrediente do processo, o B o 2º. */
    private static boolean accepts(@Nullable MachineRecipe r, int slot, ItemStack stack) {
        if (r == null) return false;
        int i = slot == SLOT_A ? 0 : slot == SLOT_B ? 1 : -1;
        var ing = i < 0 ? null : r.ingredient(i);
        return ing != null && ing.ingredient().test(stack);
    }

    private class PortItemHandler implements IItemHandler {
        @Override public int getSlots() { return SIZE; }
        @Override public ItemStack getStackInSlot(int slot) { return items.getStackInSlot(slot); }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            MachineRecipe r = recipe();
            return accepts(r, slot, stack) ? items.insertItem(slot, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot != OUTPUT_SLOT) return ItemStack.EMPTY;
            return items.extractItem(OUTPUT_SLOT, amount, simulate);
        }

        @Override public int getSlotLimit(int slot) { return items.getSlotLimit(slot); }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            MachineRecipe r = recipe();
            return accepts(r, slot, stack);
        }
    }
}
