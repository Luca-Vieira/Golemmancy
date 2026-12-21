package com.golemmancy.entity;

import javax.annotation.Nullable;

import com.golemmancy.entity.ai.RechargeAndRepairGoal;
import com.golemmancy.entity.ai.WoolEnergyGoal;
import com.golemmancy.entity.ai.WoolGolemWorkGoal;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.registry.ModItems;
import com.golemmancy.storage.StorageInterfaceBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Golem de lã: um balão com bracinhos que voa (seção 3.6).
 *
 * <ul>
 *   <li>Serve <b>só</b> ao sistema de armazenamento: busca os pedidos e guarda o que entra na interface.</li>
 *   <li>Voa na <b>altura de cruzeiro</b> da rede e só desce para chegar nos conectores e na interface.</li>
 *   <li>Não cai e não é atacado (só o jogador consegue feri-lo).</li>
 *   <li>Upgrades: só carga (braços) e, no futuro, baterias (coração).</li>
 * </ul>
 *
 * <p><b>Desempenho:</b> parado no ar, não calcula física. O voo é em linha reta entre poucos pontos
 * (subir, cruzar, descer), sem busca de caminho.
 */
public class WoolGolem extends BaseGolem {
    /** O que o golem está fazendo agora (salvo junto com ele). */
    public enum Phase {
        /** Parado acima da interface, esperando serviço. */
        IDLE,
        /** Indo ao conector buscar um pedido. */
        FETCH,
        /** Levando o pedido para a saída da interface. */
        DELIVER,
        /** Indo à interface pegar o que está na entrada. */
        PICK_UP,
        /** Levando para guardar num inventário da rede. */
        STORE,
        /** Devolvendo à entrada o que não coube em lugar nenhum. */
        RETURN
    }

    /** Resultado de um passo de voo. */
    public enum Flight { MOVING, ARRIVED, STUCK }

    /** RF carregado por viagem quando o Golem de Lã transporta energia (§3.6 / §9.2). */
    public static final int BASE_ENERGY_CAPACITY = 4_000;
    /** Bônus de carga de RF quando equipado com uma Bateria de Cobre no encaixe de coração. */
    public static final int BATTERY_ENERGY_BONUS = 8_000;
    /** Bônus de carga de RF quando equipado com uma Bateria Avançada no encaixe de coração. */
    public static final int ADVANCED_BATTERY_ENERGY_BONUS = 24_000;

    private static final EntityDataAccessor<Integer> DATA_CARRIED_ENERGY =
            SynchedEntityData.defineId(WoolGolem.class, EntityDataSerializers.INT);

    private static final double ARRIVE_DISTANCE = 0.2;
    /** Quanto subir a mais quando algo bloqueia o caminho na altura de cruzeiro. */
    private static final int CLIMB_STEP = 2;
    private static final int MAX_CLIMB = 24;
    /** Ticks sem sair do lugar para considerar que algo bloqueia. */
    private static final int STUCK_WINDOW = 10;
    /** Quantas vezes seguidas bloqueado até desistir do destino. */
    private static final int MAX_STUCK_WINDOWS = 16;
    /** Depois de cruzar sob um teto, anda tantos blocos e tenta subir de novo. */
    private static final double CEILING_RETRY_DISTANCE = 4.0;
    private static final Direction[] APPROACH_ORDER = {Direction.UP, Direction.NORTH, Direction.SOUTH, Direction.EAST,
            Direction.WEST, Direction.DOWN};

    @Nullable private BlockPos networkPos;
    private Phase phase = Phase.IDLE;
    /** Pedido sendo buscado (item e quantidade). */
    private ItemStack jobItem = ItemStack.EMPTY;
    @Nullable private BlockPos jobConnector;
    @Nullable private BlockPos jobInventory;
    /** Guardar: o espaço da entrada reservado para este golem. */
    private int jobSlot = -1;
    /** Buscar: é ingrediente do crafting (vai para a reserva do crafting, não para a saída). */
    private boolean jobCraft;
    /** Opcional: Interface de Entrega remota atendida por este serviço. */
    @Nullable private BlockPos jobDelivery;

    // Voo (não é salvo).
    @Nullable private Vec3 flightTarget;
    private Vec3 lastPosition = Vec3.ZERO;
    private int stuckTicks;
    private int stuckWindows;
    private int movingTicks;
    private int climbBoost;
    /** Altura máxima encontrada (um teto em cima), ou nulo. */
    @Nullable private Double ceiling;
    private Vec3 ceilingFoundAt = Vec3.ZERO;

