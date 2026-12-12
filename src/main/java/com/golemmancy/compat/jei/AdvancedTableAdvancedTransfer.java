package com.golemmancy.compat.jei;

import java.util.Optional;

import javax.annotation.Nullable;

import com.golemmancy.network.TableAdvancedRecipePayload;
import com.golemmancy.registry.ModMenus;
import com.golemmancy.structure.table.AdvancedTableMenu;

import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.network.PacketDistributor;

/** Botão "+" do JEI na aba Mesa Avançada (Líquido e Energia): seleciona a receita direto na Mesa aberta. */
public class AdvancedTableAdvancedTransfer implements IRecipeTransferHandler<AdvancedTableMenu, AdvancedCraftingCategory.Display> {
    @Override
    public Class<? extends AdvancedTableMenu> getContainerClass() {
        return AdvancedTableMenu.class;
    }

    @Override
    public Optional<MenuType<AdvancedTableMenu>> getMenuType() {
        return Optional.of(ModMenus.ADVANCED_TABLE.get());
    }

    @Override
    public RecipeType<AdvancedCraftingCategory.Display> getRecipeType() {
        return AdvancedCraftingCategory.TYPE;
    }

    @SuppressWarnings("removal")
    @Nullable
    @Override
    public IRecipeTransferError transferRecipe(AdvancedTableMenu menu, AdvancedCraftingCategory.Display recipe,
                                               IRecipeSlotsView slots, Player player, boolean maxTransfer, boolean doTransfer) {
        if (!doTransfer) return null;
        PacketDistributor.sendToServer(new TableAdvancedRecipePayload(menu.containerId, recipe.id()));
        return null;
    }
}
