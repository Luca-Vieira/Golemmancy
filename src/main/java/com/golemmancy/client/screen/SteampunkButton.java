package com.golemmancy.client.screen;

import com.golemmancy.Golemmancy;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

/**
 * Botão no estilo das telas do mod (sprites {@code button_*} em textures/gui/sprites/).
 *
 * <p>Suporta 4 variantes visuais:
 * <ul>
 *   <li>{@link Variant#BRASS}: padrão de bronze/latão com brilho dourado no hover;</li>
 *   <li>{@link Variant#EMERALD}: estado ligado / confirmar / positivo;</li>
 *   <li>{@link Variant#COPPER}: alerta / pausar / limpar / remover;</li>
 *   <li>{@link Variant#TAB}: aba de painel (destaque forte quando selecionada).</li>
 * </ul>
 */
public class SteampunkButton extends Button {
    public enum Variant { BRASS, EMERALD, COPPER, TAB }

    private Variant variant;
    private boolean selected;

    public SteampunkButton(int x, int y, int width, int height, Component message, OnPress onPress, Variant variant) {
        super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
        this.variant = variant;
    }

    public static SteampunkButton brass(int x, int y, int w, int h, Component label, OnPress onPress) {
        return new SteampunkButton(x, y, w, h, label, onPress, Variant.BRASS);
    }

    public static SteampunkButton emerald(int x, int y, int w, int h, Component label, OnPress onPress) {
        return new SteampunkButton(x, y, w, h, label, onPress, Variant.EMERALD);
    }

    public static SteampunkButton copper(int x, int y, int w, int h, Component label, OnPress onPress) {
        return new SteampunkButton(x, y, w, h, label, onPress, Variant.COPPER);
    }

    public static SteampunkButton tab(int x, int y, int w, int h, Component label, OnPress onPress) {
        return new SteampunkButton(x, y, w, h, label, onPress, Variant.TAB);
    }

    public SteampunkButton withTooltip(Component tip) {
        setTooltip(Tooltip.create(tip));
        return this;
    }

    public SteampunkButton setVariant(Variant variant) {
        this.variant = variant;
        return this;
    }

    public SteampunkButton setSelected(boolean selected) {
        this.selected = selected;
        return this;
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int x = getX();
        int y = getY();
        int w = getWidth();
        int h = getHeight();
        boolean hovered = isHoveredOrFocused() && active;

        String sprite;
        int textColor;
        if (!active && !selected) {
            sprite = "button_disabled";
            textColor = 0xFF7F7469;
        } else if (selected || variant == Variant.TAB && !active) {
            sprite = "button_selected";
            textColor = 0xFFFFF4D2;
        } else {
            String base = switch (variant) {
                case EMERALD -> "button_emerald";
                case COPPER -> "button_copper";
                case TAB -> "button_tab";
                default -> "button_brass";
            };
            sprite = hovered ? base + "_hover" : base;
            textColor = switch (variant) {
                case EMERALD -> 0xFFE9FFE9;
                case COPPER -> 0xFFFFECE2;
                case TAB -> hovered ? 0xFFFFEFC7 : 0xFFD2BE9C;
                default -> hovered ? 0xFFFFF3D1 : 0xFFEDE0C8;
            };
        }
        graphics.blitSprite(Golemmancy.id(sprite), x, y, w, h);

        // Texto centralizado com ajuste automático para nunca vazar das bordas
        Font font = Minecraft.getInstance().font;
        int pad = w >= 46 ? 8 : 4;
        String fitted = ScreenText.fit(font, getMessage().getString(), Math.max(8, w - pad));
        int tw = font.width(fitted);
        int tx = x + (w - tw) / 2;
        int ty = y + (h - 8) / 2;
        graphics.drawString(font, fitted, tx, ty, textColor, true);
    }
}
