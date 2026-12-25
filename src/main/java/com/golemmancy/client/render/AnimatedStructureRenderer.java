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
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.cache.GeckoLibCache;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;

/**
 * Desenhista único (GeckoLib) para a parte animada de todas as estruturas multibloco e upgrades.
 *
 * <p><b>Otimizações de desempenho:</b>
 * <ul>
 *   <li>Estruturas sem {@code animated_model} ou desmontadas são descartadas logo no {@link #shouldRender}.</li>
 *   <li>Distância calculada com primitivas (zero alocações por quadro) e respeita {@code max_distance}.</li>
 *   <li><b>Frustum Culling apertado:</b> {@link #getRenderBoundingBox} devolve a AABB exata em cache da máquina.</li>
 *   <li><b>Occlusion Culling leve em cache:</b> acima de 10 blocos, estruturas completamente atrás de paredes
 *       sólidas (5 amostras de linha de visão, cacheadas por ~8–11 ticks) não gastam nenhum ciclo de GeckoLib.</li>
 *   <li>Só a parte que se mexe passa por aqui; toda a casca parada fica no {@code formed_model} estático da chunk.</li>
 * </ul>
 */
public class AnimatedStructureRenderer extends GeoBlockRenderer<StationControllerBlockEntity> {
    /** Distância mínima (ao quadrado) para ativar o teste de oclusão (perto = nunca faz pop-in). */
    private static final double OCCLUSION_MIN_DIST_SQ = 10.0 * 10.0;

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
        AABB box = blockEntity.getCachedAnimatedRenderBox();
        double cx = (box.minX + box.maxX) * 0.5;
        double cy = (box.minY + box.maxY) * 0.5;
        double cz = (box.minZ + box.maxZ) * 0.5;
        double dx = cx - cameraPos.x;
        double dy = cy - cameraPos.y;
        double dz = cz - cameraPos.z;
        double distSq = dx * dx + dy * dy + dz * dz;
        double maxDist = anim.maxDistance();
        if (distSq > maxDist * maxDist) {
            return false;
        }
        Level level = blockEntity.getLevel();
        if (level != null && distSq > OCCLUSION_MIN_DIST_SQ) {
            boolean occluded = blockEntity.checkOrUpdateOccluded(
                    level.getGameTime(), cameraPos.x, cameraPos.y, cameraPos.z,
                    () -> isOccludedByWalls(level, cameraPos, box));
            if (occluded) return false;
        }
        return true;
    }

    /**
     * Testa até 5 pontos da caixa da estrutura (centro + 4 cantos opostos). Assim que 1 ponto for visível
     * (sem bater em bloco sólido fora da própria caixa), retorna {@code false} imediatamente.
     */
    private static boolean isOccludedByWalls(Level level, Vec3 cam, AABB box) {
        AABB selfZone = box.inflate(0.75);
        double cx = (box.minX + box.maxX) * 0.5;
        double cy = (box.minY + box.maxY) * 0.5;
        double cz = (box.minZ + box.maxZ) * 0.5;
        if (isPointVisible(level, cam, cx, cy, cz, selfZone)) return false;
        if (isPointVisible(level, cam, box.minX + 0.25, box.maxY - 0.25, box.minZ + 0.25, selfZone)) return false;
        if (isPointVisible(level, cam, box.maxX - 0.25, box.maxY - 0.25, box.maxZ - 0.25, selfZone)) return false;
        if (isPointVisible(level, cam, box.minX + 0.25, box.minY + 0.25, box.maxZ - 0.25, selfZone)) return false;
        if (isPointVisible(level, cam, box.maxX - 0.25, box.minY + 0.25, box.minZ + 0.25, selfZone)) return false;
        return true;
    }

    private static boolean isPointVisible(Level level, Vec3 cam, double tx, double ty, double tz, AABB selfZone) {
        BlockHitResult hit = level.clip(new ClipContext(
                cam, new Vec3(tx, ty, tz), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE,
                net.minecraft.world.phys.shapes.CollisionContext.empty()));
        if (hit.getType() == HitResult.Type.MISS) return true;
        Vec3 loc = hit.getLocation();
        return selfZone.contains(loc.x, loc.y, loc.z);
    }

    @Override
    public int getViewDistance() {
        return 72;
    }

    @Override
    public AABB getRenderBoundingBox(StationControllerBlockEntity blockEntity) {
        return blockEntity.getCachedAnimatedRenderBox();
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
