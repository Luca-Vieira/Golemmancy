package com.golemmancy.client.dev;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import javax.annotation.Nullable;

import com.golemmancy.client.screen.ScreenText;
import com.golemmancy.client.screen.SteampunkButton;
import com.golemmancy.client.screen.SteampunkUi;
import com.golemmancy.dev.DevData;
import com.golemmancy.network.DevDataPayload;
import com.golemmancy.network.DevRecipePayload;
import com.golemmancy.registry.ModBlocks;
import com.golemmancy.registry.ModItems;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Página "Progressão" do {@code /golemmancy dev}: pesquisas, objetivos do Livro, números das peças e multiplicadores
 * dos golems. À esquerda, a lista da aba (com busca); à direita, um campo por valor, com o valor original do mod em
 * cinza. Listas vão separadas por vírgula; amostras como {@code item*quantidade}. Campo vazio = sem esse valor.
 */
public class DevDataScreen extends Screen {
    private static final int ROW_H = 18;
    private static final int LIST_ROW = 14;

    enum Kind { INT, DEC, TEXT, LIST, SAMPLES }

    /** {@code hint}: o que vale quando o campo fica vazio (aparece em cinza dentro do campo). */
    record Field(String path, Kind kind, String hint) {
        Field(String path, Kind kind) {
            this(path, kind, "");
        }
    }

    private static final Map<DevData.Tab, List<Field>> FIELDS = Map.of(
            DevData.Tab.RESEARCH, List.of(new Field("branch", Kind.TEXT), new Field("order", Kind.INT),
                    new Field("col", Kind.INT), new Field("row", Kind.INT), new Field("prereqs", Kind.LIST),
                    new Field("samples", Kind.SAMPLES), new Field("work_ticks", Kind.INT), new Field("juice_mb", Kind.INT, "0"), new Field("minigame", Kind.TEXT, "0"),
                    new Field("bonus.station_speed", Kind.DEC, "0"), new Field("bonus.fluid_speed", Kind.DEC, "0"),
                    new Field("bonus.mining_speed", Kind.DEC, "0"), new Field("bonus.carry", Kind.INT, "0"),
                    new Field("bonus.combat_damage", Kind.DEC, "0"), new Field("unlocks.structures", Kind.LIST),
                    new Field("unlocks.golems", Kind.LIST), new Field("unlocks.features", Kind.LIST)),
            DevData.Tab.PROGRESS, List.of(new Field("order", Kind.INT), new Field("era", Kind.INT),
                    new Field("col", Kind.INT), new Field("prereqs", Kind.LIST), new Field("icon", Kind.TEXT),
                    new Field("triggers", Kind.LIST)),
            DevData.Tab.PARTS, List.of(new Field("brain_tier", Kind.INT, "0"), new Field("carry", Kind.INT, "0"),
                    new Field("armor", Kind.INT, "0"), new Field("wind", Kind.INT, "0"), new Field("inventory", Kind.INT, "0")),
            DevData.Tab.GOLEMS, List.of(new Field("station", Kind.DEC, "1"), new Field("fluid_station", Kind.DEC, "1"),
                    new Field("miner", Kind.DEC, "1"), new Field("combat", Kind.DEC, "1")));

    private List<DevData.Entry> entries;
    private DevData.Tab tab = DevData.Tab.RESEARCH;
    private final List<DevData.Entry> shown = new ArrayList<>();
    @Nullable private DevData.Entry selected;
    /** Texto de cada campo da entrada escolhida. */
    private final Map<String, String> texts = new HashMap<>();
    private final Map<String, EditBox> boxes = new HashMap<>();
    private String search = "";
    private String newId = "";
    private Component message = Component.empty();
    private int left, top, w, h, listX, listY, listW, listRows, formX, formY, formW, formRows, fieldX, fieldW;
    private int listScroll, formScroll;
    @Nullable private EditBox searchBox;
    @Nullable private EditBox newBox;

    public DevDataScreen(DevDataPayload.Reply reply) {
        super(Component.translatable("golemmancy.dev.data.title"));
        entries = reply.entries();
        message = Component.literal(reply.message());
    }

