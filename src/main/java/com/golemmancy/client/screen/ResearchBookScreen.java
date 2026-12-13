package com.golemmancy.client.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

import com.golemmancy.registry.ModBlocks;
import com.golemmancy.registry.ModItems;
import com.golemmancy.research.ResearchNodes;
import com.golemmancy.research.ResearchSavedData;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Livro de Golemancia (Guia + Árvore de Pesquisa): entregue grátis ao entrar no mundo e também
 * craftável. Possui 2 abas:
 * <ul>
 *   <li><b>Guia do Mod:</b> manual completo em 10 capítulos cobrindo primeiros passos, Batuta,
 *       Cérebros, Golems, Energia, Estruturas, Armazenamento, Líquidos/Mineração, Pesquisa e Combate.</li>
 *   <li><b>Árvore de Pesquisa:</b> todas as 24 tecnologias em 6 ramos com tooltips detalhados e
 *       resumo dos bônus passivos ativos na fábrica.</li>
 * </ul>
 */
public class ResearchBookScreen extends Screen {
    private static final int PANEL_W = 310;
    private static final int PANEL_H = 216;

    // Aba da Árvore (6 ramos × 4 colunas = 24 nós).
    private static final int NODE_W = 55;
    private static final int NODE_H = 22;

    // Aba do Guia (10 capítulos).
    private static final int INDEX_X = 8;
    private static final int INDEX_W = 94;
    private static final int PAGE_X = 108;
    private static final int PAGE_W = 194;
    private static final int PAGE_TEXT_TOP = 52;
    private static final int PAGE_TEXT_BOTTOM = 194;
    private static final int LINE_H = 10;

    private record Chapter(String id, Supplier<Item> icon) {
        Component title() {
            return Component.translatable("golemmancy.guide.chapter." + id + ".title");
        }

        Component body() {
            return Component.translatable("golemmancy.guide.chapter." + id + ".body");
        }
    }

    private static final List<Chapter> CHAPTERS = List.of(
            new Chapter("getting_started", () -> ModItems.STRAW_HAT.get()),
            new Chapter("baton", () -> ModItems.COMMAND_BATON.get()),
            new Chapter("brains", () -> ModItems.SIMPLE_BRAIN.get()),
            new Chapter("golems_parts", () -> ModItems.WHEEL_LEGS.get()),
            new Chapter("energy", () -> ModBlocks.GEARBOX.get().asItem()),
            new Chapter("structures", () -> ModBlocks.UPGRADE_PORT.get().asItem()),
            new Chapter("storage_transport", () -> ModBlocks.STORAGE_INTERFACE.get().asItem()),
            new Chapter("fluids_mining", () -> ModItems.JUICE_BUCKET.get()),
            new Chapter("research", () -> ModItems.QUILL_AND_INK.get()),
            new Chapter("combat_mother", () -> ModItems.LOVE_FOR_CHILDREN.get())
    );

    /** Preserva aba e capítulo abertos na sessão para facilitar consultas rápidas. */
    private static int savedTab = 0; // 0 = Guia, 1 = Árvore de Pesquisa
    private static int savedChapter = 0;

    private int activeTab = savedTab;
    private int activeChapter = savedChapter;
    private int scrollLine = 0;
    private int maxScrollLine = 0;

    private Button guideTabBtn;
    private Button treeTabBtn;
    private Button scrollUpBtn;
    private Button scrollDownBtn;

