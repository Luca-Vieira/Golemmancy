package com.golemmancy.dev;

import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.RegistryFriendlyByteBuf;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.server.packs.resources.Resource;
import javax.annotation.Nullable;
import java.util.function.Consumer;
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
 * Receitas mexidas pela interface de desenvolvedor.
 *
 * <p>Ficam em {@code config/golemmancy/datapack}, um pacote de dados sempre ligado (em todos os mundos), por cima
 * dos dados do mod. Cada receita é um arquivo comum do Minecraft:
 * <ul>
 *   <li><b>alterada:</b> mesmo caminho de uma receita do mod (ex.: {@code data/golemmancy/recipe/basket.json});
 *       substitui a original;</li>
 *   <li><b>desativada:</b> cópia da original com a condição {@code neoforge:false} (o jogo ignora a receita);</li>
 *   <li><b>nova:</b> em {@code data/golemmancy_dev/recipe/<nome>.json}.</li>
 * </ul>
 * "Restaurar" apaga o arquivo e a original volta. Toda receita é conferida pelo próprio leitor de receitas do
 * Minecraft antes de ser gravada.
 */
public final class DevRecipes {
    public static final String NAMESPACE = "golemmancy_dev";
    /** Formato de pacote de dados do Minecraft 1.21.1. */
    private static final int PACK_FORMAT = 48;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    public static final String PACK_ID = "golemmancy_dev";
    public static final String CHANGED = "changed";
    public static final String DISABLED = "disabled";
    public static final String NEW = "new";
    private static final Gson COMPACT = new GsonBuilder().disableHtmlEscaping().create();

