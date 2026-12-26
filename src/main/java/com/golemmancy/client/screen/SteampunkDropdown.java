package com.golemmancy.client.screen;

import java.util.List;
import java.util.function.IntConsumer;

import javax.annotation.Nullable;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * Menu suspenso (<b>select / dropdown</b>) Steampunk 100% por código.
 *
 * <p>Substitui botões que ciclavam opções "às cegas": ao clicar, abre uma lista flutuante acima
 * de todos os outros controles mostrando todas as opções disponíveis, destaque em hover dourado,
 * barra de rolagem (roda do mouse) e tooltip descritivo da opção sob o cursor.
 */
public final class SteampunkDropdown {
    public record Option(Component label, @Nullable Component description) {}

    private static final int ITEM_H = 13;
    private static final int MAX_VISIBLE = 7;

    private final int anchorX;
    private final int anchorY;
    private final int width;
    private final List<Option> options;
    private final int selectedIndex;
    private final IntConsumer onSelect;

    private int scroll;
    private int menuX;
    private int menuY;
    private int menuW;
    private int menuH;

    public SteampunkDropdown(int anchorX, int anchorY, int anchorHeight, int width,
                             int screenWidth, int screenHeight,
                             List<Option> options, int selectedIndex, IntConsumer onSelect) {
        this.anchorX = anchorX;
        this.anchorY = anchorY;
        this.width = Math.max(width, 96);
        this.options = List.copyOf(options);
        this.selectedIndex = selectedIndex;
        this.onSelect = onSelect;

        int visible = Math.min(MAX_VISIBLE, Math.max(1, this.options.size()));
        this.menuW = this.width;
        this.menuH = visible * ITEM_H + 6;
        // Se não couber para baixo, abre para cima do botão.
        int belowY = anchorY + anchorHeight + 1;
        if (belowY + menuH <= screenHeight - 6) {
            this.menuY = belowY;
        } else {
            this.menuY = Math.max(6, anchorY - menuH - 1);
        }
        this.menuX = Math.clamp(anchorX, 6, Math.max(6, screenWidth - menuW - 6));

        // Centraliza o scroll inicial próximo à opção atualmente selecionada.
        int maxScroll = maxScroll();
        if (selectedIndex >= visible) {
            this.scroll = Math.clamp(selectedIndex - visible / 2, 0, maxScroll);
        }
    }

    private int maxScroll() {
        return Math.max(0, options.size() - MAX_VISIBLE);
    }

    private int visibleCount() {
        return Math.min(MAX_VISIBLE, options.size());
    }

    public boolean isMouseOver(double mouseX, double mouseY) {
        return mouseX >= menuX && mouseX < menuX + menuW && mouseY >= menuY && mouseY < menuY + menuH;
    }

