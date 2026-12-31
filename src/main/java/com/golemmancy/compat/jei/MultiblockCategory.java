package com.golemmancy.compat.jei;

import com.golemmancy.structure.upgrade.UpgradeSchema;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.golemmancy.Golemmancy;
import com.golemmancy.client.screen.SteampunkUi;
import com.golemmancy.client.structure.StructureOverlay;
import com.golemmancy.network.StructureShapesPayload;
import com.golemmancy.registry.ModBlocks;
import com.golemmancy.structure.MultiblockDefinition;
import com.golemmancy.structure.MultiblockDefinitions;
import com.golemmancy.structure.energy.ChargingStationBlock;
import com.golemmancy.structure.fluid.FluidPumpBlock;
import com.golemmancy.structure.fluid.FluidStockBlock;
import com.golemmancy.structure.miner.MinerBlock;
import com.golemmancy.structure.stock.EnergyStockBlock;
import com.golemmancy.structure.stock.ItemStockBlock;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

/**
 * Aba do JEI para Estruturas Multibloco: lê todas as formas carregadas (inclusive esquemáticas e
 * estruturas mudadas por datapacks). Mostra a estrutura montada em 3D ({@link MultiblockPreview}),
 * a lista de blocos com a quantidade e a peça do operador. Medidas, operador e dica ficam no botão (i).
 */
public class MultiblockCategory implements IRecipeCategory<MultiblockCategory.Info> {
    public record Info(Block controller, List<ItemStack> requiredBlocks, int width, int height, int depth,
                       int totalBlocks, @Nullable Item operatorPart, Component operatorText, Component tipText,
                       List<MultiblockPreview.Placed> placed) {}

    public static final RecipeType<Info> TYPE = RecipeType.create(Golemmancy.MODID, "multiblock", Info.class);
    private static final int WIDTH = 176;
    private static final int HEIGHT = 158;
    private static final int UPGRADE_Y = 140;
    private static final int PREVIEW_W = 128;
    private static final int PREVIEW_H = 94;
    private static final int SIDE_X = 134;
    private static final int LIST_Y = 98;
    private static final int COLS = 9;
    private static final int ROWS = 2;
    private static final int PART_X = 145;
    private static final int PART_Y = 58;
    private static final int INFO_X = WIDTH - 9;
    private static final int INFO_Y = PREVIEW_H - 9;

    private final IDrawable icon;

    public MultiblockCategory(IGuiHelper helper) {
        this.icon = helper.createDrawableItemStack(new ItemStack(ModBlocks.GREAT_FURNACE.get()));
    }

