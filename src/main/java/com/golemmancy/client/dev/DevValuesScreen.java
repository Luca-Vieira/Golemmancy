package com.golemmancy.client.dev;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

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
 * uma linha por valor com o campo, o padrão do código e os limites. "Salvar" grava em
 * {@code config/golemmancy/values.json} e vale na hora para o mundo todo.
 */
public class DevValuesScreen extends Screen {
    private static final int W = 330;
    private static final int H = 214;
    private static final int TAB_W = 92;
    private static final int ROW_H = 22;

    private List<DevValues.Entry> entries;
    /** Texto digitado em cada valor (guardado ao trocar de aba). */
    private final Map<String, String> texts = new HashMap<>();
    private final Map<String, EditBox> boxes = new LinkedHashMap<>();
    private final List<String> categories = new ArrayList<>();
    private String category;
    private Component message = Component.empty();
    private int left;
    private int top;

    public DevValuesScreen(DevOpenPayload payload) {
        super(Component.translatable("golemmancy.dev.title"));
        update(payload);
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
        left = (width - W) / 2;
        top = (height - H) / 2;
        int y = top + 22;
        for (String cat : categories) {
            String c = cat;
            addRenderableWidget(SteampunkButton.tab(left + 6, y, TAB_W - 6, 15, categoryName(cat), b -> {
                keepTexts();
                category = c;
                rebuildWidgets();
            }).setSelected(cat.equals(category)));
            y += 16;
        }
        boxes.clear();
        int row = 0;
        for (DevValues.Entry e : entries) {
            if (!e.category().equals(category)) continue;
            EditBox box = new EditBox(font, left + W - 128, top + 24 + row * ROW_H, 58, 14, valueName(e));
            box.setMaxLength(16);
            box.setValue(texts.getOrDefault(e.key(), ""));
            box.setResponder(s -> texts.put(e.key(), s));
            addRenderableWidget(box);
            boxes.put(e.key(), box);
            row++;
        }
        int by = top + H - 24;
        addRenderableWidget(SteampunkButton.emerald(left + TAB_W + 6, by, 60, 16,
                Component.translatable("golemmancy.dev.save"), b -> save()));
        addRenderableWidget(SteampunkButton.brass(left + TAB_W + 70, by, 76, 16,
                Component.translatable("golemmancy.dev.defaults"), b -> resetCategory())
                .withTooltip(Component.translatable("golemmancy.dev.defaults.tip")));
        addRenderableWidget(SteampunkButton.copper(left + W - 84, by, 78, 16,
                Component.translatable("golemmancy.dev.recipes"), b -> {
                    PacketDistributor.sendToServer(new DevRecipePayload("open", "", ""));
                }));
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
        graphics.drawString(font, title, left + 8, top + 5, 0xFF2A1A08, false);
        int row = 0;
        for (DevValues.Entry e : entries) {
            if (!e.category().equals(category)) continue;
            int y = top + 24 + row * ROW_H;
            String text = texts.getOrDefault(e.key(), "");
            Double v = parse(text);
            boolean changed = v != null && Math.abs(v - e.def()) > 1.0E-9;
            graphics.drawString(font, valueName(e), left + TAB_W + 8, y + 3, changed ? 0xFFF2C25A : 0xFFE6DCC8, false);
            String def = Component.translatable("golemmancy.dev.default_short", format(e, e.def())).getString();
            graphics.drawString(font, def, left + W - 64, y + 3, 0xFF9C9080, false);
            if (mouseX >= left + TAB_W + 8 && mouseX < left + W - 132 && mouseY >= y && mouseY < y + 14) {
                graphics.renderTooltip(font, List.of(valueName(e).getVisualOrderText(),
                        Component.translatable("golemmancy.dev.value." + statKey(e) + ".tip").getVisualOrderText(),
                        Component.translatable("golemmancy.dev.limits", format(e, e.min()), format(e, e.max()))
                                .getVisualOrderText(),
                        Component.literal(e.key()).withStyle(net.minecraft.ChatFormatting.DARK_GRAY).getVisualOrderText()),
                        mouseX, mouseY);
            }
            row++;
        }
        graphics.drawString(font, message, left + TAB_W + 8, top + H - 38, 0xFFB8E0A0, false);
        graphics.drawString(font, Component.translatable("golemmancy.dev.file"), left + 8, top + H - 12, 0xFF7A7064, false);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        SteampunkUi.drawPanel(graphics, left, top, W, H);
        SteampunkUi.drawInsetBox(graphics, left + TAB_W + 2, top + 19, W - TAB_W - 8, H - 64);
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
