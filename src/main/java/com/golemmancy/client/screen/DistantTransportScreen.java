package com.golemmancy.client.screen;

import org.lwjgl.glfw.GLFW;

import com.golemmancy.network.DistantTransportPayload;
import com.golemmancy.registry.ModItems;
import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.transport.DistantTransportBlockEntity;
import com.golemmancy.structure.transport.DistantTransportMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/** Tela da Estação de Transporte Distante: endereço, destino, modo Envio/Recebimento, balões de lã e carga. */
public class DistantTransportScreen extends AbstractContainerScreen<DistantTransportMenu> {
    private static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");

    private EditBox nameBox;
    private EditBox targetBox;
    private Button modeButton;

    public DistantTransportScreen(DistantTransportMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = DistantTransportMenu.INVENTORY_Y + 82;
        this.inventoryLabelY = DistantTransportMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        int x = leftPos;
        int y = topPos;

        nameBox = new EditBox(font, x + 50, y + 21, 80, 14,
                Component.translatable("golemmancy.screen.distant.name"));
        nameBox.setMaxLength(24);
        nameBox.setValue(menu.getSyncedStationName());
        addRenderableWidget(nameBox);

        addRenderableWidget(Button.builder(Component.translatable("golemmancy.screen.distant.save"), b -> sendSaveNames())
                .bounds(x + 133, y + 20, 36, 16)
                .build());

        targetBox = new EditBox(font, x + 50, y + 39, 80, 14,
                Component.translatable("golemmancy.screen.distant.target"));
        targetBox.setMaxLength(24);
        targetBox.setValue(menu.getSyncedTargetName());
        addRenderableWidget(targetBox);

        addRenderableWidget(Button.builder(Component.literal(">"), b -> PacketDistributor.sendToServer(
                        new DistantTransportPayload(menu.containerId, DistantTransportPayload.ACTION_CYCLE_TARGET, "", "")))
                .bounds(x + 133, y + 38, 36, 16)
                .build());

        modeButton = addRenderableWidget(Button.builder(modeLabel(), b -> PacketDistributor.sendToServer(
                        new DistantTransportPayload(menu.containerId, DistantTransportPayload.ACTION_TOGGLE_MODE, "", "")))
                .bounds(x + 8, y + 57, 102, 16)
                .build());

        menu.setOnNamesSynced(() -> {
            if (nameBox != null && !nameBox.isFocused()) nameBox.setValue(menu.getSyncedStationName());
            if (targetBox != null && !targetBox.isFocused()) targetBox.setValue(menu.getSyncedTargetName());
        });
    }

    private Component modeLabel() {
        boolean receive = menu.getData(DistantTransportBlockEntity.DATA_MODE) != 0;
        String text = Component.translatable(receive
                ? "golemmancy.screen.distant.mode_receive"
                : "golemmancy.screen.distant.mode_send").getString();
        return Component.literal(ScreenText.fit(font, text, 94));
    }

    private void sendSaveNames() {
        PacketDistributor.sendToServer(new DistantTransportPayload(
                menu.containerId, DistantTransportPayload.ACTION_SAVE_NAMES,
                nameBox.getValue(), targetBox.getValue()));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (modeButton != null) modeButton.setMessage(modeLabel());
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if ((nameBox != null && nameBox.isFocused()) || (targetBox != null && targetBox.isFocused())) {
            if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                sendSaveNames();
                if (nameBox != null) nameBox.setFocused(false);
                if (targetBox != null) targetBox.setFocused(false);
                setFocused(null);
                return true;
            }
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                if (nameBox != null) nameBox.setFocused(false);
                if (targetBox != null) targetBox.setFocused(false);
                setFocused(null);
                return true;
            }
            if (nameBox != null && nameBox.isFocused()) nameBox.keyPressed(keyCode, scanCode, modifiers);
            if (targetBox != null && targetBox.isFocused()) targetBox.keyPressed(keyCode, scanCode, modifiers);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        boolean handled = super.mouseClicked(mouseX, mouseY, button);
        if (nameBox != null && !nameBox.isMouseOver(mouseX, mouseY)) nameBox.setFocused(false);
        if (targetBox != null && !targetBox.isMouseOver(mouseX, mouseY)) targetBox.setFocused(false);
        return handled;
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

