package com.golemmancy.compat.jei;

import java.util.List;

import com.golemmancy.client.screen.SteampunkUi;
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
    private static final int WIDTH = 150;
    private static final int HEIGHT = 30;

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
        builder.addSlot(RecipeIngredientRole.INPUT, 2, 7).setStandardSlotBackground().addItemStacks(info.stackedBlocks());
        builder.addSlot(RecipeIngredientRole.INPUT, 30, 7).setStandardSlotBackground().addItemStack(info.activator());
        builder.addSlot(RecipeIngredientRole.OUTPUT, 84, 7).setStandardSlotBackground().addItemStack(info.assembledItem());
        builder.addSlot(RecipeIngredientRole.OUTPUT, 104, 7).setStandardSlotBackground().addItemStack(info.spawnEgg());
    }

    @Override
    public void draw(Info info, IRecipeSlotsView slotsView, GuiGraphics graphics, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        graphics.drawString(font, "+", 21, 11, 0xFF404040, false);
        JeiVisual.arrow(graphics, 55, 8);
        JeiVisual.info(graphics, WIDTH - 9, HEIGHT - 9, mouseX, mouseY);
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, Info info, IRecipeSlotsView slotsView, double mouseX, double mouseY) {
        JeiVisual.infoTooltip(tooltip, WIDTH - 9, HEIGHT - 9, mouseX, mouseY, paragraphsOf(info));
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

    /** Uma linha por golem e item que o desperta, lida das etiquetas de despertar (dados). */
    public static List<Info> all() {
        List<Info> out = new java.util.ArrayList<>();
        List<net.minecraft.world.item.Item> activators = List.of(ModItems.STRAW_HAT.get(), ModItems.AWAKENING_CORE.get());
        for (var g : com.golemmancy.item.GolemAwakening.GOLEMS) {
            var type = g.get();
            String path = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
            String key = path.replace("_golem", "");
            for (var activator : activators) {
                List<ItemStack> blocks = new java.util.ArrayList<>();
                for (var block : com.golemmancy.item.GolemAwakening.blocks(activator, type)) {
                    if (block.asItem() != Items.AIR) blocks.add(new ItemStack(block.asItem(), 2));
                }
                if (blocks.isEmpty()) continue;
                ItemStack assembled = itemOr("assembled_" + path);
                ItemStack egg = itemOr(path + "_spawn_egg");
                boolean hat = activator == ModItems.STRAW_HAT.get();
                out.add(new Info(blocks, new ItemStack(activator), assembled, egg,
                        Component.translatable("golemmancy.jei.awakening." + key + ".stats"),
                        Component.translatable("golemmancy.jei.awakening." + key + ".slots"),
                        Component.translatable("golemmancy.jei.awakening." + key + ".spec"),
                        Component.translatable(hat ? "golemmancy.jei.awakening.straw.tip" : "golemmancy.jei.awakening.cheaper")));
            }
        }
        return out;
    }

    private static ItemStack itemOr(String path) {
        return net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(Golemmancy.id(path))
                .map(ItemStack::new).orElse(ItemStack.EMPTY);
    }
}
