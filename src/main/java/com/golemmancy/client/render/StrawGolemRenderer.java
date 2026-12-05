package com.golemmancy.client.render;

import java.util.List;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.StrawGolem;
import com.golemmancy.entity.part.PartSlot;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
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

/**
 * Desenha o golem de palha.
 * Cada parte do corpo é um modelo no formato de bloco do Minecraft (arquivos em models/entity),
 * usando as texturas dos blocos do próprio jogo. Aqui cada parte é posicionada e animada.
 * As peças encaixadas (cérebro, braços, coração) aparecem por cima do corpo.
 */
public class StrawGolemRenderer extends EntityRenderer<StrawGolem> {
    public static final ModelResourceLocation BODY = part("straw_golem/body");
    public static final ModelResourceLocation HEAD = part("straw_golem/head");
    public static final ModelResourceLocation LEFT_ARM = part("straw_golem/left_arm");
    public static final ModelResourceLocation RIGHT_ARM = part("straw_golem/right_arm");
    public static final ModelResourceLocation LEFT_LEG = part("straw_golem/left_leg");
    public static final ModelResourceLocation RIGHT_LEG = part("straw_golem/right_leg");

    /** Modelos do corpo (os das peças são registrados à parte, em {@link GolemPartModels}). */
    public static final List<ModelResourceLocation> MODELS =
            List.of(BODY, HEAD, LEFT_ARM, RIGHT_ARM, LEFT_LEG, RIGHT_LEG);

    private static ModelResourceLocation part(String path) {
        return ModelResourceLocation.standalone(Golemmancy.id("entity/" + path));
    }

    /** Distância máxima (32 blocos, ao quadrado) em que a carga do golem é desenhada. */
    private static final double ITEM_RENDER_DISTANCE_SQR = 32.0 * 32.0;

    private final ItemRenderer itemRenderer;

