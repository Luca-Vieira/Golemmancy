package com.golemmancy.client.screen;

import com.golemmancy.registry.ModItems;
import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.brain.BrainCultivatorBlockEntity;
import com.golemmancy.structure.brain.BrainCultivatorMenu;
import com.golemmancy.structure.upgrade.StructureUpgrades;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Tela do Cultivador de Cérebros: escolhe Cérebro Simples ou Avançado e mostra bônus de Pesquisa/Upgrades. */
public class BrainCultivatorScreen extends AbstractContainerScreen<BrainCultivatorMenu> {
    private static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");

    private Button modeButton;

    public BrainCultivatorScreen(BrainCultivatorMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageHeight = BrainCultivatorMenu.INVENTORY_Y + 82;
        this.inventoryLabelY = BrainCultivatorMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        modeButton = addRenderableWidget(Button.builder(modeLabel(), b -> {
            if (minecraft != null && minecraft.gameMode != null) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, BrainCultivatorMenu.BUTTON_TOGGLE_MODE);
            }
        }).bounds(leftPos + 8, topPos + 18, 160, 16).build());
    }

    private Component modeLabel() {
        boolean adv = menu.getData(BrainCultivatorBlockEntity.DATA_MODE) == BrainCultivatorBlockEntity.MODE_ADVANCED;
        return Component.translatable(adv ? "golemmancy.screen.brain.mode_advanced"
                : "golemmancy.screen.brain.mode_simple");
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

        // Fantasma dos ingredientes quando o slot está vazio.
        boolean adv = menu.getData(BrainCultivatorBlockEntity.DATA_MODE) == BrainCultivatorBlockEntity.MODE_ADVANCED;
        ItemStack[] ghosts = adv
                ? new ItemStack[] {new ItemStack(ModItems.SIMPLE_BRAIN.get(), 1), new ItemStack(Items.DIAMOND, 2), new ItemStack(Items.GLOWSTONE_DUST, 4)}
                : new ItemStack[] {new ItemStack(Items.PAPER, 4), new ItemStack(Items.REDSTONE, 4), new ItemStack(Items.GOLD_INGOT, 2)};
        for (int i = 0; i < 3; i++) {
            if (!menu.slots.get(i).hasItem()) {
                int sx = x + BrainCultivatorMenu.INPUT_X + i * 20;
                int sy = y + BrainCultivatorMenu.INPUT_Y;
                graphics.renderFakeItem(ghosts[i], sx, sy);
                graphics.pose().pushPose();
                graphics.pose().translate(0, 0, 200);
                graphics.fill(sx, sy, sx + 16, sy + 16, 0xA08B8B8B);
                graphics.pose().popPose();
            }
        }

        // Barra de progresso entre entradas e saída.
        int bx = x + 90;
        int by = y + BrainCultivatorMenu.INPUT_Y + 4;
        int bw = 38;
        int bh = 8;
        graphics.fill(bx - 1, by - 1, bx + bw + 1, by + bh + 1, 0xFF373737);
        graphics.fill(bx, by, bx + bw, by + bh, 0xFF606060);
        int progress = menu.getData(BrainCultivatorBlockEntity.DATA_PROGRESS);
        int total = Math.max(1, menu.getData(BrainCultivatorBlockEntity.DATA_TOTAL));
        int fill = Math.clamp((int) ((long) progress * bw / total), 0, bw);
        if (fill > 0) {
            graphics.fill(bx, by, bx + fill, by + bh, adv ? 0xFF9C4CD4 : 0xFF45A852);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        ScreenText.drawStationHeader(graphics, font, title,
                StationStatus.byId(menu.getData(BrainCultivatorBlockEntity.DATA_STATUS)),
                imageWidth, titleLabelX, titleLabelY);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);

        boolean adv = menu.getData(BrainCultivatorBlockEntity.DATA_MODE) == BrainCultivatorBlockEntity.MODE_ADVANCED;
        Component req = Component.translatable(adv ? "golemmancy.screen.brain.req_advanced"
                : "golemmancy.screen.brain.req_simple");

        // Selos à direita (Pesquisa +50%, Manivela +50%).
        int bx = imageWidth - 8;
        if (menu.getData(BrainCultivatorBlockEntity.DATA_BENCH_BONUS) != 0) {
            String tag = "+50% Pesq";
            bx -= font.width(tag);
            graphics.drawString(font, tag, bx, 72, 0x2E7D32, false);
            bx -= 4;
        }
        int mask = menu.getData(BrainCultivatorBlockEntity.DATA_UPGRADES);
        if ((mask & StructureUpgrades.MASK_CRANK_ACTIVE) != 0) {
            String tag = "+50%";
            bx -= font.width(tag);
            graphics.drawString(font, tag, bx, 72, 0x2E7D32, false);
            bx -= 4;
        }
        ScreenText.drawFitted(graphics, font, req, 8, 72, Math.max(30, bx - 8), 0x1E5E8A, false);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (ScreenText.renderHeaderTooltipIfTruncated(graphics, font, title,
                StationStatus.byId(menu.getData(BrainCultivatorBlockEntity.DATA_STATUS)),
                leftPos, topPos, imageWidth, titleLabelX, titleLabelY, mouseX, mouseY)) {
            return;
        }
        super.renderTooltip(graphics, mouseX, mouseY);
    }
}
