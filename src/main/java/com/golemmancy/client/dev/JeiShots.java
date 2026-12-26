package com.golemmancy.client.dev;

import com.golemmancy.compat.jei.GolemmancyJeiPlugin;
import com.golemmancy.registry.ModBlocks;
import com.golemmancy.registry.ModItems;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.IFocus;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

/** Fotos das categorias do JEI do Golemmancy (só carregada com o JEI presente). */
final class JeiShots {
    private JeiShots() {}

    static void addTo(BiConsumer<String, Supplier<Screen>> add) {
        IJeiRuntime runtime = GolemmancyJeiPlugin.runtime();
        if (runtime == null) return;
        runtime.getRecipeManager().createRecipeCategoryLookup().get().forEach(category -> {
            RecipeType<?> type = category.getRecipeType();
            if (!type.getUid().getNamespace().equals("golemmancy")) return;
            add.accept("jei_" + type.getUid().getPath(), () -> {
                runtime.getRecipesGui().showTypes(List.of(type));
                return Minecraft.getInstance().screen;
            });
        });
        // Receitas de mesa de alguns itens do mod, como o jogador as vê.
        ItemStack[] samples = {new ItemStack(ModItems.SIMPLE_BRAIN.get()), new ItemStack(ModItems.COMMAND_BATON.get()),
                new ItemStack(ModBlocks.GREAT_FURNACE.get())};
        for (ItemStack stack : samples) {
            String name = "jei_recipe_" + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
            add.accept(name, () -> {
                IFocus<ItemStack> focus = runtime.getJeiHelpers().getFocusFactory()
                        .createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, stack);
                runtime.getRecipesGui().show(focus);
                return Minecraft.getInstance().screen;
            });
        }
    }
}
