package com.golemmancy.client.render;

import java.util.List;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.MotherGolem;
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
 * Renderizador da {@link MotherGolem}: modelo 3D imponente em escala 2× com leve respiração/pulso.
 */
public class MotherGolemRenderer extends EntityRenderer<MotherGolem> {
    public static final ModelResourceLocation MODEL =
            ModelResourceLocation.standalone(Golemmancy.id("entity/mother_golem"));
    public static final List<ModelResourceLocation> MODELS = List.of(MODEL);

    public MotherGolemRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.95F;
    }

    @Override
    public void render(MotherGolem mother, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight) {
        super.render(mother, entityYaw, partialTick, poseStack, buffers, packedLight);
        float rotY = Mth.lerp(partialTick, mother.yBodyRotO, mother.yBodyRot);
        float bob = 0.04F * Mth.sin((mother.tickCount + partialTick) * 0.15F);
        float scale = mother.isAwakenedPhase() ? 2.15F : 2.0F;

        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - rotY));
        poseStack.translate(0.0F, bob, 0.0F);
        poseStack.scale(scale, scale, scale);
        poseStack.translate(-0.5F, 0.0F, -0.5F);

        int overlay = OverlayTexture.pack(OverlayTexture.u(0.0F),
                OverlayTexture.v(mother.hurtTime > 0 || mother.deathTime > 0));
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));
        GolemPartModels.render(poseStack, consumer, MODEL, packedLight, overlay);
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(MotherGolem entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
