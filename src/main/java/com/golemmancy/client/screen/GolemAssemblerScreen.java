package com.golemmancy.client.screen;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.assembler.GolemAssemblerBlockEntity;
import com.golemmancy.structure.assembler.GolemAssemblerMenu;
import com.golemmancy.structure.assembler.GolemAssemblerRecipes;
import com.golemmancy.structure.assembler.GolemAssemblyRecipe;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

/** Tela da Montadora de Golems em tema Steampunk com menu suspenso listando todas as receitas. */
public class GolemAssemblerScreen extends AbstractContainerScreen<GolemAssemblerMenu> {
    private SteampunkButton recipeSelectBtn;
    @Nullable private SteampunkDropdown dropdown;

    public GolemAssemblerScreen(GolemAssemblerMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 182;
        this.imageHeight = GolemAssemblerMenu.INVENTORY_Y + 86;
        this.inventoryLabelY = GolemAssemblerMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        dropdown = null;
        recipeSelectBtn = addRenderableWidget(SteampunkButton.brass(leftPos + 8, topPos + 19, imageWidth - 36, 16,
                currentRecipeLabel(), b -> toggleDropdown()));
        addRenderableWidget(SteampunkButton.copper(leftPos + imageWidth - 26, topPos + 19, 18, 16,
                Component.literal("×"), b -> {
                    dropdown = null;
                    press(GolemAssemblerMenu.BUTTON_CLEAR);
                }));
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

    private Component currentRecipeLabel() {
        GolemAssemblyRecipe r = selectedRecipe();
        Component name = r == null ? Component.translatable("golemmancy.screen.assembler.none") : r.result().getHoverName();
        return SteampunkDropdown.selectLabel(name, dropdown != null);
    }

    private void toggleDropdown() {
        if (dropdown != null) {
            dropdown = null;
            return;
        }
        if (minecraft == null || minecraft.level == null) return;
        List<RecipeHolder<GolemAssemblyRecipe>> all = GolemAssemblerRecipes.all(minecraft.level);
        if (all.isEmpty()) return;
        int cur = menu.getData(GolemAssemblerBlockEntity.DATA_RECIPE);
        List<SteampunkDropdown.Option> opts = new ArrayList<>(all.size());
        for (RecipeHolder<GolemAssemblyRecipe> h : all) {
            GolemAssemblyRecipe r = h.value();
            StringBuilder desc = new StringBuilder();
            for (int i = 0; i < r.ingredients().size(); i++) {
                ItemStack[] items = r.ingredients().get(i).getItems();
                if (items.length == 0) continue;
                if (!desc.isEmpty()) desc.append(" + ");
                desc.append(r.ingredients().get(i).count()).append("× ").append(items[0].getHoverName().getString());
            }
            opts.add(new SteampunkDropdown.Option(r.result().getHoverName(),
                    desc.isEmpty() ? null : Component.literal(desc.toString())));
        }
        dropdown = new SteampunkDropdown(leftPos + 8, topPos + 19, 16, imageWidth - 16,
                width, height, opts, Math.clamp(cur, 0, all.size() - 1), target -> {
                    dropdown = null;
                    press(GolemAssemblerMenu.BUTTON_SELECT_BASE + target);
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
        if (recipeSelectBtn != null) {
            recipeSelectBtn.setSelected(dropdown != null);
            recipeSelectBtn.setMessage(currentRecipeLabel());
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
        SteampunkUi.drawGoldSlot(graphics, x + GolemAssemblerMenu.CATALYST_X - 1, y + GolemAssemblerMenu.CATALYST_Y - 1);

        GolemAssemblyRecipe recipe = selectedRecipe();
        if (recipe != null) {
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

        int progress = menu.getData(GolemAssemblerBlockEntity.DATA_PROGRESS);
        int total = Math.max(1, menu.getData(GolemAssemblerBlockEntity.DATA_TOTAL));
        SteampunkUi.drawHorizontalBar(graphics, x + 94, y + GolemAssemblerMenu.INPUT_Y + 4, 28, 8,
                (float) progress / total, 0xFF66E070, 0xFF2B8A38);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        ScreenText.drawStationHeader(graphics, font, title,
                StationStatus.byId(menu.getData(GolemAssemblerBlockEntity.DATA_STATUS)),
                imageWidth, titleLabelX, titleLabelY);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, SteampunkUi.TEXT_MUTED, false);

        ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.assembler.catalyst"),
                GolemAssemblerMenu.CATALYST_X - 2, GolemAssemblerMenu.CATALYST_Y - 11, 56, SteampunkUi.TEXT_ACCENT, false);
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        if (ScreenText.renderHeaderTooltipIfTruncated(graphics, font, title,
                StationStatus.byId(menu.getData(GolemAssemblerBlockEntity.DATA_STATUS)),
                leftPos, topPos, imageWidth, titleLabelX, titleLabelY, mouseX, mouseY)) {
            return;
        }
        super.renderTooltip(graphics, mouseX, mouseY);
    }
}
