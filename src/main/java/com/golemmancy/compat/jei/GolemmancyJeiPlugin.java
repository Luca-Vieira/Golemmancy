package com.golemmancy.compat.jei;

import java.util.Optional;

import com.golemmancy.Golemmancy;
import com.golemmancy.client.screen.StorageScreen;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.builder.IClickableIngredientFactory;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import mezz.jei.api.runtime.IClickableIngredient;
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
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        // A lista de itens da Prateleira/Interface é desenhada pela tela: diz ao JEI qual item está sob o mouse.
        registration.addGuiContainerHandler(StorageScreen.class, new IGuiContainerHandler<StorageScreen>() {
            @Override
            public Optional<? extends IClickableIngredient<?>> getClickableIngredientUnderMouse(
                    IClickableIngredientFactory factory, StorageScreen screen, double mouseX, double mouseY) {
                StorageScreen.ShownItem shown = screen.itemUnderMouse(mouseX, mouseY);
                if (shown == null) return Optional.empty();
                return factory.createBuilder(shown.item()).buildWithArea(shown.x(), shown.y(), 16, 16);
            }
        });
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        registration.addRecipeTransferHandler(new InterfaceCraftingTransfer(), RecipeTypes.CRAFTING);
        registration.addRecipeTransferHandler(new AdvancedTableTransfer(), RecipeTypes.CRAFTING);
    }
}
