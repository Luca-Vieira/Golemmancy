package com.golemmancy.entity.ai;

import java.util.EnumSet;

import javax.annotation.Nullable;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.entity.WoolGolem;
import com.golemmancy.storage.StorageInterfaceBlockEntity;
import com.golemmancy.storage.StorageNetworks;
import com.golemmancy.structure.energy.ChargingStationBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/**
 * Recarga de corda e conserto (D101): quando a corda cai abaixo de 20% ou a vida abaixo de 75%,
 * o golem vai até a estação de carregamento marcada (ou a mais próxima em 32 blocos), enche a corda
 * e consome ingredientes de conserto do próprio material se estiver ferido.
 *
 * <p><b>Desempenho:</b> enquanto o golem está com corda e vida boas, {@link #canUse()} sai em duas
 * comparações. Quando precisa procurar uma estação e não há nenhuma disponível, só tenta de novo a
 * cada {@link #SEARCH_INTERVAL} ticks.
 */
public class RechargeAndRepairGoal extends Goal {
    /** Distância (ao quadrado) da frente da estação em que o golem já pula para dentro. */
    private static final double DOCK_RANGE_SQR = 1.6 * 1.6;
    private static final int SEARCH_INTERVAL = 40;
    private static final int REPATH_INTERVAL = 20;
    private static final int MAX_REPATHS = 6;
    private static final double SERVICE_RANGE_SQR = 2.4 * 2.4;

    private final BaseGolem golem;
    private final double speed;
    @Nullable private BlockPos targetPos;
    private int searchCooldown;
    private int repathCooldown;
    private int failedPaths;
    private double lastDistSqr = Double.MAX_VALUE;

