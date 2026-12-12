package com.golemmancy.client.structure;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;


import com.golemmancy.network.StructureProblemsPayload;
import com.golemmancy.network.StructureShapesPayload;
import com.golemmancy.registry.ModBlocks;
import com.golemmancy.structure.ControllerPlacement;
import com.golemmancy.structure.MultiblockDefinition;
import com.golemmancy.structure.StationControllerBlock;
import com.golemmancy.structure.StructurePartBlockEntity;
import com.golemmancy.structure.upgrade.CrankUpgradeBlock;
import com.golemmancy.structure.upgrade.NetherUpgradeBlock;
import com.golemmancy.structure.upgrade.StructureUpgradeBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * Desenhos de ajuda das estruturas, por cima do mundo:
 * <ul>
 *   <li><b>Silhueta:</b> segurando um controlador, mostra em branco o espaço que a estrutura vai ocupar
 *       (portos em azul, blocos no caminho em vermelho, o que já está certo em verde).</li>
 *   <li><b>Destaques:</b> depois de clicar num controlador incompleto, pisca por alguns segundos o que falta
 *       (amarelo), os portos que faltam (azul) e os blocos no caminho (vermelho).</li>
 * </ul>
 * Tudo é desenhado só com as <b>arestas</b> dos blocos. Na silhueta, só as arestas da superfície (as de
 * dentro da estrutura ficam de fora, para não virar uma teia de linhas).
 *
 * <p><b>Desempenho:</b> só desenha quando há algo para mostrar; o "miolo" de cada forma é calculado uma
 * vez por forma e rotação e fica guardado.
 */
public final class StructureOverlay {
    /** Quanto tempo os destaques ficam na tela (15 s). */
    private static final int PROBLEM_TICKS = 300;
    private static final double INFLATE = 0.005;

    private static final int PREVIEW = 0xC0FFFFFF;
    private static final int PREVIEW_CONTROLLER = 0xFFFFFFFF;
    private static final int PORT = 0xF060B0FF;
    private static final int ROTATION_PORT = 0xF0FFAA30;
    private static final int UPGRADE_PORT = 0xF0C070FF;
    private static final int UPGRADE_SPOT = 0xD040FFB0;
    private static final int MISSING = 0xF0FFD040;
    private static final int OBSTRUCTED = 0xFFFF3030;
    private static final int ALREADY_OK = 0xA040FF60;

    /** Alcance (em blocos) da busca de Portos de Upgrade quando o jogador segura um upgrade. */
    private static final int UPGRADE_SCAN_RADIUS = 12;
    private static final int UPGRADE_SCAN_INTERVAL = 10;

    /** Cache da busca de Portos de Upgrade próximos (só roda quando o jogador segura um upgrade). */
    private static long lastUpgradeScanTick = Long.MIN_VALUE;
    private static BlockPos lastUpgradeScanCenter = BlockPos.ZERO;
    private static final Map<BlockPos, Integer> CACHED_UPGRADE_HIGHLIGHTS = new LinkedHashMap<>();

    /** Posições (em relação ao controlador) que contam como "dentro" da forma: blocos + buracos fechados. */
    private static final Map<SolidKey, Set<BlockPos>> SOLID_CACHE = new HashMap<>();

    private record SolidKey(List<MultiblockDefinition.Entry> shape, Rotation rotation) {}

    private static Map<Block, List<MultiblockDefinition.Entry>> shapes = Map.of();
    private static List<StructureShapesPayload.Shape> clientShapes = List.of();

    private static StructureProblemsPayload problems = StructureProblemsPayload.CLEAR;
    private static long problemsUntil;
    private static ResourceKey<Level> problemsLevel;

    public static void setShapes(StructureShapesPayload payload) {
        Map<Block, List<MultiblockDefinition.Entry>> map = new IdentityHashMap<>();
        for (StructureShapesPayload.Shape shape : payload.shapes()) map.put(shape.controller(), shape.entries());
        shapes = map;
        clientShapes = List.copyOf(payload.shapes());
        SOLID_CACHE.clear();
        ControllerPlacement.setClientShapes(map);
    }

