package com.golemmancy.dev;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import com.golemmancy.Golemmancy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackSelectionConfig;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.event.AddPackFindersEvent;

/**
 * Receitas criadas pela interface de desenvolvedor.
 *
 * <p>Ficam em {@code config/golemmancy/datapack}, um pacote de dados sempre ligado (em todos os mundos). Cada
 * receita é um arquivo comum do Minecraft em {@code data/golemmancy_dev/recipe/<nome>.json}: dá para editar à mão,
 * copiar para um modpack ou apagar. Uma receita com o mesmo caminho de uma do mod (ex.:
 * {@code data/golemmancy/recipe/straw_hat.json}) substitui a original.
 */
public final class DevRecipes {
    public static final String NAMESPACE = "golemmancy_dev";
    /** Formato de pacote de dados do Minecraft 1.21.1. */
    private static final int PACK_FORMAT = 48;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    /** Tipos que o editor sabe montar. */
    public static final List<String> TYPES = List.of("shaped", "shapeless", "smelting");

    private DevRecipes() {}

    public static Path packRoot() {
        return FMLPaths.CONFIGDIR.get().resolve("golemmancy").resolve("datapack");
    }

    private static Path recipeDir() {
        return packRoot().resolve("data").resolve(NAMESPACE).resolve("recipe");
    }

    // ---------------------------------------------------------------- pacote sempre ligado

    public static void onAddPackFinders(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.SERVER_DATA) return;
        Path root = packRoot();
        try {
            Files.createDirectories(recipeDir());
            Path meta = root.resolve("pack.mcmeta");
            if (!Files.exists(meta)) {
                Files.writeString(meta, "{\n  \"pack\": {\n    \"pack_format\": " + PACK_FORMAT
                        + ",\n    \"description\": \"Golemmancy: receitas e ajustes do desenvolvedor\"\n  }\n}\n",
                        StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            Golemmancy.LOGGER.error("Não deu para criar a pasta de receitas do desenvolvedor: {}", e.toString());
            return;
        }
        PackLocationInfo info = new PackLocationInfo("golemmancy_dev", Component.literal("Golemmancy (dev)"),
                PackSource.BUILT_IN, Optional.empty());
        Pack pack = Pack.readMetaAndCreate(info, new PathPackResources.PathResourcesSupplier(root),
                PackType.SERVER_DATA, new PackSelectionConfig(true, Pack.Position.TOP, false));
        if (pack != null) event.addRepositorySource(consumer -> consumer.accept(pack));
    }

    // ---------------------------------------------------------------- lista, salvar, abrir, apagar

    /** Nomes das receitas salvas (sem a extensão). */
    public static List<String> list() {
        List<String> out = new ArrayList<>();
        Path dir = recipeDir();
        if (!Files.isDirectory(dir)) return out;
        try (Stream<Path> files = Files.list(dir)) {
            files.filter(p -> p.getFileName().toString().endsWith(".json"))
                    .map(p -> p.getFileName().toString().replaceFirst("\\.json$", ""))
                    .sorted().forEach(out::add);
        } catch (IOException e) {
            Golemmancy.LOGGER.warn("Não deu para listar {}: {}", dir, e.toString());
        }
        return out;
    }

    /** Nome de arquivo seguro: letras minúsculas, números, _ e -. */
    public static String cleanId(String raw) {
        String id = raw.toLowerCase(Locale.ROOT).trim().replace(' ', '_').replaceAll("[^a-z0-9_\\-]", "");
        return id.length() > 64 ? id.substring(0, 64) : id;
    }

    /**
     * Monta a receita a partir dos espaços do editor (0–8 = grade 3×3, 9 = resultado) e grava o arquivo.
     * Devolve a mensagem para a tela (erro ou sucesso).
     */
    public static Component save(MinecraftServer server, Container grid, String type, String rawId) {
        String id = cleanId(rawId);
        if (id.isEmpty()) return Component.translatable("golemmancy.dev.recipe.err_name");
        if (!TYPES.contains(type)) return Component.translatable("golemmancy.dev.recipe.err_type");
        ItemStack result = grid.getItem(9);
        if (result.isEmpty()) return Component.translatable("golemmancy.dev.recipe.err_result");
        JsonObject json;
        switch (type) {
            case "shaped" -> json = shaped(grid);
            case "shapeless" -> json = shapeless(grid);
            default -> json = smelting(grid);
        }
        if (json == null) return Component.translatable("golemmancy.dev.recipe.err_empty");
        JsonObject res = new JsonObject();
        res.addProperty("id", itemId(result));
        if (result.getCount() > 1 && !type.equals("smelting")) res.addProperty("count", result.getCount());
        json.add("result", res);
        try {
            Files.createDirectories(recipeDir());
            try (Writer w = Files.newBufferedWriter(recipeDir().resolve(id + ".json"), StandardCharsets.UTF_8)) {
                GSON.toJson(json, w);
            }
        } catch (IOException e) {
            return Component.translatable("golemmancy.dev.recipe.err_io", e.getMessage());
        }
        reload(server);
        return Component.translatable("golemmancy.dev.recipe.saved", NAMESPACE + ":" + id);
    }

    /** Coloca uma receita salva de volta nos espaços do editor; devolve o tipo, ou {@code null} se não deu. */
    public static String load(Container grid, String rawId) {
        Path file = recipeDir().resolve(cleanId(rawId) + ".json");
        if (!Files.exists(file)) return null;
        JsonObject json;
        try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            json = JsonParser.parseReader(r).getAsJsonObject();
        } catch (IOException | RuntimeException e) {
            return null;
        }
        for (int i = 0; i < 10; i++) grid.setItem(i, ItemStack.EMPTY);
        String type = json.has("type") ? json.get("type").getAsString().replace("minecraft:", "") : "";
        switch (type) {
            case "crafting_shaped" -> {
                JsonObject key = json.getAsJsonObject("key");
                JsonArray pattern = json.getAsJsonArray("pattern");
                for (int row = 0; row < Math.min(3, pattern.size()); row++) {
                    String line = pattern.get(row).getAsString();
                    for (int col = 0; col < Math.min(3, line.length()); col++) {
                        String c = String.valueOf(line.charAt(col));
                        if (key.has(c)) grid.setItem(row * 3 + col, stackOf(key.get(c)));
                    }
                }
                type = "shaped";
            }
            case "crafting_shapeless" -> {
                JsonArray ings = json.getAsJsonArray("ingredients");
                for (int i = 0; i < Math.min(9, ings.size()); i++) grid.setItem(i, stackOf(ings.get(i)));
                type = "shapeless";
            }
            case "smelting" -> {
                grid.setItem(4, stackOf(json.get("ingredient")));
                type = "smelting";
            }
            default -> {
                return null;
            }
        }
        JsonObject res = json.getAsJsonObject("result");
        ItemStack out = stackOf(res);
        if (res != null && res.has("count")) out.setCount(Math.max(1, res.get("count").getAsInt()));
        grid.setItem(9, out);
        return type;
    }

