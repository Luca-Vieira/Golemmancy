package com.golemmancy.client.screen;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import com.golemmancy.network.StorageActionPayload;
import com.golemmancy.network.StoragePatternPayload;
import com.golemmancy.storage.QueueEntry;
import com.golemmancy.storage.StorageEntry;
import com.golemmancy.storage.StorageInterfaceMenu;
import com.golemmancy.storage.StorageMenu;

import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import com.golemmancy.storage.StorageInterfaceBlockEntity;
import javax.annotation.Nullable;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Tela de armazenamento: lista de itens com barra de busca e rolagem (Prateleiras e Interface).
 *
 * <p>Busca: parte do nome; {@code @nome} procura pelo mod (ex.: {@code @golemmancy}).
 * A lista vem ordenada da maior quantidade para a menor.
 *
 * <p>Na Interface há abas acima do painel: Rede, Crafting e Fila (veja {@link StorageInterfaceMenu}).
 */
public class StorageScreen extends AbstractContainerScreen<StorageMenu> {
    private static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");
    private static final int SCROLL_X = StorageMenu.GRID_X + StorageMenu.COLUMNS * 18 + 4;
    private static final int SCROLL_WIDTH = 8;
    /** Quanto tempo um aviso da interface fica na tela (e quanto dele é o sumiço gradual). */
    private static final long MESSAGE_MILLIS = 4000;
    private static final long MESSAGE_FADE_MILLIS = 600;

    private EditBox search;
    private List<StorageEntry> visible = List.of();
    private int seenVersion = -1;
    private String seenQuery = "";
    private int scrollRow;
    private boolean draggingScroll;
    @Nullable private StorageInterfaceMenu network;
    private final List<Button> tabButtons = new ArrayList<>();
    @Nullable private Button cancelButton;
    @Nullable private Button clearPatternButton;
    /**
     * Aba de crafting: o item "fantasma" no cursor (pego da lista; não é um item de verdade).
     * Clicar (ou arrastar) na grade desenha ele ali; botão direito ou ESC solta.
     */
    private ItemStack ghost = ItemStack.EMPTY;
    private boolean paintingGhost;

    public StorageScreen(StorageMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = StorageMenu.WIDTH;
        this.imageHeight = menu.height();
        this.inventoryLabelY = menu.inventoryY() - 11;
        this.network = menu instanceof StorageInterfaceMenu interfaceMenu ? interfaceMenu : null;
    }

    @Override
    protected void init() {
        super.init();
        search = new EditBox(font, leftPos + 96, topPos + 5, 86, 11, Component.translatable("golemmancy.screen.storage.search"));
        search.setMaxLength(50);
        search.setBordered(true);
        search.setHint(Component.translatable("golemmancy.screen.storage.search").withStyle(ChatFormatting.DARK_GRAY));
        addRenderableWidget(search);
        if (network != null) {
            // As abas ficam logo acima do painel.
            if (topPos < 16) topPos = 16;
            search.setY(topPos + 5);
            tabButtons.clear();
            for (int i = 0; i < StorageInterfaceMenu.TABS; i++) {
                int tab = i;
                Button button = Button.builder(tabName(tab), b -> selectTab(tab))
                        .bounds(leftPos + 2 + i * 62, topPos - 15, 60, 14).build();
                tabButtons.add(addRenderableWidget(button));
            }
            cancelButton = addRenderableWidget(Button.builder(Component.literal("×"), b -> pressButton(StorageInterfaceMenu.BUTTON_CANCEL))
                    .bounds(leftPos + imageWidth - 20, topPos + StorageInterfaceMenu.OUTPUT_Y - 12, 12, 11)
                    .tooltip(Tooltip.create(Component.translatable("golemmancy.screen.storage.cancel"))).build());
            clearPatternButton = addRenderableWidget(Button.builder(Component.literal("×"),
                            b -> pressButton(StorageInterfaceMenu.BUTTON_CLEAR_PATTERN))
                    .bounds(leftPos + StorageInterfaceMenu.PATTERN_X + 42, topPos + StorageInterfaceMenu.CRAFT_Y - 12, 12, 11)
                    .tooltip(Tooltip.create(Component.translatable("golemmancy.screen.storage.clear_pattern"))).build());
            updateWidgets();
        }
    }

