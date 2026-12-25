package com.golemmancy.client.render;

import java.util.List;

import com.golemmancy.entity.MotherGolem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * Renderizador GeckoLib da {@link MotherGolem} ({@code ANIMACOES.md} §3):
 * toca {@code idle}, {@code walk}, {@code attack}, {@code slam} e {@code summon},
 * e cresce levemente na Fase 2 (abaixo de 50% de vida).
 */
public class MotherGolemRenderer extends GeoEntityRenderer<MotherGolem> {
    public static final List<ModelResourceLocation> MODELS = List.of();

    public MotherGolemRenderer(EntityRendererProvider.Context context) {
        super(context, new MotherGolemGeoModel());
        this.shadowRadius = 1.0F;
    }

    @Override
    public void render(MotherGolem entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight) {
        if (!GeckoLibCache.getBakedModels().containsKey(getGeoModel().getModelResource(entity))) return;
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }

    @Override
    public void preRender(PoseStack poseStack, MotherGolem animatable, BakedGeoModel model,
                          MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender,
                          float partialTick, int packedLight, int packedOverlay, int colour) {
        super.preRender(poseStack, animatable, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
        if (!isReRender && animatable.isAwakenedPhase()) {
            poseStack.scale(1.08F, 1.08F, 1.08F);
        }
    }
}
