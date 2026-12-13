package com.golemmancy.client.render;

import java.util.List;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.FleshBlob;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;

/**
 * Renderizador do {@link FleshBlob}: desenha o modelo pronto {@code models/entity/flesh_blob.json}
 * pulsando levemente e escalado conforme o nível (Menor, Voraz, Abissal).
 */
public class FleshBlobRenderer extends EntityRenderer<FleshBlob> {
    public static final ModelResourceLocation MODEL =
            ModelResourceLocation.standalone(Golemmancy.id("entity/flesh_blob"));
    public static final List<ModelResourceLocation> MODELS = List.of(MODEL);

    public FleshBlobRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.45F;
    }

    @Override
    public void render(FleshBlob blob, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight) {
        float baseScale = blob.getVisualScale();
        this.shadowRadius = 0.45F * baseScale;
        super.render(blob, entityYaw, partialTick, poseStack, buffers, packedLight);
        float pulse = 1.0F + 0.05F * Mth.sin((blob.tickCount + partialTick) * 0.25F);
        float rotY = Mth.lerp(partialTick, blob.yBodyRotO, blob.yBodyRot);

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - rotY));
        poseStack.scale(baseScale * pulse, baseScale / pulse, baseScale * pulse);
        poseStack.translate(-0.5F, 0.0F, -0.5F);

        int overlay = OverlayTexture.pack(OverlayTexture.u(0.0F),
                OverlayTexture.v(blob.hurtTime > 0 || blob.deathTime > 0));
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));
        GolemPartModels.render(poseStack, consumer, MODEL, packedLight, overlay);
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(FleshBlob entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
