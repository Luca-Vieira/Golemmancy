package com.golemmancy.compat.jei;

import com.golemmancy.Golemmancy;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import net.minecraft.resources.ResourceLocation;

/**
 * Integração com o JEI (opcional: só é carregada se o JEI estiver instalado).
 * O botão "+" de uma receita de crafting desenha ela na grade da Interface.
 */
@JeiPlugin
public class GolemmancyJeiPlugin implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return Golemmancy.id("jei_plugin");
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(new InterfaceCraftingTransfer(), RecipeTypes.CRAFTING);
    }
}
