package com.golemmancy.client.screen;

import org.lwjgl.glfw.GLFW;

import com.golemmancy.control.ControlChairBlockEntity;
import com.golemmancy.control.ControlChairMenu;
import com.golemmancy.network.ControlChairPayload;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Painel tático da Cadeira de Controle (§3.8 / §10): mostra vida, corda, carga e distância do golem
 * vinculado e permite comandá-lo tanto pelos botões quanto pelas teclas WASD / Espaço / F.
 */
public class ControlChairScreen extends AbstractContainerScreen<ControlChairMenu> {
    public ControlChairScreen(ControlChairMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 204;
        this.imageHeight = 158;
    }

    @Override
    protected void init() {
        super.init();
        int x = leftPos;
        int y = topPos;

        // Pad direcional (esquerda).
        addRenderableWidget(Button.builder(Component.literal("↑ W"), b -> send(ControlChairBlockEntity.Action.MOVE_FORWARD))
                .bounds(x + 38, y + 66, 30, 20).build());
        addRenderableWidget(Button.builder(Component.literal("← A"), b -> send(ControlChairBlockEntity.Action.MOVE_LEFT))
                .bounds(x + 8, y + 88, 28, 20).build());
        addRenderableWidget(Button.builder(Component.literal("■"), b -> send(ControlChairBlockEntity.Action.STOP))
                .bounds(x + 38, y + 88, 30, 20).build());
        addRenderableWidget(Button.builder(Component.literal("D →"), b -> send(ControlChairBlockEntity.Action.MOVE_RIGHT))
                .bounds(x + 70, y + 88, 28, 20).build());
        addRenderableWidget(Button.builder(Component.literal("↓ S"), b -> send(ControlChairBlockEntity.Action.MOVE_BACK))
                .bounds(x + 38, y + 110, 30, 20).build());

        // Ações táticas (direita).
        addRenderableWidget(Button.builder(Component.translatable("golemmancy.screen.chair.attack"),
                        b -> send(ControlChairBlockEntity.Action.ATTACK))
                .bounds(x + 106, y + 66, 90, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("golemmancy.screen.chair.interact"),
                        b -> send(ControlChairBlockEntity.Action.INTERACT))
                .bounds(x + 106, y + 88, 90, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("golemmancy.screen.chair.come"),
                        b -> send(ControlChairBlockEntity.Action.COME_HERE))
                .bounds(x + 106, y + 110, 90, 20).build());
    }

    private void send(ControlChairBlockEntity.Action action) {
        float yaw = minecraft != null && minecraft.player != null ? minecraft.player.getYRot() : 0.0F;
        PacketDistributor.sendToServer(new ControlChairPayload(menu.getChairPos(), action.ordinal(), yaw));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_W || keyCode == GLFW.GLFW_KEY_UP) {
            send(ControlChairBlockEntity.Action.MOVE_FORWARD);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_S || keyCode == GLFW.GLFW_KEY_DOWN) {
            send(ControlChairBlockEntity.Action.MOVE_BACK);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_A || keyCode == GLFW.GLFW_KEY_LEFT) {
            send(ControlChairBlockEntity.Action.MOVE_LEFT);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_D || keyCode == GLFW.GLFW_KEY_RIGHT) {
            send(ControlChairBlockEntity.Action.MOVE_RIGHT);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_SPACE) {
            send(ControlChairBlockEntity.Action.ATTACK);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_F) {
            send(ControlChairBlockEntity.Action.INTERACT);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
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

        // Cartão de telemetria.
        graphics.fill(x + 8, y + 20, x + imageWidth - 8, y + 60, 0xFF2B2F36);

        int hp = menu.getData(ControlChairBlockEntity.DATA_HP);
        int maxHp = Math.max(1, menu.getData(ControlChairBlockEntity.DATA_MAX_HP));
        int windPct = menu.getData(ControlChairBlockEntity.DATA_WIND_PCT);

        // Barra de vida.
        int barW = 84;
        graphics.fill(x + 14, y + 36, x + 14 + barW, y + 43, 0xFF441818);
        graphics.fill(x + 14, y + 36, x + 14 + (barW * Math.min(hp, maxHp)) / maxHp, y + 43, 0xFF40C050);

        // Barra de corda.
        graphics.fill(x + 106, y + 36, x + 106 + barW, y + 43, 0xFF423618);
        graphics.fill(x + 106, y + 36, x + 106 + (barW * Math.min(windPct, 100)) / 100, y + 43, 0xFFE5B83B);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        ScreenText.drawFitted(graphics, font, title, 8, 7, 118, 0x404040, false);

        boolean connected = menu.getData(ControlChairBlockEntity.DATA_CONNECTED) != 0;
        int dist = menu.getData(ControlChairBlockEntity.DATA_DISTANCE);
        Component status = connected
                ? Component.translatable("golemmancy.screen.chair.connected", dist)
                : Component.translatable("golemmancy.screen.chair.disconnected");
        int statusW = font.width(status);
        graphics.drawString(font, status, imageWidth - 8 - statusW, 7, connected ? 0x1E7E34 : 0xA82010, false);

        Component golemLabel = Component.translatable("golemmancy.screen.chair.golem",
                menu.getGolemName().isEmpty() ? "?" : menu.getGolemName());
        ScreenText.drawFitted(graphics, font, golemLabel, 14, 24, imageWidth - 28, 0xE8EEF5, false);

        int hp = menu.getData(ControlChairBlockEntity.DATA_HP);
        int maxHp = menu.getData(ControlChairBlockEntity.DATA_MAX_HP);
        int windPct = menu.getData(ControlChairBlockEntity.DATA_WIND_PCT);
        int load = menu.getData(ControlChairBlockEntity.DATA_LOAD);
        int cap = menu.getData(ControlChairBlockEntity.DATA_CAPACITY);
        int dmg = menu.getData(ControlChairBlockEntity.DATA_DAMAGE);

        ScreenText.drawFitted(graphics, font,
                Component.translatable("golemmancy.screen.chair.stats", hp, maxHp, windPct, load, cap, dmg),
                14, 47, imageWidth - 28, 0xCBD5E1, false);

        ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.chair.keys"),
                8, 140, imageWidth - 16, 0x555555, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