    public static Component delete(MinecraftServer server, String rawId) {
        String id = cleanId(rawId);
        try {
            if (!Files.deleteIfExists(recipeDir().resolve(id + ".json"))) {
                return Component.translatable("golemmancy.dev.recipe.err_missing", id);
            }
        } catch (IOException e) {
            return Component.translatable("golemmancy.dev.recipe.err_io", e.getMessage());
        }
        reload(server);
        return Component.translatable("golemmancy.dev.recipe.deleted", id);
    }

    /** Recarrega os dados do mundo (o mesmo que /reload), para a receita valer na hora. */
    private static void reload(MinecraftServer server) {
        server.reloadResources(server.getPackRepository().getSelectedIds()).exceptionally(e -> {
            Golemmancy.LOGGER.error("Falha ao recarregar as receitas: {}", e.toString());
            return null;
        });
    }

    // ---------------------------------------------------------------- montagem do JSON

    private static JsonObject shaped(Container grid) {
        int minR = 3, maxR = -1, minC = 3, maxC = -1;
        for (int i = 0; i < 9; i++) {
            if (grid.getItem(i).isEmpty()) continue;
            minR = Math.min(minR, i / 3);
            maxR = Math.max(maxR, i / 3);
            minC = Math.min(minC, i % 3);
            maxC = Math.max(maxC, i % 3);
        }
        if (maxR < 0) return null;
        Map<String, Character> letters = new LinkedHashMap<>();
        JsonArray pattern = new JsonArray();
        for (int r = minR; r <= maxR; r++) {
            StringBuilder line = new StringBuilder();
            for (int c = minC; c <= maxC; c++) {
                ItemStack s = grid.getItem(r * 3 + c);
                if (s.isEmpty()) {
                    line.append(' ');
                } else {
                    char ch = letters.computeIfAbsent(itemId(s), k -> (char) ('A' + letters.size()));
                    line.append(ch);
                }
            }
            pattern.add(line.toString());
        }
        JsonObject key = new JsonObject();
        letters.forEach((item, ch) -> key.add(String.valueOf(ch), ingredient(item)));
        JsonObject json = new JsonObject();
        json.addProperty("type", "minecraft:crafting_shaped");
        json.addProperty("category", "misc");
        json.add("pattern", pattern);
        json.add("key", key);
        return json;
    }

    private static JsonObject shapeless(Container grid) {
        JsonArray ings = new JsonArray();
        for (int i = 0; i < 9; i++) {
            if (!grid.getItem(i).isEmpty()) ings.add(ingredient(itemId(grid.getItem(i))));
        }
        if (ings.isEmpty()) return null;
        JsonObject json = new JsonObject();
        json.addProperty("type", "minecraft:crafting_shapeless");
        json.addProperty("category", "misc");
        json.add("ingredients", ings);
        return json;
    }

    /** Fornalha: o primeiro item da grade é a entrada. */
    private static JsonObject smelting(Container grid) {
        for (int i = 0; i < 9; i++) {
            if (grid.getItem(i).isEmpty()) continue;
            JsonObject json = new JsonObject();
            json.addProperty("type", "minecraft:smelting");
            json.addProperty("category", "misc");
            json.add("ingredient", ingredient(itemId(grid.getItem(i))));
            json.addProperty("experience", 0.1);
            json.addProperty("cookingtime", 200);
            return json;
        }
        return null;
    }

    private static JsonObject ingredient(String item) {
        JsonObject o = new JsonObject();
        o.addProperty("item", item);
        return o;
    }

    private static String itemId(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    private static ItemStack stackOf(JsonElement el) {
        if (el == null || !el.isJsonObject()) return ItemStack.EMPTY;
        JsonObject o = el.getAsJsonObject();
        String id = o.has("item") ? o.get("item").getAsString() : o.has("id") ? o.get("id").getAsString() : null;
        if (id == null) return ItemStack.EMPTY;
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null) return ItemStack.EMPTY;
        var item = BuiltInRegistries.ITEM.get(rl);
        return item == Items.AIR ? ItemStack.EMPTY : new ItemStack(item);
    }
}
