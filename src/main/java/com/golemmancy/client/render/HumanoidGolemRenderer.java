package com.golemmancy.client.render;

import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.BaseGolem;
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
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

/**
 * Desenha um golem "de pé" (cabeça, corpo, dois braços e duas pernas): palha, madeira...
 * Cada parte do corpo é um modelo no formato de bloco do Minecraft (arquivos em models/entity/<golem>,
 * gerados por art/models), usando a textura do bloco do material. Aqui cada parte é posicionada e animada;
 * cada material só diz as medidas dele ({@link Layout}) e, se tiver variantes, o {@link MaterialSkin}
 * que pinta o corpo com o bloco de onde o golem nasceu.
 * As peças encaixadas (cérebro, braços, coração) aparecem por cima do corpo.
 */
public class HumanoidGolemRenderer<T extends BaseGolem> extends EntityRenderer<T> {
    /**
     * As medidas de um golem, em pixels (16 = um bloco).
     *
     * @param folder       pasta dos modelos em models/entity
     * @param legPivotY    altura do quadril (onde as pernas giram)
     * @param leftLegX     x do quadril esquerdo (o direito é espelhado: 16 - x)
     * @param armPivotY    altura do ombro
     * @param leftArmX     x do ombro esquerdo (o direito é espelhado: 16 - x)
     * @param headY        altura do pescoço (base da cabeça)
     * @param armsPart     deslocamento da peça dos braços (cesto, luvas...): x, y, z
     * @param corePart     deslocamento da peça do coração (placa...): x, y, z
     * @param carried      onde a carga aparece: y, z (sem peça nos braços) e y, z (com peça)
     */
    public record Layout(String folder, float legPivotY, float leftLegX, float armPivotY, float leftArmX, float headY,
                         float[] armsPart, float[] corePart, float[] carried, float shadow) {
        public ModelResourceLocation model(String name) {
            return ModelResourceLocation.standalone(Golemmancy.id("entity/" + folder + "/" + name));
        }

        /** Modelos do corpo (os das peças são registrados à parte, em {@link GolemPartModels}). */
        public List<ModelResourceLocation> models() {
            return List.of(model("body"), model("head"), model("left_arm"), model("right_arm"), model("left_leg"), model("right_leg"));
        }
    }

    private final Layout layout;
    private final ModelResourceLocation body;
    private final ModelResourceLocation head;
    private final ModelResourceLocation leftArm;
    private final ModelResourceLocation rightArm;
    private final ModelResourceLocation leftLeg;
    private final ModelResourceLocation rightLeg;

    /** Distância máxima (32 blocos, ao quadrado) em que a carga do golem é desenhada. */
    private static final double ITEM_RENDER_DISTANCE_SQR = 32.0 * 32.0;

    private final ItemRenderer itemRenderer;
    /** Troca a textura do corpo pela do bloco de origem; null = material sem variantes (palha, ferro). */
    @Nullable
    private final MaterialSkin skin;

    public HumanoidGolemRenderer(EntityRendererProvider.Context context, Layout layout) {
        this(context, layout, null);
    }

    public HumanoidGolemRenderer(EntityRendererProvider.Context context, Layout layout, @Nullable MaterialSkin skin) {
        super(context);
        this.skin = skin;
        this.itemRenderer = context.getItemRenderer();
        this.layout = layout;
        this.shadowRadius = layout.shadow();
        this.body = layout.model("body");
        this.head = layout.model("head");
        this.leftArm = layout.model("left_arm");
        this.rightArm = layout.model("right_arm");
        this.leftLeg = layout.model("left_leg");
        this.rightLeg = layout.model("right_leg");
    }