    public StrawGolemRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.itemRenderer = context.getItemRenderer();
        this.shadowRadius = 0.35F;
    }

    @Override
    public void render(StrawGolem golem, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight) {
        poseStack.pushPose();

        float bodyYaw = Mth.rotLerp(partialTick, golem.yBodyRotO, golem.yBodyRot);
        float headYaw = Mth.rotLerp(partialTick, golem.yHeadRotO, golem.yHeadRot) - bodyYaw;
        float headPitch = golem.getViewXRot(partialTick);

        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
        if (golem.deathTime > 0) {
            // Tomba de lado ao morrer, como os mobs do jogo.
            float fall = Math.min(1.0F, Mth.sqrt((golem.deathTime + partialTick - 1.0F) / 20.0F * 1.6F));
            poseStack.mulPose(Axis.ZP.rotationDegrees(fall * 90.0F));
        }
        // Os modelos vão de 0 a 16 pixels; centraliza no golem.
        poseStack.translate(-0.5, 0.0, -0.5);

        // ---- animação
        float walkPos = golem.walkAnimation.position(partialTick);
        float walkSpeed = Math.min(golem.walkAnimation.speed(partialTick), 1.0F);
        float legSwing = Mth.cos(walkPos * 0.6662F) * 1.2F * walkSpeed;
        float useArm = Mth.sin(golem.getAttackAnim(partialTick) * Mth.PI) * 1.0F;
        boolean carrying = golem.isCarrying();
        ItemStack headPart = golem.getPart(PartSlot.HEAD_INDEX);
        ItemStack armsPart = golem.getPart(PartSlot.ARMS_INDEX);
        ItemStack corePart = golem.getPart(PartSlot.FIRST_CORE_INDEX);
        boolean holdsArmsPart = !armsPart.isEmpty();
        // Carregando (ou segurando o cesto): braços esticados para frente. Andando sem nada: balançam.
        boolean armsForward = carrying || holdsArmsPart;
        float leftArm = armsForward ? 1.1F : -legSwing * 0.6F;
        float rightArm = armsForward ? 1.1F : legSwing * 0.6F;

        VertexConsumer vertices = buffers.getBuffer(Sheets.cutoutBlockSheet());
        int overlay = LivingEntityRenderer.getOverlayCoords(golem, 0.0F);

        renderPart(poseStack, vertices, LEFT_LEG, 6, 5, 8, legSwing, 0, packedLight, overlay);
        renderPart(poseStack, vertices, RIGHT_LEG, 10, 5, 8, -legSwing, 0, packedLight, overlay);
        renderPart(poseStack, vertices, BODY, 8, 0, 8, 0, 0, packedLight, overlay);
        renderPart(poseStack, vertices, LEFT_ARM, 3, 12, 8, leftArm + useArm, 0, packedLight, overlay);
        renderPart(poseStack, vertices, RIGHT_ARM, 13, 12, 8, rightArm + useArm, 0, packedLight, overlay);

        // Peças do corpo: os modelos delas têm o centro em x=8, z=8 e a base em y=0.
        if (holdsArmsPart) {
            // O cesto fica na frente do peito, entre as mãos.
            renderOffset(poseStack, vertices, armsPart, 0, 6.5F, -5.5F, packedLight, overlay);
        }
        if (!corePart.isEmpty()) {
            // A placa fica presa no peito.
            renderOffset(poseStack, vertices, corePart, 0, 6, -3, packedLight, overlay);
        }

        // Cabeça + cérebro (chapéu) giram juntos, seguindo o olhar.
        poseStack.pushPose();
        pivot(poseStack, 8, 12, 8, -headPitch * Mth.DEG_TO_RAD, -headYaw * Mth.DEG_TO_RAD);
        poseStack.translate(0.0, 12 / 16.0, 0.0);
        renderModel(poseStack, vertices, HEAD, packedLight, overlay);
        if (!headPart.isEmpty()) {
            poseStack.translate(0.0, 6 / 16.0, 0.0);
            renderModel(poseStack, vertices, GolemPartModels.forPart(headPart.getItem()), packedLight, overlay);
        }
        poseStack.popPose();

        // A carga aparece entre as mãos, ou dentro do cesto
        // (só de perto: de longe ninguém vê, e cada item custa um desenho a mais).
        if (carrying && entityRenderDispatcher.distanceToSqr(golem) < ITEM_RENDER_DISTANCE_SQR) {
            ItemStack carried = golem.getCarried();
            poseStack.pushPose();
            poseStack.translate(0.5, (holdsArmsPart ? 9.5 : 8) / 16.0, (holdsArmsPart ? 2.5 : 2) / 16.0);
            itemRenderer.renderStatic(carried, ItemDisplayContext.GROUND, packedLight, OverlayTexture.NO_OVERLAY,
                    poseStack, buffers, golem.level(), golem.getId());
            poseStack.popPose();
        }

        poseStack.popPose();
        super.render(golem, entityYaw, partialTick, poseStack, buffers, packedLight);
    }

    /** Desenha uma parte girando em volta do ponto de articulação (em pixels). */
    private static void renderPart(PoseStack poseStack, VertexConsumer vertices, ModelResourceLocation model,
                                   float pivotX, float pivotY, float pivotZ, float pitch, float yaw,
                                   int light, int overlay) {
        poseStack.pushPose();
        pivot(poseStack, pivotX, pivotY, pivotZ, pitch, yaw);
        renderModel(poseStack, vertices, model, light, overlay);
        poseStack.popPose();
    }

    /** Desenha a peça encaixada deslocada (em pixels) da posição do corpo. */
    private static void renderOffset(PoseStack poseStack, VertexConsumer vertices, ItemStack part,
                                     float x, float y, float z, int light, int overlay) {
        poseStack.pushPose();
        poseStack.translate(x / 16.0, y / 16.0, z / 16.0);
        renderModel(poseStack, vertices, GolemPartModels.forPart(part.getItem()), light, overlay);
        poseStack.popPose();
    }

    private static void pivot(PoseStack poseStack, float x, float y, float z, float pitch, float yaw) {
        poseStack.translate(x / 16.0, y / 16.0, z / 16.0);
        if (yaw != 0) poseStack.mulPose(Axis.YP.rotation(yaw));
        if (pitch != 0) poseStack.mulPose(Axis.XP.rotation(pitch));
        poseStack.translate(-x / 16.0, -y / 16.0, -z / 16.0);
    }

    private static void renderModel(PoseStack poseStack, VertexConsumer vertices, ModelResourceLocation location,
                                    int light, int overlay) {
        GolemPartModels.render(poseStack, vertices, location, light, overlay);
    }

    @Override
    public ResourceLocation getTextureLocation(StrawGolem golem) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