    /** Resposta do servidor depois de salvar ou restaurar: lista nova, mesma entrada escolhida. */
    public void onReply(DevDataPayload.Reply reply) {
        keepTexts();
        String keep = selected == null ? null : selected.id();
        entries = reply.entries();
        message = Component.literal(reply.message());
        selected = null;
        if (keep != null) for (DevData.Entry e : entries) if (e.tab().equals(tab.key) && e.id().equals(keep)) select(e);
        rebuildWidgets();
    }

    /** Para o fotógrafo de telas: abre a aba com a primeira entrada escolhida. */
    static DevDataScreen forShot(DevData.Tab t) {
        var server = net.minecraft.client.Minecraft.getInstance().getSingleplayerServer();
        List<DevData.Entry> list = server == null ? List.of() : DevData.entries(server);
        DevDataScreen s = new DevDataScreen(new DevDataPayload.Reply(list, "", true));
        s.tab = t;
        for (DevData.Entry e : list) {
            if (e.tab().equals(t.key)) {
                s.select(e);
                break;
            }
        }
        return s;
    }

    @Override
    protected void init() {
        w = Math.min(width - 12, 480);
        h = Math.min(height - 12, 270);
        left = (width - w) / 2;
        top = (height - h) / 2;
        listX = left + 8;
        listW = Math.min(150, w / 3);
        listY = top + 62;
        listRows = Math.max(1, (top + h - 30 - listY) / LIST_ROW);
        formX = listX + listW + 8;
        formW = left + w - 8 - formX;
        formY = top + 46;
        formRows = Math.max(1, (top + h - 30 - formY) / ROW_H);
        fieldW = Math.min(140, formW * 2 / 5);
        fieldX = formX + formW - fieldW - Math.min(70, formW / 5) - 6;

        int pageW = pageWidth(font);
        addRenderableWidget(SteampunkButton.tab(left + w - 3 * pageW - 12, top + 4, pageW, 14,
                Component.translatable("golemmancy.dev.page.values"),
                b -> PacketDistributor.sendToServer(new DevRecipePayload("values", "", ""))));
        addRenderableWidget(SteampunkButton.tab(left + w - 2 * pageW - 10, top + 4, pageW, 14,
                Component.translatable("golemmancy.dev.page.recipes"),
                b -> PacketDistributor.sendToServer(new DevRecipePayload("open", "", ""))));
        addRenderableWidget(SteampunkButton.tab(left + w - pageW - 8, top + 4, pageW, 14,
                Component.translatable("golemmancy.dev.page.data"), b -> { }).setSelected(true));

        // Abas: só o ícone; o nome aparece ao passar o mouse.
        DevData.Tab[] tabs = DevData.Tab.values();
        for (int i = 0; i < tabs.length; i++) {
            DevData.Tab t = tabs[i];
            addRenderableWidget(SteampunkButton.tab(listX + i * 24, top + 22, 22, 18, Component.empty(), b -> {
                keepTexts();
                tab = t;
                selected = null;
                listScroll = 0;
                formScroll = 0;
                rebuildWidgets();
            }).setSelected(t == tab).withTooltip(tabName(t)));
        }

        searchBox = new EditBox(font, listX, top + 44, listW, 14, Component.translatable("golemmancy.dev.data.search"));
        searchBox.setHint(Component.translatable("golemmancy.dev.data.search").withStyle(ChatFormatting.DARK_GRAY));
        searchBox.setValue(search);
        searchBox.setResponder(s -> {
            search = s;
            listScroll = 0;
            filter();
        });
        addRenderableWidget(searchBox);
        filter();

        boxes.clear();
        if (selected != null) {
            List<Field> fields = FIELDS.get(tab);
            formScroll = Math.max(0, Math.min(formScroll, Math.max(0, fields.size() - formRows)));
            for (int row = 0; row < formRows && formScroll + row < fields.size(); row++) {
                Field f = fields.get(formScroll + row);
                EditBox box = new EditBox(font, fieldX, formY + row * ROW_H + 2, fieldW, 14, fieldName(f));
                box.setMaxLength(1024);
                box.setValue(texts.getOrDefault(f.path(), ""));
                if (!f.hint().isEmpty()) box.setHint(Component.literal(f.hint()).withStyle(ChatFormatting.DARK_GRAY));
                box.setResponder(s -> texts.put(f.path(), s));
                addRenderableWidget(box);
                boxes.put(f.path(), box);
            }
        }

        int by = top + h - 24;
        int bw = 70;
        if (selected != null) {
            addRenderableWidget(SteampunkButton.emerald(formX, by, bw, 16,
                    Component.translatable("golemmancy.dev.save"), b -> save()));
            if (!selected.status().equals(DevData.ORIGINAL)) {
                addRenderableWidget(SteampunkButton.brass(formX + bw + 4, by, bw, 16,
                        Component.translatable(selected.status().equals(DevData.NEW)
                                ? "golemmancy.dev.recipe.delete" : "golemmancy.dev.recipe.restore"),
                        b -> PacketDistributor.sendToServer(new DevDataPayload("restore", tab.key, selected.id(), ""))));
            }
        }
        if (tab.canCreate()) {
            newBox = new EditBox(font, listX, by + 1, listW - 54, 14, Component.translatable("golemmancy.dev.data.new_id"));
            newBox.setHint(Component.translatable("golemmancy.dev.data.new_id").withStyle(ChatFormatting.DARK_GRAY));
            newBox.setMaxLength(64);
            newBox.setValue(newId);
            newBox.setResponder(s -> newId = s);
            addRenderableWidget(newBox);
            addRenderableWidget(SteampunkButton.copper(listX + listW - 52, by, 52, 16,
                    Component.translatable("golemmancy.dev.data.new"), b -> createNew())
                    .withTooltip(Component.translatable("golemmancy.dev.data.new.tip")));
        } else {
            newBox = null;
        }
    }

