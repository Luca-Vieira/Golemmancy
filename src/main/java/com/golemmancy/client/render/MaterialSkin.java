package com.golemmancy.client.render;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * Pinta o corpo do golem com a textura do bloco de onde ele nasceu (golem de bétula, balão de lã vermelha...).
 *
 * Os modelos do golem usam a textura do material padrão (ex.: tora de carvalho) nas faces do corpo.
 * Aqui cada face com essa textura é refeita apontando para a textura do bloco de origem, tirada do
 * próprio modelo do bloco: funciona com blocos de outros mods e com pacotes de textura.
 * O resultado fica em cache por modelo e por bloco (refeito só quando os recursos recarregam).
 */
public final class MaterialSkin {
    /** Ints por vértice no formato de bloco e posição da UV dentro do vértice. */
    private static final int STRIDE = DefaultVertexFormat.BLOCK.getVertexSize() / 4;
    private static final int UV = 4;
    private static final Map<ModelResourceLocation, Map<Block, List<BakedQuad>>> CACHE = new HashMap<>();

    private final ResourceLocation side;
    private final ResourceLocation end;

    /** side/end: texturas do material padrão nos modelos (laterais; topo e base). */
    public MaterialSkin(String side, String end) {
        this.side = ResourceLocation.parse(side);
        this.end = ResourceLocation.parse(end);
    }

    public MaterialSkin(String all) {
        this(all, all);
    }

    /** As faces do modelo para este bloco de origem; null = visual padrão (sem troca). */
    public List<BakedQuad> quads(ModelResourceLocation model, @Nullable Block material) {
        List<BakedQuad> base = GolemPartModels.quads(model);
        if (material == null) return base;
        return CACHE.computeIfAbsent(model, m -> new IdentityHashMap<>())
                .computeIfAbsent(material, b -> repaint(base, b.defaultBlockState()));
    }

    private List<BakedQuad> repaint(List<BakedQuad> base, BlockState state) {
        Minecraft mc = Minecraft.getInstance();
        TextureAtlas atlas = mc.getModelManager().getAtlas(TextureAtlas.LOCATION_BLOCKS);
        TextureAtlasSprite fromSide = atlas.getSprite(side);
        TextureAtlasSprite fromEnd = atlas.getSprite(end);
        BakedModel blockModel = mc.getBlockRenderer().getBlockModel(state);
        TextureAtlasSprite toSide = spriteOf(blockModel, state, Direction.NORTH);
        TextureAtlasSprite toEnd = spriteOf(blockModel, state, Direction.UP);
        if (toSide == null) toSide = blockModel.getParticleIcon(ModelData.EMPTY);
        if (toEnd == null) toEnd = toSide;

        List<BakedQuad> out = new ArrayList<>(base.size());
        for (BakedQuad quad : base) {
            TextureAtlasSprite sprite = quad.getSprite();
            boolean vertical = quad.getDirection() == Direction.UP || quad.getDirection() == Direction.DOWN;
            TextureAtlasSprite target = null;
            if (sprite == fromEnd && (fromEnd != fromSide || vertical)) target = toEnd;
            else if (sprite == fromSide) target = toSide;
            out.add(target == null || target == sprite ? quad : retarget(quad, sprite, target));
        }
        return List.copyOf(out);
    }

    @Nullable
    private static TextureAtlasSprite spriteOf(BakedModel model, BlockState state, Direction direction) {
        List<BakedQuad> quads = model.getQuads(state, direction, RandomSource.create(42L), ModelData.EMPTY, null);
        return quads.isEmpty() ? null : quads.get(0).getSprite();
    }

    /** A mesma face, com a UV levada do recorte antigo para o mesmo lugar na textura nova. */
    private static BakedQuad retarget(BakedQuad quad, TextureAtlasSprite from, TextureAtlasSprite to) {
        int[] v = quad.getVertices().clone();
        for (int i = 0; i < 4; i++) {
            int o = i * STRIDE + UV;
            float u = Float.intBitsToFloat(v[o]);
            float w = Float.intBitsToFloat(v[o + 1]);
            float fu = (u - from.getU0()) / (from.getU1() - from.getU0());
            float fv = (w - from.getV0()) / (from.getV1() - from.getV0());
            v[o] = Float.floatToRawIntBits(to.getU0() + fu * (to.getU1() - to.getU0()));
            v[o + 1] = Float.floatToRawIntBits(to.getV0() + fv * (to.getV1() - to.getV0()));
        }
        return new BakedQuad(v, quad.getTintIndex(), quad.getDirection(), to, quad.isShade());
    }

    /** Chamado quando os modelos são recarregados. */
    static void clear() {
        CACHE.clear();
    }
}
