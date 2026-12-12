package com.golemmancy.client.screen;

import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.energy.PowerGeneratorBlockEntity;
import com.golemmancy.structure.energy.PowerGeneratorMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Tela do Gerador de Energia: reserva de rotação, produção do corredor e carregadores conectados. */
public class PowerGeneratorScreen extends AbstractContainerScreen<PowerGeneratorMenu> {
    private static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");
    private static final int BAR_X = 16;
    private static final int BAR_Y = 30;
    private static final int BAR_W = 144;
    private static final int BAR_H = 12;

    public PowerGeneratorScreen(PowerGeneratorMenu menu, Inventory playerInventory, Component title) {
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

        // Barra da reserva de rotação.
        int bx = x + BAR_X;
        int by = y + BAR_Y;
        graphics.fill(bx - 1, by - 1, bx + BAR_W + 1, by + BAR_H + 1, 0xFF373737);
        graphics.fill(bx, by, bx + BAR_W, by + BAR_H, 0xFF8B8B8B);
        int buffer = menu.getData(PowerGeneratorBlockEntity.DATA_BUFFER);
        int max = Math.max(1, menu.getData(PowerGeneratorBlockEntity.DATA_MAX_BUFFER));
        int fill = Math.clamp((int) ((long) buffer * BAR_W / max), 0, BAR_W);
        if (fill > 0) {
            graphics.fill(bx, by, bx + fill, by + BAR_H, 0xFFD49A2A);
            graphics.fill(bx, by, bx + fill, by + 3, 0xFFF0BE4A);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        ScreenText.drawStationHeader(graphics, font, title,
                StationStatus.byId(menu.getData(PowerGeneratorBlockEntity.DATA_STATUS)),
                imageWidth, titleLabelX, titleLabelY);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);

        int buffer = menu.getData(PowerGeneratorBlockEntity.DATA_BUFFER);
        int max = Math.max(1, menu.getData(PowerGeneratorBlockEntity.DATA_MAX_BUFFER));
        int pct = Math.clamp((int) Math.round(buffer * 100.0 / max), 0, 100);
        ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.generator.buffer", pct),
                BAR_X, BAR_Y - 10, BAR_W, 0x404040, false);

        int output = menu.getData(PowerGeneratorBlockEntity.DATA_OUTPUT);
        int chargers = menu.getData(PowerGeneratorBlockEntity.DATA_CHARGERS);
        ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.generator.output", output),
                BAR_X, BAR_Y + 17, BAR_W, 0x404040, false);
        ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.generator.chargers", chargers),
                BAR_X, BAR_Y + 28, BAR_W, 0x404040, false);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (ScreenText.renderHeaderTooltipIfTruncated(graphics, font, title,
                StationStatus.byId(menu.getData(PowerGeneratorBlockEntity.DATA_STATUS)),
                leftPos, topPos, imageWidth, titleLabelX, titleLabelY, mouseX, mouseY)) {
            return;
        }
        super.renderTooltip(graphics, mouseX, mouseY);
    }
}
