package com.golemmancy.client.screen;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import com.golemmancy.research.ResearchBenchBlockEntity;
import com.golemmancy.research.ResearchBenchMenu;
import com.golemmancy.research.ResearchNodes;
import com.golemmancy.research.ResearchSavedData;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Tela da Bancada de Pesquisa em tema Steampunk com menu suspenso listando todos os 24 projetos. */
public class ResearchBenchScreen extends AbstractContainerScreen<ResearchBenchMenu> {
    private SteampunkButton projectSelectBtn;
    private SteampunkButton researchButton;
    @Nullable private SteampunkDropdown dropdown;

    public ResearchBenchScreen(ResearchBenchMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 182;
        this.imageHeight = ResearchBenchMenu.INVENTORY_Y + 86;
        this.inventoryLabelY = ResearchBenchMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        dropdown = null;
        projectSelectBtn = addRenderableWidget(SteampunkButton.brass(leftPos + 8, topPos + 19, imageWidth - 16, 16,
                currentNodeLabel(), b -> toggleDropdown()));
        researchButton = addRenderableWidget(SteampunkButton.emerald(leftPos + 96, topPos + 57, 78, 18,
                Component.translatable("golemmancy.screen.research.button"),
                b -> {
                    dropdown = null;
                    if (menu.getData(ResearchBenchBlockEntity.DATA_STATE) == ResearchBenchBlockEntity.STATE_PUZZLE) {
                        puzzleOpen = true;
                    } else {
                        press(ResearchBenchMenu.BUTTON_RESEARCH);
                    }
                }));
    }

    // ---- minigame (D102): painel de canos por cima da tela

    private static final int TILE = 20;
    private static final int PUZZLE_PAD = 10;
    /** Largura do painel do minigame (cabe o título e a dica sem cortar). */
    private static final int PUZZLE_PANEL_W = 150;
    private boolean puzzleOpen;

    private int puzzleSize() {
        return com.golemmancy.research.CircuitPuzzle.SIZE * TILE;
    }

    private int puzzleX() {
        return leftPos + (imageWidth - puzzleSize()) / 2;
    }

    private int puzzleY() {
        return topPos + 22;
    }

    @Nullable
    private com.golemmancy.research.CircuitPuzzle clientPuzzle() {
        int meta = menu.getData(ResearchBenchBlockEntity.DATA_PUZZLE_META);
        if ((meta & 1) == 0) return null;
        int[] rows = new int[com.golemmancy.research.CircuitPuzzle.SIZE];
        for (int i = 0; i < rows.length; i++) rows[i] = menu.getData(ResearchBenchBlockEntity.DATA_PUZZLE_ROW0 + i);
        return com.golemmancy.research.CircuitPuzzle.unpack(rows, meta);
    }

    private void renderPuzzle(GuiGraphics graphics, int mouseX, int mouseY) {
        var puzzle = clientPuzzle();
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
        java.util.List<Integer> lit = puzzle.connectedCells();
        int n = com.golemmancy.research.CircuitPuzzle.SIZE;
        for (int cell = 0; cell < n * n; cell++) {
            int tx = px + (cell % n) * TILE;
            int ty = py + (cell / n) * TILE;
            boolean hover = mouseX >= tx && mouseX < tx + TILE && mouseY >= ty && mouseY < ty + TILE;
            graphics.fill(tx, ty, tx + TILE, ty + TILE, 0xFF1E1B18);
            graphics.fill(tx + 1, ty + 1, tx + TILE - 1, ty + TILE - 1, hover ? 0xFF3A342D : 0xFF2B2723);
            int open = com.golemmancy.research.CircuitPuzzle.openings(puzzle.type(cell), puzzle.rot(cell));
            int color = lit.contains(cell) ? 0xFF5EE6F2 : 0xFFC9A35A;
            int c = TILE / 2;
            int w = 3;
            graphics.fill(tx + c - w, ty + c - w, tx + c + w, ty + c + w, color);
            if ((open & 1) != 0) graphics.fill(tx + c - w + 1, ty, tx + c + w - 1, ty + c, color);
            if ((open & 2) != 0) graphics.fill(tx + c, ty + c - w + 1, tx + TILE, ty + c + w - 1, color);
            if ((open & 4) != 0) graphics.fill(tx + c - w + 1, ty + c, tx + c + w - 1, ty + TILE, color);
            if ((open & 8) != 0) graphics.fill(tx, ty + c - w + 1, tx + c, ty + c + w - 1, color);
        }
        // Entrada (esquerda, ciano) e saída (direita, latão).
        int ey = py + puzzle.entryRow() * TILE + TILE / 2;
        graphics.fill(px - PUZZLE_PAD + 2, ey - 2, px, ey + 2, 0xFF5EE6F2);
        int xy = py + puzzle.exitRow() * TILE + TILE / 2;
        graphics.fill(px + size, xy - 2, px + size + PUZZLE_PAD - 2, xy + 2, 0xFFE8C25A);
        ScreenText.drawCenteredFitted(graphics, font, Component.translatable("golemmancy.screen.research.puzzle.hint"),
                px + size / 2, py + size + 4, PUZZLE_PANEL_W - 12, SteampunkUi.TEXT_MUTED, false);
        graphics.pose().popPose();
    }

