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
        this.imageWidth = 182;
        this.imageHeight = MotherAssemblerMenu.INVENTORY_Y + 86;
        this.inventoryLabelY = MotherAssemblerMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        summonButton = addRenderableWidget(SteampunkButton.brass(leftPos + 8, topPos + 82, 160, 16, 
                Component.translatable("golemmancy.screen.mother.summon"), b -> {
                    if (minecraft != null && minecraft.gameMode != null) {
                        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, MotherAssemblerMenu.BUTTON_SUMMON);
                    }
                }));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (summonButton != null) {
            int stage = menu.getData(MotherAssemblerBlockEntity.DATA_STAGE);
            boolean defeated = menu.getData(MotherAssemblerBlockEntity.DATA_DEFEATED) != 0;
            StationStatus st = StationStatus.byId(menu.getData(MotherAssemblerBlockEntity.DATA_STATUS));
            summonButton.active = !defeated && stage >= menu.getData(MotherAssemblerBlockEntity.DATA_TOTAL)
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
        SteampunkUi.drawPanel(graphics, x, y, imageWidth, imageHeight, 14);

        for (var slot : menu.slots) {
            SteampunkUi.drawSlot(graphics, x + slot.x - 1, y + slot.y - 1);
        }

        // Fantasma dos 2 itens pedidos pelo estágio atual quando os slots estão vazios.
        int stage = menu.getData(MotherAssemblerBlockEntity.DATA_STAGE);
        int total = menu.getData(MotherAssemblerBlockEntity.DATA_TOTAL);
        if (stage < total) {
            var req = MotherAssemblerBlockEntity.stageReq(net.minecraft.client.Minecraft.getInstance().level, stage);
            drawGhostIfEmpty(graphics, 0, req.ghostA(), x + MotherAssemblerMenu.SLOT_A_X, y + MotherAssemblerMenu.SLOTS_Y);
            drawGhostIfEmpty(graphics, 1, req.ghostB(), x + MotherAssemblerMenu.SLOT_B_X, y + MotherAssemblerMenu.SLOTS_Y);
        }

        // Barra geral de progresso (0..100%) com divisórias dos 4 estágios.
        int bx = x + 8;
        int by = y + 20;
        int bw = 160;
        int bh = 10;
        graphics.fill(bx - 1, by - 1, bx + bw + 1, by + bh + 1, 0xFF5A3720);
        graphics.fill(bx, by, bx + bw, by + bh, 0xFF4A4A4A);
        int percent = Math.clamp(menu.getData(MotherAssemblerBlockEntity.DATA_PERCENT), 0, 100);
        int fill = percent * bw / 100;
        if (fill > 0) {
            graphics.fill(bx, by, bx + fill, by + bh, percent >= 100 ? 0xFFD4AF37 : 0xFF8E24AA);
        }
        // Marcadores verticais entre os estágios.
        for (int s = 1; s < total; s++) {
            int mx = bx + bw * s / total;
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
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, SteampunkUi.TEXT_MUTED, false);

        int stage = menu.getData(MotherAssemblerBlockEntity.DATA_STAGE);
        int percent = menu.getData(MotherAssemblerBlockEntity.DATA_PERCENT);
        int fighters = menu.getData(MotherAssemblerBlockEntity.DATA_FIGHTERS);

        // Texto de progresso e estágio à direita dos 2 slots (x = 72..168).
        int tx = 72;
        int maxW = imageWidth - 8 - tx;
        int total = menu.getData(MotherAssemblerBlockEntity.DATA_TOTAL);
        Component line1 = Component.translatable("golemmancy.screen.mother.stage",
                Math.min(stage + 1, total), total, percent);
        ScreenText.drawFitted(graphics, font, line1, tx, 38, maxW, 0xFFC9A6FF, false);

        if (stage < total) {
            var req = MotherAssemblerBlockEntity.stageReq(net.minecraft.client.Minecraft.getInstance().level, stage);
            int dA = menu.getData(MotherAssemblerBlockEntity.DATA_DONE_A);
            int nA = menu.getData(MotherAssemblerBlockEntity.DATA_NEED_A);
            int dB = menu.getData(MotherAssemblerBlockEntity.DATA_DONE_B);
            int nB = menu.getData(MotherAssemblerBlockEntity.DATA_NEED_B);
            int dR = menu.getData(MotherAssemblerBlockEntity.DATA_DONE_RES);
            int nR = menu.getData(MotherAssemblerBlockEntity.DATA_NEED_RES);
            String itemsLine = "A: " + dA + "/" + nA + "  B: " + dB + "/" + nB;
            ScreenText.drawFitted(graphics, font, Component.literal(itemsLine), tx, 49, maxW, SteampunkUi.TEXT_PRIMARY, false);
            Component res = req.usesFluid()
                    ? Component.literal(dR + "/" + nR + " mB ").append(req.fluid().getHoverName())
                    : Component.literal(dR + "/" + nR + " RF");
            ScreenText.drawFitted(graphics, font, res, tx, 60, maxW,
                    req.usesFluid() ? SteampunkUi.TEXT_OK : SteampunkUi.TEXT_ERR, false);
        } else {
            Component ready = Component.translatable("golemmancy.screen.mother.ready_hint");
            ScreenText.drawFitted(graphics, font, ready, tx, 49, maxW, SteampunkUi.TEXT_OK, false);
        }

        Component army = Component.translatable("golemmancy.screen.mother.fighters",
                fighters, MotherAssemblerBlockEntity.MAX_FIGHTERS);
        int armyColor = (fighters >= 1 && fighters <= MotherAssemblerBlockEntity.MAX_FIGHTERS) ? SteampunkUi.TEXT_OK : SteampunkUi.TEXT_WARN;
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
