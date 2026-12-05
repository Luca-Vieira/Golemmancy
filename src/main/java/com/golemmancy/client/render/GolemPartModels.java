package com.golemmancy.client.render;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * Guarda os quadrados (faces) de cada parte de golem já prontos para desenhar.
 * Sem isso, cada parte de cada golem procuraria o modelo e montaria a lista de faces a cada frame.
 * O cache é limpo quando os recursos do jogo recarregam (F3+T, troca de pacote de texturas).
 */
public final class GolemPartModels {
    private static final Map<ModelResourceLocation, List<BakedQuad>> QUADS = new HashMap<>();

    private GolemPartModels() {}

    public static void render(PoseStack poseStack, VertexConsumer vertices, ModelResourceLocation location,
                              int light, int overlay) {
        PoseStack.Pose pose = poseStack.last();
        for (BakedQuad quad : QUADS.computeIfAbsent(location, GolemPartModels::collectQuads)) {
            vertices.putBulkData(pose, quad, 1.0F, 1.0F, 1.0F, 1.0F, light, overlay);
        }
    }

    private static List<BakedQuad> collectQuads(ModelResourceLocation location) {
        BakedModel model = Minecraft.getInstance().getModelManager().getModel(location);
        RandomSource random = RandomSource.create(42L);
        List<BakedQuad> quads = new ArrayList<>();
        for (Direction direction : Direction.values()) {
            random.setSeed(42L);
            quads.addAll(model.getQuads(null, direction, random, ModelData.EMPTY, null));
        }
        random.setSeed(42L);
        quads.addAll(model.getQuads(null, null, random, ModelData.EMPTY, null));
        return List.copyOf(quads);
    }

    /** Chamado quando os modelos são recarregados. */
    public static void onModelsBaked(ModelEvent.BakingCompleted event) {
        QUADS.clear();
    }
}
