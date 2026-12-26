package com.golemmancy.client.screen;

import java.util.List;

import javax.annotation.Nullable;

import com.golemmancy.structure.stock.EnergyStockBlockEntity;
import com.golemmancy.structure.stock.EnergyStockMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Tela do Estoque de Energia / RF em tema Steampunk com menu suspenso para o modo de fluxo. */
public class EnergyStockScreen extends AbstractContainerScreen<EnergyStockMenu> {
    private static final int BAR_X = 16;
    private static final int BAR_Y = 30;
    private static final int BAR_W = 150;
    private static final int BAR_H = 12;

    private SteampunkButton modeButton;
    @Nullable private SteampunkDropdown dropdown;

    public EnergyStockScreen(EnergyStockMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 182;
        this.imageHeight = 172;
        this.inventoryLabelY = 72;
    }

    @Override
    protected void init() {
        super.init();
        dropdown = null;
        this.modeButton = addRenderableWidget(SteampunkButton.brass(
                leftPos + 16, topPos + 50, BAR_W, 16, modeLabel(), b -> toggleDropdown()));
    }

    private Component modeLabel() {
        EnergyStockBlockEntity.TransferMode mode = menu.getTransferMode();
        String key = switch (mode) {
            case BOTH -> "golemmancy.screen.energy_stock.mode.both";
            case INPUT_ONLY -> "golemmancy.screen.energy_stock.mode.input";
            case OUTPUT_ONLY -> "golemmancy.screen.energy_stock.mode.output";
        };
        return SteampunkDropdown.selectLabel(Component.translatable(key), dropdown != null);
    }

    private void toggleDropdown() {
        if (dropdown != null) {
            dropdown = null;
            return;
        }
        int cur = menu.getTransferMode().ordinal();
        List<SteampunkDropdown.Option> opts = List.of(
                new SteampunkDropdown.Option(Component.translatable("golemmancy.screen.energy_stock.mode.both"), null),
                new SteampunkDropdown.Option(Component.translatable("golemmancy.screen.energy_stock.mode.input"), null),
                new SteampunkDropdown.Option(Component.translatable("golemmancy.screen.energy_stock.mode.output"), null)
        );
        dropdown = new SteampunkDropdown(leftPos + 16, topPos + 50, 16, BAR_W,
                width, height, opts, cur, target -> {
                    dropdown = null;
                    SteampunkDropdown.sendCycleClicks(minecraft, menu.containerId, 0, cur, target, 3);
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

        int energy = menu.getEnergy();
        int cap = Math.max(1, menu.getCapacity());
        SteampunkUi.drawHorizontalBar(graphics, x + BAR_X, y + BAR_Y, BAR_W, BAR_H,
                (float) energy / cap, 0xFFFF7A48, 0xFFB82B1E);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        ScreenText.drawFitted(graphics, font, title, titleLabelX, titleLabelY, imageWidth - 16, SteampunkUi.TEXT_TITLE, true);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, SteampunkUi.TEXT_MUTED, false);

        int energy = menu.getEnergy();
        int cap = Math.max(1, menu.getCapacity());
        int pct = Math.clamp((int) Math.round(energy * 100.0 / cap), 0, 100);
        String pctStr = pct + "%";
        int pctX = BAR_X + BAR_W - font.width(pctStr);
        graphics.drawString(font, pctStr, pctX, BAR_Y - 10, SteampunkUi.TEXT_TITLE, false);
        ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.energy_stock.stored", energy, cap),
                BAR_X, BAR_Y - 10, pctX - BAR_X - 4, SteampunkUi.TEXT_PRIMARY, false);
    }
}
