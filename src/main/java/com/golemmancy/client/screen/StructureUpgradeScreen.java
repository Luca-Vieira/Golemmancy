package com.golemmancy.client.screen;

import com.golemmancy.structure.upgrade.StructureUpgradeBlock;
import com.golemmancy.structure.upgrade.StructureUpgradeBlockEntity;
import com.golemmancy.structure.upgrade.StructureUpgradeMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Tela dos upgrades de bloco único (Combustão, Líquidos e Energia), mostrando reserva e eficiência. */
public class StructureUpgradeScreen extends AbstractContainerScreen<StructureUpgradeMenu> {
    private static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");
    private static final int BAR_X = 16;
    private static final int BAR_Y = 34;
    private static final int BAR_W = 144;
    private static final int BAR_H = 12;

    public StructureUpgradeScreen(StructureUpgradeMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageHeight = 166;
        this.inventoryLabelY = 72;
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

        if (menu.getKind() != StructureUpgradeBlock.Kind.COMBUSTION) {
            int bx = x + BAR_X;
            int by = y + BAR_Y;
            graphics.fill(bx - 1, by - 1, bx + BAR_W + 1, by + BAR_H + 1, 0xFF373737);
            graphics.fill(bx, by, bx + BAR_W, by + BAR_H, 0xFF555555);

            int amount = menu.getAmount();
            int cap = menu.getCapacity();
            int fill = Math.clamp((int) ((long) amount * BAR_W / cap), 0, BAR_W);
            if (fill > 0) {
                int mainColor = barColor();
                int topColor = barHighlight();
                graphics.fill(bx, by, bx + fill, by + BAR_H, mainColor);
                graphics.fill(bx, by, bx + fill, by + 3, topColor);
            }
        }
    }

    private int barColor() {
        if (menu.getKind() == StructureUpgradeBlock.Kind.ENERGY) return 0xFFD43B2C;
        return switch (menu.getFluidKind()) {
            case StructureUpgradeBlockEntity.FLUID_WATER -> 0xFF3574D6;
            case StructureUpgradeBlockEntity.FLUID_JUICE -> 0xFF66C936;
            case StructureUpgradeBlockEntity.FLUID_LAVA -> 0xFFE35D18;
            default -> 0xFF3FA8A8;
        };
    }

    private int barHighlight() {
        if (menu.getKind() == StructureUpgradeBlock.Kind.ENERGY) return 0xFFFF7A48;
        return switch (menu.getFluidKind()) {
            case StructureUpgradeBlockEntity.FLUID_WATER -> 0xFF6BA6FF;
            case StructureUpgradeBlockEntity.FLUID_JUICE -> 0xFF9DF266;
            case StructureUpgradeBlockEntity.FLUID_LAVA -> 0xFFFF9B42;
            default -> 0xFF7AD9D9;
        };
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        ScreenText.drawFitted(graphics, font, title, titleLabelX, titleLabelY, imageWidth - 16, 0x404040, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);

        int attached = menu.getAttachedCount();
        Component status;
        int color;
        if (attached == 0) {
            status = Component.translatable("golemmancy.screen.upgrade.detached");
            color = 0xAA2222;
        } else if (attached == 1) {
            status = Component.translatable("golemmancy.screen.upgrade.eff_full");
            color = 0x2E7D32;
        } else {
            status = Component.translatable("golemmancy.screen.upgrade.eff_half", attached);
            color = 0x8A6D00;
        }
        ScreenText.drawFitted(graphics, font, status, 8, 19, imageWidth - 16, color, false);

        if (menu.getKind() == StructureUpgradeBlock.Kind.COMBUSTION) {
            ScreenText.drawCenteredFitted(graphics, font, Component.translatable("golemmancy.screen.upgrade.fuel_hint"),
                    imageWidth / 2, 56, imageWidth - 16, 0x555555, false);
        } else if (menu.getKind() == StructureUpgradeBlock.Kind.ENERGY) {
            Component text = Component.translatable("golemmancy.screen.energy_stock.stored",
                    menu.getAmount(), menu.getCapacity());
            ScreenText.drawFitted(graphics, font, text, BAR_X, BAR_Y + BAR_H + 5, BAR_W, 0x404040, false);
        } else {
            Component fluidName = switch (menu.getFluidKind()) {
                case StructureUpgradeBlockEntity.FLUID_WATER -> Component.translatable("block.minecraft.water");
                case StructureUpgradeBlockEntity.FLUID_JUICE -> Component.translatable("fluid_type.golemmancy.juice");
                case StructureUpgradeBlockEntity.FLUID_LAVA -> Component.translatable("block.minecraft.lava");
                case StructureUpgradeBlockEntity.FLUID_OTHER -> Component.translatable("golemmancy.screen.upgrade.fluid_other");
                default -> Component.translatable("golemmancy.screen.stock.empty");
            };
            Component text = Component.translatable("golemmancy.screen.upgrade.fluid_stored",
                    fluidName, menu.getAmount(), menu.getCapacity());
            ScreenText.drawFitted(graphics, font, text, BAR_X, BAR_Y + BAR_H + 5, BAR_W, 0x404040, false);
        }
    }
}
