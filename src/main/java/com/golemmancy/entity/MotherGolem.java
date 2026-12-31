package com.golemmancy.entity;

import java.util.EnumSet;
import java.util.List;

import javax.annotation.Nullable;

import com.golemmancy.registry.ModEntities;
import com.golemmancy.registry.ModItems;
import com.golemmancy.structure.mother.MotherAssemblerBlockEntity;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * A Golem Mãe (§10): o chefe final do Golemmancy.
 *
 * <ul>
 *   <li><b>Só golems conseguem feri-la e matá-la</b> (ataques de jogadores são bloqueados com aviso).</li>
 *   <li><b>Ataca todas as criaturas por perto</b> (priorizando golems lutadores), com golpe pesado,
 *       onda de choque sísmica e invocação de 2 Blobs Vorazes ao cair abaixo de 50% de vida.</li>
 *   <li><b>Recuo ao vencer:</b> se todos os golems lutadores ao redor forem derrotados por 10 s,
 *       ela volta ao Montador da Golem Mãe e parte do progresso (25%) é perdido.</li>
 *   <li><b>Recompensa:</b> ao ser derrotada, deixa o troféu lendário <b>Amor pelos Filhos</b>.</li>
 * </ul>
 */
public class MotherGolem extends PathfinderMob implements GeoEntity {
    /** Tempo sem golems lutadores por perto até a Golem Mãe recuar para o Montador (10 s = 200 ticks). */
    public static final int RETREAT_AFTER_TICKS = 200;

    private static final String MOVE_CONTROLLER = "move";
    private static final String ACTION_CONTROLLER = "action";
    private static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation ANIM_WALK = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation ANIM_ATTACK = RawAnimation.begin().thenPlay("attack");
    private static final RawAnimation ANIM_SLAM = RawAnimation.begin().thenPlay("slam");
    private static final RawAnimation ANIM_SUMMON = RawAnimation.begin().thenPlay("summon");

    private final AnimatableInstanceCache animCache = GeckoLibUtil.createInstanceCache(this);

    private static final EntityDataAccessor<Boolean> DATA_AWAKENED =
            SynchedEntityData.defineId(MotherGolem.class, EntityDataSerializers.BOOLEAN);

    private final ServerBossEvent bossBar = new ServerBossEvent(
            Component.translatable("entity.golemmancy.mother_golem").withStyle(ChatFormatting.LIGHT_PURPLE),
            BossEvent.BossBarColor.PURPLE,
            BossEvent.BossBarOverlay.NOTCHED_10);

    @Nullable private BlockPos assemblerPos;
    /** Quem acordou esta Mãe (cada jogador só tem uma acordada por vez, D91). */
    @Nullable private java.util.UUID owner;
    private boolean spawnedReinforcements;
    private int noFightersTicks;
    private int shockwaveCooldown = 100;

