package com.golemmancy.client.render;

import java.util.List;

import com.golemmancy.entity.StoneGolem;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;

/** Golem de pedra: largo, baixo e pesado (corpo atarracado de pedra e pedregulho). */
public class StoneGolemRenderer extends HumanoidGolemRenderer<StoneGolem> {
    public static final Layout LAYOUT = new Layout("stone_golem", 4, 5.5F, 12, 1.5F, 11,
            new float[] {0, 8.5F, -8.5F}, new float[] {0, 8.0F, -3.5F}, new float[] {10.0F, -0.5F, 11.0F, 0.25F}, 0.5F);
    public static final List<ModelResourceLocation> MODELS = LAYOUT.models();

    public StoneGolemRenderer(EntityRendererProvider.Context context) {
        super(context, LAYOUT, new MaterialSkin("minecraft:block/stone"));
    }
}
