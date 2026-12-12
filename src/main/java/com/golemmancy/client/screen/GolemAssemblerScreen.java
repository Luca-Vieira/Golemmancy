package com.golemmancy.client.screen;

import java.util.List;

import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.assembler.GolemAssemblerBlockEntity;
import com.golemmancy.structure.assembler.GolemAssemblerMenu;
import com.golemmancy.structure.assembler.GolemAssemblerRecipes;
import com.golemmancy.structure.assembler.GolemAssemblyRecipe;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

/** Tela da Montadora de Golems: seletor de receita (inclusive customizadas), catalisador, progresso e saídas. */
public class GolemAssemblerScreen extends AbstractContainerScreen<GolemAssemblerMenu> {
    private static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");

    public GolemAssemblerScreen(GolemAssemblerMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageHeight = GolemAssemblerMenu.INVENTORY_Y + 82;
        this.inventoryLabelY = GolemAssemblerMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(Button.builder(Component.literal("<"), b -> press(GolemAssemblerMenu.BUTTON_PREV))
                .bounds(leftPos + 8, topPos + 18, 16, 16).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> press(GolemAssemblerMenu.BUTTON_NEXT))
                .bounds(leftPos + 134, topPos + 18, 16, 16).build());
        addRenderableWidget(Button.builder(Component.literal("×"), b -> press(GolemAssemblerMenu.BUTTON_CLEAR))
                .bounds(leftPos + 152, topPos + 18, 16, 16).build());
    }

    private void press(int id) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    private GolemAssemblyRecipe selectedRecipe() {
        if (minecraft == null || minecraft.level == null) return null;
        RecipeHolder<GolemAssemblyRecipe> holder = GolemAssemblerRecipes.byIndex(
                minecraft.level, menu.getData(GolemAssemblerBlockEntity.DATA_RECIPE));
        return holder == null ? null : holder.value();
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

        // Caixa da receita selecionada.
        graphics.fill(x + 26, y + 18, x + 132, y + 34, 0xFF8B8B8B);

        for (var slot : menu.slots) {
            graphics.blitSprite(SLOT_SPRITE, x + slot.x - 1, y + slot.y - 1, 18, 18);
        }
        // Borda dourada no espaço opcional de catalisador.
        graphics.renderOutline(x + GolemAssemblerMenu.CATALYST_X - 2, y + GolemAssemblerMenu.CATALYST_Y - 2, 20, 20, 0xFFC8A040);

        GolemAssemblyRecipe recipe = selectedRecipe();
        if (recipe != null) {
            // Desenha o ícone do resultado e os ingredientes necessários acima dos 4 espaços de entrada.
            ItemStack result = recipe.result();
            graphics.renderFakeItem(result, x + 28, y + 18);
            List<SizedIngredient> reqs = recipe.ingredients();
            long cycle = minecraft != null && minecraft.level != null ? minecraft.level.getGameTime() / 20L : 0L;
            for (int i = 0; i < reqs.size() && i < GolemAssemblerBlockEntity.INPUT_COUNT; i++) {
                ItemStack[] options = reqs.get(i).getItems();
                if (options.length == 0) continue;
                ItemStack sample = options[(int) (cycle % options.length)];
                int ix = x + GolemAssemblerMenu.INPUT_X + i * 18;
                int iy = y + GolemAssemblerMenu.INPUT_Y - 20;
                graphics.renderFakeItem(sample, ix, iy);
                graphics.renderItemDecorations(font, sample, ix, iy);
            }
        }

        // Barra horizontal de progresso entre entradas e saídas.
        int bx = x + 94;
        int by = y + GolemAssemblerMenu.INPUT_Y + 4;
        int bw = 28;
        int bh = 8;
        graphics.fill(bx - 1, by - 1, bx + bw + 1, by + bh + 1, 0xFF373737);
        graphics.fill(bx, by, bx + bw, by + bh, 0xFF8B8B8B);
        int progress = menu.getData(GolemAssemblerBlockEntity.DATA_PROGRESS);
        int total = Math.max(1, menu.getData(GolemAssemblerBlockEntity.DATA_TOTAL));
        int fill = Math.clamp((int) ((long) progress * bw / total), 0, bw);
        if (fill > 0) {
            graphics.fill(bx, by, bx + fill, by + bh, 0xFF3FA656);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        ScreenText.drawStationHeader(graphics, font, title,
                StationStatus.byId(menu.getData(GolemAssemblerBlockEntity.DATA_STATUS)),
                imageWidth, titleLabelX, titleLabelY);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);

        GolemAssemblyRecipe recipe = selectedRecipe();
        if (recipe == null) {
            ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.assembler.none"),
                    30, 22, 100, 0xE0E0E0, true);
        } else {
            ScreenText.drawFitted(graphics, font, recipe.result().getHoverName(),
                    46, 22, 82, 0xFFFFFF, true);
        }
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (ScreenText.renderHeaderTooltipIfTruncated(graphics, font, title,
                StationStatus.byId(menu.getData(GolemAssemblerBlockEntity.DATA_STATUS)),
                leftPos, topPos, imageWidth, titleLabelX, titleLabelY, mouseX, mouseY)) {
            return;
        }
        if (menu.getCarried().isEmpty() && hoveredSlot != null
                && hoveredSlot.index == GolemAssemblerBlockEntity.CATALYST_SLOT && !hoveredSlot.hasItem()) {
            graphics.renderComponentTooltip(font, List.of(
                    Component.translatable("golemmancy.screen.assembler.catalyst"),
                    Component.translatable("golemmancy.screen.assembler.catalyst.redstone"),
                    Component.translatable("golemmancy.screen.assembler.catalyst.glowstone")), mouseX, mouseY);
            return;
        }
        super.renderTooltip(graphics, mouseX, mouseY);
    }
}
