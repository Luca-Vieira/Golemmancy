package com.golemmancy.dev;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;

import javax.annotation.Nullable;

import com.golemmancy.Golemmancy;
import com.golemmancy.item.GolemAwakening;
import com.golemmancy.item.GolemPartItem;
import com.golemmancy.progress.ProgressMilestones;
import com.golemmancy.registry.ModDataMaps;
import com.golemmancy.research.ResearchNodes;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.Resource;

/**
 * Página "Progressão" do {@code /golemmancy dev}: edita os arquivos de dados da progressão (projetos de pesquisa,
 * objetivos do Livro, números das peças e multiplicadores dos golems). Grava no mesmo pacote do desenvolvedor das
 * receitas ({@code config/golemmancy/datapack}), por cima dos arquivos do mod, e recarrega os dados.
 *
 * <ul>
 *   <li>Pesquisa e objetivos: um arquivo por entrada ({@code data/golemmancy/<pasta>/<id>.json}).</li>
 *   <li>Peças e golems: mapas de dados; o arquivo do desenvolvedor guarda só as entradas mudadas
 *       ({@code "replace": false}, o resto vem do mod).</li>
 * </ul>
 */
public final class DevData {
    public static final String ORIGINAL = "";
    public static final String CHANGED = "changed";
    public static final String NEW = "new";

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Gson COMPACT = new GsonBuilder().disableHtmlEscaping().create();

    /** As abas. {@code folder}: pasta de arquivos; {@code dataMap}: caminho do mapa de dados. */
    public enum Tab {
        RESEARCH("research", ResearchNodes.NODE_FOLDER, null),
        PROGRESS("progress", ProgressMilestones.FOLDER, null),
        PARTS("parts", null, "data_maps/item/part_stats.json"),
        GOLEMS("golems", null, "data_maps/entity_type/golem_speed.json");

        public final String key;
        @Nullable public final String folder;
        @Nullable public final String dataMap;

        Tab(String key, @Nullable String folder, @Nullable String dataMap) {
            this.key = key;
            this.folder = folder;
            this.dataMap = dataMap;
        }

        public boolean canCreate() {
            return folder != null;
        }

        @Nullable
        public static Tab byKey(String key) {
            for (Tab t : values()) if (t.key.equals(key)) return t;
            return null;
        }
    }

