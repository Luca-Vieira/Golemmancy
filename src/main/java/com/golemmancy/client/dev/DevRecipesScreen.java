package com.golemmancy.client.dev;

import com.golemmancy.client.dev.DevRecipeModel.Ing;
import com.golemmancy.client.dev.DevRecipeModel.Tab;
import com.golemmancy.client.screen.ScreenText;
import com.golemmancy.client.screen.SteampunkButton;
import com.golemmancy.client.screen.SteampunkUi;
import com.golemmancy.dev.DevRecipes;
import com.golemmancy.network.DevRecipePayload;
import com.golemmancy.research.ResearchNodes;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/**
 * Editor de receitas do desenvolvedor, no jeito do JEI: uma aba por tipo (bancada, fornalha, Mesa Avançada,
 * Montadora, Mineradoras), a lista das receitas do mod com busca, a receita aberta com espaços e números, e um
 * seletor de itens com busca à direita.
 *
 * <p>Salvar manda o JSON ao servidor, que confere com o leitor de receitas do Minecraft e grava no pacote do
 * desenvolvedor. Por ser uma ferramenta só de desenvolvedor, monta a lista inteira ao abrir e ao recarregar.
 */
public class DevRecipesScreen extends Screen {
    private static final int ROW_H = 18;
    private static final int LIST_W = 132;
    private static final int PICK_COLS = 6;
    private static final int PICK_W = PICK_COLS * 18 + 4;
    private static final String[] FLUIDS = {"", "golemmancy:juice", "minecraft:water", "minecraft:lava"};
    private static final String[] TIERS = {"basic", "medium", "advanced", "nether"};

    /** Estado que chegou do servidor antes da tela abrir. */
    @Nullable static DevRecipePayload.Reply pending;

    private final Map<String, DevRecipes.Entry> state = new HashMap<>();
    private final List<DevRecipeModel> recipes = new ArrayList<>();
    private final List<DevRecipeModel> visible = new ArrayList<>();
    private final List<PickItem> allItems = new ArrayList<>();
    private final List<PickItem> pickVisible = new ArrayList<>();
    private Tab tab = Tab.CRAFTING;
    @Nullable private DevRecipeModel edit;
    private int selectedSlot;
    private int listScroll;
    private int pickScroll;
    private String listFilter = "";
    private String pickFilter = "";
    private String draftName = "";
    private Component message = Component.empty();

    private int left;
    private int top;
    private int w;
    private int h;
    private int bodyTop;
    private int bodyBottom;
    private int listX;
    private int pickX;
    private int edX;
    private int edW;
    private int boxY;
    /** Espaços da receita aberta nesta montagem da tela: índice (0–8 entradas, 9 = resultado) → posição. */
    private final List<int[]> slots = new ArrayList<>();
    private int fluidX = -1;
    private int fluidY = -1;
    private int fluidOutX = -1;
    private int fluidOutY = -1;

    private record PickItem(Item item, String name, String id) {}

    public DevRecipesScreen() {
        super(Component.translatable("golemmancy.dev.recipe.title"));
    }

    /** Para o fotógrafo de telas: aba com a primeira receita aberta, ou ({@code null}) uma receita nova da bancada. */
    static DevRecipesScreen forShot(@Nullable Tab tab) {
        DevRecipesScreen s = new DevRecipesScreen();
        var server = net.minecraft.client.Minecraft.getInstance().getSingleplayerServer();
        if (server != null) pending = new DevRecipePayload.Reply(DevRecipes.recipes(server), "", false);
        s.tab = tab == null ? Tab.CRAFTING : tab;
        s.shotOpen = tab != null;
        s.shotDraft = tab == null;
        return s;
    }

    private boolean shotOpen;
    private boolean shotDraft;

    // ---------------------------------------------------------------- dados

    /** Resposta do servidor: receitas mexidas e mensagem. */
    public void onReply(DevRecipePayload.Reply reply) {
        state.clear();
        for (DevRecipes.Entry e : reply.entries()) state.put(e.id(), e);
        if (!reply.message().isEmpty()) message = Component.literal(reply.message());
        reloadRecipes();
    }

    /** Remonta a lista com as receitas que vieram do servidor. */
    public void reloadRecipes() {
        if (minecraft == null) return;
        DevRecipeModel.clearCaches();
        recipes.clear();
        for (DevRecipes.Entry e : state.values()) {
            try {
                DevRecipeModel m = DevRecipeModel.fromJson(e.id(), e.status(), JsonParser.parseString(e.json()).getAsJsonObject());
                if (m != null) recipes.add(m);
            } catch (RuntimeException ignored) {
                // JSON estragado: não lista
            }
        }
        recipes.sort(Comparator.comparing((DevRecipeModel m) -> m.name().getString().toLowerCase(Locale.ROOT)));
        if (edit != null && !edit.isDraft()) {
            String id = edit.id;
            edit = recipes.stream().filter(m -> m.id.equals(id)).findFirst().map(DevRecipeModel::copy).orElse(null);
        }
        filterList();
        if (shotOpen && !visible.isEmpty()) {
            shotOpen = false;
            edit = visible.get(Math.min(3, visible.size() - 1)).copy();
        }
        if (shotDraft) {
            shotDraft = false;
            edit = DevRecipeModel.blank(tab);
            edit.in[0].item = "minecraft:oak_planks";
            edit.in[4].tag = "c:ingots/iron";
            edit.out.item = "golemmancy:basket";
            edit.out.count = 2;
            draftName = "cesto_barato";
        }
        rebuildWidgets();
    }

