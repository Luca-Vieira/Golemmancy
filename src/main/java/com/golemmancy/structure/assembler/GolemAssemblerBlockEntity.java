package com.golemmancy.structure.assembler;

import java.util.List;

import javax.annotation.Nullable;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.entity.ClayGolem;
import com.golemmancy.item.AssembledGolemItem;
import com.golemmancy.registry.ModBlockEntities;
import com.golemmancy.registry.ModDataComponents;
import com.golemmancy.structure.StationControllerBlockEntity;
import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.assembler.GolemAssemblerRecipes.Recipe;
import com.golemmancy.structure.assembler.GolemAssemblerRecipes.Requirement;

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
 * Montadora de Golems: produz corpos de golems prontos (mais baratos que despertar à mão) e peças.
 *
 * <ul>
 *   <li>Receita designada escolhida na tela (transporte inteligente: cada espaço de entrada só aceita
 *       o ingrediente daquela posição).</li>
 *   <li>Operada por Golem de Argila com Mãos Hábeis (no futuro, também Golem de Ferro).</li>
 * </ul>
 */
public class GolemAssemblerBlockEntity extends StationControllerBlockEntity implements MenuProvider {
    public static final int INPUT_START = 0;
    public static final int INPUT_COUNT = 4;
    /** Espaço opcional de catalisador (Redstone = +50% velocidade; Glowstone = golem Vigoroso). */
    public static final int CATALYST_SLOT = 4;
    public static final int OUTPUT_START = 5;
    public static final int OUTPUT_COUNT = 2;
    public static final int SIZE = OUTPUT_START + OUTPUT_COUNT;

    public static final int DATA_PROGRESS = 0;
    public static final int DATA_TOTAL = 1;
    public static final int DATA_STATUS = 2;
    public static final int DATA_RECIPE = 3;
    public static final int DATA_COUNT = 4;

    private final ItemStackHandler items = new ItemStackHandler(SIZE) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final IItemHandler outputs = new RangedWrapper(items, OUTPUT_START, OUTPUT_START + OUTPUT_COUNT);
    private final IItemHandler portHandler = new PortItemHandler();

    /** Índice da receita selecionada em {@link GolemAssemblerRecipes#all()} (-1 = nenhuma). */
    private int recipeIndex = -1;
    private int progress;
    private int workTotal = 100;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_PROGRESS -> progress;
                case DATA_TOTAL -> workTotal;
                case DATA_STATUS -> getStatus().ordinal();
                case DATA_RECIPE -> recipeIndex;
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