    private void filter() {
        shown.clear();
        String q = search.toLowerCase(Locale.ROOT).trim();
        for (DevData.Entry e : entries) {
            if (!e.tab().equals(tab.key)) continue;
            if (!q.isEmpty() && !e.id().contains(q) && !entryName(e).getString().toLowerCase(Locale.ROOT).contains(q)) continue;
            shown.add(e);
        }
        listScroll = Math.max(0, Math.min(listScroll, Math.max(0, shown.size() - listRows)));
    }

    private void select(DevData.Entry e) {
        selected = e;
        texts.clear();
        JsonObject json = parse(e.json());
        for (Field f : FIELDS.get(tab)) texts.put(f.path(), read(json, f));
    }

    private void keepTexts() {
        boxes.forEach((k, box) -> texts.put(k, box.getValue()));
    }

    /** Nova entrada: cópia da escolhida (ou vazia) com o nome digitado. */
    private void createNew() {
        String id = newId.toLowerCase(Locale.ROOT).trim().replace(' ', '_').replaceAll("[^a-z0-9_/\\-]", "");
        if (id.isEmpty()) {
            message = Component.translatable("golemmancy.dev.recipe.err_name");
            return;
        }
        keepTexts();
        String full = "golemmancy:" + id;
        String json = selected != null ? build().toString() : "{}";
        DevData.Entry e = new DevData.Entry(tab.key, full, DevData.NEW, json, "");
        List<DevData.Entry> copy = new ArrayList<>(entries);
        copy.add(e);
        entries = copy;
        newId = "";
        select(e);
        message = Component.translatable("golemmancy.dev.data.new_hint");
        rebuildWidgets();
    }

    private void save() {
        if (selected == null) return;
        keepTexts();
        for (Field f : FIELDS.get(tab)) {
            String t = texts.getOrDefault(f.path(), "").trim();
            if (t.isEmpty()) continue;
            if ((f.kind() == Kind.INT && parseInt(t) == null) || (f.kind() == Kind.DEC && parseDec(t) == null)) {
                message = Component.translatable("golemmancy.dev.bad_number", fieldName(f));
                return;
            }
        }
        message = Component.translatable("golemmancy.dev.saving");
        PacketDistributor.sendToServer(new DevDataPayload("save", tab.key, selected.id(), build().toString()));
    }

    /** O JSON da entrada com os campos da tela por cima (o que a tela não mostra fica como está). */
    private JsonObject build() {
        JsonObject json = selected == null ? new JsonObject() : parse(selected.json());
        for (Field f : FIELDS.get(tab)) write(json, f, texts.getOrDefault(f.path(), "").trim());
        return json;
    }

