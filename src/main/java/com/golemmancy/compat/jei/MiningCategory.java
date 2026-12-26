package com.golemmancy.compat.jei;

import java.util.ArrayList;
import java.util.List;

import com.golemmancy.client.screen.SteampunkUi;
import com.golemmancy.Golemmancy;
import com.golemmancy.registry.ModBlocks;
import com.golemmancy.registry.ModItems;
import com.golemmancy.structure.miner.MiningRecipe;
import com.golemmancy.structure.miner.MiningRecipes;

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
import net.minecraft.world.level.Level;

/**
 * Aba do JEI para as Mineradoras: exibe dinamicamente todas as receitas {@code golemmancy:mining}
 * (nativas e customizadas por datapacks/KubeJS), com a chance percentual real, picareta mínima
 * e exigência de Chunk Rica em Minérios (ou Upgrade do Nether).
 */
public class MiningCategory implements IRecipeCategory<MiningCategory.Display> {
    public record Display(ResourceLocation id, MiningRecipe recipe, float chancePercent) {}

    public static final RecipeType<Display> TYPE = RecipeType.create(Golemmancy.MODID, "mining", Display.class);
    private static final int WIDTH = 150;
    private static final int HEIGHT = 38;

    private final IDrawable icon;

    public MiningCategory(IGuiHelper helper) {
        this.icon = helper.createDrawableItemStack(new ItemStack(ModBlocks.BASIC_MINER.get()));
    }

    @Override
    public RecipeType<Display> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("golemmancy.jei.category.mining");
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
        MiningRecipe.Tier tier = display.recipe().tier();
        builder.addSlot(RecipeIngredientRole.CATALYST, 2, 9).setStandardSlotBackground().addItemStack(minerFor(tier));
        builder.addSlot(RecipeIngredientRole.CATALYST, 20, 9).setStandardSlotBackground().addItemStacks(pickaxesFor(tier));
        if (tier == MiningRecipe.Tier.NETHER) {
            builder.addSlot(RecipeIngredientRole.CATALYST, 39, 9)
                    .addItemStack(new ItemStack(ModBlocks.NETHER_UPGRADE.get()));
        }
        builder.addSlot(RecipeIngredientRole.OUTPUT, 95, 9).setStandardSlotBackground()
                .addItemStack(display.recipe().result().copy());
    }

    @Override
    public void draw(Display display, IRecipeSlotsView slotsView, GuiGraphics graphics, double mouseX, double mouseY) {
        if (display.recipe().tier() == MiningRecipe.Tier.NETHER) {
            graphics.blitSprite(SteampunkUi.SLOT_GOLD, 38, 8, 18, 18);
        }
        JeiVisual.arrow(graphics, 63, 10);
        JeiVisual.badge(graphics, String.format("%.1f%%", display.chancePercent()), 74, 28);
        JeiVisual.info(graphics, WIDTH - 9, HEIGHT - 9, mouseX, mouseY);
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, Display display, IRecipeSlotsView slotsView, double mouseX, double mouseY) {
        JeiVisual.infoTooltip(tooltip, WIDTH - 9, HEIGHT - 9, mouseX, mouseY, paragraphsOf(display));
    }

    private static List<JeiText.LineSpec> paragraphsOf(Display display) {
        MiningRecipe.Tier tier = display.recipe().tier();
        String chanceStr = String.format("%.1f%%", display.chancePercent());
        return List.of(
                new JeiText.LineSpec(Component.translatable("golemmancy.jei.mining.chance", chanceStr),
                        tier == MiningRecipe.Tier.NETHER ? 0xA82010 : 0x2E7D32, 2),
                new JeiText.LineSpec(Component.translatable(tier == MiningRecipe.Tier.NETHER
                        ? "golemmancy.jei.mining.req_nether" : "golemmancy.jei.mining.req_chunk"), 0x404040, 2),
                new JeiText.LineSpec(Component.translatable("golemmancy.jei.mining.boosts"), 0x606060, 2));
    }

    public static List<Display> collectAll(Level level) {
        List<Display> out = new ArrayList<>();
        for (MiningRecipe.Tier tier : MiningRecipe.Tier.values()) {
            List<MiningRecipe> sameTier = MiningRecipes.forTier(level, tier);
            int total = Math.max(1, MiningRecipes.totalWeight(sameTier));
            for (var holder : MiningRecipes.all(level)) {
                if (holder.value().tier() != tier) continue;
                float pct = holder.value().weight() * 100.0F / total;
                out.add(new Display(holder.id(), holder.value(), pct));
            }
        }
        return out;
    }

    private static ItemStack minerFor(MiningRecipe.Tier tier) {
        return switch (tier) {
            case BASIC -> new ItemStack(ModBlocks.BASIC_MINER.get());
            case MEDIUM -> new ItemStack(ModBlocks.MEDIUM_MINER.get());
            case ADVANCED, NETHER -> new ItemStack(ModBlocks.ADVANCED_MINER.get());
        };
    }

    private static List<ItemStack> pickaxesFor(MiningRecipe.Tier tier) {
        return switch (tier) {
            case BASIC -> List.of(
                    new ItemStack(ModItems.STONE_PICKAXE_PART.get()),
                    new ItemStack(ModItems.IRON_PICKAXE_PART.get()),
                    new ItemStack(ModItems.DIAMOND_PICKAXE_PART.get()));
            case MEDIUM -> List.of(
                    new ItemStack(ModItems.IRON_PICKAXE_PART.get()),
                    new ItemStack(ModItems.DIAMOND_PICKAXE_PART.get()));
            case ADVANCED, NETHER -> List.of(new ItemStack(ModItems.DIAMOND_PICKAXE_PART.get()));
        };
    }
}
