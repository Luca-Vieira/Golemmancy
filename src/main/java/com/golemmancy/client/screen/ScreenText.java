package com.golemmancy.client.screen;

import java.util.List;

import com.golemmancy.structure.StationStatus;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * Utilitários de texto para todas as telas do Golemmancy: garante que nenhum título, status ou dica
 * vaze da borda do painel nem sobreponha outro elemento.
 */
public final class ScreenText {
    private static final String ELLIPSIS = "…";

    private ScreenText() {}

    /** Encurta o texto com reticências se passar de {@code maxWidth} pixels. */
    public static String fit(Font font, String text, int maxWidth) {
        if (maxWidth <= 0) return "";
        if (font.width(text) <= maxWidth) return text;
        int ellipsisW = font.width(ELLIPSIS);
        if (maxWidth <= ellipsisW) return ELLIPSIS;
        return font.plainSubstrByWidth(text, maxWidth - ellipsisW) + ELLIPSIS;
    }

    /** Desenha um texto garantidamente dentro de {@code maxWidth}. */
    public static void drawFitted(GuiGraphics graphics, Font font, Component text,
                                  int x, int y, int maxWidth, int color, boolean shadow) {
        String fitted = fit(font, text.getString(), maxWidth);
        graphics.drawString(font, fitted, x, y, color, shadow);
    }

    /** Desenha um texto centralizado em {@code centerX}, respeitando {@code maxWidth}. */
    public static void drawCenteredFitted(GuiGraphics graphics, Font font, Component text,
                                          int centerX, int y, int maxWidth, int color, boolean shadow) {
        String fitted = fit(font, text.getString(), maxWidth);
        graphics.drawString(font, fitted, centerX - font.width(fitted) / 2, y, color, shadow);
    }

    /**
     * Desenha o cabeçalho de uma estação (título à esquerda + status à direita) sem jamais sobrepor
     * um ao outro nem vazar das bordas do painel.
     */
    public static void drawStationHeader(GuiGraphics graphics, Font font, Component title, StationStatus status,
                                         int imageWidth, int titleX, int titleY) {
        int rightEdge = imageWidth - 8;
        int maxStatusW = Math.min((imageWidth - 20) / 2 + 10, rightEdge - titleX - 42);
        String statusText = fit(font, status.label().getString(), maxStatusW);
        int statusW = font.width(statusText);
        int statusX = rightEdge - statusW;

        int maxTitleW = Math.max(24, statusX - titleX - 6);
        String titleText = fit(font, title.getString(), maxTitleW);

        graphics.drawString(font, titleText, titleX, titleY, 0x404040, false);
        graphics.drawString(font, statusText, statusX, titleY, status.color(), false);
    }

    /**
     * Se o mouse estiver sobre o cabeçalho e o título ou status tiver sido encurtado, exibe o texto
     * completo em um tooltip limpo.
     */
    public static boolean renderHeaderTooltipIfTruncated(GuiGraphics graphics, Font font, Component title,
                                                         StationStatus status, int leftPos, int topPos,
                                                         int imageWidth, int titleX, int titleY,
                                                         int mouseX, int mouseY) {
        if (mouseX < leftPos + titleX || mouseX > leftPos + imageWidth - 8
                || mouseY < topPos + titleY - 1 || mouseY > topPos + titleY + 10) {
            return false;
        }
        int totalNeeded = font.width(title) + 6 + font.width(status.label());
        if (totalNeeded <= imageWidth - 8 - titleX) return false;
        graphics.renderComponentTooltip(font, List.of(title, status.label()), mouseX, mouseY);
        return true;
    }
}
