package com.golemmancy.client.dev;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.golemmancy.client.screen.ScreenText;
import com.golemmancy.client.screen.SteampunkButton;
import com.golemmancy.client.screen.SteampunkUi;
import com.golemmancy.dev.DevValues;
import com.golemmancy.network.DevOpenPayload;
import com.golemmancy.network.DevRecipePayload;
import com.golemmancy.network.DevValuesSyncPayload;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Tela secreta de valores ({@code /golemmancy dev}). Abas à esquerda (cada golem, corda, estruturas, pesquisa),
 * uma linha por valor com o campo e o padrão do código, em colunas fixas: nenhum texto passa do seu espaço
 * (o que não cabe ganha "…" e aparece inteiro ao passar o mouse). Lista longa rola com a roda do mouse. "Salvar" grava em
 * {@code config/golemmancy/values.json} e vale na hora para o mundo todo.
 */
public class DevValuesScreen extends Screen {
    private static final int ROW_H = 20;
    private static final int FIELD_W = 64;

    private List<DevValues.Entry> entries;
    /** Texto digitado em cada valor (guardado ao trocar de aba). */
    private final Map<String, String> texts = new HashMap<>();
    private final Map<String, EditBox> boxes = new LinkedHashMap<>();
    private final List<String> categories = new ArrayList<>();
    private String category;
    private Component message = Component.empty();
    private final List<DevValues.Entry> shown = new ArrayList<>();
    private int left;
    private int top;
    private int w;
    private int h;
    private int tabW;
    private int listX;
    private int listY;
    private int listW;
    private int defW;
    private int fieldX;
    private int rows;
    private int scroll;

    public DevValuesScreen(DevOpenPayload payload) {
        super(Component.translatable("golemmancy.dev.title"));
        update(payload);
    }

    /** Abre numa aba (usado pelo fotógrafo de telas). */
    void selectCategory(String cat) {
        if (categories.contains(cat)) category = cat;
    }

    /** Lista nova do servidor (ao abrir ou depois de salvar). */
    public void update(DevOpenPayload payload) {
        entries = payload.entries();
        texts.clear();
        categories.clear();
        for (DevValues.Entry e : entries) {
            texts.put(e.key(), format(e, payload.values().getOrDefault(e.key(), e.def())));
            if (!categories.contains(e.category())) categories.add(e.category());
        }
        if (category == null || !categories.contains(category)) category = categories.isEmpty() ? "" : categories.getFirst();
        message = payload.message().isEmpty() ? Component.empty() : Component.literal(payload.message());
        if (minecraft != null) rebuildWidgets();
    }

