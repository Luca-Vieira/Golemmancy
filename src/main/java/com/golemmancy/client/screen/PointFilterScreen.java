package com.golemmancy.client.screen;

import java.util.List;

import com.golemmancy.logistics.PointFilter;
import com.golemmancy.menu.PointFilterMenu;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Tela do filtro de um ponto: lista de itens, permitir/bloquear e quantidade. */
public class PointFilterScreen extends AbstractContainerScreen<PointFilterMenu> {
    private static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");

    private Button modeButton;
    private Button amountModeButton;
    private Button minusButton;
    private Button plusButton;
    private Button enchantButton;
    private Button durabilityButton;
    private Button nameButton;
    private Button tagButton;

    public PointFilterScreen(PointFilterMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageHeight = PointFilterMenu.INVENTORY_Y + 82;
        this.inventoryLabelY = PointFilterMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        int x = leftPos;
        int y = topPos;
        modeButton = addRenderableWidget(Button.builder(Component.empty(), b -> press(PointFilterMenu.BUTTON_MODE))
                .bounds(x + 7, y + 40, 80, 16)
                .tooltip(Tooltip.create(Component.translatable("golemmancy.screen.filter.mode.tooltip"))).build());
        addRenderableWidget(Button.builder(Component.translatable("golemmancy.screen.filter.clear"), b -> press(PointFilterMenu.BUTTON_CLEAR))
                .bounds(x + 89, y + 40, 80, 16).build());
        amountModeButton = addRenderableWidget(Button.builder(Component.empty(), b -> press(PointFilterMenu.BUTTON_AMOUNT_MODE))
                .bounds(x + 7, y + 60, 106, 16)
                .tooltip(Tooltip.create(Component.translatable("golemmancy.screen.filter.amount.tooltip"))).build());
        minusButton = addRenderableWidget(Button.builder(Component.literal("-"),
                        b -> press(Screen.hasShiftDown() ? PointFilterMenu.BUTTON_MINUS_10 : PointFilterMenu.BUTTON_MINUS))
                .bounds(x + 115, y + 60, 16, 16)
                .tooltip(Tooltip.create(Component.translatable("golemmancy.screen.filter.step.tooltip"))).build());
        plusButton = addRenderableWidget(Button.builder(Component.literal("+"),
                        b -> press(Screen.hasShiftDown() ? PointFilterMenu.BUTTON_PLUS_10 : PointFilterMenu.BUTTON_PLUS))
                .bounds(x + 153, y + 60, 16, 16)
                .tooltip(Tooltip.create(Component.translatable("golemmancy.screen.filter.step.tooltip"))).build());

        boolean adv = menu.hasAdvancedFilter();
        Component lockTip = Component.translatable("golemmancy.screen.filter.advanced_locked");
        enchantButton = addRenderableWidget(Button.builder(Component.empty(), b -> press(PointFilterMenu.BUTTON_FLAG_ENCHANT))
                .bounds(x + 7, y + 80, 39, 14)
                .tooltip(Tooltip.create(adv ? Component.translatable("golemmancy.screen.filter.flag.enchant.tip") : lockTip))
                .build());
        durabilityButton = addRenderableWidget(Button.builder(Component.empty(), b -> press(PointFilterMenu.BUTTON_FLAG_DURABILITY))
                .bounds(x + 48, y + 80, 39, 14)
                .tooltip(Tooltip.create(adv ? Component.translatable("golemmancy.screen.filter.flag.durability.tip") : lockTip))
                .build());
        nameButton = addRenderableWidget(Button.builder(Component.empty(), b -> press(PointFilterMenu.BUTTON_FLAG_NAME))
                .bounds(x + 89, y + 80, 39, 14)
                .tooltip(Tooltip.create(adv ? Component.translatable("golemmancy.screen.filter.flag.name.tip") : lockTip))
                .build());
        tagButton = addRenderableWidget(Button.builder(Component.empty(), b -> press(PointFilterMenu.BUTTON_FLAG_TAG))
                .bounds(x + 130, y + 80, 39, 14)
                .tooltip(Tooltip.create(adv ? Component.translatable("golemmancy.screen.filter.flag.tag.tip") : lockTip))
                .build());
        refreshButtons();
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
        modeButton.setMessage(Component.translatable(allow ? "golemmancy.screen.filter.allow" : "golemmancy.screen.filter.deny"));
        PointFilter.Amount mode = amountMode();
        String key = switch (mode) {
            case NONE -> "golemmancy.screen.filter.amount.none";
            case PER_TRIP -> "golemmancy.screen.filter.amount.per_trip";
            case KEEP -> menu.isDropoff() ? "golemmancy.screen.filter.amount.keep_target" : "golemmancy.screen.filter.amount.keep_source";
        };
        amountModeButton.setMessage(Component.translatable(key));
        minusButton.active = mode != PointFilter.Amount.NONE;
        plusButton.active = mode != PointFilter.Amount.NONE;

        boolean adv = menu.hasAdvancedFilter();
        int flags = menu.getData(PointFilterMenu.DATA_FLAGS);
        enchantButton.active = adv;
        durabilityButton.active = adv;
        nameButton.active = adv;
        tagButton.active = adv;
        enchantButton.setMessage(flagLabel("golemmancy.screen.filter.flag.enchant", (flags & PointFilter.FLAG_ENCHANT) != 0));
        durabilityButton.setMessage(flagLabel("golemmancy.screen.filter.flag.durability", (flags & PointFilter.FLAG_DURABILITY) != 0));
        nameButton.setMessage(flagLabel("golemmancy.screen.filter.flag.name", (flags & PointFilter.FLAG_NAME) != 0));
        tagButton.setMessage(flagLabel("golemmancy.screen.filter.flag.tag", (flags & PointFilter.FLAG_TAG) != 0));
    }

