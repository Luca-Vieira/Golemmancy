package com.golemmancy.compat.jei;

import java.util.List;

import com.golemmancy.Golemmancy;
import com.golemmancy.registry.ModItems;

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
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Aba do JEI para Despertar Golems no mundo: mostra os 2 blocos empilhados + item consumido
 * (Chapéu de Palha ou Coração de Despertar) e todos os atributos e especialidades do golem.
 */
public class AwakeningCategory implements IRecipeCategory<AwakeningCategory.Info> {
    public record Info(List<ItemStack> stackedBlocks, ItemStack activator, ItemStack assembledItem, ItemStack spawnEgg,
                       Component statsLine, Component slotsLine, Component specialtyLine, Component costTip) {}

    public static final RecipeType<Info> TYPE = RecipeType.create(Golemmancy.MODID, "awakening", Info.class);
    private static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");
    private static final int WIDTH = 176;
    private static final int HEIGHT = 108;
    private static final int TEXT_START_Y = 30;
    private static final int TEXT_MAX_Y = HEIGHT - 3;

    private final IDrawable icon;

    public AwakeningCategory(IGuiHelper helper) {
        this.icon = helper.createDrawableItemStack(new ItemStack(ModItems.AWAKENING_CORE.get()));
    }

    @Override
    public RecipeType<Info> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("golemmancy.jei.category.awakening");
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
    public void setRecipe(IRecipeLayoutBuilder builder, Info info, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 12, 8).addItemStacks(info.stackedBlocks());
        builder.addSlot(RecipeIngredientRole.INPUT, 46, 8).addItemStack(info.activator());
        builder.addSlot(RecipeIngredientRole.OUTPUT, 112, 8).addItemStack(info.assembledItem());
        builder.addSlot(RecipeIngredientRole.OUTPUT, 136, 8).addItemStack(info.spawnEgg());
    }

    @Override
    public void draw(Info info, IRecipeSlotsView slotsView, GuiGraphics graphics, double mouseX, double mouseY) {
        graphics.blitSprite(SLOT_SPRITE, 11, 7, 18, 18);
        graphics.blitSprite(SLOT_SPRITE, 45, 7, 18, 18);
        graphics.blitSprite(SLOT_SPRITE, 111, 7, 18, 18);
        graphics.blitSprite(SLOT_SPRITE, 135, 7, 18, 18);

        Font font = Minecraft.getInstance().font;
        graphics.drawString(font, "+", 34, 12, 0x404040, false);
        graphics.drawString(font, "→", 82, 12, 0x404040, false);

        JeiText.drawParagraphs(graphics, font, paragraphsOf(info), 4, TEXT_START_Y, WIDTH - 8, TEXT_MAX_Y);
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, Info info, IRecipeSlotsView slotsView, double mouseX, double mouseY) {
        JeiText.addParagraphTooltipIfTruncated(tooltip, Minecraft.getInstance().font, paragraphsOf(info),
                4, TEXT_START_Y, WIDTH - 8, TEXT_MAX_Y, mouseX, mouseY);
    }

    private static List<JeiText.LineSpec> paragraphsOf(Info info) {
        return List.of(
                new JeiText.LineSpec(info.statsLine(), 0x202020, 2),
                new JeiText.LineSpec(info.slotsLine(), 0x404040, 2),
                new JeiText.LineSpec(info.specialtyLine(), 0x2E6B32, 2),
                new JeiText.LineSpec(info.costTip(), 0x705020, 2));
    }

    private static List<ItemStack> stacked(Ingredient ingredient) {
        ItemStack[] raw = ingredient.getItems();
        ItemStack[] doubled = new ItemStack[raw.length];
        for (int i = 0; i < raw.length; i++) doubled[i] = raw[i].copyWithCount(2);
        return List.of(doubled);
    }

    public static List<Info> all() {
        return List.of(
                new Info(
                        List.of(new ItemStack(Items.HAY_BLOCK, 2)),
                        new ItemStack(ModItems.STRAW_HAT.get()),
                        new ItemStack(ModItems.ASSEMBLED_STRAW_GOLEM.get()),
                        new ItemStack(ModItems.STRAW_GOLEM_SPAWN_EGG.get()),
                        Component.translatable("golemmancy.jei.awakening.straw.stats"),
                        Component.translatable("golemmancy.jei.awakening.straw.slots"),
                        Component.translatable("golemmancy.jei.awakening.straw.spec"),
                        Component.translatable("golemmancy.jei.awakening.straw.tip")),
                new Info(
                        stacked(Ingredient.of(ItemTags.LOGS)),
                        new ItemStack(ModItems.AWAKENING_CORE.get()),
                        new ItemStack(ModItems.ASSEMBLED_WOOD_GOLEM.get()),
                        new ItemStack(ModItems.WOOD_GOLEM_SPAWN_EGG.get()),
                        Component.translatable("golemmancy.jei.awakening.wood.stats"),
                        Component.translatable("golemmancy.jei.awakening.wood.slots"),
                        Component.translatable("golemmancy.jei.awakening.wood.spec"),
                        Component.translatable("golemmancy.jei.awakening.cheaper")),
                new Info(
                        stacked(Ingredient.of(ItemTags.WOOL)),
                        new ItemStack(ModItems.AWAKENING_CORE.get()),
                        new ItemStack(ModItems.ASSEMBLED_WOOL_GOLEM.get()),
                        new ItemStack(ModItems.WOOL_GOLEM_SPAWN_EGG.get()),
                        Component.translatable("golemmancy.jei.awakening.wool.stats"),
                        Component.translatable("golemmancy.jei.awakening.wool.slots"),
                        Component.translatable("golemmancy.jei.awakening.wool.spec"),
                        Component.translatable("golemmancy.jei.awakening.cheaper")),
                new Info(
                        stacked(Ingredient.of(ItemTags.TERRACOTTA)),
                        new ItemStack(ModItems.AWAKENING_CORE.get()),
                        new ItemStack(ModItems.ASSEMBLED_CLAY_GOLEM.get()),
                        new ItemStack(ModItems.CLAY_GOLEM_SPAWN_EGG.get()),
                        Component.translatable("golemmancy.jei.awakening.clay.stats"),
                        Component.translatable("golemmancy.jei.awakening.clay.slots"),
                        Component.translatable("golemmancy.jei.awakening.clay.spec"),
                        Component.translatable("golemmancy.jei.awakening.cheaper")),
                new Info(
                        List.of(new ItemStack(Items.COPPER_BLOCK, 2), new ItemStack(Items.CUT_COPPER, 2)),
                        new ItemStack(ModItems.AWAKENING_CORE.get()),
                        new ItemStack(ModItems.ASSEMBLED_COPPER_GOLEM.get()),
                        new ItemStack(ModItems.COPPER_GOLEM_SPAWN_EGG.get()),
                        Component.translatable("golemmancy.jei.awakening.copper.stats"),
                        Component.translatable("golemmancy.jei.awakening.copper.slots"),
                        Component.translatable("golemmancy.jei.awakening.copper.spec"),
                        Component.translatable("golemmancy.jei.awakening.cheaper")),
                new Info(
                        List.of(new ItemStack(Items.STONE, 2), new ItemStack(Items.COBBLESTONE, 2),
                                new ItemStack(Items.STONE_BRICKS, 2)),
                        new ItemStack(ModItems.AWAKENING_CORE.get()),
                        new ItemStack(ModItems.ASSEMBLED_STONE_GOLEM.get()),
                        new ItemStack(ModItems.STONE_GOLEM_SPAWN_EGG.get()),
                        Component.translatable("golemmancy.jei.awakening.stone.stats"),
                        Component.translatable("golemmancy.jei.awakening.stone.slots"),
                        Component.translatable("golemmancy.jei.awakening.stone.spec"),
                        Component.translatable("golemmancy.jei.awakening.cheaper")),
                new Info(
                        List.of(new ItemStack(Items.IRON_BLOCK, 2)),
                        new ItemStack(ModItems.AWAKENING_CORE.get()),
                        new ItemStack(ModItems.ASSEMBLED_IRON_GOLEM.get()),
                        new ItemStack(ModItems.IRON_GOLEM_SPAWN_EGG.get()),
                        Component.translatable("golemmancy.jei.awakening.iron.stats"),
                        Component.translatable("golemmancy.jei.awakening.iron.slots"),
                        Component.translatable("golemmancy.jei.awakening.iron.spec"),
                        Component.translatable("golemmancy.jei.awakening.cheaper"))
        );
    }
}
