package com.golemmancy.client.dev;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.golemmancy.structure.MachineRecipe;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Uma receita aberta no editor do desenvolvedor, em campos simples (entradas, resultado, tempo, líquido...).
 * Lê o JSON da receita (o mesmo formato dos arquivos de dados) e monta de volta. Campos que o editor não mexe
 * (grupo, categoria, opções raras) passam intactos.
 */
public final class DevRecipeModel {
    /** Abas do editor, cada uma com os tipos de receita que mostra. */
    enum Tab {
        CRAFTING("crafting", Items.CRAFTING_TABLE, 9, false),
        SMELTING("smelting", Items.FURNACE, 1, false),
        ADVANCED("advanced", com.golemmancy.registry.ModItems.ADVANCED_TABLE, 4, true),
        ASSEMBLY("assembly", com.golemmancy.registry.ModItems.GOLEM_ASSEMBLER, 4, true),
        MINING("mining", com.golemmancy.registry.ModItems.BASIC_MINER, 0, false),
        // Processos das estruturas (MachineRecipe): o que cada uma usa.
        JUICING("juicing", com.golemmancy.registry.ModBlocks.JUICER, 2, true, MachineRecipe.Kind.JUICING,
                FLUID_IN | FLUID_OUT),
        DECANTING("decanting", com.golemmancy.registry.ModBlocks.DECANTER, 2, true, MachineRecipe.Kind.DECANTING,
                FLUID_IN | RESULT),
        ELECTRIFYING("electrifying", com.golemmancy.registry.ModBlocks.ELECTRIFIER, 1, true,
                MachineRecipe.Kind.ELECTRIFYING, RESULT | ENERGY),
        BRAIN("brain", com.golemmancy.registry.ModBlocks.BRAIN_CULTIVATOR, 3, true,
                MachineRecipe.Kind.BRAIN_CULTIVATION, FLUID_IN | RESULT | ENERGY | TICKS),
        WOOD("wood", com.golemmancy.registry.ModBlocks.WOOD_PROCESSOR, 1, true, MachineRecipe.Kind.WOOD_PROCESSING,
                RESULT | BONUS | MODE, "planks", "sticks", "stripped", "slabs"),
        AQUATIC("aquatic", com.golemmancy.registry.ModBlocks.AQUATIC_FARM, 0, false, MachineRecipe.Kind.AQUATIC_CATCH,
                RESULT | WEIGHT),
        TRAP("trap", com.golemmancy.registry.ModBlocks.MOB_TRAP, 0, false, MachineRecipe.Kind.TRAP_LOOT,
                RESULT | WEIGHT | MODE, "overworld", "nether", "end"),
        // Trabalhos dos golems no mundo e a Golem Mãe.
        HAMMER("hammer", com.golemmancy.registry.ModItems.GOLEM_HAMMER, 1, false, MachineRecipe.Kind.HAMMERING, RESULT),
        SIEVE("sieve", com.golemmancy.registry.ModItems.GOLEM_SIEVE, 1, false, MachineRecipe.Kind.SIEVING, RESULT | CHANCE),
        FISHING("fishing", com.golemmancy.registry.ModItems.FISHING_ROD_PART, 0, false, MachineRecipe.Kind.GOLEM_FISHING,
                RESULT | WEIGHT),
        BUTTERFLY("butterfly", com.golemmancy.registry.ModBlocks.SUGAR_BLOCK, 1, false,
                MachineRecipe.Kind.BUTTERFLY_HABITAT, RESULT),
        MOTHER("mother", com.golemmancy.registry.ModBlocks.MOTHER_ASSEMBLER, 2, true, MachineRecipe.Kind.MOTHER_STAGE,
                FLUID_IN | ENERGY);

        final String key;
        private final Object icon;
        final int inputs;
        /** Entradas com quantidade (cada espaço pode pedir 4 ferros, por exemplo). */
        final boolean counted;
        /** Processo de estrutura que esta aba edita ({@code null} nas abas de receitas comuns). */
        @Nullable final MachineRecipe.Kind kind;
        final int flags;
        final String[] modes;

        Tab(String key, Object icon, int inputs, boolean counted) {
            this(key, icon, inputs, counted, null, 0);
        }

        Tab(String key, Object icon, int inputs, boolean counted, @Nullable MachineRecipe.Kind kind, int flags,
            String... modes) {
            this.key = key;
            this.icon = icon;
            this.inputs = inputs;
            this.counted = counted;
            this.kind = kind;
            this.flags = flags;
            this.modes = modes;
        }

