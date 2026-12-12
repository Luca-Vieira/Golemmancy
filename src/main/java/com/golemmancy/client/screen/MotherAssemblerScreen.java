package com.golemmancy.client.screen;

import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.mother.MotherAssemblerBlockEntity;
import com.golemmancy.structure.mother.MotherAssemblerMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Tela do Montador da Golem Mãe (§10): barra de progresso por 4 estágios (0–100%),
 * contadores do estágio atual e botão para despertar a Golem Mãe quando pronta.
 */
public class MotherAssemblerScreen extends AbstractContainerScreen<MotherAssemblerMenu> {
    private static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");

    private Button summonButton;

    public MotherAssemblerScreen(MotherAssemblerMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageHeight = MotherAssemblerMenu.INVENTORY_Y + 82;
        this.inventoryLabelY = MotherAssemblerMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        summonButton = addRenderableWidget(Button.builder(
                Component.translatable("golemmancy.screen.mother.summon"), b -> {
                    if (minecraft != null && minecraft.gameMode != null) {
                        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, MotherAssemblerMenu.BUTTON_SUMMON);
                    }
                }).bounds(leftPos + 8, topPos + 82, 160, 16).build());
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (summonButton != null) {
            int stage = menu.getData(MotherAssemblerBlockEntity.DATA_STAGE);
            boolean defeated = menu.getData(MotherAssemblerBlockEntity.DATA_DEFEATED) != 0;
            StationStatus st = StationStatus.byId(menu.getData(MotherAssemblerBlockEntity.DATA_STATUS));
            summonButton.active = !defeated && stage >= MotherAssemblerBlockEntity.TOTAL_STAGES
                    && st != StationStatus.FIGHT_ACTIVE;
        }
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

        // Fantasma dos 2 itens pedidos pelo estágio atual quando os slots estão vazios.
        int stage = menu.getData(MotherAssemblerBlockEntity.DATA_STAGE);
        if (stage < MotherAssemblerBlockEntity.TOTAL_STAGES) {
            var req = MotherAssemblerBlockEntity.stageReq(stage);
            drawGhostIfEmpty(graphics, 0, new ItemStack(req.itemA()), x + MotherAssemblerMenu.SLOT_A_X, y + MotherAssemblerMenu.SLOTS_Y);
            drawGhostIfEmpty(graphics, 1, new ItemStack(req.itemB()), x + MotherAssemblerMenu.SLOT_B_X, y + MotherAssemblerMenu.SLOTS_Y);
        }

        // Barra geral de progresso (0..100%) com divisórias dos 4 estágios.
        int bx = x + 8;
        int by = y + 20;
        int bw = 160;
        int bh = 10;
        graphics.fill(bx - 1, by - 1, bx + bw + 1, by + bh + 1, 0xFF373737);
        graphics.fill(bx, by, bx + bw, by + bh, 0xFF4A4A4A);
        int percent = Math.clamp(menu.getData(MotherAssemblerBlockEntity.DATA_PERCENT), 0, 100);
        int fill = percent * bw / 100;
        if (fill > 0) {
            graphics.fill(bx, by, bx + fill, by + bh, percent >= 100 ? 0xFFD4AF37 : 0xFF8E24AA);
        }
        // Marcadores verticais dos estágios (25%, 50%, 75%).
        for (int s = 1; s < 4; s++) {
            int mx = bx + bw * s / 4;
            graphics.fill(mx, by, mx + 1, by + bh, 0xFF222222);
        }
    }

    private void drawGhostIfEmpty(GuiGraphics graphics, int slotIndex, ItemStack ghost, int sx, int sy) {
        if (menu.slots.get(slotIndex).hasItem()) return;
        graphics.renderFakeItem(ghost, sx, sy);
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 200);
        graphics.fill(sx, sy, sx + 16, sy + 16, 0xA08B8B8B);
        graphics.pose().popPose();
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        ScreenText.drawStationHeader(graphics, font, title,
                StationStatus.byId(menu.getData(MotherAssemblerBlockEntity.DATA_STATUS)),
                imageWidth, titleLabelX, titleLabelY);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);

        int stage = menu.getData(MotherAssemblerBlockEntity.DATA_STAGE);
        int percent = menu.getData(MotherAssemblerBlockEntity.DATA_PERCENT);
        int fighters = menu.getData(MotherAssemblerBlockEntity.DATA_FIGHTERS);

        // Texto de progresso e estágio à direita dos 2 slots (x = 72..168).
        int tx = 72;
        int maxW = imageWidth - 8 - tx;
        Component line1 = Component.translatable("golemmancy.screen.mother.stage",
                Math.min(stage + 1, MotherAssemblerBlockEntity.TOTAL_STAGES),
                MotherAssemblerBlockEntity.TOTAL_STAGES, percent);
        ScreenText.drawFitted(graphics, font, line1, tx, 38, maxW, 0x4A148C, false);

        if (stage < MotherAssemblerBlockEntity.TOTAL_STAGES) {
            var req = MotherAssemblerBlockEntity.stageReq(stage);
            int dA = menu.getData(MotherAssemblerBlockEntity.DATA_DONE_A);
            int nA = menu.getData(MotherAssemblerBlockEntity.DATA_NEED_A);
            int dB = menu.getData(MotherAssemblerBlockEntity.DATA_DONE_B);
            int nB = menu.getData(MotherAssemblerBlockEntity.DATA_NEED_B);
            int dR = menu.getData(MotherAssemblerBlockEntity.DATA_DONE_RES);
            int nR = menu.getData(MotherAssemblerBlockEntity.DATA_NEED_RES);
            String itemsLine = "A: " + dA + "/" + nA + "  B: " + dB + "/" + nB;
            ScreenText.drawFitted(graphics, font, Component.literal(itemsLine), tx, 49, maxW, 0x404040, false);
            String unit = req.usesJuice() ? " mB Suco" : " RF";
            ScreenText.drawFitted(graphics, font, Component.literal(dR + "/" + nR + unit), tx, 60, maxW,
                    req.usesJuice() ? 0x2E7D32 : 0xB82E22, false);
        } else {
            Component ready = Component.translatable("golemmancy.screen.mother.ready_hint");
            ScreenText.drawFitted(graphics, font, ready, tx, 49, maxW, 0x2E7D32, false);
        }

        Component army = Component.translatable("golemmancy.screen.mother.fighters",
                fighters, MotherAssemblerBlockEntity.MAX_FIGHTERS);
        int armyColor = (fighters >= 1 && fighters <= MotherAssemblerBlockEntity.MAX_FIGHTERS) ? 0x2E7D32 : 0x8A6D00;
        ScreenText.drawFitted(graphics, font, army, 8, 70, imageWidth - 16, armyColor, false);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (ScreenText.renderHeaderTooltipIfTruncated(graphics, font, title,
                StationStatus.byId(menu.getData(MotherAssemblerBlockEntity.DATA_STATUS)),
                leftPos, topPos, imageWidth, titleLabelX, titleLabelY, mouseX, mouseY)) {
            return;
        }
        super.renderTooltip(graphics, mouseX, mouseY);
    }
}