    public WoolGolem(EntityType<? extends WoolGolem> type, Level level) {
        super(type, level);
        setNoGravity(true);
        if (!level.isClientSide) {
            setPart(PartSlot.HEAD_INDEX, new ItemStack(ModItems.STRAW_HAT.get()));
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 10.0)
                .add(Attributes.MOVEMENT_SPEED, 0.2)
                .add(Attributes.FLYING_SPEED, 0.2);
    }

    @Override
    protected int getBaseCarryCapacity() {
        return 16;
    }

    @Override
    public boolean hasLegsSlot() {
        return false;
    }

    @Override
    public int getCoreSlotCount() {
        return 1;
    }

    @Override
    public int getMaxBrainTier() {
        return 1;
    }

    @Override
    public boolean canRunGenerator() {
        return false;
    }

    @Override
    public float getRepairAmount(ItemStack stack) {
        return stack.is(ItemTags.WOOL) ? 5.0F : 0.0F;
    }

    @Override
    protected boolean isMovingForWind() {
        return getDeltaMovement().lengthSqr() > 1.0E-4;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_CARRIED_ENERGY, 0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new RechargeAndRepairGoal(this, 1.0));
        this.goalSelector.addGoal(2, new WoolGolemWorkGoal(this));
        this.goalSelector.addGoal(2, new WoolEnergyGoal(this));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    // ---------------------------------------------------------------- energia (RF)

    /** Quantos RF este Golem de Lã leva por viagem (aumentado por Baterias de Cobre ou Avançadas no coração). */
    public int getEnergyCapacity() {
        int cap = BASE_ENERGY_CAPACITY;
        ItemStack core = getPart(PartSlot.FIRST_CORE_INDEX);
        if (core.is(ModItems.COPPER_BATTERY.get())) {
            cap += BATTERY_ENERGY_BONUS;
        } else if (core.is(ModItems.ADVANCED_BATTERY.get())) {
            cap += ADVANCED_BATTERY_ENERGY_BONUS;
        }
        return cap;
    }

    public int getCarriedEnergy() {
        return this.entityData.get(DATA_CARRIED_ENERGY);
    }

    public void setCarriedEnergy(int energy) {
        this.entityData.set(DATA_CARRIED_ENERGY, Math.clamp(energy, 0, getEnergyCapacity()));
    }

    public boolean isCarryingEnergy() {
        return getCarriedEnergy() > 0;
    }

    /** Está em modo transporte aéreo de RF (tem coleta e entrega e não está numa rede de armazenamento)? */
    public boolean hasEnergyRoute() {
        return networkPos == null && hasRoute();
    }

    // ---------------------------------------------------------------- rede

    @Nullable
    public BlockPos getNetworkPos() {
        return networkPos;
    }

    /** Entra numa rede de armazenamento (a interface). Larga o serviço atual e limpa rota de RF. */
    public void setNetworkPos(@Nullable BlockPos pos) {
        StorageInterfaceBlockEntity old = getNetwork();
        if (old != null) old.finishJob(getUUID());
        this.networkPos = pos == null ? null : pos.immutable();
        if (pos != null) {
            setPickupPos(null);
            setDropoffPos(null);
        }
        if (phase != Phase.IDLE) setPhase(Phase.IDLE);
    }

    @Nullable
    public StorageInterfaceBlockEntity getNetwork() {
        if (networkPos == null || !level().isLoaded(networkPos)) return null;
        return level().getBlockEntity(networkPos) instanceof StorageInterfaceBlockEntity network ? network : null;
    }

    public Phase getPhase() {
        return phase;
    }

    public void setPhase(Phase phase) {
        this.phase = phase;
        if (phase == Phase.IDLE) {
            jobItem = ItemStack.EMPTY;
            jobConnector = null;
            jobInventory = null;
            jobSlot = -1;
            jobCraft = false;
            jobDelivery = null;
        }
    }

    public void setJob(Phase phase, ItemStack item, @Nullable BlockPos connector, @Nullable BlockPos inventory) {
        this.phase = phase;
        this.jobItem = item.copy();
        this.jobConnector = connector;
        this.jobInventory = inventory;
    }

    public void setJob(Phase phase, ItemStack item, @Nullable BlockPos connector, @Nullable BlockPos inventory,
                       int slot, boolean craft) {
        setJob(phase, item, connector, inventory, slot, craft, null);
    }

