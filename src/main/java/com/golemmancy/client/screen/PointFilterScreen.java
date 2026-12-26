package com.golemmancy.client.screen;

import java.util.List;

import javax.annotation.Nullable;

import com.golemmancy.logistics.PointFilter;
import com.golemmancy.menu.PointFilterMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Tela do filtro de um ponto em tema Steampunk com menus suspensos para Permitir/Bloquear e Modo de Quantidade. */
public class PointFilterScreen extends AbstractContainerScreen<PointFilterMenu> {
    private SteampunkButton modeButton;
    private SteampunkButton amountModeButton;
    private SteampunkButton minusButton;
    private SteampunkButton plusButton;
    private SteampunkButton enchantButton;
    private SteampunkButton durabilityButton;
    private SteampunkButton nameButton;
    private SteampunkButton tagButton;
    @Nullable private SteampunkDropdown activeDropdown;
    @Nullable private String activeKey;

    public PointFilterScreen(PointFilterMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 184;
        this.imageHeight = PointFilterMenu.INVENTORY_Y + 86;
        this.inventoryLabelY = PointFilterMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        activeDropdown = null;
        activeKey = null;
        int x = leftPos;
        int y = topPos;
        modeButton = addRenderableWidget(SteampunkButton.brass(x + 7, y + 40, 84, 16,
                        Component.empty(), b -> toggleModeDropdown())
                .withTooltip(Component.translatable("golemmancy.screen.filter.mode.tooltip")));
        addRenderableWidget(SteampunkButton.copper(x + 93, y + 40, 84, 16,
                Component.translatable("golemmancy.screen.filter.clear"), b -> {
                    activeDropdown = null;
                    press(PointFilterMenu.BUTTON_CLEAR);
                }));
        amountModeButton = addRenderableWidget(SteampunkButton.brass(x + 7, y + 60, 110, 16,
                        Component.empty(), b -> toggleAmountDropdown())
                .withTooltip(Component.translatable("golemmancy.screen.filter.amount.tooltip")));
        minusButton = addRenderableWidget(SteampunkButton.brass(x + 119, y + 60, 16, 16,
                        Component.literal("-"),
                        b -> press(Screen.hasShiftDown() ? PointFilterMenu.BUTTON_MINUS_10 : PointFilterMenu.BUTTON_MINUS))
                .withTooltip(Component.translatable("golemmancy.screen.filter.step.tooltip")));
        plusButton = addRenderableWidget(SteampunkButton.brass(x + 161, y + 60, 16, 16,
                        Component.literal("+"),
                        b -> press(Screen.hasShiftDown() ? PointFilterMenu.BUTTON_PLUS_10 : PointFilterMenu.BUTTON_PLUS))
                .withTooltip(Component.translatable("golemmancy.screen.filter.step.tooltip")));

        boolean adv = menu.hasAdvancedFilter();
        Component lockTip = Component.translatable("golemmancy.screen.filter.advanced_locked");
        enchantButton = addRenderableWidget(SteampunkButton.brass(x + 7, y + 80, 41, 14,
                        Component.empty(), b -> press(PointFilterMenu.BUTTON_FLAG_ENCHANT))
                .withTooltip(adv ? Component.translatable("golemmancy.screen.filter.flag.enchant.tip") : lockTip));
        durabilityButton = addRenderableWidget(SteampunkButton.brass(x + 50, y + 80, 41, 14,
                        Component.empty(), b -> press(PointFilterMenu.BUTTON_FLAG_DURABILITY))
                .withTooltip(adv ? Component.translatable("golemmancy.screen.filter.flag.durability.tip") : lockTip));
        nameButton = addRenderableWidget(SteampunkButton.brass(x + 93, y + 80, 41, 14,
                        Component.empty(), b -> press(PointFilterMenu.BUTTON_FLAG_NAME))
                .withTooltip(adv ? Component.translatable("golemmancy.screen.filter.flag.name.tip") : lockTip));
        tagButton = addRenderableWidget(SteampunkButton.brass(x + 136, y + 80, 41, 14,
                        Component.empty(), b -> press(PointFilterMenu.BUTTON_FLAG_TAG))
                .withTooltip(adv ? Component.translatable("golemmancy.screen.filter.flag.tag.tip") : lockTip));
        refreshButtons();
    }

