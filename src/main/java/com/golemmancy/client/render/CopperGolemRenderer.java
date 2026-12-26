package com.golemmancy.client.render;

import java.util.List;

import com.golemmancy.entity.CopperGolem;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;

/** Golem de cobre: compacto e robusto, com bobina de energia nas costas e pequena antena na cabeça. */
public class CopperGolemRenderer extends HumanoidGolemRenderer<CopperGolem> {
    public static final Layout LAYOUT = new Layout("copper_golem", 6, 6, 13, 3, 13,
            new float[] {0, 9.5F, -7.2F}, new float[] {0, 9.0F, -2.5F}, new float[] {11.0F, -0.5F, 12.5F, 0.2F}, 0.4F);
    public static final List<ModelResourceLocation> MODELS = LAYOUT.models();

    public CopperGolemRenderer(EntityRendererProvider.Context context) {
        super(context, LAYOUT, new MaterialSkin("minecraft:block/copper_block"));
    }
}