    public void setJob(Phase phase, ItemStack item, @Nullable BlockPos connector, @Nullable BlockPos inventory,
                       int slot, boolean craft, @Nullable BlockPos delivery) {
        setJob(phase, item, connector, inventory);
        this.jobSlot = slot;
        this.jobCraft = craft;
        this.jobDelivery = delivery;
    }

    @Nullable
    public BlockPos getJobDelivery() {
        return jobDelivery;
    }

    public int getJobSlot() {
        return jobSlot;
    }

    public boolean isJobCraft() {
        return jobCraft;
    }

    public ItemStack getJobItem() {
        return jobItem;
    }

    @Nullable
    public BlockPos getJobConnector() {
        return jobConnector;
    }

    @Nullable
    public BlockPos getJobInventory() {
        return jobInventory;
    }

    @Override
    protected Component statusMessage() {
        if (hasEnergyRoute() || isCarryingEnergy()) {
            return Component.translatable("golemmancy.message.wool_energy_status",
                    getCarriedEnergy(), getEnergyCapacity(),
                    describe(getPickupPos()), describe(getDropoffPos()));
        }
        return Component.translatable("golemmancy.message.wool_status",
                isCarrying() ? describe(getCarried()) : Component.translatable("golemmancy.message.nothing"),
                describe(networkPos),
                Component.translatable("golemmancy.wool_phase." + phase.name().toLowerCase()));
    }

    // ---------------------------------------------------------------- voo

    /**
     * Um passo de voo até {@code destination}: se o destino está longe, sobe até a altura de cruzeiro,
     * cruza em linha reta e desce no fim.
     * <ul>
     *   <li>Teto no caminho da subida (um telhado): cruza logo abaixo dele, e tenta subir de novo depois
     *       de andar alguns blocos.</li>
     *   <li>Parede no caminho do cruzeiro: sobe mais um pouco.</li>
     *   <li>Preso por muito tempo: desiste ({@link Flight#STUCK}).</li>
     * </ul>
     */
    public Flight flyTo(Vec3 destination, int cruiseY) {
        if (!destination.equals(flightTarget)) {
            flightTarget = destination;
            climbBoost = 0;
            stuckTicks = 0;
            stuckWindows = 0;
            ceiling = null;
        }
        Vec3 pos = position();
        double dx = destination.x - pos.x;
        double dz = destination.z - pos.z;
        double horizontal = Math.sqrt(dx * dx + dz * dz);
        if (horizontal < ARRIVE_DISTANCE && Math.abs(destination.y - pos.y) < ARRIVE_DISTANCE) {
            hover();
            return Flight.ARRIVED;
        }
        // Saiu de baixo do teto: tenta subir de novo.
        if (ceiling != null && pos.distanceToSqr(ceilingFoundAt) > CEILING_RETRY_DISTANCE * CEILING_RETRY_DISTANCE) ceiling = null;
        double travelY = Math.max(cruiseY, destination.y) + climbBoost;
        if (ceiling != null) travelY = Math.min(travelY, ceiling);
        boolean climbing = false;
        Vec3 waypoint;
        if (horizontal > 1.0) {
            climbing = pos.y < travelY - 0.3;
            waypoint = climbing ? new Vec3(pos.x, travelY, pos.z) : new Vec3(destination.x, travelY, destination.z);
        } else {
            waypoint = destination;
        }
        steer(waypoint);

        if (pos.distanceToSqr(lastPosition) < 0.0004) {
            movingTicks = 0;
            if (++stuckTicks >= STUCK_WINDOW) {
                stuckTicks = 0;
                if (climbing) {
                    // Não dá para subir aqui: cruza na altura atual.
                    ceiling = pos.y;
                    ceilingFoundAt = pos;
                } else if (horizontal > 1.0 && climbBoost < MAX_CLIMB) {
                    climbBoost += CLIMB_STEP;
                }
                if (++stuckWindows > MAX_STUCK_WINDOWS) return Flight.STUCK;
            }
        } else {
            stuckTicks = 0;
            // Andando bem por um tempo: esquece os bloqueios antigos.
            if (++movingTicks >= 40) {
                movingTicks = 0;
                stuckWindows = 0;
            }
        }
        lastPosition = pos;
        return Flight.MOVING;
    }

    /** Para no ar. */
    public void hover() {
        setDeltaMovement(getDeltaMovement().scale(0.5));
        if (getDeltaMovement().lengthSqr() < 1.0E-5) setDeltaMovement(Vec3.ZERO);
    }

