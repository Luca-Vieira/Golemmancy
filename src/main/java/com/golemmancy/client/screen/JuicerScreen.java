package com.golemmancy.client.screen;

import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.juicer.JuicerBlockEntity;
import com.golemmancy.structure.juicer.JuicerMenu;
import com.golemmancy.structure.upgrade.StructureUpgrades;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Tela da Suqueira: escolhe a receita líquida, mostra fantasmas de entrada e o tanque de 16.000 mB. */
public class JuicerScreen extends AbstractContainerScreen<JuicerMenu> {
    private static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");
    private Button recipeButton;

    public JuicerScreen(JuicerMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageHeight = JuicerMenu.INVENTORY_Y + 82;
        this.inventoryLabelY = JuicerMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        recipeButton = addRenderableWidget(SteampunkButton.brass(leftPos + 8, topPos + 18, 160, 16, recipeLabel(), b -> {
            if (minecraft != null && minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, JuicerMenu.BUTTON_CYCLE_RECIPE);
            }
        }));
    }

    private Component recipeLabel() {
        int r = Math.floorMod(menu.getData(JuicerBlockEntity.DATA_RECIPE), JuicerBlockEntity.RECIPE_COUNT);
        return Component.translatable("golemmancy.screen.juicer.recipe_" + r);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (recipeButton != null) recipeButton.setMessage(recipeLabel());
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

        // Fantasma dos ingredientes da receita selecionada.
        var r = JuicerBlockEntity.recipeFor(menu.getData(JuicerBlockEntity.DATA_RECIPE));
        drawGhost(graphics, 0, new ItemStack(r.itemA(), r.countA()), x + JuicerMenu.SLOT_A_X, y + JuicerMenu.SLOTS_Y);
        if (r.itemB() != null) {
            drawGhost(graphics, 1, new ItemStack(r.itemB(), r.countB()), x + JuicerMenu.SLOT_B_X, y + JuicerMenu.SLOTS_Y);
        }

        // Barra de progresso.
        int bx = x + 68;
        int by = y + JuicerMenu.SLOTS_Y + 4;
        int bw = 36;
        int bh = 8;
        graphics.fill(bx - 1, by - 1, bx + bw + 1, by + bh + 1, 0xFF5A3720);
        graphics.fill(bx, by, bx + bw, by + bh, 0xFF555555);
        int progress = menu.getData(JuicerBlockEntity.DATA_PROGRESS);
        int total = Math.max(1, menu.getData(JuicerBlockEntity.DATA_TOTAL));
        int fill = Math.clamp((int) ((long) progress * bw / total), 0, bw);
        if (fill > 0) graphics.fill(bx, by, bx + fill, by + bh, 0xFF7CE842);

        // Barra do tanque de saída (16.000 mB).
        int tx = x + 110;
        int ty = y + 40;
        int tw = 56;
        int th = 22;
        graphics.fill(tx - 1, ty - 1, tx + tw + 1, ty + th + 1, 0xFF5A3720);
        graphics.fill(tx, ty, tx + tw, ty + th, 0xFF303030);
        int mb = menu.getData(JuicerBlockEntity.DATA_FLUID_MB);
        int tFill = Math.clamp((int) ((long) mb * tw / JuicerBlockEntity.TANK_CAPACITY), 0, tw);
        int kind = menu.getData(JuicerBlockEntity.DATA_FLUID_KIND);
        int fColor = kind == 3 ? 0xFFE65100 : (kind == 2 ? 0xFF1E88E5 : 0xFF7CE842);
        if (tFill > 0) graphics.fill(tx, ty, tx + tFill, ty + th, fColor);
    }

    private void drawGhost(GuiGraphics graphics, int slotIndex, ItemStack ghost, int sx, int sy) {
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
                StationStatus.byId(menu.getData(JuicerBlockEntity.DATA_STATUS)),
                imageWidth, titleLabelX, titleLabelY);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, SteampunkUi.TEXT_MUTED, false);

        int mb = menu.getData(JuicerBlockEntity.DATA_FLUID_MB);
        ScreenText.drawCenteredFitted(graphics, font, Component.literal(mb + " mB"), 138, 47, 52, 0xFFFFFF, true);

        int bx = imageWidth - 8;
        int mask = menu.getData(JuicerBlockEntity.DATA_UPGRADES);
        if ((mask & StructureUpgrades.MASK_CRANK_ACTIVE) != 0) {
            String tag = "+50%";
            bx -= font.width(tag);
            graphics.drawString(font, tag, bx, 72, SteampunkUi.TEXT_OK, false);
            bx -= 4;
        }
        if ((mask & StructureUpgrades.MASK_ENERGY) != 0) {
            String tag = "RF";
            bx -= font.width(tag);
            graphics.drawString(font, tag, bx, 72, SteampunkUi.TEXT_ERR, false);
            bx -= 4;
        }
        Component hint = Component.translatable("golemmancy.screen.juicer.hint");
        ScreenText.drawFitted(graphics, font, hint, 8, 72, Math.max(30, bx - 8), SteampunkUi.TEXT_OK, false);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (ScreenText.renderHeaderTooltipIfTruncated(graphics, font, title,
                StationStatus.byId(menu.getData(JuicerBlockEntity.DATA_STATUS)),
                leftPos, topPos, imageWidth, titleLabelX, titleLabelY, mouseX, mouseY)) {
            return;
        }
        super.renderTooltip(graphics, mouseX, mouseY);
    }
}
