package com.golemmancy.entity.ai;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.logistics.DistributionMode;
import com.golemmancy.logistics.PointFilter;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * Ordem de transporte: leva itens de um ou mais pontos de coleta para um ou mais pontos de entrega (§4.2).
 * Funciona com qualquer inventário que o NeoForge reconheça (baús, barris, máquinas de outros mods...).
 *
 * <p><b>Transporte inteligente ("cheio = parar e esperar"):</b>
 * <ul>
 *   <li>O golem só pega o que <b>algum destino aceita</b> e só <b>quanto cabe</b> lá.</li>
 *   <li>Com vários pontos (cérebro simples ou avançado), escolhe o ponto conforme o {@link DistributionMode}
 *       (rodízio, prioridade, mais próximo, mais distante ou aleatório), pulando automaticamente pontos
 *       vazios, cheios ou temporariamente inalcançáveis (D105: espera 30 s antes de tentar de novo).</li>
 *   <li>Se todos os destinos estiverem cheios, para e espera — nunca derruba itens.</li>
 *   <li>Respeita os filtros dos dois lados e devolve à origem se a carga não servir mais.</li>
 * </ul>
 */
public class TransportItemsGoal extends Goal {
    /** Passos ociosos entre uma olhada e outra nos baús de coleta (40 passos ≈ 4 s). */
    private static final int IDLE_CHECK_INTERVAL = 40;
    /** Tempo máximo tentando chegar a um ponto antes de marcá-lo inalcançável (200 passos ≈ 20 s). */
    private static final int MAX_TRAVEL_STEPS = 200;
    /** Intervalo mínimo entre dois cálculos de caminho (10 passos ≈ 1 s). */
    private static final int MIN_REPATH_INTERVAL = 10;
    /** Tempo que um ponto inalcançável fica em espera antes de tentar de novo (30 s = 600 ticks — D105). */
    private static final long UNREACHABLE_COOLDOWN_TICKS = 600L;

    private final BaseGolem golem;
    private final double speed;

    private int checkCooldown;
    private int repathCooldown;
    private int travelSteps;
    private int pauseSteps;
    /** O golem chegou ao baú de coleta e não havia nada para pegar. */
    private boolean sourceEmpty;
    @Nullable private BlockPos pathTarget;
    @Nullable private BlockPos activePickup;
    @Nullable private BlockPos activeDropoff;
    private int pickupCursor;
    private int dropoffCursor;
    /** Créditos do algoritmo Weighted Round-Robin suave para {@link DistributionMode#PERCENTAGE}. */
    private final int[] percentCredits = new int[8];
    /** Índice do waypoint atual no trajeto (-1 = indo direto ao destino final). */
    private int waypointIndex = -1;
    private boolean waypointForward;
    /** Pontos que falharam no caminho e ficam ignorados até o tick indicado (D105). */
    private final Map<BlockPos, Long> unreachableUntil = new HashMap<>();

