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
    private SteampunkButton modeButton;
    @javax.annotation.Nullable private SteampunkDropdown modeDropdown;

    public DistantTransportScreen(DistantTransportMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 184;
        this.imageHeight = DistantTransportMenu.INVENTORY_Y + 86;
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

        addRenderableWidget(SteampunkButton.brass(x + 133, y + 20, 36, 16, Component.translatable("golemmancy.screen.distant.save"), b -> sendSaveNames()));

        targetBox = new EditBox(font, x + 50, y + 39, 80, 14,
                Component.translatable("golemmancy.screen.distant.target"));
        targetBox.setMaxLength(24);
        targetBox.setValue(menu.getSyncedTargetName());
        addRenderableWidget(targetBox);

        addRenderableWidget(SteampunkButton.brass(x + 133, y + 38, 36, 16, Component.literal(">"), b -> PacketDistributor.sendToServer(
                        new DistantTransportPayload(menu.containerId, DistantTransportPayload.ACTION_CYCLE_TARGET, "", ""))));

        modeButton = addRenderableWidget(SteampunkButton.brass(x + 8, y + 57, 108, 16, modeLabel(), b -> toggleModeDropdown()));

        menu.setOnNamesSynced(() -> {
            if (nameBox != null && !nameBox.isFocused()) nameBox.setValue(menu.getSyncedStationName());
            if (targetBox != null && !targetBox.isFocused()) targetBox.setValue(menu.getSyncedTargetName());
        });
    }

    private void toggleModeDropdown() {
        if (modeDropdown != null) {
            modeDropdown = null;
            return;
        }
        int cur = menu.getData(DistantTransportBlockEntity.DATA_MODE) != 0 ? 1 : 0;
        java.util.List<SteampunkDropdown.Option> opts = java.util.List.of(
                new SteampunkDropdown.Option(Component.translatable("golemmancy.screen.distant.mode_send"), null),
                new SteampunkDropdown.Option(Component.translatable("golemmancy.screen.distant.mode_receive"), null)
        );
        modeDropdown = new SteampunkDropdown(leftPos + 8, topPos + 57, 16, 128, width, height, opts, cur, target -> {
            modeDropdown = null;
            if (target != cur) {
                PacketDistributor.sendToServer(
                        new DistantTransportPayload(menu.containerId, DistantTransportPayload.ACTION_TOGGLE_MODE, "", ""));
            }
        });
    }

    private Component modeLabel() {
        boolean receive = menu.getData(DistantTransportBlockEntity.DATA_MODE) != 0;
        Component lbl = Component.translatable(receive
                ? "golemmancy.screen.distant.mode_receive"
                : "golemmancy.screen.distant.mode_send");
        return SteampunkDropdown.selectLabel(lbl, modeDropdown != null);
    }

    private void sendSaveNames() {
        PacketDistributor.sendToServer(new DistantTransportPayload(
                menu.containerId, DistantTransportPayload.ACTION_SAVE_NAMES,
                nameBox.getValue(), targetBox.getValue()));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (modeButton != null) {
            modeButton.setSelected(modeDropdown != null);
            modeButton.setMessage(modeLabel());
        }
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
        if (modeDropdown != null) {
            if (modeDropdown.mouseClicked(mouseX, mouseY, button)) return true;
            modeDropdown = null;
            return true;
        }
        boolean handled = super.mouseClicked(mouseX, mouseY, button);
        if (nameBox != null && !nameBox.isMouseOver(mouseX, mouseY)) nameBox.setFocused(false);
        if (targetBox != null && !targetBox.isMouseOver(mouseX, mouseY)) targetBox.setFocused(false);
        return handled;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;

        SteampunkUi.drawPanel(graphics, x, y, imageWidth, imageHeight, 14);

        // Slot de balões (com destaque dourado e item fantasma de Golem de Lã).
        SteampunkUi.drawSlot(graphics, x + DistantTransportMenu.BALLOON_X - 1, y + DistantTransportMenu.SLOTS_Y - 1);
        graphics.renderOutline(x + DistantTransportMenu.BALLOON_X - 2, y + DistantTransportMenu.SLOTS_Y - 2, 20, 20, 0xFFC8A040);
        if (!menu.getSlot(DistantTransportBlockEntity.BALLOON_SLOT).hasItem()) {
            graphics.renderFakeItem(new ItemStack(ModItems.ASSEMBLED_WOOL_GOLEM.get()),
                    x + DistantTransportMenu.BALLOON_X, y + DistantTransportMenu.SLOTS_Y);
            graphics.fill(x + DistantTransportMenu.BALLOON_X, y + DistantTransportMenu.SLOTS_Y,
                    x + DistantTransportMenu.BALLOON_X + 16, y + DistantTransportMenu.SLOTS_Y + 16, 0x99C6C6C6);
        }

        // 6 slots de carga.
        for (int i = 0; i < DistantTransportBlockEntity.CARGO_SLOTS; i++) {
            SteampunkUi.drawSlot(graphics, x + DistantTransportMenu.CARGO_X + i * 18 - 1, y + DistantTransportMenu.SLOTS_Y - 1);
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
                SteampunkUi.drawSlot(graphics, x + 7 + col * 18, y + DistantTransportMenu.INVENTORY_Y - 1 + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            SteampunkUi.drawSlot(graphics, x + 7 + col * 18, y + DistantTransportMenu.INVENTORY_Y + 57);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        ScreenText.drawStationHeader(graphics, font, title,
                StationStatus.byId(menu.getData(DistantTransportBlockEntity.DATA_STATUS)),
                imageWidth, titleLabelX, titleLabelY);

        ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.distant.name"),
                8, 24, 40, SteampunkUi.TEXT_PRIMARY, false);
        ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.distant.target"),
                8, 42, 40, SteampunkUi.TEXT_PRIMARY, false);

        int mail = menu.getData(DistantTransportBlockEntity.DATA_MAIL);
        ScreenText.drawFitted(graphics, font,
                Component.translatable("golemmancy.screen.distant.mail", mail),
                114, 61, imageWidth - 122, SteampunkUi.TEXT_PRIMARY, false);

        boolean crossDim = menu.getData(DistantTransportBlockEntity.DATA_CROSS_DIM) != 0;
        int balloons = menu.getData(DistantTransportBlockEntity.DATA_BALLOONS);
        Component info = crossDim
                ? Component.translatable("golemmancy.screen.distant.cross_dim", crossDimRf())
                : Component.translatable("golemmancy.screen.distant.batch", balloons, balloons * DistantTransportBlockEntity.ITEMS_PER_BALLOON);
        ScreenText.drawFitted(graphics, font, info, 8, 108, imageWidth - 16, crossDim ? SteampunkUi.TEXT_ACCENT : SteampunkUi.TEXT_MUTED, false);

        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, SteampunkUi.TEXT_MUTED, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        if (modeDropdown != null) {
            modeDropdown.render(graphics, font, mouseX, mouseY);
            return;
        }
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

    private static int crossDimRf() {
        var def = com.golemmancy.structure.MultiblockDefinitions.forController(com.golemmancy.registry.ModBlocks.DISTANT_TRANSPORT.get());
        return def == null ? DistantTransportBlockEntity.CROSS_DIM_RF : def.setting("cross_dim_rf", DistantTransportBlockEntity.CROSS_DIM_RF);
    }
}