    private void filterList() {
        visible.clear();
        String f = listFilter.toLowerCase(Locale.ROOT);
        for (DevRecipeModel m : recipes) {
            if (m.tab != tab) continue;
            if (!f.isEmpty() && !m.name().getString().toLowerCase(Locale.ROOT).contains(f) && !m.id.contains(f)) continue;
            visible.add(m);
        }
        listScroll = Math.max(0, Math.min(listScroll, Math.max(0, visible.size() - listRows())));
    }

    private void filterPicker() {
        if (allItems.isEmpty()) {
            for (Item item : BuiltInRegistries.ITEM) {
                if (item == Items.AIR) continue;
                String id = BuiltInRegistries.ITEM.getKey(item).toString();
                allItems.add(new PickItem(item, new ItemStack(item).getHoverName().getString().toLowerCase(Locale.ROOT), id));
            }
            // Itens do mod primeiro.
            allItems.sort(Comparator.comparing((PickItem p) -> !p.id.startsWith("golemmancy:")).thenComparing(PickItem::id));
        }
        pickVisible.clear();
        String f = pickFilter.toLowerCase(Locale.ROOT);
        for (PickItem p : allItems) {
            if (f.isEmpty() || p.name.contains(f) || p.id.contains(f)) pickVisible.add(p);
        }
        pickScroll = Math.max(0, Math.min(pickScroll, maxPickScroll()));
    }

    // ---------------------------------------------------------------- montagem

    @Override
    protected void init() {
        w = Math.min(width - 12, 500);
        h = Math.min(height - 12, 290);
        left = (width - w) / 2;
        top = (height - h) / 2;
        bodyTop = top + 44;
        bodyBottom = top + h - 8;
        listX = left + 8;
        pickX = left + w - PICK_W - 8;
        edX = listX + LIST_W + 8;
        edW = pickX - 8 - edX;
        boxY = bodyTop + 18;
        if (pending != null) {
            DevRecipePayload.Reply p = pending;
            pending = null;
            state.clear();
            for (DevRecipes.Entry e : p.entries()) state.put(e.id(), e);
            if (!p.message().isEmpty()) message = Component.literal(p.message());
            if (recipes.isEmpty()) {
                reloadRecipes();
                return;
            }
        }
        if (recipes.isEmpty() && !state.isEmpty()) {
            reloadRecipes();
            return;
        }
        filterList();
        filterPicker();

        // Páginas do desenvolvedor.
        int pageW = DevDataScreen.pageWidth(font);
        addRenderableWidget(SteampunkButton.tab(left + w - 3 * pageW - 12, top + 4, pageW, 14,
                Component.translatable("golemmancy.dev.page.values"),
                b -> PacketDistributor.sendToServer(new DevRecipePayload("values", "", ""))));
        addRenderableWidget(SteampunkButton.tab(left + w - 2 * pageW - 10, top + 4, pageW, 14,
                Component.translatable("golemmancy.dev.page.recipes"), b -> { }).setSelected(true));
        addRenderableWidget(SteampunkButton.tab(left + w - pageW - 8, top + 4, pageW, 14,
                Component.translatable("golemmancy.dev.page.data"),
                b -> PacketDistributor.sendToServer(new com.golemmancy.network.DevDataPayload("open", "", "", ""))));

        // Abas dos tipos de receita.
        int tabs = Tab.values().length;
        int tabW = (w - 16 - (tabs - 1) * 2) / tabs;
        for (int i = 0; i < tabs; i++) {
            Tab t = Tab.values()[i];
            // Com muitas abas, cada uma mostra só o ícone; o nome aparece ao passar o mouse.
            boolean fits = font.width(t.title()) + 26 <= tabW;
            SteampunkButton tb = SteampunkButton.tab(left + 8 + i * (tabW + 2), top + 22, tabW, 18,
                    fits ? Component.literal("    ").append(t.title()) : Component.empty(), b -> {
                        tab = t;
                        edit = null;
                        listScroll = 0;
                        filterList();
                        rebuildWidgets();
                    });
            tb.setSelected(t == tab);
            addRenderableWidget(fits ? tb : tb.withTooltip(t.title()));
        }

        EditBox search = new EditBox(font, listX, bodyTop, LIST_W, 14, Component.translatable("golemmancy.dev.recipe.search"));
        search.setHint(Component.translatable("golemmancy.dev.recipe.search").withStyle(ChatFormatting.DARK_GRAY));
        search.setValue(listFilter);
        search.setResponder(s -> {
            listFilter = s;
            listScroll = 0;
            filterList();
        });
        addRenderableWidget(search);
        addRenderableWidget(SteampunkButton.emerald(listX, bodyBottom - 16, LIST_W, 16,
                Component.translatable("golemmancy.dev.recipe.new"), b -> {
                    edit = DevRecipeModel.blank(tab);
                    selectedSlot = 0;
                    draftName = "";
                    rebuildWidgets();
                }));

        EditBox pickSearch = new EditBox(font, pickX, bodyTop, PICK_W, 14, Component.translatable("golemmancy.dev.recipe.items"));
        pickSearch.setHint(Component.translatable("golemmancy.dev.recipe.items").withStyle(ChatFormatting.DARK_GRAY));
        pickSearch.setValue(pickFilter);
        pickSearch.setResponder(s -> {
            pickFilter = s;
            pickScroll = 0;
            filterPicker();
        });
        addRenderableWidget(pickSearch);

        slots.clear();
        fluidX = fluidY = -1;
        fluidOutX = fluidOutY = -1;
        if (edit != null) buildEditor();
    }