    public ResearchBookScreen() {
        super(Component.translatable("item.golemmancy.research_book"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        super.init();
        int left = (width - PANEL_W) / 2;
        int top = (height - PANEL_H) / 2;

        guideTabBtn = addRenderableWidget(Button.builder(
                        Component.translatable("golemmancy.screen.book.tab_guide"),
                        b -> switchTab(0))
                .bounds(left + 8, top + 6, 118, 16)
                .build());

        treeTabBtn = addRenderableWidget(Button.builder(
                        treeTabLabel(),
                        b -> switchTab(1))
                .bounds(left + 130, top + 6, 172, 16)
                .build());

        scrollUpBtn = addRenderableWidget(Button.builder(Component.literal("▲"), b -> scrollBy(-3))
                .bounds(left + PANEL_W - 22, top + 30, 14, 14)
                .build());
        scrollDownBtn = addRenderableWidget(Button.builder(Component.literal("▼"), b -> scrollBy(3))
                .bounds(left + PANEL_W - 22, top + PAGE_TEXT_BOTTOM - 14, 14, 14)
                .build());

        updateWidgetStates();
    }

    private Component treeTabLabel() {
        int done = ResearchSavedData.getClientCompleted().size();
        int total = ResearchNodes.all().size();
        return Component.translatable("golemmancy.screen.book.tab_tree", done, total);
    }

    private void switchTab(int tab) {
        this.activeTab = tab;
        savedTab = tab;
        updateWidgetStates();
    }

    private void selectChapter(int index) {
        this.activeChapter = Math.clamp(index, 0, CHAPTERS.size() - 1);
        savedChapter = this.activeChapter;
        this.scrollLine = 0;
        updateWidgetStates();
    }

    private void scrollBy(int delta) {
        this.scrollLine = Math.clamp(this.scrollLine + delta, 0, this.maxScrollLine);
        updateWidgetStates();
    }

    private void updateWidgetStates() {
        if (guideTabBtn != null) guideTabBtn.active = activeTab != 0;
        if (treeTabBtn != null) {
            treeTabBtn.active = activeTab != 1;
            treeTabBtn.setMessage(treeTabLabel());
        }
        boolean showScroll = activeTab == 0 && maxScrollLine > 0;
        if (scrollUpBtn != null) {
            scrollUpBtn.visible = showScroll;
            scrollUpBtn.active = scrollLine > 0;
        }
        if (scrollDownBtn != null) {
            scrollDownBtn.visible = showScroll;
            scrollDownBtn.active = scrollLine < maxScrollLine;
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (activeTab == 0 && button == 0) {
            int left = (width - PANEL_W) / 2;
            int top = (height - PANEL_H) / 2;
            for (int i = 0; i < CHAPTERS.size(); i++) {
                int bx = left + INDEX_X;
                int by = top + 28 + i * 18;
                if (mouseX >= bx && mouseX < bx + INDEX_W && mouseY >= by && mouseY < by + 17) {
                    selectChapter(i);
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (activeTab == 0 && maxScrollLine > 0) {
            scrollBy(scrollY > 0 ? -2 : 2);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        int left = (width - PANEL_W) / 2;
        int top = (height - PANEL_H) / 2;

        // Fundo estilo livro aberto de pergaminho com moldura de madeira.
        graphics.fill(left, top, left + PANEL_W, top + PANEL_H, 0xFFE3D8BA);
        graphics.fill(left, top, left + PANEL_W, top + 2, 0xFF5D4428);
        graphics.fill(left, top + PANEL_H - 2, left + PANEL_W, top + PANEL_H, 0xFF5D4428);
        graphics.fill(left, top, left + 2, top + PANEL_H, 0xFF5D4428);
        graphics.fill(left + PANEL_W - 2, top, left + PANEL_W, top + PANEL_H, 0xFF5D4428);
        // Linha separadora abaixo das abas.
        graphics.fill(left + 6, top + 24, left + PANEL_W - 6, top + 25, 0xFF8C724E);

        if (activeTab == 0) {
            renderGuideTab(graphics, left, top, mouseX, mouseY);
        } else {
            renderTreeTab(graphics, left, top, mouseX, mouseY);
        }

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void renderGuideTab(GuiGraphics graphics, int left, int top, int mouseX, int mouseY) {
        // Índice de 10 capítulos à esquerda.
        for (int i = 0; i < CHAPTERS.size(); i++) {
            Chapter ch = CHAPTERS.get(i);
            int bx = left + INDEX_X;
            int by = top + 28 + i * 18;
            boolean selected = i == activeChapter;
            boolean hovered = mouseX >= bx && mouseX < bx + INDEX_W && mouseY >= by && mouseY < by + 17;

            int bg = selected ? 0xFFC5A96A : (hovered ? 0xFFD5C59A : 0xFFD8CCB0);
            int border = selected ? 0xFF6B4B1E : 0xFF9E8A64;
            graphics.fill(bx, by, bx + INDEX_W, by + 17, border);
            graphics.fill(bx + 1, by + 1, bx + INDEX_W - 1, by + 16, bg);

            graphics.pose().pushPose();
            graphics.pose().translate(bx + 2, by + 2, 0);
            graphics.pose().scale(0.8F, 0.8F, 1.0F);
            graphics.renderFakeItem(new ItemStack(ch.icon().get()), 0, 0);
            graphics.pose().popPose();

            ScreenText.drawFitted(graphics, font, ch.title(), bx + 17, by + 5, INDEX_W - 20,
                    selected ? 0x2B1A08 : 0x4A3A24, false);
        }

        // Divisória vertical entre índice e página.
        graphics.fill(left + PAGE_X - 4, top + 27, left + PAGE_X - 3, top + PANEL_H - 8, 0xFF9E8A64);

        // Página de conteúdo do capítulo selecionado.
        Chapter current = CHAPTERS.get(activeChapter);
        int px = left + PAGE_X;
        graphics.renderFakeItem(new ItemStack(current.icon().get()), px, top + 29);
        ScreenText.drawFitted(graphics, font, current.title(), px + 20, top + 33, PAGE_W - 44, 0x3B2510, false);
        graphics.fill(px, top + 47, px + PAGE_W - 20, top + 48, 0xFFB09B72);

        // Quebra linhas respeitando parágrafos (\n) sem nunca vazar da página.
        int textWidth = PAGE_W - 20;
        List<FormattedCharSequence> lines = buildWrappedLines(current.body().getString(), textWidth);
        int visibleLines = Math.max(1, (PAGE_TEXT_BOTTOM - PAGE_TEXT_TOP) / LINE_H);
        int newMax = Math.max(0, lines.size() - visibleLines);
        if (newMax != maxScrollLine) {
            maxScrollLine = newMax;
            scrollLine = Math.clamp(scrollLine, 0, maxScrollLine);
            updateWidgetStates();
        }

        int y = top + PAGE_TEXT_TOP;
        for (int i = scrollLine; i < lines.size() && i < scrollLine + visibleLines; i++) {
            graphics.drawString(font, lines.get(i), px, y, 0x2E2214, false);
            y += LINE_H;
        }

        // Rodapé do guia (indicador de capítulo e rolagem).
        Component footer = maxScrollLine > 0
                ? Component.translatable("golemmancy.screen.book.guide_scroll", activeChapter + 1, CHAPTERS.size())
                : Component.translatable("golemmancy.screen.book.guide_page", activeChapter + 1, CHAPTERS.size());
        ScreenText.drawFitted(graphics, font, footer, px, top + PANEL_H - 13, PAGE_W - 4, 0x6A5436, false);
    }

    private List<FormattedCharSequence> buildWrappedLines(String raw, int maxWidth) {
        List<FormattedCharSequence> out = new ArrayList<>();
        String[] paragraphs = raw.split("\n", -1);
        for (String p : paragraphs) {
            if (p.isEmpty()) {
                out.add(FormattedCharSequence.EMPTY);
            } else {
                out.addAll(font.split(Component.literal(p), maxWidth));
            }
        }
        return out;
    }

    private void renderTreeTab(GuiGraphics graphics, int left, int top, int mouseX, int mouseY) {
        Set<String> completed = ResearchSavedData.getClientCompleted();

        // Rótulos dos 6 ramos à esquerda + linhas horizontais de conexão.
        for (ResearchNodes.Branch branch : ResearchNodes.Branch.values()) {
            int ry = top + 30 + branch.ordinal() * 26;
            ScreenText.drawFitted(graphics, font, branch.label(), left + 8, ry + 7, 56, branch.color(), false);
            int cy = ry + NODE_H / 2;
            graphics.fill(left + 68, cy, left + PANEL_W - 14, cy + 1, 0x706B5335);
        }

        ResearchNodes.Node hovered = null;
        for (ResearchNodes.Node node : ResearchNodes.all()) {
            int nx = left + 68 + node.col() * 59;
            int ny = top + 30 + node.row() * 26;
            boolean done = completed.contains(node.id());
            boolean unlocked = node.isUnlockedBy(completed);
            boolean over = mouseX >= nx && mouseX < nx + NODE_W && mouseY >= ny && mouseY < ny + NODE_H;
            if (over) hovered = node;

            int bg = done ? 0xFF2F7D36 : (unlocked ? 0xFF35689C : 0xFF7A7363);
            int border = over ? 0xFFFFFFFF : (done ? 0xFF8EF098 : (unlocked ? 0xFF8CC4FF : 0xFF4A443A));
            graphics.fill(nx - 1, ny - 1, nx + NODE_W + 1, ny + NODE_H + 1, border);
            graphics.fill(nx, ny, nx + NODE_W, ny + NODE_H, bg);

            if (!node.samples().isEmpty()) {
                graphics.renderFakeItem(node.samples().getFirst().asStack(), nx + 2, ny + 3);
            }
            ScreenText.drawFitted(graphics, font, node.title(), nx + 20, ny + 7, NODE_W - 22, 0xFFFFFF, true);
        }

        // Rodapé com os bônus passivos ativos na fábrica.
        graphics.fill(left + 6, top + 187, left + PANEL_W - 6, top + 188, 0xFF8C724E);
        ResearchSavedData.Bonuses b = ResearchSavedData.getClientBonuses();
        Component bonusLine = completed.isEmpty()
                ? Component.translatable("golemmancy.screen.book.footer")
                : Component.translatable("golemmancy.screen.book.bonuses",
                        Math.round(b.stationSpeedBonus() * 100),
                        Math.round(b.fluidSpeedBonus() * 100),
                        Math.round(b.miningSpeedBonus() * 100),
                        b.carryBonus(),
                        Math.round(b.combatDamageBonus() * 100));
        ScreenText.drawFitted(graphics, font, bonusLine, left + 8, top + 193, PANEL_W - 16, 0x2F5E22, false);
        ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.book.tree_tip"),
                left + 8, top + 203, PANEL_W - 16, 0x5A462C, false);

        if (hovered != null) {
            renderNodeTooltip(graphics, hovered, completed, mouseX, mouseY);
        }
    }

    private void renderNodeTooltip(GuiGraphics graphics, ResearchNodes.Node hovered, Set<String> completed,
                                   int mouseX, int mouseY) {
        List<Component> tip = new ArrayList<>();
        boolean done = completed.contains(hovered.id());
        boolean unlocked = hovered.isUnlockedBy(completed);
        tip.add(hovered.title().copy().withStyle(done ? ChatFormatting.GREEN
                : (unlocked ? ChatFormatting.AQUA : ChatFormatting.GRAY)));
        tip.add(hovered.desc().copy().withStyle(ChatFormatting.GRAY));
        tip.add(hovered.branch().label().copy().withStyle(ChatFormatting.GOLD));
        tip.add(hovered.branch().bonusLabel().copy().withStyle(ChatFormatting.GREEN));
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