    private void toggleModeDropdown() {
        if ("mode".equals(activeKey)) {
            activeDropdown = null;
            activeKey = null;
            return;
        }
        int cur = menu.getData(PointFilterMenu.DATA_MODE) == PointFilter.Mode.ALLOW.ordinal() ? 0 : 1;
        List<SteampunkDropdown.Option> opts = List.of(
                new SteampunkDropdown.Option(Component.translatable("golemmancy.screen.filter.allow"), null),
                new SteampunkDropdown.Option(Component.translatable("golemmancy.screen.filter.deny"), null)
        );
        activeKey = "mode";
        activeDropdown = new SteampunkDropdown(leftPos + 7, topPos + 40, 16, 118, width, height, opts, cur, target -> {
            activeDropdown = null;
            activeKey = null;
            if (target != cur) press(PointFilterMenu.BUTTON_MODE);
        });
    }

    private void toggleAmountDropdown() {
        if ("amount".equals(activeKey)) {
            activeDropdown = null;
            activeKey = null;
            return;
        }
        int cur = amountMode().ordinal();
        String keepKey = menu.isDropoff() ? "golemmancy.screen.filter.amount.keep_target"
                : "golemmancy.screen.filter.amount.keep_source";
        List<SteampunkDropdown.Option> opts = List.of(
                new SteampunkDropdown.Option(Component.translatable("golemmancy.screen.filter.amount.none"),
                        Component.translatable("golemmancy.screen.filter.hint.none")),
                new SteampunkDropdown.Option(Component.translatable("golemmancy.screen.filter.amount.per_trip"), null),
                new SteampunkDropdown.Option(Component.translatable(keepKey), null)
        );
        activeKey = "amount";
        activeDropdown = new SteampunkDropdown(leftPos + 7, topPos + 60, 16, 134, width, height, opts, cur, target -> {
            activeDropdown = null;
            activeKey = null;
            SteampunkDropdown.sendCycleClicks(minecraft, menu.containerId,
                    PointFilterMenu.BUTTON_AMOUNT_MODE, cur, target, PointFilter.Amount.values().length);
        });
    }

