package com.golemmancy.client.screen;

import com.golemmancy.storage.ConnectorMenu;
import com.golemmancy.storage.StorageFilter;
import com.golemmancy.storage.StorageNetworks;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Tela do conector: a rede, o filtro (permitir/bloquear) e a prioridade. */
public class ConnectorScreen extends AbstractContainerScreen<ConnectorMenu> {
    private static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");

    private Button modeButton;

    public ConnectorScreen(ConnectorMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageHeight = ConnectorMenu.INVENTORY_Y + 82;
        this.inventoryLabelY = ConnectorMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        int x = leftPos;
        int y = topPos;
        modeButton = addRenderableWidget(Button.builder(Component.empty(), b -> press(ConnectorMenu.BUTTON_MODE))
                .bounds(x + 7, y + 30, 80, 16)
                .tooltip(Tooltip.create(Component.translatable("golemmancy.screen.connector.mode.tooltip"))).build());
        addRenderableWidget(Button.builder(Component.translatable("golemmancy.screen.filter.clear"), b -> press(ConnectorMenu.BUTTON_CLEAR))
                .bounds(x + 89, y + 30, 80, 16).build());
        Tooltip step = Tooltip.create(Component.translatable("golemmancy.screen.connector.priority.tooltip"));
        addRenderableWidget(Button.builder(Component.literal("-"),
                        b -> press(Screen.hasShiftDown() ? ConnectorMenu.BUTTON_MINUS_10 : ConnectorMenu.BUTTON_MINUS))
                .bounds(x + 115, y + 50, 16, 16).tooltip(step).build());
        addRenderableWidget(Button.builder(Component.literal("+"),
                        b -> press(Screen.hasShiftDown() ? ConnectorMenu.BUTTON_PLUS_10 : ConnectorMenu.BUTTON_PLUS))
                .bounds(x + 153, y + 50, 16, 16).tooltip(step).build());
        refreshButtons();
    }

    private void press(int id) {
        if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    private void refreshButtons() {
        modeButton.setMessage(Component.translatable(menu.isDeny() ? "golemmancy.screen.filter.deny" : "golemmancy.screen.filter.allow"));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        refreshButtons();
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
        // Os espaços do filtro são só desenho: um véu azulado diferencia dos espaços de verdade.
        for (int i = 0; i < StorageFilter.SLOTS; i++) {
            var slot = menu.slots.get(i);
            graphics.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, 0x203070C0);
        }
        // Caixa do número da prioridade.
        graphics.fill(x + 132, y + 50, x + 152, y + 66, 0xFF8B8B8B);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        Component status = menu.getNetworkPos()
                .map(pos -> Component.translatable("golemmancy.screen.connector.linked", pos.toShortString()))
                .orElseGet(() -> Component.translatable("golemmancy.screen.connector.unlinked", StorageNetworks.RANGE));
        graphics.drawString(font, font.plainSubstrByWidth(status.getString(), imageWidth - 16), 8, 18, 0x606060, false);
        graphics.drawString(font, Component.translatable("golemmancy.screen.connector.priority"), 8, 54, 0x404040, false);
        String value = String.valueOf(menu.getPriority());
        graphics.drawString(font, value, 142 - font.width(value) / 2, 54, 0xFFFFFF, true);
        Component hint = Component.translatable(menu.isDeny() ? "golemmancy.screen.connector.hint.deny"
                : "golemmancy.screen.connector.hint.allow");
        graphics.drawString(font, font.plainSubstrByWidth(hint.getString(), imageWidth - 16), 8, ConnectorMenu.FILTER_Y - 10, 0x606060, false);
    }
}
