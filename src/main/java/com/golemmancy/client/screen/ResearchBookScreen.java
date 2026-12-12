package com.golemmancy.client.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.golemmancy.research.ResearchNodes;
import com.golemmancy.research.ResearchSavedData;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Livro de Pesquisa (§11.1): tela limpa da árvore de 12 tecnologias em 4 ramos, mostrando quais
 * já estão concluídas (verde), disponíveis (azul) ou bloqueadas (cinza), com tooltip detalhado.
 */
public class ResearchBookScreen extends Screen {
    private static final int PANEL_W = 248;
    private static final int PANEL_H = 186;
    private static final int NODE_W = 58;
    private static final int NODE_H = 26;

    public ResearchBookScreen() {
        super(Component.translatable("item.golemmancy.research_book"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        int left = (width - PANEL_W) / 2;
        int top = (height - PANEL_H) / 2;

        // Fundo estilo livro/pergaminho clean.
        graphics.fill(left, top, left + PANEL_W, top + PANEL_H, 0xFFD9CFAF);
        graphics.fill(left, top, left + PANEL_W, top + 2, 0xFF6B5335);
        graphics.fill(left, top + PANEL_H - 2, left + PANEL_W, top + PANEL_H, 0xFF6B5335);
        graphics.fill(left, top, left + 2, top + PANEL_H, 0xFF6B5335);
        graphics.fill(left + PANEL_W - 2, top, left + PANEL_W, top + PANEL_H, 0xFF6B5335);

        Set<String> completed = ResearchSavedData.getClientCompleted();
        Component header = Component.translatable("golemmancy.screen.book.header",
                completed.size(), ResearchNodes.all().size());
        ScreenText.drawFitted(graphics, font, header, left + 8, top + 8, PANEL_W - 16, 0x3B2B16, false);

        // Rótulos dos 4 ramos à esquerda.
        for (ResearchNodes.Branch branch : ResearchNodes.Branch.values()) {
            int ry = top + 28 + branch.ordinal() * 36;
            ScreenText.drawFitted(graphics, font, branch.label(), left + 8, ry + 8, 46, branch.color(), false);
        }

        // Linhas horizontais conectando cada ramo.
        for (int row = 0; row < 4; row++) {
            int cy = top + 28 + row * 36 + NODE_H / 2;
            graphics.fill(left + 58, cy, left + 236, cy + 1, 0x806B5335);
        }

        ResearchNodes.Node hovered = null;
        for (ResearchNodes.Node node : ResearchNodes.all()) {
            int nx = left + 56 + node.col() * 62;
            int ny = top + 26 + node.row() * 36;
            boolean done = completed.contains(node.id());
            boolean unlocked = node.isUnlockedBy(completed);
            boolean over = mouseX >= nx && mouseX < nx + NODE_W && mouseY >= ny && mouseY < ny + NODE_H;
            if (over) hovered = node;

            int bg = done ? 0xFF2F7D36 : (unlocked ? 0xFF35689C : 0xFF7A7363);
            int border = over ? 0xFFFFFFFF : (done ? 0xFF8EF098 : (unlocked ? 0xFF8CC4FF : 0xFF4A443A));
            graphics.fill(nx - 1, ny - 1, nx + NODE_W + 1, ny + NODE_H + 1, border);
            graphics.fill(nx, ny, nx + NODE_W, ny + NODE_H, bg);

            if (!node.samples().isEmpty()) {
                graphics.renderFakeItem(node.samples().getFirst().asStack(), nx + 2, ny + 5);
            }
            ScreenText.drawFitted(graphics, font, node.title(), nx + 20, ny + 9, NODE_W - 22, 0xFFFFFF, true);
        }

        ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.book.footer"),
                left + 8, top + PANEL_H - 14, PANEL_W - 16, 0x5A462C, false);

        if (hovered != null) {
            List<Component> tip = new ArrayList<>();
            boolean done = completed.contains(hovered.id());
            boolean unlocked = hovered.isUnlockedBy(completed);
            tip.add(hovered.title().copy().withStyle(done ? ChatFormatting.GREEN
                    : (unlocked ? ChatFormatting.AQUA : ChatFormatting.GRAY)));
            tip.add(hovered.desc().copy().withStyle(ChatFormatting.GRAY));
            tip.add(hovered.branch().label().copy().withStyle(ChatFormatting.GOLD));
            for (ResearchNodes.Sample sample : hovered.samples()) {
                tip.add(Component.literal("• " + sample.count() + "× ")
                        .append(sample.asStack().getHoverName()).withStyle(ChatFormatting.WHITE));
            }
            if (!done && !unlocked && !hovered.prereqs().isEmpty()) {
                StringBuilder pre = new StringBuilder();
                for (String p : hovered.prereqs()) {
                    ResearchNodes.Node pn = ResearchNodes.byId(p);
                    if (pn == null) continue;
                    if (!pre.isEmpty()) pre.append(", ");
                    pre.append(pn.title().getString());
                }
                tip.add(Component.translatable("golemmancy.screen.book.prereq", pre.toString())
                        .withStyle(ChatFormatting.RED));
            }
            graphics.renderComponentTooltip(font, tip, mouseX, mouseY);
        }
    }
}
