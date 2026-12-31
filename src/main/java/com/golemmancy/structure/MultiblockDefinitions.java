package com.golemmancy.structure;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import javax.annotation.Nullable;

import com.golemmancy.Golemmancy;
import com.golemmancy.registry.ModBlocks;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.AddReloadListenerEvent;

/**
 * Carrega as formas dos multiblocos dos arquivos de dados: {@code data/<mod>/golemmancy_multiblock/<nome>.json}.
 * Por serem dados, um modpack (ou o KubeJS) pode mudar a forma de qualquer estrutura.
 *
 * <p>Duas maneiras de descrever a forma:
 * <ol>
 *   <li><b>Desenho em texto</b> ({@code "pattern"} + {@code "key"}): camadas de baixo para cima; cada camada
 *       é uma lista de linhas do norte para o sul; cada letra é um bloco, de oeste para leste. Espaço = "tanto faz".</li>
 *   <li><b>Esquemática do Create</b> ({@code "schematic": "golemmancy:nome"}): lê o arquivo
 *       {@code golemmancy_multiblock/nome.nbt} (o mesmo formato que a Schematic and Quill salva).
 *       Ar = "tanto faz". A frente é para onde o controlador está virado na esquemática.</li>
 * </ol>
 */
public final class MultiblockDefinitions extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new GsonBuilder().create();
    private static final String FOLDER = "golemmancy_multiblock";

    private static volatile Map<ResourceLocation, MultiblockDefinition> byId = Map.of();
    private static volatile Map<Block, MultiblockDefinition> byController = Map.of();

    public MultiblockDefinitions() {
        super(GSON, FOLDER);
    }

    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new MultiblockDefinitions());
    }

    @Nullable
    public static MultiblockDefinition get(ResourceLocation id) {
        return byId.get(id);
    }

    /** Todas as formas carregadas (para mandar ao cliente). */
    public static java.util.Collection<MultiblockDefinition> all() {
        return byId.values();
    }

    /** A forma que usa este bloco como controlador. */
    @Nullable
    public static MultiblockDefinition forController(Block controller) {
        return byController.get(controller);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager resources, ProfilerFiller profiler) {
        Map<ResourceLocation, MultiblockDefinition> ids = new HashMap<>();
        Map<Block, MultiblockDefinition> controllers = new IdentityHashMap<>();
        files.forEach((id, json) -> {
            try {
                MultiblockDefinition definition = parse(id, GsonHelper.convertToJsonObject(json, "multiblock"), resources);
                ids.put(id, definition);
                controllers.put(definition.controller(), definition);
            } catch (Exception e) {
                Golemmancy.LOGGER.error("Multibloco {} com erro: {}", id, e.getMessage());
            }
        });
        byId = Map.copyOf(ids);
        byController = controllers;
        Golemmancy.LOGGER.info("{} multiblocos carregados.", ids.size());
    }

    private static MultiblockDefinition parse(ResourceLocation id, JsonObject json, ResourceManager resources) throws Exception {
        Block controller = block(GsonHelper.getAsString(json, "controller"));
        Item operatorPart = null;
        if (json.has("operator_part")) {
            ResourceLocation partId = ResourceLocation.parse(GsonHelper.getAsString(json, "operator_part"));
            operatorPart = BuiltInRegistries.ITEM.getOptional(partId)
                    .orElseThrow(() -> new IllegalArgumentException("peça desconhecida: " + partId));
        }

        Map<BlockPos, Block> blocks;
        if (json.has("schematic")) {
            ResourceLocation file = ResourceLocation.parse(GsonHelper.getAsString(json, "schematic"));
            blocks = readSchematic(resources, file, controller);
        } else {
            blocks = readPattern(json, controller);
        }

        List<MultiblockDefinition.Entry> entries = new ArrayList<>();
        blocks.forEach((offset, block) -> {
            if (block == controller) return;
            MultiblockDefinition.Role role;
            if (block == ModBlocks.GOLEM_PORT.get()) role = MultiblockDefinition.Role.PORT;
            else if (block == ModBlocks.ROTATION_PORT.get()) role = MultiblockDefinition.Role.ROTATION_PORT;
            else if (block == ModBlocks.UPGRADE_PORT.get()) role = MultiblockDefinition.Role.UPGRADE_PORT;
            else role = MultiblockDefinition.Role.CASING;
            entries.add(new MultiblockDefinition.Entry(offset, block, role));
        });
        FormedModel formedModel = readFormedModel(id, json, blocks.keySet());
        AnimatedModel animatedModel = readAnimatedModel(id, json, blocks.keySet(), formedModel);
        var operatorAnimation = com.golemmancy.entity.GolemWorkAnimation.byId(
                GsonHelper.getAsString(json, "operator_animation", "none"));
        MultiblockDefinition def = new MultiblockDefinition(id, controller, entries, formedModel, animatedModel, operatorPart,
                operatorAnimation);
        if (json.has("settings") && json.get("settings").isJsonObject()) {
            java.util.Map<String, Integer> settings = new java.util.LinkedHashMap<>();
            for (var e : json.getAsJsonObject("settings").entrySet()) {
                if (e.getValue().isJsonPrimitive() && e.getValue().getAsJsonPrimitive().isNumber()) {
                    settings.put(e.getKey(), e.getValue().getAsInt());
                }
            }
            def.setSettings(settings);
        }
        return def;
    }

    /**
     * {@code "formed_model"} pode ser:
     * <ul>
     *   <li>{@code false} ou ausente: sem modelo montado;</li>
     *   <li>{@code true}: usa {@code <mod>:block/formed/<nome da estrutura>};</li>
     *   <li>um texto: o modelo, ex. {@code "golemmancy:block/formed/great_furnace"};</li>
     *   <li>um objeto: {@code {"model": "...", "scale": 2, "center": [0.5, 0.5, 1.5]}}.</li>
     * </ul>
     */
    @Nullable
    private static FormedModel readFormedModel(ResourceLocation id, JsonObject json, Iterable<BlockPos> shape) {
        if (!json.has("formed_model")) return null;
        JsonElement element = json.get("formed_model");
        ResourceLocation model;
        float scale = 1.0F;
        Vec3 center = null;
        if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isBoolean()) {
            if (!element.getAsBoolean()) return null;
            model = ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "block/formed/" + id.getPath());
        } else if (element.isJsonPrimitive()) {
            model = ResourceLocation.parse(element.getAsString());
        } else {
            JsonObject object = GsonHelper.convertToJsonObject(element, "formed_model");
            model = ResourceLocation.parse(GsonHelper.getAsString(object, "model"));
            scale = GsonHelper.getAsFloat(object, "scale", 1.0F);
            if (object.has("center")) {
                JsonArray c = GsonHelper.getAsJsonArray(object, "center");
                center = new Vec3(c.get(0).getAsDouble(), c.get(1).getAsDouble(), c.get(2).getAsDouble());
            }
        }
        if (center == null) {
            center = boundingCenter(shape);
        }
        return new FormedModel(model, center, scale);
    }

    /**
     * {@code "animated_model"} (opcional, desenhado pela GeckoLib) pode ser:
     * <ul>
     *   <li>{@code false} ou ausente: sem parte animada;</li>
     *   <li>{@code true}: usa o próprio id da estrutura (ex.: {@code golemmancy:great_furnace});</li>
     *   <li>um texto: o identificador base, ex.: {@code "golemmancy:great_furnace"};</li>
     *   <li>um objeto: {@code {"model": "...", "scale": 1, "max_distance": 48, "center": [0.5, 0.5, 1.5]}}.</li>
     * </ul>
     */
    @Nullable
    private static AnimatedModel readAnimatedModel(ResourceLocation id, JsonObject json, Iterable<BlockPos> shape,
                                                   @Nullable FormedModel formedModel) {
        if (!json.has("animated_model")) return null;
        JsonElement element = json.get("animated_model");
        ResourceLocation model;
        float scale = 1.0F;
        int maxDistance = AnimatedModel.DEFAULT_MAX_DISTANCE;
        Vec3 center = null;
        if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isBoolean()) {
            if (!element.getAsBoolean()) return null;
            model = id;
        } else if (element.isJsonPrimitive()) {
            model = ResourceLocation.parse(element.getAsString());
        } else {
            JsonObject object = GsonHelper.convertToJsonObject(element, "animated_model");
            model = object.has("model") ? ResourceLocation.parse(GsonHelper.getAsString(object, "model")) : id;
            scale = GsonHelper.getAsFloat(object, "scale", 1.0F);
            maxDistance = Math.max(4, GsonHelper.getAsInt(object, "max_distance", AnimatedModel.DEFAULT_MAX_DISTANCE));
            if (object.has("center")) {
                JsonArray c = GsonHelper.getAsJsonArray(object, "center");
                center = new Vec3(c.get(0).getAsDouble(), c.get(1).getAsDouble(), c.get(2).getAsDouble());
            }
        }
        if (center == null) {
            center = formedModel != null ? formedModel.center() : boundingCenter(shape);
        }
        return new AnimatedModel(model, center, scale, maxDistance);
    }

    /** Centro da caixa que envolve a forma (o controlador está no 0,0,0). */
    private static Vec3 boundingCenter(Iterable<BlockPos> shape) {
        int minX = 0, minY = 0, minZ = 0, maxX = 0, maxY = 0, maxZ = 0;
        for (BlockPos pos : shape) {
            minX = Math.min(minX, pos.getX()); maxX = Math.max(maxX, pos.getX());
            minY = Math.min(minY, pos.getY()); maxY = Math.max(maxY, pos.getY());
            minZ = Math.min(minZ, pos.getZ()); maxZ = Math.max(maxZ, pos.getZ());
        }
        return new Vec3((minX + maxX + 1) / 2.0, (minY + maxY + 1) / 2.0, (minZ + maxZ + 1) / 2.0);
    }

    /** Desenho em texto. Devolve os blocos já em relação ao controlador. */
    private static Map<BlockPos, Block> readPattern(JsonObject json, Block controller) {
        JsonObject keyJson = GsonHelper.getAsJsonObject(json, "key");
        Map<Character, Block> key = new HashMap<>();
        for (Map.Entry<String, JsonElement> entry : keyJson.entrySet()) {
            if (entry.getKey().length() != 1) throw new IllegalArgumentException("chave com mais de uma letra: " + entry.getKey());
            key.put(entry.getKey().charAt(0), block(GsonHelper.convertToString(entry.getValue(), entry.getKey())));
        }

        Map<BlockPos, Block> raw = new HashMap<>();
        BlockPos controllerPos = null;
        JsonArray layers = GsonHelper.getAsJsonArray(json, "pattern");
        for (int y = 0; y < layers.size(); y++) {
            JsonArray rows = GsonHelper.convertToJsonArray(layers.get(y), "camada");
            for (int z = 0; z < rows.size(); z++) {
                String row = GsonHelper.convertToString(rows.get(z), "linha");
                for (int x = 0; x < row.length(); x++) {
                    char c = row.charAt(x);
                    if (c == ' ') continue;
                    Block block = key.get(c);
                    if (block == null) throw new IllegalArgumentException("letra sem bloco na chave: '" + c + "'");
                    BlockPos pos = new BlockPos(x, y, z);
                    if (block == controller) {
                        if (controllerPos != null) throw new IllegalArgumentException("mais de um controlador");
                        controllerPos = pos;
                    }
                    raw.put(pos, block);
                }
            }
        }
        if (controllerPos == null) throw new IllegalArgumentException("o desenho não tem o controlador");
        return relativeTo(raw, controllerPos, Rotation.NONE);
    }

    /** Esquemática do Create / estrutura do Minecraft (.nbt compactado). */
    private static Map<BlockPos, Block> readSchematic(ResourceManager resources, ResourceLocation file, Block controller) throws Exception {
        ResourceLocation path = file.withPath(p -> FOLDER + "/" + p + ".nbt");
        Optional<Resource> resource = resources.getResource(path);
        if (resource.isEmpty()) throw new IllegalArgumentException("esquemática não encontrada: " + path);
        CompoundTag tag;
        try (InputStream in = resource.get().open()) {
            tag = NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap());
        }

        ListTag palette = tag.contains("palette", Tag.TAG_LIST)
                ? tag.getList("palette", Tag.TAG_COMPOUND)
                : tag.getList("palettes", Tag.TAG_LIST).getList(0);
        List<Block> paletteBlocks = new ArrayList<>();
        Direction controllerFacing = Direction.NORTH;
        for (int i = 0; i < palette.size(); i++) {
            CompoundTag state = palette.getCompound(i);
            Block block = block(state.getString("Name"));
            paletteBlocks.add(block);
            if (block == controller && state.getCompound("Properties").contains("facing")) {
                Direction facing = Direction.byName(state.getCompound("Properties").getString("facing"));
                if (facing != null && facing.getAxis().isHorizontal()) controllerFacing = facing;
            }
        }

        Map<BlockPos, Block> raw = new HashMap<>();
        BlockPos controllerPos = null;
        ListTag blocks = tag.getList("blocks", Tag.TAG_COMPOUND);
        for (int i = 0; i < blocks.size(); i++) {
            CompoundTag entry = blocks.getCompound(i);
            Block block = paletteBlocks.get(entry.getInt("state"));
            if (block == Blocks.AIR || block == Blocks.CAVE_AIR || block == Blocks.STRUCTURE_VOID) continue;
            ListTag p = entry.getList("pos", Tag.TAG_INT);
            BlockPos pos = new BlockPos(p.getInt(0), p.getInt(1), p.getInt(2));
            if (block == controller) {
                if (controllerPos != null) throw new IllegalArgumentException("mais de um controlador na esquemática");
                controllerPos = pos;
            }
            raw.put(pos, block);
        }
        if (controllerPos == null) throw new IllegalArgumentException("a esquemática não tem o controlador");
        // Gira tudo para a forma ficar "virada para o norte", como o desenho em texto.
        Rotation toNorth = switch (controllerFacing) {
            case EAST -> Rotation.COUNTERCLOCKWISE_90;
            case SOUTH -> Rotation.CLOCKWISE_180;
            case WEST -> Rotation.CLOCKWISE_90;
            default -> Rotation.NONE;
        };
        return relativeTo(raw, controllerPos, toNorth);
    }

    private static Map<BlockPos, Block> relativeTo(Map<BlockPos, Block> raw, BlockPos origin, Rotation rotation) {
        Map<BlockPos, Block> result = new HashMap<>();
        raw.forEach((pos, block) -> result.put(pos.subtract(origin).rotate(rotation), block));
        return result;
    }

    private static Block block(String name) {
        ResourceLocation id = ResourceLocation.parse(name);
        return BuiltInRegistries.BLOCK.getOptional(id)
                .orElseThrow(() -> new IllegalArgumentException("bloco desconhecido: " + id));
    }
}
