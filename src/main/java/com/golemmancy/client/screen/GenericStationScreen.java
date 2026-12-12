package com.golemmancy.client.screen;

import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.station.GenericStationBlockEntity;
import com.golemmancy.structure.station.GenericStationMenu;
import com.golemmancy.structure.station.StationSpec;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;

/** Tela informativa de qualquer estrutura multibloco genérica (estado, portos detectados e resumo). */
public class GenericStationScreen extends AbstractContainerScreen<GenericStationMenu> {
    private static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");

    public GenericStationScreen(GenericStationMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageHeight = 176;
        this.inventoryLabelY = 82;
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

        // Caixa interna clara com o resumo da estrutura.
        graphics.fill(x + 8, y + 18, x + imageWidth - 8, y + 77, 0xFFB0B0B0);
        graphics.fill(x + 9, y + 19, x + imageWidth - 9, y + 76, 0xFFD8D8D8);

        for (var slot : menu.slots) {
            graphics.blitSprite(SLOT_SPRITE, x + slot.x - 1, y + slot.y - 1, 18, 18);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        ScreenText.drawStationHeader(graphics, font, title,
                StationStatus.byId(menu.getData(GenericStationBlockEntity.DATA_STATUS)),
                imageWidth, titleLabelX, titleLabelY);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);

        int innerMaxW = imageWidth - 24;
        StationSpec spec = StationSpec.byOrdinal(menu.getData(GenericStationBlockEntity.DATA_SPEC));
        int ly = 22;
        for (FormattedCharSequence line : font.split(spec.summaryLabel(), innerMaxW)) {
            if (ly > 44) break;
            graphics.drawString(font, line, 12, ly, 0x303030, false);
            ly += 9;
        }

        if (spec.isUpgradeMultiblock()) {
            int attached = menu.getData(GenericStationBlockEntity.DATA_ATTACHED);
            Component link = attached > 0
                    ? Component.translatable("golemmancy.screen.upgrade.attached_count", attached)
                    : Component.translatable("golemmancy.screen.upgrade.detached");
            ScreenText.drawFitted(graphics, font, link, 12, 54, innerMaxW, attached > 0 ? 0x246B2E : 0x8A5A00, false);
        } else {
            int gp = menu.getData(GenericStationBlockEntity.DATA_GOLEM_PORTS);
            int up = menu.getData(GenericStationBlockEntity.DATA_UPGRADE_PORTS);
            int rp = menu.getData(GenericStationBlockEntity.DATA_ROTATION_PORTS);
            Component ports = Component.translatable("golemmancy.screen.generic.ports", gp, up, rp);
            ScreenText.drawFitted(graphics, font, ports, 12, 54, innerMaxW, 0x404040, false);
        }

        ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.generic.wip"),
                12, 65, innerMaxW, 0x606060, false);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (ScreenText.renderHeaderTooltipIfTruncated(graphics, font, title,
                StationStatus.byId(menu.getData(GenericStationBlockEntity.DATA_STATUS)),
                leftPos, topPos, imageWidth, titleLabelX, titleLabelY, mouseX, mouseY)) {
            return;
        }
        super.renderTooltip(graphics, mouseX, mouseY);
    }
}
