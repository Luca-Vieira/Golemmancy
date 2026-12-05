package com.golemmancy.client.screen;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import com.golemmancy.network.StorageActionPayload;
import com.golemmancy.storage.StorageEntry;
import com.golemmancy.storage.StorageInterfaceMenu;
import com.golemmancy.storage.StorageMenu;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Tela de armazenamento: lista de itens com barra de busca e rolagem (Prateleiras e Interface).
 *
 * <p>Busca: parte do nome; {@code @nome} procura pelo mod (ex.: {@code @golemmancy}).
 * A lista vem ordenada da maior quantidade para a menor.
 */
public class StorageScreen extends AbstractContainerScreen<StorageMenu> {
    private static final ResourceLocation SLOT_SPRITE = ResourceLocation.withDefaultNamespace("container/slot");
    private static final int SCROLL_X = StorageMenu.GRID_X + StorageMenu.COLUMNS * 18 + 4;
    private static final int SCROLL_WIDTH = 8;

    private EditBox search;
    private List<StorageEntry> visible = List.of();
    private int seenVersion = -1;
    private String seenQuery = "";
    private int scrollRow;
    private boolean draggingScroll;

    public StorageScreen(StorageMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = StorageMenu.WIDTH;
        this.imageHeight = menu.height();
        this.inventoryLabelY = menu.inventoryY() - 11;
    }

    @Override
    protected void init() {
        super.init();
        search = new EditBox(font, leftPos + 96, topPos + 5, 86, 11, Component.translatable("golemmancy.screen.storage.search"));
        search.setMaxLength(50);
        search.setBordered(true);
        search.setHint(Component.translatable("golemmancy.screen.storage.search").withStyle(ChatFormatting.DARK_GRAY));
        addRenderableWidget(search);
        if (menu instanceof StorageInterfaceMenu) {
            addRenderableWidget(Button.builder(Component.literal("×"), b -> {
                        if (minecraft != null && minecraft.gameMode != null) {
                            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, StorageInterfaceMenu.BUTTON_CANCEL);
                        }
                    })
                    .bounds(leftPos + imageWidth - 20, topPos + StorageInterfaceMenu.OUTPUT_Y - 12, 12, 11)
                    .tooltip(Tooltip.create(Component.translatable("golemmancy.screen.storage.cancel"))).build());
        }
    }

    // ---------------------------------------------------------------- lista

    private int rows() {
        return menu.gridRows();
    }

    private int maxScroll() {
        int totalRows = (visible.size() + StorageMenu.COLUMNS - 1) / StorageMenu.COLUMNS;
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
        if (x < 0 || y < 0 || x >= StorageMenu.COLUMNS * 18 || y >= rows() * 18) return -1;
        return (scrollRow + y / 18) * StorageMenu.COLUMNS + x / 18;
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
        int index = indexAt(mouseX, mouseY);
        if (index >= 0 && index < visible.size() && menu.getCarried().isEmpty()) {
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

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        graphics.fill(x, y, x + imageWidth, y + imageHeight, 0xFFC6C6C6);
        graphics.fill(x, y, x + imageWidth, y + 1, 0xFFFFFFFF);
        graphics.fill(x, y, x + 1, y + imageHeight, 0xFFFFFFFF);
        graphics.fill(x, y + imageHeight - 1, x + imageWidth, y + imageHeight, 0xFF555555);
        graphics.fill(x + imageWidth - 1, y, x + imageWidth, y + imageHeight, 0xFF555555);

        // Lista
        int hovered = indexAt(mouseX, mouseY);
        for (int row = 0; row < rows(); row++) {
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

        // Espaços de inventário (entrada, saída e jogador)
        for (var slot : menu.slots) {
            graphics.blitSprite(SLOT_SPRITE, x + slot.x - 1, y + slot.y - 1, 18, 18);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, 0x404040, false);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0x404040, false);
        if (menu instanceof StorageInterfaceMenu network) {
            graphics.drawString(font, Component.translatable("golemmancy.screen.storage.input"),
                    8, StorageInterfaceMenu.INPUT_Y - 10, 0x404040, false);
            Component output = network.getPending() > 0
                    ? Component.translatable("golemmancy.screen.storage.output_pending", network.getPending())
                    : Component.translatable("golemmancy.screen.storage.output");
            graphics.drawString(font, output, 8, StorageInterfaceMenu.OUTPUT_Y - 10, 0x404040, false);
        }
        Component types = Component.translatable("golemmancy.screen.storage.types", visible.size());
        graphics.drawString(font, types, imageWidth - 8 - font.width(types), inventoryLabelY, 0x606060, false);
    }

    // ---------------------------------------------------------------- mouse e teclado

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int index = indexAt(mouseX, mouseY);
        if (index >= 0 && (button == 0 || button == 1)) {
            search.setFocused(false);
            ItemStack carried = menu.getCarried();
            StorageMenu.Action action;
            ItemStack item = ItemStack.EMPTY;
            if (!carried.isEmpty()) {
                action = button == 1 ? StorageMenu.Action.INSERT_ONE : StorageMenu.Action.INSERT_CARRIED;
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
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        draggingScroll = false;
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
        // Com a busca ativa, as teclas vão para ela (senão "E" fecharia a tela).
        if (search.isFocused() && keyCode != 256) {
            return search.keyPressed(keyCode, scanCode, modifiers) || search.canConsumeInput() || super.keyPressed(keyCode, scanCode, modifiers);
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