        // Slot de balões (com destaque dourado e item fantasma de Golem de Lã).
        graphics.blitSprite(SLOT_SPRITE, x + DistantTransportMenu.BALLOON_X - 1, y + DistantTransportMenu.SLOTS_Y - 1, 18, 18);
        graphics.renderOutline(x + DistantTransportMenu.BALLOON_X - 2, y + DistantTransportMenu.SLOTS_Y - 2, 20, 20, 0xFFC8A040);
        if (!menu.getSlot(DistantTransportBlockEntity.BALLOON_SLOT).hasItem()) {
            graphics.renderFakeItem(new ItemStack(ModItems.ASSEMBLED_WOOL_GOLEM.get()),
                    x + DistantTransportMenu.BALLOON_X, y + DistantTransportMenu.SLOTS_Y);
            graphics.fill(x + DistantTransportMenu.BALLOON_X, y + DistantTransportMenu.SLOTS_Y,
                    x + DistantTransportMenu.BALLOON_X + 16, y + DistantTransportMenu.SLOTS_Y + 16, 0x99C6C6C6);
        }

        // 6 slots de carga.
        for (int i = 0; i < DistantTransportBlockEntity.CARGO_SLOTS; i++) {
            graphics.blitSprite(SLOT_SPRITE,
                    x + DistantTransportMenu.CARGO_X + i * 18 - 1,
                    y + DistantTransportMenu.SLOTS_Y - 1, 18, 18);
        }

        // Barra de viagem (modo Envio).
        int bx = x + 8;
        int by = y + 99;
        int bw = imageWidth - 16;
        graphics.fill(bx, by, bx + bw, by + 6, 0xFF555555);
        int progress = menu.getData(DistantTransportBlockEntity.DATA_PROGRESS);
        int total = Math.max(1, menu.getData(DistantTransportBlockEntity.DATA_TOTAL));
        if (progress > 0) {
            int filled = Math.min(bw, bw * progress / total);
            graphics.fill(bx, by, bx + filled, by + 6, 0xFF42A8E8);
        }

        // Inventário do jogador.
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                graphics.blitSprite(SLOT_SPRITE, x + 7 + col * 18, y + DistantTransportMenu.INVENTORY_Y - 1 + row * 18, 18, 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            graphics.blitSprite(SLOT_SPRITE, x + 7 + col * 18, y + DistantTransportMenu.INVENTORY_Y + 57, 18, 18);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        ScreenText.drawStationHeader(graphics, font, title,
                StationStatus.byId(menu.getData(DistantTransportBlockEntity.DATA_STATUS)),
                imageWidth, titleLabelX, titleLabelY);

        ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.distant.name"),
                8, 24, 40, 0x404040, false);
        ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.distant.target"),
                8, 42, 40, 0x404040, false);

        int mail = menu.getData(DistantTransportBlockEntity.DATA_MAIL);
        ScreenText.drawFitted(graphics, font,
                Component.translatable("golemmancy.screen.distant.mail", mail),
                114, 61, imageWidth - 122, 0x404040, false);

        boolean crossDim = menu.getData(DistantTransportBlockEntity.DATA_CROSS_DIM) != 0;
        int balloons = menu.getData(DistantTransportBlockEntity.DATA_BALLOONS);
        Component info = crossDim
                ? Component.translatable("golemmancy.screen.distant.cross_dim", DistantTransportBlockEntity.CROSS_DIM_RF)
                : Component.translatable("golemmancy.screen.distant.batch", balloons, balloons * DistantTransportBlockEntity.ITEMS_PER_BALLOON);
        ScreenText.drawFitted(graphics, font, info, 8, 108, imageWidth - 16, crossDim ? 0x6B2D8F : 0x555555, false);

        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (ScreenText.renderHeaderTooltipIfTruncated(graphics, font, title,
                StationStatus.byId(menu.getData(DistantTransportBlockEntity.DATA_STATUS)),
                leftPos, topPos, imageWidth, titleLabelX, titleLabelY, mouseX, mouseY)) {
            return;
        }
        super.renderTooltip(graphics, mouseX, mouseY);
    }
}
