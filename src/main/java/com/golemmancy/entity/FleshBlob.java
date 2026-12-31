package com.golemmancy.entity;

import java.util.EnumSet;

import javax.annotation.Nullable;

import com.golemmancy.registry.ModItems;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;

/**
 * Blob de Carne (§8.4): criatura invocada pelo Portal Dimensional para testar o combate dos golems.
 *
 * <ul>
 *   <li><b>Só golems conseguem feri-lo e matá-lo</b> (ataques de jogadores são bloqueados com aviso).</li>
 *   <li><b>Ataca golems</b> dentro da arena do portal.</li>
 *   <li><b>3 níveis:</b> Menor (20 vida, 3 dano), Voraz (45 vida, 5 dano) e Abissal (90 vida, 8 dano).</li>
 *   <li><b>Anti-lag:</b> preso à arena e derrete automaticamente após 60 s sem morrer.</li>
 * </ul>
 */
public class FleshBlob extends PathfinderMob {
    /** Tempo máximo de vida sem morrer antes de derreter (60 s = 1.200 ticks — §8.4 anti-lag). */
    public static final int DEFAULT_LIFETIME_TICKS = 1200;
    public static final int DEFAULT_ARENA_RADIUS = 8;

    public static final float MIN_SIZE_FACTOR = 0.72F;
    public static final float MAX_SIZE_FACTOR = 1.42F;

