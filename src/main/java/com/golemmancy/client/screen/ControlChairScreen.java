package com.golemmancy.client.screen;

import org.lwjgl.glfw.GLFW;

import com.golemmancy.control.ControlChairBlockEntity;
import com.golemmancy.control.ControlChairMenu;
import com.golemmancy.network.ControlChairPayload;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Painel tático da Cadeira de Controle (§3.8 / §10) em tema <b>Steampunk</b> 100% por código:
 * mostra vida, corda, carga e distância do golem vinculado e permite comandá-lo pelos botões
 * ou pelas teclas WASD / Espaço / F.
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

        // Pad direcional em latão (esquerda)
        addRenderableWidget(SteampunkButton.brass(x + 38, y + 66, 30, 20, Component.literal("↑ W"),
                b -> send(ControlChairBlockEntity.Action.MOVE_FORWARD)));
        addRenderableWidget(SteampunkButton.brass(x + 8, y + 88, 28, 20, Component.literal("← A"),
                b -> send(ControlChairBlockEntity.Action.MOVE_LEFT)));
        addRenderableWidget(SteampunkButton.copper(x + 38, y + 88, 30, 20, Component.literal("■"),
                b -> send(ControlChairBlockEntity.Action.STOP)));
        addRenderableWidget(SteampunkButton.brass(x + 70, y + 88, 28, 20, Component.literal("D →"),
                b -> send(ControlChairBlockEntity.Action.MOVE_RIGHT)));
        addRenderableWidget(SteampunkButton.brass(x + 38, y + 110, 30, 20, Component.literal("↓ S"),
                b -> send(ControlChairBlockEntity.Action.MOVE_BACK)));

        // Ações táticas (direita)
        addRenderableWidget(SteampunkButton.copper(x + 106, y + 66, 90, 20,
                Component.translatable("golemmancy.screen.chair.attack"),
                b -> send(ControlChairBlockEntity.Action.ATTACK)));
        addRenderableWidget(SteampunkButton.brass(x + 106, y + 88, 90, 20,
                Component.translatable("golemmancy.screen.chair.interact"),
                b -> send(ControlChairBlockEntity.Action.INTERACT)));
        addRenderableWidget(SteampunkButton.emerald(x + 106, y + 110, 90, 20,
                Component.translatable("golemmancy.screen.chair.come"),
                b -> send(ControlChairBlockEntity.Action.COME_HERE)));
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
        SteampunkUi.drawPanel(graphics, x, y, imageWidth, imageHeight, 14);
        SteampunkUi.drawInsetBox(graphics, x + 8, y + 21, imageWidth - 16, 40);

        int hp = menu.getData(ControlChairBlockEntity.DATA_HP);
        int maxHp = Math.max(1, menu.getData(ControlChairBlockEntity.DATA_MAX_HP));
        int windPct = menu.getData(ControlChairBlockEntity.DATA_WIND_PCT);

        SteampunkUi.drawHorizontalBar(graphics, x + 14, y + 36, 84, 7,
                (float) hp / maxHp, 0xFF66E070, 0xFF2B8A38);
        SteampunkUi.drawHorizontalBar(graphics, x + 106, y + 36, 84, 7,
                windPct / 100.0F, 0xFFF4CE62, 0xFFB88322);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        ScreenText.drawFitted(graphics, font, title, 8, 7, 118, SteampunkUi.TEXT_TITLE, true);

        boolean connected = menu.getData(ControlChairBlockEntity.DATA_CONNECTED) != 0;
        int dist = menu.getData(ControlChairBlockEntity.DATA_DISTANCE);
        Component status = connected
                ? Component.translatable("golemmancy.screen.chair.connected", dist)
                : Component.translatable("golemmancy.screen.chair.disconnected");
        int statusW = font.width(status);
        graphics.drawString(font, status, imageWidth - 8 - statusW, 7,
                connected ? SteampunkUi.TEXT_OK : SteampunkUi.TEXT_ERR, true);

        Component golemLabel = Component.translatable("golemmancy.screen.chair.golem",
                menu.getGolemName().isEmpty() ? "?" : menu.getGolemName());
        ScreenText.drawFitted(graphics, font, golemLabel, 14, 24, imageWidth - 28, SteampunkUi.TEXT_TITLE, false);

        int hp = menu.getData(ControlChairBlockEntity.DATA_HP);
        int maxHp = menu.getData(ControlChairBlockEntity.DATA_MAX_HP);
        int windPct = menu.getData(ControlChairBlockEntity.DATA_WIND_PCT);
        int load = menu.getData(ControlChairBlockEntity.DATA_LOAD);
        int cap = menu.getData(ControlChairBlockEntity.DATA_CAPACITY);
        int dmg = menu.getData(ControlChairBlockEntity.DATA_DAMAGE);

        ScreenText.drawFitted(graphics, font,
                Component.translatable("golemmancy.screen.chair.stats", hp, maxHp, windPct, load, cap, dmg),
                14, 47, imageWidth - 28, SteampunkUi.TEXT_PRIMARY, false);

        ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.chair.keys"),
                8, 140, imageWidth - 16, SteampunkUi.TEXT_MUTED, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
