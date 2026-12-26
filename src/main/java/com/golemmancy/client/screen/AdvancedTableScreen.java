package com.golemmancy.client.screen;

import java.util.List;

import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.table.AdvancedCraftingRecipe;
import com.golemmancy.structure.table.AdvancedCraftingRecipes;
import com.golemmancy.structure.table.AdvancedTableBlockEntity;
import com.golemmancy.structure.table.AdvancedTableMenu;
import com.golemmancy.structure.upgrade.StructureUpgrades;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Tela da Mesa Avançada: grade 3×3 fantasma da receita designada, entradas, saídas e crafting livre. */
public class AdvancedTableScreen extends AbstractContainerScreen<AdvancedTableMenu> {
    private static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");

    private SteampunkButton advSelectButton;
    private SteampunkButton freeButton;
    @javax.annotation.Nullable private SteampunkDropdown advDropdown;

    public AdvancedTableScreen(AdvancedTableMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 184;
        this.imageHeight = AdvancedTableMenu.INVENTORY_Y + 86;
        this.inventoryLabelY = AdvancedTableMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        advDropdown = null;
        addRenderableWidget(SteampunkButton.copper(leftPos + 7, topPos + 80, 38, 14,
                Component.translatable("golemmancy.screen.table.clear"), b -> {
                    advDropdown = null;
                    press(AdvancedTableMenu.BUTTON_CLEAR_PATTERN);
                }));
        advSelectButton = addRenderableWidget(SteampunkButton.brass(leftPos + 47, topPos + 80, 56, 14,
                        advLabel(), b -> toggleAdvDropdown())
                .withTooltip(Component.translatable("golemmancy.screen.table.adv_cycle")));
        freeButton = addRenderableWidget(SteampunkButton.brass(leftPos + 105, topPos + 80, 72, 14,
                        freeLabel(), b -> {
                            advDropdown = null;
                            press(AdvancedTableMenu.BUTTON_FREE_CRAFTING);
                        })
                .withTooltip(Component.translatable("golemmancy.screen.station.free_crafting.tooltip")));
    }

    private Component advLabel() {
        int advIdx = menu.getData(AdvancedTableBlockEntity.DATA_ADV_INDEX);
        Component lbl = Component.translatable("golemmancy.screen.table.adv_btn");
        if (advIdx >= 0 && minecraft != null && minecraft.level != null) {
            var h = AdvancedCraftingRecipes.byIndex(minecraft.level, advIdx);
            if (h != null) lbl = h.value().result().getHoverName();
        }
        return SteampunkDropdown.selectLabel(lbl, advDropdown != null);
    }

