package com.golemmancy.structure.furnace;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import javax.annotation.Nullable;

import com.golemmancy.registry.ModBlockEntities;
import com.golemmancy.structure.StationControllerBlockEntity;
import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.upgrade.StructureUpgradeBlockEntity;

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
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.wrapper.RangedWrapper;

/**
 * Fornão: a fornalha grande. Usa as receitas de fornalha do próprio Minecraft (e de qualquer mod).
 *
 * <ul>
 *   <li><b>Receita designada:</b> o jogador escolhe o que o Fornão produz, e ele só faz aquilo.</li>
 *   <li><b>Crafting livre:</b> com o botão ligado, faz qualquer receita de fornalha que os itens permitirem.</li>
 *   <li>Cozinha <b>2× mais rápido</b> que a fornalha comum, e o fogo só queima enquanto trabalha.</li>
 * </ul>
 */
public class GreatFurnaceBlockEntity extends StationControllerBlockEntity implements MenuProvider {
    public static final int INPUT_START = 0;
    public static final int INPUT_COUNT = 3;
    public static final int FUEL_SLOT = 3;
    public static final int OUTPUT_START = 4;
    public static final int OUTPUT_COUNT = 3;
    public static final int SIZE = 7;

    /** Valores que a tela recebe do servidor. */
    public static final int DATA_PROGRESS = 0;
    public static final int DATA_TOTAL = 1;
    public static final int DATA_BURN = 2;
    public static final int DATA_BURN_TOTAL = 3;
    public static final int DATA_STATUS = 4;
    public static final int DATA_FREE = 5;
    public static final int DATA_COUNT = 6;

    private final ItemStackHandler items = new ItemStackHandler(SIZE) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final IItemHandler outputs = new RangedWrapper(items, OUTPUT_START, OUTPUT_START + OUTPUT_COUNT);
    private final IItemHandler portHandler = new PortItemHandler();

    private ItemStack designated = ItemStack.EMPTY;
    private boolean freeCrafting;
    private int progress;
    private int cookTotal;
    private int burnTime;
    private int burnDuration;

    /** Receitas já procuradas, por item (procurar receita a cada tick sairia caro). */
    private final Map<Item, Optional<RecipeHolder<SmeltingRecipe>>> recipeCache = new HashMap<>();

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_PROGRESS -> progress;
                case DATA_TOTAL -> cookTotal;
                case DATA_BURN -> burnTime;
                case DATA_BURN_TOTAL -> burnDuration;
                case DATA_STATUS -> getStatus().ordinal();
                case DATA_FREE -> freeCrafting ? 1 : 0;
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

