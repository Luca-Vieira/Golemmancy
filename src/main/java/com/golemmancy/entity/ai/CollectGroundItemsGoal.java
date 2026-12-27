package com.golemmancy.entity.ai;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.logistics.DistributionMode;
import com.golemmancy.logistics.PointFilter;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * Coleta itens soltos no chão dentro da área marcada e entrega no(s) ponto(s) de entrega (§4.5).
 *
 * <ul>
 *   <li>Ativa quando {@link BaseGolem#isGroundCollector()} é verdadeiro (área marcada + ponto de entrega,
 *       sem outra ferramenta de área).</li>
 *   <li><b>Reserva de itens:</b> cada item no chão fica reservado ao primeiro golem que foi buscá-lo,
 *       evitando que vários golems calculem caminho para o mesmo item.</li>
 *   <li><b>Aspirador de Pó:</b> aumenta a área máxima (+2 de raio) e o alcance de coleta (4,5 blocos em vez de 2,0).</li>
 *   <li><b>Filtro e regra "cheio = parar e esperar":</b> respeita o filtro do ponto de entrega e nunca derruba itens.</li>
 * </ul>
 */
public class CollectGroundItemsGoal extends Goal {
    /** Intervalo entre olhadas na área quando parado (40 passos ≈ 4 s). */
    private static final int IDLE_SCAN_INTERVAL = 40;
    private static final int MAX_TRAVEL_STEPS = 200;
    private static final int MIN_REPATH_INTERVAL = 10;
    private static final long RESERVE_TICKS = 200L;
    private static final long UNREACHABLE_TICKS = 600L;

    /** Reservas ativas de itens no chão (mapa leve em memória, limpo ao expirar). */
    private record Reservation(UUID golemId, long untilTick) {}
    private static final Map<UUID, Reservation> RESERVATIONS = new HashMap<>();
    private static long lastCleanupTick;

    private final BaseGolem golem;
    private final double speed;

    private int scanCooldown;
    private int repathCooldown;
    private int[] percentCredits = new int[0];
    private int travelSteps;
    private int pauseSteps;
    private boolean nothingToDo;
    @Nullable private ItemEntity targetItem;
    @Nullable private BlockPos activeDropoff;
    @Nullable private BlockPos pathTarget;
    private int dropoffCursor;
    private final Map<UUID, Long> unreachableItems = new HashMap<>();

