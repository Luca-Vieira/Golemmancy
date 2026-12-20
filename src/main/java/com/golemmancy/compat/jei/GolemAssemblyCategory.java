package com.golemmancy.compat.jei;

import java.util.Arrays;
import java.util.List;

import com.golemmancy.Golemmancy;
import com.golemmancy.registry.ModBlocks;
import com.golemmancy.structure.assembler.GolemAssemblerBlockEntity;
import com.golemmancy.structure.assembler.GolemAssemblyRecipe;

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
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

/**
 * Aba do JEI para a Montadora de Golems: exibe todas as receitas {@code golemmancy:golem_assembly}
 * (nativas e customizadas), tempos com bônus de Argila/Redstone, catalisadores opcionais e operador.
 */
public class GolemAssemblyCategory implements IRecipeCategory<GolemAssemblyCategory.Display> {
    public record Display(ResourceLocation id, GolemAssemblyRecipe recipe) {}

    public static final RecipeType<Display> TYPE = RecipeType.create(Golemmancy.MODID, "golem_assembly", Display.class);
    private static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");
    private static final int WIDTH = 176;
    private static final int HEIGHT = 100;
    private static final int TEXT_START_Y = 40;
    private static final int TEXT_MAX_Y = HEIGHT - 3;

    private final IDrawable icon;

    public GolemAssemblyCategory(IGuiHelper helper) {
        this.icon = helper.createDrawableItemStack(new ItemStack(ModBlocks.GOLEM_ASSEMBLER.get()));
    }

    @Override
    public RecipeType<Display> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("golemmancy.jei.category.assembler");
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
        GolemAssemblyRecipe recipe = display.recipe();
        List<SizedIngredient> inputs = recipe.ingredients();
        for (int i = 0; i < inputs.size() && i < GolemAssemblerBlockEntity.INPUT_COUNT; i++) {
            builder.addSlot(RecipeIngredientRole.INPUT, 6 + i * 20, 18)
                    .addItemStacks(Arrays.asList(inputs.get(i).getItems()));
        }

        List<ItemStack> catalysts = recipe.allowVigor()
                ? List.of(new ItemStack(Items.REDSTONE), new ItemStack(Items.GLOWSTONE_DUST))
                : List.of(new ItemStack(Items.REDSTONE));
        builder.addSlot(RecipeIngredientRole.CATALYST, 102, 4).addItemStacks(catalysts);

        builder.addSlot(RecipeIngredientRole.OUTPUT, 150, 18).addItemStack(recipe.result().copy());
    }

    @Override
    public void draw(Display display, IRecipeSlotsView slotsView, GuiGraphics graphics, double mouseX, double mouseY) {
        for (int i = 0; i < GolemAssemblerBlockEntity.INPUT_COUNT; i++) {
            graphics.blitSprite(SLOT_SPRITE, 5 + i * 20, 17, 18, 18);
        }
        graphics.blitSprite(SLOT_SPRITE, 101, 3, 18, 18);
        graphics.renderOutline(100, 2, 20, 20, 0xFFC8A040);
        graphics.blitSprite(SLOT_SPRITE, 149, 17, 18, 18);

        // Seta simples entre entradas e saída.
        graphics.fill(92, 25, 140, 27, 0xFF555555);
        graphics.fill(136, 23, 142, 29, 0xFF555555);
        graphics.fill(142, 25, 144, 27, 0xFF555555);

        Font font = Minecraft.getInstance().font;
        JeiText.drawParagraphs(graphics, font, paragraphsOf(display.recipe()), 4, TEXT_START_Y, WIDTH - 8, TEXT_MAX_Y);
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, Display display, IRecipeSlotsView slotsView, double mouseX, double mouseY) {
        JeiText.addParagraphTooltipIfTruncated(tooltip, Minecraft.getInstance().font, paragraphsOf(display.recipe()),
                4, TEXT_START_Y, WIDTH - 8, TEXT_MAX_Y, mouseX, mouseY);
    }

    private static List<JeiText.LineSpec> paragraphsOf(GolemAssemblyRecipe recipe) {
        float claySec = Math.round(recipe.ticks() / 1.25F) / 20.0F;
        float fastSec = Math.round(recipe.ticks() / (1.25F * 1.5F)) / 20.0F;
        Component timeLine = Component.translatable("golemmancy.jei.assembler.time",
                String.format("%.1f", claySec), String.format("%.1f", fastSec));
        Component bonus = Component.translatable(recipe.allowVigor()
                ? "golemmancy.jei.assembler.vigor" : "golemmancy.jei.assembler.redstone");
        int bonusColor = recipe.allowVigor() ? 0x9E6B00 : 0x7A2020;
        return List.of(
                new JeiText.LineSpec(timeLine, 0x404040, 2),
                new JeiText.LineSpec(Component.translatable("golemmancy.jei.assembler.operator"), 0x404040, 2),
                new JeiText.LineSpec(bonus, bonusColor, 2));
    }
}
