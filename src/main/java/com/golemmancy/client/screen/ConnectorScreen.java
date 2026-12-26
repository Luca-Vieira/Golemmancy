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
        this.imageWidth = 182;
        this.imageHeight = ConnectorMenu.INVENTORY_Y + 86;
        this.inventoryLabelY = ConnectorMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        int x = leftPos;
        int y = topPos;
        modeButton = addRenderableWidget(SteampunkButton.brass(x + 7, y + 30, 80, 16, Component.empty(), b -> press(ConnectorMenu.BUTTON_MODE)).withTooltip(Component.translatable("golemmancy.screen.connector.mode.tooltip")));
        addRenderableWidget(SteampunkButton.brass(x + 89, y + 30, 80, 16, Component.translatable("golemmancy.screen.filter.clear"), b -> press(ConnectorMenu.BUTTON_CLEAR)));
        Component stepTip = Component.translatable("golemmancy.screen.connector.priority.tooltip");
        addRenderableWidget(SteampunkButton.brass(x + 115, y + 50, 16, 16, Component.literal("-"),
                        b -> press(Screen.hasShiftDown() ? ConnectorMenu.BUTTON_MINUS_10 : ConnectorMenu.BUTTON_MINUS))
                .withTooltip(stepTip));
        addRenderableWidget(SteampunkButton.brass(x + 153, y + 50, 16, 16, Component.literal("+"),
                        b -> press(Screen.hasShiftDown() ? ConnectorMenu.BUTTON_PLUS_10 : ConnectorMenu.BUTTON_PLUS))
                .withTooltip(stepTip));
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
        SteampunkUi.drawPanel(graphics, x, y, imageWidth, imageHeight, 14);
        for (var slot : menu.slots) {
            SteampunkUi.drawSlot(graphics, x + slot.x - 1, y + slot.y - 1);
        }
        // Os espaços do filtro são só desenho: um véu azulado diferencia dos espaços de verdade.
        for (int i = 0; i < StorageFilter.SLOTS; i++) {
            var slot = menu.slots.get(i);
            graphics.fill(x + slot.x, y + slot.y, x + slot.x + 16, y + slot.y + 16, 0x203070C0);
        }
        // Caixa do número da prioridade.
        graphics.fill(x + 132, y + 50, x + 152, y + 66, 0xFF1A1513);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        boolean linked = menu.getNetworkPos().isPresent();
        ScreenText.drawHeader(graphics, font, title,
                Component.translatable(linked ? "golemmancy.screen.connector.state.linked" : "golemmancy.screen.connector.state.loose"),
                linked ? SteampunkUi.TEXT_OK : SteampunkUi.TEXT_WARN, imageWidth, titleLabelX, titleLabelY);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, SteampunkUi.TEXT_MUTED, false);
        Component status = menu.getNetworkPos()
                .map(pos -> Component.translatable("golemmancy.screen.connector.linked", pos.toShortString()))
                .orElseGet(() -> Component.translatable("golemmancy.screen.connector.unlinked", StorageNetworks.RANGE));
        ScreenText.drawFitted(graphics, font, status, 8, 18, imageWidth - 16, SteampunkUi.TEXT_MUTED, false);
        graphics.drawString(font, Component.translatable("golemmancy.screen.connector.priority"), 8, 54, SteampunkUi.TEXT_PRIMARY, false);
        String value = String.valueOf(menu.getPriority());
        graphics.drawString(font, value, 142 - font.width(value) / 2, 54, 0xFFFFFF, true);
        Component hint = Component.translatable(menu.isDeny() ? "golemmancy.screen.connector.hint.deny"
                : "golemmancy.screen.connector.hint.allow");
        graphics.drawString(font, Component.translatable("golemmancy.screen.connector.filter"), 8, ConnectorMenu.FILTER_Y - 10, SteampunkUi.TEXT_MUTED, false);
        ScreenText.drawHelp(this, graphics, font, hint, imageWidth - 17, ConnectorMenu.FILTER_Y - 11, leftPos, topPos, mouseX, mouseY);
    }
}
