package com.golemmancy.client.render;

import java.util.List;

import com.golemmancy.entity.IronGolem;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;

/** Golem de ferro: máquina a vapor atarracada, peito de caldeira e chaminés (modelos gerados por art/models/golems.py). */
public class IronGolemRenderer extends HumanoidGolemRenderer<IronGolem> {
    public static final Layout LAYOUT = new Layout("iron_golem", 7, 5.5F, 18, 1.5F, 17,
            new float[] {0, 10.5F, -9.5F}, new float[] {0, 12.5F, -3.5F}, new float[] {12.0F, -2.5F, 13.0F, -2.0F}, 0.5F);
    public static final List<ModelResourceLocation> MODELS = LAYOUT.models();

    public IronGolemRenderer(EntityRendererProvider.Context context) {
        super(context, LAYOUT);
    }
}