    @Override
    public void render(T golem, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight) {
        poseStack.pushPose();

        float bodyYaw = Mth.rotLerp(partialTick, golem.yBodyRotO, golem.yBodyRot);
        boolean woundDown = golem.isWoundDown();
        float headYaw = woundDown ? 0.0F : Mth.rotLerp(partialTick, golem.yHeadRotO, golem.yHeadRot) - bodyYaw;
        float headPitch = woundDown ? 35.0F : golem.getViewXRot(partialTick);

        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - bodyYaw));
        if (golem.deathTime > 0) {
            // Tomba de lado ao morrer, como os mobs do jogo.
            float fall = Math.min(1.0F, Mth.sqrt((golem.deathTime + partialTick - 1.0F) / 20.0F * 1.6F));
            poseStack.mulPose(Axis.ZP.rotationDegrees(fall * 90.0F));
        }
        // Animação de trabalho dentro de uma estrutura (D104): escolhida nos dados da forma.
        com.golemmancy.entity.GolemWorkAnimation work = woundDown || golem.isRunningWheel()
                ? com.golemmancy.entity.GolemWorkAnimation.NONE : golem.getWorkAnimation();
        float time = golem.tickCount + partialTick;
        if (work == com.golemmancy.entity.GolemWorkAnimation.SPIN) {
            poseStack.mulPose(Axis.YP.rotationDegrees(time * 9.0F));
        } else if (work == com.golemmancy.entity.GolemWorkAnimation.HOP) {
            poseStack.translate(0.0, Math.abs(Mth.sin(time * 0.35F)) * 0.18, 0.0);
        }
        // Os modelos vão de 0 a 16 pixels; centraliza no golem.
        poseStack.translate(-0.5, 0.0, -0.5);

        // ---- animação
        float legSwing;
        if (woundDown) {
            legSwing = 0.0F;
        } else if (golem.isRunningWheel()) {
            legSwing = Mth.cos(time * 0.7F) * 1.1F;
        } else if (work == com.golemmancy.entity.GolemWorkAnimation.HOP) {
            legSwing = Mth.cos(time * 0.35F) * 0.8F;
        } else {
            float walkPos = golem.walkAnimation.position(partialTick);
            float walkSpeed = Math.min(golem.walkAnimation.speed(partialTick), 1.0F);
            legSwing = Mth.cos(walkPos * 0.6662F) * 1.2F * walkSpeed;
        }
        float useArm = Mth.sin(golem.getAttackAnim(partialTick) * Mth.PI) * 1.0F;
        ItemStack carried = golem.getShownCarried();
        boolean carrying = !carried.isEmpty();
        ItemStack headPart = golem.getPart(PartSlot.HEAD_INDEX);
        ItemStack armsPart = golem.getPart(PartSlot.ARMS_INDEX);
        ItemStack legsPart = golem.getPart(PartSlot.LEGS_INDEX);
        ItemStack corePart = golem.getPart(PartSlot.FIRST_CORE_INDEX);
        boolean holdsArmsPart = !armsPart.isEmpty();
        // Carregando (ou segurando o cesto): braços esticados para frente. Andando sem nada: balançam.
        boolean armsForward = carrying || holdsArmsPart;
        float leftArmSwing = armsForward ? 1.1F : -legSwing * 0.6F;
        float rightArmSwing = armsForward ? 1.1F : legSwing * 0.6F;
        switch (work) {
            case HAMMER -> {
                // Um braço de cada vez sobe e desce com força.
                leftArmSwing = 1.3F + Math.max(0.0F, Mth.sin(time * 0.32F)) * 1.4F;
                rightArmSwing = 1.3F + Math.max(0.0F, -Mth.sin(time * 0.32F)) * 1.4F;
            }
            case HANDS -> {
                // Braços à frente, mexendo rápido e alternado.
                leftArmSwing = 1.15F + Mth.sin(time * 0.9F) * 0.22F;
                rightArmSwing = 1.15F - Mth.sin(time * 0.9F) * 0.22F;
            }
            case SPIN -> {
                leftArmSwing = 1.5F;
                rightArmSwing = 1.5F;
            }
            default -> { }
        }

        VertexConsumer vertices = buffers.getBuffer(Sheets.cutoutBlockSheet());
        int overlay = LivingEntityRenderer.getOverlayCoords(golem, 0.0F);

        Layout l = layout;
        Block material = skin != null ? golem.getMaterialBlock() : null;
        Map<Item, GolemPartAdjustments.Adjust> adjust = GolemPartAdjustments.forGolem(l.folder());
        if (!legsPart.isEmpty()) {
            poseStack.pushPose();
            adjust(poseStack, adjust, legsPart, 8, 0, 8);
            renderModel(poseStack, vertices, GolemPartModels.forPart(legsPart.getItem()), packedLight, overlay);
            poseStack.popPose();
        } else {
            renderPart(poseStack, vertices, bodyQuads(leftLeg, material), l.leftLegX(), l.legPivotY(), 8, legSwing, 0, packedLight, overlay);
            renderPart(poseStack, vertices, bodyQuads(rightLeg, material), 16 - l.leftLegX(), l.legPivotY(), 8, -legSwing, 0, packedLight, overlay);
        }
        renderPart(poseStack, vertices, bodyQuads(body, material), 8, 0, 8, 0, 0, packedLight, overlay);
        renderPart(poseStack, vertices, bodyQuads(leftArm, material), l.leftArmX(), l.armPivotY(), 8, leftArmSwing + useArm, 0, packedLight, overlay);
        renderPart(poseStack, vertices, bodyQuads(rightArm, material), 16 - l.leftArmX(), l.armPivotY(), 8, rightArmSwing + useArm, 0, packedLight, overlay);

        // Peças do corpo: os modelos delas têm o centro em x=8, z=8 e a base em y=0.
        if (holdsArmsPart && armsPart.is(HELD_IN_HAND)) {
            // Ferramenta de mão (espada, picareta...): o modelo tem a origem na mão e acompanha o braço esquerdo.
            // Desfaz a inclinação fixa do braço para a ferramenta ficar como foi desenhada; só o golpe a inclina.
            poseStack.pushPose();
            pivot(poseStack, l.leftArmX(), l.armPivotY(), 8, leftArmSwing + useArm, 0);
            poseStack.translate(l.leftArmX() / 16.0, handY() / 16.0, 0.5);
            poseStack.mulPose(Axis.XP.rotation(-leftArmSwing));
            adjust(poseStack, adjust, armsPart, 0, 0, 0);
            renderModel(poseStack, vertices, GolemPartModels.forPart(armsPart.getItem()), packedLight, overlay);
            poseStack.popPose();
        } else if (holdsArmsPart) {
            // O cesto fica na frente do peito, entre as mãos.
            renderOffset(poseStack, vertices, armsPart, adjust, l.armsPart()[0], l.armsPart()[1], l.armsPart()[2], packedLight, overlay);
        }
        if (!corePart.isEmpty()) {
            // A placa fica presa no peito.
            renderOffset(poseStack, vertices, corePart, adjust, l.corePart()[0], l.corePart()[1], l.corePart()[2], packedLight, overlay);
        }

        // Cabeça + cérebro (chapéu) giram juntos, seguindo o olhar.
        poseStack.pushPose();
        pivot(poseStack, 8, l.headY(), 8, -headPitch * Mth.DEG_TO_RAD, -headYaw * Mth.DEG_TO_RAD);
        poseStack.translate(0.0, l.headY() / 16.0, 0.0);
        GolemPartModels.render(poseStack, vertices, bodyQuads(head, material), packedLight, overlay);
        if (!headPart.isEmpty()) {
            poseStack.translate(0.0, 6 / 16.0, 0.0);
            adjust(poseStack, adjust, headPart, 8, 0, 8);
            renderModel(poseStack, vertices, GolemPartModels.forPart(headPart.getItem()), packedLight, overlay);
        }
        poseStack.popPose();

        // A carga aparece entre as mãos, ou dentro do cesto
        // (só de perto: de longe ninguém vê, e cada item custa um desenho a mais).
        if (carrying && entityRenderDispatcher.distanceToSqr(golem) < ITEM_RENDER_DISTANCE_SQR) {
            poseStack.pushPose();
            float[] at = l.carried();
            poseStack.translate(0.5, (holdsArmsPart ? at[2] : at[0]) / 16.0, (holdsArmsPart ? at[3] : at[1]) / 16.0);
            itemRenderer.renderStatic(carried, ItemDisplayContext.GROUND, packedLight, OverlayTexture.NO_OVERLAY,
                    poseStack, buffers, golem.level(), golem.getId());
            poseStack.popPose();
        }

        poseStack.popPose();
        super.render(golem, entityYaw, partialTick, poseStack, buffers, packedLight);
    }

    /** Peças de braço desenhadas com a origem na mão (etiqueta de item, extensível por dados). */
    public static final TagKey<Item> HELD_IN_HAND = TagKey.create(Registries.ITEM, Golemmancy.id("held_in_hand"));

    /** Altura da mão (ponta de baixo do braço esquerdo, em pixels), tirada do modelo e guardada. */
    private List<BakedQuad> handQuads;
    private float handY;

    private float handY() {
        List<BakedQuad> quads = GolemPartModels.quads(leftArm);
        if (quads != handQuads) {
            float min = Float.MAX_VALUE;
            for (BakedQuad quad : quads) {
                int[] v = quad.getVertices();
                int stride = v.length / 4;
                for (int i = 0; i < 4; i++) min = Math.min(min, Float.intBitsToFloat(v[i * stride + 1]));
            }
            handY = min == Float.MAX_VALUE ? 0 : min * 16.0F;
            handQuads = quads;
        }
        return handY;
    }

    /** As faces de uma parte do corpo, já pintadas com o bloco de origem quando houver. */
    private List<BakedQuad> bodyQuads(ModelResourceLocation model, @Nullable Block material) {
        return skin != null ? skin.quads(model, material) : GolemPartModels.quads(model);
    }

    /** Desenha uma parte girando em volta do ponto de articulação (em pixels). */
    private static void renderPart(PoseStack poseStack, VertexConsumer vertices, List<BakedQuad> quads,
                                   float pivotX, float pivotY, float pivotZ, float pitch, float yaw,
                                   int light, int overlay) {
        poseStack.pushPose();
        pivot(poseStack, pivotX, pivotY, pivotZ, pitch, yaw);
        GolemPartModels.render(poseStack, vertices, quads, light, overlay);
        poseStack.popPose();
    }

    /** Desenha a peça encaixada deslocada (em pixels) da posição do corpo. */
    private static void renderOffset(PoseStack poseStack, VertexConsumer vertices, ItemStack part,
                                     Map<Item, GolemPartAdjustments.Adjust> adjust,
                                     float x, float y, float z, int light, int overlay) {
        poseStack.pushPose();
        poseStack.translate(x / 16.0, y / 16.0, z / 16.0);
        adjust(poseStack, adjust, part, 8, 0, 8);
        renderModel(poseStack, vertices, GolemPartModels.forPart(part.getItem()), light, overlay);
        poseStack.popPose();
    }

    /** Ajuste fino feito à mão para esta peça neste golem (se houver), em volta do ponto de encaixe. */
    private static void adjust(PoseStack poseStack, Map<Item, GolemPartAdjustments.Adjust> adjust, ItemStack part,
                               float px, float py, float pz) {
        GolemPartAdjustments.Adjust a = GolemPartAdjustments.get(adjust, part.getItem());
        if (a != null) a.apply(poseStack, px, py, pz);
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
    public ResourceLocation getTextureLocation(T golem) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
