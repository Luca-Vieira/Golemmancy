package com.golemmancy.client.screen;

import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.fluid.FluidPumpBlock;
import com.golemmancy.structure.fluid.FluidPumpBlockEntity;
import com.golemmancy.structure.fluid.FluidPumpMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Tela da Bomba de Líquidos: barra colorida do fluido, volume em mB, estado e dica de extração. */
public class FluidPumpScreen extends AbstractContainerScreen<FluidPumpMenu> {
    private static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");
    private static final int BAR_X = 16;
    private static final int BAR_Y = 30;
    private static final int BAR_W = 144;
    private static final int BAR_H = 14;

    public FluidPumpScreen(FluidPumpMenu menu, Inventory playerInventory, Component title) {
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

        int bx = x + BAR_X;
        int by = y + BAR_Y;
        graphics.fill(bx - 1, by - 1, bx + BAR_W + 1, by + BAR_H + 1, 0xFF373737);
        graphics.fill(bx, by, bx + BAR_W, by + BAR_H, 0xFF606060);

        int amount = menu.getData(FluidPumpBlockEntity.DATA_AMOUNT);
        int cap = Math.max(1, menu.getData(FluidPumpBlockEntity.DATA_CAPACITY));
        int fill = Math.clamp((int) ((long) amount * BAR_W / cap), 0, BAR_W);
        int kindOrdinal = menu.getData(FluidPumpBlockEntity.DATA_KIND);
        int mainColor = colorFor(kindOrdinal);
        int topColor = highlightFor(kindOrdinal);
        if (fill > 0) {
            graphics.fill(bx, by, bx + fill, by + BAR_H, mainColor);
            graphics.fill(bx, by, bx + fill, by + 3, topColor);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        ScreenText.drawStationHeader(graphics, font, title,
                StationStatus.byId(menu.getData(FluidPumpBlockEntity.DATA_STATUS)),
                imageWidth, titleLabelX, titleLabelY);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);

        int amount = menu.getData(FluidPumpBlockEntity.DATA_AMOUNT);
        int cap = menu.getData(FluidPumpBlockEntity.DATA_CAPACITY);
        ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.pump.tank", amount, cap),
                BAR_X, BAR_Y - 10, BAR_W, 0x404040, false);

        ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.pump.hint"),
                8, BAR_Y + BAR_H + 6, imageWidth - 16, 0x555555, false);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (ScreenText.renderHeaderTooltipIfTruncated(graphics, font, title,
                StationStatus.byId(menu.getData(FluidPumpBlockEntity.DATA_STATUS)),
                leftPos, topPos, imageWidth, titleLabelX, titleLabelY, mouseX, mouseY)) {
            return;
        }
        super.renderTooltip(graphics, mouseX, mouseY);
    }

    private static int colorFor(int ordinal) {
        FluidPumpBlock.Kind[] kinds = FluidPumpBlock.Kind.values();
        FluidPumpBlock.Kind kind = ordinal >= 0 && ordinal < kinds.length ? kinds[ordinal] : FluidPumpBlock.Kind.WATER;
        return switch (kind) {
            case WATER -> 0xFF2F78D8;
            case JUICE -> 0xFF6BC932;
            case LAVA -> 0xFFE06018;
        };
    }

    private static int highlightFor(int ordinal) {
        FluidPumpBlock.Kind[] kinds = FluidPumpBlock.Kind.values();
        FluidPumpBlock.Kind kind = ordinal >= 0 && ordinal < kinds.length ? kinds[ordinal] : FluidPumpBlock.Kind.WATER;
        return switch (kind) {
            case WATER -> 0xFF5FA3F5;
            case JUICE -> 0xFF9DF065;
            case LAVA -> 0xFFFF9840;
        };
    }
}