    private static Component flagLabel(String key, boolean active) {
        return Component.literal(active ? "✓" : "").append(Component.translatable(key));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        refreshButtons();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        // Espaços travados: explica por quê.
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
        // Painel no estilo das telas do Minecraft.
        graphics.fill(x, y, x + imageWidth, y + imageHeight, 0xFFC6C6C6);
        graphics.fill(x, y, x + imageWidth, y + 1, 0xFFFFFFFF);
        graphics.fill(x, y, x + 1, y + imageHeight, 0xFFFFFFFF);
        graphics.fill(x, y + imageHeight - 1, x + imageWidth, y + imageHeight, 0xFF555555);
        graphics.fill(x + imageWidth - 1, y, x + imageWidth, y + imageHeight, 0xFF555555);

        for (int i = 0; i < PointFilter.MAX_SLOTS; i++) {
            int sx = x + 7 + i * 18;
            int sy = y + PointFilterMenu.FILTER_Y - 1;
            graphics.blitSprite(SLOT_SPRITE, sx, sy, 18, 18);
            if (i >= menu.getUsableSlots()) graphics.fill(sx + 1, sy + 1, sx + 17, sy + 17, 0xAA373737);
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                graphics.blitSprite(SLOT_SPRITE, x + 7 + col * 18, y + PointFilterMenu.INVENTORY_Y - 1 + row * 18, 18, 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            graphics.blitSprite(SLOT_SPRITE, x + 7 + col * 18, y + PointFilterMenu.INVENTORY_Y + 57, 18, 18);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        PointFilter.Amount mode = amountMode();
        int amount = menu.getData(PointFilterMenu.DATA_AMOUNT);
        if (mode != PointFilter.Amount.NONE) {
            String text = String.valueOf(amount);
            graphics.drawString(font, text, 142 - font.width(text) / 2, 64, 0x404040, false);
        }
        Component hint = switch (mode) {
            case NONE -> Component.translatable("golemmancy.screen.filter.hint.none");
            case PER_TRIP -> Component.translatable("golemmancy.screen.filter.hint.per_trip", amount);
            case KEEP -> Component.translatable(menu.isDropoff() ? "golemmancy.screen.filter.hint.keep_target"
                    : "golemmancy.screen.filter.hint.keep_source", amount);
        };
        List<net.minecraft.util.FormattedCharSequence> lines = font.split(hint, imageWidth - 16);
        for (int i = 0; i < lines.size() && i < 1; i++) graphics.drawString(font, lines.get(i), 8, 98, 0x606060, false);
    }
}
