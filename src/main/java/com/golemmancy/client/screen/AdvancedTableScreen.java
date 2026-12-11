package com.golemmancy.client.screen;

import java.util.List;

import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.table.AdvancedTableBlockEntity;
import com.golemmancy.structure.table.AdvancedTableMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Tela da Mesa Avançada: grade 3×3 fantasma da receita designada, entradas, saídas e crafting livre. */
public class AdvancedTableScreen extends AbstractContainerScreen<AdvancedTableMenu> {
    private static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");

    private Button freeButton;

    public AdvancedTableScreen(AdvancedTableMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageHeight = AdvancedTableMenu.INVENTORY_Y + 82;
        this.inventoryLabelY = AdvancedTableMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(Button.builder(Component.translatable("golemmancy.screen.table.clear"), b -> press(AdvancedTableMenu.BUTTON_CLEAR_PATTERN))
                .bounds(leftPos + 7, topPos + 80, 56, 14)
                .build());
        freeButton = addRenderableWidget(Button.builder(freeLabel(), b -> press(AdvancedTableMenu.BUTTON_FREE_CRAFTING))
                .bounds(leftPos + 88, topPos + 80, 78, 14)
                .tooltip(Tooltip.create(Component.translatable("golemmancy.screen.station.free_crafting.tooltip")))
                .build());
    }

    private void press(int id) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    private Component freeLabel() {
        boolean free = menu.getData(AdvancedTableBlockEntity.DATA_FREE) != 0;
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
        graphics.fill(x, y, x + imageWidth, y + imageHeight, 0xFFC6C6C6);
        graphics.fill(x, y, x + imageWidth, y + 1, 0xFFFFFFFF);
        graphics.fill(x, y, x + 1, y + imageHeight, 0xFFFFFFFF);
        graphics.fill(x, y + imageHeight - 1, x + imageWidth, y + imageHeight, 0xFF555555);
        graphics.fill(x + imageWidth - 1, y, x + imageWidth, y + imageHeight, 0xFF555555);

        for (var slot : menu.slots) {
            graphics.blitSprite(SLOT_SPRITE, x + slot.x - 1, y + slot.y - 1, 18, 18);
        }

        // Borda dourada em volta da grade fantasma e da prévia do resultado.
        graphics.renderOutline(x + AdvancedTableMenu.PATTERN_X - 2, y + AdvancedTableMenu.PATTERN_Y - 2, 56, 56, 0xFFC8A040);
        graphics.renderOutline(x + AdvancedTableMenu.PREVIEW_X - 2, y + AdvancedTableMenu.PREVIEW_Y - 2, 20, 20, 0xFFC8A040);

        // Barra vertical de progresso abaixo da prévia.
        int bx = x + AdvancedTableMenu.PREVIEW_X + 2;
        int by = y + AdvancedTableMenu.PREVIEW_Y + 22;
        int bw = 12;
        int bh = 30;
        graphics.fill(bx - 1, by - 1, bx + bw + 1, by + bh + 1, 0xFF373737);
        graphics.fill(bx, by, bx + bw, by + bh, 0xFF8B8B8B);
        int progress = menu.getData(AdvancedTableBlockEntity.DATA_PROGRESS);
        int total = Math.max(1, menu.getData(AdvancedTableBlockEntity.DATA_TOTAL));
        int fill = Math.clamp((int) ((long) progress * bh / total), 0, bh);
        if (fill > 0) {
            graphics.fill(bx, by + bh - fill, bx + bw, by + bh, 0xFF3FA656);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        StationStatus status = StationStatus.byId(menu.getData(AdvancedTableBlockEntity.DATA_STATUS));
        Component label = status.label();
        graphics.drawString(font, label, imageWidth - 8 - font.width(label), titleLabelY, status.color(), false);

        graphics.drawString(font, Component.translatable("golemmancy.screen.table.pattern"),
                AdvancedTableMenu.PATTERN_X, 15, 0x404040, false);
        graphics.drawString(font, Component.translatable("golemmancy.screen.table.inputs"),
                AdvancedTableMenu.INPUT_X, 15, 0x404040, false);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (hoveredSlot instanceof AdvancedTableMenu.PatternSlot && menu.getCarried().isEmpty() && !hoveredSlot.hasItem()) {
            graphics.renderComponentTooltip(font, List.of(
                    Component.translatable("golemmancy.screen.station.recipe"),
                    Component.translatable("golemmancy.screen.table.pattern_hint")), mouseX, mouseY);
            return;
        }
        super.renderTooltip(graphics, mouseX, mouseY);
    }
}