        boolean has(int flag) {
            return (flags & flag) != 0;
        }

        ItemStack icon() {
            if (icon instanceof Item item) return new ItemStack(item);
            if (icon instanceof net.neoforged.neoforge.registries.DeferredItem<?> d) return new ItemStack(d.get());
            if (icon instanceof net.neoforged.neoforge.registries.DeferredBlock<?> b) return new ItemStack(b.get());
            return ItemStack.EMPTY;
        }

        Component title() {
            return Component.translatable("golemmancy.dev.recipe.tab." + key);
        }

        @Nullable
        static Tab of(String type) {
            return switch (type) {
                case "minecraft:crafting_shaped", "minecraft:crafting_shapeless" -> CRAFTING;
                case "minecraft:smelting" -> SMELTING;
                case "golemmancy:advanced_crafting" -> ADVANCED;
                case "golemmancy:golem_assembly" -> ASSEMBLY;
                case "golemmancy:mining" -> MINING;
                default -> {
                    for (Tab t : values()) {
                        if (t.kind != null && type.equals("golemmancy:" + t.kind.id)) yield t;
                    }
                    yield null;
                }
            };
        }
    }

    static final int FLUID_IN = 1;
    static final int FLUID_OUT = 2;
    static final int RESULT = 4;
    static final int BONUS = 8;
    static final int ENERGY = 16;
    static final int TICKS = 32;
    static final int WEIGHT = 64;
    static final int MODE = 128;
    /** Chance de 0 a 100% de sair o resultado, com quantidade mínima (Peneira). */
    static final int CHANCE = 256;

    /** Um espaço: item, etiqueta (#planks) ou um ingrediente que o editor não entende (passa intacto). */
    static final class Ing {
        String item = "";
        String tag = "";
        int count = 1;
        @Nullable JsonElement raw;

        boolean isEmpty() {
            return item.isEmpty() && tag.isEmpty() && raw == null;
        }

        void clear() {
            item = "";
            tag = "";
            count = 1;
            raw = null;
        }

        Ing copy() {
            Ing c = new Ing();
            c.item = item;
            c.tag = tag;
            c.count = count;
            c.raw = raw == null ? null : raw.deepCopy();
            return c;
        }

        /** Itens para desenhar (etiquetas mostram um item de cada vez). */
        List<ItemStack> stacks() {
            List<ItemStack> out = new ArrayList<>();
            if (!item.isEmpty()) {
                out.add(stackOf(item, count));
            } else if (!tag.isEmpty()) {
                out.addAll(tagStacks(tag, count));
            } else if (raw != null) {
                JsonElement first = raw.isJsonArray() && !raw.getAsJsonArray().isEmpty() ? raw.getAsJsonArray().get(0) : raw;
                if (first.isJsonObject()) {
                    JsonObject o = first.getAsJsonObject();
                    if (o.has("item")) out.add(stackOf(o.get("item").getAsString(), count));
                    else if (o.has("tag")) out.addAll(tagStacks(o.get("tag").getAsString(), count));
                }
            }
            out.removeIf(ItemStack::isEmpty);
            return out;
        }

        String describe() {
            if (!item.isEmpty()) return item;
            if (!tag.isEmpty()) return "#" + tag;
            return raw == null ? "" : raw.toString();
        }
    }

    private static final Map<String, List<ItemStack>> TAG_CACHE = new HashMap<>();

    static void clearCaches() {
        TAG_CACHE.clear();
    }

    static List<ItemStack> tagStacks(String tag, int count) {
        List<ItemStack> base = TAG_CACHE.computeIfAbsent(tag, t -> {
            List<ItemStack> list = new ArrayList<>();
            ResourceLocation rl = ResourceLocation.tryParse(t);
            if (rl == null) return list;
            for (var holder : BuiltInRegistries.ITEM.getTagOrEmpty(TagKey.create(Registries.ITEM, rl))) {
                list.add(new ItemStack(holder.value()));
            }
            return list;
        });
        List<ItemStack> out = new ArrayList<>(base.size());
        for (ItemStack s : base) out.add(s.copyWithCount(Math.max(1, count)));
        return out;
    }

