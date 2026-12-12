package com.golemmancy.client.screen;

import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.furnace.GreatFurnaceBlockEntity;
import com.golemmancy.structure.furnace.GreatFurnaceMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Tela do Fornão: usa o fundo da fornalha do Minecraft, com espaços a mais desenhados por cima. */
public class GreatFurnaceScreen extends AbstractContainerScreen<GreatFurnaceMenu> {
    private static final ResourceLocation BACKGROUND = ResourceLocation.withDefaultNamespace("textures/gui/container/furnace.png");
    private static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");
    private static final ResourceLocation LIT_SPRITE = ResourceLocation.withDefaultNamespace("container/furnace/lit_progress");
    private static final ResourceLocation BURN_SPRITE = ResourceLocation.withDefaultNamespace("container/furnace/burn_progress");

    private Button freeButton;

    public GreatFurnaceScreen(GreatFurnaceMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
    }

    @Override
    protected void init() {
        super.init();
        freeButton = addRenderableWidget(Button.builder(freeLabel(), b -> {
                    if (minecraft != null && minecraft.gameMode != null) {
                        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, GreatFurnaceMenu.BUTTON_FREE_CRAFTING);
                    }
                })
                .bounds(leftPos + 76, topPos + 56, 60, 14)
                .tooltip(Tooltip.create(Component.translatable("golemmancy.screen.station.free_crafting.tooltip")))
                .build());
    }

    private Component freeLabel() {
        boolean free = menu.getData(GreatFurnaceBlockEntity.DATA_FREE) != 0;
        return Component.translatable(free ? "golemmancy.screen.station.free_on" : "golemmancy.screen.station.free_off");
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (freeButton != null) freeButton.setMessage(freeLabel());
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
        graphics.blit(BACKGROUND, x, y, 0, 0, imageWidth, imageHeight);
        // A fornalha comum só tem 1 entrada e 1 saída: desenha os espaços a mais.
        for (int i = 0; i < 2; i++) {
            int[] p = GreatFurnaceMenu.INPUT_POS[i];
            graphics.blitSprite(SLOT_SPRITE, x + p[0] - 1, y + p[1] - 1, 18, 18);
        }
        for (int i = 1; i < 3; i++) {
            int[] p = GreatFurnaceMenu.OUTPUT_POS[i];
            graphics.blitSprite(SLOT_SPRITE, x + p[0] - 1, y + p[1] - 1, 18, 18);
        }
        int[] r = GreatFurnaceMenu.RECIPE_POS;
        graphics.blitSprite(SLOT_SPRITE, x + r[0] - 1, y + r[1] - 1, 18, 18);
        // Borda dourada no espaço da receita.
        graphics.renderOutline(x + r[0] - 2, y + r[1] - 2, 20, 20, 0xFFC8A040);

        int burn = menu.getData(GreatFurnaceBlockEntity.DATA_BURN);
        int burnTotal = menu.getData(GreatFurnaceBlockEntity.DATA_BURN_TOTAL);
        if (burn > 0 && burnTotal > 0) {
            int h = Mth.ceil(burn / (float) burnTotal * 13.0F) + 1;
            graphics.blitSprite(LIT_SPRITE, 14, 14, 0, 14 - h, x + 56, y + 36 + 14 - h, 14, h);
        }
        int progress = menu.getData(GreatFurnaceBlockEntity.DATA_PROGRESS);
        int total = menu.getData(GreatFurnaceBlockEntity.DATA_TOTAL);
        int w = total > 0 ? Mth.ceil(progress / (float) total * 24.0F) : 0;
        graphics.blitSprite(BURN_SPRITE, 24, 16, 0, 0, x + 79, y + 34, w, 16);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        ScreenText.drawStationHeader(graphics, font, title,
                StationStatus.byId(menu.getData(GreatFurnaceBlockEntity.DATA_STATUS)),
                imageWidth, titleLabelX, titleLabelY);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (ScreenText.renderHeaderTooltipIfTruncated(graphics, font, title,
                StationStatus.byId(menu.getData(GreatFurnaceBlockEntity.DATA_STATUS)),
                leftPos, topPos, imageWidth, titleLabelX, titleLabelY, mouseX, mouseY)) {
            return;
        }
        Slot hovered = this.hoveredSlot;
        if (hovered instanceof GreatFurnaceMenu.RecipeSlot && menu.getCarried().isEmpty()) {
            graphics.renderComponentTooltip(font, java.util.List.of(
                    Component.translatable("golemmancy.screen.station.recipe"),
                    hovered.hasItem() ? hovered.getItem().getHoverName()
                            : Component.translatable("golemmancy.screen.station.recipe_none"),
                    Component.translatable("golemmancy.screen.station.recipe_hint")), mouseX, mouseY);
            return;
        }
        super.renderTooltip(graphics, mouseX, mouseY);
    }
}
