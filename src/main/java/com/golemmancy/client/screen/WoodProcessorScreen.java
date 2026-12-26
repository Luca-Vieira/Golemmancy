package com.golemmancy.client.screen;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.upgrade.StructureUpgrades;
import com.golemmancy.structure.wood.WoodProcessorBlockEntity;
import com.golemmancy.structure.wood.WoodProcessorMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Tela do Processador de Madeira em tema Steampunk com menu suspenso de seleção de corte. */
public class WoodProcessorScreen extends AbstractContainerScreen<WoodProcessorMenu> {
    private SteampunkButton modeButton;
    @Nullable private SteampunkDropdown dropdown;

    public WoodProcessorScreen(WoodProcessorMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 182;
        this.imageHeight = WoodProcessorMenu.INVENTORY_Y + 86;
        this.inventoryLabelY = WoodProcessorMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        dropdown = null;
        modeButton = addRenderableWidget(SteampunkButton.brass(leftPos + 8, topPos + 19, imageWidth - 16, 16,
                modeLabel(), b -> toggleDropdown()));
    }

    private int currentMode() {
        return Math.floorMod(menu.getData(WoodProcessorBlockEntity.DATA_MODE), WoodProcessorBlockEntity.MODE_COUNT);
    }

    private Component modeLabel() {
        return SteampunkDropdown.selectLabel(
                Component.translatable("golemmancy.screen.wood.mode_" + currentMode()), dropdown != null);
    }

    private void toggleDropdown() {
        if (dropdown != null) {
            dropdown = null;
            return;
        }
        int cur = currentMode();
        List<SteampunkDropdown.Option> opts = new ArrayList<>();
        for (int i = 0; i < WoodProcessorBlockEntity.MODE_COUNT; i++) {
            opts.add(new SteampunkDropdown.Option(
                    Component.translatable("golemmancy.screen.wood.mode_" + i), null));
        }
        dropdown = new SteampunkDropdown(leftPos + 8, topPos + 19, 16, imageWidth - 16,
                width, height, opts, cur, target -> {
                    dropdown = null;
                    SteampunkDropdown.sendCycleClicks(minecraft, menu.containerId,
                            WoodProcessorMenu.BUTTON_CYCLE_MODE, cur, target, WoodProcessorBlockEntity.MODE_COUNT);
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

        if (!menu.slots.get(0).hasItem()) {
            int sx = x + WoodProcessorMenu.INPUT_X;
            int sy = y + WoodProcessorMenu.SLOTS_Y;
            graphics.renderFakeItem(new ItemStack(Items.OAK_LOG), sx, sy);
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 200);
            graphics.fill(sx, sy, sx + 16, sy + 16, 0x90201A17);
            graphics.pose().popPose();
        }

        int progress = menu.getData(WoodProcessorBlockEntity.DATA_PROGRESS);
        int total = Math.max(1, menu.getData(WoodProcessorBlockEntity.DATA_TOTAL));
        SteampunkUi.drawHorizontalBar(graphics, x + 54, y + WoodProcessorMenu.SLOTS_Y + 4, 50, 8,
                (float) progress / total, 0xFFD99A4E, 0xFF8D5A2B);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        ScreenText.drawStationHeader(graphics, font, title,
                StationStatus.byId(menu.getData(WoodProcessorBlockEntity.DATA_STATUS)),
                imageWidth, titleLabelX, titleLabelY);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, SteampunkUi.TEXT_MUTED, false);

        int bx = imageWidth - 8;
        int mask = menu.getData(WoodProcessorBlockEntity.DATA_UPGRADES);
        if ((mask & StructureUpgrades.MASK_CRANK_ACTIVE) != 0) {
            bx = SteampunkUi.drawBadgeRight(graphics, font, "+50%", bx, 69, SteampunkUi.TEXT_OK);
        }
        if ((mask & StructureUpgrades.MASK_ENERGY) != 0) {
            bx = SteampunkUi.drawBadgeRight(graphics, font, "RF", bx, 69, SteampunkUi.TEXT_ERR);
        }
        ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.wood.hint"),
                8, 69, Math.max(30, bx - 8), SteampunkUi.TEXT_MUTED, false);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (ScreenText.renderHeaderTooltipIfTruncated(graphics, font, title,
                StationStatus.byId(menu.getData(WoodProcessorBlockEntity.DATA_STATUS)),
                leftPos, topPos, imageWidth, titleLabelX, titleLabelY, mouseX, mouseY)) {
            return;
        }
        super.renderTooltip(graphics, mouseX, mouseY);
    }
}
