package com.golemmancy.compat.jei;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.golemmancy.Golemmancy;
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
 * Aba do JEI para Estruturas Multibloco: lê dinamicamente todas as formas carregadas (inclusive
 * esquemáticas e estruturas modificadas/adicionadas por datapacks) e mostra dimensões, lista
 * clicável com quantidade exata de cada bloco, operador exigido, peça e dica de uso.
 */
public class MultiblockCategory implements IRecipeCategory<MultiblockCategory.Info> {
    public record Info(Block controller, List<ItemStack> requiredBlocks, int width, int height, int depth,
                       int totalBlocks, @Nullable Item operatorPart, Component operatorText, Component tipText) {}

    public static final RecipeType<Info> TYPE = RecipeType.create(Golemmancy.MODID, "multiblock", Info.class);
    private static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");
    private static final int WIDTH = 176;
    private static final int HEIGHT = 122;
    private static final int COLS = 8;
    private static final int TIP_Y = 91;
    private static final int TIP_MAX_Y = HEIGHT - 3;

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
        builder.addSlot(RecipeIngredientRole.OUTPUT, 4, 4).addItemStack(new ItemStack(info.controller()));

        List<ItemStack> blocks = info.requiredBlocks();
        for (int i = 0; i < blocks.size() && i < COLS * 2; i++) {
            int col = i % COLS;
            int row = i / COLS;
            builder.addSlot(RecipeIngredientRole.INPUT, 6 + col * 19, 26 + row * 19).addItemStack(blocks.get(i));
        }

        if (info.operatorPart() != null) {
            builder.addSlot(RecipeIngredientRole.CATALYST, 4, 67).addItemStack(new ItemStack(info.operatorPart()));
        }
    }

    @Override
    public void draw(Info info, IRecipeSlotsView slotsView, GuiGraphics graphics, double mouseX, double mouseY) {
        graphics.blitSprite(SLOT_SPRITE, 3, 3, 18, 18);
        int shown = Math.min(info.requiredBlocks().size(), COLS * 2);
        for (int i = 0; i < shown; i++) {
            int col = i % COLS;
            int row = i / COLS;
            graphics.blitSprite(SLOT_SPRITE, 5 + col * 19, 25 + row * 19, 18, 18);
        }

        Font font = Minecraft.getInstance().font;
        int headerW = WIDTH - 30;
        JeiText.drawFitted(graphics, font, info.controller().getName(), 26, 4, headerW, 0x202020);
        Component dims = Component.translatable("golemmancy.jei.multiblock.dims",
                info.width(), info.height(), info.depth(), info.totalBlocks());
        JeiText.drawFitted(graphics, font, dims, 26, 14, headerW, 0x606060);

        if (info.operatorPart() != null) {
            int opW = WIDTH - 30;
            graphics.blitSprite(SLOT_SPRITE, 3, 66, 18, 18);
            graphics.renderOutline(2, 65, 20, 20, 0xFFC8A040);
            JeiText.drawFitted(graphics, font, info.operatorText(), 26, 66, opW, 0x404040);
            JeiText.drawFitted(graphics, font, Component.translatable("golemmancy.jei.multiblock.part",
                    info.operatorPart().getDescription()), 26, 77, opW, 0x404040);
        } else {
            JeiText.drawWrapped(graphics, font, info.operatorText(), 4, 67, WIDTH - 8, 2, 0, 0x404040);
        }

        JeiText.drawWrapped(graphics, font, info.tipText(), 4, TIP_Y, WIDTH - 8, 3, 0, 0x555555);
    }

    @Override
    public void getTooltip(ITooltipBuilder tooltip, Info info, IRecipeSlotsView slotsView, double mouseX, double mouseY) {
        Font font = Minecraft.getInstance().font;
        int headerW = WIDTH - 30;
        JeiText.addLineTooltipIfTruncated(tooltip, font, info.controller().getName(), 26, 4, headerW, mouseX, mouseY);
        Component dims = Component.translatable("golemmancy.jei.multiblock.dims",
                info.width(), info.height(), info.depth(), info.totalBlocks());
        JeiText.addLineTooltipIfTruncated(tooltip, font, dims, 26, 14, headerW, mouseX, mouseY);
        if (info.operatorPart() != null) {
            int opW = WIDTH - 30;
            JeiText.addLineTooltipIfTruncated(tooltip, font, info.operatorText(), 26, 66, opW, mouseX, mouseY);
            Component part = Component.translatable("golemmancy.jei.multiblock.part",
                    info.operatorPart().getDescription());
            JeiText.addLineTooltipIfTruncated(tooltip, font, part, 26, 77, opW, mouseX, mouseY);
        } else {
            JeiText.addParagraphTooltipIfTruncated(tooltip, font,
                    List.of(new JeiText.LineSpec(info.operatorText(), 0x404040, 2)),
                    4, 67, WIDTH - 8, 86, mouseX, mouseY);
        }
        JeiText.addParagraphTooltipIfTruncated(tooltip, font,
                List.of(new JeiText.LineSpec(info.tipText(), 0x555555, 3)),
                4, TIP_Y, WIDTH - 8, TIP_MAX_Y, mouseX, mouseY);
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

        Component operatorText = operatorRuleFor(controller);
        Component tipText = tipFor(controller);
        return new Info(controller, stacks, maxX - minX + 1, maxY - minY + 1, maxZ - minZ + 1,
                total, shape.operatorPart().orElse(null), operatorText, tipText);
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
