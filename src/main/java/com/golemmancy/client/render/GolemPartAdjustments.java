package com.golemmancy.client.render;

import com.golemmancy.Golemmancy;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.io.Reader;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;

/**
 * Ajustes finos, feitos à mão pelo autor no Blockbench, da posição de cada peça em cada golem
 * ({@code assets/golemmancy/golem_part_offsets.json}, gerado por {@code art/tools/rig_import.py}).
 *
 * <p>Formato: {@code {"wood_golem": {"golemmancy:golem_axe": {"offset": [x, y, z], "rotation": [x, y, z]}}}},
 * em pixels e graus. Lido só ao carregar os recursos; no desenho é uma consulta num mapa por peça.
 */
public final class GolemPartAdjustments implements ResourceManagerReloadListener {
    private static final ResourceLocation FILE = Golemmancy.id("golem_part_offsets.json");
    private static Map<String, Map<Item, Adjust>> byGolem = Map.of();

    /** Deslocamento (pixels) e giro (graus, ordem Z, Y, X como no Blockbench) em volta do ponto de encaixe. */
    public record Adjust(float ox, float oy, float oz, float rx, float ry, float rz) {
        /** Aplica o ajuste; o pivô é o ponto de encaixe da peça (pixels, no espaço do modelo dela). */
        public void apply(PoseStack pose, float px, float py, float pz) {
            pose.translate((ox + px) / 16.0F, (oy + py) / 16.0F, (oz + pz) / 16.0F);
            if (rz != 0) pose.mulPose(Axis.ZP.rotationDegrees(rz));
            if (ry != 0) pose.mulPose(Axis.YP.rotationDegrees(ry));
            if (rx != 0) pose.mulPose(Axis.XP.rotationDegrees(rx));
            pose.translate(-px / 16.0F, -py / 16.0F, -pz / 16.0F);
        }
    }

    public static void register(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(new GolemPartAdjustments());
    }

    /** Os ajustes de um golem (pela pasta dos modelos dele, ex. "wood_golem"); vazio se não houver. */
    public static Map<Item, Adjust> forGolem(String folder) {
        return byGolem.getOrDefault(folder, Map.of());
    }

    @Nullable
    public static Adjust get(Map<Item, Adjust> golem, Item item) {
        return golem.isEmpty() ? null : golem.get(item);
    }

    @Override
    public void onResourceManagerReload(ResourceManager manager) {
        Map<String, Map<Item, Adjust>> loaded = new HashMap<>();
        manager.getResource(FILE).ifPresent(resource -> {
            try (Reader reader = resource.openAsReader()) {
                JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
                for (Map.Entry<String, JsonElement> golem : root.entrySet()) {
                    Map<Item, Adjust> parts = new IdentityHashMap<>();
                    for (Map.Entry<String, JsonElement> part : golem.getValue().getAsJsonObject().entrySet()) {
                        ResourceLocation id = ResourceLocation.tryParse(part.getKey());
                        if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) continue;
                        JsonObject o = part.getValue().getAsJsonObject();
                        float[] off = vec(o, "offset");
                        float[] rot = vec(o, "rotation");
                        parts.put(BuiltInRegistries.ITEM.get(id), new Adjust(off[0], off[1], off[2], rot[0], rot[1], rot[2]));
                    }
                    loaded.put(golem.getKey(), parts);
                }
            } catch (Exception e) {
                Golemmancy.LOGGER.warn("golem_part_offsets.json inválido: {}", e.getMessage());
            }
        });
        byGolem = loaded;
    }

    private static float[] vec(JsonObject o, String key) {
        float[] v = new float[3];
        if (o.has(key)) {
            JsonArray a = o.getAsJsonArray(key);
            for (int i = 0; i < 3 && i < a.size(); i++) v[i] = a.get(i).getAsFloat();
        }
        return v;
    }
}
