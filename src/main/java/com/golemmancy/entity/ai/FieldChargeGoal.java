package com.golemmancy.entity.ai;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import com.golemmancy.entity.BaseGolem;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;

/**
 * Carregador de campo: com a peça Carregador de Campo nos braços e uma área marcada, o golem vigia
 * os colegas dentro da área e vai recarregar quem caiu abaixo de 50% (ou desligou sem corda!).
 *
 * <p>Ele transfere da própria corda até deixar o colega em 90% (ou até ele próprio baixar para 25%,
 * quando volta para uma Estação de Carregamento).
 *
 * <p><b>Desempenho:</b> só procura colegas a cada ~3 s (espalhado entre os golems). Alvos inalcançáveis
 * são pulados por 30 s (D105).
 */
public class FieldChargeGoal extends Goal {
    /** Passos (de 2 ticks) entre buscas na área (~3 s). */
    private static final int SCAN_INTERVAL = 30;
    private static final int REPATH_INTERVAL = 10;
    private static final int MAX_REPATHS = 5;
    private static final double CHARGE_RANGE_SQR = 2.5 * 2.5;
    /** Porcentagem abaixo da qual um colega entra na fila para receber corda. */
    private static final int TARGET_LOW_PERCENT = 50;
    /** Porcentagem em que o carregador considera o colega satisfeito. */
    private static final int TARGET_DONE_PERCENT = 90;
    /** Reserva mínima que o carregador guarda para si (para conseguir voltar ao carregador fixo). */
    private static final int SELF_RESERVE_PERCENT = 25;
    /** Corda entregue ao colega por passo (2 ticks). */
    private static final int GIVE_PER_STEP = 240;
    /** Corda gasta pelo carregador por passo (leve eficiência de campo). */
    private static final int COST_PER_STEP = 200;
    /** Tempo em ticks que um alvo inalcançável fica pulado (30 s). */
    private static final long UNREACHABLE_TICKS = 600L;

    private final BaseGolem golem;
    private final double speed;
    private final Map<UUID, Long> unreachableUntil = new HashMap<>();

    @Nullable private BaseGolem target;
    private int scanCooldown;
    private int repathCooldown;
    private int failedPaths;
    private double lastDistSqr = Double.MAX_VALUE;
    private int soundSteps;

    public FieldChargeGoal(BaseGolem golem, double speed) {
        this.golem = golem;
        this.speed = speed;
        this.scanCooldown = Math.floorMod(golem.getId() * 11, SCAN_INTERVAL);
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!golem.isFieldCharger() || !hasSpareWind()) return false;
        if (golem.consumeOrdersChanged()) scanCooldown = 0;
        if (--scanCooldown > 0) return false;
        scanCooldown = SCAN_INTERVAL;

        target = findTarget();
        return target != null;
    }

    @Override
    public boolean canContinueToUse() {
        if (!golem.isFieldCharger() || !hasSpareWind()) return false;
        if (target == null || !target.isAlive() || target.isRemoved()) return false;
        if (target.getWindPercent() >= TARGET_DONE_PERCENT) return false;
        BoundingBox area = golem.getWorkArea();
        return area != null && area.isInside(target.blockPosition());
    }

    @Override
    public void start() {
        repathCooldown = 0;
        failedPaths = 0;
        lastDistSqr = Double.MAX_VALUE;
        soundSteps = 0;
    }

    @Override
    public void stop() {
        target = null;
        golem.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (target == null) return;
        double distSqr = golem.distanceToSqr(target);
        if (distSqr > CHARGE_RANGE_SQR) {
            if (repathCooldown > 0) repathCooldown--;
            if (golem.getNavigation().isDone() && repathCooldown == 0) {
                repathCooldown = REPATH_INTERVAL;
                if (distSqr >= lastDistSqr - 0.5) {
                    if (++failedPaths >= MAX_REPATHS) {
                        unreachableUntil.put(target.getUUID(), golem.level().getGameTime() + UNREACHABLE_TICKS);
                        target = null;
                        return;
                    }
                } else {
                    failedPaths = 0;
                }
                lastDistSqr = distSqr;
                golem.getNavigation().moveTo(target, speed);
            }
            return;
        }

        if (!golem.getNavigation().isDone()) golem.getNavigation().stop();
        golem.getLookControl().setLookAt(target, 30.0F, 30.0F);

        target.markFieldCharged();
        int given = target.addWind(GIVE_PER_STEP);
        if (given > 0) {
            int cost = Math.max(1, given * COST_PER_STEP / GIVE_PER_STEP);
            golem.drainWind(cost);
            if (++soundSteps >= 6) {
                soundSteps = 0;
                golem.swing(InteractionHand.MAIN_HAND);
                float pitch = 0.85F + (target.getWindPercent() / 100.0F) * 0.65F;
                golem.playSound(SoundEvents.LEVER_CLICK, 0.35F, pitch);
            }
        }
    }

    private boolean hasSpareWind() {
        return golem.getWindPercent() > SELF_RESERVE_PERCENT;
    }

    @Nullable
    private BaseGolem findTarget() {
        BoundingBox area = golem.getWorkArea();
        if (area == null) return null;
        long now = golem.level().getGameTime();
        if (!unreachableUntil.isEmpty()) unreachableUntil.values().removeIf(until -> until <= now);

        AABB box = new AABB(area.minX(), area.minY(), area.minZ(), area.maxX() + 1, area.maxY() + 1, area.maxZ() + 1);
        List<BaseGolem> candidates = golem.level().getEntitiesOfClass(BaseGolem.class, box,
                other -> other != golem && other.isAlive() && other.hasBrain()
                        && !unreachableUntil.containsKey(other.getUUID())
                        && other.getWindPercent() < TARGET_LOW_PERCENT
                        && (!other.isFieldCharger() || other.isWoundDown()));
        BaseGolem best = null;
        int bestPercent = Integer.MAX_VALUE;
        for (BaseGolem candidate : candidates) {
            int pct = candidate.isWoundDown() ? -1 : candidate.getWindPercent();
            if (pct < bestPercent) {
                bestPercent = pct;
                best = candidate;
            }
        }
        return best;
    }
}