    private void buildEditor() {
        DevRecipeModel m = edit;
        if (m.isDraft()) {
            EditBox name = new EditBox(font, edX + 46, bodyTop, edW - 46, 14, Component.translatable("golemmancy.dev.recipe.name"));
            name.setMaxLength(64);
            name.setHint(Component.translatable("golemmancy.dev.recipe.name").withStyle(ChatFormatting.DARK_GRAY));
            name.setValue(draftName);
            name.setResponder(s -> draftName = s);
            addRenderableWidget(name);
        }
        // Espaços no jeito do JEI.
        int x0 = edX + 8;
        int y0 = boxY + 6;
        int arrowX;
        switch (m.tab) {
            case CRAFTING -> {
                for (int i = 0; i < 9; i++) slots.add(new int[]{i, x0 + (i % 3) * 18, y0 + (i / 3) * 18});
                arrowX = x0 + 60;
            }
            case SMELTING -> {
                slots.add(new int[]{0, x0 + 18, y0 + 18});
                arrowX = x0 + 44;
            }
            case MINING -> arrowX = x0;
            case JUICING, DECANTING, ELECTRIFYING, BRAIN, WOOD, AQUATIC, TRAP, HAMMER, SIEVE, FISHING, BUTTERFLY, MOTHER -> {
                for (int i = 0; i < m.tab.inputs; i++) slots.add(new int[]{i, x0 + i * 18, y0 + 8});
                arrowX = processArrowX(m, x0);
                if (m.tab.has(DevRecipeModel.FLUID_IN)) {
                    fluidX = x0;
                    fluidY = y0 + 32;
                }
                if (m.tab.has(DevRecipeModel.FLUID_OUT)) {
                    fluidOutX = arrowX + 28;
                    fluidOutY = y0 + 18;
                }
                if (m.tab.has(DevRecipeModel.BONUS)) slots.add(new int[]{10, arrowX + 48, y0 + 18});
            }
            default -> {
                for (int i = 0; i < 4; i++) slots.add(new int[]{i, x0 + i * 18, y0 + 8});
                arrowX = x0 + 78;
                if (m.tab == Tab.ADVANCED) {
                    fluidX = x0;
                    fluidY = y0 + 32;
                }
            }
        }
        if (m.tab.kind == null || m.tab.has(DevRecipeModel.RESULT)) slots.add(new int[]{9, arrowX + 28, y0 + 18});

        // Números e escolhas abaixo da caixa.
        int fy = boxY + 66 + 4;
        int fieldX = edX + edW - 58;
        switch (m.tab) {
            case CRAFTING -> {
                addRenderableWidget(SteampunkButton.brass(edX, fy, edW, 16,
                        Component.translatable(m.shaped ? "golemmancy.dev.recipe.shaped" : "golemmancy.dev.recipe.shapeless"),
                        b -> {
                            m.shaped = !m.shaped;
                            rebuildWidgets();
                        }).withTooltip(Component.translatable("golemmancy.dev.recipe.shaped.tip")));
                fy += 20;
            }
            case SMELTING -> {
                fy = numberField("golemmancy.dev.recipe.f.cook", fieldX, fy, () -> m.cookTime, v -> m.cookTime = v);
                fy = numberField("golemmancy.dev.recipe.f.xp10", fieldX, fy, () -> Math.round(m.xp * 10), v -> m.xp = v / 10F);
            }
            case ADVANCED -> {
                fy = numberField("golemmancy.dev.recipe.f.ticks", fieldX, fy, () -> m.ticks, v -> m.ticks = v);
                fy = numberField("golemmancy.dev.recipe.f.fluid", fieldX, fy, () -> m.fluidAmount, v -> m.fluidAmount = v);
                fy = numberField("golemmancy.dev.recipe.f.energy", fieldX, fy, () -> m.energy, v -> m.energy = v);
                addRenderableWidget(SteampunkButton.copper(edX, fy, edW, 16, researchLabel(m.research), b -> {
                    m.research = cycleResearch(m.research, hasShiftDown() ? -1 : 1);
                    b.setMessage(researchLabel(m.research));
                }).withTooltip(Component.translatable("golemmancy.dev.recipe.research.tip")));
                fy += 20;
            }
            case ASSEMBLY -> fy = numberField("golemmancy.dev.recipe.f.ticks", fieldX, fy, () -> m.ticks, v -> m.ticks = v);
            case JUICING, DECANTING, ELECTRIFYING, BRAIN, WOOD, AQUATIC, TRAP, HAMMER, SIEVE, FISHING, BUTTERFLY, MOTHER -> {
                if (m.tab.has(DevRecipeModel.MODE)) {
                    addRenderableWidget(SteampunkButton.copper(edX, fy, edW, 16,
                            Component.translatable("golemmancy.dev.recipe.mode." + m.mode), b -> {
                                String[] modes = m.tab.modes;
                                m.mode = modes[Math.floorMod(indexOf(modes, m.mode) + (hasShiftDown() ? -1 : 1), modes.length)];
                                b.setMessage(Component.translatable("golemmancy.dev.recipe.mode." + m.mode));
                            }).withTooltip(Component.translatable("golemmancy.dev.recipe.mode.tip")));
                    fy += 20;
                }
                if (m.tab.has(DevRecipeModel.FLUID_IN)) {
                    fy = numberField("golemmancy.dev.recipe.f.fluid", fieldX, fy, () -> m.fluidAmount, v -> m.fluidAmount = v);
                }
                if (m.tab.has(DevRecipeModel.FLUID_OUT)) {
                    fy = numberField("golemmancy.dev.recipe.f.fluid_out", fieldX, fy, () -> m.fluidOutAmount, v -> m.fluidOutAmount = v);
                }
                if (m.tab.has(DevRecipeModel.BONUS)) {
                    fy = numberField("golemmancy.dev.recipe.f.bonus_chance", fieldX, fy, () -> m.bonusChance, v -> m.bonusChance = v);
                }
                if (m.tab.has(DevRecipeModel.ENERGY)) {
                    fy = numberField("golemmancy.dev.recipe.f.energy", fieldX, fy, () -> m.energy, v -> m.energy = v);
                }
                if (m.tab.has(DevRecipeModel.TICKS)) {
                    fy = numberField("golemmancy.dev.recipe.f.ticks", fieldX, fy, () -> m.ticks, v -> m.ticks = v);
                }
                if (m.tab.has(DevRecipeModel.WEIGHT)) {
                    fy = numberField("golemmancy.dev.recipe.f.weight", fieldX, fy, () -> m.weight, v -> m.weight = v);
                    fy = numberField("golemmancy.dev.recipe.f.min", fieldX, fy, () -> m.min, v -> m.min = v);
                }
                if (m.tab.has(DevRecipeModel.CHANCE)) {
                    fy = numberField("golemmancy.dev.recipe.f.chance", fieldX, fy, () -> m.chance, v -> m.chance = v);
                    fy = numberField("golemmancy.dev.recipe.f.min", fieldX, fy, () -> m.min, v -> m.min = v);
                }
            }
            case MINING -> {
                addRenderableWidget(SteampunkButton.copper(edX, fy, edW, 16,
                        Component.translatable("golemmancy.dev.recipe.tier." + m.tier), b -> {
                            m.tier = TIERS[(indexOf(TIERS, m.tier) + 1) % TIERS.length];
                            b.setMessage(Component.translatable("golemmancy.dev.recipe.tier." + m.tier));
                        }));
                fy += 20;
                fy = numberField("golemmancy.dev.recipe.f.weight", fieldX, fy, () -> m.weight, v -> m.weight = v);
            }
        }

        // Ações.
        int by = bodyBottom - 16;
        int bw = (edW - 4) / 3;
        addRenderableWidget(SteampunkButton.emerald(edX, by, bw, 16, Component.translatable("golemmancy.dev.save"), b -> save()));
        boolean original = !m.isDraft() && !m.status.equals(DevRecipes.NEW);
        SteampunkButton off = SteampunkButton.copper(edX + bw + 2, by, bw, 16,
                Component.translatable(original ? "golemmancy.dev.recipe.disable" : "golemmancy.dev.recipe.delete"), b -> {
                    if (original) send("disable", m.id, "");
                    else send("restore", m.id, "");
                });
        off.active = !m.isDraft() && !m.status.equals(DevRecipes.DISABLED);
        addRenderableWidget(off.withTooltip(Component.translatable(original
                ? "golemmancy.dev.recipe.disable.tip" : "golemmancy.dev.recipe.delete.tip")));
        SteampunkButton restore = SteampunkButton.brass(edX + 2 * (bw + 2), by, bw, 16,
                Component.translatable("golemmancy.dev.recipe.restore"), b -> send("restore", m.id, ""));
        restore.active = m.status.equals(DevRecipes.CHANGED) || m.status.equals(DevRecipes.DISABLED);
        addRenderableWidget(restore.withTooltip(Component.translatable("golemmancy.dev.recipe.restore.tip")));
    }