    static ItemStack stackOf(String id, int count) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null) return ItemStack.EMPTY;
        Item item = BuiltInRegistries.ITEM.get(rl);
        return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item, Math.max(1, count));
    }

    // ---------------------------------------------------------------- campos

    String id = "";
    String status = "";
    Tab tab = Tab.CRAFTING;
    boolean shaped = true;
    Ing[] in = new Ing[9];
    Ing out = new Ing();
    int ticks;
    int energy;
    String fluid = "";
    int fluidAmount;
    String research = "";
    String tier = "basic";
    int weight = 10;
    int cookTime = 200;
    float xp = 0.1F;
    // Processos das estruturas.
    String fluidOut = "";
    int fluidOutAmount;
    Ing bonus = new Ing();
    int bonusChance = 100;
    int chance = 100;
    int min = 1;
    String mode = "";
    /** O JSON original: campos que o editor não mexe voltam daqui. */
    JsonObject extra = new JsonObject();

    DevRecipeModel() {
        for (int i = 0; i < in.length; i++) in[i] = new Ing();
    }

    static DevRecipeModel blank(Tab tab) {
        DevRecipeModel m = new DevRecipeModel();
        m.tab = tab;
        m.status = "draft";
        m.ticks = tab == Tab.ASSEMBLY ? 100 : tab == Tab.BRAIN ? 120 : 60;
        if (tab.modes.length > 0) m.mode = tab.modes[0];
        return m;
    }

    DevRecipeModel copy() {
        DevRecipeModel c = new DevRecipeModel();
        c.id = id;
        c.status = status;
        c.tab = tab;
        c.shaped = shaped;
        for (int i = 0; i < in.length; i++) c.in[i] = in[i].copy();
        c.out = out.copy();
        c.ticks = ticks;
        c.energy = energy;
        c.fluid = fluid;
        c.fluidAmount = fluidAmount;
        c.research = research;
        c.tier = tier;
        c.weight = weight;
        c.cookTime = cookTime;
        c.xp = xp;
        c.fluidOut = fluidOut;
        c.fluidOutAmount = fluidOutAmount;
        c.bonus = bonus.copy();
        c.bonusChance = bonusChance;
        c.min = min;
        c.mode = mode;
        c.extra = extra.deepCopy();
        return c;
    }

    boolean isDraft() {
        return "draft".equals(status);
    }

    Component name() {
        ItemStack s = out.stacks().isEmpty() ? ItemStack.EMPTY : out.stacks().getFirst();
        Component base = s.isEmpty() ? Component.literal(id.isEmpty() ? "?" : id) : s.getHoverName();
        if (s.isEmpty() && !fluidOut.isEmpty()) {
            base = Component.literal(fluidOutAmount + " mB ").append(fluidName(fluidOut));
        }
        if (tab == Tab.MOTHER) {
            // Estágio da Mãe: não tem resultado; mostra o 1º item pedido.
            ItemStack a = in[0].stacks().isEmpty() ? ItemStack.EMPTY : in[0].stacks().getFirst();
            base = a.isEmpty() ? Component.literal(id) : Component.literal(in[0].count + "× ").append(a.getHoverName());
        }
        if (tab.has(MODE)) {
            return Component.empty().append(out.count > 1 && tab != Tab.TRAP ? Component.literal(out.count + "× ").append(base) : base)
                    .append(" (").append(Component.translatable("golemmancy.dev.recipe.mode_short." + mode)).append(")");
        }
        if (tab == Tab.MINING) {
            return Component.empty().append(base).append(" · ")
                    .append(Component.translatable("golemmancy.dev.recipe.tier." + tier));
        }
        if (out.count > 1 && tab != Tab.MINING && !tab.has(WEIGHT)) return Component.literal(out.count + "× ").append(base);
        return base;
    }

    // ---------------------------------------------------------------- JSON → campos

    @Nullable
    public static DevRecipeModel fromJson(String id, String status, JsonObject json) {
        String type = json.has("type") ? json.get("type").getAsString() : "";
        if (!type.contains(":")) type = "minecraft:" + type;
        Tab tab = Tab.of(type);
        if (tab == null) return null;
        DevRecipeModel m = new DevRecipeModel();
        m.id = id;
        m.status = status;
        m.tab = tab;
        m.extra = json.deepCopy();
        m.extra.remove("neoforge:conditions");
        try {
            switch (type) {
                case "minecraft:crafting_shaped" -> {
                    m.shaped = true;
                    JsonObject key = json.getAsJsonObject("key");
                    JsonArray pattern = json.getAsJsonArray("pattern");
                    for (int r = 0; r < Math.min(3, pattern.size()); r++) {
                        String line = pattern.get(r).getAsString();
                        for (int c = 0; c < Math.min(3, line.length()); c++) {
                            String ch = String.valueOf(line.charAt(c));
                            if (key.has(ch)) m.in[r * 3 + c] = ingOf(key.get(ch), false);
                        }
                    }
                }
                case "minecraft:crafting_shapeless" -> {
                    m.shaped = false;
                    JsonArray ings = json.getAsJsonArray("ingredients");
                    for (int i = 0; i < Math.min(9, ings.size()); i++) m.in[i] = ingOf(ings.get(i), false);
                }
                case "minecraft:smelting" -> {
                    m.in[0] = ingOf(json.get("ingredient"), false);
                    m.cookTime = json.has("cookingtime") ? json.get("cookingtime").getAsInt() : 200;
                    m.xp = json.has("experience") ? json.get("experience").getAsFloat() : 0F;
                }
                case "golemmancy:advanced_crafting", "golemmancy:golem_assembly" -> {
                    JsonArray ings = json.getAsJsonArray("ingredients");
                    for (int i = 0; i < Math.min(4, ings.size()); i++) m.in[i] = ingOf(ings.get(i), true);
                    m.ticks = json.has("ticks") ? json.get("ticks").getAsInt() : tab == Tab.ASSEMBLY ? 100 : 60;
                    m.energy = json.has("energy") ? json.get("energy").getAsInt() : 0;
                    m.research = json.has("research") ? json.get("research").getAsString() : "";
                    if (json.has("fluid") && json.get("fluid").isJsonObject()) {
                        JsonObject f = json.getAsJsonObject("fluid");
                        m.fluid = f.has("id") ? f.get("id").getAsString() : "";
                        m.fluidAmount = f.has("amount") ? f.get("amount").getAsInt() : 0;
                    }
                }
                case "golemmancy:mining" -> {
                    m.tier = json.has("tier") ? json.get("tier").getAsString() : "basic";
                    m.weight = json.has("weight") ? json.get("weight").getAsInt() : 10;
                }
                default -> {
                    // Processo de estrutura (MachineRecipe).
                    if (json.has("ingredients")) {
                        JsonArray ings = json.getAsJsonArray("ingredients");
                        for (int i = 0; i < Math.min(3, ings.size()); i++) m.in[i] = ingOf(ings.get(i), true);
                    }
                    if (json.has("fluid") && json.get("fluid").isJsonObject()) {
                        JsonObject f = json.getAsJsonObject("fluid");
                        m.fluid = f.has("id") ? f.get("id").getAsString() : "";
                        m.fluidAmount = f.has("amount") ? f.get("amount").getAsInt() : 0;
                    }
                    if (json.has("fluid_result") && json.get("fluid_result").isJsonObject()) {
                        JsonObject f = json.getAsJsonObject("fluid_result");
                        m.fluidOut = f.has("id") ? f.get("id").getAsString() : "";
                        m.fluidOutAmount = f.has("amount") ? f.get("amount").getAsInt() : 0;
                    }
                    if (json.has("bonus") && json.get("bonus").isJsonObject()) {
                        JsonObject b = json.getAsJsonObject("bonus");
                        m.bonus.item = b.has("id") ? b.get("id").getAsString() : "";
                        m.bonus.count = b.has("count") ? b.get("count").getAsInt() : 1;
                    }
                    m.bonusChance = json.has("bonus_chance") ? Math.round(json.get("bonus_chance").getAsFloat() * 100) : 100;
                    m.energy = json.has("energy") ? json.get("energy").getAsInt() : 0;
                    m.ticks = json.has("ticks") ? json.get("ticks").getAsInt() : 0;
                    m.weight = json.has("weight") ? json.get("weight").getAsInt() : 1;
                    m.min = json.has("min") ? json.get("min").getAsInt() : 1;
                    m.mode = json.has("mode") ? json.get("mode").getAsString() : "";
                    m.chance = json.has("chance") ? Math.round(json.get("chance").getAsFloat() * 100) : 100;
                }
            }
            JsonElement res = json.get("result");
            if (res != null && res.isJsonObject()) {
                JsonObject r = res.getAsJsonObject();
                m.out.item = r.has("id") ? r.get("id").getAsString() : r.has("item") ? r.get("item").getAsString() : "";
                m.out.count = r.has("count") ? r.get("count").getAsInt() : 1;
            } else if (res != null && res.isJsonPrimitive()) {
                m.out.item = res.getAsString();
            }
        } catch (RuntimeException e) {
            return null;
        }
        return m;
    }

    private static Ing ingOf(@Nullable JsonElement el, boolean sized) {
        Ing ing = new Ing();
        if (el == null || el.isJsonNull()) return ing;
        if (el.isJsonObject()) {
            JsonObject o = el.getAsJsonObject();
            if (sized && o.has("count")) ing.count = Math.max(1, o.get("count").getAsInt());
            if (o.has("type")) {
                ing.raw = o.deepCopy();
                if (sized) ing.raw.getAsJsonObject().remove("count");
            } else if (o.has("item")) {
                ing.item = o.get("item").getAsString();
            } else if (o.has("tag")) {
                ing.tag = o.get("tag").getAsString();
            } else {
                ing.raw = o.deepCopy();
            }
        } else {
            ing.raw = el.deepCopy();
        }
        return ing;
    }

    // ---------------------------------------------------------------- campos → JSON

    /** Monta a receita; {@code null} se faltar entrada ou resultado (a mensagem explica). */
    @Nullable
    public JsonObject toJson() {
        if (tab.kind != null) return processJson();
        if (out.item.isEmpty()) return null;
        JsonObject json = extra.deepCopy();
        for (String k : new String[]{"pattern", "key", "ingredients", "ingredient", "result", "ticks", "energy",
                "fluid", "research", "tier", "weight", "cookingtime", "experience"}) {
            json.remove(k);
        }
        switch (tab) {
            case CRAFTING -> {
                if (shaped) {
                    if (!shapedInto(json)) return null;
                    json.addProperty("type", "minecraft:crafting_shaped");
                } else {
                    JsonArray ings = new JsonArray();
                    for (int i = 0; i < 9; i++) if (!in[i].isEmpty()) ings.add(ingJson(in[i], false));
                    if (ings.isEmpty()) return null;
                    json.addProperty("type", "minecraft:crafting_shapeless");
                    json.add("ingredients", ings);
                }
                if (!json.has("category")) json.addProperty("category", "misc");
            }
            case SMELTING -> {
                if (in[0].isEmpty()) return null;
                json.addProperty("type", "minecraft:smelting");
                json.add("ingredient", ingJson(in[0], false));
                json.addProperty("cookingtime", Math.max(1, cookTime));
                json.addProperty("experience", xp);
                if (!json.has("category")) json.addProperty("category", "misc");
            }
            case ADVANCED, ASSEMBLY -> {
                JsonArray ings = new JsonArray();
                for (int i = 0; i < 4; i++) if (!in[i].isEmpty()) ings.add(ingJson(in[i], true));
                if (ings.isEmpty()) return null;
                json.addProperty("type", tab == Tab.ADVANCED ? "golemmancy:advanced_crafting" : "golemmancy:golem_assembly");
                json.add("ingredients", ings);
                json.addProperty("ticks", Math.max(1, ticks));
                if (tab == Tab.ADVANCED) {
                    if (!fluid.isEmpty() && fluidAmount > 0) {
                        JsonObject f = new JsonObject();
                        f.addProperty("id", fluid);
                        f.addProperty("amount", fluidAmount);
                        json.add("fluid", f);
                    }
                    if (energy > 0) json.addProperty("energy", energy);
                    if (!research.isEmpty()) json.addProperty("research", research);
                }
            }
            case MINING -> {
                json.addProperty("type", "golemmancy:mining");
                json.addProperty("tier", tier);
                json.addProperty("weight", Math.max(1, weight));
            }
        }
        JsonObject res = new JsonObject();
        res.addProperty("id", out.item);
        if (out.count > 1) res.addProperty("count", out.count);
        json.add("result", res);
        return json;
    }

    /** Processo de estrutura: só os campos que a aba usa. */
    @Nullable
    private JsonObject processJson() {
        JsonObject json = extra.deepCopy();
        for (String k : new String[]{"ingredients", "fluid", "result", "fluid_result", "bonus", "bonus_chance",
                "energy", "ticks", "weight", "min", "mode", "chance"}) {
            json.remove(k);
        }
        json.addProperty("type", "golemmancy:" + tab.kind.id);
        if (tab.inputs > 0) {
            JsonArray ings = new JsonArray();
            for (int i = 0; i < tab.inputs; i++) if (!in[i].isEmpty()) ings.add(ingJson(in[i], true));
            if (ings.isEmpty()) return null;
            json.add("ingredients", ings);
        }
        if (tab.has(FLUID_IN) && !fluid.isEmpty() && fluidAmount > 0) json.add("fluid", fluidJson(fluid, fluidAmount));
        if (tab.has(FLUID_OUT)) {
            if (fluidOut.isEmpty() || fluidOutAmount <= 0) return null;
            json.add("fluid_result", fluidJson(fluidOut, fluidOutAmount));
        }
        if (tab.has(RESULT)) {
            if (out.item.isEmpty()) return null;
            JsonObject res = new JsonObject();
            res.addProperty("id", out.item);
            if (out.count > 1) res.addProperty("count", out.count);
            json.add("result", res);
        }
        if (tab.has(BONUS) && !bonus.item.isEmpty()) {
            JsonObject b = new JsonObject();
            b.addProperty("id", bonus.item);
            if (bonus.count > 1) b.addProperty("count", bonus.count);
            json.add("bonus", b);
            if (bonusChance < 100) json.addProperty("bonus_chance", Math.max(0, bonusChance) / 100F);
        }
        if (tab.has(ENERGY) && energy > 0) json.addProperty("energy", energy);
        if (tab.has(TICKS) && ticks > 0) json.addProperty("ticks", ticks);
        if (tab.has(WEIGHT)) {
            json.addProperty("weight", Math.max(1, weight));
            if (min != 1) json.addProperty("min", Math.max(1, min));
        }
        if (tab.has(MODE) && !mode.isEmpty()) json.addProperty("mode", mode);
        if (tab.has(CHANCE)) {
            if (chance < 100) json.addProperty("chance", Math.max(0, chance) / 100F);
            if (min != 1) json.addProperty("min", Math.max(1, min));
        }
        return json;
    }

    private static JsonObject fluidJson(String id, int amount) {
        JsonObject f = new JsonObject();
        f.addProperty("id", id);
        f.addProperty("amount", amount);
        return f;
    }

    static Component fluidName(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null) return Component.literal(id);
        var fluid = BuiltInRegistries.FLUID.get(rl);
        return fluid.getFluidType().getDescription();
    }

    private boolean shapedInto(JsonObject json) {
        int minR = 3, maxR = -1, minC = 3, maxC = -1;
        for (int i = 0; i < 9; i++) {
            if (in[i].isEmpty()) continue;
            minR = Math.min(minR, i / 3);
            maxR = Math.max(maxR, i / 3);
            minC = Math.min(minC, i % 3);
            maxC = Math.max(maxC, i % 3);
        }
        if (maxR < 0) return false;
        Map<String, Character> letters = new LinkedHashMap<>();
        Map<Character, JsonElement> keys = new LinkedHashMap<>();
        JsonArray pattern = new JsonArray();
        for (int r = minR; r <= maxR; r++) {
            StringBuilder line = new StringBuilder();
            for (int c = minC; c <= maxC; c++) {
                Ing ing = in[r * 3 + c];
                if (ing.isEmpty()) {
                    line.append(' ');
                } else {
                    JsonElement j = ingJson(ing, false);
                    char ch = letters.computeIfAbsent(j.toString(), k -> (char) ('A' + letters.size()));
                    keys.putIfAbsent(ch, j);
                    line.append(ch);
                }
            }
            pattern.add(line.toString());
        }
        JsonObject key = new JsonObject();
        keys.forEach((ch, j) -> key.add(String.valueOf(ch), j));
        json.add("pattern", pattern);
        json.add("key", key);
        return true;
    }

    private static JsonElement ingJson(Ing ing, boolean sized) {
        JsonElement el;
        if (!ing.item.isEmpty()) {
            JsonObject o = new JsonObject();
            o.addProperty("item", ing.item);
            el = o;
        } else if (!ing.tag.isEmpty()) {
            JsonObject o = new JsonObject();
            o.addProperty("tag", ing.tag);
            el = o;
        } else {
            el = ing.raw == null ? new JsonObject() : ing.raw.deepCopy();
        }
        if (sized && el.isJsonObject()) el.getAsJsonObject().addProperty("count", Math.max(1, ing.count));
        return el;
    }
}
