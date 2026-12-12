package com.golemmancy.client.screen;

import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.upgrade.CrankUpgradeBlockEntity;
import com.golemmancy.structure.upgrade.CrankUpgradeMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Tela simples do Upgrade de Manivela 2×2. */
public class CrankUpgradeScreen extends AbstractContainerScreen<CrankUpgradeMenu> {
    public CrankUpgradeScreen(CrankUpgradeMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 76;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        ScreenText.renderHeaderTooltipIfTruncated(graphics, font, title,
                StationStatus.byId(menu.getData(CrankUpgradeBlockEntity.DATA_STATUS)),
                leftPos, topPos, imageWidth, titleLabelX, titleLabelY, mouseX, mouseY);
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
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        ScreenText.drawStationHeader(graphics, font, title,
                StationStatus.byId(menu.getData(CrankUpgradeBlockEntity.DATA_STATUS)),
                imageWidth, titleLabelX, titleLabelY);

        int attached = menu.getData(CrankUpgradeBlockEntity.DATA_ATTACHED);
        boolean active = menu.getData(CrankUpgradeBlockEntity.DATA_ACTIVE) != 0;
        Component line1;
        int color;
        if (attached == 0) {
            line1 = Component.translatable("golemmancy.screen.crank.no_station");
            color = 0x8A6D00;
        } else if (attached > 1) {
            line1 = Component.translatable("golemmancy.screen.crank.too_many", attached);
            color = 0xAA2222;
        } else if (active) {
            line1 = Component.translatable("golemmancy.screen.crank.active");
            color = 0x2E7D32;
        } else {
            line1 = Component.translatable("golemmancy.screen.crank.waiting");
            color = 0x404040;
        }
        ScreenText.drawFitted(graphics, font, line1, 8, 28, imageWidth - 16, color, false);
        ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.crank.hint"),
                8, 46, imageWidth - 16, 0x555555, false);
    }
}
