package com.golemmancy.client.render;

import java.util.List;

import com.golemmancy.entity.StrawGolem;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;

/** Golem de palha: pequeno espantalho de fardo de feno, cabeça grande e tronco fino (modelos gerados por art/models/straw_golem.py). */
public class StrawGolemRenderer extends HumanoidGolemRenderer<StrawGolem> {
    public static final Layout LAYOUT = new Layout("straw_golem", 5, 6, 11, 4, 11,
            new float[] {0, 6.5F, -5.5F}, new float[] {0, 6, -3}, new float[] {8, 2, 9.5F, 2.5F}, 0.35F);
    public static final List<ModelResourceLocation> MODELS = LAYOUT.models();

    public StrawGolemRenderer(EntityRendererProvider.Context context) {
        super(context, LAYOUT);
    }
}