    @Override
    protected void init() {
        w = Math.min(width - 12, 460);
        h = Math.min(height - 12, 260);
        left = (width - w) / 2;
        top = (height - h) / 2;
        tabW = Math.min(120, w / 4);
        listX = left + tabW + 8;
        listY = top + 26;
        listW = w - tabW - 16;
        defW = Math.min(84, listW / 4);
        fieldX = listX + listW - defW - 6 - FIELD_W;
        rows = Math.max(1, (top + h - 46 - listY) / ROW_H);

        // Páginas do desenvolvedor.
        int pageW = DevDataScreen.pageWidth(font);
        addRenderableWidget(SteampunkButton.tab(left + w - 3 * pageW - 12, top + 4, pageW, 14,
                Component.translatable("golemmancy.dev.page.values"), b -> { }).setSelected(true));
        addRenderableWidget(SteampunkButton.tab(left + w - 2 * pageW - 10, top + 4, pageW, 14,
                Component.translatable("golemmancy.dev.page.recipes"), b -> {
                    keepTexts();
                    PacketDistributor.sendToServer(new DevRecipePayload("open", "", ""));
                }));
        addRenderableWidget(SteampunkButton.tab(left + w - pageW - 8, top + 4, pageW, 14,
                Component.translatable("golemmancy.dev.page.data"), b -> {
                    keepTexts();
                    PacketDistributor.sendToServer(new com.golemmancy.network.DevDataPayload("open", "", "", ""));
                }));

        int y = listY;
        for (String cat : categories) {
            String c = cat;
            addRenderableWidget(SteampunkButton.tab(left + 6, y, tabW - 2, 16, categoryName(cat), b -> {
                keepTexts();
                category = c;
                scroll = 0;
                rebuildWidgets();
            }).setSelected(cat.equals(category)).withTooltip(categoryName(cat)));
            y += 18;
        }
        shown.clear();
        for (DevValues.Entry e : entries) if (e.category().equals(category)) shown.add(e);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, shown.size() - rows)));
        boxes.clear();
        for (int row = 0; row < rows && scroll + row < shown.size(); row++) {
            DevValues.Entry e = shown.get(scroll + row);
            EditBox box = new EditBox(font, fieldX, listY + row * ROW_H + 3, FIELD_W, 14, valueName(e));
            box.setMaxLength(16);
            box.setValue(texts.getOrDefault(e.key(), ""));
            box.setResponder(s -> texts.put(e.key(), s));
            addRenderableWidget(box);
            boxes.put(e.key(), box);
        }
        int by = top + h - 22;
        int bw = Math.min(90, (listW - 8) / 3);
        addRenderableWidget(SteampunkButton.emerald(listX, by, bw, 16,
                Component.translatable("golemmancy.dev.save"), b -> save()));
        addRenderableWidget(SteampunkButton.brass(listX + bw + 4, by, bw, 16,
                Component.translatable("golemmancy.dev.defaults"), b -> resetCategory())
                .withTooltip(Component.translatable("golemmancy.dev.defaults.tip")));
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        if (mx >= listX && mx < listX + listW && my >= listY && my < listY + rows * ROW_H && shown.size() > rows) {
            keepTexts();
            scroll = Math.max(0, Math.min(scroll + (scrollY > 0 ? -1 : 1), shown.size() - rows));
            rebuildWidgets();
            return true;
        }
        return super.mouseScrolled(mx, my, scrollX, scrollY);
    }

    private void keepTexts() {
        boxes.forEach((k, box) -> texts.put(k, box.getValue()));
    }

    private void resetCategory() {
        for (DevValues.Entry e : entries) {
            if (e.category().equals(category)) texts.put(e.key(), format(e, e.def()));
        }
        rebuildWidgets();
    }

    private void save() {
        keepTexts();
        Map<String, Double> out = new HashMap<>();
        for (DevValues.Entry e : entries) {
            Double v = parse(texts.get(e.key()));
            if (v == null) {
                message = Component.translatable("golemmancy.dev.bad_number", valueName(e));
                return;
            }
            out.put(e.key(), v);
        }
        message = Component.translatable("golemmancy.dev.saving");
        PacketDistributor.sendToServer(new DevValuesSyncPayload.Save(out));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        ScreenText.drawFitted(graphics, font, title, left + 8, top + 7, w - 220, 0xFFF2D9A0, false);
        for (int row = 0; row < rows && scroll + row < shown.size(); row++) {
            DevValues.Entry e = shown.get(scroll + row);
            int y = listY + row * ROW_H;
            if (row % 2 == 1) graphics.fill(listX, y, listX + listW, y + ROW_H, 0x18FFFFFF);
            String text = texts.getOrDefault(e.key(), "");
            Double v = parse(text);
            boolean changed = v != null && Math.abs(v - e.def()) > 1.0E-9;
            boolean bad = v == null || v < e.min() - 1.0E-9 || v > e.max() + 1.0E-9;
            int labelW = fieldX - listX - 10;
            ScreenText.drawFitted(graphics, font, valueName(e), listX + 4, y + 6, labelW,
                    bad ? 0xFFE07060 : changed ? 0xFFF2C25A : 0xFFE6DCC8, false);
            String def = Component.translatable("golemmancy.dev.default_short", format(e, e.def())).getString();
            graphics.drawString(font, ScreenText.fit(font, def, defW), listX + listW - defW - 2, y + 6, 0xFF9C9080, false);
            if (mouseX >= listX && mouseX < fieldX - 4 && mouseY >= y && mouseY < y + ROW_H) {
                graphics.renderTooltip(font, List.of(valueName(e).getVisualOrderText(),
                        Component.translatable("golemmancy.dev.value." + statKey(e) + ".tip").getVisualOrderText(),
                        Component.translatable("golemmancy.dev.limits", format(e, e.min()), format(e, e.max()))
                                .getVisualOrderText(),
                        Component.literal(e.key()).withStyle(net.minecraft.ChatFormatting.DARK_GRAY).getVisualOrderText()),
                        mouseX, mouseY);
            }
        }
        if (shown.size() > rows) {
            String page = (scroll + 1) + "–" + Math.min(shown.size(), scroll + rows) + " / " + shown.size();
            graphics.drawString(font, page, listX + listW - font.width(page) - 2, top + h - 40, 0xFF8A7F70, false);
        }
        int bw = Math.min(90, (listW - 8) / 3);
        int msgX = listX + 2 * bw + 12;
        ScreenText.drawFitted(graphics, font, message, msgX, top + h - 18, listX + listW - msgX, 0xFFB8E0A0, false);
        ScreenText.drawFitted(graphics, font, Component.translatable("golemmancy.dev.file"), left + 8, top + h - 40,
                listW + tabW - 90, 0xFF7A7064, false);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        SteampunkUi.drawPanel(graphics, left, top, w, h);
        SteampunkUi.drawInsetBox(graphics, listX - 2, listY - 2, listW + 4, rows * ROW_H + 4);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---------------------------------------------------------------- nomes e números

    private static String statKey(DevValues.Entry e) {
        // golem.<tipo>.<valor> → golem.<valor>; os outros usam a chave inteira.
        if (e.key().startsWith("golem.")) return "golem." + e.key().substring(e.key().lastIndexOf('.') + 1);
        return e.key();
    }

    private static Component valueName(DevValues.Entry e) {
        return Component.translatable("golemmancy.dev.value." + statKey(e));
    }

    private static Component categoryName(String cat) {
        if (cat.startsWith("golem.")) {
            var type = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.fromNamespaceAndPath("golemmancy", cat.substring(6)));
            return type.getDescription();
        }
        return Component.translatable("golemmancy.dev.cat." + cat);
    }

    private static String format(DevValues.Entry e, double v) {
        if (e.kind() == DevValues.Kind.INT) return Long.toString(Math.round(v));
        String s = String.format(Locale.ROOT, "%.3f", v);
        return s.replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    private static Double parse(String s) {
        if (s == null) return null;
        try {
            return Double.parseDouble(s.trim().replace(',', '.'));
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