    public RechargeAndRepairGoal(BaseGolem golem, double speed) {
        this.golem = golem;
        this.speed = speed;
        this.searchCooldown = Math.floorMod(golem.getId() * 7, SEARCH_INTERVAL);
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    /** Só precisa rodar todo tick enquanto está ativamente indo/carregando; com corda cheia, checa a cada 2 ticks. */
    @Override
    public boolean requiresUpdateEveryTick() {
        return targetPos != null;
    }

    @Override
    public boolean canUse() {
        if (!golem.hasBrain() || golem.isWoundDown() || golem.isBeingFieldCharged()) return false;
        boolean wantWind = golem.needsRecharge();
        boolean wantRepair = golem.needsRepair();
        if (!wantWind && !wantRepair) return false;

        if (searchCooldown > 0) {
            searchCooldown--;
            return false;
        }
        searchCooldown = SEARCH_INTERVAL;

        ChargingStationBlockEntity station = findStation(wantWind, wantRepair);
        if (station == null) return false;
        this.targetPos = station.getBlockPos();
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (targetPos == null || !golem.hasBrain() || golem.isWoundDown()) return false;
        ChargingStationBlockEntity station = stationAt(targetPos);
        if (station == null || !station.canAccept(golem)) return false;
        return wantsService(station, golem.getWind() < golem.getMaxWind(), golem.isDamaged());
    }

    @Override
    public void start() {
        repathCooldown = 0;
        failedPaths = 0;
        lastDistSqr = Double.MAX_VALUE;
        golem.setRunningWheel(false);
        ChargingStationBlockEntity station = targetPos == null ? null : stationAt(targetPos);
        if (station == null || !station.claimSlot(golem)) {
            targetPos = null;
        }
    }

    @Override
    public void stop() {
        if (targetPos != null) {
            ChargingStationBlockEntity station = stationAt(targetPos);
            if (station != null) station.releaseSlot(golem);
        }
        targetPos = null;
        golem.undock();
        if (golem instanceof WoolGolem wool) wool.hover();
        else golem.getNavigation().stop();
    }

    @Override
    public void tick() {
        ChargingStationBlockEntity station = targetPos == null ? null : stationAt(targetPos);
        if (station == null || !station.claimSlot(golem)) {
            targetPos = null;
            return;
        }
        if (!wantsService(station, golem.getWind() < golem.getMaxWind(), golem.isDamaged())) {
            targetPos = null;
            return;
        }

        BlockPos spot = station.getChargingSpotFor(golem);
        Vec3 spotCenter = Vec3.atBottomCenterOf(spot);

        if (golem instanceof WoolGolem wool) {
            tickWool(wool, station, spot, spotCenter);
            return;
        }

        if (golem.isInDock() || golem.canDockAt(station.getDockSpotFor(golem))) {
            tickDock(station);
            return;
        }

        double distSqr = golem.position().distanceToSqr(spotCenter);
        double rangeSqr = station.getCapacity() > 1 ? 1.8 * 1.8 : SERVICE_RANGE_SQR;
        boolean closeEnough = distSqr <= rangeSqr || (station.getCapacity() == 1 && golem.isNear(targetPos));
        if (!closeEnough) {
            if (repathCooldown > 0) repathCooldown--;
            if (golem.getNavigation().isDone() && repathCooldown == 0) {
                repathCooldown = REPATH_INTERVAL;
                if (distSqr >= lastDistSqr - 0.5) {
                    if (++failedPaths >= MAX_REPATHS) {
                        targetPos = null;
                        return;
                    }
                } else {
                    failedPaths = 0;
                }
                lastDistSqr = distSqr;
                golem.getNavigation().moveTo(spotCenter.x, spotCenter.y, spotCenter.z, speed);
            }
            return;
        }

        if (!golem.getNavigation().isDone()) golem.getNavigation().stop();
        golem.getLookControl().setLookAt(Vec3.atCenterOf(targetPos));
        station.serviceGolem(golem);
    }

    /** Anda até a frente da estação, pula para a vaga dele lá dentro e recarrega parado. */
    private void tickDock(ChargingStationBlockEntity station) {
        if (golem.isInDock()) {
            golem.holdDock();
            if (golem.isDocked()) {
                OperateStationGoal.faceFront(golem, station);
                station.serviceGolem(golem);
            }
            return;
        }
        BlockPos front = station.getOperatorSpot();
        Vec3 frontCenter = Vec3.atBottomCenterOf(front);
        double distSqr = golem.position().distanceToSqr(frontCenter);
        if (distSqr > DOCK_RANGE_SQR) {
            if (repathCooldown > 0) repathCooldown--;
            if (golem.getNavigation().isDone() && repathCooldown == 0) {
                repathCooldown = REPATH_INTERVAL;
                if (distSqr >= lastDistSqr - 0.5) {
                    if (++failedPaths >= MAX_REPATHS) {
                        targetPos = null;
                        return;
                    }
                } else {
                    failedPaths = 0;
                }
                lastDistSqr = distSqr;
                golem.getNavigation().moveTo(frontCenter.x, frontCenter.y, frontCenter.z, speed);
            }
            return;
        }
        golem.dockAt(station.getDockSpotFor(golem), front);
    }

    private void tickWool(WoolGolem wool, ChargingStationBlockEntity station, BlockPos spot, Vec3 spotCenter) {
        StorageInterfaceBlockEntity network = wool.getNetwork();
        int cruiseY = network != null ? network.getCruiseY()
                : Math.max(targetPos.getY() + 2, (int) Math.ceil(wool.getY()));
        Vec3 approach = station.getCapacity() > 1
                ? Vec3.atCenterOf(spot.above())
                : wool.approachPoint(targetPos, station.getFacing());
        WoolGolem.Flight flight = wool.flyTo(approach, cruiseY);
        if (flight == WoolGolem.Flight.STUCK) {
            targetPos = null;
            return;
        }
        boolean closeEnough = wool.position().distanceToSqr(spotCenter) <= SERVICE_RANGE_SQR
                || (station.getCapacity() == 1 && wool.isNear(targetPos));
        if (flight == WoolGolem.Flight.MOVING && !closeEnough) {
            return;
        }
        wool.hover();
        station.serviceGolem(wool);
    }

    @Nullable
    private ChargingStationBlockEntity findStation(boolean wantWind, boolean wantRepair) {
        BlockPos assigned = golem.getChargerPos();
        if (assigned != null) {
            ChargingStationBlockEntity station = stationAt(assigned);
            return station != null && station.canAccept(golem) && wantsService(station, wantWind, wantRepair)
                    ? station : null;
        }
        ChargingStationBlockEntity best = null;
        double bestDist = Double.MAX_VALUE;
        for (ChargingStationBlockEntity candidate : StorageNetworks.findInRange(
                golem.level(), golem.blockPosition(), ChargingStationBlockEntity.class)) {
            if (!candidate.isFormed() || !candidate.canAccept(golem)
                    || !wantsService(candidate, wantWind, wantRepair)) continue;
            double dist = candidate.getBlockPos().distSqr(golem.blockPosition());
            if (dist < bestDist) {
                bestDist = dist;
                best = candidate;
            }
        }
        return best;
    }

    @Nullable
    private ChargingStationBlockEntity stationAt(BlockPos pos) {
        if (!golem.level().isLoaded(pos)) return null;
        return golem.level().getBlockEntity(pos) instanceof ChargingStationBlockEntity station && station.isFormed()
                ? station : null;
    }

    private boolean wantsService(ChargingStationBlockEntity station, boolean wantWind, boolean wantRepair) {
        return (wantWind && station.canRecharge()) || (wantRepair && station.canRepair(golem));
    }
}
