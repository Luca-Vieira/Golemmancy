package com.golemmancy.entity.ai;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.storage.ItemKey;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * Lenhador: com o <b>Machado</b> nos braços e uma <b>área</b> marcada pela Batuta, o golem derruba as
 * árvores da área, <b>a árvore inteira de uma vez</b> (troncos e folhas), e leva tudo para o ponto de
 * <b>entrega</b> (laranja). Ele <b>não replanta</b>: as mudas vão para o baú, e um golem com o Plantador
 * as planta.
 *
 * <p>O que sai da árvore vai para o <b>inventário de árvores</b> do golem ({@link BaseGolem#TREE_BAG_CAPACITY}
 * itens), separado da carga normal: uma árvore comum vai numa viagem só. O que passar disso fica
 * guardado no toco, e ele volta para buscar.
 *
 * <p>Só derruba árvores de verdade: troncos sobre terra com folhas naturais (não as colocadas pelo
 * jogador) em cima. Assim pilares e casas de tronco ficam de pé.
 *
 * <p><b>Desempenho:</b> como na plantação, lê a área só de tempos em tempos ({@link #SCAN_INTERVAL});
 * a árvore inteira só é percorrida na hora de derrubar.
 */
public class LumberGoal extends Goal {
    private static final int SCAN_INTERVAL = 40;
    private static final int MAX_TRAVEL_STEPS = 100;
    private static final int MIN_REPATH_INTERVAL = 10;
    /** Quanto tempo batendo com o machado antes de a árvore cair (15 passos ≈ 1,5 s). */
    private static final int CHOP_STEPS = 15;
    /** Limites ao percorrer uma árvore (protegem contra florestas grudadas e construções). */
    private static final int MAX_LOGS = 256;
    private static final int MAX_LEAVES = 2048;
    private static final int MAX_REACH = 8;
    /** Folhas naturais mínimas para ser uma árvore. */
    private static final int MIN_LEAVES = 3;

    private enum Task { CHOP, DELIVER, PILE }

    private final BaseGolem golem;
    private final double speed;

    private final List<BlockPos> trees = new ArrayList<>();
    /** Não é árvore, ou não dá para chegar: pulada até a próxima leitura. */
    private final Set<BlockPos> skipped = new HashSet<>();
    private int scanCooldown;
    private boolean rethink;
    private int pause;
    private int travelSteps;
    private int repathCooldown;
    private int chopSteps;
    private boolean dropoffFull;

    @Nullable private Task task;
    @Nullable private BlockPos target;
    @Nullable private BlockPos pathTarget;

    public LumberGoal(BaseGolem golem, double speed) {
        this.golem = golem;
        this.speed = speed;
        this.scanCooldown = golem.getRandom().nextInt(SCAN_INTERVAL);
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return golem.isLumberjack();
    }

    @Override
    public boolean canContinueToUse() {
        return golem.isLumberjack();
    }

    @Override
    public void stop() {
        golem.getNavigation().stop();
        task = null;
        target = null;
        pathTarget = null;
        trees.clear();
    }

    @Override
    public void tick() {
        if (golem.consumeOrdersChanged()) {
            scanCooldown = 0;
            task = null;
            golem.getNavigation().stop();
        }
        if (pause > 0) {
            pause--;
            return;
        }
        BoundingBox area = golem.getWorkArea();
        if (area == null) return;
        if (task == null) {
            if (--scanCooldown <= 0) {
                scanCooldown = SCAN_INTERVAL;
                scan(area);
                rethink = true;
            }
            if (!rethink) return;
            rethink = false;
            chooseTask();
            if (task == null) return;
        }
        if (target == null) {
            task = null;
            rethink = true;
            return;
        }
        boolean near = task == Task.DELIVER ? golem.isNear(target) : golem.isNear(target) || golem.isNear(target.above());
        if (near) {
            golem.getNavigation().stop();
            pathTarget = null;
            golem.getLookControl().setLookAt(Vec3.atCenterOf(target));
            act();
            return;
        }
        if (++travelSteps > MAX_TRAVEL_STEPS) {
            giveUp();
            return;
        }
        if (repathCooldown > 0) repathCooldown--;
        if ((!target.equals(pathTarget) || golem.getNavigation().isDone()) && repathCooldown == 0) {
            repathCooldown = MIN_REPATH_INTERVAL;
            pathTarget = target;
            if (task == Task.DELIVER) {
                golem.getNavigation().moveToBlock(target, speed);
            } else {
                BlockPos stand = WorkSpots.standingSpot(golem, target);
                if (stand == null) {
                    giveUp();
                    return;
                }
                golem.getNavigation().moveToBlock(stand, speed, 0);
            }
        }
    }

    // ---------------------------------------------------------------- o que fazer agora

    private void chooseTask() {
        task = null;
        target = null;
        travelSteps = 0;
        chopSteps = 0;
        // 1. Levar o que está carregando.
        BlockPos dropoff = golem.getDropoffPos();
        if (golem.getTreeBagCount() > 0 || golem.getLoadCount() > 0) {
            if (dropoff != null && !dropoffFull) start(Task.DELIVER, dropoff);
            return; // sem entrega (ou cheia): espera, sem derrubar mais
        }
        // 2. Buscar o resto da última árvore, guardado no toco.
        BlockPos pile = golem.getTreePilePos();
        if (pile != null) {
            start(Task.PILE, pile);
            return;
        }
        // 3. Derrubar a árvore mais perto.
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos tree : trees) {
            if (skipped.contains(tree)) continue;
            double distance = golem.distanceToSqr(Vec3.atCenterOf(tree));
            if (distance < bestDistance) {
                best = tree;
                bestDistance = distance;
            }
        }
        if (best != null) start(Task.CHOP, best);
    }

    private void start(Task newTask, BlockPos pos) {
        task = newTask;
        target = pos;
        travelSteps = 0;
    }

    private void giveUp() {
        if (target != null && task == Task.CHOP) skipped.add(target);
        golem.getNavigation().stop();
        task = null;
        target = null;
        pathTarget = null;
        pause = 4;
        rethink = true;
    }

    private void act() {
        if (task == Task.CHOP) {
            // Bate com o machado um pouco antes de a árvore cair.
            if (chopSteps % 4 == 0) {
                golem.swing(InteractionHand.MAIN_HAND);
                golem.level().playSound(null, target, SoundEvents.AXE_STRIP, SoundSource.NEUTRAL, 0.6F, 0.8F + golem.getRandom().nextFloat() * 0.3F);
            }
            if (++chopSteps < CHOP_STEPS) return;
        }
        Task current = task;
        BlockPos pos = target;
        task = null;
        target = null;
        rethink = true;
        pause = 4;
        if (current == null || pos == null) return;
        switch (current) {
            case CHOP -> {
                if (!fell(pos)) skipped.add(pos);
                trees.remove(pos);
            }
            case DELIVER -> deliver(pos);
            case PILE -> takeFromPile();
        }
    }

    // ---------------------------------------------------------------- leitura da área

    /** Acha as bases das árvores: um tronco sobre terra, com folhas naturais no alto. */
    private void scan(BoundingBox area) {
        trees.clear();
        skipped.clear();
        dropoffFull = false;
        Level level = golem.level();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = area.minX(); x <= area.maxX(); x++) {
            for (int z = area.minZ(); z <= area.maxZ(); z++) {
                for (int y = area.minY(); y <= area.maxY(); y++) {
                    pos.set(x, y, z);
                    if (!level.isLoaded(pos) || !level.getBlockState(pos).is(BlockTags.LOGS)) continue;
                    if (!level.getBlockState(pos.below()).is(BlockTags.DIRT)) continue;
                    if (hasLeavesOnTop(level, pos)) trees.add(pos.immutable());
                }
            }
        }
    }

    /** Sobe pelo tronco e confere se há folhas naturais lá em cima (barato: só o tronco reto). */
    private static boolean hasLeavesOnTop(Level level, BlockPos base) {
        BlockPos.MutableBlockPos pos = base.mutable();
        for (int i = 0; i < 32 && level.getBlockState(pos.above()).is(BlockTags.LOGS); i++) pos.move(0, 1, 0);
        BlockPos top = pos.immutable();
        if (isNaturalLeaves(level.getBlockState(top.above()))) return true;
        for (var direction : net.minecraft.core.Direction.Plane.HORIZONTAL) {
            if (isNaturalLeaves(level.getBlockState(top.relative(direction)))) return true;
        }
        return false;
    }

    private static boolean isNaturalLeaves(BlockState state) {
        return state.is(BlockTags.LEAVES) && state.hasProperty(LeavesBlock.PERSISTENT) && !state.getValue(LeavesBlock.PERSISTENT);
    }

    // ---------------------------------------------------------------- derrubar

    /**
     * Derruba a árvore inteira: os troncos ligados à base e as folhas naturais deles. Tudo o que
     * sai vai para o inventário de árvores; o que não couber fica guardado no toco. Falso = não era
     * uma árvore.
     */
    private boolean fell(BlockPos base) {
        ServerLevel level = (ServerLevel) golem.level();
        if (!level.getBlockState(base).is(BlockTags.LOGS)) return false;

        // Troncos: tudo ligado (até pelas quinas), da base para cima, perto da base.
        List<BlockPos> logs = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(base);
        seen.add(base);
        while (!queue.isEmpty() && logs.size() < MAX_LOGS) {
            BlockPos pos = queue.poll();
            logs.add(pos);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = 0; dy <= 1; dy++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos next = pos.offset(dx, dy, dz);
                        if (seen.contains(next) || Math.abs(next.getX() - base.getX()) > MAX_REACH
                                || Math.abs(next.getZ() - base.getZ()) > MAX_REACH) continue;
                        seen.add(next);
                        if (level.getBlockState(next).is(BlockTags.LOGS)) queue.add(next);
                    }
                }
            }
        }

        // Folhas naturais desta árvore (as mais perto de outra árvore ficam com ela).
        List<BlockPos> leaves = new ArrayList<>();
        Map<BlockPos, Integer> depth = new HashMap<>();
        ArrayDeque<BlockPos> leafQueue = new ArrayDeque<>();
        for (BlockPos log : logs) depth.put(log, 0);
        leafQueue.addAll(logs);
        while (!leafQueue.isEmpty() && leaves.size() < MAX_LEAVES) {
            BlockPos pos = leafQueue.poll();
            int d = depth.get(pos) + 1;
            if (d > 6) continue;
            for (var direction : net.minecraft.core.Direction.values()) {
                BlockPos next = pos.relative(direction);
                if (depth.containsKey(next)) continue;
                BlockState state = level.getBlockState(next);
                if (!isNaturalLeaves(state)) continue;
                depth.put(next, d);
                if (state.getValue(LeavesBlock.DISTANCE) < d) continue; // mais perto de outro tronco
                leaves.add(next);
                leafQueue.add(next);
            }
        }
        if (leaves.size() < MIN_LEAVES) return false;

        // O que a árvore dá (juntando os itens iguais).
        Map<ItemKey, Integer> totals = new HashMap<>();
        List<ItemKey> order = new ArrayList<>();
        for (List<BlockPos> blocks : List.of(logs, leaves)) {
            for (BlockPos pos : blocks) {
                for (ItemStack drop : Block.getDrops(level.getBlockState(pos), level, pos, null, golem, ItemStack.EMPTY)) {
                    ItemKey key = ItemKey.of(drop);
                    if (!totals.containsKey(key)) order.add(key);
                    totals.merge(key, drop.getCount(), Integer::sum);
                }
            }
        }
        // Some com a árvore (de cima para baixo, com as partículas só na base).
        for (int i = leaves.size() - 1; i >= 0; i--) level.setBlock(leaves.get(i), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        for (int i = logs.size() - 1; i >= 0; i--) {
            BlockPos pos = logs.get(i);
            if (i < 3) level.levelEvent(2001, pos, Block.getId(level.getBlockState(pos)));
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
        level.playSound(null, base, SoundEvents.WOOD_BREAK, SoundSource.BLOCKS, 1.0F, 0.7F);

        // No inventário de árvores o que couber; o resto fica no toco.
        List<ItemStack> bag = new ArrayList<>();
        List<ItemStack> pile = new ArrayList<>();
        int room = BaseGolem.TREE_BAG_CAPACITY;
        for (ItemKey key : order) {
            int count = totals.get(key);
            int toBag = Math.min(room, count);
            room -= toBag;
            addStacks(bag, key, toBag);
            addStacks(pile, key, count - toBag);
        }
        golem.setTreeBag(bag);
        golem.setTreePile(base, pile);
        golem.swing(InteractionHand.MAIN_HAND);
        return true;
    }

    private static void addStacks(List<ItemStack> into, ItemKey key, int count) {
        int max = key.stack().getMaxStackSize();
        while (count > 0) {
            int n = Math.min(max, count);
            into.add(key.stack().copyWithCount(n));
            count -= n;
        }
    }

    // ---------------------------------------------------------------- baús e toco

    /** Leva o inventário de árvores (e a carga normal, se houver) para a entrega. */
    private void deliver(BlockPos pos) {
        IItemHandler inventory = golem.level().isLoaded(pos)
                ? golem.level().getCapability(Capabilities.ItemHandler.BLOCK, pos, null) : null;
        if (inventory == null) {
            dropoffFull = true;
            return;
        }
        boolean moved = false;
        List<ItemStack> bagRest = new ArrayList<>();
        for (ItemStack stack : golem.getTreeBag()) {
            ItemStack rest = ItemHandlerHelper.insertItemStacked(inventory, stack, false);
            moved |= rest.getCount() != stack.getCount();
            if (!rest.isEmpty()) bagRest.add(rest);
        }
        golem.setTreeBag(bagRest);
        List<ItemStack> loadRest = new ArrayList<>();
        for (ItemStack stack : golem.getLoad()) {
            ItemStack rest = ItemHandlerHelper.insertItemStacked(inventory, stack, false);
            moved |= rest.getCount() != stack.getCount();
            if (!rest.isEmpty()) loadRest.add(rest);
        }
        golem.setLoad(loadRest);
        if (moved) {
            golem.swing(InteractionHand.MAIN_HAND);
            golem.level().playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.3F, 1.0F);
        } else {
            dropoffFull = true; // cheio = parar e esperar (até a próxima leitura da área)
        }
    }

    /** Pega no toco o que couber no inventário de árvores. */
    private void takeFromPile() {
        BlockPos pos = golem.getTreePilePos();
        if (pos == null) return;
        List<ItemStack> bag = golem.getTreeBag();
        int room = BaseGolem.TREE_BAG_CAPACITY - golem.getTreeBagCount();
        List<ItemStack> rest = new ArrayList<>();
        for (ItemStack stack : golem.getTreePile()) {
            int take = Math.min(room, stack.getCount());
            room -= take;
            if (take > 0) bag.add(stack.copyWithCount(take));
            if (stack.getCount() > take) rest.add(stack.copyWithCount(stack.getCount() - take));
        }
        golem.setTreeBag(bag);
        golem.setTreePile(pos, rest);
        golem.swing(InteractionHand.MAIN_HAND);
        golem.level().playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.3F, 0.8F);
    }
}
