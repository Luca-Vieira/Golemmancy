package com.golemmancy.structure.table;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.annotation.Nullable;

import com.golemmancy.registry.ModBlockEntities;
import com.golemmancy.storage.ItemKey;
import com.golemmancy.structure.StationControllerBlockEntity;
import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.upgrade.StructureUpgradeBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.wrapper.RangedWrapper;

/**
 * Mesa Avançada: estação de crafting automático da Oficina (Era 3).
 *
 * <ul>
 *   <li><b>Receita designada:</b> o jogador desenha a receita na grade 3×3 (ou usa o "+" do JEI).
 *       Os portos só aceitam os ingredientes da receita, sem entupir um espaço com outro item.</li>
 *   <li><b>Crafting livre (D97):</b> faz a receita formada pelos itens nos 9 espaços de entrada,
 *       ~25% mais devagar que a receita designada.</li>
 *   <li><b>Operador:</b> exige Luvas de Couro nos braços. O Golem de Argila trabalha 25% mais rápido.</li>
 * </ul>
 */
public class AdvancedTableBlockEntity extends StationControllerBlockEntity implements MenuProvider {
    public static final int INPUT_START = 0;
    public static final int INPUT_COUNT = 9;
    public static final int OUTPUT_START = 9;
    public static final int OUTPUT_COUNT = 3;
    public static final int SIZE = INPUT_COUNT + OUTPUT_COUNT;
    public static final int PATTERN_SLOTS = 9;

    /** Tempo base (em ticks) de um crafting na receita designada (2 segundos). */
    public static final int BASE_CRAFT_TICKS = 40;

    public static final int DATA_PROGRESS = 0;
    public static final int DATA_TOTAL = 1;
    public static final int DATA_STATUS = 2;
    public static final int DATA_FREE = 3;
    /** Índice da receita avançada (líquido/RF), ou -1 quando está no modo grade 3×3. */
    public static final int DATA_ADV_INDEX = 4;
    /** Máscara de upgrades acoplados (ver {@link com.golemmancy.structure.upgrade.StructureUpgrades}). */
    public static final int DATA_UPGRADES = 5;
    public static final int DATA_COUNT = 6;

    private final ItemStackHandler items = new ItemStackHandler(SIZE) {
        @Override
        protected void onContentsChanged(int slot) {
            if (slot < INPUT_COUNT) freeRecipeDirty = true;
            setChanged();
        }
    };
    private final IItemHandler outputs = new RangedWrapper(items, OUTPUT_START, OUTPUT_START + OUTPUT_COUNT);
    private final IItemHandler portHandler = new PortItemHandler();

