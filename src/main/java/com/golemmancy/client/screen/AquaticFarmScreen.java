package com.golemmancy.client.screen;

import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.aquatic.AquaticFarmBlockEntity;
import com.golemmancy.structure.aquatic.AquaticFarmMenu;
import com.golemmancy.structure.upgrade.StructureUpgrades;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Tela da Farm Aquática: barra de cultivo marinho, 6 saídas e selos de upgrades (Água/Suco/Manivela). */
public class AquaticFarmScreen extends AbstractContainerScreen<AquaticFarmMenu> {
    private static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");

    public AquaticFarmScreen(AquaticFarmMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageHeight = AquaticFarmMenu.INVENTORY_Y + 82;
        this.inventoryLabelY = AquaticFarmMenu.INVENTORY_Y - 11;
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

        int bx = x + 16;
        int by = y + 22;
        int bw = 144;
        int bh = 8;
        graphics.fill(bx - 1, by - 1, bx + bw + 1, by + bh + 1, 0xFF373737);
        graphics.fill(bx, by, bx + bw, by + bh, 0xFF505050);
        int progress = menu.getData(AquaticFarmBlockEntity.DATA_PROGRESS);
        int total = Math.max(1, menu.getData(AquaticFarmBlockEntity.DATA_TOTAL));
        int fill = Math.clamp((int) ((long) progress * bw / total), 0, bw);
        if (fill > 0) graphics.fill(bx, by, bx + fill, by + bh, 0xFF1E88E5);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        ScreenText.drawStationHeader(graphics, font, title,
                StationStatus.byId(menu.getData(AquaticFarmBlockEntity.DATA_STATUS)),
                imageWidth, titleLabelX, titleLabelY);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);

        int bx = imageWidth - 8;
        int mask = menu.getData(AquaticFarmBlockEntity.DATA_UPGRADES);
        if ((mask & StructureUpgrades.MASK_CRANK_ACTIVE) != 0) {
            String tag = "+50%";
            bx -= font.width(tag);
            graphics.drawString(font, tag, bx, 64, 0x2E7D32, false);
            bx -= 4;
        }
        if ((mask & StructureUpgrades.MASK_FLUID) != 0) {
            String tag = "mB";
            bx -= font.width(tag);
            graphics.drawString(font, tag, bx, 64, 0x1E5E8A, false);
            bx -= 4;
        }
        Component hint = Component.translatable("golemmancy.screen.aquatic.hint");
        ScreenText.drawFitted(graphics, font, hint, 8, 64, Math.max(30, bx - 8), 0x1E5E8A, false);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (ScreenText.renderHeaderTooltipIfTruncated(graphics, font, title,
                StationStatus.byId(menu.getData(AquaticFarmBlockEntity.DATA_STATUS)),
                leftPos, topPos, imageWidth, titleLabelX, titleLabelY, mouseX, mouseY)) {
            return;
        }
        super.renderTooltip(graphics, mouseX, mouseY);
    }
}
