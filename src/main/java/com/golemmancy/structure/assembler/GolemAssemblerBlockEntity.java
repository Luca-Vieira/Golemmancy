package com.golemmancy.structure.assembler;

import com.golemmancy.structure.upgrade.StructureUpgradeBlock;
import java.util.List;

import javax.annotation.Nullable;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.entity.ClayGolem;
import com.golemmancy.entity.IronGolem;
import com.golemmancy.registry.ModBlockEntities;
import com.golemmancy.registry.ModDataComponents;
import com.golemmancy.registry.ModFluids;
import com.golemmancy.structure.StationControllerBlockEntity;
import com.golemmancy.structure.StationStatus;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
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
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.wrapper.RangedWrapper;

/**
 * Montadora de Golems: produz corpos de golems prontos (mais baratos que despertar à mão),
 * peças e qualquer receita customizada do tipo {@code golemmancy:golem_assembly}.
 *
 * <ul>
 *   <li>Receita designada escolhida na tela ou pelo botão "+" do JEI.</li>
 *   <li>Espaço de Catalisador opcional (abastecível também pelos portos): Redstone (+50% velocidade)
 *       e Pó de Pedra Luminosa (golem Vigoroso: +25% corda máxima e +20% vida).</li>
 *   <li>Operada por Golem de Argila com Mãos Hábeis (no futuro, também Golem de Ferro).</li>
 * </ul>
 */
public class GolemAssemblerBlockEntity extends StationControllerBlockEntity implements MenuProvider {
    /** RF gasto por golem montado com o Upgrade de Energia (+50% de velocidade). */
    public static final int ENERGY_BOOST_RF = 400;
    /** Catalisadores (etiquetas de dados): acelera a montagem; deixa o golem Vigoroso. */
    public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> SPEED_CATALYSTS = net.minecraft.tags.TagKey.create(
            net.minecraft.core.registries.Registries.ITEM, com.golemmancy.Golemmancy.id("assembler/speed_catalysts"));
    public static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> VIGOR_CATALYSTS = net.minecraft.tags.TagKey.create(
            net.minecraft.core.registries.Registries.ITEM, com.golemmancy.Golemmancy.id("assembler/vigor_catalysts"));

    public static final int INPUT_START = 0;
    public static final int INPUT_COUNT = 4;
    /** Espaço opcional de catalisador (Redstone = +50% velocidade; Glowstone = golem Vigoroso). */
    public static final int CATALYST_SLOT = 4;
    public static final int OUTPUT_START = 5;
    public static final int OUTPUT_COUNT = 2;
    public static final int SIZE = OUTPUT_START + OUTPUT_COUNT;

    /** Suco consumido de um Upgrade de Líquidos acoplado para produzir um golem Supervigoroso (a 100% de eficiência). */
    public static final int JUICE_BOOST_MB = 1000;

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

    /** ID da receita designada no RecipeManager (nulo = nenhuma). */
    @Nullable private ResourceLocation recipeId;
    /** Guardado caso o NBT carregue antes do nível existir. */
    @Nullable private String pendingRecipeRaw;
    private int progress;
    private int workTotal = 100;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_PROGRESS -> progress;
                case DATA_TOTAL -> workTotal;
                case DATA_STATUS -> getStatus().ordinal();
                case DATA_RECIPE -> getRecipeIndex();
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

    private void resolvePendingIfNeeded() {
        if (pendingRecipeRaw != null && level != null) {
            recipeId = GolemAssemblerRecipes.resolveId(level, pendingRecipeRaw);
            pendingRecipeRaw = null;
        }
    }

    public int getRecipeIndex() {
        resolvePendingIfNeeded();
        return GolemAssemblerRecipes.indexOf(level, recipeId);
    }

    @Nullable
    public RecipeHolder<GolemAssemblyRecipe> getSelectedHolder() {
        resolvePendingIfNeeded();
        if (recipeId == null || level == null) return null;
        return level.getRecipeManager().byKey(recipeId)
                .filter(h -> h.value() instanceof GolemAssemblyRecipe)
                .map(h -> new RecipeHolder<>(h.id(), (GolemAssemblyRecipe) h.value()))
                .orElse(null);
    }

    @Nullable
    public GolemAssemblyRecipe getSelectedRecipe() {
        RecipeHolder<GolemAssemblyRecipe> holder = getSelectedHolder();
        return holder == null ? null : holder.value();
    }

    public void selectRecipe(int index) {
        RecipeHolder<GolemAssemblyRecipe> holder = GolemAssemblerRecipes.byIndex(level, index);
        selectRecipe(holder == null ? null : holder.id());
    }

    public void selectRecipe(@Nullable ResourceLocation id) {
        this.pendingRecipeRaw = null;
        this.recipeId = id;
        this.progress = 0;
        setChanged();
    }

    public void selectRecipeById(String id) {
        if (level == null) {
            this.pendingRecipeRaw = id;
            this.recipeId = null;
            this.progress = 0;
            setChanged();
            return;
        }
        selectRecipe(GolemAssemblerRecipes.resolveId(level, id));
    }