    private void pressButton(int id) {
        if (minecraft != null && minecraft.gameMode != null) minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
    }

    private void selectTab(int tab) {
        if (network == null) return;
        network.setTab(tab);
        pressButton(StorageInterfaceMenu.BUTTON_TAB + tab);
        scrollRow = 0;
        if (tab != StorageInterfaceMenu.TAB_CRAFTING) ghost = ItemStack.EMPTY;
        updateWidgets();
    }

    private Component tabName(int tab) {
        return switch (tab) {
            case StorageInterfaceMenu.TAB_CRAFTING -> Component.translatable("golemmancy.screen.storage.tab.crafting");
            case StorageInterfaceMenu.TAB_QUEUE -> network != null && !network.getQueue().isEmpty()
                    ? Component.translatable("golemmancy.screen.storage.tab.queue_count", network.getQueue().size())
                    : Component.translatable("golemmancy.screen.storage.tab.queue");
            default -> Component.translatable("golemmancy.screen.storage.tab.network");
        };
    }

    /** Mostra só os botões da aba atual. */
    private void updateWidgets() {
        if (network == null) return;
        int tab = network.getTab();
        for (int i = 0; i < tabButtons.size(); i++) {
            Button button = tabButtons.get(i);
            button.active = i != tab;
            button.setMessage(tabName(i));
        }
        if (tab != StorageInterfaceMenu.TAB_CRAFTING) ghost = ItemStack.EMPTY;
        if (cancelButton != null) cancelButton.visible = tab != StorageInterfaceMenu.TAB_CRAFTING;
        if (clearPatternButton != null) clearPatternButton.visible = tab == StorageInterfaceMenu.TAB_CRAFTING;
        search.visible = tab != StorageInterfaceMenu.TAB_QUEUE;
    }

    private boolean queueTab() {
        return network != null && network.getTab() == StorageInterfaceMenu.TAB_QUEUE;
    }

    private boolean craftingTab() {
        return network != null && network.getTab() == StorageInterfaceMenu.TAB_CRAFTING;
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateWidgets(); // a aba vem do servidor; a contagem da fila também
    }

    // ---------------------------------------------------------------- lista

    private int rows() {
        return menu.gridRows();
    }

    private int maxScroll() {
        int totalRows = queueTab() ? network.getQueue().size()
                : (visible.size() + StorageMenu.COLUMNS - 1) / StorageMenu.COLUMNS;
        return Math.max(0, totalRows - rows());
    }

