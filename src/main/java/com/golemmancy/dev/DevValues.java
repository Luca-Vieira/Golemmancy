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
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.BaseGolem;
import com.golemmancy.network.DevValuesSyncPayload;
import com.golemmancy.registry.ModEntities;
import com.golemmancy.structure.energy.ChargingStationBlockEntity;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Valores ajustáveis pela interface de desenvolvedor ({@code /golemmancy dev}).
 *
 * <p>O arquivo {@code config/golemmancy/values.json} guarda só o que mudou ({@code "chave": valor}); o resto usa o
 * valor do código. Vale para todos os mundos. O servidor manda a lista para os clientes (as telas mostram os
 * mesmos números). Quem lê um valor passa o padrão do código: {@code DevValues.getInt("charger.rate", 12)}.
 *
 * <p><b>Desempenho:</b> ler um valor é uma consulta num mapa pequeno; nada roda por tick.
 */
public final class DevValues {
    public enum Kind { INT, DECIMAL }

    /** Um valor da lista: categoria (aba da tela), tipo, padrão do código e limites. */
    public record Entry(String key, String category, Kind kind, double def, double min, double max) {}

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Map<String, Entry> ENTRIES = new LinkedHashMap<>();
    private static final Map<String, Double> OVERRIDES = new ConcurrentHashMap<>();

    /** Os golems que aparecem na lista (corpo: vida, velocidade, carga, corda, rendimento na roda). */
    private static final List<EntityType<? extends BaseGolem>> GOLEMS = new ArrayList<>();

    private DevValues() {}

    // ---------------------------------------------------------------- leitura

    public static double get(String key, double fallback) {
        Double v = OVERRIDES.get(key);
        return v != null ? v : fallback;
    }

    public static int getInt(String key, int fallback) {
        Double v = OVERRIDES.get(key);
        return v != null ? (int) Math.round(v) : fallback;
    }

    public static float getFloat(String key, float fallback) {
        Double v = OVERRIDES.get(key);
        return v != null ? v.floatValue() : fallback;
    }

    /** Chave de um valor do corpo do golem, ex. {@code golem.straw_golem.carry}. */
    public static String golemKey(EntityType<?> type, String stat) {
        return "golem." + BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath() + "." + stat;
    }

    public static List<Entry> entries() {
        return List.copyOf(ENTRIES.values());
    }

    public static Map<String, Double> overrides() {
        return Map.copyOf(OVERRIDES);
    }

    // ---------------------------------------------------------------- lista de valores

    private static void add(String key, String category, Kind kind, double def, double min, double max) {
        ENTRIES.put(key, new Entry(key, category, kind, def, min, max));
    }

    /**
     * Monta a lista. Os números do corpo dos golems saem de um golem de amostra de cada tipo (nunca entra no mundo),
     * para a tela mostrar o padrão de verdade do código.
     */
    public static void registerDefaults(ServerLevel level) {
        ENTRIES.clear();
        GOLEMS.clear();
        GOLEMS.addAll(List.of(ModEntities.STRAW_GOLEM.get(), ModEntities.WOOD_GOLEM.get(), ModEntities.WOOL_GOLEM.get(),
                ModEntities.CLAY_GOLEM.get(), ModEntities.COPPER_GOLEM.get(), ModEntities.STONE_GOLEM.get(),
                ModEntities.IRON_GOLEM.get()));
        for (EntityType<? extends BaseGolem> type : GOLEMS) {
            String cat = "golem." + BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
            var attrs = DefaultAttributes.getSupplier(type);
            add(golemKey(type, "health"), cat, Kind.DECIMAL, attrs.getBaseValue(Attributes.MAX_HEALTH), 1, 1000);
            add(golemKey(type, "speed"), cat, Kind.DECIMAL, attrs.getBaseValue(Attributes.MOVEMENT_SPEED), 0.05, 1.0);
            BaseGolem sample = type.create(level);
            if (sample != null) {
                add(golemKey(type, "carry"), cat, Kind.INT, sample.getDefaultCarryForDev(), 0, 1000);
                add(golemKey(type, "max_wind"), cat, Kind.INT, sample.getDefaultMaxWindForDev(), 100, 1_000_000);
                if (sample.canRunGenerator()) {
                    add(golemKey(type, "generator_output"), cat, Kind.INT, sample.getGeneratorOutput(), 0, 1000);
                }
                sample.discard();
            }
        }
        add("wind.low_percent", "wind", Kind.INT, BaseGolem.LOW_WIND_PERCENT, 0, 100);
        add("wind.move_drain", "wind", Kind.DECIMAL, 1.0, 0, 10);
        add("charger.rate", "wind", Kind.INT, ChargingStationBlockEntity.CHARGE_RATE_ROTATION, 1, 1000);
        add("charger.wind_per_rotation", "wind", Kind.INT, ChargingStationBlockEntity.WIND_PER_ROTATION, 1, 1000);
        add("charger.rf_per_rotation", "wind", Kind.INT, ChargingStationBlockEntity.RF_PER_ROTATION, 1, 100000);
        add("station.speed", "station", Kind.DECIMAL, 1.0, 0.05, 20);
        add("research.work", "research", Kind.DECIMAL, 1.0, 0.05, 20);
    }

