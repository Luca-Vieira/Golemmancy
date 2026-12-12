package com.golemmancy.client.screen;

import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.portal.DimensionalPortalBlockEntity;
import com.golemmancy.structure.portal.DimensionalPortalMenu;
import com.golemmancy.structure.upgrade.StructureUpgrades;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Tela do Portal Dimensional (§8.4): escolhe o nível do Blob (1, 2 ou 3) e acompanha a arena. */
public class DimensionalPortalScreen extends AbstractContainerScreen<DimensionalPortalMenu> {
    private static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");

    private Button tierButton;

    public DimensionalPortalScreen(DimensionalPortalMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageHeight = DimensionalPortalMenu.INVENTORY_Y + 82;
        this.inventoryLabelY = DimensionalPortalMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        tierButton = addRenderableWidget(Button.builder(tierLabel(), b -> {
            if (minecraft != null && minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, DimensionalPortalMenu.BUTTON_CYCLE_TIER);
            }
        }).bounds(leftPos + 8, topPos + 18, 160, 16).build());
    }

    private Component tierLabel() {
        int tier = Math.clamp(menu.getData(DimensionalPortalBlockEntity.DATA_TIER), 1, 3);
        return Component.translatable("golemmancy.screen.portal.tier_" + tier);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (tierButton != null) tierButton.setMessage(tierLabel());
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

        // Fantasma de catalisador no slot vazio.
        if (!menu.slots.get(0).hasItem()) {
            int sx = x + DimensionalPortalMenu.INPUT_X;
            int sy = y + DimensionalPortalMenu.INPUT_Y;
            graphics.renderFakeItem(new ItemStack(Items.ROTTEN_FLESH), sx, sy);
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 200);
            graphics.fill(sx, sy, sx + 16, sy + 16, 0xA08B8B8B);
            graphics.pose().popPose();
        }

        // Barra de invocação à direita do slot.
        int bx = x + 50;
        int by = y + 48;
        int bw = 114;
        int bh = 8;
        graphics.fill(bx - 1, by - 1, bx + bw + 1, by + bh + 1, 0xFF373737);
        graphics.fill(bx, by, bx + bw, by + bh, 0xFF505050);
        int progress = menu.getData(DimensionalPortalBlockEntity.DATA_PROGRESS);
        int total = Math.max(1, menu.getData(DimensionalPortalBlockEntity.DATA_TOTAL));
        int fill = Math.clamp((int) ((long) progress * bw / total), 0, bw);
        if (fill > 0) {
            int tier = menu.getData(DimensionalPortalBlockEntity.DATA_TIER);
            int color = tier >= 3 ? 0xFFB02255 : (tier == 2 ? 0xFF9C4CD4 : 0xFF6B48B8);
            graphics.fill(bx, by, bx + fill, by + bh, color);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        ScreenText.drawStationHeader(graphics, font, title,
                StationStatus.byId(menu.getData(DimensionalPortalBlockEntity.DATA_STATUS)),
                imageWidth, titleLabelX, titleLabelY);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);

        int blobs = menu.getData(DimensionalPortalBlockEntity.DATA_ACTIVE_BLOBS);
        int kills = menu.getData(DimensionalPortalBlockEntity.DATA_KILLS);
        Component stats = Component.translatable("golemmancy.screen.portal.stats",
                blobs, DimensionalPortalBlockEntity.MAX_ACTIVE_BLOBS, kills);
        ScreenText.drawFitted(graphics, font, stats, 50, 60, imageWidth - 58, 0x404040, false);

        int tier = Math.clamp(menu.getData(DimensionalPortalBlockEntity.DATA_TIER), 1, 3);
        Component req = Component.translatable("golemmancy.screen.portal.req_" + tier);

        int bx = imageWidth - 8;
        int mask = menu.getData(DimensionalPortalBlockEntity.DATA_UPGRADES);
        if ((mask & StructureUpgrades.MASK_CRANK_ACTIVE) != 0) {
            String tag = "+50%";
            bx -= font.width(tag);
            graphics.drawString(font, tag, bx, 74, 0x2E7D32, false);
            bx -= 4;
        }
        ScreenText.drawFitted(graphics, font, req, 8, 74, Math.max(30, bx - 8), 0x6A1B7A, false);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (ScreenText.renderHeaderTooltipIfTruncated(graphics, font, title,
                StationStatus.byId(menu.getData(DimensionalPortalBlockEntity.DATA_STATUS)),
                leftPos, topPos, imageWidth, titleLabelX, titleLabelY, mouseX, mouseY)) {
            return;
        }
        super.renderTooltip(graphics, mouseX, mouseY);
    }
}
