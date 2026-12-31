package com.golemmancy.compat.jei;

import java.util.Arrays;
import java.util.List;

import com.golemmancy.client.screen.SteampunkUi;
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
    private static final int WIDTH = 160;
    private static final int HEIGHT = 38;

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
            builder.addSlot(RecipeIngredientRole.INPUT, 2 + i * 18, 9)
                    .setStandardSlotBackground().addItemStacks(Arrays.asList(inputs.get(i).getItems()));
        }
        int catX = 77;
        if (recipe.requiresFluid()) {
            builder.addSlot(RecipeIngredientRole.CATALYST, catX, 9)
                    .addItemStack(new ItemStack(ModBlocks.FLUID_UPGRADE.get()));
            catX += 18;
        }
        if (recipe.requiresEnergy()) {
            builder.addSlot(RecipeIngredientRole.CATALYST, catX, 9)
                    .addItemStack(new ItemStack(ModBlocks.ENERGY_UPGRADE.get()));
        }
        builder.addSlot(RecipeIngredientRole.OUTPUT, 141, 9).setStandardSlotBackground()
                .addItemStack(recipe.result().copy());
    }

    @Override
    public void draw(Display display, IRecipeSlotsView slotsView, GuiGraphics graphics, double mouseX, double mouseY) {
        AdvancedCraftingRecipe recipe = display.recipe();
        // Upgrades exigidos (fluido, energia) em espaços dourados entre as entradas e a seta.
        int catX = 76;
        if (recipe.requiresFluid()) { graphics.blitSprite(SteampunkUi.SLOT_GOLD, catX, 8, 18, 18); catX += 18; }
        if (recipe.requiresEnergy()) graphics.blitSprite(SteampunkUi.SLOT_GOLD, catX, 8, 18, 18);
        JeiVisual.arrow(graphics, 115, 10);
        JeiVisual.badge(graphics, String.format("%.1fs", recipe.ticks() / 20.0F), 126, 28);
        if (recipe.requiresResearch()
                && !com.golemmancy.research.ResearchSavedData.getClientCompleted().contains(recipe.research())) {
            com.golemmancy.client.screen.ResearchBookScreen.drawPadlock(graphics, 117, 29);
        }
        JeiVisual.info(graphics, WIDTH - 9, HEIGHT - 9, mouseX, mouseY);
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, Display display, IRecipeSlotsView slotsView, double mouseX, double mouseY) {
        AdvancedCraftingRecipe recipe = display.recipe();
        List<JeiText.LineSpec> lines = new java.util.ArrayList<>();
        if (recipe.requiresFluid()) {
            FluidStack fluid = recipe.fluid();
            lines.add(new JeiText.LineSpec(Component.translatable("golemmancy.jei.adv.fluid",
                    fluid.getAmount(), fluid.getHoverName()), 0x204870, 1));
        }
        if (recipe.requiresEnergy()) {
            lines.add(new JeiText.LineSpec(Component.translatable("golemmancy.jei.adv.energy", recipe.energy()), 0x9E261B, 1));
        }
        lines.add(new JeiText.LineSpec(Component.translatable("golemmancy.jei.adv.time",
                String.format("%.1f", recipe.ticks() / 20.0F)), 0x404040, 1));
        if (recipe.requiresResearch()) {
            var node = com.golemmancy.research.ResearchNodes.byId(recipe.research());
            Component name = node != null ? node.title() : Component.literal(recipe.research());
            boolean done = com.golemmancy.research.ResearchSavedData.getClientCompleted().contains(recipe.research());
            lines.add(new JeiText.LineSpec(Component.translatable(done ? "golemmancy.jei.multiblock.research_done"
                    : "golemmancy.jei.multiblock.research_needed", name), done ? 0x2F7A38 : 0x8A2E8A, 1));
        }
        lines.add(new JeiText.LineSpec(Component.translatable("golemmancy.jei.adv.hint"), 0x606060, 3));
        JeiVisual.infoTooltip(tooltip, WIDTH - 9, HEIGHT - 9, mouseX, mouseY, lines);
    }

    private static int fluidColor(FluidStack fluid) {
        if (fluid.getFluid() == ModFluids.JUICE.get()) return 0xFF66C936;
        if (fluid.getFluid() == Fluids.WATER) return 0xFF3574D6;
        if (fluid.getFluid() == Fluids.LAVA) return 0xFFE35D18;
        return 0xFF3FA8A8;
    }
}
