package com.golemmancy.client.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

/**
 * Botão artesanal em tema <b>Steampunk</b> desenhado 100% por código (sem texturas PNG).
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

        int borderOuter = SteampunkUi.BG_OUTER;
        int borderTop;
        int borderBot;
        int fillTop;
        int fillBot;
        int textColor;

        if (!active && !selected) {
            borderTop = 0xFF47413D;
            borderBot = 0xFF231F1D;
            fillTop = 0xFF332E2B;
            fillBot = 0xFF262220;
            textColor = 0xFF7F7469;
        } else if (selected || variant == Variant.TAB && !active) {
            borderTop = 0xFFF7D57E;
            borderBot = 0xFF8C5D22;
            fillTop = 0xFF7D5324;
            fillBot = 0xFF563616;
            textColor = 0xFFFFF4D2;
        } else {
            switch (variant) {
                case EMERALD -> {
                    borderTop = hovered ? 0xFFA4F5AA : 0xFF63BD6C;
                    borderBot = 0xFF1F4D26;
                    fillTop = hovered ? 0xFF387A40 : 0xFF2B6032;
                    fillBot = hovered ? 0xFF234F28 : 0xFF1D4222;
                    textColor = 0xFFE9FFE9;
                }
                case COPPER -> {
                    borderTop = hovered ? 0xFFF7A67E : 0xFFC46B45;
                    borderBot = 0xFF4D1E14;
                    fillTop = hovered ? 0xFF8A3E2A : 0xFF6B2E20;
                    fillBot = hovered ? 0xFF5E2618 : 0xFF491E14;
                    textColor = 0xFFFFECE2;
                }
                case TAB -> {
                    borderTop = hovered ? 0xFFE8C16E : 0xFF8A653A;
                    borderBot = 0xFF332215;
                    fillTop = hovered ? 0xFF583D25 : 0xFF422E1D;
                    fillBot = hovered ? 0xFF3C2817 : 0xFF2C1E13;
                    textColor = hovered ? 0xFFFFEFC7 : 0xFFD2BE9C;
                }
                default -> {
                    borderTop = hovered ? 0xFFF2CC72 : 0xFFA6783C;
                    borderBot = 0xFF3A2513;
                    fillTop = hovered ? 0xFF664827 : 0xFF4E3720;
                    fillBot = hovered ? 0xFF483119 : 0xFF362516;
                    textColor = hovered ? 0xFFFFF3D1 : 0xFFEDE0C8;
                }
            }
        }

        // Borda externa e chanfro 3D
        graphics.fill(x, y, x + w, y + h, borderOuter);
        graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, borderBot);
        graphics.fill(x + 1, y + 1, x + w - 1, y + 2, borderTop);
        graphics.fill(x + 1, y + 1, x + 2, y + h - 1, borderTop);
        graphics.fillGradient(x + 2, y + 2, x + w - 2, y + h - 2, fillTop, fillBot);

        // Brilho de hover / seleção ao redor do botão
        if (hovered) {
            graphics.renderOutline(x, y, w, h, 0x90F4CA64);
        }

        // Mini-rebites nos botões largos
        if (w >= 46 && h >= 14) {
            graphics.fill(x + 3, y + h / 2, x + 4, y + h / 2 + 1, borderTop);
            graphics.fill(x + w - 4, y + h / 2, x + w - 3, y + h / 2 + 1, borderTop);
        }

        // Texto centralizado com ajuste automático para nunca vazar das bordas
        Font font = Minecraft.getInstance().font;
        int pad = w >= 46 ? 10 : 4;
        String fitted = ScreenText.fit(font, getMessage().getString(), Math.max(8, w - pad));
        int tw = font.width(fitted);
        int tx = x + (w - tw) / 2;
        int ty = y + (h - 8) / 2;
        graphics.drawString(font, fitted, tx, ty, textColor, true);
    }
}