    public TransportItemsGoal(BaseGolem golem, double speed) {
        this.golem = golem;
        this.speed = speed;
        // Espalha a primeira checagem: 100 golems criados juntos não olham os baús no mesmo tick.
        this.checkCooldown = golem.getRandom().nextInt(IDLE_CHECK_INTERVAL);
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean canRunRole() {
        return !golem.isRemoteControlled()
                && golem.hasRoute()
                && !golem.isFarmer()
                && !golem.isLumberjack()
                && !golem.isFieldCharger()
                && !golem.isFluidCarrier()
                && !golem.isGroundCollector()
                && !golem.isWorldBlockWorker()
                && !golem.isRancher()
                && !golem.isBugCatcher();
    }

    @Override
    public boolean canUse() {
        if (!canRunRole()) return false;
        if (golem.isCarrying()) return true;
        // Ordem nova: olha os baús na hora e limpa pontos marcados como inalcançáveis.
        if (golem.consumeOrdersChanged()) {
            checkCooldown = 0;
            unreachableUntil.clear();
        }
        if (--checkCooldown > 0) return false;
        checkCooldown = IDLE_CHECK_INTERVAL;
        return selectNextPair();
    }

    @Override
    public boolean canContinueToUse() {
        return canRunRole() && travelSteps < MAX_TRAVEL_STEPS && !sourceEmpty;
    }

    @Override
    public void start() {
        travelSteps = 0;
        repathCooldown = 0;
        pauseSteps = 0;
        sourceEmpty = false;
        pathTarget = null;
        resetWaypointsForLeg(golem.isCarrying());
    }

    private void resetWaypointsForLeg(boolean goingToDropoff) {
        List<BlockPos> wps = golem.getWaypoints();
        if (wps.isEmpty()) {
            waypointIndex = -1;
            return;
        }
        waypointForward = goingToDropoff;
        waypointIndex = goingToDropoff ? 0 : wps.size() - 1;
    }

    @Override
    public void stop() {
        golem.getNavigation().stop();
        if (travelSteps >= MAX_TRAVEL_STEPS && pathTarget != null) {
            unreachableUntil.put(pathTarget, golem.level().getGameTime() + UNREACHABLE_COOLDOWN_TICKS);
            activePickup = null;
            activeDropoff = null;
            // Se só há um ponto de cada lado, espera mais antes de tentar de novo.
            if (golem.getPickupPositions().size() <= 1 && golem.getDropoffPositions().size() <= 1) {
                checkCooldown = IDLE_CHECK_INTERVAL * 3;
            } else {
                checkCooldown = 4;
            }
        }
        pathTarget = null;
    }

    @Override
    public void tick() {
        if (pauseSteps > 0) {
            pauseSteps--;
            return;
        }

        boolean returning = golem.isCarrying() && !fitsDropoffFilter(golem.getCarried());
        BlockPos target;
        if (returning) {
            target = activePickup != null && golem.hasPickupPos(activePickup) ? activePickup : golem.getPickupPos();
        } else if (golem.isCarrying()) {
            if (activeDropoff == null || !golem.hasDropoffPos(activeDropoff) || isUnreachable(activeDropoff)) {
                activeDropoff = findDropoffFor(golem.getCarried());
            }
            target = activeDropoff != null ? activeDropoff : golem.getDropoffPos();
        } else {
            if (activePickup == null || !golem.hasPickupPos(activePickup) || isUnreachable(activePickup)) {
                if (!selectNextPair()) {
                    sourceEmpty = true;
                    return;
                }
            }
            target = activePickup;
        }
        if (target == null) return;

        // Pontos de caminho intermediários (Waypoints — §4.4): custo zero quando a lista está vazia.
        List<BlockPos> waypoints = golem.getWaypoints();
        if (!returning && !waypoints.isEmpty() && waypointIndex >= 0 && waypointIndex < waypoints.size()) {
            BlockPos wp = waypoints.get(waypointIndex);
            if (golem.position().closerThan(Vec3.atCenterOf(wp), 1.8) || isUnreachable(wp)) {
                waypointIndex += waypointForward ? 1 : -1;
                if (waypointIndex < 0 || waypointIndex >= waypoints.size()) waypointIndex = -1;
                pathTarget = null;
                travelSteps = 0;
            } else {
                travelSteps++;
                if (repathCooldown > 0) repathCooldown--;
                boolean needsPath = !wp.equals(pathTarget) || golem.getNavigation().isDone();
                if (needsPath && repathCooldown == 0) {
                    repathCooldown = MIN_REPATH_INTERVAL;
                    pathTarget = wp;
                    golem.getNavigation().moveTo(wp.getX() + 0.5, wp.getY(), wp.getZ() + 0.5, speed);
                }
                return;
            }
        }

        if (golem.isNear(target)) {
            golem.getNavigation().stop();
            pathTarget = null;
            travelSteps = 0;
            golem.getLookControl().setLookAt(Vec3.atCenterOf(target));
            if (returning) {
                giveBack(target);
            } else if (golem.isCarrying()) {
                dropOff(target);
            } else {
                pickUp(target);
            }
            return;
        }

        travelSteps++;
        if (repathCooldown > 0) repathCooldown--;

        // Só calcula um caminho novo se o destino mudou ou se o caminho atual acabou (chegou ao fim ou travou).
        boolean needsPath = !target.equals(pathTarget) || golem.getNavigation().isDone();
        if (needsPath && repathCooldown == 0) {
            repathCooldown = MIN_REPATH_INTERVAL;
            pathTarget = target;
            golem.getNavigation().moveToBlock(target, speed);
        }
    }

    private void pickUp(BlockPos pos) {
        IItemHandler source = inventoryAt(pos);
        if (source != null) {
            List<BlockPos> dropoffs = orderedPoints(golem.getDropoffPositions(), false);
            // Tenta o destino já escolhido primeiro, depois os outros segundo o modo de distribuição.
            if (activeDropoff != null && golem.hasDropoffPos(activeDropoff) && !isUnreachable(activeDropoff)) {
                IItemHandler target = inventoryAt(activeDropoff);
                if (target != null && tryExtract(pos, source, activeDropoff, target)) return;
            }
            for (BlockPos dropPos : dropoffs) {
                if (dropPos.equals(activeDropoff) || isUnreachable(dropPos)) continue;
                IItemHandler target = inventoryAt(dropPos);
                if (target != null && tryExtract(pos, source, dropPos, target)) return;
            }
        }
        // Tenta outro ponto de coleta antes de encerrar; se não houver nada, volta a olhar só de vez em quando.
        activePickup = null;
        activeDropoff = null;
        if (!selectNextPair()) {
            sourceEmpty = true;
        }
    }

    private boolean tryExtract(BlockPos pickupPos, IItemHandler source, BlockPos dropPos, IItemHandler target) {
        Pick pick = findPick(source, target);
        if (pick == null) return false;
        ItemStack taken = source.extractItem(pick.slot(), pick.count(), false);
        if (taken.isEmpty()) return false;
        golem.setCarried(taken);
        activePickup = pickupPos;
        activeDropoff = dropPos;
        advanceCursor(golem.getPickupPositions(), pickupPos, true);
        resetWaypointsForLeg(true);
        onHandled(pickupPos);
        return true;
    }

    private void dropOff(BlockPos pos) {
        IItemHandler inventory = inventoryAt(pos);
        ItemStack carried = golem.getCarried();
        if (inventory != null) {
            int room = roomAtDropoff(inventory, carried);
            ItemStack toInsert = carried.copyWithCount(Math.min(carried.getCount(), room));
            ItemStack remainder = toInsert.isEmpty() ? toInsert : ItemHandlerHelper.insertItemStacked(inventory, toInsert, false);
            int inserted = toInsert.getCount() - remainder.getCount();
            if (inserted > 0) {
                golem.setCarried(carried.copyWithCount(carried.getCount() - inserted));
                advanceCursor(golem.getDropoffPositions(), pos, false);
                activeDropoff = null;
                activePickup = null;
                resetWaypointsForLeg(false);
                onHandled(pos);
                return;
            }
        }
        // Este destino está cheio: se houver outro destino livre, vai para lá; senão, cheio = parar e esperar.
        BlockPos alternate = findDropoffForExcluding(carried, pos);
        if (alternate != null) {
            activeDropoff = alternate;
            travelSteps = 0;
            pathTarget = null;
            return;
        }
        pauseSteps = 20;
    }

    /** O que o golem carrega não serve mais para o destino: devolve na origem. */
    private void giveBack(BlockPos pos) {
        IItemHandler inventory = inventoryAt(pos);
        if (inventory == null) {
            pauseSteps = 20;
            return;
        }
        ItemStack carried = golem.getCarried();
        ItemStack remainder = ItemHandlerHelper.insertItemStacked(inventory, carried.copy(), false);
        if (remainder.getCount() == carried.getCount()) {
            pauseSteps = 20;
            return;
        }
        golem.setCarried(remainder);
        activePickup = null;
        activeDropoff = null;
        onHandled(pos);
    }

    /** Escolhe o próximo par (coleta, entrega) com trabalho real segundo o {@link DistributionMode}. */
    private boolean selectNextPair() {
        List<BlockPos> pickups = orderedPoints(golem.getPickupPositions(), true);
        List<BlockPos> dropoffs = orderedPoints(golem.getDropoffPositions(), false);
        if (pickups.isEmpty() || dropoffs.isEmpty()) return false;

        for (BlockPos pickPos : pickups) {
            if (isUnreachable(pickPos)) continue;
            IItemHandler source = inventoryAt(pickPos);
            if (source == null) continue;
            for (BlockPos dropPos : dropoffs) {
                if (isUnreachable(dropPos)) continue;
                IItemHandler target = inventoryAt(dropPos);
                if (target != null && findPick(source, target) != null) {
                    activePickup = pickPos;
                    activeDropoff = dropPos;
                    return true;
                }
            }
        }
        return false;
    }

    @Nullable
    private BlockPos findDropoffFor(ItemStack carried) {
        return findDropoffForExcluding(carried, null);
    }

    @Nullable
    private BlockPos findDropoffForExcluding(ItemStack carried, @Nullable BlockPos excluded) {
        for (BlockPos dropPos : orderedPoints(golem.getDropoffPositions(), false)) {
            if (dropPos.equals(excluded) || isUnreachable(dropPos)) continue;
            IItemHandler inv = inventoryAt(dropPos);
            if (inv == null) continue;
            int room = roomAtDropoff(inv, carried);
            if (room <= 0) continue;
            ItemStack test = carried.copyWithCount(Math.min(carried.getCount(), room));
            ItemStack rem = ItemHandlerHelper.insertItemStacked(inv, test, true);
            if (rem.getCount() < test.getCount()) return dropPos;
        }
        return null;
    }

    /** Ordena a lista de pontos segundo o modo de distribuição do golem (sem copiar quando há 1 ponto). */
    private List<BlockPos> orderedPoints(List<BlockPos> raw, boolean pickup) {
        int n = raw.size();
        if (n <= 1) return raw;
        DistributionMode mode = golem.getDistributionMode();
        return switch (mode) {
            case PRIORITY -> raw;
            case ROUND_ROBIN -> {
                int start = Math.floorMod(pickup ? pickupCursor : dropoffCursor, n);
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
            case PERCENTAGE -> {
                if (pickup) {
                    int start = Math.floorMod(pickupCursor, n);
                    List<BlockPos> rotated = new ArrayList<>(n);
                    for (int i = 0; i < n; i++) rotated.add(raw.get((start + i) % n));
                    yield rotated;
                }
                int limit = Math.min(n, percentCredits.length);
                Integer[] order = new Integer[limit];
                for (int i = 0; i < limit; i++) order[i] = i;
                java.util.Arrays.sort(order, (a, b) -> Integer.compare(
                        percentCredits[b] + golem.getDropoffWeight(b),
                        percentCredits[a] + golem.getDropoffWeight(a)));
                List<BlockPos> weighted = new ArrayList<>(n);
                for (int idx : order) weighted.add(raw.get(idx));
                for (int i = limit; i < n; i++) weighted.add(raw.get(i));
                yield weighted;
            }
        };
    }

    private void advanceCursor(List<BlockPos> raw, BlockPos used, boolean pickup) {
        if (raw.size() <= 1) return;
        int idx = raw.indexOf(used);
        if (!pickup && golem.getDistributionMode() == DistributionMode.PERCENTAGE && idx >= 0 && idx < percentCredits.length) {
            int limit = Math.min(raw.size(), percentCredits.length);
            int total = 0;
            for (int i = 0; i < limit; i++) {
                int w = golem.getDropoffWeight(i);
                percentCredits[i] += w;
                total += w;
            }
            percentCredits[idx] -= total;
            return;
        }
        int next = idx < 0 ? 0 : (idx + 1) % raw.size();
        if (pickup) pickupCursor = next;
        else dropoffCursor = next;
    }

    private boolean isUnreachable(BlockPos pos) {
        if (unreachableUntil.isEmpty()) return false;
        Long until = unreachableUntil.get(pos);
        if (until == null) return false;
        if (golem.level().getGameTime() >= until) {
            unreachableUntil.remove(pos);
            return false;
        }
        return true;
    }

    private boolean fitsDropoffFilter(ItemStack stack) {
        return golem.getFilter(true).matches(stack, golem.getFilterSize());
    }

    /** Quanto deste item ainda pode ir ao destino, pelo filtro "manter X no destino". */
    private int roomAtDropoff(IItemHandler target, ItemStack stack) {
        PointFilter filter = golem.getFilter(true);
        if (filter.amountMode() != PointFilter.Amount.KEEP) return Integer.MAX_VALUE;
        return Math.max(0, filter.amount() - PointFilter.count(target, stack));
    }

    /** Um espaço da origem e quanto pegar dele. */
    private record Pick(int slot, int count) {}

    /**
     * Escolhe o que pegar: o primeiro item da origem que passa pelos filtros dos dois pontos e que o
     * destino aceita agora, na quantidade que cabe. Nulo = nada a fazer (origem vazia ou destino cheio).
     */
    @Nullable
    private Pick findPick(IItemHandler source, IItemHandler target) {
        PointFilter pickupFilter = golem.getFilter(false);
        PointFilter dropoffFilter = golem.getFilter(true);
        int filterSize = golem.getFilterSize();
        for (int slot = 0; slot < source.getSlots(); slot++) {
            ItemStack available = source.extractItem(slot, golem.getCarryCapacity(), true);
            if (available.isEmpty()) continue;
            if (!pickupFilter.matches(available, filterSize) || !dropoffFilter.matches(available, filterSize)) continue;

            int want = Math.min(available.getCount(), Math.min(pickupFilter.perTripLimit(), dropoffFilter.perTripLimit()));
            if (pickupFilter.amountMode() == PointFilter.Amount.KEEP) {
                // "Deixar X na origem".
                want = Math.min(want, PointFilter.count(source, available) - pickupFilter.amount());
            }
            want = Math.min(want, roomAtDropoff(target, available));
            if (want <= 0) continue;
            // Quanto cabe no destino agora (máquinas só aceitam o que conseguem usar).
            ItemStack remainder = ItemHandlerHelper.insertItemStacked(target, available.copyWithCount(want), true);
            int fits = want - remainder.getCount();
            if (fits > 0) return new Pick(slot, fits);
        }
        return null;
    }

    private void onHandled(BlockPos pos) {
        golem.swing(InteractionHand.MAIN_HAND);
        golem.level().playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.3F, 1.0F);
        pauseSteps = 5;
    }

    @Nullable
    private IItemHandler inventoryAt(BlockPos pos) {
        if (!golem.level().isLoaded(pos)) return null;
        return golem.level().getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
    }
}