    // ---------------------------------------------------------------- arquivo

    public static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve("golemmancy").resolve("values.json");
    }

    /** Lê o arquivo (ao ligar o servidor). Chaves desconhecidas ficam guardadas: podem ser de uma versão nova. */
    public static void load() {
        OVERRIDES.clear();
        Path path = file();
        if (!Files.exists(path)) return;
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();
            for (Map.Entry<String, JsonElement> e : json.entrySet()) {
                if (e.getValue().isJsonPrimitive() && e.getValue().getAsJsonPrimitive().isNumber()) {
                    OVERRIDES.put(e.getKey(), e.getValue().getAsDouble());
                }
            }
            Golemmancy.LOGGER.info("Valores do desenvolvedor: {} ajustes carregados de {}", OVERRIDES.size(), path);
        } catch (IOException | RuntimeException e) {
            Golemmancy.LOGGER.error("Não deu para ler {}: {}", path, e.toString());
        }
    }

    private static void save() throws IOException {
        Path path = file();
        Files.createDirectories(path.getParent());
        JsonObject json = new JsonObject();
        new TreeMap<>(OVERRIDES).forEach(json::addProperty);
        try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
            GSON.toJson(json, writer);
        }
    }

    // ---------------------------------------------------------------- mudar (só o servidor)

    /**
     * Troca todos os ajustes de uma vez (a tela manda a lista inteira). Valores iguais ao padrão saem do arquivo;
     * valores fora dos limites são cortados. Grava, manda para os clientes e atualiza os golems carregados.
     */
    public static void setAll(MinecraftServer server, Map<String, Double> values) throws IOException {
        OVERRIDES.clear();
        for (Map.Entry<String, Double> e : values.entrySet()) {
            Entry entry = ENTRIES.get(e.getKey());
            double v = e.getValue();
            if (entry != null) {
                v = Math.max(entry.min(), Math.min(entry.max(), v));
                if (entry.kind() == Kind.INT) v = Math.round(v);
                if (Math.abs(v - entry.def()) < 1.0E-9) continue;
            }
            OVERRIDES.put(e.getKey(), v);
        }
        save();
        syncToAll();
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof BaseGolem golem) applyAttributes(golem);
            }
        }
    }

    /** Vida e velocidade são atributos: aplicados quando o golem entra no mundo e quando os valores mudam. */
    public static void applyAttributes(BaseGolem golem) {
        if (golem.level().isClientSide) return;
        @SuppressWarnings("unchecked")
        var defaults = DefaultAttributes.getSupplier((EntityType<? extends BaseGolem>) golem.getType());
        AttributeInstance health = golem.getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            double v = get(golemKey(golem.getType(), "health"), defaults.getBaseValue(Attributes.MAX_HEALTH));
            if (health.getBaseValue() != v) {
                health.setBaseValue(v);
                if (golem.getHealth() > golem.getMaxHealth()) golem.setHealth(golem.getMaxHealth());
            }
        }
        AttributeInstance speed = golem.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            double v = get(golemKey(golem.getType(), "speed"), defaults.getBaseValue(Attributes.MOVEMENT_SPEED));
            if (speed.getBaseValue() != v) speed.setBaseValue(v);
        }
    }

    // ---------------------------------------------------------------- cliente

    public static void syncToAll() {
        PacketDistributor.sendToAllPlayers(new DevValuesSyncPayload(Map.copyOf(OVERRIDES)));
    }

    /** O jogador abriu a tela: manda a lista (a tela mostra os padrões e os limites). */
    public static boolean hasEntries() {
        return !ENTRIES.isEmpty();
    }

    public static DevValuesSyncPayload syncPayload() {
        return new DevValuesSyncPayload(Map.copyOf(OVERRIDES));
    }

    /** No cliente: a lista que veio do servidor substitui a local. */
    public static void setClientOverrides(Map<String, Double> values) {
        // No jogo de um jogador só, cliente e servidor dividem este mapa: igual, não mexe.
        if (OVERRIDES.equals(values)) return;
        OVERRIDES.clear();
        OVERRIDES.putAll(values);
    }
}
