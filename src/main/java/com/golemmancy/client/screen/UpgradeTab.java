package com.golemmancy.client.screen;

import com.golemmancy.structure.upgrade.UpgradeSchema;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.ScreenEvent;

/**
 * Aba de upgrades presa à esquerda da tela de cada estrutura: mostra os upgrades que ela aceita (ícones) e, ao passar
 * o mouse, o que cada um faz nela (esquema de papéis fixos, {@link UpgradeSchema}).
 *
 * <p>Desenhada por evento para valer em todas as telas de estrutura sem mexer em cada uma. Nada é criado por quadro
 * além da lista do tooltip quando o mouse está em cima.
 */
public final class UpgradeTab {
    private static final int W = 22;
    private static final int TOP = 4;
    private static final int ROW = 18;

    private UpgradeTab() {}

    /** Upgrades aceitos pela estrutura desta tela (vazio se não for tela de estrutura). */
    public static List<UpgradeSchema.Entry> entriesFor(AbstractContainerScreen<?> screen) {
        ResourceLocation key;
        try {
            key = BuiltInRegistries.MENU.getKey(screen.getMenu().getType());
        } catch (UnsupportedOperationException e) {
            return List.of(); // inventário do jogador não tem tipo de menu
        }
        if (key == null || !"golemmancy".equals(key.getNamespace())) return List.of();
        return UpgradeSchema.forMenu(key.getPath());
    }

    /** Área ocupada pela aba (para o JEI não pôr a lista de itens por cima). */
    @Nullable
    public static Rect2i area(AbstractContainerScreen<?> screen) {
        List<UpgradeSchema.Entry> entries = entriesFor(screen);
        if (entries.isEmpty()) return null;
        return new Rect2i(screen.getGuiLeft() - W + 1, screen.getGuiTop() + TOP, W, 6 + entries.size() * ROW);
    }

    public static void onRender(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen)) return;
        List<UpgradeSchema.Entry> entries = entriesFor(screen);
        if (entries.isEmpty()) return;
        GuiGraphics g = event.getGuiGraphics();
        int x = screen.getGuiLeft() - W + 1;
        int y = screen.getGuiTop() + TOP;
        int h = 6 + entries.size() * ROW;
        g.pose().pushPose();
        g.pose().translate(0, 0, -50); // atrás dos tooltips da própria tela
        SteampunkUi.drawPanel(g, x, y, W + 3, h);
        g.pose().popPose();
        int hovered = -1;
        for (int i = 0; i < entries.size(); i++) {
            int ix = x + 3;
            int iy = y + 3 + i * ROW;
            g.renderItem(entries.get(i).kind().icon(), ix, iy);
            if (event.getMouseX() >= ix && event.getMouseX() < ix + 16 && event.getMouseY() >= iy && event.getMouseY() < iy + 17) {
                hovered = i;
            }
        }
        if (hovered >= 0 && screen.getMenu().getCarried().isEmpty()) {
            UpgradeSchema.Entry entry = entries.get(hovered);
            List<Component> lines = new ArrayList<>(3);
            lines.add(entry.kind().icon().getHoverName().copy().withStyle(ChatFormatting.GOLD));
            lines.add(entry.effect().text().copy().withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("golemmancy.upgrade.tab_hint").withStyle(ChatFormatting.DARK_GRAY));
            g.renderComponentTooltip(Minecraft.getInstance().font, lines, event.getMouseX(), event.getMouseY());
        }
    }
}
