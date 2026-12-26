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
        String full = text.getString();
        String fitted = fit(font, full, maxWidth);
        graphics.drawString(font, fitted, x, y, color, shadow);
        if (!fitted.equals(full)) tooltipIfHovered(graphics, font, text, x, y, font.width(fitted));
    }

    /**
     * Texto encurtado com "…": com o mouse em cima, mostra a frase inteira. Funciona em qualquer tela,
     * dentro ou fora de renderLabels, porque converte a posição pela translação atual do desenho.
     */
    private static void tooltipIfHovered(GuiGraphics graphics, Font font, Component full, int x, int y, int width) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.screen == null) return;
        var m = graphics.pose().last().pose();
        double ax = x + m.m30();
        double ay = y + m.m31();
        var window = mc.getWindow();
        double mx = mc.mouseHandler.xpos() * window.getGuiScaledWidth() / window.getScreenWidth();
        double my = mc.mouseHandler.ypos() * window.getGuiScaledHeight() / window.getScreenHeight();
        if (mx >= ax && mx < ax + width && my >= ay - 1 && my < ay + 9) {
            mc.screen.setTooltipForNextRenderPass(font.split(full, 220));
        }
    }

    /** Desenha um texto centralizado em {@code centerX}, respeitando {@code maxWidth}. */
    public static void drawCenteredFitted(GuiGraphics graphics, Font font, Component text,
                                          int centerX, int y, int maxWidth, int color, boolean shadow) {
        String full = text.getString();
        String fitted = fit(font, full, maxWidth);
        int w = font.width(fitted);
        graphics.drawString(font, fitted, centerX - w / 2, y, color, shadow);
        if (!fitted.equals(full)) tooltipIfHovered(graphics, font, text, centerX - w / 2, y, w);
    }

    /**
     * Desenha o cabeçalho de uma estação (título à esquerda + status à direita) sem jamais sobrepor
     * um ao outro nem vazar das bordas do painel.
     */
    /**
     * Botão (i) de ajuda: desenha a moeda de latão em (relX, relY) — coordenadas da tela, dentro de renderLabels —
     * e, com o mouse em cima, mostra o texto de ajuda inteiro como dica. Substitui as linhas de dica que não cabiam.
     */
    public static void drawHelp(net.minecraft.client.gui.screens.Screen screen, GuiGraphics graphics, Font font,
                                Component help, int relX, int relY, int leftPos, int topPos, int mouseX, int mouseY) {
        boolean hover = mouseX >= leftPos + relX && mouseX < leftPos + relX + 9
                && mouseY >= topPos + relY && mouseY < topPos + relY + 9;
        graphics.blitSprite(hover ? SteampunkUi.INFO_HOVER : SteampunkUi.INFO, relX, relY, 9, 9);
        if (hover) {
            screen.setTooltipForNextRenderPass(font.split(help, 200));
        }
    }

    public static void drawStationHeader(GuiGraphics graphics, Font font, Component title, StationStatus status,
                                         int imageWidth, int titleX, int titleY) {
        drawHeader(graphics, font, title, status.label(), brightenForDarkBg(status.color()), imageWidth, titleX, titleY);
    }

    /** Título na plaqueta com um selo de status à direita (texto e cor livres). */
    public static void drawHeader(GuiGraphics graphics, Font font, Component title, Component statusLabel, int statusColor,
                                  int imageWidth, int titleX, int titleY) {
        // Status num selo à direita da plaqueta (ponto colorido + texto); o título usa o resto da largura.
        int rightEdge = imageWidth - 7;
        int maxStatusW = Math.min((imageWidth - 20) / 2, rightEdge - titleX - 48);
        String statusText = fit(font, statusLabel.getString(), maxStatusW);
        int color = statusColor | 0xFF000000;
        int badgeX = SteampunkUi.drawBadgeRight(graphics, font, statusText, rightEdge, titleY, color);

        int maxTitleW = Math.max(24, badgeX - titleX - 2);
        String titleText = fit(font, title.getString(), maxTitleW);
        graphics.drawString(font, titleText, titleX, titleY, SteampunkUi.TEXT_TITLE, true);
    }

    /** Clareia cores de status originalmente pensadas para fundo cinza claro, garantindo contraste no Steampunk escuro. */
    public static int brightenForDarkBg(int rgb) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        // Se a cor já é luminosa, mantém; senão, empurra em direção ao branco mantendo o matiz.
        int lum = (r * 3 + g * 6 + b) / 10;
        if (lum >= 145) return rgb;
        r = Math.min(255, r + (255 - r) * 45 / 100 + 25);
        g = Math.min(255, g + (255 - g) * 45 / 100 + 25);
        b = Math.min(255, b + (255 - b) * 45 / 100 + 25);
        return (r << 16) | (g << 8) | b;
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
