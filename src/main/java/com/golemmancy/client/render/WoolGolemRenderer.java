package com.golemmancy.client.render;

import java.util.List;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.WoolGolem;
import com.golemmancy.entity.part.PartSlot;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/**
 * Desenha o golem de lã: um balão de lã com bracinhos, balançando no ar.
 * Mesmo esquema do golem de palha: cada parte é um modelo de bloco (models/entity/wool_golem, gerados por
 * art/models/golems.py), pintado com a lã de onde o golem nasceu.
 */
public class WoolGolemRenderer extends EntityRenderer<WoolGolem> {
    public static final ModelResourceLocation BALLOON = part("wool_golem/balloon");
    public static final ModelResourceLocation LEFT_ARM = part("wool_golem/left_arm");
    public static final ModelResourceLocation RIGHT_ARM = part("wool_golem/right_arm");

    public static final List<ModelResourceLocation> MODELS = List.of(BALLOON, LEFT_ARM, RIGHT_ARM);

    private static ModelResourceLocation part(String path) {
        return ModelResourceLocation.standalone(Golemmancy.id("entity/" + path));
    }

    private static final double ITEM_RENDER_DISTANCE_SQR = 32.0 * 32.0;
    /** O balão e os braços copiam a cor da lã de onde o golem nasceu. */
    private static final MaterialSkin SKIN = new MaterialSkin("minecraft:block/white_wool");

    private final ItemRenderer itemRenderer;

    public WoolGolemRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemRenderer = context.getItemRenderer();
        this.shadowRadius = 0.3F;
    }

    @Override
    public void render(WoolGolem golem, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight) {
        poseStack.pushPose();
        float time = golem.tickCount + partialTick + golem.getId() * 7.0F;
        float bodyYaw = Mth.rotLerp(partialTick, golem.yBodyRotO, golem.yBodyRot);
        boolean woundDown = golem.isWoundDown();

        // Balança devagar, como um balão (sem corda, fica parado e meio caído de lado).
        if (!woundDown) {
            poseStack.translate(0.0, Mth.sin(time * 0.08F) * 0.04, 0.0);
        }
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
        poseStack.mulPose(Axis.ZP.rotationDegrees(woundDown ? 12.0F : Mth.sin(time * 0.05F) * 3.0F));
        if (golem.deathTime > 0) {
            float shrink = Math.max(0.0F, 1.0F - (golem.deathTime + partialTick) / 20.0F);
            poseStack.scale(shrink, shrink, shrink);
        }
        poseStack.translate(-0.5, 0.0, -0.5);

        boolean carrying = golem.isCarrying();
        ItemStack headPart = golem.getPart(PartSlot.HEAD_INDEX);
        ItemStack armsPart = golem.getPart(PartSlot.ARMS_INDEX);
        float useArm = Mth.sin(golem.getAttackAnim(partialTick) * Mth.PI) * 0.8F;
        float wave = Mth.sin(time * 0.12F) * 0.15F;
        float arms = (carrying || !armsPart.isEmpty() ? 0.5F : wave) + useArm;

        VertexConsumer vertices = buffers.getBuffer(Sheets.cutoutBlockSheet());
        int overlay = LivingEntityRenderer.getOverlayCoords(golem, 0.0F);

        Block material = golem.getMaterialBlock();
        GolemPartModels.render(poseStack, vertices, SKIN.quads(BALLOON, material), packedLight, overlay);
        renderArm(poseStack, vertices, SKIN.quads(LEFT_ARM, material), 3, arms, packedLight, overlay);
        renderArm(poseStack, vertices, SKIN.quads(RIGHT_ARM, material), 13, arms, packedLight, overlay);

        if (!armsPart.isEmpty()) {
            // O cesto fica pendurado embaixo do balão.
            poseStack.pushPose();
            poseStack.translate(0.0, -2.0 / 16.0, -1.0 / 16.0);
            GolemPartModels.render(poseStack, vertices, GolemPartModels.forPart(armsPart.getItem()), packedLight, overlay);
            poseStack.popPose();
        }
        if (!headPart.isEmpty()) {
            poseStack.pushPose();
            poseStack.translate(0.0, 14.0 / 16.0, 0.0);
            GolemPartModels.render(poseStack, vertices, GolemPartModels.forPart(headPart.getItem()), packedLight, overlay);
            poseStack.popPose();
        }

        if (carrying && entityRenderDispatcher.distanceToSqr(golem) < ITEM_RENDER_DISTANCE_SQR) {
            poseStack.pushPose();
            poseStack.translate(0.5, 2.0 / 16.0, 0.5 - 4.0 / 16.0);
            itemRenderer.renderStatic(golem.getCarried(), ItemDisplayContext.GROUND, packedLight, OverlayTexture.NO_OVERLAY,
                    poseStack, buffers, golem.level(), golem.getId());
            poseStack.popPose();
        }

        poseStack.popPose();
        super.render(golem, entityYaw, partialTick, poseStack, buffers, packedLight);
    }

    /** Braço preso na lateral do balão, girando para frente (em pixels). */
    private static void renderArm(PoseStack poseStack, VertexConsumer vertices, List<BakedQuad> quads,
                                  float pivotX, float pitch, int light, int overlay) {
        poseStack.pushPose();
        poseStack.translate(pivotX / 16.0, 9.0 / 16.0, 8.0 / 16.0);
        poseStack.mulPose(Axis.XP.rotation(pitch));
        poseStack.translate(-pivotX / 16.0, -9.0 / 16.0, -8.0 / 16.0);
        GolemPartModels.render(poseStack, vertices, quads, light, overlay);
        poseStack.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(WoolGolem golem) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