    @Override
    public RecipeType<Info> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("golemmancy.jei.category.multiblock");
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
        // Lista de blocos (o controlador vem primeiro), com a quantidade de cada um.
        List<ItemStack> blocks = info.requiredBlocks();
        for (int i = 0; i < blocks.size() && i < COLS * ROWS; i++) {
            builder.addSlot(i == 0 ? RecipeIngredientRole.OUTPUT : RecipeIngredientRole.INPUT,
                            1 + (i % COLS) * 18, LIST_Y + 1 + (i / COLS) * 18)
                    .setStandardSlotBackground().addItemStack(blocks.get(i));
        }
        if (info.operatorPart() != null) {
            builder.addSlot(RecipeIngredientRole.CATALYST, PART_X + 1, PART_Y + 1)
                    .addItemStack(new ItemStack(info.operatorPart()));
        }
        // Upgrades aceitos e o que cada um faz nesta estrutura (esquema de papéis fixos).
        List<UpgradeSchema.Entry> upgrades = upgradesFor(info.controller());
        for (int i = 0; i < upgrades.size(); i++) {
            UpgradeSchema.Entry entry = upgrades.get(i);
            builder.addSlot(RecipeIngredientRole.CATALYST, UPGRADE_LABEL_W + 1 + i * 18, UPGRADE_Y + 1)
                    .setStandardSlotBackground()
                    .addItemStack(entry.kind().icon())
                    .addRichTooltipCallback((view, tooltip) -> tooltip.add(entry.effect().text().copy()
                            .withStyle(net.minecraft.ChatFormatting.GRAY)));
        }
    }

    private static final int UPGRADE_LABEL_W = 60;

    static List<UpgradeSchema.Entry> upgradesFor(Block controller) {
        String path = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(controller).getPath();
        List<UpgradeSchema.Entry> all = UpgradeSchema.forMenu(UpgradeSchema.menuForController(path));
        // O Upgrade do Nether só serve na Mineradora Avançada.
        if (!path.equals("advanced_miner")) {
            return all.stream().filter(e -> e.kind() != UpgradeSchema.Kind.NETHER).toList();
        }
        return all;
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, Info info, IFocusGroup focuses) {
        MultiblockPreview preview = new MultiblockPreview(info.placed(), info.width(), info.height(), info.depth(),
                0, 0, PREVIEW_W, PREVIEW_H, SIDE_X);
        builder.addWidget(preview);
        builder.addGuiEventListener(preview.buttons());
        builder.addGuiEventListener(preview.dragArea());
    }

    @Override
    public void draw(Info info, IRecipeSlotsView slotsView, GuiGraphics graphics, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        String dims = info.width() + "×" + info.height() + "×" + info.depth();
        graphics.drawString(font, dims, SIDE_X + 20 - font.width(dims) / 2, 47, 0xFF404040, false);
        String research = com.golemmancy.research.ResearchLocks.forStructure(info.controller());
        if (research != null && !com.golemmancy.research.ResearchSavedData.getClientCompleted().contains(research)) {
            com.golemmancy.client.screen.ResearchBookScreen.drawPadlock(graphics, SIDE_X + 22 + font.width(dims) / 2, 46);
        }
        if (info.operatorPart() != null) {
            graphics.blitSprite(SteampunkUi.SLOT_GOLD, PART_X, PART_Y, 18, 18);
        }
        JeiVisual.info(graphics, INFO_X, INFO_Y, mouseX, mouseY);
        Component upgradesLabel = upgradesFor(info.controller()).isEmpty()
                ? Component.translatable("golemmancy.jei.multiblock.no_upgrades")
                : Component.translatable("golemmancy.jei.multiblock.upgrades");
        com.golemmancy.client.screen.ScreenText.drawFitted(graphics, font, upgradesLabel, 1, UPGRADE_Y + 6,
                upgradesFor(info.controller()).isEmpty() ? WIDTH - 2 : UPGRADE_LABEL_W - 3, 0xFF404040, false);
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, Info info, IRecipeSlotsView slotsView, double mouseX, double mouseY) {
        List<JeiText.LineSpec> lines = new ArrayList<>();
        lines.add(new JeiText.LineSpec(Component.translatable("golemmancy.jei.multiblock.dims",
                info.width(), info.height(), info.depth(), info.totalBlocks()), 0x606060, 1));
        lines.add(new JeiText.LineSpec(info.operatorText(), 0x404040, 2));
        if (info.operatorPart() != null) {
            lines.add(new JeiText.LineSpec(Component.translatable("golemmancy.jei.multiblock.part",
                    info.operatorPart().getDescription()), 0x705020, 1));
        }
        lines.add(new JeiText.LineSpec(info.tipText(), 0x555555, 3));
        String research = com.golemmancy.research.ResearchLocks.forStructure(info.controller());
        if (research != null) {
            var node = com.golemmancy.research.ResearchNodes.byId(research);
            Component name = node != null ? node.title() : Component.literal(research);
            boolean done = com.golemmancy.research.ResearchSavedData.getClientCompleted().contains(research);
            lines.add(new JeiText.LineSpec(Component.translatable(done ? "golemmancy.jei.multiblock.research_done"
                    : "golemmancy.jei.multiblock.research_needed", name), done ? 0x2F7A38 : 0x8A2E8A, 1));
        }
        JeiVisual.infoTooltip(tooltip, INFO_X, INFO_Y, mouseX, mouseY, info.controller().getName(), lines);
    }

    /** Constrói a lista dinâmica a partir das formas recebidas do servidor (ou carregadas localmente). */
    public static List<Info> collectAll() {
        List<StructureShapesPayload.Shape> shapes = StructureOverlay.getClientShapes();
        if (shapes.isEmpty()) {
            shapes = StructureShapesPayload.fromDefinitions(MultiblockDefinitions.all()).shapes();
        }
        List<Info> list = new ArrayList<>();
        for (StructureShapesPayload.Shape shape : shapes) {
            list.add(buildInfo(shape));
        }
        list.sort(Comparator.comparing(info -> info.controller().getDescriptionId()));
        return list;
    }

    private static Info buildInfo(StructureShapesPayload.Shape shape) {
        Block controller = shape.controller();
        Map<Block, Integer> counts = new LinkedHashMap<>();
        counts.put(controller, 1);
        int minX = 0, minY = 0, minZ = 0, maxX = 0, maxY = 0, maxZ = 0;
        for (MultiblockDefinition.Entry entry : shape.entries()) {
            counts.merge(entry.block(), 1, Integer::sum);
            BlockPos o = entry.offset();
            minX = Math.min(minX, o.getX()); maxX = Math.max(maxX, o.getX());
            minY = Math.min(minY, o.getY()); maxY = Math.max(maxY, o.getY());
            minZ = Math.min(minZ, o.getZ()); maxZ = Math.max(maxZ, o.getZ());
        }

        List<ItemStack> stacks = new ArrayList<>();
        int total = 0;
        for (var e : counts.entrySet()) {
            total += e.getValue();
            Item item = e.getKey().asItem();
            if (item != Items.AIR) stacks.add(new ItemStack(item, e.getValue()));
        }
        // Controlador primeiro; restante em ordem decrescente de quantidade.
        if (stacks.size() > 1) {
            stacks.subList(1, stacks.size()).sort(Comparator.comparingInt(ItemStack::getCount).reversed());
        }

        // Blocos para a prévia 3D, com a posição a partir do canto mínimo.
        List<MultiblockPreview.Placed> placed = new ArrayList<>();
        placed.add(new MultiblockPreview.Placed(controller.defaultBlockState(), -minX, -minY, -minZ));
        for (MultiblockDefinition.Entry entry : shape.entries()) {
            BlockPos o = entry.offset();
            placed.add(new MultiblockPreview.Placed(entry.block().defaultBlockState(),
                    o.getX() - minX, o.getY() - minY, o.getZ() - minZ));
        }

        Component operatorText = operatorRuleFor(controller);
        Component tipText = tipFor(controller);
        return new Info(controller, stacks, maxX - minX + 1, maxY - minY + 1, maxZ - minZ + 1,
                total, shape.operatorPart().orElse(null), operatorText, tipText, placed);
    }

    private static Component operatorRuleFor(Block controller) {
        if (controller instanceof FluidStockBlock || controller instanceof ItemStockBlock
                || controller instanceof EnergyStockBlock || controller == ModBlocks.NETHER_UPGRADE.get()) {
            return Component.translatable("golemmancy.jei.multiblock.op.none");
        }
        if (controller instanceof MinerBlock miner) {
            return Component.translatable("golemmancy.jei.multiblock.op.miner_" + miner.getTier().id());
        }
        if (controller instanceof FluidPumpBlock pump) {
            return Component.translatable(pump.getKind() == FluidPumpBlock.Kind.JUICE
                    ? "golemmancy.jei.multiblock.op.wrench" : "golemmancy.jei.multiblock.op.copper_bonus");
        }
        if (controller == ModBlocks.SHELF.get() || controller instanceof ChargingStationBlock) {
            return Component.translatable("golemmancy.jei.multiblock.op.none");
        }
        if (controller == ModBlocks.GOLEM_ASSEMBLER.get()) {
            return Component.translatable("golemmancy.jei.multiblock.op.clay");
        }
        if (controller == ModBlocks.POWER_GENERATOR.get() || controller == ModBlocks.CRANK_UPGRADE.get()) {
            return Component.translatable("golemmancy.jei.multiblock.op.ground");
        }
        if (controller == ModBlocks.DIMENSIONAL_PORTAL.get() || controller == ModBlocks.MOB_TRAP.get()) {
            return Component.translatable("golemmancy.jei.multiblock.op.fighter");
        }
        if (controller == ModBlocks.MOTHER_ASSEMBLER.get()) {
            return Component.translatable("golemmancy.jei.multiblock.op.clay");
        }
        return Component.translatable("golemmancy.jei.multiblock.op.any_clay_bonus");
    }

    private static Component tipFor(Block controller) {
        if (controller instanceof FluidPumpBlock pump) {
            return Component.translatable("golemmancy.jei.multiblock.tip." + pump.getKind().id() + "_pump");
        }
        if (controller instanceof MinerBlock miner) {
            return Component.translatable("golemmancy.jei.multiblock.tip." + miner.getTier().id() + "_miner");
        }
        if (controller == ModBlocks.NETHER_UPGRADE.get()) {
            return Component.translatable("golemmancy.jei.multiblock.tip.nether_upgrade");
        }
        if (controller == ModBlocks.BRAIN_CULTIVATOR.get()) {
            return Component.translatable("golemmancy.jei.multiblock.tip.brain_cultivator");
        }
        if (controller == ModBlocks.DIMENSIONAL_PORTAL.get()) {
            return Component.translatable("golemmancy.jei.multiblock.tip.dimensional_portal");
        }
        if (controller == ModBlocks.MOTHER_ASSEMBLER.get()) {
            return Component.translatable("golemmancy.jei.multiblock.tip.mother_assembler");
        }
        if (controller == ModBlocks.WOOD_PROCESSOR.get()) {
            return Component.translatable("golemmancy.jei.multiblock.tip.wood_processor");
        }
        if (controller == ModBlocks.AQUATIC_FARM.get()) {
            return Component.translatable("golemmancy.jei.multiblock.tip.aquatic_farm");
        }
        if (controller == ModBlocks.MOB_TRAP.get()) {
            return Component.translatable("golemmancy.jei.multiblock.tip.mob_trap");
        }
        if (controller == ModBlocks.ELECTRIFIER.get()) {
            return Component.translatable("golemmancy.jei.multiblock.tip.electrifier");
        }
        if (controller == ModBlocks.JUICER.get()) {
            return Component.translatable("golemmancy.jei.multiblock.tip.juicer");
        }
        if (controller == ModBlocks.DECANTER.get()) {
            return Component.translatable("golemmancy.jei.multiblock.tip.decanter");
        }
        if (controller == ModBlocks.DISTANT_TRANSPORT.get()) {
            return Component.translatable("golemmancy.jei.multiblock.tip.distant_transport");
        }
        if (controller instanceof FluidStockBlock stock) {
            return Component.translatable(stock.getTankCount() == 1
                    ? "golemmancy.jei.multiblock.tip.small_fluid_stock"
                    : "golemmancy.jei.multiblock.tip.large_fluid_stock");
        }
        if (controller instanceof ItemStockBlock stock) {
            return Component.translatable(stock.getSlotCount() == 1
                    ? "golemmancy.jei.multiblock.tip.small_item_stock"
                    : "golemmancy.jei.multiblock.tip.large_item_stock");
        }
        if (controller instanceof EnergyStockBlock stock) {
            return Component.translatable(stock.isLarge()
                    ? "golemmancy.jei.multiblock.tip.large_energy_stock"
                    : "golemmancy.jei.multiblock.tip.small_energy_stock");
        }
        if (controller instanceof ChargingStationBlock charger) {
            return Component.translatable("golemmancy.jei.multiblock.tip.charger_slots", charger.getCapacity());
        }
        if (controller == ModBlocks.POWER_GENERATOR.get()) {
            return Component.translatable("golemmancy.jei.multiblock.tip.generator");
        }
        if (controller == ModBlocks.ADVANCED_TABLE.get()) {
            return Component.translatable("golemmancy.jei.multiblock.tip.advanced_table");
        }
        if (controller == ModBlocks.GOLEM_ASSEMBLER.get()) {
            return Component.translatable("golemmancy.jei.multiblock.tip.assembler");
        }
        if (controller == ModBlocks.SHELF.get()) {
            return Component.translatable("golemmancy.jei.multiblock.tip.shelf");
        }
        if (controller == ModBlocks.CRANK_UPGRADE.get()) {
            return Component.translatable("golemmancy.jei.multiblock.tip.crank_upgrade");
        }
        return Component.translatable("golemmancy.jei.multiblock.tip.autobuild");
    }
}
