package com.golemmancy.client.screen;

import com.golemmancy.registry.ModFluids;
import com.golemmancy.structure.fluid.FluidStockBlockEntity;
import com.golemmancy.structure.fluid.FluidStockMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

/** Tela do Estoque de Líquidos: mostra 1 (Pequeno) ou 4 (Grande) tanques com cor, nome e volume. */
public class FluidStockScreen extends AbstractContainerScreen<FluidStockMenu> {
    private static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");

    public FluidStockScreen(FluidStockMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageHeight = 176;
        this.inventoryLabelY = 82;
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

        int count = Math.clamp(menu.getData(FluidStockBlockEntity.DATA_TANK_COUNT), 1, FluidStockBlockEntity.MAX_TANKS);
        for (int i = 0; i < count; i++) {
            int by = y + barY(i, count);
            int bx = x + 12;
            int bw = 152;
            int bh = 12;
            boolean hovered = mouseX >= bx && mouseX < bx + bw && mouseY >= by && mouseY < by + bh;
            boolean locked = menu.isLocked(i);
            int border = hovered ? 0xFFFFFFFF : (locked ? 0xFFC8A030 : 0xFF373737);
            graphics.fill(bx - 1, by - 1, bx + bw + 1, by + bh + 1, border);
            graphics.fill(bx, by, bx + bw, by + bh, 0xFF606060);

            int amount = menu.getData(FluidStockBlockEntity.DATA_AMOUNT_START + i);
            int fid = menu.getData(FluidStockBlockEntity.DATA_FLUID_START + i);
            if (amount > 0 && fid >= 0) {
                int fill = Math.clamp((int) ((long) amount * bw / FluidStockBlockEntity.TANK_CAPACITY), 1, bw);
                Fluid fluid = BuiltInRegistries.FLUID.byId(fid);
                graphics.fill(bx, by, bx + fill, by + bh, colorFor(fluid));
            }
        }
    }

    private static int barY(int index, int count) {
        return count == 1 ? 32 : 18 + index * 15;
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        ScreenText.drawFitted(graphics, font, title, titleLabelX, titleLabelY, imageWidth - 16, 0x404040, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);

        int count = Math.clamp(menu.getData(FluidStockBlockEntity.DATA_TANK_COUNT), 1, FluidStockBlockEntity.MAX_TANKS);
        for (int i = 0; i < count; i++) {
            int ty = barY(i, count) + 2;
            int amount = menu.getData(FluidStockBlockEntity.DATA_AMOUNT_START + i);
            int fid = menu.getData(FluidStockBlockEntity.DATA_FLUID_START + i);
            boolean locked = menu.isLocked(i);
            Component label;
            if (fid < 0) {
                label = Component.translatable("golemmancy.screen.stock.empty");
            } else {
                Fluid fluid = BuiltInRegistries.FLUID.byId(fid);
                Component name = new FluidStack(fluid, Math.max(1, amount)).getHoverName();
                String prefix = locked ? "★ " : "";
                label = Component.translatable("golemmancy.screen.stock.entry",
                        prefix + name.getString(), amount, FluidStockBlockEntity.TANK_CAPACITY);
            }
            ScreenText.drawFitted(graphics, font, label, 16, ty, 144, locked ? 0xFFFFE082 : 0xFFFFFF, true);
        }
        if (count == 1) {
            ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.fluid_stock.hint"),
                    8, 52, imageWidth - 16, 0x555555, false);
            ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.stock.golem_only"),
                    8, 63, imageWidth - 16, 0x606060, false);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 || button == 1) {
            int count = Math.clamp(menu.getData(FluidStockBlockEntity.DATA_TANK_COUNT), 1, FluidStockBlockEntity.MAX_TANKS);
            for (int i = 0; i < count; i++) {
                int bx = leftPos + 12;
                int by = topPos + barY(i, count);
                if (mouseX >= bx && mouseX < bx + 152 && mouseY >= by && mouseY < by + 12) {
                    int action = button == 1 ? FluidStockMenu.ACTION_CLEAR_LOCK : FluidStockMenu.ACTION_SET_OR_TOGGLE;
                    if (minecraft != null && minecraft.gameMode != null) {
                        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, FluidStockMenu.encodeButton(i, action));
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private static int colorFor(Fluid fluid) {
        if (fluid == Fluids.WATER) return 0xFF2F78D8;
        if (fluid == Fluids.LAVA) return 0xFFE06018;
        if (fluid == ModFluids.JUICE.get()) return 0xFF6BC932;
        return 0xFF4CA8A8;
    }
}
