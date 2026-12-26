package com.golemmancy.client.render;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import com.golemmancy.Golemmancy;
import com.golemmancy.item.GolemPartItem;
import com.golemmancy.registry.ModItems;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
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
    /** Modelo no golem de cada peça: models/entity/parts/<nome do item>.json */
    private static final Map<Item, ModelResourceLocation> PART_MODELS = new IdentityHashMap<>();

    private GolemPartModels() {}

    /** O modelo que aparece no golem quando esta peça está encaixada. */
    public static ModelResourceLocation forPart(Item item) {
        return PART_MODELS.computeIfAbsent(item, i -> ModelResourceLocation.standalone(
                Golemmancy.id("entity/parts/" + BuiltInRegistries.ITEM.getKey(i).getPath())));
    }

    /** Pede para o jogo carregar o modelo de todas as peças do mod. */
    public static void registerPartModels(ModelEvent.RegisterAdditional event) {
        ModItems.ITEMS.getEntries().forEach(holder -> {
            if (holder.get() instanceof GolemPartItem part) event.register(forPart(part));
        });
    }

    public static void render(PoseStack poseStack, VertexConsumer vertices, ModelResourceLocation location,
                              int light, int overlay) {
        render(poseStack, vertices, quads(location), light, overlay);
    }

    public static void render(PoseStack poseStack, VertexConsumer vertices, List<BakedQuad> quads,
                              int light, int overlay) {
        PoseStack.Pose pose = poseStack.last();
        for (BakedQuad quad : quads) {
            vertices.putBulkData(pose, quad, 1.0F, 1.0F, 1.0F, 1.0F, light, overlay);
        }
    }

    /** As faces prontas do modelo (montadas uma vez e guardadas). */
    public static List<BakedQuad> quads(ModelResourceLocation location) {
        return QUADS.computeIfAbsent(location, GolemPartModels::collectQuads);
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
        MaterialSkin.clear();
    }
}