    /** Desenho fantasma da receita designada (9 espaços). */
    private final ItemStackHandler pattern = new ItemStackHandler(PATTERN_SLOTS) {
        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            patternDirty = true;
            progress = 0;
            setChanged();
        }
    };

    private boolean freeCrafting;
    @Nullable private ResourceLocation advancedRecipeId;
    @Nullable private String pendingAdvancedRaw;
    private int progress;
    private int craftTotal = BASE_CRAFT_TICKS;

    // Cache da receita designada (só recalcula quando o desenho muda).
    private boolean patternDirty = true;
    private Optional<RecipeHolder<CraftingRecipe>> designatedRecipe = Optional.empty();
    private ItemStack designatedResult = ItemStack.EMPTY;
    private Map<ItemKey, Integer> designatedNeeds = Map.of();

    // Cache da receita livre (só recalcula quando algum item de entrada muda).
    private boolean freeRecipeDirty = true;
    private Optional<RecipeHolder<CraftingRecipe>> freeRecipe = Optional.empty();

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_PROGRESS -> progress;
                case DATA_TOTAL -> craftTotal;
                case DATA_STATUS -> getStatus().ordinal();
                case DATA_FREE -> freeCrafting ? 1 : 0;
                case DATA_ADV_INDEX -> getAdvancedRecipeIndex();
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

    public AdvancedTableBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ADVANCED_TABLE.get(), pos, state);
    }

    public ItemStackHandler getItems() {
        return items;
    }

    public ItemStackHandler getPattern() {
        return pattern;
    }

    public ContainerData getData() {
        return data;
    }

    public boolean isFreeCrafting() {
        return freeCrafting;
    }

    public void toggleFreeCrafting() {
        freeCrafting = !freeCrafting;
        if (freeCrafting) {
            advancedRecipeId = null;
            pendingAdvancedRaw = null;
        }
        freeRecipeDirty = true;
        progress = 0;
        setChanged();
    }

    public void setPatternSlot(int slot, ItemStack stack) {
        if (slot < 0 || slot >= PATTERN_SLOTS) return;
        advancedRecipeId = null;
        pendingAdvancedRaw = null;
        pattern.setStackInSlot(slot, stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1));
    }

    public void setPattern(List<ItemStack> stacks) {
        advancedRecipeId = null;
        pendingAdvancedRaw = null;
        for (int i = 0; i < PATTERN_SLOTS; i++) {
            ItemStack stack = i < stacks.size() ? stacks.get(i) : ItemStack.EMPTY;
            pattern.setStackInSlot(i, stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1));
        }
    }

    public void clearPattern() {
        advancedRecipeId = null;
        pendingAdvancedRaw = null;
        for (int i = 0; i < PATTERN_SLOTS; i++) pattern.setStackInSlot(i, ItemStack.EMPTY);
        progress = 0;
        setChanged();
    }

    // ---------------------------------------------------------------- receitas avançadas (líquido / RF)

    private void resolvePendingAdvancedIfNeeded() {
        if (pendingAdvancedRaw != null && level != null) {
            advancedRecipeId = AdvancedCraftingRecipes.resolveId(level, pendingAdvancedRaw);
            pendingAdvancedRaw = null;
        }
    }

    public int getAdvancedRecipeIndex() {
        resolvePendingAdvancedIfNeeded();
        return AdvancedCraftingRecipes.indexOf(level, advancedRecipeId);
    }

    @Nullable
    public RecipeHolder<AdvancedCraftingRecipe> getSelectedAdvancedHolder() {
        resolvePendingAdvancedIfNeeded();
        if (advancedRecipeId == null || level == null) return null;
        return level.getRecipeManager().byKey(advancedRecipeId)
                .filter(h -> h.value() instanceof AdvancedCraftingRecipe)
                .map(h -> new RecipeHolder<>(h.id(), (AdvancedCraftingRecipe) h.value()))
                .orElse(null);
    }

    @Nullable
    public AdvancedCraftingRecipe getSelectedAdvancedRecipe() {
        RecipeHolder<AdvancedCraftingRecipe> holder = getSelectedAdvancedHolder();
        return holder == null ? null : holder.value();
    }

    public void selectAdvancedRecipe(@Nullable ResourceLocation id) {
        this.pendingAdvancedRaw = null;
        this.advancedRecipeId = id;
        if (id != null) {
            this.freeCrafting = false;
            syncPatternPreviewFromAdvanced();
        }
        this.progress = 0;
        setChanged();
    }

    public void selectAdvancedRecipeById(String raw) {
        if (level == null) {
            this.pendingAdvancedRaw = raw;
            this.advancedRecipeId = null;
            this.freeCrafting = false;
            this.progress = 0;
            setChanged();
            return;
        }
        selectAdvancedRecipe(AdvancedCraftingRecipes.resolveId(level, raw));
    }

    /** Cicla entre modo 3×3 (-1) e todas as receitas avançadas de líquido/energia carregadas. */
    public void cycleAdvancedRecipe(int delta) {
        List<RecipeHolder<AdvancedCraftingRecipe>> all = AdvancedCraftingRecipes.all(level);
        if (all.isEmpty()) return;
        int cur = getAdvancedRecipeIndex();
        // Espaço de estados: -1 (grade 3×3), 0..all.size()-1 (receitas avançadas).
        int total = all.size() + 1;
        int nextPos = Math.floorMod((cur + 1) + delta, total) - 1;
        if (nextPos < 0) {
            clearPattern();
        } else {
            selectAdvancedRecipe(all.get(nextPos).id());
        }
    }

    /** Mostra os ingredientes da receita avançada nos primeiros espaços da grade fantasma para visualização clara. */
    private void syncPatternPreviewFromAdvanced() {
        AdvancedCraftingRecipe adv = getSelectedAdvancedRecipe();
        for (int i = 0; i < PATTERN_SLOTS; i++) {
            ItemStack preview = ItemStack.EMPTY;
            if (adv != null && i < adv.ingredients().size()) {
                ItemStack[] matching = adv.ingredients().get(i).getItems();
                if (matching.length > 0) preview = matching[0].copy();
            }
            pattern.setStackInSlot(i, preview);
        }
    }

    public ItemStack getDesignatedResult() {
        AdvancedCraftingRecipe adv = getSelectedAdvancedRecipe();
        if (adv != null) return adv.result().copy();
        refreshPatternCache();
        return designatedResult;
    }

    private void refreshPatternCache() {
        if (!patternDirty || level == null) return;
        patternDirty = false;
        List<ItemStack> grid = new ArrayList<>(PATTERN_SLOTS);
        Map<ItemKey, Integer> needs = new LinkedHashMap<>();
        boolean any = false;
        for (int i = 0; i < PATTERN_SLOTS; i++) {
            ItemStack s = pattern.getStackInSlot(i);
            grid.add(s);
            if (!s.isEmpty()) {
                any = true;
                needs.merge(ItemKey.of(s), 1, Integer::sum);
            }
        }
        if (!any) {
            designatedRecipe = Optional.empty();
            designatedResult = ItemStack.EMPTY;
            designatedNeeds = Map.of();
            return;
        }
        CraftingInput input = CraftingInput.of(3, 3, grid);
        designatedRecipe = level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
        if (designatedRecipe.isPresent()) {
            designatedResult = designatedRecipe.get().value().assemble(input, level.registryAccess());
            designatedNeeds = needs;
        } else {
            designatedResult = ItemStack.EMPTY;
            designatedNeeds = Map.of();
        }
    }

    private CraftingInput currentFreeInput() {
        List<ItemStack> grid = new ArrayList<>(INPUT_COUNT);
        for (int i = 0; i < INPUT_COUNT; i++) {
            ItemStack s = items.getStackInSlot(INPUT_START + i);
            grid.add(s.isEmpty() ? ItemStack.EMPTY : s.copyWithCount(1));
        }
        return CraftingInput.of(3, 3, grid);
    }

    private Optional<RecipeHolder<CraftingRecipe>> currentFreeRecipe() {
        if (level == null) return Optional.empty();
        if (freeRecipeDirty) {
            freeRecipeDirty = false;
            CraftingInput input = currentFreeInput();
            freeRecipe = input.isEmpty() ? Optional.empty()
                    : level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
        }
        return freeRecipe;
    }

    private boolean hasDesignatedIngredients() {
        if (designatedNeeds.isEmpty()) return false;
        for (var entry : designatedNeeds.entrySet()) {
            if (countInput(entry.getKey()) < entry.getValue()) return false;
        }
        return true;
    }

    private int countInput(ItemKey key) {
        int total = 0;
        for (int i = 0; i < INPUT_COUNT; i++) {
            ItemStack s = items.getStackInSlot(INPUT_START + i);
            if (!s.isEmpty() && key.matches(s)) total += s.getCount();
        }
        return total;
    }

    private void consumeDesignatedIngredients() {
        for (var entry : designatedNeeds.entrySet()) {
            int remaining = entry.getValue();
            for (int i = 0; i < INPUT_COUNT && remaining > 0; i++) {
                ItemStack s = items.getStackInSlot(INPUT_START + i);
                if (s.isEmpty() || !entry.getKey().matches(s)) continue;
                int take = Math.min(remaining, s.getCount());
                items.extractItem(INPUT_START + i, take, false);
                remaining -= take;
            }
        }
    }

    // ---------------------------------------------------------------- trabalho

    @Override
    protected StationStatus work() {
        if (level == null) return StationStatus.NO_RECIPE;

        AdvancedCraftingRecipe adv = getSelectedAdvancedRecipe();
        if (adv != null) {
            return workAdvanced(adv);
        }

        refreshPatternCache();

        boolean useFree = freeCrafting;
        RecipeHolder<CraftingRecipe> recipe;
        CraftingInput craftInput;
        if (!useFree) {
            if (designatedRecipe.isEmpty()) {
                progress = 0;
                setLit(false);
                return StationStatus.NO_RECIPE;
            }
            if (!hasDesignatedIngredients()) {
                progress = 0;
                setLit(false);
                return StationStatus.NO_INPUT;
            }
            recipe = designatedRecipe.get();
            List<ItemStack> grid = new ArrayList<>(PATTERN_SLOTS);
            for (int i = 0; i < PATTERN_SLOTS; i++) grid.add(pattern.getStackInSlot(i).copy());
            craftInput = CraftingInput.of(3, 3, grid);
        } else {
            Optional<RecipeHolder<CraftingRecipe>> found = currentFreeRecipe();
            if (found.isEmpty()) {
                progress = 0;
                setLit(false);
                return StationStatus.NO_INPUT;
            }
            recipe = found.get();
            craftInput = currentFreeInput();
        }

        ItemStack result = recipe.value().assemble(craftInput, level.registryAccess());
        if (result.isEmpty() || !ItemHandlerHelper.insertItemStacked(outputs, result.copy(), true).isEmpty()) {
            setLit(false);
            return StationStatus.OUTPUT_FULL;
        }

        var operator = getOperatorGolem();
        if ((level.getGameTime() & 1L) == 0 && operator != null) {
            operator.drainWind(1);
        }

        int base = useFree ? setting("work_ticks", BASE_CRAFT_TICKS) * 5 / 4 : setting("work_ticks", BASE_CRAFT_TICKS);
        float speed = (operator != null ? operator.getStationSpeedMultiplier() : 1.0F) * getUpgradeSpeedMultiplier();
        craftTotal = Math.max(1, Math.round(base / speed));
        setLit(true);

        if (++progress >= craftTotal) {
            progress = 0;
            NonNullList<ItemStack> remainders = recipe.value().getRemainingItems(craftInput);
            if (!useFree) {
                consumeDesignatedIngredients();
            } else {
                for (int i = 0; i < INPUT_COUNT; i++) {
                    if (!items.getStackInSlot(INPUT_START + i).isEmpty()) {
                        items.extractItem(INPUT_START + i, 1, false);
                    }
                }
            }
            ItemHandlerHelper.insertItemStacked(outputs, result.copy(), false);
            for (ItemStack rem : remainders) {
                if (!rem.isEmpty()) ItemHandlerHelper.insertItemStacked(outputs, rem.copy(), false);
            }
            setChanged();
        }
        return StationStatus.WORKING;
    }

    private StationStatus workAdvanced(AdvancedCraftingRecipe recipe) {
        if (recipe.requiresResearch() && !com.golemmancy.research.ResearchLocks.isUnlocked(level, recipe.research())) {
            progress = 0;
            setLit(false);
            return StationStatus.NEEDS_RESEARCH;
        }
        if (!hasAdvancedIngredients(recipe)) {
            progress = 0;
            setLit(false);
            return StationStatus.NO_INPUT;
        }
        if (recipe.requiresFluid()) {
            if (!hasUpgrade(StructureUpgradeBlock.Kind.FLUID)) {
                progress = 0;
                setLit(false);
                return StationStatus.MISSING_UPGRADE;
            }
            if (!hasUpgradeFluid(recipe.fluid().getFluid(), recipe.fluid().getAmount())) {
                setLit(false);
                return StationStatus.NO_FLUID;
            }
        }
        if (recipe.requiresEnergy()) {
            if (!hasUpgrade(StructureUpgradeBlock.Kind.ENERGY)) {
                progress = 0;
                setLit(false);
                return StationStatus.MISSING_UPGRADE;
            }
            if (!hasUpgradeEnergy(recipe.energy())) {
                setLit(false);
                return StationStatus.NO_ENERGY;
            }
        }
        ItemStack result = recipe.result().copy();
        if (result.isEmpty() || !ItemHandlerHelper.insertItemStacked(outputs, result.copy(), true).isEmpty()) {
            setLit(false);
            return StationStatus.OUTPUT_FULL;
        }

        var operator = getOperatorGolem();
        if ((level.getGameTime() & 1L) == 0 && operator != null) {
            operator.drainWind(1);
        }
        float speed = (operator != null ? operator.getStationSpeedMultiplier() : 1.0F) * getUpgradeSpeedMultiplier();
        craftTotal = Math.max(1, Math.round(recipe.ticks() / speed));
        setLit(true);

        if (++progress >= craftTotal) {
            progress = 0;
            consumeAdvancedIngredients(recipe);
            if (recipe.requiresFluid()) {
                consumeUpgradeFluid(recipe.fluid().getFluid(), recipe.fluid().getAmount());
            }
            if (recipe.requiresEnergy()) {
                consumeUpgradeEnergy(recipe.energy());
            }
            ItemHandlerHelper.insertItemStacked(outputs, result.copy(), false);
            setChanged();
        }
        return StationStatus.WORKING;
    }

    private boolean hasAdvancedIngredients(AdvancedCraftingRecipe recipe) {
        for (SizedIngredient req : recipe.ingredients()) {
            int found = 0;
            for (int i = 0; i < INPUT_COUNT; i++) {
                ItemStack s = items.getStackInSlot(INPUT_START + i);
                if (!s.isEmpty() && req.ingredient().test(s)) found += s.getCount();
            }
            if (found < req.count()) return false;
        }
        return true;
    }

    private void consumeAdvancedIngredients(AdvancedCraftingRecipe recipe) {
        for (SizedIngredient req : recipe.ingredients()) {
            int remaining = req.count();
            for (int i = 0; i < INPUT_COUNT && remaining > 0; i++) {
                ItemStack s = items.getStackInSlot(INPUT_START + i);
                if (s.isEmpty() || !req.ingredient().test(s)) continue;
                int take = Math.min(remaining, s.getCount());
                items.extractItem(INPUT_START + i, take, false);
                remaining -= take;
            }
        }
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
     * Com receita designada, cada espaço de entrada (0..8) só aceita o item desenhado naquela posição
     * da grade: assim um ingrediente nunca entope os espaços dos outros ingredientes!
     * Com crafting livre, os 9 espaços aceitam qualquer item. Retirada sempre só das 3 saídas.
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
            if (slot < INPUT_START || slot >= INPUT_START + INPUT_COUNT) return false;
            AdvancedCraftingRecipe adv = getSelectedAdvancedRecipe();
            if (adv != null) {
                return slot < adv.ingredients().size() && adv.ingredients().get(slot).ingredient().test(stack);
            }
            if (freeCrafting) return true;
            refreshPatternCache();
            if (designatedRecipe.isEmpty()) return false;
            ItemStack expected = pattern.getStackInSlot(slot);
            return !expected.isEmpty() && ItemStack.isSameItemSameComponents(expected, stack);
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
        return new AdvancedTableMenu(containerId, inventory, this);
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
        resolvePendingAdvancedIfNeeded();
        tag.put("Items", items.serializeNBT(registries));
        tag.put("Pattern", pattern.serializeNBT(registries));
        tag.putBoolean("FreeCrafting", freeCrafting);
        if (advancedRecipeId != null) tag.putString("AdvancedRecipeId", advancedRecipeId.toString());
        else if (pendingAdvancedRaw != null) tag.putString("AdvancedRecipeId", pendingAdvancedRaw);
        tag.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Items")) items.deserializeNBT(registries, tag.getCompound("Items"));
        if (tag.contains("Pattern")) pattern.deserializeNBT(registries, tag.getCompound("Pattern"));
        freeCrafting = tag.getBoolean("FreeCrafting");
        if (tag.contains("AdvancedRecipeId")) {
            String raw = tag.getString("AdvancedRecipeId");
            if (level != null) {
                advancedRecipeId = AdvancedCraftingRecipes.resolveId(level, raw);
                pendingAdvancedRaw = null;
            } else {
                pendingAdvancedRaw = raw;
                advancedRecipeId = null;
            }
        } else {
            advancedRecipeId = null;
            pendingAdvancedRaw = null;
        }
        progress = tag.getInt("Progress");
        patternDirty = true;
        freeRecipeDirty = true;
    }
}
