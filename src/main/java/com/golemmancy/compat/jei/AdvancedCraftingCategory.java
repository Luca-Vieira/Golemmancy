package com.golemmancy.compat.jei;

import java.util.Arrays;
import java.util.List;

import com.golemmancy.Golemmancy;
import com.golemmancy.registry.ModBlocks;
import com.golemmancy.registry.ModFluids;
import com.golemmancy.structure.table.AdvancedCraftingRecipe;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Aba do JEI para receitas especiais da Mesa Avançada ({@code golemmancy:advanced_crafting})
 * desbloqueadas por Upgrade de Líquidos e/ou Upgrade de Energia — aceita receitas customizadas
 * de datapacks/KubeJS e botão "+".
 */
public class AdvancedCraftingCategory implements IRecipeCategory<AdvancedCraftingCategory.Display> {
    public record Display(ResourceLocation id, AdvancedCraftingRecipe recipe) {}

    public static final RecipeType<Display> TYPE =
            RecipeType.create(Golemmancy.MODID, "advanced_crafting", Display.class);
    private static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");
    private static final int WIDTH = 176;
    private static final int HEIGHT = 102;

    private final IDrawable icon;

    public AdvancedCraftingCategory(IGuiHelper helper) {
        this.icon = helper.createDrawableItemStack(new ItemStack(ModBlocks.ADVANCED_TABLE.get()));
    }

    @Override
    public RecipeType<Display> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("golemmancy.jei.category.advanced_crafting");
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public ResourceLocation getRegistryName(Display display) {
        return display.id();
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, Display display, IFocusGroup focuses) {
        AdvancedCraftingRecipe recipe = display.recipe();
        List<SizedIngredient> inputs = recipe.ingredients();
        for (int i = 0; i < inputs.size() && i < AdvancedCraftingRecipe.MAX_INGREDIENTS; i++) {
            builder.addSlot(RecipeIngredientRole.INPUT, 6 + i * 20, 18)
                    .addItemStacks(Arrays.asList(inputs.get(i).getItems()));
        }

        int catX = 96;
        if (recipe.requiresFluid()) {
            builder.addSlot(RecipeIngredientRole.CATALYST, catX, 4)
                    .addItemStack(new ItemStack(ModBlocks.FLUID_UPGRADE.get()));
            catX += 20;
        }
        if (recipe.requiresEnergy()) {
            builder.addSlot(RecipeIngredientRole.CATALYST, catX, 4)
                    .addItemStack(new ItemStack(ModBlocks.ENERGY_UPGRADE.get()));
        }

        builder.addSlot(RecipeIngredientRole.OUTPUT, 150, 18).addItemStack(recipe.result().copy());
    }

    @Override
    public void draw(Display display, IRecipeSlotsView slotsView, GuiGraphics graphics, double mouseX, double mouseY) {
        AdvancedCraftingRecipe recipe = display.recipe();
        for (int i = 0; i < AdvancedCraftingRecipe.MAX_INGREDIENTS; i++) {
            graphics.blitSprite(SLOT_SPRITE, 5 + i * 20, 17, 18, 18);
        }
        int catX = 95;
        if (recipe.requiresFluid()) {
            graphics.blitSprite(SLOT_SPRITE, catX, 3, 18, 18);
            graphics.renderOutline(catX - 1, 2, 20, 20, 0xFF3574D6);
            catX += 20;
        }
        if (recipe.requiresEnergy()) {
            graphics.blitSprite(SLOT_SPRITE, catX, 3, 18, 18);
            graphics.renderOutline(catX - 1, 2, 20, 20, 0xFFD43B2C);
        }
        graphics.blitSprite(SLOT_SPRITE, 149, 17, 18, 18);

        // Seta entre entradas e saída.
        graphics.fill(92, 25, 140, 27, 0xFF555555);
        graphics.fill(136, 23, 142, 29, 0xFF555555);
        graphics.fill(142, 25, 144, 27, 0xFF555555);

        Font font = Minecraft.getInstance().font;
        int y = 40;
        if (recipe.requiresFluid()) {
            FluidStack fluid = recipe.fluid();
            int color = fluidColor(fluid);
            graphics.fill(4, y + 1, 10, y + 8, color);
            JeiText.drawFitted(graphics, font, Component.translatable("golemmancy.jei.adv.fluid",
                    fluid.getAmount(), fluid.getHoverName()), 14, y, WIDTH - 18, 0x204870);
            y += 11;
        }
        if (recipe.requiresEnergy()) {
            graphics.fill(4, y + 1, 10, y + 8, 0xFFD43B2C);
            JeiText.drawFitted(graphics, font, Component.translatable("golemmancy.jei.adv.energy",
                    recipe.energy()), 14, y, WIDTH - 18, 0x9E261B);
            y += 11;
        }
        float sec = recipe.ticks() / 20.0F;
        JeiText.drawFitted(graphics, font, Component.translatable("golemmancy.jei.adv.time",
                String.format("%.1f", sec)), 4, y, WIDTH - 8, 0x404040);
        y += 11;
        JeiText.drawWrapped(graphics, font, Component.translatable("golemmancy.jei.adv.hint"),
                4, y, WIDTH - 8, Math.max(1, (HEIGHT - 3 - y) / JeiText.LINE_HEIGHT), 0, 0x606060);
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, Display display, IRecipeSlotsView slotsView, double mouseX, double mouseY) {
        if (mouseY < 39) return;
        Font font = Minecraft.getInstance().font;
        AdvancedCraftingRecipe recipe = display.recipe();
        int y = 40;
        if (recipe.requiresFluid()) {
            FluidStack fluid = recipe.fluid();
            JeiText.addLineTooltipIfTruncated(tooltip, font, Component.translatable("golemmancy.jei.adv.fluid",
                    fluid.getAmount(), fluid.getHoverName()), 14, y, WIDTH - 18, mouseX, mouseY);
            y += 11;
        }
        if (recipe.requiresEnergy()) {
            JeiText.addLineTooltipIfTruncated(tooltip, font, Component.translatable("golemmancy.jei.adv.energy",
                    recipe.energy()), 14, y, WIDTH - 18, mouseX, mouseY);
            y += 11;
        }
        float sec = recipe.ticks() / 20.0F;
        JeiText.addLineTooltipIfTruncated(tooltip, font, Component.translatable("golemmancy.jei.adv.time",
                String.format("%.1f", sec)), 4, y, WIDTH - 8, mouseX, mouseY);
        y += 11;
        JeiText.addParagraphTooltipIfTruncated(tooltip, font,
                List.of(new JeiText.LineSpec(Component.translatable("golemmancy.jei.adv.hint"), 0x606060,
                        Math.max(1, (HEIGHT - 3 - y) / JeiText.LINE_HEIGHT))),
                4, y, WIDTH - 8, HEIGHT - 3, mouseX, mouseY);
    }

    private static int fluidColor(FluidStack fluid) {
        if (fluid.getFluid() == ModFluids.JUICE.get()) return 0xFF66C936;
        if (fluid.getFluid() == Fluids.WATER) return 0xFF3574D6;
        if (fluid.getFluid() == Fluids.LAVA) return 0xFFE35D18;
        return 0xFF3FA8A8;
    }
}
