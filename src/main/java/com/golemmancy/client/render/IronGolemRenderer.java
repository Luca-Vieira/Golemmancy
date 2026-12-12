package com.golemmancy.client.render;

import java.util.List;

import com.golemmancy.entity.IronGolem;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;

/** Golem de ferro: robusto, alto e de ombros largos (textura de bloco de ferro e bigorna). */
public class IronGolemRenderer extends HumanoidGolemRenderer<IronGolem> {
    public static final Layout LAYOUT = new Layout("iron_golem", 8, 6.0F, 20, 2.0F, 21,
            new float[] {0, 13.5F, -8.0F}, new float[] {0, 12.5F, -3.0F}, new float[] {14.5F, -0.5F, 15.0F, 0.2F}, 0.5F);
    public static final List<ModelResourceLocation> MODELS = LAYOUT.models();

    public IronGolemRenderer(EntityRendererProvider.Context context) {
        super(context, LAYOUT);
    }
}
