package com.golemmancy.data;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;

import com.golemmancy.Golemmancy;
import com.golemmancy.network.JsonFolderPayload;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.neoforge.event.AddReloadListenerEvent;

/**
 * Pasta de arquivos JSON de dados ({@code data/<mod>/<pasta>/<nome>.json}) que também vai para o cliente.
 * Serve para o que o cliente precisa mostrar (Livro, Bancada de Pesquisa): o servidor lê os arquivos e manda o
 * texto deles ao entrar no mundo e a cada {@code /reload}; os dois lados montam as listas com o mesmo leitor.
 */
public final class SyncedJsonData extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new GsonBuilder().create();
    private static final Map<String, SyncedJsonData> FOLDERS = new LinkedHashMap<>();

    private final String folder;
    private final Consumer<Map<ResourceLocation, JsonObject>> loader;
    private volatile Map<ResourceLocation, JsonObject> raw = Map.of();

    private SyncedJsonData(String folder, Consumer<Map<ResourceLocation, JsonObject>> loader) {
        super(GSON, folder);
        this.folder = folder;
        this.loader = loader;
    }

    /** Registra uma pasta; {@code loader} recebe os arquivos (em ordem de nome) no servidor e no cliente. */
    public static synchronized void register(String folder, Consumer<Map<ResourceLocation, JsonObject>> loader) {
        FOLDERS.putIfAbsent(folder, new SyncedJsonData(folder, loader));
    }

    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        // As pastas são lidas na ordem em que foram registradas (ex.: ramos de pesquisa antes dos projetos).
        for (SyncedJsonData data : FOLDERS.values()) event.addListener(data);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager resources, ProfilerFiller profiler) {
        Map<ResourceLocation, JsonObject> out = new TreeMap<>();
        files.forEach((id, json) -> {
            if (json.isJsonObject()) out.put(id, json.getAsJsonObject());
            else Golemmancy.LOGGER.error("{}/{}: não é um objeto JSON", folder, id);
        });
        raw = out;
        load(out);
    }

    private void load(Map<ResourceLocation, JsonObject> files) {
        try {
            loader.accept(files);
        } catch (Exception e) {
            Golemmancy.LOGGER.error("Erro ao ler a pasta de dados {}: {}", folder, e.getMessage());
        }
    }

    /** O que mandar ao cliente: uma mensagem por pasta. */
    public static List<JsonFolderPayload> payloads() {
        List<JsonFolderPayload> out = new ArrayList<>();
        for (SyncedJsonData data : FOLDERS.values()) {
            List<String> ids = new ArrayList<>();
            List<String> jsons = new ArrayList<>();
            data.raw.forEach((id, json) -> {
                ids.add(id.toString());
                jsons.add(json.toString());
            });
            out.add(new JsonFolderPayload(data.folder, ids, jsons));
        }
        return out;
    }

    /** No cliente: monta as listas com o que o servidor mandou. */
    public static void acceptFromServer(JsonFolderPayload payload) {
        SyncedJsonData data = FOLDERS.get(payload.folder());
        if (data == null) return;
        Map<ResourceLocation, JsonObject> files = new TreeMap<>();
        for (int i = 0; i < payload.ids().size() && i < payload.jsons().size(); i++) {
            ResourceLocation id = ResourceLocation.tryParse(payload.ids().get(i));
            if (id == null) continue;
            files.put(id, JsonParser.parseString(payload.jsons().get(i)).getAsJsonObject());
        }
        data.load(files);
    }
}
