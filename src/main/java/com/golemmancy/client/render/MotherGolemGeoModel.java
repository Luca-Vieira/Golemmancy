package com.golemmancy.client.render;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.MotherGolem;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;

/** Modelo GeckoLib da {@link MotherGolem} (editável diretamente no Blockbench — {@code ANIMACOES.md} §3). */
public class MotherGolemGeoModel extends GeoModel<MotherGolem> {
    private static final ResourceLocation MODEL = Golemmancy.id("geo/entity/mother_golem.geo.json");
    private static final ResourceLocation TEXTURE = Golemmancy.id("textures/entity/mother_golem.png");
    private static final ResourceLocation ANIMATION = Golemmancy.id("animations/entity/mother_golem.animation.json");

    @Override
    public ResourceLocation getModelResource(MotherGolem animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(MotherGolem animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(MotherGolem animatable) {
        return ANIMATION;
    }

    @Override
    public RenderType getRenderType(MotherGolem animatable, ResourceLocation texture) {
        return RenderType.entityCutoutNoCull(texture);
    }
}