    /** Onde fica a seta nos processos de estrutura: depois das entradas, ou depois do ícone da estrutura. */
    private static int processArrowX(DevRecipeModel m, int x0) {
        return m.tab.inputs > 0 ? x0 + m.tab.inputs * 18 + 6 : x0 + 24;
    }

    /** Linha "rótulo ........ [campo]"; devolve o y da próxima linha. */
    private int numberField(String key, int fieldX, int y, IntSupplier get, IntConsumer set) {
        EditBox box = new EditBox(font, fieldX, y, 58, 14, Component.translatable(key));
        box.setMaxLength(9);
        box.setFilter(s -> s.matches("\\d*"));
        box.setValue(Integer.toString(get.getAsInt()));
        box.setResponder(s -> {
            if (!s.isEmpty()) set.accept(Integer.parseInt(s));
        });
        addRenderableWidget(box);
        labels.add(new Object[]{Component.translatable(key), edX, y + 3, fieldX - edX - 4});
        return y + 18;
    }

    private final List<Object[]> labels = new ArrayList<>();

    @Override
    protected void rebuildWidgets() {
        labels.clear();
        super.rebuildWidgets();
    }

    private static int indexOf(String[] arr, String v) {
        for (int i = 0; i < arr.length; i++) if (arr[i].equals(v)) return i;
        return 0;
    }

