package com.golemmancy.client.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import com.golemmancy.research.CircuitPuzzle;
import com.golemmancy.research.ResearchBenchBlockEntity;
import com.golemmancy.research.ResearchBenchMenu;
import com.golemmancy.research.ResearchNodes;
import com.golemmancy.research.ResearchSavedData;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * Tela da Bancada de Pesquisa: à esquerda o grafo de projetos (uma linha por ramo, uma coluna por passo);
 * clicar num nó põe ou tira da fila. À direita a fila (até 5), as amostras que os golems já trouxeram para o
 * 1º da fila, o suco e a barra, que só anda com um golem pesquisando. O minigame abre por cima.
 */
public class ResearchBenchScreen extends AbstractContainerScreen<ResearchBenchMenu> {
    private static final int CELL = 20;
    private static final int GX = 14;
    private static final int GY = 22;
    private static final int COLS = 6;
    private static final int RX = 146;
    private static final int RW = 146;
    private static final int SAMPLE_W = 36;

    private SteampunkButton solveButton;

    public ResearchBenchScreen(ResearchBenchMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 300;
        this.imageHeight = 190;
    }

    @Override
    protected void init() {
        super.init();
        solveButton = addRenderableWidget(SteampunkButton.emerald(leftPos + RX, topPos + 168, RW, 16,
                Component.translatable("golemmancy.screen.research.puzzle.button"), b -> puzzleOpen = true));
        solveButton.visible = false;
    }

    private void press(int id) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    private int state() {
        return menu.getData(ResearchBenchBlockEntity.DATA_STATE);
    }

    @Nullable
    private ResearchNodes.Node head() {
        return ResearchNodes.byIndex(menu.getData(ResearchBenchBlockEntity.DATA_NODE));
    }

    /** Posição do projeto na fila (0 = sendo pesquisado), ou -1. */
    private int queuePos(ResearchNodes.Node node) {
        int idx = ResearchNodes.indexOf(node.id()) + 1;
        for (int i = 0; i < ResearchBenchBlockEntity.QUEUE_MAX; i++) {
            if (menu.getData(ResearchBenchBlockEntity.DATA_QUEUE0 + i) == idx) return i;
        }
        return -1;
    }

    private int rowOf(ResearchNodes.Node node) {
        return ResearchNodes.branches().indexOf(node.branch());
    }