    public CollectGroundItemsGoal(BaseGolem golem, double speed) {
        this.golem = golem;
        this.speed = speed;
        this.scanCooldown = golem.getRandom().nextInt(IDLE_SCAN_INTERVAL);
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!golem.isGroundCollector()) return false;
        if (golem.getLoadCount() > 0) return true;
        if (golem.consumeOrdersChanged()) {
            scanCooldown = 0;
            unreachableItems.clear();
        }
        if (--scanCooldown > 0) return false;
        scanCooldown = IDLE_SCAN_INTERVAL;
        targetItem = findNearestItem();
        return targetItem != null;
    }

    @Override
    public boolean canContinueToUse() {
        return golem.isGroundCollector() && !nothingToDo && travelSteps < MAX_TRAVEL_STEPS;
    }

    @Override
    public void start() {
        travelSteps = 0;
        repathCooldown = 0;
        pauseSteps = 0;
        nothingToDo = false;
        pathTarget = null;
        if (targetItem != null) reserve(targetItem);
    }

    @Override
    public void stop() {
        golem.getNavigation().stop();
        if (travelSteps >= MAX_TRAVEL_STEPS && targetItem != null) {
            unreachableItems.put(targetItem.getUUID(), golem.level().getGameTime() + UNREACHABLE_TICKS);
            release(targetItem);
        }
        targetItem = null;
        pathTarget = null;
        activeDropoff = null;
    }

    @Override
    public void tick() {
        if (pauseSteps > 0) {
            pauseSteps--;
            return;
        }

        // Se a carga encheu, ou se está carregando algo e não há mais itens na área, vai entregar.
        boolean delivering = golem.getLoadRoom() <= 0 || (golem.getLoadCount() > 0 && targetItem == null);
        if (!delivering) {
            if (targetItem == null || !isCollectable(targetItem)) {
                if (targetItem != null) release(targetItem);
                targetItem = findNearestItem();
                if (targetItem == null) {
                    if (golem.getLoadCount() > 0) {
                        delivering = true;
                    } else {
                        nothingToDo = true;
                        return;
                    }
                } else {
                    reserve(targetItem);
                    travelSteps = 0;
                    pathTarget = null;
                }
            }
        }

        if (delivering) {
            tickDeliver();
        } else {
            tickCollect();
        }
    }

    private void tickCollect() {
        ItemEntity item = targetItem;
        if (item == null) return;
        double reach = golem.getGroundCollectReach();
        if (golem.position().distanceToSqr(item.position()) <= reach * reach) {
            golem.getNavigation().stop();
            pathTarget = null;
            travelSteps = 0;
            golem.getLookControl().setLookAt(item.position());
            collectEntity(item);
            // Com Aspirador de Pó, já puxa outros itens soltos dentro do alcance de sucção.
            if (golem.hasVacuumCore() && golem.getLoadRoom() > 0) {
                suckNearbyItems(reach);
            }
            targetItem = null;
            // Procura o próximo item se ainda houver espaço na carga.
            if (golem.getLoadRoom() > 0) {
                targetItem = findNearestItem();
                if (targetItem != null) reserve(targetItem);
            }
            pauseSteps = 4;
            return;
        }

        travelSteps++;
        if (repathCooldown > 0) repathCooldown--;
        BlockPos itemBlock = item.blockPosition();
        if ((!itemBlock.equals(pathTarget) || golem.getNavigation().isDone()) && repathCooldown == 0) {
            repathCooldown = MIN_REPATH_INTERVAL;
            pathTarget = itemBlock;
            golem.getNavigation().moveTo(item, speed);
        }
    }

    private void collectEntity(ItemEntity entity) {
        ItemStack stack = entity.getItem();
        if (stack.isEmpty()) return;
        ItemStack leftover = golem.addToLoad(stack);
        if (leftover.getCount() < stack.getCount()) {
            if (leftover.isEmpty()) {
                release(entity);
                entity.discard();
            } else {
                entity.setItem(leftover);
            }
            golem.swing(InteractionHand.MAIN_HAND);
            golem.level().playSound(null, entity.blockPosition(), SoundEvents.ITEM_PICKUP,
                    SoundSource.NEUTRAL, 0.3F, 1.1F);
        }
    }

    private void suckNearbyItems(double reach) {
        BoundingBox area = golem.getWorkArea();
        if (area == null) return;
        AABB search = golem.getBoundingBox().inflate(reach);
        List<ItemEntity> nearby = golem.level().getEntitiesOfClass(ItemEntity.class, search);
        for (ItemEntity other : nearby) {
            if (golem.getLoadRoom() <= 0) break;
            if (!isCollectable(other)) continue;
            if (golem.position().distanceToSqr(other.position()) <= reach * reach) {
                collectEntity(other);
            }
        }
    }

    private void tickDeliver() {
        List<ItemStack> load = golem.getLoad();
        if (load.isEmpty()) {
            nothingToDo = true;
            return;
        }
        if (activeDropoff == null || !golem.hasDropoffPos(activeDropoff)) {
            activeDropoff = findDropoffFor(load.get(0));
            if (activeDropoff == null) activeDropoff = golem.getDropoffPos();
        }
        BlockPos target = activeDropoff;
        if (target == null) {
            nothingToDo = true;
            return;
        }

        if (golem.isNear(target)) {
            golem.getNavigation().stop();
            pathTarget = null;
            travelSteps = 0;
            golem.getLookControl().setLookAt(Vec3.atCenterOf(target));
            deliverAt(target);
            return;
        }

        travelSteps++;
        if (repathCooldown > 0) repathCooldown--;
        if ((!target.equals(pathTarget) || golem.getNavigation().isDone()) && repathCooldown == 0) {
            repathCooldown = MIN_REPATH_INTERVAL;
            pathTarget = target;
            golem.getNavigation().moveToBlock(target, speed);
        }
    }

    private void deliverAt(BlockPos pos) {
        IItemHandler inv = inventoryAt(pos);
        if (inv == null) {
            pauseSteps = 20;
            return;
        }
        List<ItemStack> load = golem.getLoad();
        List<ItemStack> remaining = new ArrayList<>();
        boolean insertedAny = false;
        for (ItemStack stack : load) {
            if (stack.isEmpty()) continue;
            ItemStack rem = ItemHandlerHelper.insertItemStacked(inv, stack.copy(), false);
            if (rem.getCount() < stack.getCount()) insertedAny = true;
            if (!rem.isEmpty()) remaining.add(rem);
        }
        golem.setLoad(remaining);
        if (insertedAny) {
            advanceDropoffCursor(pos);
            golem.swing(InteractionHand.MAIN_HAND);
            golem.level().playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.3F, 0.9F);
            pauseSteps = 5;
            if (remaining.isEmpty()) {
                activeDropoff = null;
                nothingToDo = true;
            }
            return;
        }
        // Destino cheio: tenta outro destino da lista; se todos cheios, para e espera.
        BlockPos alt = remaining.isEmpty() ? null : findDropoffForExcluding(remaining.get(0), pos);
        if (alt != null) {
            activeDropoff = alt;
            travelSteps = 0;
            pathTarget = null;
            return;
        }
        pauseSteps = 20;
    }

    @Nullable
    private ItemEntity findNearestItem() {
        BoundingBox area = golem.getWorkArea();
        if (area == null || golem.getLoadRoom() <= 0) return null;
        cleanupExpiredReservations();
        AABB box = new AABB(area.minX(), area.minY(), area.minZ(), area.maxX() + 1, area.maxY() + 1, area.maxZ() + 1);
        List<ItemEntity> items = golem.level().getEntitiesOfClass(ItemEntity.class, box);
        ItemEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (ItemEntity entity : items) {
            if (!isCollectable(entity)) continue;
            double dist = golem.distanceToSqr(entity);
            if (dist < bestDist) {
                bestDist = dist;
                best = entity;
            }
        }
        return best;
    }

    private boolean isCollectable(ItemEntity entity) {
        if (!entity.isAlive() || entity.getItem().isEmpty()) return false;
        BoundingBox area = golem.getWorkArea();
        if (area == null || !area.isInside(entity.blockPosition())) return false;
        PointFilter filter = golem.getFilter(true);
        if (!filter.matches(entity.getItem(), golem.getFilterSize())) return false;
        Long blockedUntil = unreachableItems.get(entity.getUUID());
        if (blockedUntil != null) {
            if (golem.level().getGameTime() < blockedUntil) return false;
            unreachableItems.remove(entity.getUUID());
        }
        Reservation res = RESERVATIONS.get(entity.getUUID());
        if (res != null && res.untilTick() > golem.level().getGameTime() && !res.golemId().equals(golem.getUUID())) {
            return false;
        }
        return true;
    }

    private void reserve(ItemEntity entity) {
        RESERVATIONS.put(entity.getUUID(), new Reservation(golem.getUUID(), golem.level().getGameTime() + RESERVE_TICKS));
    }

    private void release(ItemEntity entity) {
        Reservation res = RESERVATIONS.get(entity.getUUID());
        if (res != null && res.golemId().equals(golem.getUUID())) {
            RESERVATIONS.remove(entity.getUUID());
        }
    }

    /** Esquece as reservas de itens (o servidor fechou: a próxima partida pode ser outro mundo). */
    public static void clearReservations() {
        RESERVATIONS.clear();
        lastCleanupTick = 0L;
    }

    private void cleanupExpiredReservations() {
        long now = golem.level().getGameTime();
        if (now - lastCleanupTick < 100L || RESERVATIONS.isEmpty()) return;
        lastCleanupTick = now;
        RESERVATIONS.entrySet().removeIf(entry -> entry.getValue().untilTick() <= now);
    }

    @Nullable
    private BlockPos findDropoffFor(ItemStack stack) {
        return findDropoffForExcluding(stack, null);
    }

    @Nullable
    private BlockPos findDropoffForExcluding(ItemStack stack, @Nullable BlockPos excluded) {
        for (BlockPos pos : orderedDropoffs()) {
            if (pos.equals(excluded)) continue;
            IItemHandler inv = inventoryAt(pos);
            if (inv == null) continue;
            ItemStack rem = ItemHandlerHelper.insertItemStacked(inv, stack.copy(), true);
            if (rem.getCount() < stack.getCount()) return pos;
        }
        return null;
    }

    private List<BlockPos> orderedDropoffs() {
        List<BlockPos> raw = golem.getDropoffPositions();
        int n = raw.size();
        if (n <= 1) return raw;
        DistributionMode mode = golem.getDistributionMode();
        return switch (mode) {
            case PRIORITY -> raw;
            case ROUND_ROBIN -> {
                int start = Math.floorMod(dropoffCursor, n);
                List<BlockPos> rotated = new ArrayList<>(n);
                for (int i = 0; i < n; i++) rotated.add(raw.get((start + i) % n));
                yield rotated;
            }
            case RANDOM -> {
                int start = golem.getRandom().nextInt(n);
                List<BlockPos> rotated = new ArrayList<>(n);
                for (int i = 0; i < n; i++) rotated.add(raw.get((start + i) % n));
                yield rotated;
            }
            case NEAREST -> {
                List<BlockPos> sorted = new ArrayList<>(raw);
                sorted.sort(Comparator.comparingDouble(p -> golem.distanceToSqr(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5)));
                yield sorted;
            }
            case FARTHEST -> {
                List<BlockPos> sorted = new ArrayList<>(raw);
                sorted.sort(Comparator.comparingDouble((BlockPos p) -> golem.distanceToSqr(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5))
                        .reversed());
                yield sorted;
            }
            case PERCENTAGE -> orderByPercentage(raw);
        };
    }

    private List<BlockPos> orderByPercentage(List<BlockPos> raw) {
        int n = raw.size();
        if (percentCredits.length != n) percentCredits = new int[n];
        Integer[] indices = new Integer[n];
        for (int i = 0; i < n; i++) indices[i] = i;
        java.util.Arrays.sort(indices, (a, b) -> Integer.compare(
                percentCredits[b] + golem.getDropoffWeight(b),
                percentCredits[a] + golem.getDropoffWeight(a)));
        List<BlockPos> ordered = new ArrayList<>(n);
        for (int idx : indices) ordered.add(raw.get(idx));
        return ordered;
    }

    private void advanceDropoffCursor(BlockPos used) {
        List<BlockPos> raw = golem.getDropoffPositions();
        int n = raw.size();
        if (n <= 1) return;
        int idx = raw.indexOf(used);
        if (golem.getDistributionMode() == DistributionMode.PERCENTAGE && idx >= 0) {
            if (percentCredits.length != n) percentCredits = new int[n];
            int totalWeight = 0;
            for (int i = 0; i < n; i++) {
                int w = golem.getDropoffWeight(i);
                percentCredits[i] += w;
                totalWeight += w;
            }
            percentCredits[idx] -= totalWeight;
        }
        dropoffCursor = idx < 0 ? 0 : (idx + 1) % n;
    }

    @Nullable
    private IItemHandler inventoryAt(BlockPos pos) {
        if (!golem.level().isLoaded(pos)) return null;
        return golem.level().getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
    }
}
