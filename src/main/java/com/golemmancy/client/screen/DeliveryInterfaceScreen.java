package com.golemmancy.client.screen;

import com.golemmancy.storage.DeliveryInterfaceBlockEntity;
import com.golemmancy.storage.DeliveryInterfaceMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Tela da Interface de Entrega: pedidos contínuos (fantasma), meta de estoque, Entrada e Saída. */
public class DeliveryInterfaceScreen extends AbstractContainerScreen<DeliveryInterfaceMenu> {
    private static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");
    private Button amountButton;

    public DeliveryInterfaceScreen(DeliveryInterfaceMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageHeight = DeliveryInterfaceMenu.INVENTORY_Y + 82;
        this.inventoryLabelY = DeliveryInterfaceMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        amountButton = addRenderableWidget(Button.builder(amountLabel(), b -> {
            if (minecraft != null && minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, DeliveryInterfaceMenu.BUTTON_CYCLE_AMOUNT);
            }
        }).bounds(leftPos + 120, topPos + DeliveryInterfaceMenu.GHOST_Y - 1, 48, 18).build());
    }

    private Component amountLabel() {
        int amt = Math.max(16, menu.getData(DeliveryInterfaceBlockEntity.DATA_TARGET_AMOUNT));
        return Component.translatable("golemmancy.screen.delivery.keep", amt);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (amountButton != null) amountButton.setMessage(amountLabel());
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

        for (int i = 0; i < menu.slots.size(); i++) {
            var slot = menu.slots.get(i);
            graphics.blitSprite(SLOT_SPRITE, x + slot.x - 1, y + slot.y - 1, 18, 18);
            if (i < DeliveryInterfaceMenu.INPUT_START) {
                graphics.renderOutline(x + slot.x - 1, y + slot.y - 1, 18, 18, 0xFFC8A040);
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        boolean linked = menu.getData(DeliveryInterfaceBlockEntity.DATA_LINKED) != 0;
        Component status = Component.translatable(linked
                ? "golemmancy.screen.delivery.linked"
                : "golemmancy.screen.delivery.unlinked");
        String fittedStatus = ScreenText.fit(font, status.getString(), 68);
        int statusX = imageWidth - 8 - font.width(fittedStatus);
        ScreenText.drawFitted(graphics, font, title, titleLabelX, titleLabelY,
                Math.max(40, statusX - titleLabelX - 4), 0x404040, false);
        graphics.drawString(font, fittedStatus, statusX, titleLabelY, linked ? 0x2E7D32 : 0xAA2222, false);

        ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.delivery.requests"),
                8, 15, 110, 0x555555, false);
        ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.delivery.input"),
                8, 46, imageWidth - 16, 0x404040, false);
        ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.delivery.output"),
                8, 78, imageWidth - 16, 0x404040, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
