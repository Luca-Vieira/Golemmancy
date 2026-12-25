package com.golemmancy.client.screen;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * Paleta e primitivas de desenho <b>Steampunk 100% por código</b> (zero texturas PNG externas).
 *
 * <p>Mantém identidade visual coesa em todas as telas do mod (chapas metálicas escuras, molduras
 * duplas de cobre e latão dourado, rebites nos cantos, slots chanfrados e barras com régua).
 */
public final class SteampunkUi {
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

    /** Painel principal Steampunk com faixa de cabeçalho configurável (0 = sem faixa). */
    public static void drawPanel(GuiGraphics graphics, int x, int y, int w, int h, int headerHeight) {
        // Sombra externa e moldura escura
        graphics.fill(x - 1, y - 1, x + w + 1, y + h + 1, BG_OUTER);
        // Moldura externa em cobre/bronze com destaque superior-esquerdo
        graphics.fill(x, y, x + w, y + h, BG_FRAME_DARK);
        graphics.fill(x, y, x + w, y + 1, BG_FRAME_HIGHLIGHT);
        graphics.fill(x, y, x + 1, y + h, BG_FRAME_BRASS);
        graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, BG_FRAME_BRASS);
        graphics.fill(x + 2, y + 2, x + w - 2, y + h - 2, BG_FRAME_DARK);

        // Chapa metálica interna com leve gradiente vertical
        graphics.fillGradient(x + 3, y + 3, x + w - 3, y + h - 3, BG_PLATE_ALT, BG_PLATE);

        // Faixa de cabeçalho gravada em bronze escuro
        if (headerHeight > 0 && headerHeight < h - 8) {
            graphics.fillGradient(x + 3, y + 3, x + w - 3, y + 3 + headerHeight, 0xFF473324, BG_HEADER);
            graphics.fill(x + 3, y + 3 + headerHeight, x + w - 3, y + 4 + headerHeight, BG_FRAME_BRASS);
            graphics.fill(x + 3, y + 4 + headerHeight, x + w - 3, y + 5 + headerHeight, BG_OUTER);
        }

        // 4 rebites dourados nos cantos da moldura
        drawRivet(graphics, x + 3, y + 3);
        drawRivet(graphics, x + w - 5, y + 3);
        drawRivet(graphics, x + 3, y + h - 5);
        drawRivet(graphics, x + w - 5, y + h - 5);
    }

    /** Painel estilo livro aberto de pergaminho encadernado em couro e cantoneiras de latão. */
    public static void drawBookPanel(GuiGraphics graphics, int x, int y, int w, int h) {
        // Capa de couro escuro + moldura metálica de latão
        graphics.fill(x - 2, y - 2, x + w + 2, y + h + 2, BG_OUTER);
        graphics.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xFF4E331B);
        graphics.fill(x, y, x + w, y + h, BG_FRAME_BRASS);
        graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF5A3B1E);

        // Folha de pergaminho quente com leve gradiente
        graphics.fillGradient(x + 3, y + 3, x + w - 3, y + h - 3, PARCHMENT_BG, PARCHMENT_ALT);
        // Faixa superior de abas em bronze escuro
        graphics.fillGradient(x + 3, y + 3, x + w - 3, y + 25, 0xFF443020, 0xFF332317);
        graphics.fill(x + 3, y + 25, x + w - 3, y + 26, BG_FRAME_HIGHLIGHT);
        graphics.fill(x + 3, y + 26, x + w - 3, y + 27, 0xFF7B5B34);

        // Cantoneiras douradas nos 4 cantos do livro
        drawCornerBracket(graphics, x + 1, y + 1, 1, 1);
        drawCornerBracket(graphics, x + w - 2, y + 1, -1, 1);
        drawCornerBracket(graphics, x + 1, y + h - 2, 1, -1);
        drawCornerBracket(graphics, x + w - 2, y + h - 2, -1, -1);
    }

    private static void drawCornerBracket(GuiGraphics g, int cx, int cy, int dx, int dy) {
        for (int i = 0; i < 6; i++) {
            g.fill(cx + i * dx, cy, cx + i * dx + 1, cy + 1, BG_FRAME_HIGHLIGHT);
            g.fill(cx, cy + i * dy, cx + 1, cy + i * dy + 1, BG_FRAME_HIGHLIGHT);
        }
        g.fill(cx + dx, cy + dy, cx + dx + 1, cy + dy + 1, RIVET_DARK);
    }

    /** Rebite metálico 2×2 (sombra + brilho). */
    public static void drawRivet(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + 2, y + 2, RIVET_DARK);
        graphics.fill(x, y, x + 1, y + 1, RIVET_LIGHT);
    }

    /** Caixa rebaixada escura para listas, áreas de visualização ou grupos de controle. */
    public static void drawInsetBox(GuiGraphics graphics, int x, int y, int w, int h) {
        graphics.fill(x, y, x + w, y + h, BG_INSET);
        graphics.fill(x, y, x + w, y + 1, BG_SLOT_BORDER_DARK);
        graphics.fill(x, y, x + 1, y + h, BG_SLOT_BORDER_DARK);
        graphics.fill(x, y + h - 1, x + w, y + h, BG_SLOT_BORDER_LIGHT);
        graphics.fill(x + w - 1, y, x + w, y + h, BG_SLOT_BORDER_LIGHT);
    }

    /** Slot de inventário 18×18 Steampunk por código (coordenada do canto superior esquerdo do slot, x-1 / y-1). */
    public static void drawSlot(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + 18, y + 18, BG_SLOT);
        graphics.fill(x, y, x + 18, y + 1, BG_SLOT_BORDER_DARK);
        graphics.fill(x, y, x + 1, y + 18, BG_SLOT_BORDER_DARK);
        graphics.fill(x + 1, y + 17, x + 18, y + 18, BG_SLOT_BORDER_LIGHT);
        graphics.fill(x + 17, y + 1, x + 18, y + 18, BG_SLOT_BORDER_LIGHT);
    }

    /** Slot especial com aro dourado (peças, catalisadores, grade fantasma). */
    public static void drawGoldSlot(GuiGraphics graphics, int x, int y) {
        drawSlot(graphics, x, y);
        graphics.renderOutline(x, y, 18, 18, BG_FRAME_BRASS);
    }

    /** Linha divisória gravada horizontal (efeito relevo metálico). */
    public static void drawDivider(GuiGraphics graphics, int x, int y, int w) {
        graphics.fill(x, y, x + w, y + 1, BG_OUTER);
        graphics.fill(x, y + 1, x + w, y + 2, 0xFF4D3B2C);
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

    /** Etiqueta/pílula de status pequena (ex.: upgrades RF, mB, +50%, Nether). */
    public static int drawBadgeRight(GuiGraphics graphics, Font font, String text, int rightX, int y, int accentColor) {
        int tw = font.width(text);
        int bx = rightX - tw - 6;
        graphics.fill(bx, y - 1, bx + tw + 6, y + 9, BG_OUTER);
        graphics.fill(bx + 1, y, bx + tw + 5, y + 8, 0xFF332822);
        graphics.fill(bx + 1, y, bx + 2, y + 8, accentColor);
        graphics.drawString(font, text, bx + 4, y, accentColor, false);
        return bx - 3;
    }

    /** Desenha uma área de título de seção com texto dourado. */
    public static void drawLabel(GuiGraphics graphics, Font font, Component text, int x, int y, int maxWidth) {
        ScreenText.drawFitted(graphics, font, text, x, y, maxWidth, TEXT_MUTED, false);
    }
}
