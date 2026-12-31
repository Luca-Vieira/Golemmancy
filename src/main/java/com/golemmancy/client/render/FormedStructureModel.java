package com.golemmancy.client.render;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import org.joml.Matrix4f;

import com.golemmancy.registry.ModBlocks;
import com.golemmancy.structure.FormedModel;
import com.golemmancy.structure.StationControllerBlock;
import com.golemmancy.structure.StationControllerBlockEntity;
import com.mojang.math.Transformation;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.IDynamicBakedModel;
import net.neoforged.neoforge.client.model.IQuadTransformer;
import net.neoforged.neoforge.client.model.QuadTransformers;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * Modelo dos controladores. Desmontada a estrutura, desenha o controlador normal. Montada com modelo
 * próprio, desenha <b>o modelo montado inteiro</b> (girado para a frente da estrutura, no lugar e no
 * tamanho certos), e as peças da casca ficam invisíveis.
 *
 * <p><b>Desempenho:</b> o modelo entra no desenho normal do mundo (é calculado só quando o pedaço do mundo
 * muda), então não custa nada a cada quadro. Os desenhos já girados ficam guardados.
 */
public class FormedStructureModel implements IDynamicBakedModel {
    private static final String FOLDER = "models/block/formed";
    /** Desenhos já girados/posicionados, por modelo + direção + camada. Limpo a cada recarga de recursos. */
    private static final Map<Key, List<BakedQuad>> CACHE = new ConcurrentHashMap<>();

    private record Key(FormedModel model, Direction facing, @Nullable RenderType renderType) {}

    /**
     * Estruturas maiores que 3x3x3 (o limite de um modelo do Minecraft) vêm em pedaços:
     * {@code formed/<nome>/<dx>_<dy>_<dz>.json}, cada um deslocado de 3 blocos vezes (dx, dy, dz).
     */
    private record Piece(ResourceLocation model, float dx, float dy, float dz) {}

    private static final Map<ResourceLocation, List<Piece>> PIECES = new ConcurrentHashMap<>();

    private final BakedModel controller;

    public FormedStructureModel(BakedModel controller) {
        this.controller = controller;
    }

    /** Carrega todos os modelos em {@code assets/<mod>/models/block/formed/}. */
    public static void registerFormedModels(ModelEvent.RegisterAdditional event) {
        PIECES.clear();
        Minecraft.getInstance().getResourceManager()
                .listResources(FOLDER, file -> file.getPath().endsWith(".json"))
                .keySet().forEach(file -> {
                    String path = file.getPath();
                    path = path.substring("models/".length(), path.length() - ".json".length());
                    ResourceLocation model = ResourceLocation.fromNamespaceAndPath(file.getNamespace(), path);
                    event.register(ModelResourceLocation.standalone(model));
                    addPiece(model);
                });
    }

    /** {@code block/formed/<nome>/<dx>_<dy>_<dz>} vira um pedaço do modelo {@code block/formed/<nome>}. */
    private static void addPiece(ResourceLocation model) {
        String path = model.getPath();
        int slash = path.lastIndexOf('/');
        if (slash <= "block/formed".length()) return;
        String[] d = path.substring(slash + 1).split("_");
        if (d.length != 3) return;
        try {
            Piece piece = new Piece(model, 3 * Integer.parseInt(d[0]), 3 * Integer.parseInt(d[1]), 3 * Integer.parseInt(d[2]));
            ResourceLocation base = ResourceLocation.fromNamespaceAndPath(model.getNamespace(), path.substring(0, slash));
            PIECES.computeIfAbsent(base, k -> new java.util.concurrent.CopyOnWriteArrayList<>()).add(piece);
        } catch (NumberFormatException ignored) {
            // não é um pedaço: só um modelo numa subpasta
        }
    }

