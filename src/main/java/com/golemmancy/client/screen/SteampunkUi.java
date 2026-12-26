package com.golemmancy.client.screen;

import net.minecraft.client.gui.Font;
import com.golemmancy.Golemmancy;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;

/**
 * Paleta e primitivas de desenho das telas do mod (estilo "ferro escuro e latão").
 *
 * <p>Painel, plaqueta de título, espaços de item, caixas, selos, setas e botões são sprites de pixel art
 * em {@code textures/gui/sprites/} (gerados por {@code art/ui/sprites.py}); os que esticam usam nine-slice.
 * Só as barras coloridas (energia, líquidos, progresso) continuam pintadas por código.
 */
public final class SteampunkUi {
    public static final ResourceLocation PANEL = Golemmancy.id("panel");
    public static final ResourceLocation HEADER = Golemmancy.id("header");
    public static final ResourceLocation SLOT = Golemmancy.id("slot");
    public static final ResourceLocation SLOT_GOLD = Golemmancy.id("slot_gold");
    public static final ResourceLocation INSET = Golemmancy.id("inset");
    public static final ResourceLocation BADGE = Golemmancy.id("badge");
    public static final ResourceLocation DIVIDER = Golemmancy.id("divider");
    public static final ResourceLocation RIVET = Golemmancy.id("rivet");
    public static final ResourceLocation ARROW_EMPTY = Golemmancy.id("arrow_empty");
    public static final ResourceLocation ARROW_FULL = Golemmancy.id("arrow_full");
    public static final ResourceLocation BOOK = Golemmancy.id("book");
    public static final ResourceLocation INFO = Golemmancy.id("info");
    public static final ResourceLocation INFO_HOVER = Golemmancy.id("info_hover");
    public static final int ARROW_W = 22;
    public static final int ARROW_H = 15;

    // Paleta principal (chapa metálica quente + cobre + latão dourado)
    public static final int BG_OUTER = 0xFF171210;
    public static final int BG_FRAME_DARK = 0xFF5A3720;
    public static final int BG_FRAME_BRASS = 0xFFB8843B;
    public static final int BG_FRAME_HIGHLIGHT = 0xFFE3BA68;
    public static final int BG_PLATE = 0xFF2B2420;
    public static final int BG_PLATE_ALT = 0xFF332B26;
    public static final int BG_HEADER = 0xFF3C2B20;
    public static final int BG_INSET = 0xFF1C1715;
    public static final int BG_SLOT = 0xFF201A17;
    public static final int BG_SLOT_BORDER_DARK = 0xFF110D0B;
    public static final int BG_SLOT_BORDER_LIGHT = 0xFF6B533B;
    public static final int RIVET_DARK = 0xFF3A2414;
    public static final int RIVET_LIGHT = 0xFFE6BE6B;

    // Paleta de texto para painéis escuros
    public static final int TEXT_TITLE = 0xFFF3D58D;
    public static final int TEXT_PRIMARY = 0xFFEAE0CE;
    public static final int TEXT_MUTED = 0xFFB5A48B;
    public static final int TEXT_ACCENT = 0xFFE8B44C;
    public static final int TEXT_OK = 0xFF7BE082;
    public static final int TEXT_WARN = 0xFFF2B649;
    public static final int TEXT_ERR = 0xFFFF7A6B;
    public static final int TEXT_INFO = 0xFF7DD3FC;

    // Paleta de pergaminho (Livro de Golemancia)
    public static final int PARCHMENT_BG = 0xFFEADFC4;
    public static final int PARCHMENT_ALT = 0xFFDFD1B0;
    public static final int PARCHMENT_INK = 0xFF342212;
    public static final int PARCHMENT_MUTED = 0xFF664E32;
    public static final int PARCHMENT_HEADING = 0xFF6E3B10;

    private SteampunkUi() {}

    /** Painel principal Steampunk com chapa metálica, moldura dupla de cobre/latão e 4 rebites. */
    public static void drawPanel(GuiGraphics graphics, int x, int y, int w, int h) {
        drawPanel(graphics, x, y, w, h, 20);
    }

    /** Painel principal com plaqueta de título no topo (headerHeight 0 = sem plaqueta). */
    public static void drawPanel(GuiGraphics graphics, int x, int y, int w, int h, int headerHeight) {
        graphics.blitSprite(PANEL, x, y, w, h);
        if (headerHeight > 0 && headerHeight < h - 8) {
            graphics.blitSprite(HEADER, x + 4, y + 3, w - 8, 12);
        }
    }

