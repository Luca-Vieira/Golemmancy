package com.golemmancy.compat.jei;

import java.util.List;

import com.golemmancy.client.screen.SteampunkUi;

import mezz.jei.api.gui.builder.ITooltipBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * Peças comuns das receitas visuais do JEI: seta de latão, selo curto debaixo da seta e o botão (i),
 * que guarda as explicações num balão para a receita ficar só com os itens.
 */
final class JeiVisual {
    static final int INFO_SIZE = 9;

    private JeiVisual() {}

    static void arrow(GuiGraphics graphics, int x, int y) {
        SteampunkUi.drawArrow(graphics, x, y, 1F);
    }

    /** Texto curto (tempo, chance) centrado debaixo da seta. */
    static void badge(GuiGraphics graphics, String text, int centerX, int y) {
        Font font = Minecraft.getInstance().font;
        graphics.drawString(font, text, centerX - font.width(text) / 2, y, 0xFF404040, false);
    }

    static void info(GuiGraphics graphics, int x, int y, double mouseX, double mouseY) {
        graphics.blitSprite(over(x, y, mouseX, mouseY) ? SteampunkUi.INFO_HOVER : SteampunkUi.INFO,
                x, y, INFO_SIZE, INFO_SIZE);
    }

    static boolean over(int x, int y, double mouseX, double mouseY) {
        return mouseX >= x && mouseX < x + INFO_SIZE && mouseY >= y && mouseY < y + INFO_SIZE;
    }

    /** Com o mouse no (i), mostra as linhas no balão; cores escuras viram claras para o fundo do balão. */
    static void infoTooltip(ITooltipBuilder tooltip, int x, int y, double mouseX, double mouseY,
                            List<JeiText.LineSpec> lines) {
        if (!over(x, y, mouseX, mouseY)) return;
        for (JeiText.LineSpec line : lines) {
            if (line.text().getString().isBlank()) continue;
            tooltip.add(line.text().copy().withColor(forTooltip(line.color())));
        }
    }

    static void infoTooltip(ITooltipBuilder tooltip, int x, int y, double mouseX, double mouseY,
                            Component title, List<JeiText.LineSpec> lines) {
        if (!over(x, y, mouseX, mouseY)) return;
        tooltip.add(title.copy().withColor(0xFFC24A));
        infoTooltip(tooltip, x, y, mouseX, mouseY, lines);
    }

    private static int forTooltip(int c) {
        int r = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, b = c & 0xFF;
        if (Math.abs(r - g) < 24 && Math.abs(g - b) < 24) return 0xC8C8C8;
        return ((r + 255) / 2) << 16 | ((g + 255) / 2) << 8 | ((b + 255) / 2);
    }
}
