package com.golemmancy.client.render;

import org.joml.Matrix4f;

import com.golemmancy.structure.AnimatedModel;
import com.golemmancy.structure.StationControllerBlock;
import com.golemmancy.structure.StationControllerBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;

/**
 * Desenhista único (GeckoLib) para a parte animada de todas as estruturas multibloco e upgrades.
 *
 * <p><b>Desempenho:</b>
 * <ul>
 *   <li>Estruturas sem {@code animated_model} ou desmontadas são descartadas logo no {@link #shouldRender}.</li>
 *   <li>Estruturas além de {@code max_distance} da câmera não são desenhadas.</li>
 *   <li>Só a parte que se mexe passa por aqui; a parte parada continua no desenho normal do mundo.</li>
 * </ul>
 */
public class AnimatedStructureRenderer extends GeoBlockRenderer<StationControllerBlockEntity> {
    public AnimatedStructureRenderer(BlockEntityRendererProvider.Context context) {
        super(new AnimatedStructureModel());
    }

    @Override
    public boolean shouldRender(StationControllerBlockEntity blockEntity, Vec3 cameraPos) {
        AnimatedModel anim = blockEntity.getAnimatedModel();
        if (anim == null) return false;
        BlockState state = blockEntity.getBlockState();
        if (!state.hasProperty(StationControllerBlock.FORMED) || !state.getValue(StationControllerBlock.FORMED)) {
            return false;
        }
        double maxDist = anim.maxDistance();
        return Vec3.atCenterOf(blockEntity.getBlockPos()).distanceToSqr(cameraPos) <= maxDist * maxDist;
    }

    @Override
    public int getViewDistance() {
        return 96;
    }

    @Override
    public AABB getRenderBoundingBox(StationControllerBlockEntity blockEntity) {
        AnimatedModel anim = blockEntity.getAnimatedModel();
        BlockPos pos = blockEntity.getBlockPos();
        if (anim == null) return new AABB(pos);
        double radius = Math.max(3.0, 2.5 * anim.scale() + anim.center().length());
        return new AABB(pos).inflate(radius);
    }

    @Override
    public void render(StationControllerBlockEntity animatable, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        AnimatedModel anim = animatable.getAnimatedModel();
        if (anim == null) return;
        BlockState state = animatable.getBlockState();
        if (!state.hasProperty(StationControllerBlock.FORMED) || !state.getValue(StationControllerBlock.FORMED)) {
            return;
        }
        // Se um datapack apontar para um arquivo .geo.json ainda ausente, não derruba o jogo.
        ResourceLocation geoLoc = getGeoModel().getModelResource(animatable);
        if (!GeckoLibCache.getBakedModels().containsKey(geoLoc)) return;

        int light = packedLight;
        Level level = animatable.getLevel();
        if (light == 0 && level != null && state.hasProperty(StationControllerBlock.FACING)) {
            BlockPos front = animatable.getBlockPos().relative(state.getValue(StationControllerBlock.FACING));
            light = LevelRenderer.getLightColor(level, front);
            if (light == 0) {
                light = LevelRenderer.getLightColor(level, animatable.getBlockPos().above());
            }
        }
        super.render(animatable, partialTick, poseStack, bufferSource, light, packedOverlay);
    }

    @Override
    public void preRender(PoseStack poseStack, StationControllerBlockEntity animatable, BakedGeoModel model,
                          MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender,
                          float partialTick, int packedLight, int packedOverlay, int colour) {
        this.blockRenderTranslations = new Matrix4f(poseStack.last().pose());
        if (!isReRender) {
            AnimatedModel anim = animatable.getAnimatedModel();
            Direction facing = getFacing(animatable);
            // Mesmo centro e rotação do FormedStructureModel (frente do Blockbench = Norte -Z).
            poseStack.translate(0.5, 0.0, 0.5);
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - facing.toYRot()));
            if (anim != null) {
                Vec3 center = anim.center();
                poseStack.translate(center.x - 0.5, center.y - 0.5, center.z - 0.5);
                float scale = anim.scale();
                if (scale != 1.0F) {
                    poseStack.scale(scale, scale, scale);
                }
            }
        }
    }

    /** Já giramos em {@link #preRender} antes do deslocamento de centro, para estruturas descentradas. */
    @Override
    protected void rotateBlock(Direction facing, PoseStack poseStack) {
    }
}
