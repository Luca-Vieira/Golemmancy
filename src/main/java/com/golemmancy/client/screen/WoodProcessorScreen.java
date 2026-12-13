package com.golemmancy.client.screen;

import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.upgrade.StructureUpgrades;
import com.golemmancy.structure.wood.WoodProcessorBlockEntity;
import com.golemmancy.structure.wood.WoodProcessorMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Tela do Processador de Madeira: alterna entre Tábuas (6×), Gravetos (12×), Descascado e Lajes (12×). */
public class WoodProcessorScreen extends AbstractContainerScreen<WoodProcessorMenu> {
    private static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");
    private Button modeButton;

    public WoodProcessorScreen(WoodProcessorMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageHeight = WoodProcessorMenu.INVENTORY_Y + 82;
        this.inventoryLabelY = WoodProcessorMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        modeButton = addRenderableWidget(Button.builder(modeLabel(), b -> {
            if (minecraft != null && minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, WoodProcessorMenu.BUTTON_CYCLE_MODE);
            }
        }).bounds(leftPos + 8, topPos + 18, 160, 16).build());
    }

    private Component modeLabel() {
        int m = Math.floorMod(menu.getData(WoodProcessorBlockEntity.DATA_MODE), WoodProcessorBlockEntity.MODE_COUNT);
        return Component.translatable("golemmancy.screen.wood.mode_" + m);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (modeButton != null) modeButton.setMessage(modeLabel());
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

        if (!menu.slots.get(0).hasItem()) {
            int sx = x + WoodProcessorMenu.INPUT_X;
            int sy = y + WoodProcessorMenu.SLOTS_Y;
            graphics.renderFakeItem(new ItemStack(Items.OAK_LOG), sx, sy);
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 200);
            graphics.fill(sx, sy, sx + 16, sy + 16, 0xA08B8B8B);
            graphics.pose().popPose();
        }

        int bx = x + 54;
        int by = y + WoodProcessorMenu.SLOTS_Y + 4;
        int bw = 50;
        int bh = 8;
        graphics.fill(bx - 1, by - 1, bx + bw + 1, by + bh + 1, 0xFF373737);
        graphics.fill(bx, by, bx + bw, by + bh, 0xFF606060);
        int progress = menu.getData(WoodProcessorBlockEntity.DATA_PROGRESS);
        int total = Math.max(1, menu.getData(WoodProcessorBlockEntity.DATA_TOTAL));
        int fill = Math.clamp((int) ((long) progress * bw / total), 0, bw);
        if (fill > 0) graphics.fill(bx, by, bx + fill, by + bh, 0xFF8D5A2B);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        ScreenText.drawStationHeader(graphics, font, title,
                StationStatus.byId(menu.getData(WoodProcessorBlockEntity.DATA_STATUS)),
                imageWidth, titleLabelX, titleLabelY);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);

        int bx = imageWidth - 8;
        int mask = menu.getData(WoodProcessorBlockEntity.DATA_UPGRADES);
        if ((mask & StructureUpgrades.MASK_CRANK_ACTIVE) != 0) {
            String tag = "+50%";
            bx -= font.width(tag);
            graphics.drawString(font, tag, bx, 70, 0x2E7D32, false);
            bx -= 4;
        }
        if ((mask & StructureUpgrades.MASK_ENERGY) != 0) {
            String tag = "RF";
            bx -= font.width(tag);
            graphics.drawString(font, tag, bx, 70, 0xB82E22, false);
            bx -= 4;
        }
        Component hint = Component.translatable("golemmancy.screen.wood.hint");
        ScreenText.drawFitted(graphics, font, hint, 8, 70, Math.max(30, bx - 8), 0x5A3A1A, false);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (ScreenText.renderHeaderTooltipIfTruncated(graphics, font, title,
                StationStatus.byId(menu.getData(WoodProcessorBlockEntity.DATA_STATUS)),
                leftPos, topPos, imageWidth, titleLabelX, titleLabelY, mouseX, mouseY)) {
            return;
        }
        super.renderTooltip(graphics, mouseX, mouseY);
    }
}
