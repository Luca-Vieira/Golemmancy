package com.golemmancy.client.screen;

import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.electrifier.ElectrifierBlockEntity;
import com.golemmancy.structure.electrifier.ElectrifierMenu;
import com.golemmancy.structure.upgrade.StructureUpgrades;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Tela do Eletrificador: barra de carga elétrica (RF / chuva / raios), progresso e receitas. */
public class ElectrifierScreen extends AbstractContainerScreen<ElectrifierMenu> {
    private static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");

    public ElectrifierScreen(ElectrifierMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageHeight = ElectrifierMenu.INVENTORY_Y + 82;
        this.inventoryLabelY = ElectrifierMenu.INVENTORY_Y - 11;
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

        // Barra de carga elétrica (topo).
        int cx = x + 8;
        int cy = y + 20;
        int cw = 160;
        int ch = 9;
        graphics.fill(cx - 1, cy - 1, cx + cw + 1, cy + ch + 1, 0xFF373737);
        graphics.fill(cx, cy, cx + cw, cy + ch, 0xFF3D3D3D);
        int charge = menu.getStoredCharge();
        int cFill = Math.clamp((int) ((long) charge * cw / ElectrifierBlockEntity.MAX_CHARGE), 0, cw);
        if (cFill > 0) graphics.fill(cx, cy, cx + cFill, cy + ch, 0xFF29B6F6);

        // Barra de progresso entre entrada e saída.
        int bx = x + 58;
        int by = y + ElectrifierMenu.SLOTS_Y + 4;
        int bw = 58;
        int bh = 8;
        graphics.fill(bx - 1, by - 1, bx + bw + 1, by + bh + 1, 0xFF373737);
        graphics.fill(bx, by, bx + bw, by + bh, 0xFF555555);
        int progress = menu.getData(ElectrifierBlockEntity.DATA_PROGRESS);
        int total = Math.max(1, menu.getData(ElectrifierBlockEntity.DATA_TOTAL));
        int fill = Math.clamp((int) ((long) progress * bw / total), 0, bw);
        if (fill > 0) graphics.fill(bx, by, bx + fill, by + bh, 0xFFFDD835);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        ScreenText.drawStationHeader(graphics, font, title,
                StationStatus.byId(menu.getData(ElectrifierBlockEntity.DATA_STATUS)),
                imageWidth, titleLabelX, titleLabelY);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);

        int charge = menu.getStoredCharge();
        int weather = menu.getData(ElectrifierBlockEntity.DATA_WEATHER);
        Component weatherLabel = Component.translatable("golemmancy.screen.electrifier.weather_" + weather);
        Component line1 = Component.translatable("golemmancy.screen.electrifier.charge",
                charge, ElectrifierBlockEntity.MAX_CHARGE, weatherLabel);
        ScreenText.drawFitted(graphics, font, line1, 8, 60, imageWidth - 16, 0x1565C0, false);

        int bx = imageWidth - 8;
        int mask = menu.getData(ElectrifierBlockEntity.DATA_UPGRADES);
        if ((mask & StructureUpgrades.MASK_CRANK_ACTIVE) != 0) {
            String tag = "+50%";
            bx -= font.width(tag);
            graphics.drawString(font, tag, bx, 72, 0x2E7D32, false);
            bx -= 4;
        }
        Component hint = Component.translatable("golemmancy.screen.electrifier.hint");
        ScreenText.drawFitted(graphics, font, hint, 8, 72, Math.max(30, bx - 8), 0x404040, false);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (ScreenText.renderHeaderTooltipIfTruncated(graphics, font, title,
                StationStatus.byId(menu.getData(ElectrifierBlockEntity.DATA_STATUS)),
                leftPos, topPos, imageWidth, titleLabelX, titleLabelY, mouseX, mouseY)) {
            return;
        }
        super.renderTooltip(graphics, mouseX, mouseY);
    }
}
