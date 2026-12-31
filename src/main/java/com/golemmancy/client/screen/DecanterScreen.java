package com.golemmancy.client.screen;

import com.golemmancy.structure.MachineRecipe;
import com.golemmancy.structure.MachineRecipes;
import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.decanter.DecanterBlockEntity;
import com.golemmancy.structure.decanter.DecanterMenu;
import com.golemmancy.structure.upgrade.StructureUpgrades;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Tela do Decantador em tema Steampunk com menu suspenso para escolher qualquer receita. */
public class DecanterScreen extends AbstractContainerScreen<DecanterMenu> {
    private SteampunkButton recipeButton;
    @Nullable private SteampunkDropdown dropdown;

    public DecanterScreen(DecanterMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 182;
        this.imageHeight = DecanterMenu.INVENTORY_Y + 86;
        this.inventoryLabelY = DecanterMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        dropdown = null;
        recipeButton = addRenderableWidget(SteampunkButton.brass(leftPos + 8, topPos + 19, imageWidth - 16, 16,
                recipeLabel(), b -> toggleDropdown()));
    }

    private int currentRecipe() {
        return Math.floorMod(menu.getData(DecanterBlockEntity.DATA_RECIPE), recipeCount());
    }

    private int recipeCount() {
        return Math.max(1, MachineRecipes.count(minecraft == null ? null : minecraft.level, DecanterBlockEntity.KIND));
    }

    private MachineRecipe recipeAt(int i) {
        return MachineRecipes.at(minecraft == null ? null : minecraft.level, DecanterBlockEntity.KIND, i);
    }

    private Component recipeLabel() {
        return SteampunkDropdown.selectLabel(
                MachineRecipes.label(recipeAt(currentRecipe())), dropdown != null);
    }

    private void toggleDropdown() {
        if (dropdown != null) {
            dropdown = null;
            return;
        }
        int cur = currentRecipe();
        List<SteampunkDropdown.Option> opts = new ArrayList<>();
        for (int i = 0; i < recipeCount(); i++) {
            opts.add(new SteampunkDropdown.Option(MachineRecipes.label(recipeAt(i)), MachineRecipes.requirement(recipeAt(i))));
        }
        dropdown = new SteampunkDropdown(leftPos + 8, topPos + 19, 16, imageWidth - 16,
                width, height, opts, cur, target -> {
                    dropdown = null;
                    SteampunkDropdown.sendCycleClicks(minecraft, menu.containerId,
                            DecanterMenu.BUTTON_CYCLE_RECIPE, cur, target, recipeCount());
                });
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (dropdown != null) {
            if (dropdown.mouseClicked(mouseX, mouseY, button)) return true;
            dropdown = null;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (dropdown != null && dropdown.mouseScrolled(mouseX, mouseY, scrollY)) return true;
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (recipeButton != null) {
            recipeButton.setSelected(dropdown != null);
            recipeButton.setMessage(recipeLabel());
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        if (dropdown != null) {
            dropdown.render(graphics, font, mouseX, mouseY);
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

        var r = recipeAt(currentRecipe());
        if (r != null) {
            drawGhost(graphics, 0, MachineRecipes.display(r.ingredient(0)), x + DecanterMenu.SLOT_A_X, y + DecanterMenu.SLOTS_Y);
            if (r.ingredient(1) != null) {
                drawGhost(graphics, 1, MachineRecipes.display(r.ingredient(1)), x + DecanterMenu.SLOT_B_X, y + DecanterMenu.SLOTS_Y);
            }
        }

        int progress = menu.getData(DecanterBlockEntity.DATA_PROGRESS);
        int total = Math.max(1, menu.getData(DecanterBlockEntity.DATA_TOTAL));
        SteampunkUi.drawArrow(graphics, x + 70 + (48 - SteampunkUi.ARROW_W) / 2, y + DecanterMenu.SLOTS_Y + 4 - 3, (float) progress / total);
    }

    private void drawGhost(GuiGraphics graphics, int slotIndex, ItemStack ghost, int sx, int sy) {
        if (menu.slots.get(slotIndex).hasItem()) return;
        graphics.renderFakeItem(ghost, sx, sy);
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 200);
        graphics.fill(sx, sy, sx + 16, sy + 16, 0x90201A17);
        graphics.pose().popPose();
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        ScreenText.drawStationHeader(graphics, font, title,
                StationStatus.byId(menu.getData(DecanterBlockEntity.DATA_STATUS)),
                imageWidth, titleLabelX, titleLabelY);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, SteampunkUi.TEXT_MUTED, false);

        Component req = MachineRecipes.requirement(recipeAt(currentRecipe()));
        int bx = imageWidth - 8;
        int mask = menu.getData(DecanterBlockEntity.DATA_UPGRADES);
        if ((mask & StructureUpgrades.MASK_CRANK_ACTIVE) != 0) {
            bx = SteampunkUi.drawBadgeRight(graphics, font, "+50%", bx, 72, SteampunkUi.TEXT_OK);
        }
        if ((mask & StructureUpgrades.MASK_ENERGY) != 0) {
            bx = SteampunkUi.drawBadgeRight(graphics, font, "RF", bx, 72, SteampunkUi.TEXT_ERR);
        }
        ScreenText.drawFitted(graphics, font, req, 8, 72, Math.max(30, bx - 8), SteampunkUi.TEXT_INFO, false);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (ScreenText.renderHeaderTooltipIfTruncated(graphics, font, title,
                StationStatus.byId(menu.getData(DecanterBlockEntity.DATA_STATUS)),
                leftPos, topPos, imageWidth, titleLabelX, titleLabelY, mouseX, mouseY)) {
            return;
        }
        super.renderTooltip(graphics, mouseX, mouseY);
    }
}