    private void toggleAdvDropdown() {
        if (advDropdown != null) {
            advDropdown = null;
            return;
        }
        if (minecraft == null || minecraft.level == null) return;
        var all = AdvancedCraftingRecipes.all(minecraft.level);
        if (all.isEmpty()) return;
        int cur = menu.getData(AdvancedTableBlockEntity.DATA_ADV_INDEX);
        List<SteampunkDropdown.Option> opts = new java.util.ArrayList<>(all.size());
        for (var h : all) {
            AdvancedCraftingRecipe adv = h.value();
            StringBuilder req = new StringBuilder();
            if (adv.requiresFluid()) req.append(adv.fluid().getAmount()).append("mB ").append(adv.fluid().getHoverName().getString());
            if (adv.requiresEnergy()) {
                if (!req.isEmpty()) req.append(" + ");
                req.append(adv.energy()).append(" RF");
            }
            opts.add(new SteampunkDropdown.Option(adv.result().getHoverName(),
                    req.isEmpty() ? null : Component.literal(req.toString())));
        }
        int curPos = cur < 0 ? -1 : cur;
        advDropdown = new SteampunkDropdown(leftPos + 20, topPos + 80, 14, 154, width, height, opts,
                Math.max(0, curPos), target -> {
                    advDropdown = null;
                    if (curPos < 0) {
                        for (int i = 0; i <= target; i++) press(AdvancedTableMenu.BUTTON_ADV_NEXT);
                    } else {
                        SteampunkDropdown.sendCycleClicks(minecraft, menu.containerId,
                                AdvancedTableMenu.BUTTON_ADV_NEXT, curPos, target, all.size());
                    }
                });
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (advDropdown != null) {
            if (advDropdown.mouseClicked(mouseX, mouseY, button)) return true;
            advDropdown = null;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (advDropdown != null && advDropdown.mouseScrolled(mouseX, mouseY, scrollY)) return true;
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private void press(int id) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    private Component freeLabel() {
        boolean free = menu.getData(AdvancedTableBlockEntity.DATA_FREE) != 0;
        return Component.translatable(free ? "golemmancy.screen.station.free_on" : "golemmancy.screen.station.free_off");
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (freeButton != null) freeButton.setMessage(freeLabel());
        if (advSelectButton != null) {
            advSelectButton.setSelected(advDropdown != null);
            advSelectButton.setMessage(advLabel());
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        if (advDropdown != null) {
            advDropdown.render(graphics, font, mouseX, mouseY);
            return;
        }
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        SteampunkUi.drawPanel(graphics, x, y, imageWidth, imageHeight, 14);

        for (var slot : menu.slots) {
            SteampunkUi.drawSlot(graphics, x + slot.x - 1, y + slot.y - 1);
        }

        // Borda dourada em volta da grade fantasma e da prévia do resultado.
        graphics.renderOutline(x + AdvancedTableMenu.PATTERN_X - 2, y + AdvancedTableMenu.PATTERN_Y - 2, 56, 56, 0xFFC8A040);
        graphics.renderOutline(x + AdvancedTableMenu.PREVIEW_X - 2, y + AdvancedTableMenu.PREVIEW_Y - 2, 20, 20, 0xFFC8A040);

        // Barra vertical de progresso abaixo da prévia.
        int bx = x + AdvancedTableMenu.PREVIEW_X + 2;
        int by = y + AdvancedTableMenu.PREVIEW_Y + 22;
        int bw = 12;
        int bh = 30;
        graphics.fill(bx - 1, by - 1, bx + bw + 1, by + bh + 1, 0xFF5A3720);
        graphics.fill(bx, by, bx + bw, by + bh, 0xFF1A1513);
        int progress = menu.getData(AdvancedTableBlockEntity.DATA_PROGRESS);
        int total = Math.max(1, menu.getData(AdvancedTableBlockEntity.DATA_TOTAL));
        int fill = Math.clamp((int) ((long) progress * bh / total), 0, bh);
        if (fill > 0) {
            graphics.fill(bx, by + bh - fill, bx + bw, by + bh, 0xFF3FA656);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        ScreenText.drawStationHeader(graphics, font, title,
                StationStatus.byId(menu.getData(AdvancedTableBlockEntity.DATA_STATUS)),
                imageWidth, titleLabelX, titleLabelY);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, SteampunkUi.TEXT_MUTED, false);

        ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.table.pattern"),
                AdvancedTableMenu.PATTERN_X, 15, 56, SteampunkUi.TEXT_PRIMARY, false);
        ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.table.inputs"),
                AdvancedTableMenu.INPUT_X, 15, 62, SteampunkUi.TEXT_PRIMARY, false);

        // Desenha selos dos upgrades acoplados à direita primeiro para calcular o espaço exato da receita à esquerda.
        int mask = menu.getData(AdvancedTableBlockEntity.DATA_UPGRADES);
        int bx = imageWidth - 8;
        if ((mask & StructureUpgrades.MASK_CRANK_ACTIVE) != 0) {
            String tag = "+50%";
            bx -= font.width(tag);
            graphics.drawString(font, tag, bx, 97, SteampunkUi.TEXT_OK, false);
            bx -= 4;
        }
        if ((mask & StructureUpgrades.MASK_ENERGY) != 0) {
            String tag = "RF";
            bx -= font.width(tag);
            graphics.drawString(font, tag, bx, 97, SteampunkUi.TEXT_ERR, false);
            bx -= 4;
        }
        if ((mask & StructureUpgrades.MASK_FLUID) != 0) {
            String tag = "mB";
            bx -= font.width(tag);
            graphics.drawString(font, tag, bx, 97, SteampunkUi.TEXT_INFO, false);
            bx -= 4;
        }

        int advIdx = menu.getData(AdvancedTableBlockEntity.DATA_ADV_INDEX);
        if (advIdx >= 0 && minecraft != null && minecraft.level != null) {
            var holder = AdvancedCraftingRecipes.byIndex(minecraft.level, advIdx);
            if (holder != null) {
                AdvancedCraftingRecipe adv = holder.value();
                StringBuilder req = new StringBuilder();
                if (adv.requiresFluid()) {
                    req.append(adv.fluid().getAmount()).append("mB ").append(adv.fluid().getHoverName().getString());
                }
                if (adv.requiresEnergy()) {
                    if (!req.isEmpty()) req.append(" + ");
                    req.append(adv.energy()).append(" RF");
                }
                int maxReqW = Math.max(24, bx - 8);
                graphics.drawString(font, ScreenText.fit(font, req.toString(), maxReqW), 8, 97, SteampunkUi.TEXT_INFO, false);
            }
        }
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (ScreenText.renderHeaderTooltipIfTruncated(graphics, font, title,
                StationStatus.byId(menu.getData(AdvancedTableBlockEntity.DATA_STATUS)),
                leftPos, topPos, imageWidth, titleLabelX, titleLabelY, mouseX, mouseY)) {
            return;
        }
        if (hoveredSlot instanceof AdvancedTableMenu.PatternSlot && menu.getCarried().isEmpty() && !hoveredSlot.hasItem()) {
            graphics.renderComponentTooltip(font, List.of(
                    Component.translatable("golemmancy.screen.station.recipe"),
                    Component.translatable("golemmancy.screen.table.pattern_hint")), mouseX, mouseY);
            return;
        }
        super.renderTooltip(graphics, mouseX, mouseY);
    }
}