    public GolemAssemblerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GOLEM_ASSEMBLER.get(), pos, state);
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

    @Nullable
    public Recipe getSelectedRecipe() {
        return GolemAssemblerRecipes.byIndex(recipeIndex);
    }

    public void selectRecipe(int index) {
        int max = GolemAssemblerRecipes.all().size();
        this.recipeIndex = index < 0 || index >= max ? -1 : index;
        this.progress = 0;
        setChanged();
    }

    public void selectRecipeById(String id) {
        selectRecipe(GolemAssemblerRecipes.indexOf(id));
    }

    public void cycleRecipe(int delta) {
        int size = GolemAssemblerRecipes.all().size();
        if (size == 0) return;
        if (recipeIndex < 0) {
            selectRecipe(delta >= 0 ? 0 : size - 1);
        } else {
            selectRecipe(Math.floorMod(recipeIndex + delta, size));
        }
    }

    /** Itens avançados aceitos como catalisador na Montadora (abastecível também pelos portos). */
    public static boolean isCatalyst(ItemStack stack) {
        return stack.is(Items.REDSTONE) || stack.is(Items.GLOWSTONE_DUST);
    }

    /** Por enquanto aceita Golem de Argila (quando o Golem de Ferro existir, entra aqui também). */
    @Override
    public boolean canOperate(BaseGolem golem) {
        return golem instanceof ClayGolem;
    }

    @Override
    protected StationStatus work() {
        Recipe recipe = getSelectedRecipe();
        if (recipe == null) {
            progress = 0;
            setLit(false);
            return StationStatus.NO_RECIPE;
        }
        if (!hasIngredients(recipe)) {
            progress = 0;
            setLit(false);
            return StationStatus.NO_INPUT;
        }
        ItemStack result = recipe.result().get();
        ItemStack catalyst = items.getStackInSlot(CATALYST_SLOT);
        boolean speedBoost = catalyst.is(Items.REDSTONE);
        boolean vigorBoost = catalyst.is(Items.GLOWSTONE_DUST) && result.getItem() instanceof AssembledGolemItem;
        if (vigorBoost) {
            result.set(ModDataComponents.GOLEM_BOOST.get(), 1);
        }
        if (!ItemHandlerHelper.insertItemStacked(outputs, result.copy(), true).isEmpty()) {
            setLit(false);
            return StationStatus.OUTPUT_FULL;
        }

        var operator = getOperatorGolem();
        if (level != null && (level.getGameTime() & 1L) == 0 && operator != null) {
            operator.drainWind(1);
        }
        float speed = operator != null ? operator.getStationSpeedMultiplier() : 1.0F;
        if (speedBoost) speed *= 1.5F;
        workTotal = Math.max(1, Math.round(recipe.ticks() / speed));
        setLit(true);

        if (++progress >= workTotal) {
            progress = 0;
            consumeIngredients(recipe);
            if (speedBoost || vigorBoost) {
                items.extractItem(CATALYST_SLOT, 1, false);
            }
            ItemHandlerHelper.insertItemStacked(outputs, result.copy(), false);
            setChanged();
        }
        return StationStatus.WORKING;
    }

    private boolean hasIngredients(Recipe recipe) {
        List<Requirement> reqs = recipe.inputs();
        for (int i = 0; i < reqs.size(); i++) {
            Requirement req = reqs.get(i);
            int found = 0;
            for (int slot = 0; slot < INPUT_COUNT; slot++) {
                ItemStack s = items.getStackInSlot(INPUT_START + slot);
                if (req.matches(s)) found += s.getCount();
            }
            if (found < req.count()) return false;
        }
        return true;
    }

    private void consumeIngredients(Recipe recipe) {
        for (Requirement req : recipe.inputs()) {
            int remaining = req.count();
            for (int slot = 0; slot < INPUT_COUNT && remaining > 0; slot++) {
                ItemStack s = items.getStackInSlot(INPUT_START + slot);
                if (!req.matches(s)) continue;
                int take = Math.min(remaining, s.getCount());
                items.extractItem(INPUT_START + slot, take, false);
                remaining -= take;
            }
        }
    }

    @Override
    protected void onIdle() {
        setLit(false);
    }

    @Override
    public IItemHandler getPortItemHandler() {
        return portHandler;
    }

    /** Cada espaço de entrada (0..3) só aceita o ingrediente correspondente da receita escolhida. */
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
            if (slot == CATALYST_SLOT) return isCatalyst(stack);
            if (slot < INPUT_START || slot >= INPUT_START + INPUT_COUNT) return false;
            Recipe recipe = getSelectedRecipe();
            if (recipe == null || slot >= recipe.inputs().size()) return false;
            return recipe.inputs().get(slot).matches(stack);
        }
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new GolemAssemblerMenu(containerId, inventory, this);
    }

    @Override
    public void dropContents() {
        if (level == null) return;
        for (int i = 0; i < SIZE; i++) {
            ItemStack stack = items.getStackInSlot(i);
            if (stack.isEmpty()) continue;
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack);
            items.setStackInSlot(i, ItemStack.EMPTY);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        Recipe recipe = getSelectedRecipe();
        if (recipe != null) tag.putString("RecipeId", recipe.id());
        tag.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Items")) items.deserializeNBT(registries, tag.getCompound("Items"));
        recipeIndex = tag.contains("RecipeId") ? GolemAssemblerRecipes.indexOf(tag.getString("RecipeId")) : -1;
        progress = tag.getInt("Progress");
    }
}
