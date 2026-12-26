package com.golemmancy.client.render;

import java.util.List;

import com.golemmancy.entity.ClayGolem;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;

/** Golem de argila: humanoide médio de terracota, mais encorpado que a palha e mais baixo que a madeira. */
public class ClayGolemRenderer extends HumanoidGolemRenderer<ClayGolem> {
    public static final Layout LAYOUT = new Layout("clay_golem", 7, 6, 16, 2.5F, 16,
            new float[] {0, 10.5F, -7.2F}, new float[] {0, 10.0F, -2.5F}, new float[] {12.5F, -0.5F, 14.0F, 0.2F}, 0.4F);
    public static final List<ModelResourceLocation> MODELS = LAYOUT.models();

    public ClayGolemRenderer(EntityRendererProvider.Context context) {
        super(context, LAYOUT, new MaterialSkin("minecraft:block/terracotta"));
    }
}