    private static final EntityDataAccessor<Integer> DATA_TIER =
            SynchedEntityData.defineId(FleshBlob.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_SIZE_FACTOR =
            SynchedEntityData.defineId(FleshBlob.class, EntityDataSerializers.FLOAT);

    @Nullable private BlockPos arenaCenter;
    private int arenaRadius = DEFAULT_ARENA_RADIUS;
    @Nullable private BlockPos portalPos;
    private int lifetimeRemaining = DEFAULT_LIFETIME_TICKS;
    private boolean sizeRolled;

    public FleshBlob(EntityType<? extends FleshBlob> type, Level level) {
        super(type, level);
        this.xpReward = 0;
        if (!level.isClientSide) {
            rollRandomSize();
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.ATTACK_DAMAGE, 3.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.25);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_TIER, 1);
        builder.define(DATA_SIZE_FACTOR, 1.0F);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_TIER.equals(key) || DATA_SIZE_FACTOR.equals(key)) {
            refreshDimensions();
        }
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return super.getDefaultDimensions(pose).scale(getVisualScale());
    }

    @Nullable
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                        MobSpawnType spawnType, @Nullable SpawnGroupData spawnGroupData) {
        if (!sizeRolled) rollRandomSize();
        return super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
    }

    public int getTier() {
        return this.entityData.get(DATA_TIER);
    }

    public float getSizeFactor() {
        return this.entityData.get(DATA_SIZE_FACTOR);
    }

    /** Sorteia uma variação aleatória de tamanho (72% a 142%) e ajusta hitbox e atributos. */
    public void rollRandomSize() {
        float rolled = MIN_SIZE_FACTOR + this.random.nextFloat() * (MAX_SIZE_FACTOR - MIN_SIZE_FACTOR);
        setSizeFactor(rolled);
    }

    /** Define o fator de tamanho aleatório (0,65 a 1,50) e recalcula vida, dano, velocidade e hitbox. */
    public void setSizeFactor(float factor) {
        float clamped = Math.clamp(factor, 0.65F, 1.50F);
        this.sizeRolled = true;
        this.entityData.set(DATA_SIZE_FACTOR, clamped);
        refreshDimensions();
        applyScaledStats(true);
    }

    /** Define o nível (1 = Menor, 2 = Voraz, 3 = Abissal) e ajusta vida, dano, velocidade e escala. */
    public void setTier(int tier) {
        int clamped = Math.clamp(tier, 1, 3);
        this.entityData.set(DATA_TIER, clamped);
        refreshDimensions();
        applyScaledStats(true);
    }

    private void applyScaledStats(boolean healToFull) {
        if (level().isClientSide) return;
        int tier = getTier();
        float factor = getSizeFactor();
        double baseHp = switch (tier) {
            case 3 -> 90.0;
            case 2 -> 45.0;
            default -> 20.0;
        };
        double baseDmg = switch (tier) {
            case 3 -> 8.0;
            case 2 -> 5.0;
            default -> 3.0;
        };
        double baseSpeed = switch (tier) {
            case 3 -> 0.22;
            case 2 -> 0.24;
            default -> 0.25;
        };
        // Menores são mais frágeis porém mais ágeis; maiores são mais resistentes, batem mais forte e pesam mais.
        double maxHp = Math.max(8.0, Math.round(baseHp * factor));
        double dmg = baseDmg * (0.65 + 0.35 * factor);
        double speed = baseSpeed * (1.28 - 0.28 * factor);

        AttributeInstance hpAttr = getAttribute(Attributes.MAX_HEALTH);
        if (hpAttr != null) hpAttr.setBaseValue(maxHp);
        AttributeInstance dmgAttr = getAttribute(Attributes.ATTACK_DAMAGE);
        if (dmgAttr != null) dmgAttr.setBaseValue(dmg);
        AttributeInstance spdAttr = getAttribute(Attributes.MOVEMENT_SPEED);
        if (spdAttr != null) spdAttr.setBaseValue(speed);
        if (healToFull) {
            setHealth((float) maxHp);
        } else if (getHealth() > maxHp) {
            setHealth((float) maxHp);
        }
    }

    public void configureArena(BlockPos center, int radius, @Nullable BlockPos portal) {
        this.arenaCenter = center.immutable();
        this.arenaRadius = Math.max(3, radius);
        this.portalPos = portal == null ? null : portal.immutable();
    }

    @Nullable
    public BlockPos getArenaCenter() {
        return arenaCenter;
    }

    public int getArenaRadius() {
        return arenaRadius;
    }

    @Nullable
    public BlockPos getPortalPos() {
        return portalPos;
    }

    public int getLifetimeRemaining() {
        return lifetimeRemaining;
    }

    public void setLifetimeRemaining(int ticks) {
        this.lifetimeRemaining = Math.max(1, ticks);
    }

    /** Escala visual combinando o nível do blob com sua variação aleatória de tamanho. */
    public float getVisualScale() {
        float tierScale = switch (getTier()) {
            case 3 -> 1.45F;
            case 2 -> 1.12F;
            default -> 0.85F;
        };
        return Math.clamp(tierScale * getSizeFactor(), 0.62F, 2.00F);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new BlobAttackGolemGoal(this));
        this.goalSelector.addGoal(2, new StayInArenaGoal(this));
    }

    /**
     * Regra §8.4: apenas golems conseguem matar Blobs de Carne.
     * Dano de /kill ou void continua funcionando; fogo/efeitos só entram se causados por golem.
     */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypes.GENERIC_KILL) || source.is(DamageTypes.FELL_OUT_OF_WORLD)) {
            return super.hurt(source, amount);
        }
        if (!isGolemDamage(source)) {
            if (!level().isClientSide && source.getEntity() instanceof Player player) {
                player.displayClientMessage(Component.translatable("golemmancy.message.blob_golem_only")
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
        if (level().isClientSide) return;

        // Anti-lag: se não morrer dentro do tempo limite, derrete sem deixar lag.
        if (--lifetimeRemaining <= 0) {
            meltAway();
        }
    }

    private void meltAway() {
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 0.5, getZ(), 12, 0.3, 0.3, 0.3, 0.02);
        }
        playSound(SoundEvents.SLIME_SQUISH, 0.8F, 0.6F);
        discard();
    }

    private void rollLoot(ServerLevel level, DamageSource source, String path) {
        var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
                com.golemmancy.Golemmancy.id(path));
        var table = level.getServer().reloadableRegistries().getLootTable(key);
        var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.THIS_ENTITY, this)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, position())
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.DAMAGE_SOURCE, source)
                .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.ENTITY);
        table.getRandomItems(params, this::spawnAtLocation);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        // O que cai vem das tabelas de saque (dados): uma por nível, mais um extra para os Blobs grandes.
        int tier = Math.clamp(getTier(), 1, 3);
        rollLoot(level, source, "entities/flesh_blob/tier_" + tier);
        if (getSizeFactor() >= 1.20F) rollLoot(level, source, "entities/flesh_blob/big_bonus");

        // Notifica o Portal Dimensional dono deste blob (para estatísticas na tela).
        if (portalPos != null && level.getBlockEntity(portalPos) instanceof com.golemmancy.structure.portal.DimensionalPortalBlockEntity portal) {
            portal.onBlobKilled();
        }
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.SLIME_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SLIME_DEATH;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Tier", getTier());
        tag.putFloat("SizeFactor", getSizeFactor());
        tag.putInt("Lifetime", lifetimeRemaining);
        tag.putInt("ArenaRadius", arenaRadius);
        if (arenaCenter != null) tag.putLong("ArenaCenter", arenaCenter.asLong());
        if (portalPos != null) tag.putLong("PortalPos", portalPos.asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        int tier = tag.contains("Tier") ? Math.clamp(tag.getInt("Tier"), 1, 3) : 1;
        this.entityData.set(DATA_TIER, tier);
        if (tag.contains("SizeFactor")) {
            this.entityData.set(DATA_SIZE_FACTOR, Math.clamp(tag.getFloat("SizeFactor"), 0.65F, 1.50F));
            this.sizeRolled = true;
        }
        refreshDimensions();
        applyScaledStats(false);
        lifetimeRemaining = tag.contains("Lifetime") ? tag.getInt("Lifetime") : DEFAULT_LIFETIME_TICKS;
        arenaRadius = tag.contains("ArenaRadius") ? tag.getInt("ArenaRadius") : DEFAULT_ARENA_RADIUS;
        arenaCenter = tag.contains("ArenaCenter") ? BlockPos.of(tag.getLong("ArenaCenter")) : null;
        portalPos = tag.contains("PortalPos") ? BlockPos.of(tag.getLong("PortalPos")) : null;
    }

    /** IA simples e barata: persegue e ataca o golem terrestre mais próximo dentro da arena. */
    private static class BlobAttackGolemGoal extends Goal {
        private final FleshBlob blob;
        @Nullable private BaseGolem target;
        private int scanCooldown;
        private int attackCooldown;
        private int repathCooldown;

        BlobAttackGolemGoal(FleshBlob blob) {
            this.blob = blob;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (--scanCooldown > 0) return false;
            scanCooldown = 12;
            target = findNearestGolem();
            return target != null;
        }

        @Override
        public boolean canContinueToUse() {
            if (target == null || !target.isAlive()) return false;
            return isInsideArena(target.blockPosition());
        }

        @Override
        public void start() {
            repathCooldown = 0;
        }

        @Override
        public void stop() {
            target = null;
            blob.getNavigation().stop();
        }

        @Override
        public void tick() {
            if (target == null) return;
            blob.getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (attackCooldown > 0) attackCooldown--;

            double reach = 1.6 + blob.getVisualScale() * 0.5;
            if (blob.distanceToSqr(target) <= reach * reach) {
                blob.getNavigation().stop();
                if (attackCooldown == 0) {
                    attackCooldown = 22;
                    float damage = (float) blob.getAttributeValue(Attributes.ATTACK_DAMAGE);
                    target.hurt(blob.damageSources().mobAttack(blob), damage);
                    blob.playSound(SoundEvents.SLIME_ATTACK, 0.7F, 0.9F);
                }
                return;
            }
            if (--repathCooldown <= 0) {
                repathCooldown = 10;
                blob.getNavigation().moveTo(target, 1.0);
            }
        }

        @Nullable
        private BaseGolem findNearestGolem() {
            BlockPos center = blob.arenaCenter != null ? blob.arenaCenter : blob.blockPosition();
            int r = blob.arenaRadius + 2;
            AABB box = new AABB(center).inflate(r, 4, r);
            BaseGolem best = null;
            double bestDist = Double.MAX_VALUE;
            for (BaseGolem golem : blob.level().getEntitiesOfClass(BaseGolem.class, box)) {
                if (!golem.isAlive() || golem instanceof WoolGolem) continue;
                double d = blob.distanceToSqr(golem);
                if (d < bestDist) {
                    bestDist = d;
                    best = golem;
                }
            }
            return best;
        }

        private boolean isInsideArena(BlockPos pos) {
            if (blob.arenaCenter == null) return blob.distanceToSqr(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5) <= 144.0;
            int dx = Math.abs(pos.getX() - blob.arenaCenter.getX());
            int dz = Math.abs(pos.getZ() - blob.arenaCenter.getZ());
            return dx <= blob.arenaRadius + 2 && dz <= blob.arenaRadius + 2;
        }
    }

    /** Mantém o blob dentro da arena caso seja empurrado para fora. */
    private static class StayInArenaGoal extends Goal {
        private final FleshBlob blob;
        private int cooldown;

        StayInArenaGoal(FleshBlob blob) {
            this.blob = blob;
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            if (blob.arenaCenter == null) return false;
            if (--cooldown > 0) return false;
            cooldown = 15;
            double distSq = blob.blockPosition().distSqr(blob.arenaCenter);
            return distSq > (double) blob.arenaRadius * blob.arenaRadius;
        }

        @Override
        public void start() {
            if (blob.arenaCenter != null) {
                blob.getNavigation().moveTo(blob.arenaCenter.getX() + 0.5, blob.arenaCenter.getY(),
                        blob.arenaCenter.getZ() + 0.5, 1.0);
            }
        }
    }
}