    /** Todas as formas recebidas do servidor (usado pelo JEI para listar requisitos de cada estrutura). */
    public static List<StructureShapesPayload.Shape> getClientShapes() {
        return clientShapes;
    }

    public static void setProblems(StructureProblemsPayload payload) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        problems = payload;
        problemsLevel = level.dimension();
        problemsUntil = level.getGameTime() + PROBLEM_TICKS;
    }

    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        shapes = Map.of();
        clientShapes = List.of();
        SOLID_CACHE.clear();
        ControllerPlacement.setClientShapes(Map.of());
        problems = StructureProblemsPayload.CLEAR;
        CACHED_UPGRADE_HIGHLIGHTS.clear();
        lastUpgradeScanTick = Long.MIN_VALUE;
    }

    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        LocalPlayer player = mc.player;
        if (level == null || player == null) return;

        Map<BlockPos, Integer> cells = new LinkedHashMap<>();
        Set<BlockPos> solid = new HashSet<>();
        addPreview(mc, level, player, cells, solid);

        Map<BlockPos, Integer> upgradeCells = collectUpgradeHighlights(level, player);

        Map<BlockPos, Integer> problemCells = new LinkedHashMap<>();
        // O controlador foi quebrado: os destaques somem na hora.
        if (!problems.isEmpty() && level.dimension() == problemsLevel && level.isLoaded(problems.controller())
                && !(level.getBlockState(problems.controller()).getBlock() instanceof StationControllerBlock)) {
            problems = StructureProblemsPayload.CLEAR;
        }
        if (!problems.isEmpty() && level.dimension() == problemsLevel && level.getGameTime() < problemsUntil) {
            Set<BlockPos> ports = new HashSet<>(problems.ports());
            for (BlockPos pos : problems.missing()) problemCells.put(pos, ports.contains(pos) ? PORT : MISSING);
            for (BlockPos pos : problems.obstructed()) problemCells.put(pos, OBSTRUCTED);
        }
        if (cells.isEmpty() && problemCells.isEmpty() && upgradeCells.isEmpty()) return;

        Vec3 cam = event.getCamera().getPosition();
        PoseStack.Pose pose = event.getPoseStack().last();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());

        // Silhueta: o branco primeiro, as cores por cima (nas arestas que dividem).
        for (int pass = 0; pass < 2; pass++) {
            for (Map.Entry<BlockPos, Integer> cell : cells.entrySet()) {
                boolean plain = cell.getValue() == PREVIEW || cell.getValue() == ALREADY_OK;
                if (plain == (pass == 0)) drawEdges(lines, pose, cell.getKey(), cell.getValue(), solid, cam, 1.0F);
            }
        }
        // Destaques: caixa inteira de cada problema e lugares de upgrade, pulsando devagar.
        float pulse = 0.6F + 0.4F * Mth.sin((level.getGameTime() + event.getPartialTick().getGameTimeDeltaPartialTick(false)) * 0.25F);
        for (Map.Entry<BlockPos, Integer> cell : upgradeCells.entrySet()) {
            drawEdges(lines, pose, cell.getKey(), cell.getValue(), Set.of(), cam, pulse);
        }
        for (Map.Entry<BlockPos, Integer> cell : problemCells.entrySet()) {
            drawEdges(lines, pose, cell.getKey(), cell.getValue(), Set.of(), cam, pulse);
        }
        buffers.endBatch(RenderType.lines());
    }

    /** Segurando qualquer Upgrade (bloco único ou 2×2), destaca os Portos de Upgrade montados e os espaços livres encostados. */
    private static Map<BlockPos, Integer> collectUpgradeHighlights(ClientLevel level, LocalPlayer player) {
        if (!isHoldingUpgrade(player)) return Map.of();
        BlockPos center = player.blockPosition();
        long now = level.getGameTime();
        if (now - lastUpgradeScanTick < UPGRADE_SCAN_INTERVAL && center.distManhattan(lastUpgradeScanCenter) <= 2) {
            return CACHED_UPGRADE_HIGHLIGHTS;
        }
        lastUpgradeScanTick = now;
        lastUpgradeScanCenter = center;
        CACHED_UPGRADE_HIGHLIGHTS.clear();

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        int r = UPGRADE_SCAN_RADIUS;
        for (int dx = -r; dx <= r; dx++) {
            for (int dy = -6; dy <= 6; dy++) {
                for (int dz = -r; dz <= r; dz++) {
                    cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (!level.isLoaded(cursor)) continue;
                    if (level.getBlockEntity(cursor) instanceof StructurePartBlockEntity part
                            && part.getOriginal().is(ModBlocks.UPGRADE_PORT.get())) {
                        BlockPos portPos = cursor.immutable();
                        CACHED_UPGRADE_HIGHLIGHTS.put(portPos, UPGRADE_PORT);
                        for (Direction dir : Direction.values()) {
                            BlockPos spot = portPos.relative(dir);
                            if (level.getBlockState(spot).canBeReplaced()) {
                                CACHED_UPGRADE_HIGHLIGHTS.putIfAbsent(spot, UPGRADE_SPOT);
                            }
                        }
                    }
                }
            }
        }
        return CACHED_UPGRADE_HIGHLIGHTS;
    }

    private static boolean isHoldingUpgrade(LocalPlayer player) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (!(stack.getItem() instanceof BlockItem blockItem)) continue;
            Block block = blockItem.getBlock();
            if (block instanceof StructureUpgradeBlock
                    || block instanceof CrankUpgradeBlock
                    || block instanceof NetherUpgradeBlock) {
                return true;
            }
        }
        return false;
    }

    /** Silhueta da estrutura quando o jogador segura um controlador. */
    private static void addPreview(Minecraft mc, ClientLevel level, LocalPlayer player,
                                   Map<BlockPos, Integer> cells, Set<BlockPos> solid) {
        if (shapes.isEmpty()) return;
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (!(stack.getItem() instanceof BlockItem blockItem)) continue;
            List<MultiblockDefinition.Entry> shape = shapes.get(blockItem.getBlock());
            if (shape == null) continue;
            if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
            BlockPlaceContext context = new BlockPlaceContext(player, hand, stack, hit);
            if (!context.canPlace()) return;

            // Mesma conta da colocação: o controlador sobe para a base ficar no chão.
            BlockPos origin = ControllerPlacement.controllerPos(level, context.getClickedPos(), shape);
            if (!level.getBlockState(origin).canBeReplaced()) return;
            // O controlador fica de frente para o jogador, igual quando é colocado.
            Rotation rotation = MultiblockDefinition.rotationFor(context.getHorizontalDirection().getOpposite());
            cells.put(origin.immutable(), PREVIEW_CONTROLLER);
            for (MultiblockDefinition.Entry entry : shape) {
                BlockPos pos = MultiblockDefinition.worldPos(origin, entry.offset(), rotation);
                BlockState state = level.getBlockState(pos);
                int color;
                if (state.is(entry.block())) color = ALREADY_OK;
                else if (!state.canBeReplaced()) color = OBSTRUCTED;
                else color = switch (entry.role()) {
                    case PORT -> PORT;
                    case ROTATION_PORT -> ROTATION_PORT;
                    case UPGRADE_PORT -> UPGRADE_PORT;
                    case CASING -> PREVIEW;
                };
                cells.put(pos, color);
            }
            for (BlockPos offset : SOLID_CACHE.computeIfAbsent(new SolidKey(shape, rotation), StructureOverlay::computeSolid)) {
                solid.add(origin.offset(offset));
            }
            return;
        }
    }

    /**
     * Tudo o que fica "dentro" da forma: os blocos dela e os buracos fechados (ex.: o miolo do Fornão).
     * Feito enchendo de fora para dentro: o que a água de fora não alcança é dentro.
     */
    private static Set<BlockPos> computeSolid(SolidKey key) {
        Set<BlockPos> blocks = new HashSet<>();
        blocks.add(BlockPos.ZERO);
        for (MultiblockDefinition.Entry entry : key.shape()) blocks.add(entry.offset().rotate(key.rotation()));
        BoundingBox box = BoundingBox.encapsulatingPositions(blocks).orElseThrow().inflatedBy(1);
        Set<BlockPos> outside = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        BlockPos start = new BlockPos(box.minX(), box.minY(), box.minZ());
        outside.add(start);
        queue.add(start);
        while (!queue.isEmpty()) {
            BlockPos pos = queue.poll();
            for (Direction direction : Direction.values()) {
                BlockPos next = pos.relative(direction);
                if (box.isInside(next) && !blocks.contains(next) && outside.add(next)) queue.add(next);
            }
        }
        Set<BlockPos> solid = new HashSet<>();
        BlockPos.betweenClosedStream(box).forEach(pos -> {
            if (!outside.contains(pos)) solid.add(pos.immutable());
        });
        return solid;
    }

    /**
     * Desenha as arestas de um bloco. Com {@code solid} vazio, desenha as 12; senão, só as que ficam na
     * superfície (ao menos uma das duas faces da aresta dá para fora).
     */
    private static void drawEdges(VertexConsumer vc, PoseStack.Pose pose, BlockPos pos, int color,
                                  Set<BlockPos> solid, Vec3 cam, float alphaScale) {
        double e = INFLATE;
        float x0 = (float) (pos.getX() - cam.x - e), x1 = (float) (pos.getX() + 1 - cam.x + e);
        float y0 = (float) (pos.getY() - cam.y - e), y1 = (float) (pos.getY() + 1 - cam.y + e);
        float z0 = (float) (pos.getZ() - cam.z - e), z1 = (float) (pos.getZ() + 1 - cam.z + e);
        int a = (int) (((color >>> 24) & 0xFF) * alphaScale);
        int r = (color >> 16) & 0xFF, g = (color >> 8) & 0xFF, b = color & 0xFF;
        boolean all = solid.isEmpty();
        boolean down = all || !solid.contains(pos.below()), up = all || !solid.contains(pos.above());
        boolean north = all || !solid.contains(pos.north()), south = all || !solid.contains(pos.south());
        boolean west = all || !solid.contains(pos.west()), east = all || !solid.contains(pos.east());
        // Arestas ao longo do X
        if (down || north) line(vc, pose, r, g, b, a, x0, y0, z0, x1, y0, z0);
        if (down || south) line(vc, pose, r, g, b, a, x0, y0, z1, x1, y0, z1);
        if (up || north) line(vc, pose, r, g, b, a, x0, y1, z0, x1, y1, z0);
        if (up || south) line(vc, pose, r, g, b, a, x0, y1, z1, x1, y1, z1);
        // Ao longo do Y
        if (west || north) line(vc, pose, r, g, b, a, x0, y0, z0, x0, y1, z0);
        if (east || north) line(vc, pose, r, g, b, a, x1, y0, z0, x1, y1, z0);
        if (west || south) line(vc, pose, r, g, b, a, x0, y0, z1, x0, y1, z1);
        if (east || south) line(vc, pose, r, g, b, a, x1, y0, z1, x1, y1, z1);
        // Ao longo do Z
        if (down || west) line(vc, pose, r, g, b, a, x0, y0, z0, x0, y0, z1);
        if (down || east) line(vc, pose, r, g, b, a, x1, y0, z0, x1, y0, z1);
        if (up || west) line(vc, pose, r, g, b, a, x0, y1, z0, x0, y1, z1);
        if (up || east) line(vc, pose, r, g, b, a, x1, y1, z0, x1, y1, z1);
    }

    private static void line(VertexConsumer vc, PoseStack.Pose pose, int r, int g, int b, int a,
                             float ax, float ay, float az, float bx, float by, float bz) {
        float nx = bx - ax, ny = by - ay, nz = bz - az;
        float length = Mth.sqrt(nx * nx + ny * ny + nz * nz);
        nx /= length;
        ny /= length;
        nz /= length;
        vc.addVertex(pose, ax, ay, az).setColor(r, g, b, a).setNormal(pose, nx, ny, nz);
        vc.addVertex(pose, bx, by, bz).setColor(r, g, b, a).setNormal(pose, nx, ny, nz);
    }

    private StructureOverlay() {}
}
