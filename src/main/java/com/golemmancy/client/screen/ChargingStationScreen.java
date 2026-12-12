package com.golemmancy.client.screen;

import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.energy.ChargingStationBlockEntity;
import com.golemmancy.structure.energy.ChargingStationMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Tela da Estação de Carregamento: barra de rotação acumulada e espaços para ingredientes de conserto. */
public class ChargingStationScreen extends AbstractContainerScreen<ChargingStationMenu> {
    private static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");
    private static final int BAR_X = 16;
    private static final int BAR_Y = 26;
    private static final int BAR_W = 144;
    private static final int BAR_H = 11;

    public ChargingStationScreen(ChargingStationMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageHeight = 166;
        this.inventoryLabelY = 72;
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

        int bx = x + BAR_X;
        int by = y + BAR_Y;
        graphics.fill(bx - 1, by - 1, bx + BAR_W + 1, by + BAR_H + 1, 0xFF373737);
        graphics.fill(bx, by, bx + BAR_W, by + BAR_H, 0xFF8B8B8B);
        int rot = menu.getData(ChargingStationBlockEntity.DATA_ROTATION);
        int max = Math.max(1, menu.getData(ChargingStationBlockEntity.DATA_MAX_ROTATION));
        int fill = Math.clamp((int) ((long) rot * BAR_W / max), 0, BAR_W);
        if (fill > 0) {
            graphics.fill(bx, by, bx + fill, by + BAR_H, 0xFF3FA656);
            graphics.fill(bx, by, bx + fill, by + 3, 0xFF64C878);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        ScreenText.drawStationHeader(graphics, font, title,
                StationStatus.byId(menu.getData(ChargingStationBlockEntity.DATA_STATUS)),
                imageWidth, titleLabelX, titleLabelY);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);

        int rot = menu.getData(ChargingStationBlockEntity.DATA_ROTATION);
        int max = Math.max(1, menu.getData(ChargingStationBlockEntity.DATA_MAX_ROTATION));
        int pct = Math.clamp((int) Math.round(rot * 100.0 / max), 0, 100);
        int active = menu.getData(ChargingStationBlockEntity.DATA_ACTIVE_GOLEMS);
        int capacity = Math.max(1, menu.getData(ChargingStationBlockEntity.DATA_CAPACITY));

        Component slotsLabel = Component.translatable("golemmancy.screen.charger.slots", active, capacity);
        String slotsFitted = ScreenText.fit(font, slotsLabel.getString(), BAR_W / 2);
        int slotsX = BAR_X + BAR_W - font.width(slotsFitted);
        graphics.drawString(font, slotsFitted, slotsX, BAR_Y - 9, 0x404040, false);
        ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.charger.rotation", pct),
                BAR_X, BAR_Y - 9, slotsX - BAR_X - 4, 0x404040, false);

        ScreenText.drawCenteredFitted(graphics, font, Component.translatable("golemmancy.screen.charger.repair"),
                imageWidth / 2, 40, imageWidth - 16, 0x404040, false);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (ScreenText.renderHeaderTooltipIfTruncated(graphics, font, title,
                StationStatus.byId(menu.getData(ChargingStationBlockEntity.DATA_STATUS)),
                leftPos, topPos, imageWidth, titleLabelX, titleLabelY, mouseX, mouseY)) {
            return;
        }
        if (menu.getCarried().isEmpty() && hoveredSlot != null && hoveredSlot.index < ChargingStationBlockEntity.REPAIR_SLOTS
                && !hoveredSlot.hasItem()) {
            graphics.renderTooltip(font, Component.translatable("golemmancy.screen.charger.repair_hint"), mouseX, mouseY);
            return;
        }
        super.renderTooltip(graphics, mouseX, mouseY);
    }
}
