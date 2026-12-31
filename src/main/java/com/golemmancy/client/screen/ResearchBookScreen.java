package com.golemmancy.client.screen;

import com.golemmancy.progress.ProgressSavedData;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.MutableComponent;
import com.golemmancy.research.ResearchLocks;
import com.golemmancy.progress.ProgressMilestones;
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
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Livro de Golemancia (Guia em 12 capítulos + Árvore de Pesquisa com 24 projetos):
 * tema Steampunk em pergaminho e latão desenhado 100% por código.
 *
 * <p>O fundo do livro é desenhado dentro de {@link #renderBackground} para evitar que o blur
 * padrão do Minecraft 1.21 ofusque o conteúdo abaixo dos widgets.
 */
public class ResearchBookScreen extends Screen {
    private static final int PANEL_W = 340;
    private static final int PANEL_H = 228;

    // Aba da Árvore (6 ramos × 4 colunas = 24 nós).
    private static final int NODE_W = 62;
    private static final int NODE_H = 22;

    // Aba do Guia (12 capítulos).
    private static final int INDEX_X = 8;
    private static final int INDEX_W = 104;
    private static final int INDEX_ROW_H = 16;
    private static final int PAGE_X = 118;
    private static final int PAGE_W = 214;
    private static final int PAGE_TEXT_TOP = 54;
    private static final int PAGE_TEXT_BOTTOM = 200;
    private static final int LINE_H = 10;

    private record Chapter(String id, Supplier<Item> icon) {
        Component title() {
            return Component.translatable("golemmancy.guide.chapter." + id + ".title");
        }

        Component body() {
            return Component.translatable("golemmancy.guide.chapter." + id + ".body");
        }
    }

    private record StyledLine(FormattedCharSequence text, int color, boolean heading) {}

    private static final List<Chapter> CHAPTERS = List.of(
            new Chapter("getting_started", () -> ModItems.STRAW_HAT.get()),
            new Chapter("baton", () -> ModItems.COMMAND_BATON.get()),
            new Chapter("brains", () -> ModItems.SIMPLE_BRAIN.get()),
            new Chapter("programming", () -> ModItems.ADVANCED_BRAIN.get()),
            new Chapter("golems_parts", () -> ModItems.WHEEL_LEGS.get()),
            new Chapter("energy", () -> ModBlocks.GEARBOX.get().asItem()),
            new Chapter("structures", () -> ModBlocks.UPGRADE_PORT.get().asItem()),
            new Chapter("upgrades_world", () -> ModItems.GOLEM_HAMMER.get()),
            new Chapter("storage_transport", () -> ModBlocks.STORAGE_INTERFACE.get().asItem()),
            new Chapter("fluids_mining", () -> ModItems.JUICE_BUCKET.get()),
            new Chapter("research", () -> ModItems.QUILL_AND_INK.get()),
            new Chapter("combat_mother", () -> ModItems.LOVE_FOR_CHILDREN.get())
    );

    private static int savedTab = 0; // 0 = Guia, 1 = Árvore de Pesquisa
    private static int savedChapter = 0;

    private int activeTab = savedTab;
    private int activeChapter = Math.clamp(savedChapter, 0, CHAPTERS.size() - 1);
    private int scrollLine = 0;
    private int maxScrollLine = 0;

    private SteampunkButton guideTabBtn;
    private SteampunkButton treeTabBtn;
    private SteampunkButton progressTabBtn;
    private SteampunkButton scrollUpBtn;
    private SteampunkButton scrollDownBtn;
    private SteampunkButton prevChapterBtn;
    private SteampunkButton nextChapterBtn;

    public ResearchBookScreen() {
        super(Component.translatable("item.golemmancy.research_book"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    protected void init() {
        nodeIcons = null;
        super.init();
        int left = (width - PANEL_W) / 2;
        int top = (height - PANEL_H) / 2;

        guideTabBtn = addRenderableWidget(SteampunkButton.tab(
                left + 8, top + 6, 104, 17,
                Component.translatable("golemmancy.screen.book.tab_guide"),
                b -> switchTab(0)));

        progressTabBtn = addRenderableWidget(SteampunkButton.tab(
                left + 116, top + 6, 104, 17,
                progressTabLabel(),
                b -> switchTab(2)));

        treeTabBtn = addRenderableWidget(SteampunkButton.tab(
                left + 224, top + 6, 108, 17,
                treeTabLabel(),
                b -> switchTab(1)));

        scrollUpBtn = addRenderableWidget(SteampunkButton.brass(
                left + PANEL_W - 22, top + 30, 14, 14,
                Component.literal("▲"), b -> scrollBy(-4)));
        scrollDownBtn = addRenderableWidget(SteampunkButton.brass(
                left + PANEL_W - 22, top + PAGE_TEXT_BOTTOM - 14, 14, 14,
                Component.literal("▼"), b -> scrollBy(4)));

        prevChapterBtn = addRenderableWidget(SteampunkButton.brass(
                left + PAGE_X, top + PANEL_H - 22, 54, 15,
                Component.translatable("golemmancy.screen.book.prev"),
                b -> selectChapter(activeChapter - 1)));
        nextChapterBtn = addRenderableWidget(SteampunkButton.brass(
                left + PANEL_W - 62, top + PANEL_H - 22, 54, 15,
                Component.translatable("golemmancy.screen.book.next"),
                b -> selectChapter(activeChapter + 1)));

        updateWidgetStates();
    }

    private Component treeTabLabel() {
        int done = ResearchSavedData.getClientCompleted().size();
        int total = ResearchNodes.all().size();
        return Component.translatable("golemmancy.screen.book.tab_tree", done, total);
    }

    private Component progressTabLabel() {
        int done = 0;
        java.util.Set<String> d = ProgressSavedData.getClientDone();
        for (ProgressMilestones.Milestone m : ProgressMilestones.all()) if (d.contains(m.id())) done++;
        return Component.translatable("golemmancy.screen.book.tab_progress", done, ProgressMilestones.all().size());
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
        if (guideTabBtn != null) {
            guideTabBtn.active = activeTab != 0;
            guideTabBtn.setSelected(activeTab == 0);
        }
        if (treeTabBtn != null) {
            treeTabBtn.active = activeTab != 1;
            treeTabBtn.setSelected(activeTab == 1);
            treeTabBtn.setMessage(treeTabLabel());
        }
        if (progressTabBtn != null) {
            progressTabBtn.active = activeTab != 2;
            progressTabBtn.setSelected(activeTab == 2);
            progressTabBtn.setMessage(progressTabLabel());
        }
        boolean isGuide = activeTab == 0;
        boolean showScroll = isGuide && maxScrollLine > 0;
        if (scrollUpBtn != null) {
            scrollUpBtn.visible = showScroll;
            scrollUpBtn.active = scrollLine > 0;
        }
        if (scrollDownBtn != null) {
            scrollDownBtn.visible = showScroll;
            scrollDownBtn.active = scrollLine < maxScrollLine;
        }
        if (prevChapterBtn != null) {
            prevChapterBtn.visible = isGuide;
            prevChapterBtn.active = activeChapter > 0;
        }
        if (nextChapterBtn != null) {
            nextChapterBtn.visible = isGuide;
            nextChapterBtn.active = activeChapter < CHAPTERS.size() - 1;
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (activeTab == 0 && button == 0) {
            int left = (width - PANEL_W) / 2;
            int top = (height - PANEL_H) / 2;
            for (int i = 0; i < CHAPTERS.size(); i++) {
                int bx = left + INDEX_X;
                int by = top + 30 + i * INDEX_ROW_H;
                if (mouseX >= bx && mouseX < bx + INDEX_W && mouseY >= by && mouseY < by + INDEX_ROW_H - 1) {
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

    /**
     * Desenha o fundo escuro/blur do jogo uma única vez e, logo acima dele, a encadernação do livro.
     * Assim os botões e o conteúdo do livro ficam 100% nítidos sem serem ofuscados pelo blur.
     */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        int left = (width - PANEL_W) / 2;
        int top = (height - PANEL_H) / 2;
        SteampunkUi.drawBookPanel(graphics, left, top, PANEL_W, PANEL_H);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Chama super.render primeiro: executa renderBackground (blur + capa/pergaminho) e desenha os botões Steampunk.
        super.render(graphics, mouseX, mouseY, partialTick);
        int left = (width - PANEL_W) / 2;
        int top = (height - PANEL_H) / 2;

        if (activeTab == 0) {
            renderGuideTab(graphics, left, top, mouseX, mouseY);
        } else if (activeTab == 2) {
            renderProgressTab(graphics, left, top, mouseX, mouseY);
        } else {
            renderTreeTab(graphics, left, top, mouseX, mouseY);
        }
    }

    private void renderGuideTab(GuiGraphics graphics, int left, int top, int mouseX, int mouseY) {
        // Índice de 12 capítulos à esquerda.
        for (int i = 0; i < CHAPTERS.size(); i++) {
            Chapter ch = CHAPTERS.get(i);
            int bx = left + INDEX_X;
            int by = top + 30 + i * INDEX_ROW_H;
            boolean selected = i == activeChapter;
            boolean hovered = mouseX >= bx && mouseX < bx + INDEX_W && mouseY >= by && mouseY < by + INDEX_ROW_H - 1;

            int bgTop = selected ? 0xFFC59B55 : (hovered ? 0xFFD9C79B : 0xFFDFD3B4);
            int bgBot = selected ? 0xFFA57A39 : (hovered ? 0xFFCBB685 : 0xFFD2C4A0);
            int border = selected ? 0xFF5A3714 : (hovered ? 0xFF8C6838 : 0xFFA7926A);
            graphics.fill(bx, by, bx + INDEX_W, by + INDEX_ROW_H - 1, border);
            graphics.fillGradient(bx + 1, by + 1, bx + INDEX_W - 1, by + INDEX_ROW_H - 2, bgTop, bgBot);
            if (selected) {
                graphics.fill(bx + 1, by + 1, bx + 3, by + INDEX_ROW_H - 2, SteampunkUi.BG_FRAME_HIGHLIGHT);
            }

            graphics.pose().pushPose();
            graphics.pose().translate(bx + 3, by + 1.5F, 0);
            graphics.pose().scale(0.75F, 0.75F, 1.0F);
            graphics.renderFakeItem(new ItemStack(ch.icon().get()), 0, 0);
            graphics.pose().popPose();

            ScreenText.drawFitted(graphics, font, ch.title(), bx + 17, by + 4, INDEX_W - 20,
                    selected ? 0x261404 : SteampunkUi.PARCHMENT_INK, false);
        }

        // Lombada/costura vertical entre índice e página
        graphics.fill(left + PAGE_X - 5, top + 28, left + PAGE_X - 3, top + PANEL_H - 7, 0xFF9C835C);
        graphics.fill(left + PAGE_X - 3, top + 28, left + PAGE_X - 2, top + PANEL_H - 7, 0x55FFFFFF);

        // Cabeçalho da página
        Chapter current = CHAPTERS.get(activeChapter);
        int px = left + PAGE_X;
        graphics.renderFakeItem(new ItemStack(current.icon().get()), px, top + 30);
        ScreenText.drawFitted(graphics, font, current.title(), px + 20, top + 34, PAGE_W - 44,
                SteampunkUi.PARCHMENT_HEADING, false);
        graphics.fill(px, top + 48, px + PAGE_W - 22, top + 49, 0xFF9E7B48);
        graphics.fill(px, top + 49, px + PAGE_W - 22, top + 50, 0x60FFF5DC);

        // Texto formatado com subtítulos (## ) e marcadores (• / 1.)
        int textWidth = PAGE_W - 24;
        List<StyledLine> lines = buildStyledLines(current.body().getString(), textWidth);
        int visibleLines = Math.max(1, (PAGE_TEXT_BOTTOM - PAGE_TEXT_TOP) / LINE_H);
        int newMax = Math.max(0, lines.size() - visibleLines);
        if (newMax != maxScrollLine) {
            maxScrollLine = newMax;
            scrollLine = Math.clamp(scrollLine, 0, maxScrollLine);
            updateWidgetStates();
        }

        int y = top + PAGE_TEXT_TOP;
        for (int i = scrollLine; i < lines.size() && i < scrollLine + visibleLines; i++) {
            StyledLine sl = lines.get(i);
            graphics.drawString(font, sl.text(), px, y, sl.color(), false);
            if (sl.heading()) {
                graphics.fill(px, y + 8, px + Math.min(textWidth, 120), y + 9, 0x557B4C1E);
            }
            y += LINE_H;
        }

        // Trilho visual da barra de rolagem entre ▲ e ▼
        if (maxScrollLine > 0) {
            int trackX = left + PANEL_W - 17;
            int trackY = top + 46;
            int trackH = (PAGE_TEXT_BOTTOM - 16) - 46;
            if (trackH > 12) {
                graphics.fill(trackX, trackY, trackX + 4, trackY + trackH, 0x456B4E2B);
                int thumbH = Math.max(12, trackH * visibleLines / Math.max(1, lines.size()));
                int thumbY = trackY + (trackH - thumbH) * scrollLine / maxScrollLine;
                graphics.fill(trackX, thumbY, trackX + 4, thumbY + thumbH, SteampunkUi.BG_FRAME_BRASS);
            }
        }

        // Indicador de capítulo centralizado entre Anterior e Próximo
        Component pageNum = Component.translatable("golemmancy.screen.book.guide_page",
                activeChapter + 1, CHAPTERS.size());
        ScreenText.drawCenteredFitted(graphics, font, pageNum,
                left + PAGE_X + PAGE_W / 2 - 4, top + PANEL_H - 18, 96, SteampunkUi.PARCHMENT_MUTED, false);
    }

    private List<StyledLine> buildStyledLines(String raw, int maxWidth) {
        List<StyledLine> out = new ArrayList<>();
        String[] paragraphs = raw.split("\n", -1);
        for (String p : paragraphs) {
            if (p.isEmpty()) {
                out.add(new StyledLine(FormattedCharSequence.EMPTY, SteampunkUi.PARCHMENT_INK, false));
                continue;
            }
            if (p.startsWith("## ")) {
                String head = p.substring(3);
                List<FormattedCharSequence> wrapped = font.split(
                        Component.literal(head).withStyle(ChatFormatting.BOLD), maxWidth);
                for (int i = 0; i < wrapped.size(); i++) {
                    out.add(new StyledLine(wrapped.get(i), SteampunkUi.PARCHMENT_HEADING, i == wrapped.size() - 1));
                }
            } else if (p.startsWith("• ") || (p.length() > 2 && Character.isDigit(p.charAt(0)) && p.charAt(1) == '.')) {
                for (FormattedCharSequence line : font.split(Component.literal(p), maxWidth)) {
                    out.add(new StyledLine(line, 0xFF28190B, false));
                }
            } else {
                for (FormattedCharSequence line : font.split(Component.literal(p), maxWidth)) {
                    out.add(new StyledLine(line, SteampunkUi.PARCHMENT_INK, false));
                }
            }
        }
        return out;
    }

    private void renderTreeTab(GuiGraphics graphics, int left, int top, int mouseX, int mouseY) {
        Set<String> completed = ResearchSavedData.getClientCompleted();

        // Área rebaixada escura de diagrama técnico Steampunk para os 24 nós de pesquisa
        SteampunkUi.drawInsetBox(graphics, left + 7, top + 29, PANEL_W - 14, 165);

        var branches = ResearchNodes.branches();
        for (int bi = 0; bi < branches.size(); bi++) {
            ResearchNodes.Branch branch = branches.get(bi);
            int ry = top + 34 + bi * 26;
            ScreenText.drawFitted(graphics, font, branch.label(), left + 12, ry + 7, 60,
                    ScreenText.brightenForDarkBg(branch.color()), true);
            int cy = ry + NODE_H / 2;
            graphics.fill(left + 74, cy, left + PANEL_W - 14, cy + 1, 0xFF6B5232);
        }

        // A largura de cada coluna depende de quantas colunas há (6 hoje); estreita = só o ícone.
        int cols = 1;
        for (ResearchNodes.Node node : ResearchNodes.all()) cols = Math.max(cols, node.col() + 1);
        int colW = Math.min(64, (PANEL_W - 14 - 74) / cols);
        int nodeW = colW - 2;
        ResearchNodes.Node hovered = null;
        for (ResearchNodes.Node node : ResearchNodes.all()) {
            int nx = left + 74 + node.col() * colW;
            int ny = top + 34 + node.row() * 26;
            boolean done = completed.contains(node.id());
            boolean unlocked = node.isUnlockedBy(completed);
            boolean over = mouseX >= nx && mouseX < nx + nodeW && mouseY >= ny && mouseY < ny + NODE_H;
            if (over) hovered = node;

            int bgTop = done ? 0xFF2F7A38 : (unlocked ? 0xFF2D5B88 : 0xFF3E3833);
            int bgBot = done ? 0xFF1F5326 : (unlocked ? 0xFF1E3E5E : 0xFF2B2623);
            int border = over ? SteampunkUi.BG_FRAME_HIGHLIGHT : (done ? 0xFF7BE082 : (unlocked ? 0xFF7DD3FC : 0xFF665645));
            graphics.fill(nx - 1, ny - 1, nx + nodeW + 1, ny + NODE_H + 1, border);
            graphics.fillGradient(nx, ny, nx + nodeW, ny + NODE_H, bgTop, bgBot);

            ItemStack icon = iconOf(node);
            boolean narrow = nodeW < 50;
            if (!icon.isEmpty()) graphics.renderFakeItem(icon, narrow ? nx + (nodeW - 16) / 2 : nx + 2, ny + 3);
            if (!narrow) {
                ScreenText.drawFitted(graphics, font, node.title(), nx + 20, ny + 7, nodeW - 22,
                        done || unlocked ? 0xFFFDF5E2 : 0xFFB0A393, true);
            }
            if (!node.givesBonus()) {
                // Projeto de receita: cantinho dourado.
                graphics.fill(nx + nodeW - 4, ny, nx + nodeW, ny + 4, 0xFFE0A830);
            }
        }

        // Rodapé com os bônus passivos ativos na fábrica.
        ResearchSavedData.Bonuses b = ResearchSavedData.getClientBonuses();
        Component bonusLine = completed.isEmpty()
                ? Component.translatable("golemmancy.screen.book.footer")
                : Component.translatable("golemmancy.screen.book.bonuses",
                        Math.round(b.stationSpeedBonus() * 100),
                        Math.round(b.fluidSpeedBonus() * 100),
                        Math.round(b.miningSpeedBonus() * 100),
                        b.carryBonus(),
                        Math.round(b.combatDamageBonus() * 100));
        ScreenText.drawFitted(graphics, font, bonusLine, left + 10, top + 199, PANEL_W - 20, 0xFF235C18, false);
        ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.book.tree_tip"),
                left + 10, top + 210, PANEL_W - 20, SteampunkUi.PARCHMENT_MUTED, false);

        if (hovered != null) {
            renderNodeTooltip(graphics, hovered, completed, mouseX, mouseY);
        }
    }

    // ---------------------------------------------------------------- aba Progresso

    private static final int PNODE = 20;
    private static final int PCOL = 36;
    private static final int PROW = 23;
    private static final int PX0 = 74;

    private static int pnx(int left, ProgressMilestones.Milestone m) {
        return left + PX0 + m.col() * PCOL;
    }

    private static int pny(int top, ProgressMilestones.Milestone m) {
        return top + 33 + m.era() * PROW;
    }

    /** Objetivos por era que se marcam sozinhos; o próximo passo pisca em dourado. */
    private void renderProgressTab(GuiGraphics graphics, int left, int top, int mouseX, int mouseY) {
        java.util.Set<String> done = ProgressSavedData.getClientDone();
        SteampunkUi.drawInsetBox(graphics, left + 7, top + 29, PANEL_W - 14, 165);

        for (int era = 0; era < ProgressMilestones.ERAS; era++) {
            int ry = top + 33 + era * PROW;
            ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.progress.era." + (era + 1)),
                    left + 12, ry + 6, 58, 0xFFE6C78A, true);
        }

        // Ligações: dentro da era, uma linha reta; entre eras, desce e segue até o objetivo.
        for (ProgressMilestones.Milestone m : ProgressMilestones.all()) {
            int x = pnx(left, m);
            int y = pny(top, m) + PNODE / 2;
            for (String pid : m.prereqs()) {
                ProgressMilestones.Milestone p = ProgressMilestones.byId(pid);
                if (p == null) continue;
                int color = done.contains(pid) ? 0xFF4FA35A : 0xFF6B5232;
                int px = pnx(left, p);
                int py = pny(top, p);
                if (p.era() == m.era()) {
                    graphics.fill(px + PNODE, y, x, y + 1, color);
                } else {
                    int cx = px + PNODE / 2;
                    graphics.fill(cx, py + PNODE, cx + 1, y, color);
                    if (x > cx) graphics.fill(cx, y, x, y + 1, color);
                    else if (x + PNODE < cx) graphics.fill(x + PNODE, y, cx + 1, y + 1, color);
                }
            }
        }

        boolean blink = (System.currentTimeMillis() / 500L) % 2L == 0L;
        ProgressMilestones.Milestone hovered = null;
        ProgressMilestones.Milestone next = null;
        for (ProgressMilestones.Milestone m : ProgressMilestones.all()) {
            int x = pnx(left, m);
            int y = pny(top, m);
            boolean isDone = done.contains(m.id());
            boolean available = !isDone && m.isAvailable(done);
            if (available && next == null) next = m;
            boolean over = mouseX >= x && mouseX < x + PNODE && mouseY >= y && mouseY < y + PNODE;
            if (over) hovered = m;
            int border = over ? SteampunkUi.BG_FRAME_HIGHLIGHT
                    : isDone ? 0xFF7BE082 : available ? (blink ? 0xFFFFD25A : 0xFFB8862F) : 0xFF4A4038;
            graphics.fill(x - 1, y - 1, x + PNODE + 1, y + PNODE + 1, border);
            graphics.fillGradient(x, y, x + PNODE, y + PNODE,
                    isDone ? 0xFF2F7A38 : available ? 0xFF5A4520 : 0xFF2B2623,
                    isDone ? 0xFF1F5326 : available ? 0xFF3A2C14 : 0xFF221E1B);
            graphics.renderFakeItem(m.iconStack(), x + 2, y + 2);
            if (!isDone && !available) {
                graphics.pose().pushPose();
                graphics.pose().translate(0, 0, 200);
                graphics.fill(x, y, x + PNODE, y + PNODE, 0xA0201A17);
                graphics.pose().popPose();
            }
            if (!isDone && isResearchLocked(m)) drawPadlock(graphics, x + PNODE - 7, y - 2);
        }

        String nextResearch = next == null ? null : lockedResearch(next);
        Component footer = next == null
                ? Component.translatable("golemmancy.screen.book.progress_all_done")
                : nextResearch != null
                ? Component.translatable("golemmancy.screen.book.progress_next_locked", next.title(), researchName(nextResearch))
                : Component.translatable("golemmancy.screen.book.progress_next", next.title(), next.hint());
        ScreenText.drawFitted(graphics, font, footer, left + 10, top + 199, PANEL_W - 20, 0xFF7A4A10, false);
        ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.book.progress_tip"),
                left + 10, top + 210, PANEL_W - 20, SteampunkUi.PARCHMENT_MUTED, false);

        if (hovered != null) {
            boolean isDone = done.contains(hovered.id());
            boolean available = hovered.isAvailable(done);
            List<Component> tip = new ArrayList<>();
            tip.add(hovered.title().copy().withStyle(isDone ? ChatFormatting.GREEN
                    : available ? ChatFormatting.GOLD : ChatFormatting.GRAY));
            tip.add(hovered.hint().copy().withStyle(ChatFormatting.GRAY));
            String research = isDone ? null : lockedResearch(hovered);
            if (research != null) {
                tip.add(Component.translatable("golemmancy.screen.book.needs_research", researchName(research))
                        .withStyle(ChatFormatting.LIGHT_PURPLE));
            }
            if (isDone) {
                tip.add(Component.translatable("golemmancy.screen.book.progress_done").withStyle(ChatFormatting.DARK_GREEN));
            } else if (!available) {
                StringBuilder pre = new StringBuilder();
                for (String p : hovered.prereqs()) {
                    ProgressMilestones.Milestone pm = ProgressMilestones.byId(p);
                    if (pm == null || done.contains(p)) continue;
                    if (!pre.isEmpty()) pre.append(", ");
                    pre.append(pm.title().getString());
                }
                tip.add(Component.translatable("golemmancy.screen.book.prereq", pre.toString()).withStyle(ChatFormatting.RED));
            }
            graphics.renderComponentTooltip(font, tip, mouseX, mouseY);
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
        if (hovered.juiceMb() > 0) {
            tip.add(Component.literal("• ").append(Component.translatable("golemmancy.screen.research.juice_short",
                    hovered.juiceMb())).withStyle(ChatFormatting.GOLD));
        }
        List<Component> unlocks = unlocksOf(hovered.id());
        if (!unlocks.isEmpty()) {
            MutableComponent line = Component.translatable("golemmancy.screen.book.unlocks").withStyle(ChatFormatting.LIGHT_PURPLE);
            for (int i = 0; i < unlocks.size(); i++) {
                line.append(i == 0 ? Component.literal(" ") : Component.literal(", ")).append(unlocks.get(i));
            }
            tip.add(line);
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

    // ---------------------------------------------------------------- travas de pesquisa

    /** Pesquisa que ainda falta para este objetivo (ou {@code null}). */
    @Nullable
    private static String lockedResearch(ProgressMilestones.Milestone m) {
        String research = ResearchLocks.forTrigger(m.trigger());
        return research == null || ResearchSavedData.getClientCompleted().contains(research) ? null : research;
    }

    private static boolean isResearchLocked(ProgressMilestones.Milestone m) {
        return lockedResearch(m) != null;
    }

    private static Component researchName(String id) {
        ResearchNodes.Node node = ResearchNodes.byId(id);
        return node != null ? node.title() : Component.literal(id);
    }

    /** Nomes do que a pesquisa libera (estruturas, golems e receitas da Mesa Avançada). */
    private static List<Component> unlocksOf(String research) {
        List<Component> out = new ArrayList<>();
        for (var holder : com.golemmancy.structure.table.AdvancedCraftingRecipes.all(net.minecraft.client.Minecraft.getInstance().level)) {
            var r = holder.value();
            if (r.research().equals(research)) {
                out.add(Component.literal(r.result().getCount() + "× ").append(r.result().getHoverName()));
            }
        }
        ResearchLocks.golems().forEach((id, r) -> {
            if (r.equals(research)) out.add(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                    .get(ResourceLocation.parse(id)).getDescription());
        });
        ResearchLocks.features().forEach((f, r) -> {
            if (r.equals(research)) out.add(Component.translatable("golemmancy.research.feature." + f));
        });
        ResearchLocks.structures().forEach((id, r) -> {
            if (r.equals(research)) out.add(net.minecraft.core.registries.BuiltInRegistries.BLOCK
                    .get(ResourceLocation.parse(id)).getName());
        });
        return out;
    }

    /** Cadeado de 7×8 pixels em latão. */
    public static void drawPadlock(GuiGraphics graphics, int x, int y) {
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 300);
        graphics.fill(x + 1, y, x + 6, y + 1, 0xFF3A2A12);
        graphics.fill(x + 1, y, x + 2, y + 4, 0xFF3A2A12);
        graphics.fill(x + 5, y, x + 6, y + 4, 0xFF3A2A12);
        graphics.fill(x + 2, y + 1, x + 5, y + 2, 0xFFE8C060);
        graphics.fill(x, y + 3, x + 7, y + 8, 0xFF3A2A12);
        graphics.fill(x + 1, y + 4, x + 6, y + 7, 0xFFE0A830);
        graphics.fill(x + 3, y + 5, x + 4, y + 7, 0xFF3A2A12);
        graphics.pose().popPose();
    }

    /** Ícones dos nós, montados uma vez por tela aberta (nada de procurar receitas a cada quadro). */
    @Nullable
    private java.util.Map<String, ItemStack> nodeIcons;

    /** Ícone do nó: o resultado da primeira receita que ele libera, ou a primeira amostra. */
    private ItemStack iconOf(ResearchNodes.Node node) {
        if (nodeIcons == null) {
            nodeIcons = new java.util.HashMap<>();
            var recipes = com.golemmancy.structure.table.AdvancedCraftingRecipes.all(net.minecraft.client.Minecraft.getInstance().level);
            for (ResearchNodes.Node n : ResearchNodes.all()) {
                ItemStack icon = n.samples().isEmpty() ? ItemStack.EMPTY : n.samples().getFirst().asStack();
                if (!n.givesBonus()) {
                    for (var holder : recipes) {
                        if (holder.value().research().equals(n.id())) {
                            icon = holder.value().result();
                            break;
                        }
                    }
                }
                nodeIcons.put(n.id(), icon);
            }
        }
        return nodeIcons.getOrDefault(node.id(), ItemStack.EMPTY);
    }
}
