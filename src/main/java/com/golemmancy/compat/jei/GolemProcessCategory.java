package com.golemmancy.compat.jei;

import java.util.List;

import com.golemmancy.Golemmancy;
import com.golemmancy.client.screen.SteampunkUi;
import com.golemmancy.registry.ModBlocks;
import com.golemmancy.registry.ModDataComponents;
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
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Receitas das máquinas do mod no JEI, uma aba por máquina (Processador de Madeira, Espremedor, Decantador,
 * Eletrificador, Fazenda Aquática, Armadilha, Cultivador de Cérebros).
 *
 * <p>Cada receita é só visual: entradas → (máquina sobre a seta) → saídas. O título e as explicações ficam
 * num botão (i) de latão, que mostra o texto ao passar o mouse. Os grupos que eram só texto (combate,
 * trabalho no mundo, rancho, energia, logística, pesquisa) viram a informação do item no JEI
 * ({@link GolemmancyJeiPlugin#registerRecipes}).
 */
public class GolemProcessCategory implements IRecipeCategory<GolemProcessCategory.Info> {
    public record Info(ItemStack station, List<List<ItemStack>> inputs, List<ItemStack> outputs,
                       Component title, Component line1, Component line2, Component line3) {}

    // Abas dedicadas por máquina / grupo funcional (substituindo a antiga aba única genérica).
    public static final RecipeType<Info> TYPE_WOOD = RecipeType.create(Golemmancy.MODID, "jei_wood_processor", Info.class);
    public static final RecipeType<Info> TYPE_JUICER = RecipeType.create(Golemmancy.MODID, "jei_juicer", Info.class);
    public static final RecipeType<Info> TYPE_DECANTER = RecipeType.create(Golemmancy.MODID, "jei_decanter", Info.class);
    public static final RecipeType<Info> TYPE_ELECTRIFIER = RecipeType.create(Golemmancy.MODID, "jei_electrifier", Info.class);
    public static final RecipeType<Info> TYPE_AQUATIC = RecipeType.create(Golemmancy.MODID, "jei_aquatic_farm", Info.class);
    public static final RecipeType<Info> TYPE_MOBTRAP = RecipeType.create(Golemmancy.MODID, "jei_mob_trap", Info.class);
    public static final RecipeType<Info> TYPE_BRAINS = RecipeType.create(Golemmancy.MODID, "jei_brains_research", Info.class);

    private static final int WIDTH = 150;
    private static final int HEIGHT = 38;
    private static final int INPUT_X = 1;
    private static final int SLOT_Y = 11;
    private static final int STATION_X = 64;
    private static final int ARROW_X = 62;
    private static final int ARROW_Y = 21;
    private static final int OUTPUT_X = 93;
    private static final int INFO_X = WIDTH - 10;
    private static final int INFO_Y = HEIGHT - 10;

    private final RecipeType<Info> type;
    private final Component categoryTitle;
    private final IDrawable icon;

    public GolemProcessCategory(IGuiHelper helper, RecipeType<Info> type, ItemStack iconStack, Component title) {
        this.type = type;
        this.categoryTitle = title;
        this.icon = helper.createDrawableItemStack(iconStack);
    }

    @Override
    public RecipeType<Info> getRecipeType() {
        return type;
    }

    @Override
    public Component getTitle() {
        return categoryTitle;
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
        builder.addSlot(RecipeIngredientRole.CATALYST, STATION_X + 1, 1).addItemStack(info.station());
        List<List<ItemStack>> ins = info.inputs();
        for (int i = 0; i < ins.size() && i < 3; i++) {
            builder.addSlot(RecipeIngredientRole.INPUT, INPUT_X + 1 + i * 18, SLOT_Y + 1)
                    .setStandardSlotBackground().addItemStacks(ins.get(i));
        }
        List<ItemStack> outs = info.outputs();
        for (int i = 0; i < outs.size() && i < 3; i++) {
            builder.addSlot(RecipeIngredientRole.OUTPUT, OUTPUT_X + 1 + i * 18, SLOT_Y + 1)
                    .setStandardSlotBackground().addItemStack(outs.get(i));
        }
    }

    @Override
    public void draw(Info info, IRecipeSlotsView slotsView, GuiGraphics graphics, double mouseX, double mouseY) {
        SteampunkUi.drawArrow(graphics, ARROW_X, ARROW_Y, 1F);
        boolean hover = overInfo(mouseX, mouseY);
        graphics.blitSprite(hover ? SteampunkUi.INFO_HOVER : SteampunkUi.INFO, INFO_X, INFO_Y, 9, 9);
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, Info info, IRecipeSlotsView slotsView, double mouseX, double mouseY) {
        if (!overInfo(mouseX, mouseY)) return;
        tooltip.add(info.title().copy().withStyle(net.minecraft.ChatFormatting.GOLD));
        for (Component line : List.of(info.line1(), info.line2(), info.line3())) {
            if (!line.getString().isBlank()) tooltip.add(line.copy().withStyle(net.minecraft.ChatFormatting.GRAY));
        }
    }

    private static boolean overInfo(double mouseX, double mouseY) {
        return mouseX >= INFO_X && mouseX < INFO_X + 9 && mouseY >= INFO_Y && mouseY < INFO_Y + 9;
    }

    /** Todas as linhas de texto de uma receita (título + explicações), para a página de informação do item. */
    public static List<Component> textOf(Info info) {
        List<Component> out = new java.util.ArrayList<>();
        out.add(info.title());
        for (Component line : List.of(info.line1(), info.line2(), info.line3())) {
            if (!line.getString().isBlank()) out.add(line);
        }
        return out;
    }

    // ------------------------------------------------------------------ 1. Processador de Madeira (4 receitas reais)

    public static List<Info> woodProcessorRecipes() {
        ItemStack st = new ItemStack(ModBlocks.WOOD_PROCESSOR.get());
        List<ItemStack> logs = List.of(Ingredient.of(ItemTags.LOGS).getItems());
        return List.of(
                new Info(st, List.of(logs), List.of(new ItemStack(Items.OAK_PLANKS, 6), new ItemStack(Items.PAPER)),
                        Component.translatable("golemmancy.jei.wood.planks.title"),
                        Component.translatable("golemmancy.jei.proc.wood.1"),
                        Component.translatable("golemmancy.jei.proc.wood.2"),
                        Component.translatable("golemmancy.jei.proc.wood.3")),
                new Info(st, List.of(logs), List.of(new ItemStack(Items.STICK, 12)),
                        Component.translatable("golemmancy.jei.wood.sticks.title"),
                        Component.translatable("golemmancy.jei.proc.wood.1"),
                        Component.translatable("golemmancy.jei.proc.wood.2"),
                        Component.translatable("golemmancy.jei.proc.wood.3")),
                new Info(st, List.of(List.of(new ItemStack(Items.OAK_LOG))),
                        List.of(new ItemStack(Items.STRIPPED_OAK_LOG), new ItemStack(Items.STICK)),
                        Component.translatable("golemmancy.jei.wood.strip.title"),
                        Component.translatable("golemmancy.jei.proc.wood.1"),
                        Component.translatable("golemmancy.jei.proc.wood.2"),
                        Component.translatable("golemmancy.jei.proc.wood.3")),
                new Info(st, List.of(logs), List.of(new ItemStack(Items.OAK_SLAB, 12)),
                        Component.translatable("golemmancy.jei.wood.slabs.title"),
                        Component.translatable("golemmancy.jei.proc.wood.1"),
                        Component.translatable("golemmancy.jei.proc.wood.2"),
                        Component.translatable("golemmancy.jei.proc.wood.3"))
        );
    }

    // ------------------------------------------------------------------ 2. Suqueira (4 receitas reais)

    public static List<Info> juicerRecipes() {
        ItemStack st = new ItemStack(ModBlocks.JUICER.get());
        return List.of(
                new Info(st,
                        List.of(List.of(new ItemStack(Items.WHEAT, 4)), List.of(new ItemStack(Items.SUGAR_CANE, 4))),
                        List.of(new ItemStack(ModItems.JUICE_BUCKET.get())),
                        Component.translatable("golemmancy.screen.juicer.recipe_0"),
                        Component.translatable("golemmancy.jei.proc.juicer.1"),
                        Component.translatable("golemmancy.jei.proc.juicer.2"),
                        Component.translatable("golemmancy.jei.proc.juicer.3")),
                new Info(st,
                        List.of(List.of(new ItemStack(Items.APPLE, 2)), List.of(new ItemStack(Items.SUGAR, 2)),
                                List.of(new ItemStack(Items.WATER_BUCKET))),
                        List.of(new ItemStack(ModItems.JUICE_BUCKET.get())),
                        Component.translatable("golemmancy.screen.juicer.recipe_1"),
                        Component.translatable("golemmancy.jei.proc.juicer.1"),
                        Component.translatable("golemmancy.jei.proc.juicer.2"),
                        Component.translatable("golemmancy.jei.proc.juicer.3")),
                new Info(st,
                        List.of(List.of(new ItemStack(Items.KELP, 4))),
                        List.of(new ItemStack(Items.WATER_BUCKET)),
                        Component.translatable("golemmancy.screen.juicer.recipe_2"),
                        Component.translatable("golemmancy.jei.proc.juicer.1"),
                        Component.translatable("golemmancy.jei.proc.juicer.2"),
                        Component.translatable("golemmancy.jei.proc.juicer.3")),
                new Info(st,
                        List.of(List.of(new ItemStack(Items.MAGMA_CREAM, 2)), List.of(new ItemStack(Items.COBBLESTONE, 4))),
                        List.of(new ItemStack(Items.LAVA_BUCKET)),
                        Component.translatable("golemmancy.screen.juicer.recipe_3"),
                        Component.translatable("golemmancy.jei.proc.juicer.1"),
                        Component.translatable("golemmancy.jei.proc.juicer.2"),
                        Component.translatable("golemmancy.jei.proc.juicer.3"))
        );
    }

    // ------------------------------------------------------------------ 3. Decantador (4 receitas reais)

    public static List<Info> decanterRecipes() {
        ItemStack st = new ItemStack(ModBlocks.DECANTER.get());
        return List.of(
                new Info(st,
                        List.of(List.of(new ItemStack(Items.DIRT, 4)), List.of(new ItemStack(Items.WATER_BUCKET))),
                        List.of(new ItemStack(Items.CLAY_BALL, 8)),
                        Component.translatable("golemmancy.screen.decanter.recipe_0"),
                        Component.translatable("golemmancy.screen.decanter.req_0"),
                        Component.translatable("golemmancy.jei.proc.decanter.3"),
                        Component.translatable("golemmancy.jei.proc.decanter.1")),
                new Info(st,
                        List.of(List.of(new ItemStack(Items.SAND, 4)), List.of(new ItemStack(ModItems.JUICE_BUCKET.get()))),
                        List.of(new ItemStack(Items.GLOWSTONE_DUST, 4)),
                        Component.translatable("golemmancy.screen.decanter.recipe_1"),
                        Component.translatable("golemmancy.screen.decanter.req_1"),
                        Component.translatable("golemmancy.jei.proc.decanter.3"),
                        Component.translatable("golemmancy.jei.proc.decanter.1")),
                new Info(st,
                        List.of(List.of(new ItemStack(Items.COBBLESTONE, 4)), List.of(new ItemStack(Items.LAVA_BUCKET))),
                        List.of(new ItemStack(Items.OBSIDIAN, 2)),
                        Component.translatable("golemmancy.screen.decanter.recipe_2"),
                        Component.translatable("golemmancy.screen.decanter.req_2"),
                        Component.translatable("golemmancy.jei.proc.decanter.3"),
                        Component.translatable("golemmancy.jei.proc.decanter.2")),
                new Info(st,
                        List.of(List.of(new ItemStack(ModItems.BLOB_ESSENCE.get(), 2)),
                                List.of(new ItemStack(Items.QUARTZ, 2)),
                                List.of(new ItemStack(ModItems.JUICE_BUCKET.get()))),
                        List.of(new ItemStack(ModItems.BLOB_CORE.get())),
                        Component.translatable("golemmancy.screen.decanter.recipe_3"),
                        Component.translatable("golemmancy.screen.decanter.req_3"),
                        Component.translatable("golemmancy.jei.proc.decanter.3"),
                        Component.translatable("golemmancy.jei.proc.decanter.2"))
        );
    }

    // ------------------------------------------------------------------ 4. Eletrificador (4 receitas reais)

    public static List<Info> electrifierRecipes() {
        ItemStack st = new ItemStack(ModBlocks.ELECTRIFIER.get());
        return List.of(
                new Info(st,
                        List.of(List.of(new ItemStack(Items.IRON_INGOT)), List.of(new ItemStack(ModBlocks.ENERGY_UPGRADE.get()))),
                        List.of(new ItemStack(ModItems.ELECTRIFIED_INGOT.get())),
                        Component.translatable("golemmancy.jei.electrifier.ingot.title"),
                        Component.translatable("golemmancy.jei.proc.electrifier.1"),
                        Component.translatable("golemmancy.jei.proc.electrifier.2"),
                        Component.translatable("golemmancy.jei.proc.electrifier.3")),
                new Info(st,
                        List.of(List.of(new ItemStack(Items.COAL, 4))),
                        List.of(new ItemStack(Items.DIAMOND)),
                        Component.translatable("golemmancy.jei.electrifier.diamond.title"),
                        Component.translatable("golemmancy.jei.proc.electrifier.1"),
                        Component.translatable("golemmancy.jei.proc.electrifier.2"),
                        Component.translatable("golemmancy.jei.proc.electrifier.3")),
                new Info(st,
                        List.of(List.of(new ItemStack(Items.GLOWSTONE_DUST, 2))),
                        List.of(new ItemStack(Items.REDSTONE, 4)),
                        Component.translatable("golemmancy.jei.electrifier.redstone.title"),
                        Component.translatable("golemmancy.jei.proc.electrifier.1"),
                        Component.translatable("golemmancy.jei.proc.electrifier.3"),
                        Component.translatable("golemmancy.jei.proc.electrifier.2")),
                new Info(st,
                        List.of(List.of(new ItemStack(ModItems.BLOB_ESSENCE.get(), 2))),
                        List.of(new ItemStack(ModItems.BLOB_CORE.get())),
                        Component.translatable("golemmancy.jei.electrifier.core.title"),
                        Component.translatable("golemmancy.jei.proc.electrifier.1"),
                        Component.translatable("golemmancy.jei.proc.electrifier.3"),
                        Component.translatable("golemmancy.jei.proc.electrifier.2"))
        );
    }

    // ------------------------------------------------------------------ 5. Farm Aquática

    public static List<Info> aquaticRecipes() {
        ItemStack st = new ItemStack(ModBlocks.AQUATIC_FARM.get());
        return List.of(
                new Info(st,
                        List.of(List.of(new ItemStack(Items.WATER_BUCKET), new ItemStack(ModItems.JUICE_BUCKET.get())),
                                List.of(new ItemStack(ModBlocks.FLUID_UPGRADE.get()))),
                        List.of(new ItemStack(Items.KELP), new ItemStack(Items.COD)),
                        Component.translatable("golemmancy.jei.proc.aquatic.title"),
                        Component.translatable("golemmancy.jei.proc.aquatic.1"),
                        Component.translatable("golemmancy.jei.proc.aquatic.2"),
                        Component.translatable("golemmancy.jei.proc.aquatic.3")),
                new Info(st,
                        List.of(List.of(new ItemStack(ModItems.JUICE_BUCKET.get())),
                                List.of(new ItemStack(ModItems.ASSEMBLED_COPPER_GOLEM.get()))),
                        List.of(new ItemStack(Items.PRISMARINE_SHARD), new ItemStack(Items.HEART_OF_THE_SEA)),
                        Component.translatable("golemmancy.jei.aquatic.rare.title"),
                        Component.translatable("golemmancy.jei.proc.aquatic.1"),
                        Component.translatable("golemmancy.jei.proc.aquatic.2"),
                        Component.translatable("golemmancy.jei.proc.aquatic.3"))
        );
    }

    // ------------------------------------------------------------------ 6. Mobtrap (3 modos)

    public static List<Info> mobTrapRecipes() {
        ItemStack st = new ItemStack(ModBlocks.MOB_TRAP.get());
        List<ItemStack> weapons = List.of(new ItemStack(ModItems.GOLEM_SWORD.get()), new ItemStack(ModItems.GOLEM_SPEAR.get()),
                new ItemStack(ModItems.GOLEM_CROSSBOW.get()), new ItemStack(ModItems.GOLEM_FLAMETHROWER.get()));
        return List.of(
                new Info(st, List.of(weapons),
                        List.of(new ItemStack(Items.ROTTEN_FLESH), new ItemStack(Items.GUNPOWDER)),
                        Component.translatable("golemmancy.screen.mobtrap.mode_0"),
                        Component.translatable("golemmancy.screen.mobtrap.req_0"),
                        Component.translatable("golemmancy.jei.proc.mobtrap.1"),
                        Component.translatable("golemmancy.jei.proc.mobtrap.2")),
                new Info(st,
                        List.of(weapons, List.of(new ItemStack(ModBlocks.ENERGY_UPGRADE.get()), new ItemStack(ModItems.JUICE_BUCKET.get()))),
                        List.of(new ItemStack(Items.BLAZE_ROD), new ItemStack(Items.GHAST_TEAR)),
                        Component.translatable("golemmancy.screen.mobtrap.mode_1"),
                        Component.translatable("golemmancy.screen.mobtrap.req_1"),
                        Component.translatable("golemmancy.jei.proc.mobtrap.1"),
                        Component.translatable("golemmancy.jei.proc.mobtrap.2")),
                new Info(st,
                        List.of(weapons, List.of(new ItemStack(ModBlocks.ENERGY_UPGRADE.get())),
                                List.of(new ItemStack(ModItems.JUICE_BUCKET.get()))),
                        List.of(new ItemStack(Items.ENDER_PEARL), new ItemStack(Items.SHULKER_SHELL)),
                        Component.translatable("golemmancy.screen.mobtrap.mode_2"),
                        Component.translatable("golemmancy.screen.mobtrap.req_2"),
                        Component.translatable("golemmancy.jei.proc.mobtrap.1"),
                        Component.translatable("golemmancy.jei.proc.mobtrap.3"))
        );
    }

    // ------------------------------------------------------------------ 7. Cérebros & Pesquisa

    public static List<Info> brainsAndResearchRecipes() {
        return List.of(
                new Info(new ItemStack(ModBlocks.BRAIN_CULTIVATOR.get()),
                        List.of(List.of(new ItemStack(Items.PAPER, 4)),
                                List.of(new ItemStack(Items.REDSTONE, 4)),
                                List.of(new ItemStack(ModItems.JUICE_BUCKET.get()))),
                        List.of(new ItemStack(ModItems.SIMPLE_BRAIN.get())),
                        Component.translatable("golemmancy.jei.proc.brain_simple.title"),
                        Component.translatable("golemmancy.jei.proc.brain_simple.1"),
                        Component.translatable("golemmancy.jei.proc.brain_simple.2"),
                        Component.translatable("golemmancy.jei.proc.brain.bonus")),
                new Info(new ItemStack(ModBlocks.BRAIN_CULTIVATOR.get()),
                        List.of(List.of(new ItemStack(ModItems.SIMPLE_BRAIN.get())),
                                List.of(new ItemStack(Items.DIAMOND, 2)),
                                List.of(new ItemStack(Items.GLOWSTONE_DUST, 4))),
                        List.of(new ItemStack(ModItems.ADVANCED_BRAIN.get())),
                        Component.translatable("golemmancy.jei.proc.brain_adv.title"),
                        Component.translatable("golemmancy.jei.proc.brain_adv.1"),
                        Component.translatable("golemmancy.jei.proc.brain_adv.2"),
                        Component.translatable("golemmancy.jei.proc.brain.bonus")),
                new Info(new ItemStack(ModBlocks.RESEARCH_BENCH.get()),
                        List.of(List.of(new ItemStack(ModItems.QUILL_AND_INK.get())),
                                List.of(new ItemStack(ModItems.RESEARCH_BOOK.get()))),
                        List.of(new ItemStack(ModBlocks.BRAIN_CULTIVATOR.get())),
                        Component.translatable("golemmancy.jei.proc.research.title"),
                        Component.translatable("golemmancy.jei.proc.research.1"),
                        Component.translatable("golemmancy.jei.proc.research.2"),
                        Component.translatable("golemmancy.jei.proc.research.3"))
        );
    }

    // ------------------------------------------------------------------ 8. Portal Dimensional & Golem Mãe

    public static List<Info> combatAndBossRecipes() {
        return List.of(
                new Info(new ItemStack(ModBlocks.DIMENSIONAL_PORTAL.get()),
                        List.of(List.of(new ItemStack(Items.ROTTEN_FLESH), new ItemStack(Items.BONE),
                                        new ItemStack(Items.SPIDER_EYE), new ItemStack(Items.NETHERRACK)),
                                List.of(new ItemStack(ModItems.GOLEM_SWORD.get()), new ItemStack(ModItems.GOLEM_SPEAR.get()),
                                        new ItemStack(ModItems.GOLEM_CROSSBOW.get()), new ItemStack(ModItems.GOLEM_FLAMETHROWER.get()))),
                        List.of(new ItemStack(ModItems.BLOB_ESSENCE.get()), new ItemStack(ModItems.BLOB_CORE.get())),
                        Component.translatable("golemmancy.jei.proc.portal.title"),
                        Component.translatable("golemmancy.jei.proc.portal.1"),
                        Component.translatable("golemmancy.jei.proc.portal.2"),
                        Component.translatable("golemmancy.jei.proc.portal.3")),
                new Info(new ItemStack(ModBlocks.MOTHER_ASSEMBLER.get()),
                        List.of(List.of(new ItemStack(Items.IRON_BLOCK, 16), new ItemStack(Items.DIAMOND, 8)),
                                List.of(new ItemStack(ModItems.ADVANCED_BRAIN.get(), 2), new ItemStack(ModItems.BLOB_CORE.get(), 8))),
                        List.of(new ItemStack(ModItems.LOVE_FOR_CHILDREN.get())),
                        Component.translatable("golemmancy.jei.proc.mother.title"),
                        Component.translatable("golemmancy.jei.proc.mother.1"),
                        Component.translatable("golemmancy.jei.proc.mother.2"),
                        Component.translatable("golemmancy.jei.proc.mother.3"))
        );
    }

    // ------------------------------------------------------------------ 9. Blocos & Habitats no Mundo

    public static List<Info> worldWorkRecipes() {
        return List.of(
                new Info(new ItemStack(ModItems.GOLEM_HAMMER.get()),
                        List.of(List.of(new ItemStack(Items.STONE), new ItemStack(Items.COBBLESTONE),
                                        new ItemStack(Items.GRAVEL), new ItemStack(Items.SAND)),
                                List.of(new ItemStack(Items.NETHERRACK), new ItemStack(Items.DEEPSLATE))),
                        List.of(new ItemStack(Items.GRAVEL), new ItemStack(Items.SAND)),
                        Component.translatable("golemmancy.jei.proc.hammer.title"),
                        Component.translatable("golemmancy.jei.proc.hammer.1"),
                        Component.translatable("golemmancy.jei.proc.hammer.2"),
                        Component.translatable("golemmancy.jei.proc.hammer.3")),
                new Info(new ItemStack(ModItems.GOLEM_SIEVE.get()),
                        List.of(List.of(new ItemStack(Items.GRAVEL), new ItemStack(Items.SAND),
                                new ItemStack(Items.DIRT), new ItemStack(Items.SOUL_SAND), new ItemStack(Items.CLAY))),
                        List.of(new ItemStack(Items.IRON_NUGGET), new ItemStack(Items.REDSTONE), new ItemStack(Items.QUARTZ)),
                        Component.translatable("golemmancy.jei.proc.sieve.title"),
                        Component.translatable("golemmancy.jei.proc.sieve.1"),
                        Component.translatable("golemmancy.jei.proc.sieve.2"),
                        Component.translatable("golemmancy.jei.proc.sieve.3")),
                new Info(new ItemStack(ModItems.WATERING_CAN.get()),
                        List.of(List.of(new ItemStack(Items.BONE_MEAL)), List.of(new ItemStack(ModItems.JUICE_BUCKET.get()))),
                        List.of(new ItemStack(Items.WHEAT), new ItemStack(Items.OAK_SAPLING)),
                        Component.translatable("golemmancy.jei.proc.watering.title"),
                        Component.translatable("golemmancy.jei.proc.watering.1"),
                        Component.translatable("golemmancy.jei.proc.watering.2"),
                        Component.translatable("golemmancy.jei.proc.watering.3")),
                new Info(new ItemStack(ModItems.BLOCK_PLACER.get()),
                        List.of(List.of(new ItemStack(ModItems.BLOCK_BREAKER.get())), List.of(new ItemStack(Items.COBBLESTONE))),
                        List.of(new ItemStack(Items.COBBLESTONE)),
                        Component.translatable("golemmancy.jei.proc.placer_breaker.title"),
                        Component.translatable("golemmancy.jei.proc.placer_breaker.1"),
                        Component.translatable("golemmancy.jei.proc.placer_breaker.2"),
                        Component.translatable("golemmancy.jei.proc.placer_breaker.3")),
                new Info(new ItemStack(ModItems.ADVANCED_BLOCK_PLACER.get()),
                        List.of(List.of(new ItemStack(ModItems.COMMAND_BATON.get())),
                                List.of(new ItemStack(Items.OAK_SAPLING), new ItemStack(Items.COBBLESTONE))),
                        List.of(new ItemStack(Items.OAK_SAPLING), new ItemStack(Items.BRICKS)),
                        Component.translatable("golemmancy.jei.proc.advanced_placer.title"),
                        Component.translatable("golemmancy.jei.proc.advanced_placer.1"),
                        Component.translatable("golemmancy.jei.proc.advanced_placer.2"),
                        Component.translatable("golemmancy.jei.proc.advanced_placer.3")),
                new Info(new ItemStack(ModBlocks.SUGAR_BLOCK.get()),
                        List.of(List.of(new ItemStack(ModItems.BUG_NET.get())),
                                List.of(new ItemStack(Items.DANDELION), new ItemStack(Items.CORNFLOWER),
                                        new ItemStack(Items.POPPY), new ItemStack(Items.LILY_OF_THE_VALLEY))),
                        List.of(new ItemStack(ModItems.GOLDEN_BUTTERFLY.get()), new ItemStack(ModItems.AZURE_BUTTERFLY.get())),
                        Component.translatable("golemmancy.jei.proc.butterfly.title"),
                        Component.translatable("golemmancy.jei.proc.butterfly.1"),
                        Component.translatable("golemmancy.jei.proc.butterfly.2"),
                        Component.translatable("golemmancy.jei.proc.butterfly.3"))
        );
    }

    // ------------------------------------------------------------------ 10. Pecuária & Ferramentas de Coleta

    public static List<Info> ranchAndToolsRecipes() {
        return List.of(
                new Info(new ItemStack(ModItems.GOLEM_SHEARS.get()),
                        List.of(List.of(new ItemStack(ModItems.WOODEN_BUCKET_PART.get())),
                                List.of(new ItemStack(Items.BUCKET))),
                        List.of(new ItemStack(Items.WHITE_WOOL), new ItemStack(Items.MILK_BUCKET)),
                        Component.translatable("golemmancy.jei.proc.ranch_harvest.title"),
                        Component.translatable("golemmancy.jei.proc.ranch_harvest.1"),
                        Component.translatable("golemmancy.jei.proc.ranch_harvest.2"),
                        Component.translatable("golemmancy.jei.proc.ranch_harvest.3")),
                new Info(new ItemStack(ModItems.FEED_BASKET.get()),
                        List.of(List.of(new ItemStack(Items.WHEAT), new ItemStack(Items.CARROT), new ItemStack(Items.WHEAT_SEEDS)),
                                List.of(new ItemStack(ModItems.GOLEM_CLEAVER.get())),
                                List.of(new ItemStack(ModItems.SIMPLE_BRAIN.get()))),
                        List.of(new ItemStack(Items.BEEF), new ItemStack(Items.LEATHER)),
                        Component.translatable("golemmancy.jei.proc.ranch_breed.title"),
                        Component.translatable("golemmancy.jei.proc.ranch_breed.1"),
                        Component.translatable("golemmancy.jei.proc.ranch_breed.2"),
                        Component.translatable("golemmancy.jei.proc.ranch_breed.3")),
                new Info(new ItemStack(ModItems.GOLEM_SHOVEL.get()),
                        List.of(List.of(new ItemStack(ModItems.IRON_BUCKET_PART.get())),
                                List.of(new ItemStack(ModItems.FISHING_ROD_PART.get()))),
                        List.of(new ItemStack(Items.CLAY_BALL), new ItemStack(Items.LAVA_BUCKET)),
                        Component.translatable("golemmancy.jei.proc.tools_extra.title"),
                        Component.translatable("golemmancy.jei.proc.tools_extra.1"),
                        Component.translatable("golemmancy.jei.proc.tools_extra.2"),
                        Component.translatable("golemmancy.jei.proc.tools_extra.3"))
        );
    }

    // ------------------------------------------------------------------ 11. Energia, Recarga, Conserto & Upgrades

    public static List<Info> energyAndUpgradesRecipes() {
        ItemStack charger = new ItemStack(ModBlocks.CHARGING_STATION.get());
        ItemStack generator = new ItemStack(ModBlocks.POWER_GENERATOR.get());
        ItemStack gearbox = new ItemStack(ModBlocks.GEARBOX.get());
        ItemStack assembler = new ItemStack(ModBlocks.GOLEM_ASSEMBLER.get());
        ItemStack vigorousStraw = new ItemStack(ModItems.ASSEMBLED_STRAW_GOLEM.get());
        vigorousStraw.set(ModDataComponents.GOLEM_BOOST.get(), 1);
        ItemStack superStraw = new ItemStack(ModItems.ASSEMBLED_STRAW_GOLEM.get());
        superStraw.set(ModDataComponents.GOLEM_BOOST.get(), 2);

        return List.of(
                new Info(generator,
                        List.of(List.of(new ItemStack(ModItems.ASSEMBLED_STRAW_GOLEM.get()),
                                new ItemStack(ModItems.ASSEMBLED_WOOD_GOLEM.get()),
                                new ItemStack(ModItems.ASSEMBLED_CLAY_GOLEM.get())),
                                List.of(new ItemStack(ModBlocks.ROTATION_PORT.get())),
                                List.of(gearbox)),
                        List.of(charger, new ItemStack(ModBlocks.CHARGING_STATION_4.get())),
                        Component.translatable("golemmancy.jei.proc.gen.title"),
                        Component.translatable("golemmancy.jei.proc.gen.1"),
                        Component.translatable("golemmancy.jei.proc.gen.2"),
                        Component.translatable("golemmancy.jei.proc.gen.3")),
                new Info(new ItemStack(ModBlocks.CRANK_UPGRADE.get()),
                        List.of(List.of(new ItemStack(ModBlocks.UPGRADE_PORT.get())),
                                List.of(new ItemStack(ModItems.ASSEMBLED_STRAW_GOLEM.get()))),
                        List.of(new ItemStack(ModBlocks.GREAT_FURNACE.get()),
                                new ItemStack(ModBlocks.ADVANCED_TABLE.get())),
                        Component.translatable("golemmancy.jei.proc.crank.title"),
                        Component.translatable("golemmancy.jei.proc.crank.1"),
                        Component.translatable("golemmancy.jei.proc.crank.2"),
                        Component.translatable("golemmancy.jei.proc.crank.3")),
                new Info(new ItemStack(ModBlocks.ENERGY_UPGRADE.get()),
                        List.of(List.of(new ItemStack(ModItems.ASSEMBLED_WOOL_GOLEM.get())),
                                List.of(new ItemStack(ModItems.COPPER_BATTERY.get()))),
                        List.of(new ItemStack(ModBlocks.SMALL_ENERGY_STOCK.get()),
                                new ItemStack(ModBlocks.ADVANCED_TABLE.get())),
                        Component.translatable("golemmancy.jei.proc.wool_rf.title"),
                        Component.translatable("golemmancy.jei.proc.wool_rf.1"),
                        Component.translatable("golemmancy.jei.proc.wool_rf.2"),
                        Component.translatable("golemmancy.jei.proc.wool_rf.3")),
                new Info(new ItemStack(ModItems.COMBUSTION_ENGINE.get()),
                        List.of(List.of(new ItemStack(ModItems.INTERNAL_TANK.get())),
                                List.of(new ItemStack(ModItems.EFFICIENCY_CORE.get())),
                                List.of(new ItemStack(ModItems.ADVANCED_BATTERY.get()))),
                        List.of(new ItemStack(ModItems.ASSEMBLED_IRON_GOLEM.get()),
                                new ItemStack(ModItems.ASSEMBLED_WOOL_GOLEM.get())),
                        Component.translatable("golemmancy.jei.proc.cores_extra.title"),
                        Component.translatable("golemmancy.jei.proc.cores_extra.1"),
                        Component.translatable("golemmancy.jei.proc.cores_extra.2"),
                        Component.translatable("golemmancy.jei.proc.cores_extra.3")),
                new Info(new ItemStack(ModItems.FIELD_CHARGER.get()),
                        List.of(List.of(new ItemStack(ModItems.COMMAND_BATON.get()))),
                        List.of(new ItemStack(ModItems.ASSEMBLED_STRAW_GOLEM.get())),
                        Component.translatable("golemmancy.jei.proc.field.title"),
                        Component.translatable("golemmancy.jei.proc.field.1"),
                        Component.translatable("golemmancy.jei.proc.field.2"),
                        Component.translatable("golemmancy.jei.proc.field.3")),
                new Info(assembler,
                        List.of(List.of(new ItemStack(Items.REDSTONE))),
                        List.of(new ItemStack(ModItems.ASSEMBLED_STRAW_GOLEM.get())),
                        Component.translatable("golemmancy.jei.proc.cat.redstone.title"),
                        Component.translatable("golemmancy.jei.proc.cat.redstone.1"),
                        Component.translatable("golemmancy.jei.proc.cat.common.2"),
                        Component.translatable("golemmancy.jei.proc.cat.redstone.3")),
                new Info(assembler,
                        List.of(List.of(new ItemStack(Items.GLOWSTONE_DUST))),
                        List.of(vigorousStraw),
                        Component.translatable("golemmancy.jei.proc.cat.glow.title"),
                        Component.translatable("golemmancy.jei.proc.cat.glow.1"),
                        Component.translatable("golemmancy.jei.proc.cat.common.2"),
                        Component.translatable("golemmancy.jei.proc.cat.glow.3")),
                new Info(assembler,
                        List.of(List.of(new ItemStack(ModBlocks.FLUID_UPGRADE.get())),
                                List.of(new ItemStack(ModItems.JUICE_BUCKET.get()))),
                        List.of(superStraw),
                        Component.translatable("golemmancy.jei.proc.cat.juice.title"),
                        Component.translatable("golemmancy.jei.proc.cat.juice.1"),
                        Component.translatable("golemmancy.jei.proc.cat.juice.2"),
                        Component.translatable("golemmancy.jei.proc.cat.juice.3")),
                new Info(charger,
                        List.of(List.of(new ItemStack(Items.WHEAT)), List.of(new ItemStack(Items.HAY_BLOCK))),
                        List.of(new ItemStack(ModItems.ASSEMBLED_STRAW_GOLEM.get())),
                        Component.translatable("golemmancy.jei.proc.repair.straw.title"),
                        Component.translatable("golemmancy.jei.proc.repair.straw.1"),
                        Component.translatable("golemmancy.jei.proc.repair.common.2"),
                        Component.translatable("golemmancy.jei.proc.repair.common.3")),
                new Info(charger,
                        List.of(List.of(Ingredient.of(ItemTags.PLANKS).getItems()), List.of(Ingredient.of(ItemTags.LOGS).getItems())),
                        List.of(new ItemStack(ModItems.ASSEMBLED_WOOD_GOLEM.get())),
                        Component.translatable("golemmancy.jei.proc.repair.wood.title"),
                        Component.translatable("golemmancy.jei.proc.repair.wood.1"),
                        Component.translatable("golemmancy.jei.proc.repair.common.2"),
                        Component.translatable("golemmancy.jei.proc.repair.common.3")),
                new Info(charger,
                        List.of(List.of(Ingredient.of(ItemTags.WOOL).getItems())),
                        List.of(new ItemStack(ModItems.ASSEMBLED_WOOL_GOLEM.get())),
                        Component.translatable("golemmancy.jei.proc.repair.wool.title"),
                        Component.translatable("golemmancy.jei.proc.repair.wool.1"),
                        Component.translatable("golemmancy.jei.proc.repair.common.2"),
                        Component.translatable("golemmancy.jei.proc.repair.common.3")),
                new Info(charger,
                        List.of(List.of(new ItemStack(Items.CLAY_BALL)), List.of(new ItemStack(Items.BRICK)),
                                List.of(Ingredient.of(ItemTags.TERRACOTTA).getItems())),
                        List.of(new ItemStack(ModItems.ASSEMBLED_CLAY_GOLEM.get())),
                        Component.translatable("golemmancy.jei.proc.repair.clay.title"),
                        Component.translatable("golemmancy.jei.proc.repair.clay.1"),
                        Component.translatable("golemmancy.jei.proc.repair.common.2"),
                        Component.translatable("golemmancy.jei.proc.repair.common.3")),
                new Info(charger,
                        List.of(List.of(new ItemStack(Items.COPPER_INGOT)), List.of(new ItemStack(Items.COPPER_BLOCK))),
                        List.of(new ItemStack(ModItems.ASSEMBLED_COPPER_GOLEM.get())),
                        Component.translatable("golemmancy.jei.proc.repair.copper.title"),
                        Component.translatable("golemmancy.jei.proc.repair.copper.1"),
                        Component.translatable("golemmancy.jei.proc.repair.common.2"),
                        Component.translatable("golemmancy.jei.proc.repair.common.3")),
                new Info(charger,
                        List.of(List.of(new ItemStack(Items.COBBLESTONE), new ItemStack(Items.STONE)),
                                List.of(new ItemStack(Items.STONE_BRICKS), new ItemStack(Items.SMOOTH_STONE))),
                        List.of(new ItemStack(ModItems.ASSEMBLED_STONE_GOLEM.get())),
                        Component.translatable("golemmancy.jei.proc.repair.stone.title"),
                        Component.translatable("golemmancy.jei.proc.repair.stone.1"),
                        Component.translatable("golemmancy.jei.proc.repair.common.2"),
                        Component.translatable("golemmancy.jei.proc.repair.common.3")),
                new Info(charger,
                        List.of(List.of(new ItemStack(Items.IRON_INGOT)), List.of(new ItemStack(Items.IRON_BLOCK))),
                        List.of(new ItemStack(ModItems.ASSEMBLED_IRON_GOLEM.get())),
                        Component.translatable("golemmancy.jei.proc.repair.iron.title"),
                        Component.translatable("golemmancy.jei.proc.repair.iron.1"),
                        Component.translatable("golemmancy.jei.proc.repair.common.2"),
                        Component.translatable("golemmancy.jei.proc.repair.common.3"))
        );
    }

    // ------------------------------------------------------------------ 12. Logística, Controle & Programação

    public static List<Info> logisticsAndControlRecipes() {
        return List.of(
                new Info(new ItemStack(ModBlocks.DISTANT_TRANSPORT.get()),
                        List.of(List.of(new ItemStack(ModItems.ASSEMBLED_WOOL_GOLEM.get(), 4)),
                                List.of(new ItemStack(ModBlocks.ENERGY_UPGRADE.get()))),
                        List.of(new ItemStack(ModBlocks.DISTANT_TRANSPORT.get())),
                        Component.translatable("golemmancy.jei.proc.distant.title"),
                        Component.translatable("golemmancy.jei.proc.distant.1"),
                        Component.translatable("golemmancy.jei.proc.distant.2"),
                        Component.translatable("golemmancy.jei.proc.distant.3")),
                new Info(new ItemStack(ModBlocks.DELIVERY_INTERFACE.get()),
                        List.of(List.of(new ItemStack(ModBlocks.STORAGE_INTERFACE.get())),
                                List.of(new ItemStack(ModItems.ASSEMBLED_WOOL_GOLEM.get()))),
                        List.of(new ItemStack(ModBlocks.DELIVERY_INTERFACE.get())),
                        Component.translatable("golemmancy.jei.proc.delivery.title"),
                        Component.translatable("golemmancy.jei.proc.delivery.1"),
                        Component.translatable("golemmancy.jei.proc.delivery.2"),
                        Component.translatable("golemmancy.jei.proc.delivery.3")),
                new Info(new ItemStack(ModBlocks.CONTROL_CHAIR.get()),
                        List.of(List.of(new ItemStack(ModItems.COMMAND_BATON.get())),
                                List.of(new ItemStack(ModItems.SIMPLE_BRAIN.get()))),
                        List.of(new ItemStack(ModItems.ASSEMBLED_IRON_GOLEM.get())),
                        Component.translatable("golemmancy.jei.proc.control_chair.title"),
                        Component.translatable("golemmancy.jei.proc.control_chair.1"),
                        Component.translatable("golemmancy.jei.proc.control_chair.2"),
                        Component.translatable("golemmancy.jei.proc.control_chair.3")),
                new Info(new ItemStack(ModItems.ADVANCED_BRAIN.get()),
                        List.of(List.of(new ItemStack(ModItems.COMMAND_BATON.get())),
                                List.of(new ItemStack(Items.CHEST))),
                        List.of(new ItemStack(ModItems.GOLEM_AXE.get()), new ItemStack(ModItems.PLANTER.get())),
                        Component.translatable("golemmancy.jei.proc.program.title"),
                        Component.translatable("golemmancy.jei.proc.program.1"),
                        Component.translatable("golemmancy.jei.proc.program.2"),
                        Component.translatable("golemmancy.jei.proc.program.3"))
        );
    }
}
