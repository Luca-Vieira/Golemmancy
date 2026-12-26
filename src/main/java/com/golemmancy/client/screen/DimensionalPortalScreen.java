package com.golemmancy.client.screen;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.portal.DimensionalPortalBlockEntity;
import com.golemmancy.structure.portal.DimensionalPortalMenu;
import com.golemmancy.structure.upgrade.StructureUpgrades;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Tela do Portal Dimensional (§8.4) em tema Steampunk com menu suspenso para Nível 1 / 2 / 3. */
public class DimensionalPortalScreen extends AbstractContainerScreen<DimensionalPortalMenu> {
    private SteampunkButton tierButton;
    @Nullable private SteampunkDropdown dropdown;

    public DimensionalPortalScreen(DimensionalPortalMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 182;
        this.imageHeight = DimensionalPortalMenu.INVENTORY_Y + 86;
        this.inventoryLabelY = DimensionalPortalMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        dropdown = null;
        tierButton = addRenderableWidget(SteampunkButton.brass(leftPos + 8, topPos + 19, imageWidth - 16, 16,
                tierLabel(), b -> toggleDropdown()));
    }

    private int currentTier() {
        return Math.clamp(menu.getData(DimensionalPortalBlockEntity.DATA_TIER), 1, 3);
    }

    private Component tierLabel() {
        return SteampunkDropdown.selectLabel(
                Component.translatable("golemmancy.screen.portal.tier_" + currentTier()), dropdown != null);
    }

    private void toggleDropdown() {
        if (dropdown != null) {
            dropdown = null;
            return;
        }
        int cur = currentTier() - 1;
        List<SteampunkDropdown.Option> opts = new ArrayList<>();
        for (int t = 1; t <= 3; t++) {
            opts.add(new SteampunkDropdown.Option(
                    Component.translatable("golemmancy.screen.portal.tier_" + t),
                    Component.translatable("golemmancy.screen.portal.req_" + t)));
        }
        dropdown = new SteampunkDropdown(leftPos + 8, topPos + 19, 16, imageWidth - 16,
                width, height, opts, cur, target -> {
                    dropdown = null;
                    SteampunkDropdown.sendCycleClicks(minecraft, menu.containerId,
                            DimensionalPortalMenu.BUTTON_CYCLE_TIER, cur, target, 3);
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
    protected void containerTick() {
        super.containerTick();
        if (tierButton != null) {
            tierButton.setSelected(dropdown != null);
            tierButton.setMessage(tierLabel());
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
            int sx = x + DimensionalPortalMenu.INPUT_X;
            int sy = y + DimensionalPortalMenu.INPUT_Y;
            graphics.renderFakeItem(new ItemStack(Items.ROTTEN_FLESH), sx, sy);
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 200);
            graphics.fill(sx, sy, sx + 16, sy + 16, 0x90201A17);
            graphics.pose().popPose();
        }

        int progress = menu.getData(DimensionalPortalBlockEntity.DATA_PROGRESS);
        int total = Math.max(1, menu.getData(DimensionalPortalBlockEntity.DATA_TOTAL));
        int tier = currentTier();
        int cTop = tier >= 3 ? 0xFFE6487E : (tier == 2 ? 0xFFC572F5 : 0xFF9C72E6);
        int cBot = tier >= 3 ? 0xFF8C143E : (tier == 2 ? 0xFF6B2CA8 : 0xFF4D2E8C);
        SteampunkUi.drawHorizontalBar(graphics, x + 50, y + 48, imageWidth - 62, 8,
                (float) progress / total, cTop, cBot);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        ScreenText.drawStationHeader(graphics, font, title,
                StationStatus.byId(menu.getData(DimensionalPortalBlockEntity.DATA_STATUS)),
                imageWidth, titleLabelX, titleLabelY);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, SteampunkUi.TEXT_MUTED, false);

        int blobs = menu.getData(DimensionalPortalBlockEntity.DATA_ACTIVE_BLOBS);
        int kills = menu.getData(DimensionalPortalBlockEntity.DATA_KILLS);
        Component stats = Component.translatable("golemmancy.screen.portal.stats",
                blobs, DimensionalPortalBlockEntity.MAX_ACTIVE_BLOBS, kills);
        ScreenText.drawFitted(graphics, font, stats, 50, 60, imageWidth - 58, SteampunkUi.TEXT_PRIMARY, false);

        Component req = Component.translatable("golemmancy.screen.portal.req_" + currentTier());
        int bx = imageWidth - 8;
        int mask = menu.getData(DimensionalPortalBlockEntity.DATA_UPGRADES);
        if ((mask & StructureUpgrades.MASK_CRANK_ACTIVE) != 0) {
            bx = SteampunkUi.drawBadgeRight(graphics, font, "+50%", bx, 74, SteampunkUi.TEXT_OK);
        }
        ScreenText.drawFitted(graphics, font, req, 8, 74, Math.max(30, bx - 8), SteampunkUi.TEXT_ACCENT, false);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (ScreenText.renderHeaderTooltipIfTruncated(graphics, font, title,
                StationStatus.byId(menu.getData(DimensionalPortalBlockEntity.DATA_STATUS)),
                leftPos, topPos, imageWidth, titleLabelX, titleLabelY, mouseX, mouseY)) {
            return;
        }
        super.renderTooltip(graphics, mouseX, mouseY);
    }
}
