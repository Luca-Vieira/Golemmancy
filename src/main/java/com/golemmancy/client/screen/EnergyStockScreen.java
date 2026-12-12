package com.golemmancy.client.screen;

import com.golemmancy.structure.stock.EnergyStockBlockEntity;
import com.golemmancy.structure.stock.EnergyStockMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Tela de configuração do Estoque de Energia / RF: mostra carga, taxa e botão do modo de fluxo para golems. */
public class EnergyStockScreen extends AbstractContainerScreen<EnergyStockMenu> {
    private static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");
    private static final int BAR_X = 16;
    private static final int BAR_Y = 26;
    private static final int BAR_W = 144;
    private static final int BAR_H = 12;

    private Button modeButton;

    public EnergyStockScreen(EnergyStockMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageHeight = 166;
        this.inventoryLabelY = 72;
    }

    @Override
    protected void init() {
        super.init();
        this.modeButton = addRenderableWidget(Button.builder(modeLabel(), b -> {
            if (minecraft != null && minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0);
            }
        }).bounds(leftPos + 16, topPos + 50, 144, 16).build());
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (modeButton != null) modeButton.setMessage(modeLabel());
    }

    private Component modeLabel() {
        EnergyStockBlockEntity.TransferMode mode = menu.getTransferMode();
        String key = switch (mode) {
            case BOTH -> "golemmancy.screen.energy_stock.mode.both";
            case INPUT_ONLY -> "golemmancy.screen.energy_stock.mode.input";
            case OUTPUT_ONLY -> "golemmancy.screen.energy_stock.mode.output";
        };
        return Component.translatable(key);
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

        int bx = x + BAR_X;
        int by = y + BAR_Y;
        graphics.fill(bx - 1, by - 1, bx + BAR_W + 1, by + BAR_H + 1, 0xFF373737);
        graphics.fill(bx, by, bx + BAR_W, by + BAR_H, 0xFF555555);

        int energy = menu.getEnergy();
        int cap = Math.max(1, menu.getCapacity());
        int fill = Math.clamp((int) ((long) energy * BAR_W / cap), 0, BAR_W);
        if (fill > 0) {
            graphics.fill(bx, by, bx + fill, by + BAR_H, 0xFFD43B2C);
            graphics.fill(bx, by, bx + fill, by + 3, 0xFFFF7A48);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        ScreenText.drawFitted(graphics, font, title, titleLabelX, titleLabelY, imageWidth - 16, 0x404040, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);

        int energy = menu.getEnergy();
        int cap = Math.max(1, menu.getCapacity());
        int pct = Math.clamp((int) Math.round(energy * 100.0 / cap), 0, 100);

        String pctStr = pct + "%";
        int pctX = BAR_X + BAR_W - font.width(pctStr);
        graphics.drawString(font, pctStr, pctX, BAR_Y - 9, 0x404040, false);
        ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.energy_stock.stored", energy, cap),
                BAR_X, BAR_Y - 9, pctX - BAR_X - 4, 0x404040, false);

        ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.energy_stock.io", menu.getMaxTransfer()),
                8, BAR_Y + BAR_H + 3, imageWidth - 16, 0x555555, false);
    }
}