    /** Retorna {@code true} se o clique foi tratado (seleção ou fechamento ao clicar fora). */
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return false;
        if (!isMouseOver(mouseX, mouseY)) return false;
        int relY = (int) mouseY - (menuY + 3);
        int row = relY / ITEM_H;
        int idx = scroll + row;
        if (row >= 0 && row < visibleCount() && idx >= 0 && idx < options.size()) {
            onSelect.accept(idx);
            return true;
        }
        return true;
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
        if (!isMouseOver(mouseX, mouseY) || maxScroll() == 0) return false;
        scroll = Math.clamp(scroll + (scrollY > 0 ? -1 : 1), 0, maxScroll());
        return true;
    }

    public void render(GuiGraphics graphics, Font font, int mouseX, int mouseY) {
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 320);

        // Sombra suave + painel metálico Steampunk flutuante
        graphics.fill(menuX + 2, menuY + 2, menuX + menuW + 3, menuY + menuH + 3, 0x99000000);
        graphics.fill(menuX, menuY, menuX + menuW, menuY + menuH, SteampunkUi.BG_OUTER);
        graphics.fill(menuX + 1, menuY + 1, menuX + menuW - 1, menuY + menuH - 1, SteampunkUi.BG_FRAME_BRASS);
        graphics.fill(menuX + 2, menuY + 2, menuX + menuW - 2, menuY + menuH - 2, SteampunkUi.BG_INSET);

        int visible = visibleCount();
        boolean hasScroll = maxScroll() > 0;
        int contentW = menuW - (hasScroll ? 11 : 6);
        Option hoveredOption = null;

        for (int row = 0; row < visible; row++) {
            int idx = scroll + row;
            if (idx >= options.size()) break;
            Option opt = options.get(idx);
            int iy = menuY + 3 + row * ITEM_H;
            boolean hovered = mouseX >= menuX + 2 && mouseX < menuX + 2 + contentW
                    && mouseY >= iy && mouseY < iy + ITEM_H;
            boolean selected = idx == selectedIndex;

            if (hovered) {
                graphics.fillGradient(menuX + 3, iy, menuX + 3 + contentW, iy + ITEM_H, 0xFF705024, 0xFF523818);
                graphics.renderOutline(menuX + 3, iy, contentW, ITEM_H, SteampunkUi.BG_FRAME_HIGHLIGHT);
                hoveredOption = opt;
            } else if (selected) {
                graphics.fill(menuX + 3, iy, menuX + 3 + contentW, iy + ITEM_H, 0xFF3E3022);
            } else if ((row & 1) == 1) {
                graphics.fill(menuX + 3, iy, menuX + 3 + contentW, iy + ITEM_H, 0xFF231D1A);
            }

            String prefix = selected ? "▸ " : "  ";
            int textColor = hovered ? 0xFFFFF4D2 : (selected ? SteampunkUi.TEXT_TITLE : SteampunkUi.TEXT_PRIMARY);
            ScreenText.drawFitted(graphics, font, Component.literal(prefix).append(opt.label()),
                    menuX + 5, iy + 3, contentW - 4, textColor, false);
        }

        // Barra de rolagem metálica à direita quando há mais opções que o limite visível
        if (hasScroll) {
            int trackX = menuX + menuW - 6;
            int trackY = menuY + 3;
            int trackH = menuH - 6;
            graphics.fill(trackX, trackY, trackX + 3, trackY + trackH, 0xFF120F0E);
            int thumbH = Math.max(12, trackH * visible / options.size());
            int thumbY = trackY + (trackH - thumbH) * scroll / maxScroll();
            graphics.fill(trackX, thumbY, trackX + 3, thumbY + thumbH, SteampunkUi.BG_FRAME_BRASS);
            graphics.fill(trackX, thumbY, trackX + 2, thumbY + 1, SteampunkUi.BG_FRAME_HIGHLIGHT);
        }

        // Tooltip descritivo lateral para a opção em hover
        if (hoveredOption != null && hoveredOption.description() != null) {
            graphics.renderTooltip(font, font.split(hoveredOption.description(), 170), mouseX, mouseY);
        }

        graphics.pose().popPose();
    }

    /** Desenha um botão fechado com aparência de campo select (texto + seta ▾) em Steampunk. */
    public static Component selectLabel(Component current, boolean open) {
        return Component.empty().append(current).append(open ? " ▴" : " ▾");
    }

    /**
     * Envia ao servidor o número exato de cliques de ciclo necessários para ir diretamente de
     * {@code currentIdx} até {@code targetIdx} em menus que expõem um botão cíclico.
     */
    public static void sendCycleClicks(net.minecraft.client.Minecraft mc, int containerId,
                                       int cycleButtonId, int currentIdx, int targetIdx, int count) {
        if (mc == null || mc.gameMode == null || count <= 1) return;
        int steps = Math.floorMod(targetIdx - currentIdx, count);
        for (int i = 0; i < steps; i++) {
            mc.gameMode.handleInventoryButtonClick(containerId, cycleButtonId);
        }
    }
}
