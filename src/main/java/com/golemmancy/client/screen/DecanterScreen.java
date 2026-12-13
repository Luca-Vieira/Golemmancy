package com.golemmancy.client.screen;

import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.decanter.DecanterBlockEntity;
import com.golemmancy.structure.decanter.DecanterMenu;
import com.golemmancy.structure.upgrade.StructureUpgrades;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Tela do Decantador: escolhe a receita (Líquido + itens → item) e mostra requisitos. */
public class DecanterScreen extends AbstractContainerScreen<DecanterMenu> {
    private static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");
    private Button recipeButton;

    public DecanterScreen(DecanterMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageHeight = DecanterMenu.INVENTORY_Y + 82;
        this.inventoryLabelY = DecanterMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        recipeButton = addRenderableWidget(Button.builder(recipeLabel(), b -> {
            if (minecraft != null && minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, DecanterMenu.BUTTON_CYCLE_RECIPE);
            }
        }).bounds(leftPos + 8, topPos + 18, 160, 16).build());
    }

    private Component recipeLabel() {
        int r = Math.floorMod(menu.getData(DecanterBlockEntity.DATA_RECIPE), DecanterBlockEntity.RECIPE_COUNT);
        return Component.translatable("golemmancy.screen.decanter.recipe_" + r);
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
        graphics.fill(x, y, x + imageWidth, y + imageHeight, 0xFFC6C6C6);
        graphics.fill(x, y, x + imageWidth, y + 1, 0xFFFFFFFF);
        graphics.fill(x, y, x + 1, y + imageHeight, 0xFFFFFFFF);
        graphics.fill(x, y + imageHeight - 1, x + imageWidth, y + imageHeight, 0xFF555555);
        graphics.fill(x + imageWidth - 1, y, x + imageWidth, y + imageHeight, 0xFF555555);

        for (var slot : menu.slots) {
            graphics.blitSprite(SLOT_SPRITE, x + slot.x - 1, y + slot.y - 1, 18, 18);
        }

        var r = DecanterBlockEntity.recipeFor(menu.getData(DecanterBlockEntity.DATA_RECIPE));
        drawGhost(graphics, 0, new ItemStack(r.itemA(), r.countA()), x + DecanterMenu.SLOT_A_X, y + DecanterMenu.SLOTS_Y);
        if (r.itemB() != null) {
            drawGhost(graphics, 1, new ItemStack(r.itemB(), r.countB()), x + DecanterMenu.SLOT_B_X, y + DecanterMenu.SLOTS_Y);
        }

        int bx = x + 70;
        int by = y + DecanterMenu.SLOTS_Y + 4;
        int bw = 48;
        int bh = 8;
        graphics.fill(bx - 1, by - 1, bx + bw + 1, by + bh + 1, 0xFF373737);
        graphics.fill(bx, by, bx + bw, by + bh, 0xFF555555);
        int progress = menu.getData(DecanterBlockEntity.DATA_PROGRESS);
        int total = Math.max(1, menu.getData(DecanterBlockEntity.DATA_TOTAL));
        int fill = Math.clamp((int) ((long) progress * bw / total), 0, bw);
        if (fill > 0) graphics.fill(bx, by, bx + fill, by + bh, 0xFF00ACC1);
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
                StationStatus.byId(menu.getData(DecanterBlockEntity.DATA_STATUS)),
                imageWidth, titleLabelX, titleLabelY);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);

        int r = Math.floorMod(menu.getData(DecanterBlockEntity.DATA_RECIPE), DecanterBlockEntity.RECIPE_COUNT);
        Component req = Component.translatable("golemmancy.screen.decanter.req_" + r);

        int bx = imageWidth - 8;
        int mask = menu.getData(DecanterBlockEntity.DATA_UPGRADES);
        if ((mask & StructureUpgrades.MASK_CRANK_ACTIVE) != 0) {
            String tag = "+50%";
            bx -= font.width(tag);
            graphics.drawString(font, tag, bx, 72, 0x2E7D32, false);
            bx -= 4;
        }
        if ((mask & StructureUpgrades.MASK_ENERGY) != 0) {
            String tag = "RF";
            bx -= font.width(tag);
            graphics.drawString(font, tag, bx, 72, 0xB82E22, false);
            bx -= 4;
        }
        ScreenText.drawFitted(graphics, font, req, 8, 72, Math.max(30, bx - 8), 0x006064, false);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (ScreenText.renderHeaderTooltipIfTruncated(graphics, font, title,
                StationStatus.byId(menu.getData(DecanterBlockEntity.DATA_STATUS)),
                leftPos, topPos, imageWidth, titleLabelX, titleLabelY, mouseX, mouseY)) {
            return;
        }
        super.renderTooltip(graphics, mouseX, mouseY);
    }
}
