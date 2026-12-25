package com.golemmancy.client.screen;

import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.mobtrap.MobTrapBlockEntity;
import com.golemmancy.structure.mobtrap.MobTrapMenu;
import com.golemmancy.structure.upgrade.StructureUpgrades;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Tela da Mobtrap: alterna entre Overworld, Nether e End/Raro sem spawnar entidades. */
public class MobTrapScreen extends AbstractContainerScreen<MobTrapMenu> {
    private static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");
    private Button modeButton;

    public MobTrapScreen(MobTrapMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageHeight = MobTrapMenu.INVENTORY_Y + 82;
        this.inventoryLabelY = MobTrapMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        modeButton = addRenderableWidget(SteampunkButton.brass(leftPos + 8, topPos + 18, 160, 16, modeLabel(), b -> {
            if (minecraft != null && minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, MobTrapMenu.BUTTON_CYCLE_MODE);
            }
        }));
    }

    private Component modeLabel() {
        int m = Math.floorMod(menu.getData(MobTrapBlockEntity.DATA_MODE), MobTrapBlockEntity.MODE_COUNT);
        return Component.translatable("golemmancy.screen.mobtrap.mode_" + m);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (modeButton != null) modeButton.setMessage(modeLabel());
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

        int bx = x + 16;
        int by = y + 38;
        int bw = 144;
        int bh = 7;
        graphics.fill(bx - 1, by - 1, bx + bw + 1, by + bh + 1, 0xFF5A3720);
        graphics.fill(bx, by, bx + bw, by + bh, 0xFF505050);
        int progress = menu.getData(MobTrapBlockEntity.DATA_PROGRESS);
        int total = Math.max(1, menu.getData(MobTrapBlockEntity.DATA_TOTAL));
        int fill = Math.clamp((int) ((long) progress * bw / total), 0, bw);
        int m = menu.getData(MobTrapBlockEntity.DATA_MODE);
        int color = m == MobTrapBlockEntity.MODE_END ? 0xFF8E24AA : (m == MobTrapBlockEntity.MODE_NETHER ? 0xFFD84315 : 0xFF43A047);
        if (fill > 0) graphics.fill(bx, by, bx + fill, by + bh, color);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        ScreenText.drawStationHeader(graphics, font, title,
                StationStatus.byId(menu.getData(MobTrapBlockEntity.DATA_STATUS)),
                imageWidth, titleLabelX, titleLabelY);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, SteampunkUi.TEXT_MUTED, false);

        int bx = imageWidth - 8;
        int mask = menu.getData(MobTrapBlockEntity.DATA_UPGRADES);
        if ((mask & StructureUpgrades.MASK_CRANK_ACTIVE) != 0) {
            String tag = "+50%";
            bx -= font.width(tag);
            graphics.drawString(font, tag, bx, 74, SteampunkUi.TEXT_OK, false);
            bx -= 4;
        }
        int m = Math.floorMod(menu.getData(MobTrapBlockEntity.DATA_MODE), MobTrapBlockEntity.MODE_COUNT);
        Component req = Component.translatable("golemmancy.screen.mobtrap.req_" + m);
        ScreenText.drawFitted(graphics, font, req, 8, 74, Math.max(30, bx - 8), SteampunkUi.TEXT_PRIMARY, false);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (ScreenText.renderHeaderTooltipIfTruncated(graphics, font, title,
                StationStatus.byId(menu.getData(MobTrapBlockEntity.DATA_STATUS)),
                leftPos, topPos, imageWidth, titleLabelX, titleLabelY, mouseX, mouseY)) {
            return;
        }
        super.renderTooltip(graphics, mouseX, mouseY);
    }
}
