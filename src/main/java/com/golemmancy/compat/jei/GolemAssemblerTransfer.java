package com.golemmancy.compat.jei;

import java.util.Optional;

import javax.annotation.Nullable;

import com.golemmancy.network.AssemblerRecipePayload;
import com.golemmancy.registry.ModMenus;
import com.golemmancy.structure.assembler.GolemAssemblerMenu;

import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.network.PacketDistributor;

/** Botão "+" do JEI na Montadora de Golems: seleciona a receita clicada direto na estação aberta. */
public class GolemAssemblerTransfer implements IRecipeTransferHandler<GolemAssemblerMenu, GolemAssemblyCategory.Display> {
    @Override
    public Class<? extends GolemAssemblerMenu> getContainerClass() {
        return GolemAssemblerMenu.class;
    }

    @Override
    public Optional<MenuType<GolemAssemblerMenu>> getMenuType() {
        return Optional.of(ModMenus.GOLEM_ASSEMBLER.get());
    }

    @Override
    public RecipeType<GolemAssemblyCategory.Display> getRecipeType() {
        return GolemAssemblyCategory.TYPE;
    }

    @SuppressWarnings("removal")
    @Nullable
    @Override
    public IRecipeTransferError transferRecipe(GolemAssemblerMenu menu, GolemAssemblyCategory.Display recipe,
                                               IRecipeSlotsView slots, Player player, boolean maxTransfer, boolean doTransfer) {
        if (!doTransfer) return null;
        PacketDistributor.sendToServer(new AssemblerRecipePayload(menu.containerId, recipe.id()));
        return null;
    }
}