    @Nullable
    private ResearchNodes.Node nodeAt(double mouseX, double mouseY) {
        for (ResearchNodes.Node n : ResearchNodes.all()) {
            int row = rowOf(n);
            if (row < 0 || n.col() < 0 || n.col() >= COLS) continue;
            int x = leftPos + GX + n.col() * CELL;
            int y = topPos + GY + row * CELL;
            if (mouseX >= x && mouseX < x + CELL - 2 && mouseY >= y && mouseY < y + CELL - 2) return n;
        }
        return null;
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        int state = state();
        if (solveButton != null) solveButton.visible = state == ResearchBenchBlockEntity.STATE_PUZZLE && !puzzleOpen;
        if (puzzleOpen && state != ResearchBenchBlockEntity.STATE_PUZZLE) puzzleOpen = false;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (puzzleOpen) return clickPuzzle(mouseX, mouseY);
        ResearchNodes.Node node = nodeAt(mouseX, mouseY);
        if (node != null && button == 0) {
            press(ResearchBenchMenu.BUTTON_QUEUE_BASE + ResearchNodes.indexOf(node.id()));
            return true;
        }
        int q = queueEntryAt(mouseX, mouseY);
        if (q >= 0 && button == 0) {
            int idx = menu.getData(ResearchBenchBlockEntity.DATA_QUEUE0 + q) - 1;
            if (idx >= 0) press(ResearchBenchMenu.BUTTON_QUEUE_BASE + idx);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private int queueEntryAt(double mouseX, double mouseY) {
        int x = leftPos + RX;
        for (int i = 0; i < ResearchBenchBlockEntity.QUEUE_MAX; i++) {
            int y = topPos + 33 + i * 12;
            if (mouseX >= x && mouseX < x + RW && mouseY >= y - 1 && mouseY < y + 10) return i;
        }
        return -1;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        if (puzzleOpen) {
            renderPuzzle(graphics, mouseX, mouseY);
            return;
        }
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        SteampunkUi.drawPanel(graphics, x, y, imageWidth, imageHeight, 14);
        Set<String> completed = ResearchSavedData.getClientCompleted();
        ResearchNodes.Node head = head();

        // Grafo: faixa da cor do ramo à esquerda, trilho entre passos do mesmo ramo, e os nós.
        List<ResearchNodes.Branch> branches = ResearchNodes.branches();
        for (int row = 0; row < branches.size(); row++) {
            int ry = y + GY + row * CELL;
            graphics.fill(x + GX - 6, ry, x + GX - 3, ry + CELL - 2, 0xFF000000 | branches.get(row).color());
        }
        for (ResearchNodes.Node n : ResearchNodes.all()) {
            int row = rowOf(n);
            for (String pre : n.prereqs()) {
                ResearchNodes.Node p = ResearchNodes.byId(pre);
                if (p == null || rowOf(p) != row || p.col() >= n.col()) continue;
                int ly = y + GY + row * CELL + CELL / 2 - 1;
                int x0 = x + GX + p.col() * CELL + CELL - 2;
                int x1 = x + GX + n.col() * CELL;
                graphics.fill(x0, ly, x1, ly + 1, completed.contains(pre) ? 0xFF7BE082 : 0xFF6A5A44);
            }
        }
        for (ResearchNodes.Node n : ResearchNodes.all()) {
            int row = rowOf(n);
            if (row < 0 || n.col() < 0 || n.col() >= COLS) continue;
            int nx = x + GX + n.col() * CELL;
            int ny = y + GY + row * CELL;
            boolean done = completed.contains(n.id());
            int q = queuePos(n);
            boolean open = n.isUnlockedBy(completed);
            int border = q == 0 ? 0xFF5EE6F2 : q > 0 ? 0xFFE8B44C : done ? 0xFF7BE082 : 0xFF000000 | n.branch().color();
            int fill = done ? 0xFF24402A : q >= 0 ? 0xFF4A3B1C : open ? 0xFF2B2723 : 0xFF151311;
            graphics.fill(nx, ny, nx + CELL - 2, ny + CELL - 2, border);
            graphics.fill(nx + 1, ny + 1, nx + CELL - 3, ny + CELL - 3, fill);
            ItemStack icon = iconOf(n);
            if (!icon.isEmpty()) graphics.renderFakeItem(icon, nx + 1, ny + 1);
            if (!open && !done) {
                graphics.pose().pushPose();
                graphics.pose().translate(0, 0, 200);
                graphics.fill(nx + 1, ny + 1, nx + CELL - 3, ny + CELL - 3, 0x99000000);
                graphics.pose().popPose();
            }
            if (q >= 0) {
                graphics.pose().pushPose();
                graphics.pose().translate(0, 0, 210);
                graphics.drawString(font, String.valueOf(q + 1), nx + CELL - 8, ny + CELL - 10, 0xFFFFE08A, true);
                graphics.pose().popPose();
            }
            if (n.minigame() && !done) {
                graphics.pose().pushPose();
                graphics.pose().translate(0, 0, 210);
                graphics.fill(nx + 1, ny + 1, nx + 4, ny + 4, 0xFF5EE6F2);
                graphics.pose().popPose();
            }
        }

        // Amostras do 1º da fila: ícone e quanto já chegou.
        if (head != null) {
            List<ResearchNodes.Sample> samples = head.samples();
            for (int i = 0; i < samples.size() && i < ResearchBenchBlockEntity.MAX_SAMPLES; i++) {
                int sx = x + RX + i * SAMPLE_W + (SAMPLE_W - 18) / 2;
                SteampunkUi.drawSlot(graphics, sx, y + 105);
                graphics.renderFakeItem(samples.get(i).asStack(), sx + 1, y + 106);
            }
            if (head.juiceMb() > 0) {
                int juice = menu.getData(ResearchBenchBlockEntity.DATA_JUICE);
                SteampunkUi.drawHorizontalBar(graphics, x + RX, y + 146, RW, 6,
                        Math.min(1.0F, (float) juice / head.juiceMb()), 0xFFF2A65A, 0xFFB0602A);
            }
        }
        int progress = menu.getData(ResearchBenchBlockEntity.DATA_PROGRESS);
        int total = Math.max(1, menu.getData(ResearchBenchBlockEntity.DATA_TOTAL));
        SteampunkUi.drawHorizontalBar(graphics, x + RX, y + 157, RW, 8,
                head == null ? 0F : (float) progress / total, 0xFF6BB8FF, 0xFF2860A8);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        int state = state();
        ScreenText.drawHeader(graphics, font, title, stateLabel(state), ScreenText.brightenForDarkBg(stateColor(state)),
                imageWidth, titleLabelX, titleLabelY);
        ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.research.graph_hint"),
                GX - 6, GY + 6 * CELL + 6, RX - GX - 2, SteampunkUi.TEXT_MUTED, false);
        ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.research.graph_hint2"),
                GX - 6, GY + 6 * CELL + 17, RX - GX - 2, SteampunkUi.TEXT_MUTED, false);

        ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.research.queue",
                countQueue(), ResearchBenchBlockEntity.QUEUE_MAX), RX, GY, RW, SteampunkUi.TEXT_TITLE, false);
        for (int i = 0; i < ResearchBenchBlockEntity.QUEUE_MAX; i++) {
            ResearchNodes.Node n = ResearchNodes.byIndex(menu.getData(ResearchBenchBlockEntity.DATA_QUEUE0 + i) - 1);
            int ey = 33 + i * 12;
            if (menu.getData(ResearchBenchBlockEntity.DATA_QUEUE0 + i) == 0 || n == null) {
                graphics.drawString(font, (i + 1) + ". —", RX, ey, 0xFF6A5A44, false);
                continue;
            }
            Component line = Component.literal((i + 1) + ". ").append(n.title());
            ScreenText.drawFitted(graphics, font, line, RX, ey, RW, i == 0 ? SteampunkUi.TEXT_ACCENT : SteampunkUi.TEXT_PRIMARY, false);
        }

        ResearchNodes.Node head = head();
        if (head != null) {
            ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.research.samples"),
                    RX, 95, RW, SteampunkUi.TEXT_MUTED, false);
            List<ResearchNodes.Sample> samples = head.samples();
            for (int i = 0; i < samples.size() && i < ResearchBenchBlockEntity.MAX_SAMPLES; i++) {
                int got = menu.getData(ResearchBenchBlockEntity.DATA_DELIVERED0 + i);
                int need = samples.get(i).count();
                String text = Math.min(got, need) + "/" + need;
                int cx = RX + i * SAMPLE_W + SAMPLE_W / 2;
                ScreenText.drawCenteredFitted(graphics, font, Component.literal(text), cx, 126, SAMPLE_W,
                        got >= need ? SteampunkUi.TEXT_OK : SteampunkUi.TEXT_PRIMARY, false);
            }
            if (head.juiceMb() > 0) {
                ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.research.juice",
                        menu.getData(ResearchBenchBlockEntity.DATA_JUICE), head.juiceMb()), RX, 137, RW, 0xFFF2C08A, false);
            }
        }
        if (state != ResearchBenchBlockEntity.STATE_PUZZLE) {
            ScreenText.drawFitted(graphics, font, stateHint(state), RX, 172, RW, stateColor(state), false);
        }
    }

    private int countQueue() {
        int n = 0;
        for (int i = 0; i < ResearchBenchBlockEntity.QUEUE_MAX; i++) {
            if (menu.getData(ResearchBenchBlockEntity.DATA_QUEUE0 + i) != 0) n++;
        }
        return n;
    }

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        ResearchNodes.Node node = nodeAt(mouseX, mouseY);
        if (node != null) {
            graphics.renderComponentTooltip(font, nodeTooltip(node), mouseX, mouseY);
            return;
        }
        for (int row = 0; row < ResearchNodes.branches().size(); row++) {
            int ry = topPos + GY + row * CELL;
            if (mouseX >= leftPos + GX - 7 && mouseX < leftPos + GX - 2 && mouseY >= ry && mouseY < ry + CELL - 2) {
                graphics.renderTooltip(font, ResearchNodes.branches().get(row).label(), mouseX, mouseY);
                return;
            }
        }
        ResearchNodes.Node head = head();
        if (head != null) {
            List<ResearchNodes.Sample> samples = head.samples();
            for (int i = 0; i < samples.size() && i < ResearchBenchBlockEntity.MAX_SAMPLES; i++) {
                int sx = leftPos + RX + i * SAMPLE_W + (SAMPLE_W - 18) / 2;
                if (mouseX >= sx && mouseX < sx + 18 && mouseY >= topPos + 105 && mouseY < topPos + 123) {
                    graphics.renderComponentTooltip(font, List.of(
                            Component.literal(samples.get(i).count() + "× ").append(samples.get(i).asStack().getHoverName()),
                            Component.translatable("golemmancy.screen.research.samples.tip").withStyle(ChatFormatting.GRAY)),
                            mouseX, mouseY);
                    return;
                }
            }
        }
        super.renderTooltip(graphics, mouseX, mouseY);
    }

    private List<Component> nodeTooltip(ResearchNodes.Node node) {
        Set<String> completed = ResearchSavedData.getClientCompleted();
        List<Component> lines = new ArrayList<>();
        lines.add(node.title().copy().withStyle(ChatFormatting.GOLD));
        lines.add(node.branch().label().copy().withStyle(ChatFormatting.GRAY));
        lines.add(node.desc().copy().withStyle(ChatFormatting.WHITE));
        if (!node.prereqs().isEmpty()) {
            net.minecraft.network.chat.MutableComponent pre = Component.translatable("golemmancy.screen.research.needs").copy();
            boolean first = true;
            for (String id : node.prereqs()) {
                ResearchNodes.Node p = ResearchNodes.byId(id);
                if (p == null) continue;
                pre.append(first ? " " : ", ").append(p.title().copy().withStyle(completed.contains(id) ? ChatFormatting.GREEN : ChatFormatting.RED));
                first = false;
            }
            lines.add(pre);
        }
        for (ResearchNodes.Sample s : node.samples()) {
            lines.add(Component.literal(" " + s.count() + "× ").append(s.asStack().getHoverName()).withStyle(ChatFormatting.DARK_AQUA));
        }
        if (node.juiceMb() > 0) {
            lines.add(Component.translatable("golemmancy.screen.research.juice_short", node.juiceMb()).withStyle(ChatFormatting.GOLD));
        }
        if (node.minigame() && !completed.contains(node.id())) {
            lines.add(Component.translatable("golemmancy.screen.research.minigame_tip").withStyle(ChatFormatting.AQUA));
        }
        String key = completed.contains(node.id()) ? "golemmancy.screen.research.node.done"
                : queuePos(node) >= 0 ? "golemmancy.screen.research.node.remove" : "golemmancy.screen.research.node.add";
        lines.add(Component.translatable(key).withStyle(ChatFormatting.YELLOW));
        return lines;
    }

    private static Component stateLabel(int state) {
        return switch (state) {
            case ResearchBenchBlockEntity.STATE_LOCKED -> Component.translatable("golemmancy.screen.research.state.locked");
            case ResearchBenchBlockEntity.STATE_DONE -> Component.translatable("golemmancy.screen.research.state.done");
            case ResearchBenchBlockEntity.STATE_NEED_SAMPLES -> Component.translatable("golemmancy.screen.research.state.samples");
            case ResearchBenchBlockEntity.STATE_READY -> Component.translatable("golemmancy.screen.research.state.ready");
            case ResearchBenchBlockEntity.STATE_GOLEM_WORKING -> Component.translatable("golemmancy.screen.research.state.golem");
            case ResearchBenchBlockEntity.STATE_PUZZLE -> Component.translatable("golemmancy.screen.research.state.puzzle");
            default -> Component.translatable("golemmancy.screen.research.state.select");
        };
    }

    private static Component stateHint(int state) {
        return switch (state) {
            case ResearchBenchBlockEntity.STATE_LOCKED -> Component.translatable("golemmancy.screen.research.hint.locked");
            case ResearchBenchBlockEntity.STATE_NEED_SAMPLES -> Component.translatable("golemmancy.screen.research.hint.samples");
            case ResearchBenchBlockEntity.STATE_READY -> Component.translatable("golemmancy.screen.research.hint.ready");
            case ResearchBenchBlockEntity.STATE_GOLEM_WORKING -> Component.translatable("golemmancy.screen.research.hint.golem");
            default -> Component.translatable("golemmancy.screen.research.hint.select");
        };
    }

    private static int stateColor(int state) {
        return switch (state) {
            case ResearchBenchBlockEntity.STATE_LOCKED -> SteampunkUi.TEXT_ERR;
            case ResearchBenchBlockEntity.STATE_DONE, ResearchBenchBlockEntity.STATE_GOLEM_WORKING -> SteampunkUi.TEXT_OK;
            case ResearchBenchBlockEntity.STATE_NEED_SAMPLES, ResearchBenchBlockEntity.STATE_READY -> SteampunkUi.TEXT_WARN;
            default -> SteampunkUi.TEXT_INFO;
        };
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

    // ---- minigame (D102): painel de canos por cima da tela

    private static final int TILE = 20;
    private static final int PUZZLE_PAD = 10;
    private static final int PUZZLE_PANEL_W = 150;
    private boolean puzzleOpen;

    private int puzzleSize() {
        return CircuitPuzzle.SIZE * TILE;
    }

    private int puzzleX() {
        return leftPos + (imageWidth - puzzleSize()) / 2;
    }

    private int puzzleY() {
        return topPos + 40;
    }

    @Nullable
    private CircuitPuzzle clientPuzzle() {
        int meta = menu.getData(ResearchBenchBlockEntity.DATA_PUZZLE_META);
        if ((meta & 1) == 0) return null;
        int[] rows = new int[CircuitPuzzle.SIZE];
        for (int i = 0; i < rows.length; i++) rows[i] = menu.getData(ResearchBenchBlockEntity.DATA_PUZZLE_ROW0 + i);
        return CircuitPuzzle.unpack(rows, meta);
    }

    private void renderPuzzle(GuiGraphics graphics, int mouseX, int mouseY) {
        CircuitPuzzle puzzle = clientPuzzle();
        if (puzzle == null) {
            puzzleOpen = false;
            return;
        }
        int size = puzzleSize();
        int px = puzzleX();
        int py = puzzleY();
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 400);
        int panelX = leftPos + (imageWidth - PUZZLE_PANEL_W) / 2;
        SteampunkUi.drawPanel(graphics, panelX, py - PUZZLE_PAD - 12, PUZZLE_PANEL_W, size + PUZZLE_PAD * 2 + 24, 10);
        ScreenText.drawCenteredFitted(graphics, font, Component.translatable("golemmancy.screen.research.puzzle.title"),
                px + size / 2, py - PUZZLE_PAD - 6, PUZZLE_PANEL_W - 12, SteampunkUi.TEXT_INFO, false);
        List<Integer> lit = puzzle.connectedCells();
        int n = CircuitPuzzle.SIZE;
        for (int cell = 0; cell < n * n; cell++) {
            int tx = px + (cell % n) * TILE;
            int ty = py + (cell / n) * TILE;
            boolean hover = mouseX >= tx && mouseX < tx + TILE && mouseY >= ty && mouseY < ty + TILE;
            graphics.fill(tx, ty, tx + TILE, ty + TILE, 0xFF1E1B18);
            graphics.fill(tx + 1, ty + 1, tx + TILE - 1, ty + TILE - 1, hover ? 0xFF3A342D : 0xFF2B2723);
            int open = CircuitPuzzle.openings(puzzle.type(cell), puzzle.rot(cell));
            int color = lit.contains(cell) ? 0xFF5EE6F2 : 0xFFC9A35A;
            int c = TILE / 2;
            int w = 3;
            graphics.fill(tx + c - w, ty + c - w, tx + c + w, ty + c + w, color);
            if ((open & 1) != 0) graphics.fill(tx + c - w + 1, ty, tx + c + w - 1, ty + c, color);
            if ((open & 2) != 0) graphics.fill(tx + c, ty + c - w + 1, tx + TILE, ty + c + w - 1, color);
            if ((open & 4) != 0) graphics.fill(tx + c - w + 1, ty + c, tx + c + w - 1, ty + TILE, color);
            if ((open & 8) != 0) graphics.fill(tx, ty + c - w + 1, tx + c, ty + c + w - 1, color);
        }
        int ey = py + puzzle.entryRow() * TILE + TILE / 2;
        graphics.fill(px - PUZZLE_PAD + 2, ey - 2, px, ey + 2, 0xFF5EE6F2);
        int xy = py + puzzle.exitRow() * TILE + TILE / 2;
        graphics.fill(px + size, xy - 2, px + size + PUZZLE_PAD - 2, xy + 2, 0xFFE8C25A);
        ScreenText.drawCenteredFitted(graphics, font, Component.translatable("golemmancy.screen.research.puzzle.hint"),
                px + size / 2, py + size + 4, PUZZLE_PANEL_W - 12, SteampunkUi.TEXT_MUTED, false);
        graphics.pose().popPose();
    }

    private boolean clickPuzzle(double mouseX, double mouseY) {
        int n = CircuitPuzzle.SIZE;
        int px = puzzleX();
        int py = puzzleY();
        int size = puzzleSize();
        if (mouseX >= px && mouseX < px + size && mouseY >= py && mouseY < py + size) {
            int cell = (int) ((mouseX - px) / TILE) + (int) ((mouseY - py) / TILE) * n;
            press(ResearchBenchMenu.BUTTON_PUZZLE_BASE + cell);
            return true;
        }
        int panelX = leftPos + (imageWidth - PUZZLE_PANEL_W) / 2;
        boolean inside = mouseX >= panelX && mouseX < panelX + PUZZLE_PANEL_W
                && mouseY >= py - PUZZLE_PAD - 12 && mouseY < py + size + PUZZLE_PAD + 12;
        if (!inside) puzzleOpen = false;
        return true;
    }
}