    private static Component researchLabel(String research) {
        if (research.isEmpty()) return Component.translatable("golemmancy.dev.recipe.research.none");
        ResearchNodes.Node node = ResearchNodes.byId(research);
        return Component.translatable("golemmancy.dev.recipe.research",
                node == null ? Component.literal(research) : node.title());
    }

    private static String cycleResearch(String current, int dir) {
        List<String> ids = new ArrayList<>();
        ids.add("");
        for (ResearchNodes.Node n : ResearchNodes.all()) ids.add(n.id());
        int i = Math.max(0, ids.indexOf(current));
        return ids.get(Math.floorMod(i + dir, ids.size()));
    }

    // ---------------------------------------------------------------- ações

    private void save() {
        if (edit == null) return;
        JsonObject json = edit.toJson();
        if (json == null) {
            message = Component.translatable("golemmancy.dev.recipe.err_incomplete");
            return;
        }
        String id = edit.id;
        if (edit.isDraft()) {
            String name = DevRecipes.cleanId(draftName);
            if (name.isEmpty()) {
                message = Component.translatable("golemmancy.dev.recipe.err_name");
                return;
            }
            id = DevRecipes.NAMESPACE + ":" + name;
            edit.id = id;
            edit.status = DevRecipes.NEW;
        }
        send("save", id, json.toString());
    }

    private void send(String action, String id, String json) {
        message = Component.translatable("golemmancy.dev.saving");
        PacketDistributor.sendToServer(new DevRecipePayload(action, id, json));
    }

    private int listRows() {
        return Math.max(1, (bodyBottom - 32 - (bodyTop + 18)) / ROW_H);
    }

    private int pickRows() {
        return Math.max(1, (bodyBottom - 12 - (bodyTop + 18)) / 18);
    }

    private int maxPickScroll() {
        int rows = (pickVisible.size() + PICK_COLS - 1) / PICK_COLS;
        return Math.max(0, rows - pickRows());
    }

    @Nullable
    private Ing slotIng(int index) {
        if (edit == null) return null;
        if (index == 10) return edit.bonus;
        return index == 9 ? edit.out : edit.in[index];
    }

