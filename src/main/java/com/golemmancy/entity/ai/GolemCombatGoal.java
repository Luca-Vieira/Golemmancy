package com.golemmancy.entity.ai;

import java.util.EnumSet;
import java.util.List;

import javax.annotation.Nullable;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.entity.FleshBlob;
import com.golemmancy.entity.MotherGolem;
import com.golemmancy.structure.portal.DimensionalPortalBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Comportamento de combate dos golems (§3.4 / §8.4):
 * ativa quando o golem tem uma arma nos braços (Espada, Lança, Besta ou Lança-Chamas) e uma
 * área marcada ou um Portal Dimensional atribuído.
 *
 * <p><b>Desempenho:</b> ocioso, procura inimigos apenas a cada ~2 s com atraso inicial sorteado.
 */
public class GolemCombatGoal extends Goal {
    /** Intervalo entre buscas quando não há inimigos (20 passos ≈ 2 s). */
    private static final int IDLE_SCAN_INTERVAL = 20;
    private static final int MIN_REPATH_INTERVAL = 8;

    private final BaseGolem golem;
    private final double speed;

    private int scanCooldown;
    private int attackCooldown;
    private int repathCooldown;
    @Nullable private LivingEntity target;

    public GolemCombatGoal(BaseGolem golem, double speed) {
        this.golem = golem;
        this.speed = speed;
        this.scanCooldown = golem.getRandom().nextInt(IDLE_SCAN_INTERVAL);
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!golem.isFighter()) return false;
        if (golem.consumeOrdersChanged()) scanCooldown = 0;
        if (--scanCooldown > 0) return false;
        scanCooldown = IDLE_SCAN_INTERVAL;
        AABB zone = combatZone();
        if (zone == null) return false;
        target = findTarget(zone);
        return target != null;
    }

    @Override
    public boolean canContinueToUse() {
        if (!golem.isFighter() || target == null || !target.isAlive()) return false;
        AABB zone = combatZone();
        return zone != null && zone.inflate(2.0).contains(target.position());
    }

    @Override
    public void start() {
        repathCooldown = 0;
    }

    @Override
    public void stop() {
        target = null;
        golem.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (target == null || !target.isAlive()) return;
        golem.getLookControl().setLookAt(target, 30.0F, 30.0F);
        if (attackCooldown > 0) attackCooldown--;

        double range = golem.getWeaponRange();
        double distSq = golem.distanceToSqr(target);
        boolean inRange = distSq <= range * range;

        if (inRange) {
            golem.getNavigation().stop();
            if (attackCooldown <= 0) {
                performAttack(target);
                attackCooldown = golem.getWeaponCooldownTicks();
            }
            return;
        }

        if (--repathCooldown <= 0) {
            repathCooldown = MIN_REPATH_INTERVAL;
            golem.getNavigation().moveTo(target, speed);
        }
    }

    private void performAttack(LivingEntity victim) {
        float damage = golem.getEffectiveAttackDamage();
        golem.swing(InteractionHand.MAIN_HAND);
        golem.drainWind(4);

        if (golem.isRangedWeapon()) {
            fireCrossbowBolt(victim, damage);
            return;
        }
        if (golem.isFlamethrower()) {
            fireFlamethrower(victim, damage);
            return;
        }
        // Espada ou Lança (corpo-a-corpo).
        victim.hurt(golem.damageSources().mobAttack(golem), damage);
        golem.level().playSound(null, golem.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP,
                SoundSource.NEUTRAL, 0.7F, 1.0F);
    }

    private void fireCrossbowBolt(LivingEntity victim, float damage) {
        Arrow arrow = new Arrow(golem.level(), golem, new ItemStack(Items.ARROW), null);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        arrow.setBaseDamage(damage);
        double dx = victim.getX() - golem.getX();
        double dy = victim.getY(0.5) - arrow.getY();
        double dz = victim.getZ() - golem.getZ();
        double horiz = Math.sqrt(dx * dx + dz * dz);
        arrow.shoot(dx, dy + horiz * 0.12, dz, 1.6F, 2.0F);
        golem.level().addFreshEntity(arrow);
        golem.level().playSound(null, golem.blockPosition(), SoundEvents.CROSSBOW_SHOOT,
                SoundSource.NEUTRAL, 0.8F, 1.05F);
    }

    private void fireFlamethrower(LivingEntity primary, float damage) {
        Vec3 start = golem.getEyePosition();
        Vec3 dir = primary.position().add(0, primary.getBbHeight() * 0.5, 0).subtract(start).normalize();
        if (golem.level() instanceof ServerLevel server) {
            for (int i = 1; i <= 6; i++) {
                Vec3 p = start.add(dir.scale(i * 0.65));
                server.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 2, 0.15, 0.15, 0.15, 0.02);
            }
        }
        AABB cone = primary.getBoundingBox().inflate(1.8);
        List<LivingEntity> hit = golem.level().getEntitiesOfClass(LivingEntity.class, cone,
                e -> e.isAlive() && (e instanceof MotherGolem || e instanceof FleshBlob || e instanceof Monster));
        for (LivingEntity enemy : hit) {
            enemy.hurt(golem.damageSources().mobAttack(golem), damage);
            enemy.igniteForSeconds(3.0F);
        }
        golem.level().playSound(null, golem.blockPosition(), SoundEvents.BLAZE_SHOOT,
                SoundSource.NEUTRAL, 0.7F, 1.1F);
    }

    @Nullable
    private AABB combatZone() {
        BlockPos stationPos = golem.getStationPos();
        if (stationPos != null && golem.level().isLoaded(stationPos)
                && golem.level().getBlockEntity(stationPos) instanceof DimensionalPortalBlockEntity portal
                && portal.isFormed()) {
            return portal.getArenaBox();
        }
        BoundingBox area = golem.getWorkArea();
        if (area != null) {
            return new AABB(area.minX(), area.minY() - 1, area.minZ(),
                    area.maxX() + 1, area.maxY() + 3, area.maxZ() + 1);
        }
        // Mesmo sem área marcada, um lutador perto de uma Golem Mãe entra automaticamente em combate!
        AABB nearMother = golem.getBoundingBox().inflate(20.0, 8.0, 20.0);
        if (!golem.level().getEntitiesOfClass(MotherGolem.class, nearMother, MotherGolem::isAlive).isEmpty()) {
            return nearMother;
        }
        return null;
    }

    @Nullable
    private LivingEntity findTarget(AABB zone) {
        // Prioridade 0: Golem Mãe (chefe final!).
        MotherGolem bestMother = null;
        double bestMotherDist = Double.MAX_VALUE;
        for (MotherGolem mother : golem.level().getEntitiesOfClass(MotherGolem.class, zone)) {
            if (!mother.isAlive()) continue;
            double d = golem.distanceToSqr(mother);
            if (d < bestMotherDist) {
                bestMotherDist = d;
                bestMother = mother;
            }
        }
        if (bestMother != null) return bestMother;

        // Prioridade 1: Blobs de Carne na arena/área.
        FleshBlob bestBlob = null;
        double bestBlobDist = Double.MAX_VALUE;
        for (FleshBlob blob : golem.level().getEntitiesOfClass(FleshBlob.class, zone)) {
            if (!blob.isAlive()) continue;
            double d = golem.distanceToSqr(blob);
            if (d < bestBlobDist) {
                bestBlobDist = d;
                bestBlob = blob;
            }
        }
        if (bestBlob != null) return bestBlob;

        // Prioridade 2: monstros hostis na área de patrulha (se o golem estiver em área marcada).
        if (!golem.hasArea()) return null;
        Monster bestMob = null;
        double bestMobDist = Double.MAX_VALUE;
        for (Monster mob : golem.level().getEntitiesOfClass(Monster.class, zone)) {
            if (!mob.isAlive()) continue;
            double d = golem.distanceToSqr(mob);
            if (d < bestMobDist) {
                bestMobDist = d;
                bestMob = mob;
            }
        }
        return bestMob;
    }
}