    public void cycleRecipe(int delta) {
        List<RecipeHolder<GolemAssemblyRecipe>> list = GolemAssemblerRecipes.all(level);
        int size = list.size();
        if (size == 0) return;
        int current = getRecipeIndex();
        if (current < 0) {
            selectRecipe(delta >= 0 ? 0 : size - 1);
        } else {
            selectRecipe(Math.floorMod(current + delta, size));
        }
    }

    /** Itens avançados aceitos como catalisador na Montadora (abastecível também pelos portos). */
    public static boolean isCatalyst(ItemStack stack) {
        return stack.is(SPEED_CATALYSTS) || stack.is(VIGOR_CATALYSTS);
    }

    /** Quem opera vem da etiqueta {@code golemmancy:operates/golem_assembler} (padrão: argila e ferro). */
    @Override
    public boolean canOperate(BaseGolem golem) {
        return golem.getType().is(com.golemmancy.registry.ModTags.operates("golem_assembler"));
    }

    @Override
    protected StationStatus work() {
        GolemAssemblyRecipe recipe = getSelectedRecipe();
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
        ItemStack result = recipe.result().copy();
        ItemStack catalyst = items.getStackInSlot(CATALYST_SLOT);
        boolean speedBoost = catalyst.is(SPEED_CATALYSTS);
        boolean juiceSuperBoost = recipe.allowVigor() && hasUpgradeFluid(ModFluids.JUICE.get(), setting("juice_boost_mb", JUICE_BOOST_MB));
        boolean vigorBoost = !juiceSuperBoost && catalyst.is(VIGOR_CATALYSTS) && recipe.allowVigor();
        if (juiceSuperBoost) {
            result.set(ModDataComponents.GOLEM_BOOST.get(), 2);
        } else if (vigorBoost) {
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
        float speed = (operator != null ? operator.getStationSpeedMultiplier() : 1.0F) * getUpgradeSpeedMultiplier();
        if (speedBoost) speed *= 1.5F;
        // Upgrade de Energia: +50% de velocidade gastando RF (papel fixo do upgrade, §9.1).
        boolean rfBoost = hasUpgrade(StructureUpgradeBlock.Kind.ENERGY) && hasUpgradeEnergy(setting("energy_boost_rf", ENERGY_BOOST_RF));
        if (rfBoost) speed *= 1.5F;
        workTotal = Math.max(1, Math.round(recipe.ticks() / speed));
        setLit(true);

        if (++progress >= workTotal) {
            progress = 0;
            consumeIngredients(recipe);
            if (juiceSuperBoost) {
                consumeUpgradeFluid(ModFluids.JUICE.get(), setting("juice_boost_mb", JUICE_BOOST_MB));
            }
            if (speedBoost || vigorBoost) {
                items.extractItem(CATALYST_SLOT, 1, false);
            }
            if (rfBoost) consumeUpgradeEnergy(setting("energy_boost_rf", ENERGY_BOOST_RF));
            ItemHandlerHelper.insertItemStacked(outputs, result.copy(), false);
            setChanged();
        }
        return StationStatus.WORKING;
    }

    private boolean hasIngredients(GolemAssemblyRecipe recipe) {
        for (SizedIngredient req : recipe.ingredients()) {
            int found = 0;
            for (int slot = 0; slot < INPUT_COUNT; slot++) {
                ItemStack s = items.getStackInSlot(INPUT_START + slot);
                if (!s.isEmpty() && req.ingredient().test(s)) found += s.getCount();
            }
            if (found < req.count()) return false;
        }
        return true;
    }

    private void consumeIngredients(GolemAssemblyRecipe recipe) {
        for (SizedIngredient req : recipe.ingredients()) {
            int remaining = req.count();
            for (int slot = 0; slot < INPUT_COUNT && remaining > 0; slot++) {
                ItemStack s = items.getStackInSlot(INPUT_START + slot);
                if (s.isEmpty() || !req.ingredient().test(s)) continue;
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
            GolemAssemblyRecipe recipe = getSelectedRecipe();
            if (recipe == null || slot >= recipe.ingredients().size()) return false;
            return recipe.ingredients().get(slot).ingredient().test(stack);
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
        resolvePendingIfNeeded();
        tag.put("Items", items.serializeNBT(registries));
        if (recipeId != null) tag.putString("RecipeId", recipeId.toString());
        else if (pendingRecipeRaw != null) tag.putString("RecipeId", pendingRecipeRaw);
        tag.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Items")) items.deserializeNBT(registries, tag.getCompound("Items"));
        if (tag.contains("RecipeId")) {
            String raw = tag.getString("RecipeId");
            if (level != null) {
                recipeId = GolemAssemblerRecipes.resolveId(level, raw);
                pendingRecipeRaw = null;
            } else {
                pendingRecipeRaw = raw;
                recipeId = null;
            }
        } else {
            recipeId = null;
            pendingRecipeRaw = null;
        }
        progress = tag.getInt("Progress");
    }
}