    /** Painel do livro: pergaminho com capa de couro e cantoneiras de latão. */
    public static void drawBookPanel(GuiGraphics graphics, int x, int y, int w, int h) {
        graphics.blitSprite(BOOK, x, y, w, h);
        graphics.blitSprite(HEADER, x + 4, y + 4, w - 8, 21);
    }


    /** Rebite de latão 3×3. */
    public static void drawRivet(GuiGraphics graphics, int x, int y) {
        graphics.blitSprite(RIVET, x, y, 3, 3);
    }

    /** Caixa rebaixada escura para listas, áreas de visualização ou grupos de controle. */
    public static void drawInsetBox(GuiGraphics graphics, int x, int y, int w, int h) {
        graphics.blitSprite(INSET, x, y, w, h);
    }

    /** Espaço de item 18×18 (coordenada do canto superior esquerdo do slot, x-1 / y-1). */
    public static void drawSlot(GuiGraphics graphics, int x, int y) {
        graphics.blitSprite(SLOT, x, y, 18, 18);
    }

    /** Espaço especial com aro de latão (peças, catalisadores, grade fantasma). */
    public static void drawGoldSlot(GuiGraphics graphics, int x, int y) {
        graphics.blitSprite(SLOT_GOLD, x, y, 18, 18);
    }

    /** Seta de progresso de latão (22×15) que enche da esquerda para a direita. */
    public static void drawArrow(GuiGraphics graphics, int x, int y, float ratio) {
        graphics.blitSprite(ARROW_EMPTY, x, y, ARROW_W, ARROW_H);
        int fill = Math.clamp(Math.round(ratio * ARROW_W), 0, ARROW_W);
        if (fill > 0) {
            graphics.blitSprite(ARROW_FULL, ARROW_W, ARROW_H, 0, 0, x, y, fill, ARROW_H);
        }
    }

    /** Linha divisória gravada horizontal. */
    public static void drawDivider(GuiGraphics graphics, int x, int y, int w) {
        graphics.blitSprite(DIVIDER, x, y, w, 2);
    }

    /** Barra horizontal de progresso/energia com gradiente metálico e marcações de régua. */
    public static void drawHorizontalBar(GuiGraphics graphics, int x, int y, int w, int h,
                                         float ratio, int colorTop, int colorBottom) {
        drawInsetBox(graphics, x - 1, y - 1, w + 2, h + 2);
        int fill = Math.clamp(Math.round(ratio * w), 0, w);
        if (fill > 0) {
            graphics.fillGradient(x, y, x + fill, y + h, colorTop, colorBottom);
            // Brilho fino no topo da barra
            graphics.fill(x, y, x + fill, y + 1, 0x50FFFFFF);
        }
        // Marcações de régua (25%, 50%, 75%)
        if (w >= 40) {
            for (int i = 1; i <= 3; i++) {
                int mx = x + (w * i) / 4;
                graphics.fill(mx, y, mx + 1, y + Math.min(3, h), 0x60000000);
            }
        }
    }

    /** Barra vertical (progresso, tanque de fluido, bateria RF) com gradiente e régua. */
    public static void drawVerticalBar(GuiGraphics graphics, int x, int y, int w, int h,
                                       float ratio, int colorTop, int colorBottom) {
        drawInsetBox(graphics, x - 1, y - 1, w + 2, h + 2);
        int fill = Math.clamp(Math.round(ratio * h), 0, h);
        if (fill > 0) {
            graphics.fillGradient(x, y + h - fill, x + w, y + h, colorTop, colorBottom);
            graphics.fill(x, y + h - fill, x + w, y + h - fill + 1, 0x55FFFFFF);
        }
        if (h >= 24) {
            for (int i = 1; i <= 3; i++) {
                int my = y + (h * i) / 4;
                graphics.fill(x, my, x + Math.min(4, w), my + 1, 0x70000000);
            }
        }
    }

    /** Selo pequeno de status alinhado à direita (ex.: RF, +50%, Nether). Devolve o x livre à esquerda. */
    public static int drawBadgeRight(GuiGraphics graphics, Font font, String text, int rightX, int y, int accentColor) {
        int tw = font.width(text);
        int bx = rightX - tw - 7;
        graphics.blitSprite(BADGE, bx, y - 1, tw + 7, 10);
        graphics.fill(bx + 1, y, bx + 2, y + 8, accentColor);
        graphics.drawString(font, text, bx + 4, y, accentColor, false);
        return bx - 3;
    }

    /** Desenha uma área de título de seção com texto dourado. */
    public static void drawLabel(GuiGraphics graphics, Font font, Component text, int x, int y, int maxWidth) {
        ScreenText.drawFitted(graphics, font, text, x, y, maxWidth, TEXT_MUTED, false);
    }
}