    private boolean clickPuzzle(double mouseX, double mouseY) {
        int n = com.golemmancy.research.CircuitPuzzle.SIZE;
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

    private void press(int id) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }

    private Component currentNodeLabel() {
        ResearchNodes.Node node = ResearchNodes.byIndex(menu.getData(ResearchBenchBlockEntity.DATA_NODE));
        Component lbl = node != null ? node.title() : Component.literal("?");
        return SteampunkDropdown.selectLabel(lbl, dropdown != null);
    }

    private void toggleDropdown() {
        if (dropdown != null) {
            dropdown = null;
            return;
        }
        List<ResearchNodes.Node> all = ResearchNodes.all();
        Set<String> completed = ResearchSavedData.getClientCompleted();
        int cur = Math.clamp(menu.getData(ResearchBenchBlockEntity.DATA_NODE), 0, Math.max(0, all.size() - 1));
        List<SteampunkDropdown.Option> opts = new ArrayList<>(all.size());
        for (ResearchNodes.Node n : all) {
            boolean done = completed.contains(n.id());
            boolean unlocked = n.isUnlockedBy(completed);
            String prefix = done ? "✓ " : (unlocked ? "• " : "× ");
            Component label = Component.literal(prefix).append(n.title());
            Component desc = Component.empty().append(n.branch().label()).append(" — ").append(n.desc());
            opts.add(new SteampunkDropdown.Option(label, desc));
        }
        dropdown = new SteampunkDropdown(leftPos + 8, topPos + 19, 16, imageWidth - 16,
                width, height, opts, cur, target -> {
                    dropdown = null;
                    press(ResearchBenchMenu.BUTTON_SELECT_BASE + target);
                });
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (puzzleOpen) return clickPuzzle(mouseX, mouseY);
        if (dropdown != null) {
            if (dropdown.mouseClicked(mouseX, mouseY, button)) return true;
            dropdown = null;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (dropdown != null && dropdown.mouseScrolled(mouseX, mouseY, scrollY)) return true;
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (projectSelectBtn != null) {
            projectSelectBtn.setSelected(dropdown != null);
            projectSelectBtn.setMessage(currentNodeLabel());
        }
        if (researchButton != null) {
            int state = menu.getData(ResearchBenchBlockEntity.DATA_STATE);
            researchButton.active = state == ResearchBenchBlockEntity.STATE_READY
                    || state == ResearchBenchBlockEntity.STATE_GOLEM_WORKING
                    || state == ResearchBenchBlockEntity.STATE_PUZZLE;
            researchButton.setMessage(Component.translatable(state == ResearchBenchBlockEntity.STATE_PUZZLE
                    ? "golemmancy.screen.research.puzzle.button" : "golemmancy.screen.research.button"));
            // Pesquisa feita ou projeto trocado: fecha o painel.
            if (puzzleOpen && state != ResearchBenchBlockEntity.STATE_PUZZLE) puzzleOpen = false;
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        if (puzzleOpen) {
            renderPuzzle(graphics, mouseX, mouseY);
            return;
        }
        if (dropdown != null) {
            dropdown.render(graphics, font, mouseX, mouseY);
            return;
        }
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        SteampunkUi.drawPanel(graphics, x, y, imageWidth, imageHeight, 14);

        for (var slot : menu.slots) {
            SteampunkUi.drawSlot(graphics, x + slot.x - 1, y + slot.y - 1);
        }

        ResearchNodes.Node node = ResearchNodes.byIndex(menu.getData(ResearchBenchBlockEntity.DATA_NODE));
        if (node != null) {
            List<ResearchNodes.Sample> samples = node.samples();
            for (int i = 0; i < samples.size() && i < ResearchBenchBlockEntity.SAMPLE_SLOTS; i++) {
                ItemStack stack = samples.get(i).asStack();
                int sx = x + ResearchBenchMenu.SAMPLE_X + i * ResearchBenchMenu.SAMPLE_SPACING;
                int sy = y + ResearchBenchMenu.SAMPLE_Y - 19;
                graphics.renderFakeItem(stack, sx, sy);
                graphics.renderItemDecorations(font, stack, sx, sy);
            }
        }

        if (node != null && node.juiceMb() > 0) {
            int juice = menu.getData(ResearchBenchBlockEntity.DATA_JUICE);
            SteampunkUi.drawHorizontalBar(graphics, x + JUICE_X, y + JUICE_Y, JUICE_W, 8,
                    Math.min(1.0F, (float) juice / node.juiceMb()), 0xFFF2A65A, 0xFFB0602A);
        }

        int progress = menu.getData(ResearchBenchBlockEntity.DATA_PROGRESS);
        int total = Math.max(1, menu.getData(ResearchBenchBlockEntity.DATA_TOTAL));
        int state = menu.getData(ResearchBenchBlockEntity.DATA_STATE);
        int cTop = state == ResearchBenchBlockEntity.STATE_DONE ? 0xFF66E070 : 0xFF6BB8FF;
        int cBot = state == ResearchBenchBlockEntity.STATE_DONE ? 0xFF2B8A38 : 0xFF2860A8;
        SteampunkUi.drawHorizontalBar(graphics, x + 8, y + 81, imageWidth - 16, 8,
                (float) progress / total, cTop, cBot);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        int state = menu.getData(ResearchBenchBlockEntity.DATA_STATE);
        Component stateLabel = stateLabel(state);
        int stateColor = stateColor(state);
        ScreenText.drawHeader(graphics, font, title, stateLabel, ScreenText.brightenForDarkBg(stateColor),
                imageWidth, titleLabelX, titleLabelY);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, SteampunkUi.TEXT_MUTED, false);

        ResearchNodes.Node node = ResearchNodes.byIndex(menu.getData(ResearchBenchBlockEntity.DATA_NODE));
        if (node != null) {
            ScreenText.drawFitted(graphics, font, node.branch().label(), 96, 43, 78, node.branch().color(), false);
            if (node.juiceMb() > 0) {
                ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.screen.research.juice_short",
                        node.juiceMb()), JUICE_X, JUICE_Y - 9, JUICE_W, 0xFFF2C08A, false);
            }
        }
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