    /**
     * Uma receita para o editor: id, situação ({@link #CHANGED}, {@link #DISABLED}, {@link #NEW} ou vazio para a
     * original intacta) e o JSON. O JSON sai do servidor porque o cliente recebe as receitas sem as etiquetas
     * (#planks vira uma lista de itens) e sem o desenho das receitas com forma.
     */
    public record Entry(String id, String status, String json) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, Entry::id,
                ByteBufCodecs.STRING_UTF8, Entry::status,
                ByteBufCodecs.stringUtf8(262144), Entry::json,
                Entry::new);
    }

    /** Todas as receitas do mod e as do desenvolvedor, em JSON, com a situação de cada uma. */
    public static List<Entry> recipes(MinecraftServer server) {
        Map<String, Entry> byId = new java.util.LinkedHashMap<>();
        for (Entry e : state(server)) byId.put(e.id(), e);
        var ops = RegistryOps.create(JsonOps.INSTANCE, server.registryAccess());
        List<Entry> out = new ArrayList<>();
        for (var holder : server.getRecipeManager().getRecipes()) {
            String ns = holder.id().getNamespace();
            if (!ns.equals(Golemmancy.MODID) && !ns.equals(NAMESPACE)) continue;
            var json = Recipe.CODEC.encodeStart(ops, holder.value()).result().orElse(null);
            if (json == null) continue;
            Entry e = byId.remove(holder.id().toString());
            out.add(new Entry(holder.id().toString(), e == null ? "" : e.status(), COMPACT.toJson(json)));
        }
        // Desativadas não estão no jogo: vão com a original.
        for (Entry e : byId.values()) if (e.status().equals(DISABLED) && !e.json().isEmpty()) out.add(e);
        return out;
    }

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
        PackLocationInfo info = new PackLocationInfo(PACK_ID, Component.literal("Golemmancy (dev)"),
                PackSource.BUILT_IN, Optional.empty());
        Pack pack = Pack.readMetaAndCreate(info, new PathPackResources.PathResourcesSupplier(root),
                PackType.SERVER_DATA, new PackSelectionConfig(true, Pack.Position.TOP, false));
        if (pack != null) event.addRepositorySource(consumer -> consumer.accept(pack));
    }

    // ---------------------------------------------------------------- situação das receitas mexidas

    /** Todas as receitas do pacote do desenvolvedor, com a situação de cada uma. */
    public static List<Entry> state(MinecraftServer server) {
        List<Entry> out = new ArrayList<>();
        Path data = packRoot().resolve("data");
        if (!Files.isDirectory(data)) return out;
        try (Stream<Path> files = Files.walk(data)) {
            for (Path file : (Iterable<Path>) files.filter(f -> f.toString().endsWith(".json"))::iterator) {
                Path rel = data.relativize(file);
                if (rel.getNameCount() < 3 || !rel.getName(1).toString().equals("recipe")) continue;
                String ns = rel.getName(0).toString();
                String path = rel.subpath(2, rel.getNameCount()).toString().replace('\\', '/').replaceFirst("\\.json$", "");
                ResourceLocation id = ResourceLocation.tryBuild(ns, path);
                if (id == null) continue;
                JsonObject json = read(file);
                JsonObject original = original(server, id);
                if (json != null && isDisabled(json)) {
                    out.add(new Entry(id.toString(), DISABLED, original == null ? "" : COMPACT.toJson(original)));
                } else {
                    out.add(new Entry(id.toString(), original != null ? CHANGED : NEW, ""));
                }
            }
        } catch (IOException e) {
            Golemmancy.LOGGER.warn("Não deu para ler {}: {}", data, e.toString());
        }
        out.sort(java.util.Comparator.comparing(Entry::id));
        return out;
    }

    /** A receita como está nos dados do mod (ou de outro pacote), ignorando o pacote do desenvolvedor. */
    @Nullable
    public static JsonObject original(MinecraftServer server, ResourceLocation id) {
        ResourceLocation file = id.withPath(p -> "recipe/" + p + ".json");
        JsonObject found = null;
        for (Resource resource : server.getResourceManager().getResourceStack(file)) {
            if (PACK_ID.equals(resource.sourcePackId())) continue;
            try (Reader r = resource.openAsReader()) {
                found = JsonParser.parseReader(r).getAsJsonObject();
            } catch (IOException | RuntimeException ignored) {
                // pacote estragado: fica com a anterior
            }
        }
        return found;
    }

    private static boolean isDisabled(JsonObject json) {
        if (!json.has("neoforge:conditions")) return false;
        for (JsonElement c : json.getAsJsonArray("neoforge:conditions")) {
            if (c.isJsonObject() && "neoforge:false".equals(c.getAsJsonObject().get("type").getAsString())) return true;
        }
        return false;
    }

    @Nullable
    private static JsonObject read(Path file) {
        try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(r).getAsJsonObject();
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    private static Path fileOf(ResourceLocation id) {
        Path p = packRoot().resolve("data").resolve(id.getNamespace()).resolve("recipe");
        for (String part : id.getPath().split("/")) p = p.resolve(part);
        return p.resolveSibling(p.getFileName() + ".json");
    }

    // ---------------------------------------------------------------- salvar, desativar, restaurar

    /** Nome de arquivo seguro: letras minúsculas, números, _ e -. */
    public static String cleanId(String raw) {
        String id = raw.toLowerCase(Locale.ROOT).trim().replace(' ', '_').replaceAll("[^a-z0-9_\\-]", "");
        return id.length() > 64 ? id.substring(0, 64) : id;
    }

    /**
     * Confere a receita com o leitor do Minecraft e grava. {@code done} recebe a mensagem: na hora, se deu erro,
     * ou depois de recarregar os dados, se gravou.
     */
    public static void save(MinecraftServer server, String rawId, String jsonText, Consumer<Component> done) {
        ResourceLocation id = ResourceLocation.tryParse(rawId);
        if (id == null || id.getPath().isEmpty()) {
            done.accept(Component.translatable("golemmancy.dev.recipe.err_name"));
            return;
        }
        JsonObject json;
        try {
            json = JsonParser.parseString(jsonText).getAsJsonObject();
        } catch (RuntimeException e) {
            done.accept(Component.translatable("golemmancy.dev.recipe.err_invalid", e.getMessage()));
            return;
        }
        json.remove("neoforge:conditions");
        String error = validate(server, json);
        if (error != null) {
            done.accept(Component.translatable("golemmancy.dev.recipe.err_invalid", error));
            return;
        }
        if (!write(id, json, done)) return;
        reload(server, () -> done.accept(Component.translatable("golemmancy.dev.recipe.saved", id.toString())));
    }

    /** Desliga uma receita do mod (grava a cópia com a condição neoforge:false). */
    public static void disable(MinecraftServer server, String rawId, Consumer<Component> done) {
        ResourceLocation id = ResourceLocation.tryParse(rawId);
        JsonObject original = id == null ? null : original(server, id);
        if (original == null) {
            done.accept(Component.translatable("golemmancy.dev.recipe.err_not_original", rawId));
            return;
        }
        JsonObject json = original.deepCopy();
        JsonArray conditions = new JsonArray();
        JsonObject off = new JsonObject();
        off.addProperty("type", "neoforge:false");
        conditions.add(off);
        json.add("neoforge:conditions", conditions);
        if (!write(id, json, done)) return;
        reload(server, () -> done.accept(Component.translatable("golemmancy.dev.recipe.disabled", id.toString())));
    }

    /** Apaga o arquivo do desenvolvedor: uma receita do mod volta a ser a original; uma nova some. */
    public static void restore(MinecraftServer server, String rawId, Consumer<Component> done) {
        ResourceLocation id = ResourceLocation.tryParse(rawId);
        try {
            if (id == null || !Files.deleteIfExists(fileOf(id))) {
                done.accept(Component.translatable("golemmancy.dev.recipe.err_missing", rawId));
                return;
            }
        } catch (IOException e) {
            done.accept(Component.translatable("golemmancy.dev.recipe.err_io", e.getMessage()));
            return;
        }
        reload(server, () -> done.accept(Component.translatable("golemmancy.dev.recipe.restored", id.toString())));
    }

    /** Erro do leitor de receitas, ou {@code null} se a receita é válida. */
    @Nullable
    public static String validate(MinecraftServer server, JsonObject json) {
        try {
            var result = Recipe.CODEC.parse(RegistryOps.create(JsonOps.INSTANCE, server.registryAccess()), json);
            return result.error().map(e -> e.message()).orElse(null);
        } catch (RuntimeException e) {
            return e.toString();
        }
    }

    private static boolean write(ResourceLocation id, JsonObject json, Consumer<Component> done) {
        try {
            Path file = fileOf(id);
            Files.createDirectories(file.getParent());
            try (Writer w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                GSON.toJson(json, w);
            }
            return true;
        } catch (IOException e) {
            done.accept(Component.translatable("golemmancy.dev.recipe.err_io", e.getMessage()));
            return false;
        }
    }

    /** Recarrega os dados do mundo (o mesmo que /reload); {@code then} roda no servidor quando terminar. */
    private static void reload(MinecraftServer server, Runnable then) {
        server.reloadResources(server.getPackRepository().getSelectedIds()).whenComplete((v, e) -> {
            if (e != null) Golemmancy.LOGGER.error("Falha ao recarregar as receitas: {}", e.toString());
            server.execute(then);
        });
    }
}
