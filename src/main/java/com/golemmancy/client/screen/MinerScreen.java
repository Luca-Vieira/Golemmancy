package com.golemmancy.client.screen;

import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.miner.MinerBlockEntity;
import com.golemmancy.structure.miner.MinerMenu;
import com.golemmancy.structure.upgrade.StructureUpgrades;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Tela das 3 Mineradoras: barra de ciclo, 6 saídas, modo Overworld/Nether e selos dos upgrades acoplados. */
public class MinerScreen extends AbstractContainerScreen<MinerMenu> {
    private static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");
    private static final int BAR_X = 35;
    private static final int BAR_Y = 23;
    private static final int BAR_W = 106;
    private static final int BAR_H = 8;

    public MinerScreen(MinerMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 182;
        this.imageHeight = MinerMenu.INVENTORY_Y + 86;
        this.inventoryLabelY = MinerMenu.INVENTORY_Y - 11;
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
        SteampunkUi.drawPanel(graphics, x, y, imageWidth, imageHeight, 14);

        for (var slot : menu.slots) {
            SteampunkUi.drawSlot(graphics, x + slot.x - 1, y + slot.y - 1);
        }

        int bx = x + BAR_X;
        int by = y + BAR_Y;
        graphics.fill(bx - 1, by - 1, bx + BAR_W + 1, by + BAR_H + 1, 0xFF5A3720);
        graphics.fill(bx, by, bx + BAR_W, by + BAR_H, 0xFF555555);

        int progress = menu.getData(MinerBlockEntity.DATA_PROGRESS);
        int total = Math.max(1, menu.getData(MinerBlockEntity.DATA_TOTAL));
        int fill = Math.clamp((int) ((long) progress * BAR_W / total), 0, BAR_W);
        if (fill > 0) {
            boolean nether = menu.getData(MinerBlockEntity.DATA_NETHER) != 0;
            graphics.fill(bx, by, bx + fill, by + BAR_H, nether ? 0xFFC43B1E : 0xFF3FA656);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        ScreenText.drawStationHeader(graphics, font, title,
                StationStatus.byId(menu.getData(MinerBlockEntity.DATA_STATUS)),
                imageWidth, titleLabelX, titleLabelY);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, SteampunkUi.TEXT_MUTED, false);

        // Desenha selos à direita primeiro para limitar a largura do texto de modo à esquerda (zero sobreposição).
        int mask = menu.getData(MinerBlockEntity.DATA_UPGRADES);
        int bx = imageWidth - 8;
        if ((mask & StructureUpgrades.MASK_NETHER) != 0) {
            String tag = "Nether";
            bx -= font.width(tag);
            graphics.drawString(font, tag, bx, 62, SteampunkUi.TEXT_ERR, false);
            bx -= 4;
        }
        if ((mask & StructureUpgrades.MASK_CRANK_ACTIVE) != 0) {
            String tag = "+50%";
            bx -= font.width(tag);
            graphics.drawString(font, tag, bx, 62, SteampunkUi.TEXT_OK, false);
            bx -= 4;
        }
        if ((mask & StructureUpgrades.MASK_ENERGY) != 0) {
            String tag = "RF";
            bx -= font.width(tag);
            graphics.drawString(font, tag, bx, 62, SteampunkUi.TEXT_ERR, false);
            bx -= 4;
        }
        if ((mask & StructureUpgrades.MASK_FLUID) != 0) {
            String tag = "mB";
            bx -= font.width(tag);
            graphics.drawString(font, tag, bx, 62, SteampunkUi.TEXT_INFO, false);
            bx -= 4;
        }

        boolean nether = menu.getData(MinerBlockEntity.DATA_NETHER) != 0;
        Component mode = Component.translatable(nether ? "golemmancy.screen.miner.mode_nether"
                : "golemmancy.screen.miner.mode_overworld");
        ScreenText.drawFitted(graphics, font, mode, 8, 62, Math.max(30, bx - 8), nether ? SteampunkUi.TEXT_ERR : SteampunkUi.TEXT_PRIMARY, false);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (ScreenText.renderHeaderTooltipIfTruncated(graphics, font, title,
                StationStatus.byId(menu.getData(MinerBlockEntity.DATA_STATUS)),
                leftPos, topPos, imageWidth, titleLabelX, titleLabelY, mouseX, mouseY)) {
            return;
        }
        super.renderTooltip(graphics, mouseX, mouseY);
    }
}