    /** Refaz a lista visível só quando chega uma lista nova ou a busca muda. */
    private void refreshVisible() {
        String query = search == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);
        if (menu.getVersion() == seenVersion && query.equals(seenQuery)) return;
        seenVersion = menu.getVersion();
        seenQuery = query;
        List<StorageEntry> list = new ArrayList<>();
        for (StorageEntry entry : menu.getEntries()) {
            if (matches(entry.item(), query)) list.add(entry);
        }
        list.sort(Comparator.comparingLong(StorageEntry::count).reversed()
                .thenComparing(entry -> entry.item().getHoverName().getString()));
        visible = list;
        scrollRow = Mth.clamp(scrollRow, 0, maxScroll());
    }

    private static boolean matches(ItemStack stack, String query) {
        if (query.isEmpty()) return true;
        if (query.startsWith("@")) {
            return BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().contains(query.substring(1));
        }
        return stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(query);
    }

    /** O índice da lista sob o mouse (-1 = fora da lista; pode passar do fim = espaço vazio). */
    private int indexAt(double mouseX, double mouseY) {
        int x = (int) mouseX - leftPos - StorageMenu.GRID_X;
        int y = (int) mouseY - topPos - StorageMenu.GRID_Y;
        if (x < 0 || y < 0 || x >= StorageMenu.COLUMNS * 18 || y >= rows() * 18 || queueTab()) return -1;
        return (scrollRow + y / 18) * StorageMenu.COLUMNS + x / 18;
    }

    /** Um item desenhado pela tela (não é um espaço de inventário), com a posição dele na tela. */
    public record ShownItem(ItemStack item, int x, int y) {}

    /**
     * O item da lista (ou da fila) sob o mouse. A lista não usa espaços de inventário, então o JEI
     * pergunta aqui para os atalhos (R, U, favoritos...) funcionarem.
     */
    @Nullable
    public ShownItem itemUnderMouse(double mouseX, double mouseY) {
        int queueRow = queueRowAt(mouseX, mouseY);
        if (queueRow >= 0) {
            ItemStack item = network.getQueue().get(queueRow).item();
            if (item.isEmpty()) return null;
            return new ShownItem(item, leftPos + StorageMenu.GRID_X, topPos + StorageMenu.GRID_Y + (queueRow - scrollRow) * 18);
        }
        int index = indexAt(mouseX, mouseY);
        if (index < 0 || index >= visible.size()) return null;
        int cell = index - scrollRow * StorageMenu.COLUMNS;
        return new ShownItem(visible.get(index).item(),
                leftPos + StorageMenu.GRID_X + (cell % StorageMenu.COLUMNS) * 18,
                topPos + StorageMenu.GRID_Y + (cell / StorageMenu.COLUMNS) * 18);
    }

    /** Fila: a linha sob o mouse (-1 = nenhuma). */
    private int queueRowAt(double mouseX, double mouseY) {
        if (!queueTab()) return -1;
        int x = (int) mouseX - leftPos - StorageMenu.GRID_X;
        int y = (int) mouseY - topPos - StorageMenu.GRID_Y;
        if (x < 0 || y < 0 || x >= StorageMenu.COLUMNS * 18 || y >= rows() * 18) return -1;
        int row = scrollRow + y / 18;
        return row < network.getQueue().size() ? row : -1;
    }

    /** O × de cancelar fica na ponta direita da linha. */
    private boolean overQueueCancel(double mouseX) {
        int x = (int) mouseX - leftPos - StorageMenu.GRID_X;
        return x >= StorageMenu.COLUMNS * 18 - 12;
    }

    private static String compact(long count) {
        if (count < 1000) return Long.toString(count);
        if (count < 10_000) return String.format(Locale.ROOT, "%.1fk", count / 1000.0);
        if (count < 1_000_000) return (count / 1000) + "k";
        if (count < 10_000_000) return String.format(Locale.ROOT, "%.1fM", count / 1_000_000.0);
        return (count / 1_000_000) + "M";
    }

    // ---------------------------------------------------------------- desenho

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        refreshVisible();
        super.render(graphics, mouseX, mouseY, partialTick);
        renderMessage(graphics);
        if (!ghost.isEmpty()) {
            // O fantasma segue o mouse, por cima de tudo (e sem dicas atrapalhando).
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 300);
            graphics.renderItem(ghost, mouseX - 8, mouseY - 8);
            graphics.fill(mouseX - 8, mouseY - 8, mouseX + 8, mouseY + 8, 0x403070C0);
            graphics.pose().popPose();
            return;
        }
        int index = indexAt(mouseX, mouseY);
        int queueRow = queueRowAt(mouseX, mouseY);
        if (queueRow >= 0 && menu.getCarried().isEmpty()) {
            QueueEntry entry = network.getQueue().get(queueRow);
            List<Component> lines = new ArrayList<>();
            lines.add(queueTitle(entry));
            lines.add(queueDetail(entry).copy().withStyle(ChatFormatting.GRAY));
            if (entry.cancellable()) {
                lines.add(Component.translatable("golemmancy.screen.storage.queue.cancel_hint").withStyle(ChatFormatting.DARK_GRAY));
            }
            graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
        } else if (craftingTab() && hoveredSlot != null && hoveredSlot.index == StorageInterfaceMenu.RESULT_SLOT
                && menu.getCarried().isEmpty()) {
            List<Component> lines = new ArrayList<>();
            if (hoveredSlot.hasItem()) lines.addAll(getTooltipFromContainerItem(hoveredSlot.getItem()));
            else lines.add(Component.translatable("golemmancy.screen.storage.craft.no_recipe"));
            lines.add(Component.translatable("golemmancy.screen.storage.craft.hint.1").withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("golemmancy.screen.storage.craft.hint.2").withStyle(ChatFormatting.GRAY));
            graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
        } else if (index >= 0 && index < visible.size() && menu.getCarried().isEmpty()) {
            StorageEntry entry = visible.get(index);
            List<Component> lines = new ArrayList<>(getTooltipFromContainerItem(entry.item()));
            lines.add(Component.translatable("golemmancy.screen.storage.count", entry.count()).withStyle(ChatFormatting.GRAY));
            graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
        } else if (index >= visible.size() && menu.getCarried().isEmpty()) {
            // Espaço vazio da lista: explica os cliques.
            graphics.renderComponentTooltip(font, List.of(Component.translatable(menu.hintKey() + ".1"),
                    Component.translatable(menu.hintKey() + ".2").withStyle(ChatFormatting.GRAY),
                    Component.translatable(menu.hintKey() + ".3").withStyle(ChatFormatting.GRAY)), mouseX, mouseY);
        } else {
            renderTooltip(graphics, mouseX, mouseY);
        }
    }

    /**
     * O último aviso da interface ("faltam ingredientes", "crafting pedido"...), numa faixa na parte de
     * baixo da lista. Some sozinho depois de {@link #MESSAGE_MILLIS}.
     */
    private void renderMessage(GuiGraphics graphics) {
        if (network == null || network.getMessage() == null) return;
        long age = Util.getMillis() - network.getMessageTime();
        if (age >= MESSAGE_MILLIS) return;
        float fade = Math.min(1F, (MESSAGE_MILLIS - age) / (float) MESSAGE_FADE_MILLIS);
        int alpha = (int) (fade * 255);
        if (alpha < 8) return; // o Font desenha opaco quando o alfa é quase zero
        int width = StorageMenu.COLUMNS * 18;
        List<FormattedCharSequence> lines = font.split(network.getMessage(), width - 8);
        if (lines.size() > 3) lines = lines.subList(0, 3);
        int height = lines.size() * 10 + 4;
        int x = leftPos + StorageMenu.GRID_X - 1;
        int y = topPos + StorageMenu.GRID_Y + rows() * 18 - 1 - height;
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 250);
        graphics.fill(x, y, x + width, y + height, (alpha * 0xE0 / 255) << 24 | 0x202020);
        graphics.fill(x, y, x + width, y + 1, alpha << 24 | 0x8B8B8B);
        for (int i = 0; i < lines.size(); i++) {
            FormattedCharSequence line = lines.get(i);
            graphics.drawString(font, line, x + (width - font.width(line)) / 2, y + 3 + i * 10, alpha << 24 | 0xFFFFFF, true);
        }
        graphics.pose().popPose();
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        graphics.fill(x, y, x + imageWidth, y + imageHeight, 0xFFC6C6C6);
        graphics.fill(x, y, x + imageWidth, y + 1, 0xFFFFFFFF);
        graphics.fill(x, y, x + 1, y + imageHeight, 0xFFFFFFFF);
        graphics.fill(x, y + imageHeight - 1, x + imageWidth, y + imageHeight, 0xFF555555);
        graphics.fill(x + imageWidth - 1, y, x + imageWidth, y + imageHeight, 0xFF555555);

        // Lista (ou a fila)
        int hovered = indexAt(mouseX, mouseY);
        if (queueTab()) {
            renderQueue(graphics, mouseX, mouseY);
        } else for (int row = 0; row < rows(); row++) {
            for (int col = 0; col < StorageMenu.COLUMNS; col++) {
                int sx = x + StorageMenu.GRID_X + col * 18;
                int sy = y + StorageMenu.GRID_Y + row * 18;
                graphics.blitSprite(SLOT_SPRITE, sx - 1, sy - 1, 18, 18);
                int index = (scrollRow + row) * StorageMenu.COLUMNS + col;
                if (index < visible.size()) {
                    StorageEntry entry = visible.get(index);
                    graphics.renderItem(entry.item(), sx, sy);
                    graphics.renderItemDecorations(font, entry.item(), sx, sy, compact(entry.count()));
                }
                if (index == hovered) graphics.fill(sx, sy, sx + 16, sy + 16, 0x80FFFFFF);
            }
        }

        // Barra de rolagem
        int trackTop = y + StorageMenu.GRID_Y - 1;
        int trackHeight = rows() * 18;
        graphics.fill(x + SCROLL_X, trackTop, x + SCROLL_X + SCROLL_WIDTH, trackTop + trackHeight, 0xFF8B8B8B);
        int max = maxScroll();
        int knobHeight = max == 0 ? trackHeight : Math.max(12, trackHeight * rows() / (rows() + max));
        int knobY = max == 0 ? trackTop : trackTop + (trackHeight - knobHeight) * scrollRow / max;
        graphics.fill(x + SCROLL_X, knobY, x + SCROLL_X + SCROLL_WIDTH, knobY + knobHeight, max == 0 ? 0xFFA0A0A0 : 0xFFE0E0E0);

        // Espaços de inventário (entrada, saída e jogador), só os da aba atual
        for (var slot : menu.slots) {
            if (!slot.isActive()) continue;
            graphics.blitSprite(SLOT_SPRITE, x + slot.x - 1, y + slot.y - 1, 18, 18);
        }
        if (craftingTab()) {
            // A grade da receita é só desenho: um véu azulado diferencia dos espaços de verdade.
            for (int i = 0; i < StorageInterfaceBlockEntity.PATTERN_SLOTS; i++) {
                int sx = x + StorageInterfaceMenu.PATTERN_X + (i % 3) * 18;
                int sy = y + StorageInterfaceMenu.CRAFT_Y + (i / 3) * 18;
                graphics.fill(sx, sy, sx + 16, sy + 16, 0x203070C0);
            }
        }
    }

    private void renderQueue(GuiGraphics graphics, int mouseX, int mouseY) {
        List<QueueEntry> queue = network.getQueue();
        int x = leftPos + StorageMenu.GRID_X;
        int width = StorageMenu.COLUMNS * 18;
        int hovered = queueRowAt(mouseX, mouseY);
        graphics.fill(x - 1, topPos + StorageMenu.GRID_Y - 1, x + width - 1, topPos + StorageMenu.GRID_Y + rows() * 18 - 1, 0xFF8B8B8B);
        if (queue.isEmpty()) {
            Component empty = Component.translatable("golemmancy.screen.storage.queue.empty");
            graphics.drawString(font, empty, x + (width - font.width(empty)) / 2, topPos + StorageMenu.GRID_Y + rows() * 9 - 4,
                    0xFFE0E0E0, false);
            return;
        }
        for (int row = 0; row < rows(); row++) {
            int index = scrollRow + row;
            if (index >= queue.size()) break;
            QueueEntry entry = queue.get(index);
            int ry = topPos + StorageMenu.GRID_Y + row * 18;
            graphics.fill(x, ry, x + width - 2, ry + 16, index == hovered ? 0xFFB0B0B0 : 0xFF9E9E9E);
            graphics.renderItem(entry.item(), x, ry);
            int textWidth = width - 34;
            graphics.drawString(font, font.plainSubstrByWidth(queueTitle(entry).getString(), textWidth), x + 19, ry, 0xFFFFFFFF, true);
            graphics.drawString(font, font.plainSubstrByWidth(queueDetail(entry).getString(), textWidth), x + 19, ry + 8, 0xFF303030, false);
            if (entry.cancellable()) {
                boolean over = index == hovered && overQueueCancel(mouseX);
                graphics.drawString(font, "×", x + width - 9, ry + 4, over ? 0xFFFF5555 : 0xFF404040, false);
            }
        }
    }

    private static Component queueTitle(QueueEntry entry) {
        String kind = switch (entry.kind()) {
            case QueueEntry.INGREDIENT -> "ingredient";
            case QueueEntry.DEPOSIT -> "deposit";
            case QueueEntry.CRAFT -> "craft";
            default -> "fetch";
        };
        return Component.translatable("golemmancy.screen.storage.queue." + kind, entry.item().getHoverName());
    }

    private static Component queueDetail(QueueEntry entry) {
        if (entry.kind() == QueueEntry.CRAFT) {
            return Component.translatable("golemmancy.screen.storage.queue.craft_detail", entry.waiting(), entry.golems());
        }
        if (entry.golems() == 0) return Component.translatable("golemmancy.screen.storage.queue.waiting", entry.waiting());
        return Component.translatable("golemmancy.screen.storage.queue.detail", entry.waiting(), entry.moving(), entry.golems());
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        int titleMaxW = queueTab() ? imageWidth - 16 : 84;
        ScreenText.drawFitted(graphics, font, title, titleLabelX, titleLabelY, titleMaxW, 0x404040, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);
        if (network != null && craftingTab()) {
            graphics.drawString(font, Component.translatable("golemmancy.screen.storage.pattern"),
                    StorageInterfaceMenu.PATTERN_X, StorageInterfaceMenu.CRAFT_Y - 10, 0x404040, false);
            graphics.drawString(font, Component.translatable("golemmancy.screen.storage.output_short"),
                    StorageInterfaceMenu.CRAFT_OUTPUT_X, StorageInterfaceMenu.CRAFT_Y - 10, 0x404040, false);
            graphics.drawString(font, "→", StorageInterfaceMenu.RESULT_X - 16, StorageInterfaceMenu.RESULT_Y + 4, 0x404040, false);
            graphics.drawString(font, "→", StorageInterfaceMenu.CRAFT_OUTPUT_X - 16, StorageInterfaceMenu.RESULT_Y + 4, 0x404040, false);
        } else if (network != null) {
            graphics.drawString(font, Component.translatable("golemmancy.screen.storage.input"),
                    8, StorageInterfaceMenu.INPUT_Y - 10, 0x404040, false);
            Component output = network.getPending() > 0
                    ? Component.translatable("golemmancy.screen.storage.output_pending", network.getPending())
                    : Component.translatable("golemmancy.screen.storage.output");
            graphics.drawString(font, output, 8, StorageInterfaceMenu.OUTPUT_Y - 10, 0x404040, false);
        }
        if (!queueTab()) {
            Component types = Component.translatable("golemmancy.screen.storage.types", visible.size());
            graphics.drawString(font, types, imageWidth - 8 - font.width(types), inventoryLabelY, 0x606060, false);
        }
    }

    // ---------------------------------------------------------------- mouse e teclado

    /** Aba de crafting: o espaço da grade da receita sob o mouse (-1 = nenhum). */
    private int patternIndexAt(double mouseX, double mouseY) {
        if (!craftingTab()) return -1;
        int x = (int) mouseX - leftPos - StorageInterfaceMenu.PATTERN_X + 1;
        int y = (int) mouseY - topPos - StorageInterfaceMenu.CRAFT_Y + 1;
        if (x < 0 || y < 0 || x >= 54 || y >= 54) return -1;
        return (y / 18) * 3 + x / 18;
    }

    /** Desenha um item num espaço da grade (manda a grade inteira; o servidor confirma). */
    private void setPatternSlot(int index, ItemStack item) {
        Slot slot = menu.getSlot(StorageInterfaceMenu.PATTERN_START + index);
        if (ItemStack.isSameItemSameComponents(slot.getItem(), item)) return;
        List<ItemStack> pattern = new ArrayList<>(StorageInterfaceBlockEntity.PATTERN_SLOTS);
        for (int i = 0; i < StorageInterfaceBlockEntity.PATTERN_SLOTS; i++) {
            pattern.add(i == index ? item.copyWithCount(1) : menu.getSlot(StorageInterfaceMenu.PATTERN_START + i).getItem().copy());
        }
        slot.set(item.copyWithCount(1)); // já mostra, sem esperar o servidor
        PacketDistributor.sendToServer(new StoragePatternPayload(menu.containerId, pattern, 0));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        // Clicar fora da busca tira o foco dela (com a busca ativa, o JEI ignora os atalhos de tecla).
        if (search.isFocused() && !search.isMouseOver(mouseX, mouseY)) setFocused(null);
        if (!ghost.isEmpty()) {
            int pattern = patternIndexAt(mouseX, mouseY);
            if (button == 1) {
                ghost = ItemStack.EMPTY;
                return true;
            }
            if (button == 0 && pattern >= 0) {
                setPatternSlot(pattern, ghost);
                paintingGhost = true;
                return true;
            }
            boolean inside = mouseX >= leftPos && mouseX < leftPos + imageWidth && mouseY >= topPos && mouseY < topPos + imageHeight;
            if (!inside) ghost = ItemStack.EMPTY;
        }
        int queueRow = queueRowAt(mouseX, mouseY);
        if (queueRow >= 0 && button == 0) {
            QueueEntry entry = network.getQueue().get(queueRow);
            if (entry.cancellable() && overQueueCancel(mouseX)) {
                StorageMenu.Action action = switch (entry.kind()) {
                    case QueueEntry.INGREDIENT -> StorageMenu.Action.CANCEL_INGREDIENT;
                    case QueueEntry.CRAFT -> StorageMenu.Action.CANCEL_CRAFT;
                    default -> StorageMenu.Action.CANCEL_FETCH;
                };
                PacketDistributor.sendToServer(new StorageActionPayload(menu.containerId, entry.item(), action.ordinal()));
            }
            return true;
        }
        int index = indexAt(mouseX, mouseY);
        if (index >= 0 && (button == 0 || button == 1)) {
            search.setFocused(false);
            ItemStack carried = menu.getCarried();
            StorageMenu.Action action;
            ItemStack item = ItemStack.EMPTY;
            if (!carried.isEmpty()) {
                action = button == 1 ? StorageMenu.Action.INSERT_ONE : StorageMenu.Action.INSERT_CARRIED;
            } else if (index < visible.size() && craftingTab()) {
                // Aba de crafting: o item vira um fantasma no cursor, para clicar onde vai na grade.
                // Shift: vai direto para o primeiro espaço livre.
                item = visible.get(index).item();
                if (!Screen.hasShiftDown()) {
                    ghost = item.copyWithCount(1);
                    return true;
                }
                action = StorageMenu.Action.SET_PATTERN;
            } else if (index < visible.size()) {
                item = visible.get(index).item();
                action = Screen.hasShiftDown() ? StorageMenu.Action.TAKE_TO_INVENTORY
                        : button == 1 ? StorageMenu.Action.TAKE_ONE : StorageMenu.Action.TAKE_STACK;
            } else {
                return true;
            }
            PacketDistributor.sendToServer(new StorageActionPayload(menu.containerId, item, action.ordinal()));
            return true;
        }
        if (isOverScrollbar(mouseX, mouseY) && button == 0) {
            draggingScroll = true;
            scrollTo(mouseY);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean isOverScrollbar(double mouseX, double mouseY) {
        double x = mouseX - leftPos - SCROLL_X;
        double y = mouseY - topPos - StorageMenu.GRID_Y;
        return x >= 0 && x < SCROLL_WIDTH && y >= 0 && y < rows() * 18;
    }

    private void scrollTo(double mouseY) {
        double fraction = (mouseY - topPos - StorageMenu.GRID_Y) / (rows() * 18.0);
        scrollRow = Mth.clamp((int) Math.round(fraction * maxScroll()), 0, maxScroll());
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingScroll) {
            scrollTo(mouseY);
            return true;
        }
        if (paintingGhost && !ghost.isEmpty()) {
            // Arrastar o fantasma pinta vários espaços da grade.
            int pattern = patternIndexAt(mouseX, mouseY);
            if (pattern >= 0) setPatternSlot(pattern, ghost);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        draggingScroll = false;
        if (paintingGhost) {
            paintingGhost = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0) {
            scrollRow = Mth.clamp(scrollRow - (int) Math.signum(scrollY), 0, maxScroll());
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!ghost.isEmpty() && keyCode == 256) {
            ghost = ItemStack.EMPTY; // ESC solta o fantasma (sem fechar a tela)
            return true;
        }
        // Com a busca ativa, as teclas vão para ela (senão "E" fecharia a tela).
        if (search.isFocused() && keyCode != 256) {
            return search.keyPressed(keyCode, scanCode, modifiers) || search.canConsumeInput() || super.keyPressed(keyCode, scanCode, modifiers);
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
