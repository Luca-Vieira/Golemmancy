package com.golemmancy.client.screen;

import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.furnace.GreatFurnaceBlockEntity;
import com.golemmancy.structure.furnace.GreatFurnaceMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Tela do Fornão: usa o fundo da fornalha do Minecraft, com espaços a mais desenhados por cima. */
public class GreatFurnaceScreen extends AbstractContainerScreen<GreatFurnaceMenu> {
    private static final ResourceLocation FLAME_EMPTY = com.golemmancy.Golemmancy.id("flame_empty");
    private static final ResourceLocation FLAME_FULL = com.golemmancy.Golemmancy.id("flame_full");

    private Button freeButton;

    public GreatFurnaceScreen(GreatFurnaceMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
    }

    @Override
    protected void init() {
        super.init();
        freeButton = addRenderableWidget(SteampunkButton.brass(leftPos + 76, topPos + 56, 60, 14, freeLabel(), b -> {
                    if (minecraft != null && minecraft.gameMode != null) {
                        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, GreatFurnaceMenu.BUTTON_FREE_CRAFTING);
                    }
                }).withTooltip(Component.translatable("golemmancy.screen.station.free_crafting.tooltip")));
    }

    private Component freeLabel() {
        boolean free = menu.getData(GreatFurnaceBlockEntity.DATA_FREE) != 0;
        return Component.translatable(free ? "golemmancy.screen.station.free_on" : "golemmancy.screen.station.free_off");
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (freeButton != null) freeButton.setMessage(freeLabel());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        SteampunkUi.drawPanel(graphics, x, y, imageWidth, imageHeight, 12);
        for (var slot : menu.slots) {
            SteampunkUi.drawSlot(graphics, x + slot.x - 1, y + slot.y - 1);
        }
        int[] r = GreatFurnaceMenu.RECIPE_POS;
        SteampunkUi.drawGoldSlot(graphics, x + r[0] - 1, y + r[1] - 1);

        int burn = menu.getData(GreatFurnaceBlockEntity.DATA_BURN);
        int burnTotal = menu.getData(GreatFurnaceBlockEntity.DATA_BURN_TOTAL);
        graphics.blitSprite(FLAME_EMPTY, x + 56, y + 36, 14, 14);
        if (burn > 0 && burnTotal > 0) {
            int h = Mth.ceil(burn / (float) burnTotal * 13.0F) + 1;
            graphics.blitSprite(FLAME_FULL, 14, 14, 0, 14 - h, x + 56, y + 36 + 14 - h, 14, h);
        }
        int progress = menu.getData(GreatFurnaceBlockEntity.DATA_PROGRESS);
        int total = menu.getData(GreatFurnaceBlockEntity.DATA_TOTAL);
        SteampunkUi.drawArrow(graphics, x + 82, y + 34, total > 0 ? progress / (float) total : 0F);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        ScreenText.drawStationHeader(graphics, font, title,
                StationStatus.byId(menu.getData(GreatFurnaceBlockEntity.DATA_STATUS)),
                imageWidth, titleLabelX, titleLabelY);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, SteampunkUi.TEXT_MUTED, false);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (ScreenText.renderHeaderTooltipIfTruncated(graphics, font, title,
                StationStatus.byId(menu.getData(GreatFurnaceBlockEntity.DATA_STATUS)),
                leftPos, topPos, imageWidth, titleLabelX, titleLabelY, mouseX, mouseY)) {
            return;
        }
        Slot hovered = this.hoveredSlot;
        if (hovered instanceof GreatFurnaceMenu.RecipeSlot && menu.getCarried().isEmpty()) {
            graphics.renderComponentTooltip(font, java.util.List.of(
                    Component.translatable("golemmancy.screen.station.recipe"),
                    hovered.hasItem() ? hovered.getItem().getHoverName()
                            : Component.translatable("golemmancy.screen.station.recipe_none"),
                    Component.translatable("golemmancy.screen.station.recipe_hint")), mouseX, mouseY);
            return;
        }
        super.renderTooltip(graphics, mouseX, mouseY);
    }
}
