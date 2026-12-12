package com.golemmancy.client.screen;

import com.golemmancy.structure.stock.ItemStockBlockEntity;
import com.golemmancy.structure.stock.ItemStockMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Tela de configuração do Estoque de Itens (somente golems inserem/retiram).
 * O jogador pode clicar com um item para travar o filtro fantasma de cada compartimento,
 * ou clicar com botão direito para destravar.
 */
public class ItemStockScreen extends AbstractContainerScreen<ItemStockMenu> {
    private static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");
    private static final int ROW_X = 10;
    private static final int ROW_W = 156;
    private static final int ROW_H = 16;

    public ItemStockScreen(ItemStockMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageHeight = 176;
        this.inventoryLabelY = 82;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    private int rowY(int index) {
        int count = menu.getSlotCount();
        return count == 1 ? 34 : 17 + index * 16;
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
            if (!slot.isActive()) continue;
            graphics.blitSprite(SLOT_SPRITE, x + slot.x - 1, y + slot.y - 1, 18, 18);
        }

        int count = menu.getSlotCount();
        for (int i = 0; i < count; i++) {
            int rx = x + ROW_X;
            int ry = y + rowY(i);
            boolean hovered = mouseX >= rx && mouseX < rx + ROW_W && mouseY >= ry && mouseY < ry + ROW_H;
            boolean locked = menu.isLocked(i);
            int border = hovered ? 0xFFFFFFFF : (locked ? 0xFFC8A030 : 0xFF373737);
            graphics.fill(rx - 1, ry - 1, rx + ROW_W + 1, ry + ROW_H + 1, border);
            graphics.fill(rx, ry, rx + ROW_W, ry + ROW_H, 0xFF8B8B8B);

            int amount = menu.getCount(i);
            if (amount > 0) {
                int fill = Math.clamp((int) ((long) amount * (ROW_W - 18) / ItemStockBlockEntity.SLOT_CAPACITY), 1, ROW_W - 18);
                graphics.fill(rx + 18, ry + 1, rx + 18 + fill, ry + ROW_H - 1, 0xFF4F87B5);
            }
            ItemStack item = menu.getPreviewItem(i);
            if (!item.isEmpty()) {
                graphics.renderItem(item, rx, ry);
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        ScreenText.drawFitted(graphics, font, title, titleLabelX, titleLabelY, imageWidth - 16, 0x404040, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);

        int count = menu.getSlotCount();
        for (int i = 0; i < count; i++) {
            int ty = rowY(i) + 4;
            int amount = menu.getCount(i);
            boolean locked = menu.isLocked(i);
            ItemStack item = menu.getPreviewItem(i);
            Component label;
            if (item.isEmpty()) {
                label = Component.translatable("golemmancy.screen.stock.empty");
            } else {
                String prefix = locked ? "★ " : "";
                label = Component.translatable("golemmancy.screen.item_stock.entry",
                        prefix + ScreenText.fit(font, item.getHoverName().getString(), 64),
                        amount, ItemStockBlockEntity.SLOT_CAPACITY);
            }
            ScreenText.drawFitted(graphics, font, label, ROW_X + 20, ty, ROW_W - 22, locked ? 0xFFFFE082 : 0xFFFFFF, true);
        }
        if (count == 1) {
            ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.item_stock.hint"),
                    8, 56, imageWidth - 16, 0x555555, false);
            ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.stock.golem_only"),
                    8, 67, imageWidth - 16, 0x606060, false);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 || button == 1) {
            int count = menu.getSlotCount();
            for (int i = 0; i < count; i++) {
                int rx = leftPos + ROW_X;
                int ry = topPos + rowY(i);
                if (mouseX >= rx && mouseX < rx + ROW_W && mouseY >= ry && mouseY < ry + ROW_H) {
                    int action = button == 1 ? ItemStockMenu.ACTION_CLEAR_LOCK : ItemStockMenu.ACTION_SET_OR_TOGGLE;
                    int encoded = ItemStockMenu.encodeButton(i, action);
                    if (minecraft != null && minecraft.gameMode != null) {
                        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, encoded);
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }
}
