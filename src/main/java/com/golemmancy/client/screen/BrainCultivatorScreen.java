package com.golemmancy.client.screen;

import java.util.List;

import javax.annotation.Nullable;

import com.golemmancy.registry.ModItems;
import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.brain.BrainCultivatorBlockEntity;
import com.golemmancy.structure.brain.BrainCultivatorMenu;
import com.golemmancy.structure.upgrade.StructureUpgrades;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Tela do Cultivador de Cérebros em tema Steampunk com menu suspenso Simples / Avançado. */
public class BrainCultivatorScreen extends AbstractContainerScreen<BrainCultivatorMenu> {
    private static final int TANK_X = 92;
    private static final int TANK_Y = 69;
    private static final int TANK_W = 80;
    private SteampunkButton modeButton;
    @Nullable private SteampunkDropdown dropdown;

    public BrainCultivatorScreen(BrainCultivatorMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 182;
        this.imageHeight = BrainCultivatorMenu.INVENTORY_Y + 86;
        this.inventoryLabelY = BrainCultivatorMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        dropdown = null;
        modeButton = addRenderableWidget(SteampunkButton.brass(leftPos + 8, topPos + 19, imageWidth - 16, 16,
                modeLabel(), b -> toggleDropdown()));
    }

    private int currentMode() {
        return menu.getData(BrainCultivatorBlockEntity.DATA_MODE) == BrainCultivatorBlockEntity.MODE_ADVANCED ? 1 : 0;
    }

    private Component modeLabel() {
        boolean adv = currentMode() == 1;
        return SteampunkDropdown.selectLabel(
                Component.translatable(adv ? "golemmancy.screen.brain.mode_advanced"
                        : "golemmancy.screen.brain.mode_simple"),
                dropdown != null);
    }

    private void toggleDropdown() {
        if (dropdown != null) {
            dropdown = null;
            return;
        }
        int cur = currentMode();
        List<SteampunkDropdown.Option> opts = List.of(
                new SteampunkDropdown.Option(
                        Component.translatable("golemmancy.screen.brain.mode_simple"),
                        Component.translatable("golemmancy.screen.brain.req_simple")),
                new SteampunkDropdown.Option(
                        Component.translatable("golemmancy.screen.brain.mode_advanced"),
                        Component.translatable("golemmancy.screen.brain.req_advanced"))
        );
        dropdown = new SteampunkDropdown(leftPos + 8, topPos + 19, 16, imageWidth - 16,
                width, height, opts, cur, target -> {
                    dropdown = null;
                    if (target != cur && minecraft != null && minecraft.gameMode != null) {
                        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, BrainCultivatorMenu.BUTTON_TOGGLE_MODE);
                    }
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

        boolean adv = currentMode() == 1;
        ItemStack[] ghosts = adv
                ? new ItemStack[] {new ItemStack(ModItems.SIMPLE_BRAIN.get(), 1), new ItemStack(Items.DIAMOND, 2), new ItemStack(Items.GLOWSTONE_DUST, 4)}
                : new ItemStack[] {new ItemStack(Items.PAPER, 4), new ItemStack(Items.REDSTONE, 4), new ItemStack(Items.GOLD_INGOT, 2)};
        for (int i = 0; i < 3; i++) {
            if (!menu.slots.get(i).hasItem()) {
                int sx = x + BrainCultivatorMenu.INPUT_X + i * 20;
                int sy = y + BrainCultivatorMenu.INPUT_Y;
                graphics.renderFakeItem(ghosts[i], sx, sy);
                graphics.pose().pushPose();
                graphics.pose().translate(0, 0, 200);
                graphics.fill(sx, sy, sx + 16, sy + 16, 0x90201A17);
                graphics.pose().popPose();
            }
        }

        // Balde vazio fantasma na saída de baldes e o tanque de suco.
        if (!menu.slots.get(BrainCultivatorBlockEntity.BUCKET_IN_SLOT).hasItem()) {
            int sx = x + BrainCultivatorMenu.BUCKET_IN_X;
            int sy = y + BrainCultivatorMenu.BUCKET_Y;
            graphics.renderFakeItem(new ItemStack(ModItems.JUICE_BUCKET.get()), sx, sy);
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 200);
            graphics.fill(sx, sy, sx + 16, sy + 16, 0x90201A17);
            graphics.pose().popPose();
        }
        SteampunkUi.drawArrow(graphics, x + BrainCultivatorMenu.BUCKET_IN_X + 19, y + BrainCultivatorMenu.BUCKET_Y + 1, 0F);
        int mb = menu.getData(BrainCultivatorBlockEntity.DATA_TANK_MB);
        SteampunkUi.drawHorizontalBar(graphics, x + TANK_X, y + TANK_Y, TANK_W, 10,
                (float) mb / BrainCultivatorBlockEntity.TANK_CAPACITY, 0xFFF2C94C, 0xFFC9952A);

        int progress = menu.getData(BrainCultivatorBlockEntity.DATA_PROGRESS);
        int total = Math.max(1, menu.getData(BrainCultivatorBlockEntity.DATA_TOTAL));
        SteampunkUi.drawArrow(graphics, x + 90 + (38 - SteampunkUi.ARROW_W) / 2, y + BrainCultivatorMenu.INPUT_Y + 4 - 3, (float) progress / total);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        ScreenText.drawStationHeader(graphics, font, title,
                StationStatus.byId(menu.getData(BrainCultivatorBlockEntity.DATA_STATUS)),
                imageWidth, titleLabelX, titleLabelY);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, SteampunkUi.TEXT_MUTED, false);

        boolean adv = currentMode() == 1;
        Component req = Component.translatable(adv ? "golemmancy.screen.brain.req_advanced"
                : "golemmancy.screen.brain.req_simple");

        int bx = imageWidth - 8;
        if (menu.getData(BrainCultivatorBlockEntity.DATA_BENCH_BONUS) != 0) {
            bx = SteampunkUi.drawBadgeRight(graphics, font, "+50% Pesq", bx, 92, SteampunkUi.TEXT_OK);
        }
        int mask = menu.getData(BrainCultivatorBlockEntity.DATA_UPGRADES);
        if ((mask & StructureUpgrades.MASK_CRANK_ACTIVE) != 0) {
            bx = SteampunkUi.drawBadgeRight(graphics, font, "+50%", bx, 92, SteampunkUi.TEXT_OK);
        }
        ScreenText.drawFitted(graphics, font, req, 8, 92, Math.max(30, bx - 8), SteampunkUi.TEXT_INFO, false);
        int mb = menu.getData(BrainCultivatorBlockEntity.DATA_TANK_MB);
        ScreenText.drawCenteredFitted(graphics, font, Component.translatable("golemmancy.screen.brain.tank", mb,
                BrainCultivatorBlockEntity.TANK_CAPACITY), TANK_X + TANK_W / 2, TANK_Y - 10, TANK_W + 8, SteampunkUi.TEXT_MUTED, false);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (ScreenText.renderHeaderTooltipIfTruncated(graphics, font, title,
                StationStatus.byId(menu.getData(BrainCultivatorBlockEntity.DATA_STATUS)),
                leftPos, topPos, imageWidth, titleLabelX, titleLabelY, mouseX, mouseY)) {
            return;
        }
        super.renderTooltip(graphics, mouseX, mouseY);
    }
}