    private void steer(Vec3 waypoint) {
        Vec3 delta = waypoint.subtract(position());
        double distance = delta.length();
        if (distance < 1.0E-4) {
            hover();
            return;
        }
        double speed = getAttributeValue(Attributes.FLYING_SPEED);
        Vec3 desired = delta.scale(Math.min(speed, distance) / distance);
        setDeltaMovement(getDeltaMovement().lerp(desired, 0.35));
        if (delta.horizontalDistanceSqr() > 0.01) {
            float yaw = (float) (Mth.atan2(delta.z, delta.x) * Mth.RAD_TO_DEG) - 90.0F;
            setYRot(Mth.rotLerp(0.3F, getYRot(), yaw));
            yBodyRot = getYRot();
        }
    }

    /**
     * Onde parar para mexer num bloco: em cima dele se estiver livre; senão ao lado; senão embaixo.
     */
    public Vec3 approachPoint(BlockPos block) {
        return approachPoint(block, null);
    }

    /** Igual, mas tenta primeiro pelo lado {@code preferred} (a frente de um conector, por exemplo). */
    public Vec3 approachPoint(BlockPos block, @Nullable Direction preferred) {
        Level level = level();
        if (preferred != null) {
            BlockPos pos = block.relative(preferred);
            if (level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
                return new Vec3(pos.getX() + 0.5, pos.getY() + 0.05, pos.getZ() + 0.5);
            }
        }
        for (Direction direction : APPROACH_ORDER) {
            BlockPos pos = block.relative(direction);
            if (level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
                return new Vec3(pos.getX() + 0.5, pos.getY() + 0.05, pos.getZ() + 0.5);
            }
        }
        return Vec3.atBottomCenterOf(block.above());
    }

    /**
     * O voo não usa a física comum: só anda com a velocidade que o próprio golem escolhe.
     * Parado, não calcula nada.
     */
    @Override
    public void travel(Vec3 travelVector) {
        if (isWoundDown()) {
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        Vec3 motion = getDeltaMovement();
        if (motion.lengthSqr() < 1.0E-6) return;
        move(MoverType.SELF, motion);
        setDeltaMovement(getDeltaMovement().scale(0.9));
    }

    // ---------------------------------------------------------------- não cai, não é atacado

    /** Só o jogador (e o /kill) fere o golem de lã. */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || source.getEntity() instanceof Player) {
            return super.hurt(source, amount);
        }
        return false;
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    // ---------------------------------------------------------------- sons de lã

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.WOOL_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WOOL_BREAK;
    }

    // ---------------------------------------------------------------- salvar

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (networkPos != null) tag.putLong("Network", networkPos.asLong());
        tag.putString("Phase", phase.name());
        if (!jobItem.isEmpty()) tag.put("JobItem", jobItem.save(registryAccess()));
        if (jobConnector != null) tag.putLong("JobConnector", jobConnector.asLong());
        if (jobInventory != null) tag.putLong("JobInventory", jobInventory.asLong());
        if (jobSlot >= 0) tag.putInt("JobSlot", jobSlot);
        if (jobCraft) tag.putBoolean("JobCraft", true);
        if (jobDelivery != null) tag.putLong("JobDelivery", jobDelivery.asLong());
        if (getCarriedEnergy() > 0) tag.putInt("CarriedEnergy", getCarriedEnergy());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        networkPos = tag.contains("Network") ? BlockPos.of(tag.getLong("Network")) : null;
        try {
            phase = Phase.valueOf(tag.getString("Phase"));
        } catch (IllegalArgumentException e) {
            phase = Phase.IDLE;
        }
        jobItem = tag.contains("JobItem") ? ItemStack.parseOptional(registryAccess(), tag.getCompound("JobItem")) : ItemStack.EMPTY;
        jobConnector = tag.contains("JobConnector") ? BlockPos.of(tag.getLong("JobConnector")) : null;
        jobInventory = tag.contains("JobInventory") ? BlockPos.of(tag.getLong("JobInventory")) : null;
        jobSlot = tag.contains("JobSlot") ? tag.getInt("JobSlot") : -1;
        jobCraft = tag.getBoolean("JobCraft");
        jobDelivery = tag.contains("JobDelivery") ? BlockPos.of(tag.getLong("JobDelivery")) : null;
        setCarriedEnergy(tag.getInt("CarriedEnergy"));
        setNoGravity(true);
    }
}
