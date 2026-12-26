package com.golemmancy.client.screen;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.mobtrap.MobTrapBlockEntity;
import com.golemmancy.structure.mobtrap.MobTrapMenu;
import com.golemmancy.structure.upgrade.StructureUpgrades;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Tela da Mobtrap em tema Steampunk com menu suspenso listando Overworld, Nether e End/Raro. */
public class MobTrapScreen extends AbstractContainerScreen<MobTrapMenu> {
    private SteampunkButton modeButton;
    @Nullable private SteampunkDropdown dropdown;

    public MobTrapScreen(MobTrapMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 182;
        this.imageHeight = MobTrapMenu.INVENTORY_Y + 86;
        this.inventoryLabelY = MobTrapMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        dropdown = null;
        modeButton = addRenderableWidget(SteampunkButton.brass(leftPos + 8, topPos + 19, imageWidth - 16, 16,
                modeLabel(), b -> toggleDropdown()));
    }

    private int currentMode() {
        return Math.floorMod(menu.getData(MobTrapBlockEntity.DATA_MODE), MobTrapBlockEntity.MODE_COUNT);
    }

    private Component modeLabel() {
        return SteampunkDropdown.selectLabel(
                Component.translatable("golemmancy.screen.mobtrap.mode_" + currentMode()), dropdown != null);
    }

    private void toggleDropdown() {
        if (dropdown != null) {
            dropdown = null;
            return;
        }
        int cur = currentMode();
        List<SteampunkDropdown.Option> opts = new ArrayList<>();
        for (int i = 0; i < MobTrapBlockEntity.MODE_COUNT; i++) {
            opts.add(new SteampunkDropdown.Option(
                    Component.translatable("golemmancy.screen.mobtrap.mode_" + i),
                    Component.translatable("golemmancy.screen.mobtrap.req_" + i)));
        }
        dropdown = new SteampunkDropdown(leftPos + 8, topPos + 19, 16, imageWidth - 16,
                width, height, opts, cur, target -> {
                    dropdown = null;
                    SteampunkDropdown.sendCycleClicks(minecraft, menu.containerId,
                            MobTrapMenu.BUTTON_CYCLE_MODE, cur, target, MobTrapBlockEntity.MODE_COUNT);
                });
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (dropdown != null) {
            if (dropdown.mouseClicked(mouseX, mouseY, button)) return true;
            dropdown = null;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (dropdown != null && dropdown.mouseScrolled(mouseX, mouseY, scrollY)) return true;
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (modeButton != null) {
            modeButton.setSelected(dropdown != null);
            modeButton.setMessage(modeLabel());
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        if (dropdown != null) {
            dropdown.render(graphics, font, mouseX, mouseY);
            return;
        }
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

        int progress = menu.getData(MobTrapBlockEntity.DATA_PROGRESS);
        int total = Math.max(1, menu.getData(MobTrapBlockEntity.DATA_TOTAL));
        int m = currentMode();
        int cTop = m == MobTrapBlockEntity.MODE_END ? 0xFFC85AE0 : (m == MobTrapBlockEntity.MODE_NETHER ? 0xFFFF7A3B : 0xFF66D46B);
        int cBot = m == MobTrapBlockEntity.MODE_END ? 0xFF7B1F94 : (m == MobTrapBlockEntity.MODE_NETHER ? 0xFFB8330F : 0xFF2B7A30);
        SteampunkUi.drawHorizontalBar(graphics, x + 16, y + 39, imageWidth - 32, 7,
                (float) progress / total, cTop, cBot);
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
            bx = SteampunkUi.drawBadgeRight(graphics, font, "+50%", bx, 73, SteampunkUi.TEXT_OK);
        }
        Component req = Component.translatable("golemmancy.screen.mobtrap.req_" + currentMode());
        ScreenText.drawFitted(graphics, font, req, 8, 73, Math.max(30, bx - 8), SteampunkUi.TEXT_MUTED, false);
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