    /** Troca o modelo de todos os controladores (todas as variações) por este. */
    public static void wrapModels(ModelEvent.ModifyBakingResult event) {
        CACHE.clear();
        for (var holder : ModBlocks.BLOCKS.getEntries()) {
            if (!(holder.get() instanceof StationControllerBlock block)) continue;
            for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                var location = BlockModelShaper.stateToModelLocation(state);
                BakedModel original = event.getModels().get(location);
                if (original != null) event.getModels().put(location, new FormedStructureModel(original));
            }
        }
    }

    @Nullable
    private static FormedModel formedOf(@Nullable BlockState state, ModelData data) {
        if (state == null || !state.hasProperty(StationControllerBlock.HIDDEN) || !state.getValue(StationControllerBlock.HIDDEN)) {
            return null;
        }
        return data.get(StationControllerBlockEntity.FORMED_MODEL);
    }

    private static BakedModel bakedOf(FormedModel formed) {
        List<Piece> pieces = PIECES.get(formed.model());
        ResourceLocation model = pieces == null || pieces.isEmpty() ? formed.model() : pieces.getFirst().model();
        return Minecraft.getInstance().getModelManager().getModel(ModelResourceLocation.standalone(model));
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand,
                                    ModelData data, @Nullable RenderType renderType) {
        FormedModel formed = formedOf(state, data);
        if (formed == null) {
            if (state != null && state.getValue(StationControllerBlock.HIDDEN)) {
                // Montada, mas o modelo ainda não chegou do servidor: desenha o controlador normal.
                return controller.getQuads(state, side, rand, ModelData.EMPTY, renderType);
            }
            return controller.getQuads(state, side, rand, data, renderType);
        }
        // O modelo sai do bloco, então nenhum lado pode ser escondido pelo vizinho: tudo vai sem "lado".
        if (side != null) return List.of();
        Direction facing = state.getValue(StationControllerBlock.FACING);
        return CACHE.computeIfAbsent(new Key(formed, facing, renderType), key -> bake(key, state));
    }

    private static List<BakedQuad> bake(Key key, BlockState state) {
        FormedModel formed = key.model();
        List<Piece> pieces = PIECES.get(formed.model());
        if (pieces == null || pieces.isEmpty()) {
            return bakePiece(key, state, Minecraft.getInstance().getModelManager()
                    .getModel(ModelResourceLocation.standalone(formed.model())), 0, 0, 0);
        }
        List<BakedQuad> quads = new ArrayList<>();
        for (Piece piece : pieces) {
            quads.addAll(bakePiece(key, state, Minecraft.getInstance().getModelManager()
                    .getModel(ModelResourceLocation.standalone(piece.model())), piece.dx(), piece.dy(), piece.dz()));
        }
        return List.copyOf(quads);
    }

    private static List<BakedQuad> bakePiece(Key key, BlockState state, BakedModel model, float dx, float dy, float dz) {
        FormedModel formed = key.model();
        // Do modelo (centro em 0.5) para o mundo: centra, aumenta, leva ao centro da estrutura, gira com a frente.
        float angle = (float) Math.toRadians(180.0F - key.facing().toYRot());
        Matrix4f matrix = new Matrix4f()
                .translate(0.5F, 0.5F, 0.5F)
                .rotateY(angle)
                .translate((float) formed.center().x - 0.5F, (float) formed.center().y - 0.5F, (float) formed.center().z - 0.5F)
                .scale(formed.scale())
                .translate(-0.5F + dx, -0.5F + dy, -0.5F + dz);
        IQuadTransformer transformer = QuadTransformers.applying(new Transformation(matrix));

        RandomSource random = RandomSource.create(42L);
        List<BakedQuad> quads = new ArrayList<>();
        random.setSeed(42L);
        quads.addAll(transformer.process(model.getQuads(state, null, random, ModelData.EMPTY, key.renderType())));
        for (Direction direction : Direction.values()) {
            random.setSeed(42L);
            quads.addAll(transformer.process(model.getQuads(state, direction, random, ModelData.EMPTY, key.renderType())));
        }
        return List.copyOf(quads);
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource rand, ModelData data) {
        FormedModel formed = formedOf(state, data);
        return formed == null ? controller.getRenderTypes(state, rand, data)
                : bakedOf(formed).getRenderTypes(state, rand, ModelData.EMPTY);
    }

    @Override
    public TextureAtlasSprite getParticleIcon(ModelData data) {
        return controller.getParticleIcon(data);
    }

    /**
     * Sem sombra suave no modelo montado: a sombra suave do Minecraft olha só os vizinhos do bloco do
     * controlador e deixava manchas escuras nas partes do modelo que ficam nos outros blocos.
     */
    @Override
    public net.neoforged.neoforge.common.util.TriState useAmbientOcclusion(BlockState state, ModelData data,
                                                                         RenderType renderType) {
        if (formedOf(state, data) != null) return net.neoforged.neoforge.common.util.TriState.FALSE;
        return controller.useAmbientOcclusion(state, data, renderType);
    }

    @Override
    public boolean useAmbientOcclusion() {
        return controller.useAmbientOcclusion();
    }

    @Override
    public boolean isGui3d() {
        return true;
    }

    @Override
    public boolean usesBlockLight() {
        return true;
    }

    @Override
    public boolean isCustomRenderer() {
        return false;
    }

    @Override
    public TextureAtlasSprite getParticleIcon() {
        return controller.getParticleIcon();
    }

    @Override
    public ItemOverrides getOverrides() {
        return controller.getOverrides();
    }
}