    // ---------------------------------------------------------------- campos ↔ JSON

    private static JsonObject parse(String text) {
        try {
            JsonElement e = JsonParser.parseString(text.isEmpty() ? "{}" : text);
            return e.isJsonObject() ? e.getAsJsonObject() : new JsonObject();
        } catch (RuntimeException ex) {
            return new JsonObject();
        }
    }

    @Nullable
    private static JsonElement get(JsonObject json, String path) {
        String[] parts = path.split("\\.");
        JsonObject o = json;
        for (int i = 0; i < parts.length - 1; i++) {
            if (!o.has(parts[i]) || !o.get(parts[i]).isJsonObject()) return null;
            o = o.getAsJsonObject(parts[i]);
        }
        return o.get(parts[parts.length - 1]);
    }

    static String read(JsonObject json, Field f) {
        JsonElement e = get(json, f.path());
        if (e == null || e.isJsonNull()) return "";
        return switch (f.kind()) {
            case INT, DEC, TEXT -> e.isJsonPrimitive() ? e.getAsString() : "";
            case LIST -> {
                List<String> out = new ArrayList<>();
                if (e.isJsonArray()) for (JsonElement x : e.getAsJsonArray()) out.add(x.getAsString());
                yield String.join(", ", out);
            }
            case SAMPLES -> {
                List<String> out = new ArrayList<>();
                if (e.isJsonArray()) for (JsonElement x : e.getAsJsonArray()) {
                    JsonObject o = x.getAsJsonObject();
                    int count = o.has("count") ? o.get("count").getAsInt() : 1;
                    out.add(o.get("item").getAsString().replace("golemmancy:", "") + (count != 1 ? "*" + count : ""));
                }
                yield String.join(", ", out);
            }
        };
    }

    static void write(JsonObject json, Field f, String text) {
        String[] parts = f.path().split("\\.");
        JsonObject o = json;
        for (int i = 0; i < parts.length - 1; i++) {
            if (!o.has(parts[i]) || !o.get(parts[i]).isJsonObject()) {
                if (text.isEmpty()) return;
                o.add(parts[i], new JsonObject());
            }
            o = o.getAsJsonObject(parts[i]);
        }
        String key = parts[parts.length - 1];
        if (text.isEmpty()) {
            o.remove(key);
        } else {
            switch (f.kind()) {
                case INT -> { Integer v = parseInt(text); if (v != null) o.addProperty(key, v); }
                case DEC -> { Double v = parseDec(text); if (v != null) o.addProperty(key, v); }
                case TEXT -> o.addProperty(key, text);
                case LIST -> {
                    JsonArray a = new JsonArray();
                    for (String s : text.split(",")) if (!s.isBlank()) a.add(s.trim());
                    o.add(key, a);
                }
                case SAMPLES -> {
                    JsonArray a = new JsonArray();
                    for (String s : text.split(",")) {
                        if (s.isBlank()) continue;
                        String[] p = s.trim().split("\\*");
                        JsonObject sample = new JsonObject();
                        String item = p[0].trim();
                        sample.addProperty("item", item.contains(":") ? item : "golemmancy:" + item);
                        Integer c = p.length > 1 ? parseInt(p[1].trim()) : Integer.valueOf(1);
                        sample.addProperty("count", c == null ? 1 : c);
                        a.add(sample);
                    }
                    o.add(key, a);
                }
            }
        }
        // Grupo vazio ("bonus", "unlocks") some.
        if (parts.length > 1 && o.isEmpty()) json.remove(parts[0]);
    }