    public GreatFurnaceBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GREAT_FURNACE.get(), pos, state);
    }

    public ItemStackHandler getItems() {
        return items;
    }

    public ContainerData getData() {
        return data;
    }

    // ---------------------------------------------------------------- receita

    public ItemStack getDesignated() {
        return designated;
    }

    /**
     * Designa a receita a partir de um item: se o item vai ao forno, designa o que ele vira
     * (ex.: minério de ferro → lingote); senão, designa o próprio item como resultado desejado.
     */
    public void designateFrom(ItemStack stack) {
        if (stack.isEmpty()) {
            designated = ItemStack.EMPTY;
        } else {
            Optional<RecipeHolder<SmeltingRecipe>> recipe = recipeFor(stack);
            designated = recipe.map(r -> resultOf(r).copyWithCount(1)).orElse(stack.copyWithCount(1));
        }
        progress = 0;
        setChanged();
    }

    public boolean isFreeCrafting() {
        return freeCrafting;
    }

    public void toggleFreeCrafting() {
        freeCrafting = !freeCrafting;
        progress = 0;
        setChanged();
    }

    private Optional<RecipeHolder<SmeltingRecipe>> recipeFor(ItemStack stack) {
        if (level == null || stack.isEmpty()) return Optional.empty();
        return recipeCache.computeIfAbsent(stack.getItem(), item -> level.getRecipeManager()
                .getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(new ItemStack(item)), level));
    }

    private ItemStack resultOf(RecipeHolder<SmeltingRecipe> recipe) {
        return recipe.value().getResultItem(level.registryAccess());
    }

    /** A receita deste item é uma que o Fornão aceita fazer agora? */
    private boolean accepts(RecipeHolder<SmeltingRecipe> recipe) {
        if (freeCrafting) return true;
        return !designated.isEmpty() && ItemStack.isSameItemSameComponents(resultOf(recipe), designated);
    }

    public boolean isValidInput(ItemStack stack) {
        Optional<RecipeHolder<SmeltingRecipe>> recipe = recipeFor(stack);
        return recipe.isPresent() && accepts(recipe.get());
    }

    public static boolean isFuel(ItemStack stack) {
        return stack.getBurnTime(RecipeType.SMELTING) > 0;
    }

    // ---------------------------------------------------------------- trabalho

    @Override
    protected StationStatus work() {
        if (designated.isEmpty() && !freeCrafting) {
            setLit(false);
            return StationStatus.NO_RECIPE;
        }
        int slot = -1;
        RecipeHolder<SmeltingRecipe> recipe = null;
        for (int i = INPUT_START; i < INPUT_START + INPUT_COUNT; i++) {
            ItemStack stack = items.getStackInSlot(i);
            if (stack.isEmpty()) continue;
            Optional<RecipeHolder<SmeltingRecipe>> found = recipeFor(stack);
            if (found.isPresent() && accepts(found.get())) {
                slot = i;
                recipe = found.get();
                break;
            }
        }
        if (recipe == null) {
            progress = 0;
            setLit(false);
            return StationStatus.NO_INPUT;
        }
        ItemStack result = resultOf(recipe);
        if (!ItemHandlerHelper.insertItemStacked(outputs, result.copy(), true).isEmpty()) {
            setLit(false);
            return StationStatus.OUTPUT_FULL;
        }
        if (burnTime <= 0 && !consumeFuel()) {
            setLit(false);
            return StationStatus.NO_FUEL;
        }

        burnTime--;
        setLit(true);
        var operator = getOperatorGolem();
        // Operar uma estrutura comum gasta corda devagar (1 ponto a cada 2 ticks).
        if (level != null && (level.getGameTime() & 1L) == 0 && operator != null) {
            operator.drainWind(1);
        }
        int baseCook = Math.max(1, recipe.value().getCookingTime() / 2);
        // Crafting livre é ~25% mais lento (D97); Golem de Argila trabalha 25% mais rápido.
        if (freeCrafting) baseCook = baseCook * 5 / 4;
        float speed = (operator != null ? operator.getStationSpeedMultiplier() : 1.0F) * getUpgradeSpeedMultiplier();
        cookTotal = Math.max(1, Math.round(baseCook / speed));
        if (++progress >= cookTotal) {
            progress = 0;
            items.extractItem(slot, 1, false);
            ItemHandlerHelper.insertItemStacked(outputs, result.copy(), false);
            notifyWorkDone();
        }
        return StationStatus.WORKING;
    }

    private boolean consumeFuel() {
        ItemStack fuel = items.getStackInSlot(FUEL_SLOT);
        int time = fuel.getBurnTime(RecipeType.SMELTING);
        if (time > 0) {
            ItemStack remainder = fuel.getCraftingRemainingItem();
            items.extractItem(FUEL_SLOT, 1, false);
            if (items.getStackInSlot(FUEL_SLOT).isEmpty() && !remainder.isEmpty()) items.setStackInSlot(FUEL_SLOT, remainder);
            burnTime = time;
            burnDuration = time;
            return true;
        }
        int upgradeBurn = consumeUpgradeCombustionFuel();
        if (upgradeBurn > 0) {
            burnTime = upgradeBurn;
            burnDuration = upgradeBurn;
            return true;
        }
        int fluidBurn = consumeUpgradeFurnaceFluid();
        if (fluidBurn > 0) {
            burnTime = fluidBurn;
            burnDuration = fluidBurn;
            return true;
        }
        if (consumeUpgradeEnergy(StructureUpgradeBlockEntity.FURNACE_RF_PER_STEP)) {
            burnTime = StructureUpgradeBlockEntity.FURNACE_RF_BURN_TICKS;
            burnDuration = StructureUpgradeBlockEntity.FURNACE_RF_BURN_TICKS;
            return true;
        }
        return false;
    }

    @Override
    protected void onIdle() {
        setLit(false);
    }

    // ---------------------------------------------------------------- portos

    @Override
    public IItemHandler getPortItemHandler() {
        return portHandler;
    }

    /**
     * O que os golems enxergam no porto: entregam ingredientes (vão para a entrada) e combustível
     * (vai para o combustível); retiram só o que ficou pronto.
     */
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
            if (slot < OUTPUT_START || slot >= OUTPUT_START + OUTPUT_COUNT) return ItemStack.EMPTY;
            return items.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot >= INPUT_START && slot < INPUT_START + INPUT_COUNT) return isValidInput(stack);
            if (slot == FUEL_SLOT) return isFuel(stack) && !isValidInput(stack);
            return false;
        }
    }

    // ---------------------------------------------------------------- tela

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new GreatFurnaceMenu(containerId, inventory, this);
    }

    @Override
    public void dropContents() {
        if (level == null) return;
        for (int i = 0; i < SIZE; i++) {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
                    items.getStackInSlot(i));
            items.setStackInSlot(i, ItemStack.EMPTY);
        }
    }

    // ---------------------------------------------------------------- salvar

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        if (!designated.isEmpty()) tag.put("Designated", designated.save(registries));
        tag.putBoolean("FreeCrafting", freeCrafting);
        tag.putInt("Progress", progress);
        tag.putInt("BurnTime", burnTime);
        tag.putInt("BurnDuration", burnDuration);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.deserializeNBT(registries, tag.getCompound("Items"));
        designated = tag.contains("Designated") ? ItemStack.parseOptional(registries, tag.getCompound("Designated")) : ItemStack.EMPTY;
        freeCrafting = tag.getBoolean("FreeCrafting");
        progress = tag.getInt("Progress");
        burnTime = tag.getInt("BurnTime");
        burnDuration = tag.getInt("BurnDuration");
    }
}
