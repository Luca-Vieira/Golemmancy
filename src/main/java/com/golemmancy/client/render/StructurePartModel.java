package com.golemmancy.client.render;

import java.util.List;

import javax.annotation.Nullable;

import com.golemmancy.registry.ModBlocks;
import com.golemmancy.structure.StructurePartBlock;
import com.golemmancy.structure.StructurePartBlockEntity;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.IDynamicBakedModel;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * Modelo das peças de estrutura: desenha o bloco que estava ali antes (pega os desenhos do modelo dele).
 * Entra no desenho normal do mundo, então custa o mesmo que o bloco original.
 * Peças escondidas ({@link StructurePartBlock#HIDDEN}) não desenham nada: o modelo montado da máquina aparece no lugar.
 */
public class StructurePartModel implements IDynamicBakedModel {
    private final BakedModel fallback;

    public StructurePartModel(BakedModel fallback) {
        this.fallback = fallback;
    }

    /** Troca o modelo de todas as variações da peça por este. */
    public static void wrapModels(ModelEvent.ModifyBakingResult event) {
        for (BlockState state : ModBlocks.STRUCTURE_PART.get().getStateDefinition().getPossibleStates()) {
            var location = BlockModelShaper.stateToModelLocation(state);
            BakedModel original = event.getModels().get(location);
            if (original != null) event.getModels().put(location, new StructurePartModel(original));
        }
    }

    @Nullable
    private static BlockState originalOf(@Nullable BlockState state, ModelData data) {
        BlockState original = data.get(StructurePartBlockEntity.ORIGINAL);
        if (original == null || original.isAir()) return null;
        if (state != null && state.hasProperty(StructurePartBlock.HIDDEN) && state.getValue(StructurePartBlock.HIDDEN)) return null;
        return original;
    }

    private static BakedModel modelOf(BlockState state) {
        return Minecraft.getInstance().getBlockRenderer().getBlockModel(state);
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource rand,
                                    ModelData data, @Nullable RenderType renderType) {
        if (state != null && state.hasProperty(StructurePartBlock.HIDDEN) && state.getValue(StructurePartBlock.HIDDEN)) {
            return List.of();
        }
        BlockState original = originalOf(state, data);
        if (original == null) {
            // Ainda sem dados do servidor: desenha o modelo provisório.
            return fallback.getQuads(state, side, rand, ModelData.EMPTY, renderType);
        }
        return modelOf(original).getQuads(original, side, rand, ModelData.EMPTY, renderType);
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource rand, ModelData data) {
        BlockState original = originalOf(state, data);
        return original == null ? fallback.getRenderTypes(state, rand, data)
                : modelOf(original).getRenderTypes(original, rand, ModelData.EMPTY);
    }

    @Override
    public TextureAtlasSprite getParticleIcon(ModelData data) {
        BlockState original = data.get(StructurePartBlockEntity.ORIGINAL);
        return original == null || original.isAir() ? fallback.getParticleIcon() : modelOf(original).getParticleIcon(ModelData.EMPTY);
    }

    @Override
    public boolean useAmbientOcclusion() {
        return true;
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
        return fallback.getParticleIcon();
    }

    @Override
    public ItemOverrides getOverrides() {
        return ItemOverrides.EMPTY;
    }
}