    private static int stateColor(int state) {
        return switch (state) {
            case ResearchBenchBlockEntity.STATE_LOCKED -> SteampunkUi.TEXT_ERR;
            case ResearchBenchBlockEntity.STATE_DONE, ResearchBenchBlockEntity.STATE_GOLEM_WORKING -> SteampunkUi.TEXT_OK;
            case ResearchBenchBlockEntity.STATE_NEED_SAMPLES -> SteampunkUi.TEXT_WARN;
            default -> SteampunkUi.TEXT_INFO;
        };
    }

    /** Barra do suco pedido, à direita das amostras. */
    private static final int JUICE_X = 96;
    private static final int JUICE_Y = 62;
    private static final int JUICE_W = 78;

    @Override
    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        ResearchNodes.Node node = ResearchNodes.byIndex(menu.getData(ResearchBenchBlockEntity.DATA_NODE));
        if (node != null && node.juiceMb() > 0 && mouseX >= leftPos + JUICE_X && mouseX < leftPos + JUICE_X + JUICE_W
                && mouseY >= topPos + JUICE_Y - 2 && mouseY < topPos + JUICE_Y + 10) {
            graphics.renderComponentTooltip(font, List.of(
                    Component.translatable("golemmancy.screen.research.juice",
                            menu.getData(ResearchBenchBlockEntity.DATA_JUICE), node.juiceMb()),
                    Component.translatable("golemmancy.screen.research.juice.tip").withStyle(net.minecraft.ChatFormatting.GRAY)),
                    mouseX, mouseY);
            return;
        }
        if (node != null) {
            List<ResearchNodes.Sample> samples = node.samples();
            for (int i = 0; i < samples.size() && i < ResearchBenchBlockEntity.SAMPLE_SLOTS; i++) {
                int sx = leftPos + ResearchBenchMenu.SAMPLE_X + i * ResearchBenchMenu.SAMPLE_SPACING;
                int sy = topPos + ResearchBenchMenu.SAMPLE_Y - 19;
                if (mouseX >= sx && mouseX < sx + 16 && mouseY >= sy && mouseY < sy + 16) {
                    ResearchNodes.Sample s = samples.get(i);
                    graphics.renderTooltip(font,
                            Component.literal(s.count() + "× ").append(s.asStack().getHoverName()),
                            mouseX, mouseY);
                    return;
                }
            }
        }
        super.renderTooltip(graphics, mouseX, mouseY);
    }
}
