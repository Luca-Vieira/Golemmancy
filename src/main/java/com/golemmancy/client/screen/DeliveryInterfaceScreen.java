package com.golemmancy.client.screen;

import java.util.List;

import javax.annotation.Nullable;

import com.golemmancy.storage.DeliveryInterfaceBlockEntity;
import com.golemmancy.storage.DeliveryInterfaceMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Tela da Interface de Entrega em tema Steampunk com menu suspenso para a meta de estoque (16/32/64). */
public class DeliveryInterfaceScreen extends AbstractContainerScreen<DeliveryInterfaceMenu> {
    private static final int[] AMOUNTS = {16, 32, 64};

    private SteampunkButton amountButton;
    @Nullable private SteampunkDropdown dropdown;

    public DeliveryInterfaceScreen(DeliveryInterfaceMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 182;
        this.imageHeight = DeliveryInterfaceMenu.INVENTORY_Y + 86;
        this.inventoryLabelY = DeliveryInterfaceMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        dropdown = null;
        amountButton = addRenderableWidget(SteampunkButton.brass(
                leftPos + 120, topPos + DeliveryInterfaceMenu.GHOST_Y - 1, 54, 18,
                amountLabel(), b -> toggleDropdown()));
    }

    private int currentAmountIndex() {
        int amt = menu.getData(DeliveryInterfaceBlockEntity.DATA_TARGET_AMOUNT);
        for (int i = 0; i < AMOUNTS.length; i++) {
            if (AMOUNTS[i] == amt) return i;
        }
        return 0;
    }

    private Component amountLabel() {
        int amt = Math.max(16, menu.getData(DeliveryInterfaceBlockEntity.DATA_TARGET_AMOUNT));
        return SteampunkDropdown.selectLabel(Component.translatable("golemmancy.screen.delivery.keep", amt),
                dropdown != null);
    }

    private void toggleDropdown() {
        if (dropdown != null) {
            dropdown = null;
            return;
        }
        int cur = currentAmountIndex();
        List<SteampunkDropdown.Option> opts = List.of(
                new SteampunkDropdown.Option(Component.translatable("golemmancy.screen.delivery.keep", 16), null),
                new SteampunkDropdown.Option(Component.translatable("golemmancy.screen.delivery.keep", 32), null),
                new SteampunkDropdown.Option(Component.translatable("golemmancy.screen.delivery.keep", 64), null)
        );
        dropdown = new SteampunkDropdown(leftPos + 100, topPos + DeliveryInterfaceMenu.GHOST_Y - 1, 18, 76,
                width, height, opts, cur, target -> {
                    dropdown = null;
                    SteampunkDropdown.sendCycleClicks(minecraft, menu.containerId,
                            DeliveryInterfaceMenu.BUTTON_CYCLE_AMOUNT, cur, target, AMOUNTS.length);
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
        if (amountButton != null) {
            amountButton.setSelected(dropdown != null);
            amountButton.setMessage(amountLabel());
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        SteampunkUi.drawPanel(graphics, x, y, imageWidth, imageHeight, 14);

        for (int i = 0; i < menu.slots.size(); i++) {
            var slot = menu.slots.get(i);
            if (i < DeliveryInterfaceMenu.INPUT_START) {
                SteampunkUi.drawGoldSlot(graphics, x + slot.x - 1, y + slot.y - 1);
            } else {
                SteampunkUi.drawSlot(graphics, x + slot.x - 1, y + slot.y - 1);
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
                Math.max(40, statusX - titleLabelX - 4), SteampunkUi.TEXT_TITLE, true);
        graphics.drawString(font, fittedStatus, statusX, titleLabelY,
                linked ? SteampunkUi.TEXT_OK : SteampunkUi.TEXT_ERR, true);

        ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.delivery.requests"),
                8, 17, 110, SteampunkUi.TEXT_MUTED, false);
        ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.delivery.input"),
                8, 46, imageWidth - 16, SteampunkUi.TEXT_PRIMARY, false);
        ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.delivery.output"),
                8, 78, imageWidth - 16, SteampunkUi.TEXT_PRIMARY, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, SteampunkUi.TEXT_MUTED, false);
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
}