    /** Uma entrada: aba, id, situação, JSON atual e o JSON original do mod (vazio se for nova). */
    public record Entry(String tab, String id, String status, String json, String original) {
        public static final StreamCodec<RegistryFriendlyByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, Entry::tab,
                ByteBufCodecs.STRING_UTF8, Entry::id,
                ByteBufCodecs.STRING_UTF8, Entry::status,
                ByteBufCodecs.stringUtf8(65536), Entry::json,
                ByteBufCodecs.stringUtf8(65536), Entry::original,
                Entry::new);
    }

    private DevData() {}

    // ---------------------------------------------------------------- leitura

    public static List<Entry> entries(MinecraftServer server) {
        List<Entry> out = new ArrayList<>();
        for (Tab tab : Tab.values()) {
            if (tab.folder != null) folderEntries(server, tab, out);
            else mapEntries(server, tab, out);
        }
        return out;
    }

    private static void folderEntries(MinecraftServer server, Tab tab, List<Entry> out) {
        Map<ResourceLocation, List<Resource>> stacks = new TreeMap<>(server.getResourceManager()
                .listResourceStacks(tab.folder, f -> f.getPath().endsWith(".json")));
        stacks.forEach((file, stack) -> {
            String path = file.getPath().substring(tab.folder.length() + 1).replaceFirst("\\.json$", "");
            String id = file.getNamespace() + ":" + path;
            JsonObject current = null;
            JsonObject original = null;
            for (Resource r : stack) {
                JsonObject json = read(r);
                if (json == null) continue;
                current = json;
                if (!DevRecipes.PACK_ID.equals(r.sourcePackId())) original = json;
            }
            if (current == null) return;
            String status = original == null ? NEW : current.equals(original) ? ORIGINAL : CHANGED;
            out.add(new Entry(tab.key, id, status, COMPACT.toJson(current), original == null ? "" : COMPACT.toJson(original)));
        });
    }

    private static void mapEntries(MinecraftServer server, Tab tab, List<Entry> out) {
        JsonObject original = new JsonObject();
        JsonObject dev = new JsonObject();
        for (Resource r : server.getResourceManager().getResourceStack(Golemmancy.id(tab.dataMap))) {
            JsonObject json = read(r);
            if (json == null || !json.has("values")) continue;
            JsonObject target = DevRecipes.PACK_ID.equals(r.sourcePackId()) ? dev : original;
            json.getAsJsonObject("values").entrySet().forEach(e -> target.add(e.getKey(), e.getValue()));
        }
        for (String id : mapIds(tab)) {
            JsonElement orig = original.has(id) ? original.get(id) : new JsonObject();
            JsonElement cur = dev.has(id) ? dev.get(id) : orig;
            String status = dev.has(id) ? CHANGED : ORIGINAL;
            out.add(new Entry(tab.key, id, status, COMPACT.toJson(cur), COMPACT.toJson(orig)));
        }
    }

    /** Tudo o que o mapa de dados pode ter: todas as peças, ou todos os golems. */
    private static List<String> mapIds(Tab tab) {
        List<String> ids = new ArrayList<>();
        if (tab == Tab.PARTS) {
            for (var item : BuiltInRegistries.ITEM) {
                if (item instanceof GolemPartItem) ids.add(BuiltInRegistries.ITEM.getKey(item).toString());
            }
        } else {
            for (var type : GolemAwakening.GOLEMS) ids.add(BuiltInRegistries.ENTITY_TYPE.getKey(type.get()).toString());
        }
        return ids;
    }

    @Nullable
    private static JsonObject read(Resource r) {
        try (Reader reader = r.openAsReader()) {
            JsonElement e = JsonParser.parseReader(reader);
            return e.isJsonObject() ? e.getAsJsonObject() : null;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    // ---------------------------------------------------------------- gravação

    /** Confere e grava; {@code done} recebe a mensagem (na hora, se deu erro, ou depois de recarregar). */
    public static void save(MinecraftServer server, String tabKey, String rawId, String jsonText, Consumer<Component> done) {
        Tab tab = Tab.byKey(tabKey);
        ResourceLocation id = ResourceLocation.tryParse(rawId.contains(":") ? rawId : Golemmancy.MODID + ":" + rawId);
        if (tab == null || id == null || id.getPath().isEmpty()) {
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
        String error = validate(tab, id, json);
        if (error != null) {
            done.accept(Component.translatable("golemmancy.dev.recipe.err_invalid", error));
            return;
        }
        try {
            if (tab.folder != null) writeJson(fileOf(tab, id), json);
            else editMap(tab, id.toString(), json);
        } catch (IOException e) {
            done.accept(Component.translatable("golemmancy.dev.recipe.err_io", e.getMessage()));
            return;
        }
        reload(server, () -> done.accept(Component.translatable("golemmancy.dev.data.saved", id.toString())));
    }

    /** Volta ao original do mod (ou apaga uma entrada nova). */
    public static void restore(MinecraftServer server, String tabKey, String rawId, Consumer<Component> done) {
        Tab tab = Tab.byKey(tabKey);
        ResourceLocation id = ResourceLocation.tryParse(rawId);
        try {
            boolean changed = tab != null && id != null
                    && (tab.folder != null ? Files.deleteIfExists(fileOf(tab, id)) : editMap(tab, id.toString(), null));
            if (!changed) {
                done.accept(Component.translatable("golemmancy.dev.recipe.err_missing", rawId));
                return;
            }
        } catch (IOException e) {
            done.accept(Component.translatable("golemmancy.dev.recipe.err_io", e.getMessage()));
            return;
        }
        reload(server, () -> done.accept(Component.translatable("golemmancy.dev.recipe.restored", rawId)));
    }

    /** Erro de leitura, ou {@code null} se o arquivo está certo. */
    @Nullable
    public static String validate(Tab tab, ResourceLocation id, JsonObject json) {
        try {
            switch (tab) {
                case RESEARCH -> {
                    ResearchNodes.Node node = ResearchNodes.parseNode(id.getPath(), json);
                    if (ResearchNodes.branch(node.branchId()) == null) return "ramo desconhecido: " + node.branchId();
                }
                case PROGRESS -> ProgressMilestones.parse(id.getPath(), json);
                case PARTS -> {
                    if (!(BuiltInRegistries.ITEM.get(id) instanceof GolemPartItem)) return "não é uma peça: " + id;
                    return codecError(ModDataMaps.PART_STATS_CODEC, json);
                }
                case GOLEMS -> {
                    if (!BuiltInRegistries.ENTITY_TYPE.containsKey(id)) return "golem desconhecido: " + id;
                    return codecError(ModDataMaps.GOLEM_SPEED_CODEC, json);
                }
            }
            return null;
        } catch (RuntimeException e) {
            return e.getMessage() == null ? e.toString() : e.getMessage();
        }
    }

    @Nullable
    private static <T> String codecError(Codec<T> codec, JsonObject json) {
        return codec.parse(JsonOps.INSTANCE, json).error().map(e -> e.message()).orElse(null);
    }

    private static Path fileOf(Tab tab, ResourceLocation id) {
        Path p = DevRecipes.packRoot().resolve("data").resolve(id.getNamespace()).resolve(tab.folder);
        for (String part : id.getPath().split("/")) p = p.resolve(part);
        return p.resolveSibling(p.getFileName() + ".json");
    }

    /** Muda uma entrada do mapa de dados do desenvolvedor ({@code value} nulo = tira). Devolve se mudou algo. */
    private static boolean editMap(Tab tab, String id, @Nullable JsonObject value) throws IOException {
        Path file = DevRecipes.packRoot().resolve("data").resolve(Golemmancy.MODID);
        for (String part : tab.dataMap.split("/")) file = file.resolve(part);
        JsonObject root = new JsonObject();
        if (Files.exists(file)) {
            try (Reader r = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                root = JsonParser.parseReader(r).getAsJsonObject();
            } catch (RuntimeException e) {
                root = new JsonObject();
            }
        }
        JsonObject values = root.has("values") ? root.getAsJsonObject("values") : new JsonObject();
        boolean changed;
        if (value == null) {
            changed = values.remove(id) != null;
        } else {
            values.add(id, value);
            changed = true;
        }
        root.addProperty("replace", false);
        root.add("values", values);
        if (values.isEmpty()) Files.deleteIfExists(file);
        else writeJson(file, root);
        return changed;
    }

    private static void writeJson(Path file, JsonObject json) throws IOException {
        Files.createDirectories(file.getParent());
        try (Writer w = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            GSON.toJson(json, w);
        }
    }

    private static void reload(MinecraftServer server, Runnable then) {
        server.reloadResources(server.getPackRepository().getSelectedIds()).whenComplete((v, e) -> {
            if (e != null) Golemmancy.LOGGER.error("Falha ao recarregar os dados: {}", e.toString());
            server.execute(then);
        });
    }
}