    private void press(int id) {
        if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    private PointFilter.Amount amountMode() {
        int i = menu.getData(PointFilterMenu.DATA_AMOUNT_MODE);
        return PointFilter.Amount.values()[Math.floorMod(i, PointFilter.Amount.values().length)];
    }

    private void refreshButtons() {
        boolean allow = menu.getData(PointFilterMenu.DATA_MODE) == PointFilter.Mode.ALLOW.ordinal();
        modeButton.setVariant(allow ? SteampunkButton.Variant.EMERALD : SteampunkButton.Variant.COPPER);
        modeButton.setSelected("mode".equals(activeKey));
        modeButton.setMessage(SteampunkDropdown.selectLabel(
                Component.translatable(allow ? "golemmancy.screen.filter.allow" : "golemmancy.screen.filter.deny"),
                "mode".equals(activeKey)));
        PointFilter.Amount mode = amountMode();
        String key = switch (mode) {
            case NONE -> "golemmancy.screen.filter.amount.none";
            case PER_TRIP -> "golemmancy.screen.filter.amount.per_trip";
            case KEEP -> menu.isDropoff() ? "golemmancy.screen.filter.amount.keep_target" : "golemmancy.screen.filter.amount.keep_source";
        };
        amountModeButton.setSelected("amount".equals(activeKey));
        amountModeButton.setMessage(SteampunkDropdown.selectLabel(Component.translatable(key), "amount".equals(activeKey)));
        minusButton.active = mode != PointFilter.Amount.NONE;
        plusButton.active = mode != PointFilter.Amount.NONE;

        boolean adv = menu.hasAdvancedFilter();
        int flags = menu.getData(PointFilterMenu.DATA_FLAGS);
        boolean fEnc = (flags & PointFilter.FLAG_ENCHANT) != 0;
        boolean fDur = (flags & PointFilter.FLAG_DURABILITY) != 0;
        boolean fNam = (flags & PointFilter.FLAG_NAME) != 0;
        boolean fTag = (flags & PointFilter.FLAG_TAG) != 0;
        enchantButton.active = adv;
        durabilityButton.active = adv;
        nameButton.active = adv;
        tagButton.active = adv;
        enchantButton.setSelected(adv && fEnc).setMessage(flagLabel("golemmancy.screen.filter.flag.enchant", fEnc));
        durabilityButton.setSelected(adv && fDur).setMessage(flagLabel("golemmancy.screen.filter.flag.durability", fDur));
        nameButton.setSelected(adv && fNam).setMessage(flagLabel("golemmancy.screen.filter.flag.name", fNam));
        tagButton.setSelected(adv && fTag).setMessage(flagLabel("golemmancy.screen.filter.flag.tag", fTag));
    }

    private static Component flagLabel(String key, boolean active) {
        return Component.literal(active ? "✓" : "").append(Component.translatable(key));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (activeDropdown != null) {
            if (activeDropdown.mouseClicked(mouseX, mouseY, button)) return true;
            activeDropdown = null;
            activeKey = null;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        refreshButtons();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        if (activeDropdown != null) {
            activeDropdown.render(graphics, font, mouseX, mouseY);
            return;
        }
        for (int i = menu.getUsableSlots(); i < PointFilter.MAX_SLOTS; i++) {
            int sx = leftPos + 8 + i * 18;
            int sy = topPos + PointFilterMenu.FILTER_Y;
            if (mouseX >= sx && mouseX < sx + 16 && mouseY >= sy && mouseY < sy + 16) {
                graphics.renderTooltip(font, Component.translatable("golemmancy.screen.filter.locked"), mouseX, mouseY);
            }
        }
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        SteampunkUi.drawPanel(graphics, x, y, imageWidth, imageHeight, 14);

        for (int i = 0; i < PointFilter.MAX_SLOTS; i++) {
            int sx = x + 7 + i * 18;
            int sy = y + PointFilterMenu.FILTER_Y - 1;
            if (i < menu.getUsableSlots()) {
                SteampunkUi.drawGoldSlot(graphics, sx, sy);
            } else {
                SteampunkUi.drawSlot(graphics, sx, sy);
                graphics.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0xCC120E0D);
            }
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                SteampunkUi.drawSlot(graphics, x + 7 + col * 18, y + PointFilterMenu.INVENTORY_Y - 1 + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            SteampunkUi.drawSlot(graphics, x + 7 + col * 18, y + PointFilterMenu.INVENTORY_Y + 57);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        ScreenText.drawFitted(graphics, font, title, titleLabelX, titleLabelY, imageWidth - 16, SteampunkUi.TEXT_TITLE, true);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, SteampunkUi.TEXT_MUTED, false);
        PointFilter.Amount mode = amountMode();
        int amount = menu.getData(PointFilterMenu.DATA_AMOUNT);
        if (mode != PointFilter.Amount.NONE) {
            String text = String.valueOf(amount);
            graphics.drawString(font, text, 148 - font.width(text) / 2, 64, SteampunkUi.TEXT_TITLE, false);
        }
        Component hint = switch (mode) {
            case NONE -> Component.translatable("golemmancy.screen.filter.hint.none");
            case PER_TRIP -> Component.translatable("golemmancy.screen.filter.hint.per_trip", amount);
            case KEEP -> Component.translatable(menu.isDropoff() ? "golemmancy.screen.filter.hint.keep_target"
                    : "golemmancy.screen.filter.hint.keep_source", amount);
        };
        ScreenText.drawHelp(this, graphics, font, hint, imageWidth - 17, inventoryLabelY - 1, leftPos, topPos, mouseX, mouseY);
    }
}