    @Nullable
    private int[] slotAt(double mx, double my) {
        for (int[] s : slots) {
            if (mx >= s[1] && mx < s[1] + 18 && my >= s[2] && my < s[2] + 18) return s;
        }
        return null;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        // Lista de receitas.
        if (mx >= listX && mx < listX + LIST_W && my >= bodyTop + 18 && my < bodyTop + 18 + listRows() * ROW_H) {
            int i = listScroll + (int) ((my - bodyTop - 18) / ROW_H);
            if (i < visible.size()) {
                edit = visible.get(i).copy();
                selectedSlot = edit.tab == Tab.MINING || (edit.tab.kind != null && edit.tab.inputs == 0) ? 9 : 0;
                rebuildWidgets();
                return true;
            }
        }
        // Seletor de itens: clique põe o item no espaço escolhido; Shift+clique usa uma etiqueta do item.
        if (edit != null && mx >= pickX && mx < pickX + PICK_COLS * 18 && my >= bodyTop + 18 && my < bodyTop + 18 + pickRows() * 18) {
            int col = (int) ((mx - pickX) / 18);
            int row = (int) ((my - bodyTop - 18) / 18);
            int i = (pickScroll + row) * PICK_COLS + col;
            Ing target = slotIng(selectedSlot);
            if (i < pickVisible.size() && target != null) {
                Item item = pickVisible.get(i).item;
                int count = target.isEmpty() ? 1 : target.count;
                target.clear();
                target.count = count;
                String tag = hasShiftDown() && selectedSlot < 9 ? tagOf(item) : null;
                if (tag != null) target.tag = tag;
                else target.item = BuiltInRegistries.ITEM.getKey(item).toString();
                advanceSlot();
                return true;
            }
        }
        // Espaços da receita: clique escolhe, botão direito limpa.
        int[] s = slotAt(mx, my);
        if (s != null) {
            if (button == 1) {
                Ing ing = slotIng(s[0]);
                if (ing != null) ing.clear();
            }
            selectedSlot = s[0];
            return true;
        }
        if (edit != null && fluidOutX >= 0 && mx >= fluidOutX && mx < fluidOutX + 18 && my >= fluidOutY && my < fluidOutY + 18) {
            int dir = button == 1 ? -1 : 1;
            edit.fluidOut = FLUIDS[Math.floorMod(indexOf(FLUIDS, edit.fluidOut) + dir, FLUIDS.length)];
            if (!edit.fluidOut.isEmpty() && edit.fluidOutAmount <= 0) {
                edit.fluidOutAmount = 500;
                rebuildWidgets();
            }
            return true;
        }
        if (edit != null && fluidX >= 0 && mx >= fluidX && mx < fluidX + 18 && my >= fluidY && my < fluidY + 18) {
            int dir = button == 1 ? -1 : 1;
            edit.fluid = FLUIDS[Math.floorMod(indexOf(FLUIDS, edit.fluid) + dir, FLUIDS.length)];
            if (!edit.fluid.isEmpty() && edit.fluidAmount <= 0) {
                edit.fluidAmount = 250;
                rebuildWidgets();
            }
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    /** Depois de escolher um item, pula para o próximo espaço vazio de entrada (agiliza montar a grade). */
    private void advanceSlot() {
        if (edit == null || selectedSlot >= 9) return;
        for (int[] s : slots) {
            if (s[0] < 9 && s[0] > selectedSlot && slotIng(s[0]) != null && slotIng(s[0]).isEmpty()) {
                selectedSlot = s[0];
                return;
            }
        }
    }

    /** Uma etiqueta do item, preferindo as comuns (c:, minecraft:). */
    @Nullable
    private static String tagOf(Item item) {
        String best = null;
        for (var key : item.builtInRegistryHolder().tags().toList()) {
            String t = key.location().toString();
            if (best == null || (t.startsWith("c:") && !best.startsWith("c:"))
                    || (t.startsWith("minecraft:") && !best.startsWith("c:") && !best.startsWith("minecraft:"))) {
                best = t;
            }
        }
        return best;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        int dir = scrollY > 0 ? -1 : 1;
        if (mx >= listX && mx < listX + LIST_W && my >= bodyTop && my < bodyBottom) {
            listScroll = Math.max(0, Math.min(listScroll + dir * 3, Math.max(0, visible.size() - listRows())));
            return true;
        }
        if (mx >= pickX && mx < pickX + PICK_W && my >= bodyTop && my < bodyBottom) {
            pickScroll = Math.max(0, Math.min(pickScroll + dir * 2, maxPickScroll()));
            return true;
        }
        int[] s = slotAt(mx, my);
        if (s != null && edit != null && (s[0] >= 9 || edit.tab.counted) && edit.tab != Tab.SMELTING) {
            Ing ing = slotIng(s[0]);
            if (ing != null && !ing.isEmpty()) {
                int step = hasShiftDown() ? 8 : 1;
                ing.count = Math.max(1, Math.min(64, ing.count - dir * step));
            }
            return true;
        }
        return super.mouseScrolled(mx, my, scrollX, scrollY);
    }

    // ---------------------------------------------------------------- desenho

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        SteampunkUi.drawPanel(g, left, top, w, h);
        SteampunkUi.drawInsetBox(g, listX - 2, bodyTop + 16, LIST_W + 4, listRows() * ROW_H + 4);
        SteampunkUi.drawInsetBox(g, pickX - 2, bodyTop + 16, PICK_W + 2, pickRows() * 18 + 4);
        if (edit != null) SteampunkUi.drawInsetBox(g, edX, boxY, edW, 66);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        ScreenText.drawFitted(g, font, title, left + 8, top + 7, w - 220, 0xFFF2D9A0, false);
        // Ícones das abas.
        int tabs = Tab.values().length;
        int tabW = (w - 16 - (tabs - 1) * 2) / tabs;
        for (int i = 0; i < tabs; i++) {
            boolean fits = font.width(Tab.values()[i].title()) + 26 <= tabW;
            int ix = fits ? left + 10 + i * (tabW + 2) : left + 8 + i * (tabW + 2) + (tabW - 16) / 2;
            g.renderItem(Tab.values()[i].icon(), ix, top + 23);
        }

        List<Component> tip = null;
        tip = renderList(g, mouseX, mouseY, tip);
        tip = renderPicker(g, mouseX, mouseY, tip);
        if (edit != null) {
            tip = renderEditor(g, mouseX, mouseY, tip);
        } else {
            int ly = bodyTop + 24;
            for (var line : font.split(Component.translatable("golemmancy.dev.recipe.pick_one"), edW - 8)) {
                g.drawString(font, line, edX + 4, ly, 0xFFB0A393, false);
                ly += 10;
            }
        }
        ScreenText.drawFitted(g, font, message, edX, bodyBottom - 28, edW, 0xFFB8E0A0, false);
        if (tip != null) g.renderComponentTooltip(font, tip, mouseX, mouseY);
    }

    @Nullable
    private List<Component> renderList(GuiGraphics g, int mx, int my, @Nullable List<Component> tip) {
        int rows = listRows();
        for (int r = 0; r < rows && listScroll + r < visible.size(); r++) {
            DevRecipeModel m = visible.get(listScroll + r);
            int y = bodyTop + 18 + r * ROW_H;
            boolean hover = mx >= listX && mx < listX + LIST_W && my >= y && my < y + ROW_H;
            boolean sel = edit != null && !edit.isDraft() && edit.id.equals(m.id);
            if (sel) g.fill(listX, y, listX + LIST_W, y + ROW_H, 0x60F2C25A);
            else if (hover) g.fill(listX, y, listX + LIST_W, y + ROW_H, 0x30FFFFFF);
            List<ItemStack> st = m.out.stacks().isEmpty() && !m.fluidOut.isEmpty() ? List.of(bucketOf(m.fluidOut)) : m.out.stacks();
            if (!st.isEmpty()) g.renderItem(st.getFirst(), listX + 1, y + 1);
            int color = m.status.equals(DevRecipes.DISABLED) ? 0xFF9C6A60 : 0xFFE6DCC8;
            String name = ScreenText.fit(font, m.name().getString(), LIST_W - 30);
            g.drawString(font, name, listX + 20, y + 5, color, false);
            int dot = statusColor(m.status);
            if (dot != 0) g.fill(listX + LIST_W - 7, y + 6, listX + LIST_W - 2, y + 11, dot);
            if (hover) {
                tip = new ArrayList<>();
                tip.add(m.name());
                tip.add(Component.literal(m.id).withStyle(ChatFormatting.DARK_GRAY));
                if (!m.status.isEmpty()) tip.add(Component.translatable("golemmancy.dev.recipe.status." + m.status)
                        .withStyle(ChatFormatting.GOLD));
            }
        }
        if (visible.isEmpty()) {
            ScreenText.drawFitted(g, font, Component.translatable("golemmancy.dev.recipe.none"), listX + 4, bodyTop + 24,
                    LIST_W - 8, 0xFF8A7F70, false);
        }
        String count = Component.translatable("golemmancy.dev.recipe.count", visible.size()).getString();
        g.drawString(font, ScreenText.fit(font, count, LIST_W), listX, bodyBottom - 27, 0xFF8A7F70, false);
        return tip;
    }

    private static int statusColor(String status) {
        return switch (status) {
            case DevRecipes.CHANGED -> 0xFFF2C25A;
            case DevRecipes.DISABLED -> 0xFFD0503C;
            case DevRecipes.NEW -> 0xFF6FD07A;
            default -> 0;
        };
    }

    @Nullable
    private List<Component> renderPicker(GuiGraphics g, int mx, int my, @Nullable List<Component> tip) {
        int rows = pickRows();
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < PICK_COLS; c++) {
                int i = (pickScroll + r) * PICK_COLS + c;
                if (i >= pickVisible.size()) break;
                int x = pickX + c * 18;
                int y = bodyTop + 18 + r * 18;
                boolean hover = mx >= x && mx < x + 18 && my >= y && my < y + 18;
                if (hover) g.fill(x, y, x + 18, y + 18, 0x40FFFFFF);
                g.renderItem(new ItemStack(pickVisible.get(i).item), x + 1, y + 1);
                if (hover) {
                    tip = new ArrayList<>();
                    tip.add(new ItemStack(pickVisible.get(i).item).getHoverName());
                    tip.add(Component.literal(pickVisible.get(i).id).withStyle(ChatFormatting.DARK_GRAY));
                    tip.add(Component.translatable(edit == null ? "golemmancy.dev.recipe.pick_hint_none"
                            : "golemmancy.dev.recipe.pick_hint").withStyle(ChatFormatting.GRAY));
                }
            }
        }
        int pages = maxPickScroll();
        String info = pages > 0 ? (pickScroll + 1) + "/" + (pages + 1) : "";
        g.drawString(font, info, pickX + PICK_W - font.width(info) - 2, bodyBottom - 9, 0xFF8A7F70, false);
        g.drawString(font, ScreenText.fit(font, Component.translatable("golemmancy.dev.recipe.wheel").getString(),
                PICK_W - font.width(info) - 6), pickX, bodyBottom - 9, 0xFF8A7F70, false);
        return tip;
    }

    @Nullable
    private List<Component> renderEditor(GuiGraphics g, int mx, int my, @Nullable List<Component> tip) {
        DevRecipeModel m = edit;
        if (m.isDraft()) {
            g.drawString(font, Component.translatable("golemmancy.dev.recipe.name_label"), edX, bodyTop + 3, 0xFFE6DCC8, false);
        } else {
            int dot = statusColor(m.status);
            Component head = m.status.isEmpty() ? Component.literal(m.id)
                    : Component.literal(m.id + " · ").append(Component.translatable("golemmancy.dev.recipe.status." + m.status));
            ScreenText.drawFitted(g, font, head, edX, bodyTop + 3, edW, dot == 0 ? 0xFFB0A393 : dot, false);
        }
        // Seta e informações dentro da caixa.
        int x0 = edX + 8;
        int y0 = boxY + 6;
        int arrowX = switch (m.tab) {
            case CRAFTING -> x0 + 60;
            case SMELTING -> x0 + 44;
            case MINING -> x0;
            case JUICING, DECANTING, ELECTRIFYING, BRAIN, WOOD, AQUATIC, TRAP, HAMMER, SIEVE, FISHING, BUTTERFLY, MOTHER -> processArrowX(m, x0);
            default -> x0 + 78;
        };
        if (m.tab.kind != null && m.tab.inputs == 0) g.renderItem(m.tab.icon(), x0 + 1, y0 + 19);
        if (m.tab != Tab.MINING) SteampunkUi.drawArrow(g, arrowX, y0 + 19, 0F);
        else ScreenText.drawFitted(g, font, Component.translatable("golemmancy.dev.recipe.tier." + m.tier),
                x0, y0 + 2, edW - 16, 0xFFE6DCC8, false);
        for (int[] s : slots) {
            Ing ing = slotIng(s[0]);
            if (s[0] >= 9 || s[0] == selectedSlot) SteampunkUi.drawGoldSlot(g, s[1], s[2]);
            else SteampunkUi.drawSlot(g, s[1], s[2]);
            if (s[0] == selectedSlot) g.fill(s[1] + 1, s[2] + 1, s[1] + 17, s[2] + 17, 0x30F2C25A);
            if (ing == null || ing.isEmpty()) continue;
            List<ItemStack> st = ing.stacks();
            if (!st.isEmpty()) {
                ItemStack shown = st.get((int) ((Util.getMillis() / 1000) % st.size()));
                g.renderItem(shown, s[1] + 1, s[2] + 1);
                boolean showCount = s[0] >= 9 || m.tab.counted;
                g.renderItemDecorations(font, shown, s[1] + 1, s[2] + 1, showCount && ing.count > 1 ? Integer.toString(ing.count) : "");
            } else {
                g.drawString(font, "?", s[1] + 6, s[2] + 5, 0xFFD0503C, false);
            }
            if (!ing.tag.isEmpty()) g.drawString(font, "#", s[1] + 1, s[2] + 1, 0xFF9FE0FF, true);
        }
        if (fluidOutX >= 0) {
            SteampunkUi.drawGoldSlot(g, fluidOutX, fluidOutY);
            g.renderItem(bucketOf(m.fluidOut), fluidOutX + 1, fluidOutY + 1);
            if (mx >= fluidOutX && mx < fluidOutX + 18 && my >= fluidOutY && my < fluidOutY + 18) {
                tip = List.of(m.fluidOut.isEmpty() ? Component.translatable("golemmancy.dev.recipe.no_fluid")
                                : Component.literal(m.fluidOutAmount + " mB ").append(DevRecipeModel.fluidName(m.fluidOut)),
                        Component.translatable("golemmancy.dev.recipe.fluid_out_tip").withStyle(ChatFormatting.GRAY));
            }
        }
        if (fluidX >= 0) {
            SteampunkUi.drawSlot(g, fluidX, fluidY);
            g.renderItem(bucketOf(m.fluid), fluidX + 1, fluidY + 1);
            String info = m.fluid.isEmpty() ? Component.translatable("golemmancy.dev.recipe.no_fluid").getString()
                    : m.fluidAmount + " mB";
            g.drawString(font, ScreenText.fit(font, info, edW - 40), fluidX + 22, fluidY + 5, 0xFF9FD0FF, false);
            if (mx >= fluidX && mx < fluidX + 18 && my >= fluidY && my < fluidY + 18) {
                tip = List.of(Component.translatable("golemmancy.dev.recipe.fluid_tip"));
            }
        }
        for (Object[] l : labels) {
            ScreenText.drawFitted(g, font, (Component) l[0], (int) l[1], (int) l[2], (int) l[3], 0xFFE6DCC8, false);
        }
        int[] s = slotAt(mx, my);
        if (s != null) {
            Ing ing = slotIng(s[0]);
            tip = new ArrayList<>();
            if (ing != null && !ing.isEmpty()) {
                List<ItemStack> st = ing.stacks();
                if (!st.isEmpty()) tip.add(st.getFirst().getHoverName());
                tip.add(Component.literal(ing.describe()).withStyle(ChatFormatting.DARK_GRAY));
            } else {
                tip.add(Component.translatable(s[0] == 10 ? "golemmancy.dev.recipe.bonus_slot"
                        : s[0] == 9 ? "golemmancy.dev.recipe.result" : "golemmancy.dev.recipe.input"));
            }
            tip.add(Component.translatable("golemmancy.dev.recipe.slot_hint").withStyle(ChatFormatting.GRAY));
        }
        return tip;
    }

    private static ItemStack bucketOf(String fluid) {
        return switch (fluid) {
            case "golemmancy:juice" -> DevRecipeModel.stackOf("golemmancy:juice_bucket", 1);
            case "minecraft:water" -> new ItemStack(Items.WATER_BUCKET);
            case "minecraft:lava" -> new ItemStack(Items.LAVA_BUCKET);
            default -> new ItemStack(Items.BUCKET);
        };
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
