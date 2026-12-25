package com.golemmancy.client.render;

import java.util.OptionalDouble;
import java.util.UUID;

import javax.annotation.Nullable;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.BaseGolem;
import com.golemmancy.registry.ModDataComponents;
import com.golemmancy.registry.ModItems;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * Com a Batuta na mão e um golem selecionado, contorna os blocos ligados a ele:
 * azul = entrada do golem (coleta), laranja = saída do golem (entrega), verde = área de trabalho
 * (e o bloco do centro dela).
 * Os contornos aparecem através das paredes, como uma silhueta, para achar os baús fácil.
 */
@EventBusSubscriber(modid = Golemmancy.MODID, value = Dist.CLIENT)
public final class RouteHighlighter {
    /** Azul: entrada do golem (ponto de coleta). */
    private static final float[] INPUT_COLOR = {0.25F, 0.55F, 1.0F};
    /** Laranja: saída do golem (ponto de entrega). */
    private static final float[] OUTPUT_COLOR = {1.0F, 0.55F, 0.1F};
    /** Verde: área de trabalho (plantação). */
    private static final float[] AREA_COLOR = {0.35F, 0.95F, 0.35F};
    /** Amarelo: estação de carregamento atribuída ao golem. */
    private static final float[] CHARGER_COLOR = {1.0F, 0.9F, 0.25F};
    /** Ciano: pontos de caminho intermediários (Waypoints — §4.4). */
    private static final float[] WAYPOINT_COLOR = {0.15F, 0.90F, 0.95F};
    /** Magenta: Armário de Peças da Programação Avançada (§4.7). */
    private static final float[] WARDROBE_COLOR = {0.85F, 0.25F, 0.95F};
    /** Contorno discreto em volta do próprio golem selecionado. */
    private static final float[] GOLEM_COLOR = {1.0F, 1.0F, 1.0F};

    /** Linhas grossas desenhadas por cima de tudo (sem teste de profundidade). */
    private static final RenderType SILHOUETTE_LINES = RenderType.create(
            "golemmancy_silhouette_lines",
            DefaultVertexFormat.POSITION_COLOR_NORMAL,
            VertexFormat.Mode.LINES,
            1536,
            RenderType.CompositeState.builder()
                    .setShaderState(RenderStateShard.RENDERTYPE_LINES_SHADER)
                    .setLineState(new RenderStateShard.LineStateShard(OptionalDouble.of(3.0)))
                    .setLayeringState(RenderStateShard.VIEW_OFFSET_Z_LAYERING)
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setOutputState(RenderStateShard.ITEM_ENTITY_TARGET)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .setCullState(RenderStateShard.NO_CULL)
                    .setDepthTestState(RenderStateShard.NO_DEPTH_TEST)
                    .createCompositeState(false));

    private RouteHighlighter() {}

    @SubscribeEvent
    static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;

        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.level == null) return;

        UUID selected = selectedGolem(player);
        if (selected == null) return;
        BaseGolem golem = findGolem(minecraft, selected);
        if (golem == null) return;

        PoseStack poseStack = event.getPoseStack();
        Vec3 camera = event.getCamera().getPosition();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(SILHOUETTE_LINES);

        poseStack.pushPose();
        poseStack.translate(-camera.x, -camera.y, -camera.z);

        for (BlockPos pickup : golem.getPickupPositions()) {
            box(poseStack, lines, new AABB(pickup).inflate(0.004), INPUT_COLOR, 1.0F);
        }
        for (BlockPos dropoff : golem.getDropoffPositions()) {
            box(poseStack, lines, new AABB(dropoff).inflate(0.004), OUTPUT_COLOR, 1.0F);
        }
        BlockPos charger = golem.getChargerPos();
        if (charger != null) box(poseStack, lines, new AABB(charger).inflate(0.006), CHARGER_COLOR, 1.0F);
        BlockPos wardrobe = golem.getWardrobePos();
        if (wardrobe != null) box(poseStack, lines, new AABB(wardrobe).inflate(0.008), WARDROBE_COLOR, 1.0F);
        BoundingBox area = golem.getWorkArea();
        if (area != null) {
            box(poseStack, lines, new AABB(area.minX(), area.minY(), area.minZ(), area.maxX() + 1, area.maxY() + 1, area.maxZ() + 1)
                    .inflate(0.01), AREA_COLOR, 0.8F);
        }
        BlockPos center = golem.getAreaCenter();
        if (center != null) box(poseStack, lines, new AABB(center).inflate(0.02), AREA_COLOR, 1.0F);
        java.util.List<BlockPos> waypoints = golem.getWaypoints();
        for (int i = 0; i < waypoints.size(); i++) {
            BlockPos wp = waypoints.get(i);
            box(poseStack, lines, new AABB(wp.getX() + 0.25, wp.getY() + 0.05, wp.getZ() + 0.25,
                    wp.getX() + 0.75, wp.getY() + 0.55, wp.getZ() + 0.75), WAYPOINT_COLOR, 0.95F);
            if (i > 0) {
                BlockPos prev = waypoints.get(i - 1);
                var pose = poseStack.last();
                lines.addVertex(pose, prev.getX() + 0.5F, prev.getY() + 0.3F, prev.getZ() + 0.5F)
                        .setColor(WAYPOINT_COLOR[0], WAYPOINT_COLOR[1], WAYPOINT_COLOR[2], 0.85F)
                        .setNormal(pose, 0.0F, 1.0F, 0.0F);
                lines.addVertex(pose, wp.getX() + 0.5F, wp.getY() + 0.3F, wp.getZ() + 0.5F)
                        .setColor(WAYPOINT_COLOR[0], WAYPOINT_COLOR[1], WAYPOINT_COLOR[2], 0.85F)
                        .setNormal(pose, 0.0F, 1.0F, 0.0F);
            }
        }
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 offset = golem.getPosition(partialTick).subtract(golem.position());
        box(poseStack, lines, golem.getBoundingBox().move(offset).inflate(0.05), GOLEM_COLOR, 0.5F);

        poseStack.popPose();
        buffers.endBatch(SILHOUETTE_LINES);
    }

    private static void box(PoseStack poseStack, VertexConsumer lines, AABB box, float[] color, float alpha) {
        LevelRenderer.renderLineBox(poseStack, lines, box, color[0], color[1], color[2], alpha);
    }

    @Nullable
    private static UUID selectedGolem(Player player) {
        for (ItemStack stack : new ItemStack[] {player.getMainHandItem(), player.getOffhandItem()}) {
            if (stack.is(ModItems.COMMAND_BATON.get())) {
                UUID uuid = stack.get(ModDataComponents.SELECTED_GOLEM.get());
                if (uuid != null) return uuid;
            }
        }
        return null;
    }

    @Nullable
    private static BaseGolem findGolem(Minecraft minecraft, UUID uuid) {
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (entity instanceof BaseGolem golem && uuid.equals(golem.getUUID())) return golem;
        }
        return null;
    }
}