    @Nullable
    private static Integer parseInt(String s) {
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Nullable
    private static Double parseDec(String s) {
        try {
            return Double.parseDouble(s.trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // ---------------------------------------------------------------- desenho

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (mx >= listX && mx < listX + listW && my >= listY && my < listY + listRows * LIST_ROW) {
            int i = listScroll + (int) ((my - listY) / LIST_ROW);
            if (i < shown.size()) {
                keepTexts();
                select(shown.get(i));
                formScroll = 0;
                rebuildWidgets();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        int step = sy > 0 ? -1 : 1;
        if (mx >= listX && mx < listX + listW && my >= listY && shown.size() > listRows) {
            listScroll = Math.max(0, Math.min(listScroll + step, shown.size() - listRows));
            return true;
        }
        if (selected != null && mx >= formX && my >= formY && FIELDS.get(tab).size() > formRows) {
            keepTexts();
            formScroll = Math.max(0, Math.min(formScroll + step, FIELDS.get(tab).size() - formRows));
            rebuildWidgets();
            return true;
        }
        return super.mouseScrolled(mx, my, sx, sy);
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        SteampunkUi.drawPanel(g, left, top, w, h);
        SteampunkUi.drawInsetBox(g, listX - 2, listY - 2, listW + 4, listRows * LIST_ROW + 4);
        SteampunkUi.drawInsetBox(g, formX - 2, formY - 2, formW + 4, formRows * ROW_H + 4);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        ScreenText.drawFitted(g, font, title, left + 8, top + 7, w - 220, 0xFFF2D9A0, false);
        DevData.Tab[] tabs = DevData.Tab.values();
        for (int i = 0; i < tabs.length; i++) g.renderItem(tabIcon(tabs[i]), listX + i * 24 + 3, top + 23);
        ScreenText.drawFitted(g, font, tabName(tab), listX + tabs.length * 24 + 4, top + 28,
                formX - listX - tabs.length * 24 - 8 + formW, 0xFFE6DCC8, false);

        List<Component> tip = null;
        // Lista.
        for (int row = 0; row < listRows && listScroll + row < shown.size(); row++) {
            DevData.Entry e = shown.get(listScroll + row);
            int y = listY + row * LIST_ROW;
            boolean sel = selected != null && selected.id().equals(e.id());
            if (sel) g.fill(listX, y, listX + listW, y + LIST_ROW, 0x40F2C25A);
            else if (row % 2 == 1) g.fill(listX, y, listX + listW, y + LIST_ROW, 0x14FFFFFF);
            g.pose().pushPose();
            g.pose().translate(listX + 1, y + 1, 0);
            g.pose().scale(0.75F, 0.75F, 1F);
            g.renderItem(entryIcon(e), 0, 0);
            g.pose().popPose();
            int color = e.status().equals(DevData.NEW) ? 0xFF8FD0FF : e.status().equals(DevData.CHANGED) ? 0xFFF2C25A : 0xFFE6DCC8;
            ScreenText.drawFitted(g, font, entryName(e), listX + 16, y + 3, listW - 18, color, false);
            if (mouseX >= listX && mouseX < listX + listW && mouseY >= y && mouseY < y + LIST_ROW) {
                tip = List.of(entryName(e), Component.literal(e.id()).withStyle(ChatFormatting.DARK_GRAY));
            }
        }
        if (shown.size() > listRows) {
            String page = (listScroll + 1) + "–" + Math.min(shown.size(), listScroll + listRows) + " / " + shown.size();
            g.drawString(font, page, listX + listW - font.width(page), listY + listRows * LIST_ROW + 3, 0xFF8A7F70, false);
        }

        // Formulário.
        if (selected == null) {
            ScreenText.drawFitted(g, font, Component.translatable("golemmancy.dev.data.pick"), formX + 6, formY + 6,
                    formW - 12, 0xFF9C9080, false);
        } else {
            List<Field> fields = FIELDS.get(tab);
            JsonObject original = parse(selected.original());
            boolean hasOriginal = !selected.original().isEmpty();
            int origX = fieldX + fieldW + 6;
            int origW = formX + formW - origX - 2;
            for (int row = 0; row < formRows && formScroll + row < fields.size(); row++) {
                Field f = fields.get(formScroll + row);
                int y = formY + row * ROW_H;
                if (row % 2 == 1) g.fill(formX, y, formX + formW, y + ROW_H, 0x14FFFFFF);
                String cur = texts.getOrDefault(f.path(), "").trim();
                String orig = hasOriginal ? read(original, f) : "";
                boolean changed = hasOriginal && !cur.equals(orig);
                ScreenText.drawFitted(g, font, fieldName(f), formX + 4, y + 5, fieldX - formX - 8,
                        changed ? 0xFFF2C25A : 0xFFE6DCC8, false);
                if (hasOriginal) {
                    String o = orig.isEmpty() ? "—" : orig;
                    g.drawString(font, ScreenText.fit(font, o, origW), origX, y + 5, 0xFF8A7F70, false);
                }
                if (mouseX >= formX && mouseX < fieldX - 4 && mouseY >= y && mouseY < y + ROW_H) {
                    tip = List.of(fieldName(f), Component.translatable("golemmancy.dev.data.field." + f.path() + ".tip"),
                            Component.literal(f.path()).withStyle(ChatFormatting.DARK_GRAY));
                }
                if (hasOriginal && mouseX >= origX && mouseX < formX + formW && mouseY >= y && mouseY < y + ROW_H) {
                    tip = List.of(Component.translatable("golemmancy.dev.data.original", orig.isEmpty() ? "—" : orig));
                }
            }
            if (fields.size() > formRows) {
                String page = (formScroll + 1) + "–" + Math.min(fields.size(), formScroll + formRows) + " / " + fields.size();
                g.drawString(font, page, formX + formW - font.width(page), formY + formRows * ROW_H + 3, 0xFF8A7F70, false);
            }
        }
        int msgX = formX + (selected != null ? 148 : 0);
        ScreenText.drawFitted(g, font, message, msgX, top + h - 20, left + w - 8 - msgX, 0xFFB8E0A0, false);
        if (tip != null) {
            List<net.minecraft.util.FormattedCharSequence> lines = new ArrayList<>();
            for (Component c : tip) lines.addAll(font.split(c, 220));
            g.renderTooltip(font, lines, mouseX, mouseY);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** Largura dos botões das 3 páginas do desenvolvedor: cabe o nome mais longo. */
    static int pageWidth(net.minecraft.client.gui.Font font) {
        int max = 0;
        for (String k : new String[]{"values", "recipes", "data"}) {
            max = Math.max(max, font.width(Component.translatable("golemmancy.dev.page." + k)));
        }
        return Math.max(64, max + 12);
    }

    // ---------------------------------------------------------------- nomes e ícones

    private static Component tabName(DevData.Tab t) {
        return Component.translatable("golemmancy.dev.data.tab." + t.key);
    }

    private static ItemStack tabIcon(DevData.Tab t) {
        return switch (t) {
            case RESEARCH -> new ItemStack(ModBlocks.RESEARCH_BENCH.get());
            case PROGRESS -> new ItemStack(ModItems.RESEARCH_BOOK.get());
            case PARTS -> new ItemStack(ModItems.BASKET.get());
            case GOLEMS -> new ItemStack(ModItems.ASSEMBLED_STRAW_GOLEM.get());
        };
    }

    private static Component fieldName(Field f) {
        return Component.translatable("golemmancy.dev.data.field." + f.path());
    }

    private static String path(String id) {
        int c = id.indexOf(':');
        return c < 0 ? id : id.substring(c + 1);
    }

    static Component entryName(DevData.Entry e) {
        String p = path(e.id());
        return switch (e.tab()) {
            case "research" -> Component.translatable("golemmancy.research." + p);
            case "progress" -> Component.translatable("golemmancy.progress." + p);
            case "parts" -> BuiltInRegistries.ITEM.get(ResourceLocation.parse(e.id())).getDescription();
            default -> BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(e.id())).getDescription();
        };
    }

    private static ItemStack entryIcon(DevData.Entry e) {
        JsonObject json = parse(e.json());
        ResourceLocation id = null;
        switch (e.tab()) {
            case "research" -> {
                if (json.has("samples") && json.get("samples").isJsonArray() && !json.getAsJsonArray("samples").isEmpty()) {
                    id = ResourceLocation.tryParse(json.getAsJsonArray("samples").get(0).getAsJsonObject().get("item").getAsString());
                }
            }
            case "progress" -> id = json.has("icon") ? ResourceLocation.tryParse(json.get("icon").getAsString()) : null;
            case "parts" -> id = ResourceLocation.tryParse(e.id());
            default -> id = ResourceLocation.tryParse("golemmancy:assembled_" + path(e.id()));
        }
        if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) return new ItemStack(Items.PAPER);
        return new ItemStack(BuiltInRegistries.ITEM.get(id));
    }
}
