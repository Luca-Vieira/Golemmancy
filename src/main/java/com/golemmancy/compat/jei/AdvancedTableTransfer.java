package com.golemmancy.compat.jei;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import javax.annotation.Nullable;

import com.golemmancy.network.TablePatternPayload;
import com.golemmancy.registry.ModMenus;
import com.golemmancy.structure.table.AdvancedTableBlockEntity;
import com.golemmancy.structure.table.AdvancedTableMenu;

import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.ingredient.IRecipeSlotView;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.network.PacketDistributor;

/** Botão "+" do JEI na Mesa Avançada: desenha a receita designada na grade 3×3 fantasma. */
public class AdvancedTableTransfer implements IRecipeTransferHandler<AdvancedTableMenu, RecipeHolder<CraftingRecipe>> {
    @Override
    public Class<? extends AdvancedTableMenu> getContainerClass() {
        return AdvancedTableMenu.class;
    }

    @Override
    public Optional<MenuType<AdvancedTableMenu>> getMenuType() {
        return Optional.of(ModMenus.ADVANCED_TABLE.get());
    }

    @Override
    public RecipeType<RecipeHolder<CraftingRecipe>> getRecipeType() {
        return RecipeTypes.CRAFTING;
    }

    @SuppressWarnings("removal")
    @Nullable
    @Override
    public IRecipeTransferError transferRecipe(AdvancedTableMenu menu, RecipeHolder<CraftingRecipe> recipe,
                                               IRecipeSlotsView slots, Player player, boolean maxTransfer, boolean doTransfer) {
        if (!doTransfer) return null;
        List<IRecipeSlotView> inputs = slots.getSlotViews(RecipeIngredientRole.INPUT);
        List<ItemStack> pattern = new ArrayList<>(AdvancedTableBlockEntity.PATTERN_SLOTS);
        for (int i = 0; i < AdvancedTableBlockEntity.PATTERN_SLOTS; i++) {
            ItemStack item = i < inputs.size()
                    ? inputs.get(i).getDisplayedItemStack().orElse(ItemStack.EMPTY)
                    : ItemStack.EMPTY;
            pattern.add(item.isEmpty() ? ItemStack.EMPTY : item.copyWithCount(1));
        }
        PacketDistributor.sendToServer(new TablePatternPayload(menu.containerId, pattern));
        return null;
    }
}
