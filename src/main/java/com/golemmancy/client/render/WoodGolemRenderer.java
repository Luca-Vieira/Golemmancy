package com.golemmancy.client.render;

import java.util.List;

import com.golemmancy.entity.WoodGolem;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;

/** Golem de madeira: alto e fino, tipo tronco (pernas e braços compridos). */
public class WoodGolemRenderer extends HumanoidGolemRenderer<WoodGolem> {
    public static final Layout LAYOUT = new Layout("wood_golem", 10, 6, 20, 4, 20,
            new float[] {0, 14.2F, -8.2F}, new float[] {0, 13.5F, -2.5F}, new float[] {15.7F, -1.1F, 17.2F, -0.4F}, 0.35F);
    public static final List<ModelResourceLocation> MODELS = LAYOUT.models();

    public WoodGolemRenderer(EntityRendererProvider.Context context) {
        super(context, LAYOUT, new MaterialSkin("minecraft:block/oak_log", "minecraft:block/oak_log_top"));
    }
}