    public MotherGolem(EntityType<? extends MotherGolem> type, Level level) {
        super(type, level);
        this.xpReward = 100;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 500.0)
                .add(Attributes.ARMOR, 10.0)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.ATTACK_DAMAGE, 12.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_AWAKENED, false);
    }

    public boolean isAwakenedPhase() {
        return this.entityData.get(DATA_AWAKENED);
    }

    public void setAssemblerPos(@Nullable BlockPos pos) {
        this.assemblerPos = pos == null ? null : pos.immutable();
    }

    @Nullable
    public BlockPos getAssemblerPos() {
        return assemblerPos;
    }

    public void setNoFightersTicks(int ticks) {
        this.noFightersTicks = ticks;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MotherCombatGoal(this));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, MOVE_CONTROLLER, 4, this::animateMovement));
        controllers.add(new AnimationController<>(this, ACTION_CONTROLLER, 2, state -> PlayState.STOP)
                .triggerableAnim("attack", ANIM_ATTACK)
                .triggerableAnim("slam", ANIM_SLAM)
                .triggerableAnim("summon", ANIM_SUMMON));
    }

    private PlayState animateMovement(AnimationState<MotherGolem> state) {
        return state.setAndContinue(state.isMoving() ? ANIM_WALK : ANIM_IDLE);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return animCache;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossBar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossBar.removePlayer(player);
    }

    /**
     * Regra §10: apenas golems podem ferir e matar a Golem Mãe.
     */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypes.GENERIC_KILL) || source.is(DamageTypes.FELL_OUT_OF_WORLD)) {
            return super.hurt(source, amount);
        }
        if (!isGolemDamage(source)) {
            if (!level().isClientSide && source.getEntity() instanceof Player player) {
                player.displayClientMessage(Component.translatable("golemmancy.message.mother_golem_only")
                        .withStyle(ChatFormatting.RED), true);
            }
            return false;
        }
        return super.hurt(source, amount);
    }

    private static boolean isGolemDamage(DamageSource source) {
        Entity attacker = source.getEntity();
        if (attacker instanceof BaseGolem) return true;
        Entity direct = source.getDirectEntity();
        if (direct instanceof BaseGolem) return true;
        if (direct instanceof Projectile proj && proj.getOwner() instanceof BaseGolem) return true;
        return false;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;

        this.bossBar.setProgress(getHealth() / getMaxHealth());

        // Fase 2 (abaixo de 50% de vida): desperta e invoca 2 Blobs Vorazes auxiliares uma única vez.
        if (!spawnedReinforcements && getHealth() <= getMaxHealth() * 0.5F) {
            spawnedReinforcements = true;
            this.entityData.set(DATA_AWAKENED, true);
            summonReinforcements(server);
        }

        if (isAwakenedPhase() && tickCount % 8 == 0) {
            server.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 1.8, getZ(), 3, 0.7, 0.8, 0.7, 0.05);
        }

        // Onda de choque periódica quando há criaturas perto.
        if (--shockwaveCooldown <= 0) {
            shockwaveCooldown = isAwakenedPhase() ? 90 : 120;
            tryShockwave(server);
        }

        // Verifica se ainda há golems lutadores vivos na luta (apenas quando ligada a um Montador).
        if (assemblerPos != null && tickCount % 20 == 0) {
            AABB fightArea = new AABB(assemblerPos).inflate(24.0);
            List<BaseGolem> fighters = server.getEntitiesOfClass(BaseGolem.class, fightArea,
                    g -> g.isAlive() && g.isFighter() && !g.isWoundDown());
            if (fighters.isEmpty()) {
                noFightersTicks += 20;
                if (noFightersTicks >= RETREAT_AFTER_TICKS) {
                    retreatToAssembler(server);
                }
            } else {
                noFightersTicks = 0;
            }
        }
    }

    private void summonReinforcements(ServerLevel server) {
        for (int i = 0; i < 2; i++) {
            FleshBlob blob = ModEntities.FLESH_BLOB.get().create(server);
            if (blob == null) continue;
            blob.setTier(2);
            blob.configureArena(blockPosition(), 14, null);
            double ox = (i == 0 ? -2.2 : 2.2);
            blob.moveTo(getX() + ox, getY(), getZ() + 1.5, getYRot(), 0.0F);
            server.addFreshEntity(blob);
        }
        server.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.5, getZ(), 30, 1.2, 1.2, 1.2, 0.1);
        server.playSound(null, blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.8F, 1.2F);
        triggerAnim(ACTION_CONTROLLER, "summon");
    }

    private void tryShockwave(ServerLevel server) {
        AABB box = getBoundingBox().inflate(4.5);
        List<LivingEntity> victims = server.getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && e != this && !(e instanceof FleshBlob) && !(e instanceof WoolGolem));
        if (victims.isEmpty()) return;

        for (LivingEntity victim : victims) {
            victim.hurt(damageSources().mobAttack(this), 8.0F);
            Vec3 push = victim.position().subtract(position()).normalize().scale(0.6);
            victim.push(push.x, 0.3, push.z);
        }
        server.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + 0.6, getZ(), 6, 1.8, 0.3, 1.8, 0.05);
        server.playSound(null, blockPosition(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.HOSTILE, 1.2F, 0.6F);
        triggerAnim(ACTION_CONTROLLER, "slam");
    }

    /** Se todos os golems lutadores perderem, a Golem Mãe recua ao Montador e desconta 25% do progresso (§10). */
    public void retreatToAssembler(ServerLevel server) {
        if (assemblerPos != null && server.getBlockEntity(assemblerPos) instanceof MotherAssemblerBlockEntity assembler) {
            assembler.onFightLost();
        }
        for (ServerPlayer player : server.getPlayers(p -> p.distanceToSqr(this) < 64.0 * 64.0)) {
            player.sendSystemMessage(Component.translatable("golemmancy.message.mother_retreated")
                    .withStyle(ChatFormatting.RED));
        }
        server.sendParticles(ParticleTypes.PORTAL, getX(), getY() + 1.5, getZ(), 40, 1.0, 1.2, 1.0, 0.15);
        server.playSound(null, blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 1.0F, 0.5F);
        discard();
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        com.golemmancy.progress.ProgressSavedData.trigger(level, "mother_defeated");
        spawnAtLocation(new ItemStack(ModItems.LOVE_FOR_CHILDREN.get()));

        if (assemblerPos != null && level.getBlockEntity(assemblerPos) instanceof MotherAssemblerBlockEntity assembler) {
            assembler.onMotherDefeated();
        }
        for (ServerPlayer player : level.getPlayers(p -> p.distanceToSqr(this) < 96.0 * 96.0)) {
            player.sendSystemMessage(Component.translatable("golemmancy.message.mother_defeated")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        }
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, getX(), getY() + 1.5, getZ(), 60, 1.5, 1.5, 1.5, 0.2);
        level.playSound(null, blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0F, 1.0F);
    }

    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    public void setOwner(@Nullable java.util.UUID owner) {
        this.owner = owner;
    }

    @Nullable
    public java.util.UUID getOwner() {
        return owner;
    }

    /** Morreu ou sumiu de vez: o dono pode acordar outra Mãe. */
    @Override
    public void remove(RemovalReason reason) {
        if (reason.shouldDestroy() && owner != null && level() instanceof ServerLevel server) {
            com.golemmancy.structure.mother.MotherOwners.get(server).release(owner, getUUID());
        }
        super.remove(reason);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (assemblerPos != null) tag.putLong("AssemblerPos", assemblerPos.asLong());
        if (owner != null) tag.putUUID("Owner", owner);
        tag.putBoolean("SpawnedReinforcements", spawnedReinforcements);
        tag.putInt("NoFightersTicks", noFightersTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        assemblerPos = tag.contains("AssemblerPos") ? BlockPos.of(tag.getLong("AssemblerPos")) : null;
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        spawnedReinforcements = tag.getBoolean("SpawnedReinforcements");
        noFightersTicks = tag.getInt("NoFightersTicks");
        if (spawnedReinforcements) this.entityData.set(DATA_AWAKENED, true);
    }

    /** IA de combate da Golem Mãe: ataca todas as criaturas próximas, priorizando golems lutadores. */
    private static class MotherCombatGoal extends Goal {
        private final MotherGolem mother;
        @Nullable private LivingEntity target;
        private int scanCooldown;
        private int attackCooldown;
        private int repathCooldown;

        MotherCombatGoal(MotherGolem mother) {
            this.mother = mother;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (--scanCooldown > 0) return false;
            scanCooldown = 10;
            target = findTarget();
            return target != null;
        }

        @Override
        public boolean canContinueToUse() {
            return target != null && target.isAlive() && mother.distanceToSqr(target) < 28.0 * 28.0;
        }

        @Override
        public void start() {
            repathCooldown = 0;
        }

        @Override
        public void stop() {
            target = null;
            mother.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (target == null) return;
            mother.getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (attackCooldown > 0) attackCooldown--;

            double reach = 3.2;
            if (mother.distanceToSqr(target) <= reach * reach) {
                mother.getNavigation().stop();
                if (attackCooldown <= 0) {
                    attackCooldown = mother.isAwakenedPhase() ? 22 : 28;
                    float dmg = (float) mother.getAttributeValue(Attributes.ATTACK_DAMAGE);
                    target.hurt(mother.damageSources().mobAttack(mother), dmg);
                    Vec3 knock = target.position().subtract(mother.position()).normalize().scale(0.5);
                    target.push(knock.x, 0.25, knock.z);
                    mother.playSound(SoundEvents.IRON_GOLEM_ATTACK, 1.0F, 0.7F);
                    mother.triggerAnim(ACTION_CONTROLLER, "attack");
                }
                return;
            }
            if (--repathCooldown <= 0) {
                repathCooldown = 10;
                mother.getNavigation().moveTo(target, 1.0);
            }
        }

        @Nullable
        private LivingEntity findTarget() {
            AABB box = mother.getBoundingBox().inflate(18.0, 6.0, 18.0);
            LivingEntity bestFighter = null;
            double bestFighterDist = Double.MAX_VALUE;
            LivingEntity bestOther = null;
            double bestOtherDist = Double.MAX_VALUE;

            for (LivingEntity e : mother.level().getEntitiesOfClass(LivingEntity.class, box)) {
                if (!e.isAlive() || e == mother || e instanceof FleshBlob || e instanceof WoolGolem) continue;
                if (e instanceof Player p && (p.isCreative() || p.isSpectator())) continue;
                double d = mother.distanceToSqr(e);
                if (e instanceof BaseGolem g && g.isFighter()) {
                    if (d < bestFighterDist) {
                        bestFighterDist = d;
                        bestFighter = e;
                    }
                } else if (d < bestOtherDist) {
                    bestOtherDist = d;
                    bestOther = e;
                }
            }
            return bestFighter != null ? bestFighter : bestOther;
        }
    }
}
