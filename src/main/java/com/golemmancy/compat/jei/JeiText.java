package com.golemmancy.compat.jei;

import java.util.List;

import com.golemmancy.client.screen.ScreenText;

import mezz.jei.api.gui.builder.ITooltipBuilder;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * Utilitário de texto para todas as abas do JEI do Golemmancy:
 * <ul>
 *   <li>quebra linhas automaticamente dentro da largura da caixa ({@link #drawWrapped});</li>
 *   <li>ajusta títulos/rótulos de linha única com reticências ({@link #drawFitted});</li>
 *   <li>mostra tooltip com o texto completo sempre que algum trecho precisar ser encurtado.</li>
 * </ul>
 */
final class JeiText {
    static final int LINE_HEIGHT = 9;

    private JeiText() {}

    /** Desenha em 1 linha sem jamais ultrapassar {@code maxWidth}. */
    static void drawFitted(GuiGraphics graphics, Font font, Component text,
                           int x, int y, int maxWidth, int color) {
        ScreenText.drawFitted(graphics, font, text, x, y, maxWidth, color, false);
    }

    /**
     * Desenha {@code text} quebrado em até {@code maxLines} linhas dentro de {@code maxWidth}.
     * Se ainda sobrar texto além do limite, a última linha recebe reticências ({@code …}).
     *
     * @return o novo {@code y} logo abaixo das linhas desenhadas (com {@code bottomGap} px de folga)
     */
    static int drawWrapped(GuiGraphics graphics, Font font, Component text,
                           int x, int y, int maxWidth, int maxLines, int bottomGap, int color) {
        if (maxLines <= 0 || maxWidth <= 0) return y;
        List<FormattedCharSequence> lines = font.split(text, maxWidth);
        if (lines.isEmpty()) return y;

        if (lines.size() <= maxLines) {
            for (FormattedCharSequence line : lines) {
                graphics.drawString(font, line, x, y, color, false);
                y += LINE_HEIGHT;
            }
            return y + bottomGap;
        }

        // Mais linhas do que cabe: desenha as (maxLines - 1) primeiras e ajusta o resto na última com "…".
        String full = text.getString();
        int drawn = 0;
        for (int i = 0; i < maxLines - 1; i++) {
            graphics.drawString(font, lines.get(i), x, y, color, false);
            y += LINE_HEIGHT;
            drawn++;
        }
        String remaining = skipFirstLines(font, full, maxWidth, drawn);
        graphics.drawString(font, ScreenText.fit(font, remaining, maxWidth), x, y, color, false);
        return y + LINE_HEIGHT + bottomGap;
    }

    /**
     * Desenha uma lista de parágrafos em sequência dentro de uma faixa vertical {@code [startY, maxY]},
     * distribuindo as linhas disponíveis de forma justa e sem jamais vazar para fora da caixa.
     */
    static void drawParagraphs(GuiGraphics graphics, Font font, List<LineSpec> specs,
                               int x, int startY, int maxWidth, int maxY) {
        int y = startY;
        int count = specs.size();
        for (int i = 0; i < count; i++) {
            int remainingEntries = count - i;
            int availHeight = maxY - y;
            int availLines = availHeight / LINE_HEIGHT;
            if (availLines <= 0) break;
            // Reserva pelo menos 1 linha para cada parágrafo restante.
            int maxLinesForThis = Math.max(1, availLines - (remainingEntries - 1));
            LineSpec spec = specs.get(i);
            maxLinesForThis = Math.min(spec.maxLines(), maxLinesForThis);
            int gap = (i < count - 1 && (maxY - (y + LINE_HEIGHT * maxLinesForThis)) >= (remainingEntries - 1) * LINE_HEIGHT + 2)
                    ? 2 : 1;
            y = drawWrapped(graphics, font, spec.text(), x, y, maxWidth, maxLinesForThis, gap, spec.color());
        }
    }

    /** Verifica se algum texto da lista precisaria ser encurtado no orçamento de linhas informado. */
    static boolean anyTruncated(Font font, List<LineSpec> specs, int maxWidth, int startY, int maxY) {
        int y = startY;
        int count = specs.size();
        for (int i = 0; i < count; i++) {
            int remainingEntries = count - i;
            int availLines = (maxY - y) / LINE_HEIGHT;
            if (availLines <= 0) return true;
            int maxLinesForThis = Math.min(specs.get(i).maxLines(), Math.max(1, availLines - (remainingEntries - 1)));
            List<FormattedCharSequence> split = font.split(specs.get(i).text(), maxWidth);
            if (split.size() > maxLinesForThis) return true;
            int gap = (i < count - 1 && (maxY - (y + LINE_HEIGHT * maxLinesForThis)) >= (remainingEntries - 1) * LINE_HEIGHT + 2)
                    ? 2 : 1;
            y += Math.max(1, split.size()) * LINE_HEIGHT + gap;
        }
        return false;
    }

    /** Adiciona todos os parágrafos completos no tooltip do JEI se o mouse estiver sobre a área e algo foi encurtado. */
    static void addParagraphTooltipIfTruncated(ITooltipBuilder tooltip, Font font, List<LineSpec> specs,
                                               int x, int startY, int maxWidth, int maxY,
                                               double mouseX, double mouseY) {
        if (mouseX < x || mouseX > x + maxWidth || mouseY < startY || mouseY > maxY) return;
        if (!anyTruncated(font, specs, maxWidth, startY, maxY)) return;
        for (LineSpec spec : specs) {
            tooltip.add(spec.text());
        }
    }

    /** Adiciona tooltip de linha única se o texto foi encurtado com reticências. */
    static void addLineTooltipIfTruncated(ITooltipBuilder tooltip, Font font, Component text,
                                          int x, int y, int maxWidth, double mouseX, double mouseY) {
        if (mouseX < x || mouseX > x + maxWidth || mouseY < y - 1 || mouseY > y + LINE_HEIGHT) return;
        if (font.width(text) > maxWidth) {
            tooltip.add(text);
        }
    }

    private static String skipFirstLines(Font font, String full, int maxWidth, int linesToSkip) {
        String rest = full.trim();
        for (int i = 0; i < linesToSkip && !rest.isEmpty(); i++) {
            String piece = font.plainSubstrByWidth(rest, maxWidth);
            if (piece.length() >= rest.length()) return "";
            // Tenta recuar até o último espaço para acompanhar a quebra por palavra.
            int cut = piece.length();
            if (cut < rest.length() && !Character.isWhitespace(rest.charAt(cut))) {
                int lastSpace = piece.lastIndexOf(' ');
                if (lastSpace > 0) cut = lastSpace;
            }
            rest = rest.substring(cut).stripLeading();
        }
        return rest;
    }

    record LineSpec(Component text, int color, int maxLines) {}

    /** Os itens de uma etiqueta, para mostrar num espaço do JEI (vazio se a etiqueta não tem nada). */
    public static java.util.List<net.minecraft.world.item.ItemStack> tagStacks(net.minecraft.tags.TagKey<net.minecraft.world.item.Item> tag) {
        java.util.List<net.minecraft.world.item.ItemStack> out = new java.util.ArrayList<>();
        for (var h : net.minecraft.core.registries.BuiltInRegistries.ITEM.getTagOrEmpty(tag)) out.add(new net.minecraft.world.item.ItemStack(h));
        return out;
    }
}
