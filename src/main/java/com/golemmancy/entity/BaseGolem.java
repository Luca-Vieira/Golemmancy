package com.golemmancy.entity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import com.golemmancy.Golemmancy;
import com.golemmancy.debug.GolemTickTimer;
import com.golemmancy.entity.ai.GolemNavigation;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.item.BatonMode;
import com.golemmancy.item.CommandBatonItem;
import com.golemmancy.item.ConfigCardItem;
import com.golemmancy.item.GolemPartItem;
import com.golemmancy.item.LoveForChildrenItem;
import com.golemmancy.item.RecallWandItem;
import com.golemmancy.logistics.DistributionMode;
import com.golemmancy.logistics.PointFilter;
import com.golemmancy.menu.GolemPartsMenu;
import com.golemmancy.program.GolemProgram;
import com.golemmancy.program.GolemProgramMenu;
import com.golemmancy.registry.ModDataComponents;
import com.golemmancy.registry.ModItems;
import com.golemmancy.research.ResearchSavedData;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongArrayTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Base de todos os golems do Golemmancy.
 * Guarda o que todo golem tem em comum: as peças encaixadas, a rota de transporte (coleta → entrega)
 * e o item que ele está carregando.
 *
 * <p><b>Peças:</b> cada material de golem diz quais encaixes tem (veja {@link PartSlot}). As peças são
 * sincronizadas com o cliente para aparecerem no modelo. O efeito delas (carga, armadura, cérebro) é
 * recalculado só quando uma peça muda, nunca a cada tick.
 */
public abstract class BaseGolem extends PathfinderMob {
    /** Item carregado. É sincronizado com o cliente para aparecer nos braços do golem. */
    private static final EntityDataAccessor<ItemStack> DATA_CARRIED =
            SynchedEntityData.defineId(BaseGolem.class, EntityDataSerializers.ITEM_STACK);

    /** Pontos de coleta e entrega. Sincronizados com o cliente para a Batuta destacar os blocos. */
    private static final EntityDataAccessor<Optional<BlockPos>> DATA_PICKUP =
            SynchedEntityData.defineId(BaseGolem.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);
    private static final EntityDataAccessor<Optional<BlockPos>> DATA_DROPOFF =
            SynchedEntityData.defineId(BaseGolem.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);

    /** O que aparece nas mãos quando a carga normal está vazia: a madeira do inventário de árvores. */
    private static final EntityDataAccessor<ItemStack> DATA_TREE_BAG_ICON =
            SynchedEntityData.defineId(BaseGolem.class, EntityDataSerializers.ITEM_STACK);

    /** Área de trabalho: centro e raio. Sincronizados para a Batuta contornar. */
    private static final EntityDataAccessor<Optional<BlockPos>> DATA_AREA_CENTER =
            SynchedEntityData.defineId(BaseGolem.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);
    private static final EntityDataAccessor<Integer> DATA_AREA_RADIUS =
            SynchedEntityData.defineId(BaseGolem.class, EntityDataSerializers.INT);

    /** Corda restante do golem (sincronizada só a cada 1% ou ao desligar/religar, para não pesar na rede). */
    private static final EntityDataAccessor<Integer> DATA_WIND =
            SynchedEntityData.defineId(BaseGolem.class, EntityDataSerializers.INT);
    /** Estação de carregamento atribuída pela Batuta (nulo = busca automaticamente a mais próxima). */
    private static final EntityDataAccessor<Optional<BlockPos>> DATA_CHARGER =
            SynchedEntityData.defineId(BaseGolem.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);
    /** Correndo na roda de um gerador (só para animar as pernas na tela). */
    private static final EntityDataAccessor<Boolean> DATA_RUNNING_WHEEL =
            SynchedEntityData.defineId(BaseGolem.class, EntityDataSerializers.BOOLEAN);
    /** Animação de trabalho dentro de uma estrutura (D104); só o desenho usa. */
    private static final EntityDataAccessor<Byte> DATA_WORK_ANIM =
            SynchedEntityData.defineId(BaseGolem.class, EntityDataSerializers.BYTE);
    /** Buff permanente recebido na Montadora (0 = nenhum, 1 = Vigoroso: +25% corda e +20% vida). */
    private static final EntityDataAccessor<Integer> DATA_BOOST_TIER =
            SynchedEntityData.defineId(BaseGolem.class, EntityDataSerializers.INT);
    /** Fluido carregado no tanque interno (sincronizado só quando muda; nunca derrama no chão). */
    private static final EntityDataAccessor<String> DATA_FLUID_ID =
            SynchedEntityData.defineId(BaseGolem.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<Integer> DATA_FLUID_AMOUNT =
            SynchedEntityData.defineId(BaseGolem.class, EntityDataSerializers.INT);
    /** Lista completa de pontos de coleta e entrega (texto compacto "x,y,z;..." para a Batuta destacar todos). */
    private static final EntityDataAccessor<String> DATA_PICKUPS_SYNC =
            SynchedEntityData.defineId(BaseGolem.class, EntityDataSerializers.STRING);
    private static final EntityDataAccessor<String> DATA_DROPOFFS_SYNC =
            SynchedEntityData.defineId(BaseGolem.class, EntityDataSerializers.STRING);
    /** Modo de distribuição entre vários pontos (§4.2). */
    private static final EntityDataAccessor<Integer> DATA_DISTRIBUTION =
            SynchedEntityData.defineId(BaseGolem.class, EntityDataSerializers.INT);
    /** Perfil de divisão por porcentagem (§4.2): 0=50/50, 1=70/30, 2=80/20, 3=60/25/15, 4=50/30/20. */
    private static final EntityDataAccessor<Integer> DATA_PERCENT_PROFILE =
            SynchedEntityData.defineId(BaseGolem.class, EntityDataSerializers.INT);

    public static final int[][] PERCENT_PROFILES = {
            {50, 50}, {70, 30}, {80, 20}, {60, 25, 15}, {50, 30, 20}
    };
    public static final String[] PERCENT_LABELS = {
            "50/50", "70/30", "80/20", "60/25/15", "50/30/20"
    };
    /** Bloco de caminho preferido do golem (ID do bloco; vazio = nenhum — §4.4). */
    private static final EntityDataAccessor<String> DATA_PATH_BLOCK =
            SynchedEntityData.defineId(BaseGolem.class, EntityDataSerializers.STRING);
    /** Pontos de caminho intermediários (Waypoints — §4.4, sincronizados para a Batuta desenhar a trilha). */
    private static final EntityDataAccessor<String> DATA_WAYPOINTS_SYNC =
            SynchedEntityData.defineId(BaseGolem.class, EntityDataSerializers.STRING);
    /** Armário de Peças da Programação Avançada (§4.7, sincronizado para destaque em magenta). */
    private static final EntityDataAccessor<Optional<BlockPos>> DATA_WARDROBE =
            SynchedEntityData.defineId(BaseGolem.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);
    /** Bloco de onde o golem nasceu (ID; vazio = visual padrão do material). O cliente usa para pintar o corpo. */
    private static final EntityDataAccessor<String> DATA_MATERIAL =
            SynchedEntityData.defineId(BaseGolem.class, EntityDataSerializers.STRING);

    /** Número máximo de pontos de caminho (Waypoints) por golem. */
    public static final int MAX_WAYPOINTS = 8;

    /** Corda padrão (5 minutos de movimento contínuo com chapéu de palha). */
    public static final int DEFAULT_MAX_WIND = 12000;
    /** Quanto cada clique à mão enche de corda (+25%). */
    public static final int MANUAL_WIND_AMOUNT = 3000;
    /** Abaixo desta porcentagem, o golem volta sozinho para a estação de carregamento. */
    public static final int LOW_WIND_PERCENT = 20;

    /** Peças encaixadas, uma entrada por posição de {@link PartSlot}. */
    @SuppressWarnings("unchecked")
    private static final EntityDataAccessor<ItemStack>[] DATA_PARTS = new EntityDataAccessor[PartSlot.TOTAL];
    static {
        for (int i = 0; i < PartSlot.TOTAL; i++) {
            DATA_PARTS[i] = SynchedEntityData.defineId(BaseGolem.class, EntityDataSerializers.ITEM_STACK);
        }
    }

    private static final ResourceLocation PART_ARMOR_ID = Golemmancy.id("part_armor");
    private static final ResourceLocation BOOST_HEALTH_ID = Golemmancy.id("boost_health");
    private static final ResourceLocation BOOST_SPEED_ID = Golemmancy.id("boost_speed");
    private static final ResourceLocation PATH_SPEED_ID = Golemmancy.id("path_speed");
    private static final ResourceLocation LEGS_SPEED_ID = Golemmancy.id("legs_speed");
    private static final ResourceLocation LEGS_STEP_ID = Golemmancy.id("legs_step");
    private static final ResourceLocation ENGINE_SPEED_ID = Golemmancy.id("engine_speed");

    /** Distância (em blocos) do centro do baú em que o golem já consegue mexer nele. */
    private static final double REACH = 2.0;

    private boolean ordersChanged;
    /** Estrutura em que este golem é o operador (nulo = não opera nenhuma). */
    @Nullable private BlockPos stationPos;

    // Efeito das peças, recalculado só quando uma peça muda.
    // (Começa "sujo": pode ser marcado antes mesmo deste construtor terminar.)
    private boolean partsDirty = true;
    private boolean hasBrain;
    private int brainTier = GolemPartItem.NOT_A_BRAIN;
    private int partCarryBonus;
    private int partWindBonus;
    private boolean hasVacuumCore;
    private boolean hasShieldCore;
    private boolean hasFrostNovaCore;
    private int internalTankBonusMb;
    private int efficiencyCores;
    private boolean hasCombustionEngine;
    private float windDrainRemainder;
    private boolean hasWheelLegs;
    private boolean hasPistonLegs;
    private boolean hasFloatLegs;
    private float weaponDamage;
    private double weaponRange;
    private int weaponCooldown = 20;
    private boolean rangedWeapon;
    private boolean flamethrowerWeapon;
    private long frostNovaReadyAt;
    private boolean onPreferredPath;
    @Nullable private Block cachedPathBlock;
    private String cachedPathBlockId = "";

    // Corda (energia dos golems): mantida em campo no servidor para não sincronizar a cada tick.
    private int wind = DEFAULT_MAX_WIND;
    private int lastSyncedWind = DEFAULT_MAX_WIND;
    /** Até qual tick este golem está recebendo corda de um Carregador de Campo (evita fugir no meio da recarga). */
    private long fieldChargedUntil;
    /** Até qual tick este golem está sob comando direto de um jogador na Cadeira de Controle (§3.8). */
    private long remoteControlledUntil;
    /** Programação avançada (§4.7 — exige Cérebro Avançado nível 2). */
    private GolemProgram program = new GolemProgram();
    private long programWorkUntil;
    private boolean programWorkPendingAdvance;
    /** Fluido carregado no tanque interno (servidor). */
    private FluidStack carriedFluid = FluidStack.EMPTY;

    protected BaseGolem(EntityType<? extends BaseGolem> type, Level level) {
        super(type, level);
        int base = getBaseMaxWind();
        this.wind = base;
        this.lastSyncedWind = base;
        if (!level.isClientSide && base != DEFAULT_MAX_WIND) {
            this.entityData.set(DATA_WIND, base);
        }
    }

    // ---------------------------------------------------------------- o que cada material define

    /** Quantos itens o golem leva por viagem, sem contar as peças. */
    protected abstract int getBaseCarryCapacity();

    /** O golem tem encaixe de pernas? */
    public abstract boolean hasLegsSlot();

    /** Quantos encaixes de coração o golem tem (1 a {@link PartSlot#MAX_CORES}). */
    public abstract int getCoreSlotCount();

    /** Nível mais alto de cérebro que o corpo aguenta. */
    public abstract int getMaxBrainTier();

    /** Quantos itens o golem leva por viagem (corpo + peças + pesquisa do ramo Logística). */
    public int getCarryCapacity() {
        refreshPartsIfNeeded();
        int bonus = level() == null ? 0 : ResearchSavedData.getBonuses(level()).carryBonus();
        return com.golemmancy.dev.DevValues.getInt(devKey(0, "carry"), getBaseCarryCapacity()) + partCarryBonus + bonus;
    }

    /** Chaves deste tipo de golem na interface de desenvolvedor (montadas uma vez). */
    private final String[] devKeys = new String[3];

    private String devKey(int index, String stat) {
        // Durante o construtor da classe-mãe o vetor ainda não existe.
        if (devKeys == null) return com.golemmancy.dev.DevValues.golemKey(getType(), stat);
        String k = devKeys[index];
        if (k == null) devKeys[index] = k = com.golemmancy.dev.DevValues.golemKey(getType(), stat);
        return k;
    }

    /** Padrões do código, para a lista da interface de desenvolvedor. */
    public int getDefaultCarryForDev() {
        return getBaseCarryCapacity();
    }

    public int getDefaultMaxWindForDev() {
        return getBaseMaxWind();
    }

    /** Rotação por tick na roda, já com o ajuste da interface de desenvolvedor. */
    public int getEffectiveGeneratorOutput() {
        return com.golemmancy.dev.DevValues.getInt(devKey(2, "generator_output"), getGeneratorOutput());
    }

    /** Corda máxima do corpo, sem contar baterias. */
    protected int getBaseMaxWind() {
        return DEFAULT_MAX_WIND;
    }

    /** Corda máxima total (corpo + baterias no coração + buff da Montadora). */
    public int getMaxWind() {
        refreshPartsIfNeeded();
        int base = com.golemmancy.dev.DevValues.getInt(devKey(1, "max_wind"), getBaseMaxWind()) + partWindBonus;
        int tier = getBoostTier();
        if (tier >= 2) return base * 3 / 2;
        if (tier >= 1) return base * 5 / 4;
        return base;
    }

    /** Nível de buff recebido na Montadora (0 = padrão, 1 = Vigoroso, 2 = Supervigoroso com Suco). */
    public int getBoostTier() {
        return this.entityData.get(DATA_BOOST_TIER);
    }

    /** Aplica o buff permanente da Montadora (1 = Vigoroso; 2 = Supervigoroso com Suco). */
    public void setBoostTier(int tier) {
        int clamped = Math.max(0, tier);
        this.entityData.set(DATA_BOOST_TIER, clamped);
        if (!level().isClientSide) {
            applyBoostAttributes(clamped);
            setWind(Math.min(wind, getMaxWind()));
        }
    }

    private void applyBoostAttributes(int tier) {
        AttributeInstance health = getAttribute(Attributes.MAX_HEALTH);
        if (health != null) {
            health.removeModifier(BOOST_HEALTH_ID);
            if (tier >= 2) {
                health.addTransientModifier(new AttributeModifier(BOOST_HEALTH_ID, 0.40,
                        AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            } else if (tier >= 1) {
                health.addTransientModifier(new AttributeModifier(BOOST_HEALTH_ID, 0.20,
                        AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            }
            if (getHealth() > getMaxHealth()) setHealth(getMaxHealth());
        }
        AttributeInstance moveSpeed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (moveSpeed != null) {
            moveSpeed.removeModifier(BOOST_SPEED_ID);
            if (tier >= 2) {
                moveSpeed.addTransientModifier(new AttributeModifier(BOOST_SPEED_ID, 0.15,
                        AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            }
        }
    }

    /** Este golem pode correr dentro da roda do Gerador? (Golems que voam respondem não.) */
    public boolean canRunGenerator() {
        return true;
    }

    /** Rotação gerada por tick quando corre na roda do Gerador (golems leves/rápidos rendem mais). */
    public int getGeneratorOutput() {
        return 12;
    }

    /** Quanto de vida este item recupera ao consertar este golem (0 = item não serve para este material). */
    /** Quanto este item conserta o golem: {@code data_maps/entity_type/golem_repair.json}. */
    public float getRepairAmount(ItemStack stack) {
        return com.golemmancy.registry.ModDataMaps.repairAmount(getType(), stack);
    }

    /** Multiplicador base de velocidade em estruturas do material (dados: {@code golem_speed}; ex.: Argila = 1,25×). */
    protected float getBaseStationSpeedMultiplier() {
        return com.golemmancy.registry.ModDataMaps.golemSpeed(getType()).station();
    }

    /** Multiplicador efetivo de velocidade em estruturas (material + Núcleos de Eficiência no coração). */
    public final float getStationSpeedMultiplier() {
        return getBaseStationSpeedMultiplier() * getEfficiencySpeedBonus();
    }

    /** Multiplicador base de velocidade em bombas e estruturas de líquidos (ex.: Cobre = 1,25×). */
    protected float getBaseFluidStationSpeedMultiplier() {
        return com.golemmancy.registry.ModDataMaps.golemSpeed(getType()).fluidStation();
    }

    /** Multiplicador efetivo de velocidade em estações de líquidos. */
    public final float getFluidStationSpeedMultiplier() {
        return getBaseFluidStationSpeedMultiplier() * getEfficiencySpeedBonus();
    }

    /** Multiplicador base de velocidade em Mineradoras (ex.: Pedra = 1,3×; Ferro = 1,25×). */
    protected float getBaseMinerSpeedMultiplier() {
        return com.golemmancy.registry.ModDataMaps.golemSpeed(getType()).miner();
    }

    /** Multiplicador efetivo de velocidade em Mineradoras. */
    public final float getMinerSpeedMultiplier() {
        return getBaseMinerSpeedMultiplier() * getEfficiencySpeedBonus();
    }

    /** Bônus de velocidade de trabalho dos Núcleos de Eficiência (+20% por núcleo). */
    public float getEfficiencySpeedBonus() {
        refreshPartsIfNeeded();
        return 1.0F + 0.20F * efficiencyCores;
    }

    public int getEfficiencyCoreCount() {
        refreshPartsIfNeeded();
        return efficiencyCores;
    }

    public boolean hasCombustionEngine() {
        refreshPartsIfNeeded();
        return hasCombustionEngine;
    }

    public boolean hasInternalTank() {
        refreshPartsIfNeeded();
        return internalTankBonusMb > 0;
    }

    /** Multiplicador de dano em combate (dados: {@code golem_speed}; ex.: Ferro = 1,25×). */
    public float getCombatDamageMultiplier() {
        return com.golemmancy.registry.ModDataMaps.golemSpeed(getType()).combat();
    }

    /** Equipado com arma de combate nos braços (Espada, Lança, Besta ou Lança-Chamas). */
    public boolean isFighter() {
        refreshPartsIfNeeded();
        return weaponDamage > 0.0F;
    }

    public float getWeaponDamage() {
        refreshPartsIfNeeded();
        return weaponDamage;
    }

    public float getEffectiveAttackDamage() {
        float dmg = getWeaponDamage() * getCombatDamageMultiplier();
        if (getBoostTier() >= 2) dmg *= 1.15F;
        if (level() != null) dmg *= (1.0F + ResearchSavedData.getBonuses(level()).combatDamageBonus());
        return dmg;
    }

    public double getWeaponRange() {
        refreshPartsIfNeeded();
        return weaponRange;
    }

    public int getWeaponCooldownTicks() {
        refreshPartsIfNeeded();
        return weaponCooldown;
    }

    public boolean isRangedWeapon() {
        refreshPartsIfNeeded();
        return rangedWeapon;
    }

    public boolean isFlamethrower() {
        refreshPartsIfNeeded();
        return flamethrowerWeapon;
    }

    public boolean hasShieldCore() {
        refreshPartsIfNeeded();
        return hasShieldCore;
    }

    public boolean hasFrostNovaCore() {
        refreshPartsIfNeeded();
        return hasFrostNovaCore;
    }

    public boolean hasWheelLegs() {
        refreshPartsIfNeeded();
        return hasWheelLegs;
    }

    public boolean hasPistonLegs() {
        refreshPartsIfNeeded();
        return hasPistonLegs;
    }

    public boolean hasFloatLegs() {
        refreshPartsIfNeeded();
        return hasFloatLegs;
    }

    /** Boia (§3.5): mantém o golem flutuando na superfície da água sem afundar. */
    @Override
    public boolean canStandOnFluid(net.minecraft.world.level.material.FluidState fluidState) {
        return hasFloatLegs() && fluidState.is(net.minecraft.tags.FluidTags.WATER);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (hasShieldCore() && !source.is(DamageTypeTags.BYPASSES_ARMOR)) {
            amount *= 0.75F;
        }
        boolean hit = super.hurt(source, amount);
        if (hit && !level().isClientSide && isAlive() && hasFrostNovaCore()) {
            boolean thermal = source.is(DamageTypeTags.IS_FIRE) || isOnFire() || isInLava();
            boolean lowHp = getHealth() <= getMaxHealth() * 0.35F;
            if ((thermal || lowHp) && level().getGameTime() >= frostNovaReadyAt) {
                triggerFrostNova();
            }
        }
        return hit;
    }

    /** Explosão de Gelo (§3.5): apaga fogo, solidifica lava próxima e congela inimigos ao redor. */
    public void triggerFrostNova() {
        frostNovaReadyAt = level().getGameTime() + 300L;
        clearFire();
        BlockPos center = blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-2, -1, -2), center.offset(2, 1, 2))) {
            FluidState fluid = level().getFluidState(pos);
            if (fluid.is(Fluids.LAVA)) {
                level().setBlockAndUpdate(pos, Blocks.OBSIDIAN.defaultBlockState());
            } else if (fluid.is(Fluids.FLOWING_LAVA)) {
                level().setBlockAndUpdate(pos, Blocks.COBBLESTONE.defaultBlockState());
            } else if (level().getBlockState(pos).is(Blocks.FIRE) || level().getBlockState(pos).is(Blocks.SOUL_FIRE)) {
                level().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
        }
        AABB box = getBoundingBox().inflate(4.0);
        for (LivingEntity enemy : level().getEntitiesOfClass(LivingEntity.class, box,
                e -> e.isAlive() && (e instanceof MotherGolem || e instanceof FleshBlob || e instanceof Monster))) {
            enemy.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
            enemy.hurt(damageSources().mobAttack(this), 4.0F);
        }
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.SNOWFLAKE, getX(), getY() + 0.8, getZ(), 24, 1.5, 0.5, 1.5, 0.05);
        }
        playSound(SoundEvents.GLASS_BREAK, 0.8F, 1.4F);
    }

    /** Nível da picareta equipada nos braços (0 = nenhuma, 1 = pedra, 2 = ferro, 3 = diamante). */
    public int getPickaxeTier() {
        ItemStack arms = getPart(PartSlot.ARMS_INDEX);
        if (arms.is(ModItems.DIAMOND_PICKAXE_PART.get())) return 3;
        if (arms.is(ModItems.IRON_PICKAXE_PART.get())) return 2;
        if (arms.is(ModItems.STONE_PICKAXE_PART.get())) return 1;
        return 0;
    }

    /** Capacidade base de fluido do material (4.000 mB padrão; Cobre = 8.000 mB). */
    protected int getBaseFluidCapacity() {
        return 4000;
    }

    /** Capacidade total do tanque interno de líquidos em mB (material + Tanques Internos no coração). */
    public final int getFluidCapacity() {
        refreshPartsIfNeeded();
        return getBaseFluidCapacity() + internalTankBonusMb;
    }

    public boolean isFluidCarrier() {
        return getPart(PartSlot.ARMS_INDEX).is(ModItems.FLUID_TANK_PART.get());
    }

    public boolean isCarryingFluid() {
        return !getCarriedFluid().isEmpty();
    }

    public FluidStack getCarriedFluid() {
        if (!level().isClientSide) return carriedFluid;
        int amount = this.entityData.get(DATA_FLUID_AMOUNT);
        if (amount <= 0) return FluidStack.EMPTY;
        String id = this.entityData.get(DATA_FLUID_ID);
        if (id.isEmpty()) return FluidStack.EMPTY;
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null) return FluidStack.EMPTY;
        var fluid = BuiltInRegistries.FLUID.getOptional(rl).orElse(null);
        return fluid == null ? FluidStack.EMPTY : new FluidStack(fluid, amount);
    }

    public void setCarriedFluid(FluidStack stack) {
        if (stack.isEmpty() || stack.getAmount() <= 0) {
            this.carriedFluid = FluidStack.EMPTY;
            if (!level().isClientSide) {
                this.entityData.set(DATA_FLUID_ID, "");
                this.entityData.set(DATA_FLUID_AMOUNT, 0);
            }
            return;
        }
        int clamped = Math.min(stack.getAmount(), getFluidCapacity());
        this.carriedFluid = stack.copyWithAmount(clamped);
        if (!level().isClientSide) {
            ResourceLocation key = BuiltInRegistries.FLUID.getKey(this.carriedFluid.getFluid());
            this.entityData.set(DATA_FLUID_ID, key.toString());
            this.entityData.set(DATA_FLUID_AMOUNT, clamped);
        }
    }

    // ---------------------------------------------------------------- corda e conserto

    public int getWind() {
        return level().isClientSide ? this.entityData.get(DATA_WIND) : wind;
    }

    public int getWindPercent() {
        int max = getMaxWind();
        if (max <= 0) return 0;
        return Math.clamp((int) Math.round(getWind() * 100.0 / max), 0, 100);
    }

    /** Sem corda: o golem desliga parado onde estiver até alguém dar corda (D110). */
    public boolean isWoundDown() {
        return getWind() <= 0;
    }

    /** Corda baixa: hora de procurar uma estação de carregamento. */
    public boolean needsRecharge() {
        return getWind() <= getMaxWind() * com.golemmancy.dev.DevValues.getInt("wind.low_percent", LOW_WIND_PERCENT) / 100;
    }

    /** Ferido o bastante para ir se consertar na estação de carregamento (D101). */
    public boolean needsRepair() {
        return getHealth() <= getMaxHealth() * 0.75F;
    }

    /** Falta qualquer ponto de vida? */
    public boolean isDamaged() {
        return getHealth() < getMaxHealth();
    }

    public void setWind(int amount) {
        int max = getMaxWind();
        int clamped = Math.clamp(amount, 0, max);
        boolean crossedZero = (this.wind <= 0) != (clamped <= 0);
        this.wind = clamped;
        if (!level().isClientSide) {
            int step = Math.max(1, max / 100);
            if (crossedZero || clamped == 0 || clamped == max || Math.abs(clamped - lastSyncedWind) >= step) {
                lastSyncedWind = clamped;
                this.entityData.set(DATA_WIND, clamped);
            }
            if (clamped <= 0) {
                getNavigation().stop();
                setRunningWheel(false);
            }
        }
    }

    /** Dá corda até o limite; devolve quanto realmente adicionou. */
    public int addWind(int amount) {
        if (amount <= 0) return 0;
        int before = getWind();
        setWind(before + amount);
        return getWind() - before;
    }

    /** Gasta corda (só no servidor), aplicando economia do Núcleo de Eficiência (−40% / −60%). */
    public void drainWind(int amount) {
        if (amount <= 0 || level().isClientSide || wind <= 0) return;
        refreshPartsIfNeeded();
        int effective = amount;
        if (efficiencyCores > 0) {
            float factor = efficiencyCores >= 2 ? 0.40F : 0.60F;
            float scaled = amount * factor + windDrainRemainder;
            effective = (int) scaled;
            windDrainRemainder = scaled - effective;
            if (effective <= 0) return;
        }
        setWind(wind - effective);
    }

    /** Gasto por tick andando/voando: cresce com o nível do cérebro. */
    protected int getMovementWindDrain() {
        int tier = getBrainTier();
        if (tier >= 2) return 4;
        if (tier == 1) return 3;
        return 2;
    }

    /** Está se movendo neste tick (para gastar corda)? Golems parados descansando não gastam nada. */
    protected boolean isMovingForWind() {
        return !isResting() && (!getNavigation().isDone() || getDeltaMovement().horizontalDistanceSqr() > 1.0E-4);
    }

    public boolean isRunningWheel() {
        return this.entityData.get(DATA_RUNNING_WHEEL);
    }

    public void setRunningWheel(boolean running) {
        if (this.entityData.get(DATA_RUNNING_WHEEL) != running) {
            this.entityData.set(DATA_RUNNING_WHEEL, running);
        }
    }

    public GolemWorkAnimation getWorkAnimation() {
        return GolemWorkAnimation.byOrdinal(this.entityData.get(DATA_WORK_ANIM));
    }

    /** Troca a animação de trabalho; só manda para os jogadores quando muda. */
    public void setWorkAnimation(GolemWorkAnimation anim) {
        byte value = (byte) anim.ordinal();
        if (this.entityData.get(DATA_WORK_ANIM) != value) this.entityData.set(DATA_WORK_ANIM, value);
    }

    // ---------------------------------------------------------------- dentro de estruturas

    /** Ticks do pulo para dentro ou para fora de uma estrutura (roda do Gerador, vaga do Carregador). */
    private static final int HOP_TICKS = 10;
    /** Sem ninguém segurando o golem lá dentro por este tempo, ele sai sozinho (objetivo trocou, estrutura sumiu). */
    private static final int DOCK_HOLD_TICKS = 40;
    @Nullable private BlockPos dockInside;
    @Nullable private BlockPos dockExit;
    @Nullable private Vec3 hopFrom;
    @Nullable private Vec3 hopTo;
    private int hopTick;
    private boolean hopOut;
    private int dockHold;

    /** Cabe numa vaga de 1 bloco de largura e 2 de altura? (A Golem Mãe e outros grandes ficam do lado de fora.) */
    public boolean fitsInDock() {
        return getBbWidth() <= 1.0F && getBbHeight() <= 2.0F;
    }

    /** A vaga e o bloco de cima estão livres? (Um bloco colocado no vão faria o golem sufocar.) */
    public boolean canDockAt(BlockPos inside) {
        return fitsInDock()
                && level().getBlockState(inside).getCollisionShape(level(), inside).isEmpty()
                && level().getBlockState(inside.above()).getCollisionShape(level(), inside.above()).isEmpty();
    }

    /** Está dentro de uma estrutura (ou pulando para dentro/fora)? */
    public boolean isInDock() {
        return dockInside != null;
    }

    /** Já terminou o pulo e está parado lá dentro? */
    public boolean isDocked() {
        return dockInside != null && hopFrom == null;
    }

    /** Pula para {@code inside} (o golem fica lá até {@link #undock()}); {@code exit} é onde ele sai. */
    public void dockAt(BlockPos inside, BlockPos exit) {
        if (level().isClientSide || inside.equals(dockInside)) return;
        dockInside = inside.immutable();
        dockExit = exit.immutable();
        dockHold = DOCK_HOLD_TICKS;
        startHop(Vec3.atBottomCenterOf(inside), false);
    }

    /** Quem usa a vaga chama a cada tick; sem isso o golem sai sozinho. */
    public void holdDock() {
        dockHold = DOCK_HOLD_TICKS;
    }

    /** Pula de volta para fora. */
    public void undock() {
        if (level().isClientSide || dockInside == null || hopOut) return;
        startHop(Vec3.atBottomCenterOf(dockExit != null ? dockExit : blockPosition()), true);
    }

    private void startHop(Vec3 to, boolean out) {
        getNavigation().stop();
        hopFrom = position();
        hopTo = to;
        hopTick = 0;
        hopOut = out;
        noPhysics = true;
    }

    /** Anda o pulo (arco por cima do controlador) e mantém o golem parado na vaga. Barato: só roda com vaga em uso. */
    private void tickDock() {
        if (hopFrom != null && hopTo != null) {
            hopTick++;
            float t = Math.min(1.0F, hopTick / (float) HOP_TICKS);
            // Alto o bastante para passar por cima do controlador (1 bloco acima do ponto mais alto).
            double arc = Math.sin(Math.PI * t) * (Math.abs(hopTo.y - hopFrom.y) / 2.0 + 1.15);
            Vec3 p = hopFrom.lerp(hopTo, t).add(0, arc, 0);
            setPos(p.x, p.y, p.z);
            setDeltaMovement(Vec3.ZERO);
            Vec3 d = hopTo.subtract(hopFrom);
            if (d.horizontalDistanceSqr() > 1.0E-4) {
                float yaw = (float) (Math.atan2(d.z, d.x) * (180.0 / Math.PI)) - 90.0F;
                setYRot(yaw);
                setYBodyRot(yaw);
                setYHeadRot(yaw);
            }
            if (t >= 1.0F) {
                hopFrom = null;
                hopTo = null;
                noPhysics = false;
                if (hopOut) {
                    dockInside = null;
                    dockExit = null;
                    hopOut = false;
                }
            }
            return;
        }
        if (dockInside == null) return;
        getNavigation().stop();
        Vec3 c = Vec3.atBottomCenterOf(dockInside);
        if (position().distanceToSqr(c) > 0.09) setPos(c.x, Math.max(c.y, getY()), c.z);
        if (--dockHold <= 0) undock();
    }

    @Nullable
    public BlockPos getChargerPos() {
        return this.entityData.get(DATA_CHARGER).orElse(null);
    }

    public void setChargerPos(@Nullable BlockPos pos) {
        this.entityData.set(DATA_CHARGER, Optional.ofNullable(pos == null ? null : pos.immutable()));
        this.ordersChanged = true;
    }

    /** Marca que um Carregador de Campo está dando corda agora (assim o colega espera terminar). */
    public void markFieldCharged() {
        this.fieldChargedUntil = level().getGameTime() + 40L;
    }

    public boolean isBeingFieldCharged() {
        return level().getGameTime() < fieldChargedUntil;
    }

    /** Mantém o golem sob controle remoto da Cadeira de Controle pelos próximos {@code ticks} ticks (§3.8). */
    public void markRemoteControlled(int ticks) {
        this.remoteControlledUntil = level().getGameTime() + Math.max(1, ticks);
    }

    public boolean isRemoteControlled() {
        return level().getGameTime() < remoteControlledUntil;
    }

    // ---------------------------------------------------------------- peças

    /** Esta posição da lista de peças existe neste golem? */
    public boolean isSlotAvailable(int index) {
        return switch (PartSlot.ofIndex(index)) {
            case HEAD, ARMS -> true;
            case LEGS -> hasLegsSlot();
            case CORE -> index - PartSlot.FIRST_CORE_INDEX < getCoreSlotCount();
        };
    }

    /** A peça pode ir nesta posição? (Encaixe certo, existe neste golem, e o cérebro não é forte demais para o corpo.) */
    public boolean canEquip(int index, ItemStack stack) {
        if (index < 0 || index >= PartSlot.TOTAL || !isSlotAvailable(index)) return false;
        if (!(stack.getItem() instanceof GolemPartItem part)) return false;
        if (part.getSlot() != PartSlot.ofIndex(index)) return false;
        if (!canUsePart(stack)) return false;
        return !part.isBrain() || part.getStats().brainTier() <= getMaxBrainTier();
    }

    /**
     * Este golem sabe usar a peça? Cada tipo de golem tem a etiqueta {@code golemmancy:cannot_use/<golem>}
     * com as peças que não servem para ele (ex.: o Machado fora do golem de madeira). Peça nova vale para
     * todos até alguém pôr na etiqueta (dá para mudar por pacote de dados ou KubeJS). (D115)
     */
    public boolean canUsePart(ItemStack stack) {
        return stack.isEmpty() || !stack.is(cannotUseTag(getType()));
    }

    private static final java.util.Map<EntityType<?>, TagKey<Item>> CANNOT_USE_TAGS = new java.util.concurrent.ConcurrentHashMap<>();

    /** A etiqueta das peças que o golem deste tipo não usa ({@code golemmancy:cannot_use/<nome do golem>}). */
    public static TagKey<Item> cannotUseTag(EntityType<?> type) {
        return CANNOT_USE_TAGS.computeIfAbsent(type, t -> TagKey.create(Registries.ITEM,
                Golemmancy.id("cannot_use/" + EntityType.getKey(t).getPath())));
    }

    public ItemStack getPart(int index) {
        return this.entityData.get(DATA_PARTS[index]);
    }

    public ItemStack getPart(PartSlot slot) {
        return getPart(switch (slot) {
            case HEAD -> PartSlot.HEAD_INDEX;
            case ARMS -> PartSlot.ARMS_INDEX;
            case LEGS -> PartSlot.LEGS_INDEX;
            case CORE -> PartSlot.FIRST_CORE_INDEX;
        });
    }

    /** Troca a peça (guarda uma cópia de 1 item). */
    public void setPart(int index, ItemStack stack) {
        this.entityData.set(DATA_PARTS[index], stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1));
        if (!stack.isEmpty() && level() instanceof ServerLevel serverLevel) {
            com.golemmancy.progress.ProgressSavedData.trigger(serverLevel,
                    "part:" + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath());
        }
    }

    /** Sem cérebro o golem fica inerte: não pensa, não anda, não obedece. */
    public boolean hasBrain() {
        refreshPartsIfNeeded();
        return hasBrain;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        // Cuidado: isto pode rodar antes do construtor desta classe terminar. Só marca, não calcula.
        if (key == DATA_AREA_CENTER || key == DATA_AREA_RADIUS) workAreaDirty = true;
        for (EntityDataAccessor<ItemStack> part : DATA_PARTS) {
            if (part == key) {
                partsDirty = true;
                return;
            }
        }
    }

    private void refreshPartsIfNeeded() {
        if (!partsDirty) return;
        partsDirty = false;

        int carry = 0;
        int armor = 0;
        int windBonus = 0;
        boolean brain = false;
        boolean vacuum = false;
        boolean shield = false;
        boolean frostNova = false;
        int tankBonus = 0;
        int effCores = 0;
        boolean combustion = false;
        boolean wheels = false;
        boolean pistons = false;
        boolean floats = false;
        float dmg = 0.0F;
        double range = 2.2;
        int cd = 20;
        boolean ranged = false;
        boolean flame = false;
        int tier = GolemPartItem.NOT_A_BRAIN;
        for (int i = 0; i < PartSlot.TOTAL; i++) {
            ItemStack partStack = getPart(i);
            if (!(partStack.getItem() instanceof GolemPartItem part)) continue;
            // Inventário interno das peças de trabalho (D99): espaço a mais para o que elas produzem.
            carry += part.getStats().carryBonus() + part.getStats().inventory();
            armor += part.getStats().armor();
            windBonus += part.getStats().windBonus();
            if (partStack.is(ModItems.VACUUM_CORE.get())) vacuum = true;
            if (partStack.is(ModItems.GOLEM_SHIELD.get())) shield = true;
            if (partStack.is(ModItems.FROST_NOVA_CORE.get())) frostNova = true;
            if (partStack.is(ModItems.INTERNAL_TANK.get())) tankBonus += 4000;
            if (partStack.is(ModItems.EFFICIENCY_CORE.get())) effCores++;
            if (partStack.is(ModItems.COMBUSTION_ENGINE.get())) combustion = true;
            if (i == PartSlot.LEGS_INDEX) {
                if (partStack.is(ModItems.WHEEL_LEGS.get())) wheels = true;
                else if (partStack.is(ModItems.PISTON_LEGS.get())) pistons = true;
                else if (partStack.is(ModItems.FLOAT_LEGS.get())) floats = true;
            }
            if (i == PartSlot.ARMS_INDEX) {
                if (partStack.is(ModItems.GOLEM_SWORD.get())) {
                    dmg = 6.0F;
                    range = 2.4;
                    cd = 18;
                } else if (partStack.is(ModItems.GOLEM_SPEAR.get())) {
                    dmg = 5.0F;
                    range = 3.8;
                    cd = 20;
                } else if (partStack.is(ModItems.GOLEM_CROSSBOW.get())) {
                    dmg = 5.0F;
                    range = 10.0;
                    cd = 26;
                    ranged = true;
                } else if (partStack.is(ModItems.GOLEM_FLAMETHROWER.get())) {
                    dmg = 7.0F;
                    range = 4.5;
                    cd = 22;
                    flame = true;
                }
            }
            if (i == PartSlot.HEAD_INDEX && part.isBrain()) {
                brain = true;
                tier = part.getStats().brainTier();
            }
        }
        this.partCarryBonus = carry;
        this.partWindBonus = windBonus;
        this.hasBrain = brain;
        this.brainTier = tier;
        this.hasVacuumCore = vacuum;
        this.hasShieldCore = shield;
        this.hasFrostNovaCore = frostNova;
        this.internalTankBonusMb = tankBonus;
        this.efficiencyCores = effCores;
        this.hasCombustionEngine = combustion;
        this.hasWheelLegs = wheels;
        this.hasPistonLegs = pistons;
        this.hasFloatLegs = floats;
        this.weaponDamage = dmg;
        this.weaponRange = range;
        this.weaponCooldown = cd;
        this.rangedWeapon = ranged;
        this.flamethrowerWeapon = flame;

        if (!level().isClientSide) {
            AttributeInstance armorAttribute = getAttribute(Attributes.ARMOR);
            if (armorAttribute != null) {
                armorAttribute.removeModifier(PART_ARMOR_ID);
                if (armor > 0) {
                    armorAttribute.addTransientModifier(
                            new AttributeModifier(PART_ARMOR_ID, armor, AttributeModifier.Operation.ADD_VALUE));
                }
            }
            AttributeInstance moveSpeed = getAttribute(Attributes.MOVEMENT_SPEED);
            if (moveSpeed != null) {
                moveSpeed.removeModifier(LEGS_SPEED_ID);
                if (wheels) {
                    moveSpeed.addTransientModifier(new AttributeModifier(LEGS_SPEED_ID, 0.40,
                            AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
                } else if (pistons) {
                    moveSpeed.addTransientModifier(new AttributeModifier(LEGS_SPEED_ID, 0.10,
                            AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
                }
                moveSpeed.removeModifier(ENGINE_SPEED_ID);
                if (combustion) {
                    moveSpeed.addTransientModifier(new AttributeModifier(ENGINE_SPEED_ID, 0.15,
                            AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
                }
            }
            AttributeInstance stepHeight = getAttribute(Attributes.STEP_HEIGHT);
            if (stepHeight != null) {
                stepHeight.removeModifier(LEGS_STEP_ID);
                if (pistons) {
                    stepHeight.addTransientModifier(new AttributeModifier(LEGS_STEP_ID, 1.5,
                            AttributeModifier.Operation.ADD_VALUE));
                }
            }
            if (!brain) getNavigation().stop();
        }
    }

    /** Nível do cérebro encaixado (0 = chapéu de palha), ou {@link GolemPartItem#NOT_A_BRAIN}. */
    public int getBrainTier() {
        refreshPartsIfNeeded();
        return brainTier;
    }

    /** Sem cérebro ou sem corda, o jogo nem chama a IA do golem (barato e desliga parado onde estiver). */
    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || !hasBrain() || isWoundDown();
    }

    // ---------------------------------------------------------------- carga

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_CARRIED, ItemStack.EMPTY);
        builder.define(DATA_PICKUP, Optional.empty());
        builder.define(DATA_DROPOFF, Optional.empty());
        builder.define(DATA_TREE_BAG_ICON, ItemStack.EMPTY);
        builder.define(DATA_AREA_CENTER, Optional.empty());
        builder.define(DATA_AREA_RADIUS, 0);
        builder.define(DATA_WIND, DEFAULT_MAX_WIND);
        builder.define(DATA_CHARGER, Optional.empty());
        builder.define(DATA_RUNNING_WHEEL, false);
        builder.define(DATA_WORK_ANIM, (byte) 0);
        builder.define(DATA_BOOST_TIER, 0);
        builder.define(DATA_FLUID_ID, "");
        builder.define(DATA_FLUID_AMOUNT, 0);
        builder.define(DATA_PICKUPS_SYNC, "");
        builder.define(DATA_DROPOFFS_SYNC, "");
        builder.define(DATA_DISTRIBUTION, DistributionMode.ROUND_ROBIN.ordinal());
        builder.define(DATA_PERCENT_PROFILE, 1); // padrão 70/30 ao escolher Porcentagem
        builder.define(DATA_PATH_BLOCK, "");
        builder.define(DATA_WAYPOINTS_SYNC, "");
        builder.define(DATA_WARDROBE, Optional.empty());
        builder.define(DATA_MATERIAL, "");
        for (EntityDataAccessor<ItemStack> part : DATA_PARTS) {
            builder.define(part, ItemStack.EMPTY);
        }
    }

    public ItemStack getCarried() {
        return this.entityData.get(DATA_CARRIED);
    }

    /** Guarda o bloco de origem (ex.: tora de bétula, lã vermelha): o corpo do golem copia a textura dele. */
    public void setMaterialBlock(Block block) {
        this.entityData.set(DATA_MATERIAL, BuiltInRegistries.BLOCK.getKey(block).toString());
    }

    /** Último ID lido e o bloco dele: o desenho pede o material a cada quadro, então não refaz a busca. */
    private String materialIdCache = "";
    @Nullable
    private Block materialCache;

    /** O bloco de origem, ou null para o visual padrão do material. */
    @Nullable
    public Block getMaterialBlock() {
        String id = this.entityData.get(DATA_MATERIAL);
        if (id != materialIdCache) {
            materialIdCache = id;
            ResourceLocation key = id.isEmpty() ? null : ResourceLocation.tryParse(id);
            materialCache = key != null && BuiltInRegistries.BLOCK.containsKey(key) ? BuiltInRegistries.BLOCK.get(key) : null;
        }
        return materialCache;
    }

    public void setCarried(ItemStack stack) {
        this.entityData.set(DATA_CARRIED, stack.copy());
    }

    public boolean isCarrying() {
        return !getCarried().isEmpty();
    }

    // ---------------------------------------------------------------- carga variada

    /**
     * Itens a mais, além do que está nas mãos ({@link #getCarried()}). Colher trigo dá trigo e sementes:
     * a carga do golem pode ter vários tipos de item, até a capacidade total ({@link #getCarryCapacity()}).
     * O primeiro tipo fica nas mãos (aparece no modelo); os outros ficam aqui.
     */
    private final List<ItemStack> extraLoad = new ArrayList<>();

    /** Toda a carga (cópias): as mãos primeiro, depois os outros tipos. */
    public List<ItemStack> getLoad() {
        List<ItemStack> load = new ArrayList<>(extraLoad.size() + 1);
        if (isCarrying()) load.add(getCarried().copy());
        for (ItemStack stack : extraLoad) load.add(stack.copy());
        return load;
    }

    /** Quantos itens o golem carrega, somando todos os tipos. */
    public int getLoadCount() {
        int count = getCarried().getCount();
        for (ItemStack stack : extraLoad) count += stack.getCount();
        return count;
    }

    /** Quantos itens ainda cabem na carga. */
    public int getLoadRoom() {
        return Math.max(0, getCarryCapacity() - getLoadCount());
    }

    /** Põe na carga o quanto couber; devolve o que sobrou. */
    public ItemStack addToLoad(ItemStack stack) {
        if (stack.isEmpty()) return ItemStack.EMPTY;
        int room = getLoadRoom();
        if (room <= 0) return stack.copy();
        int amount = Math.min(room, stack.getCount());
        putInLoad(stack, amount);
        return stack.copyWithCount(stack.getCount() - amount);
    }

    /**
     * Guarda na carga um produto que já saiu do mundo (colheita, bloco quebrado, lã tosquiada...),
     * <b>inteiro</b>, mesmo que passe da capacidade. Regra "cheio = parar e esperar": nada vai para o
     * chão nem some. A carga fica cheia, e o golem vai entregar antes de trabalhar de novo.
     * Use só quando o item não pode voltar para onde estava; para pegar de um baú, use {@link #addToLoad}.
     */
    public void stowInLoad(ItemStack stack) {
        if (stack.isEmpty()) return;
        putInLoad(stack, stack.getCount());
    }

    /**
     * Junta {@code amount} itens iguais a {@code stack} na carga, sem passar do tamanho de pilha do item.
     * Uma pilha de mais de 99 não pode ser salva (o jogo trava ao gravar o golem), e baldes cheios ou
     * ferramentas não empilham; por isso a carga guarda pilhas normais, como um baú.
     */
    private void putInLoad(ItemStack stack, int amount) {
        if (amount <= 0) return;
        List<ItemStack> load = getLoad();
        int max = Math.max(1, stack.getMaxStackSize());
        int left = amount;
        for (ItemStack held : load) {
            if (left <= 0) break;
            if (held.getCount() < max && ItemStack.isSameItemSameComponents(held, stack)) {
                int add = Math.min(left, max - held.getCount());
                held.grow(add);
                left -= add;
            }
        }
        while (left > 0) {
            int n = Math.min(left, max);
            load.add(stack.copyWithCount(n));
            left -= n;
        }
        setLoad(load);
    }

    /** Tira da carga até {@code max} itens do primeiro tipo que passa no teste. */
    public ItemStack takeFromLoad(Predicate<ItemStack> test, int max) {
        List<ItemStack> load = getLoad();
        for (ItemStack held : load) {
            if (held.isEmpty() || !test.test(held)) continue;
            ItemStack taken = held.split(Math.min(max, held.getCount()));
            setLoad(load);
            return taken;
        }
        return ItemStack.EMPTY;
    }

    /** Troca toda a carga (o primeiro tipo vai para as mãos). */
    public void setLoad(List<ItemStack> load) {
        extraLoad.clear();
        ItemStack hands = ItemStack.EMPTY;
        for (ItemStack stack : load) {
            if (stack.isEmpty()) continue;
            if (hands.isEmpty()) hands = stack;
            else extraLoad.add(stack.copy());
        }
        setCarried(hands);
    }

    /** O que desenhar nas mãos: a carga, ou a madeira guardada no inventário de árvores. */
    public ItemStack getShownCarried() {
        ItemStack carried = getCarried();
        return carried.isEmpty() ? this.entityData.get(DATA_TREE_BAG_ICON) : carried;
    }

    // ---------------------------------------------------------------- inventário de árvores

    /** Quantos itens cabem no inventário de árvores (uma árvore comum inteira). */
    public static final int TREE_BAG_CAPACITY = 64;

    /**
     * Inventário extra, só para o que sai de uma árvore derrubada: assim a árvore inteira vai de uma
     * vez. Se ela der mais que isso, o resto fica guardado no toco ({@link #getTreePile()}) e o golem
     * volta para buscar.
     */
    private final List<ItemStack> treeBag = new ArrayList<>();
    /** O resto da árvore, guardado no toco (sem itens no chão). */
    private final List<ItemStack> treePile = new ArrayList<>();
    @Nullable private BlockPos treePilePos;

    public List<ItemStack> getTreeBag() {
        List<ItemStack> copy = new ArrayList<>(treeBag.size());
        for (ItemStack stack : treeBag) copy.add(stack.copy());
        return copy;
    }

    public int getTreeBagCount() {
        return count(treeBag);
    }

    public void setTreeBag(List<ItemStack> items) {
        treeBag.clear();
        for (ItemStack stack : items) if (!stack.isEmpty()) treeBag.add(stack.copy());
        this.entityData.set(DATA_TREE_BAG_ICON, treeBag.isEmpty() ? ItemStack.EMPTY : treeBag.get(0).copyWithCount(1));
    }

    public List<ItemStack> getTreePile() {
        List<ItemStack> copy = new ArrayList<>(treePile.size());
        for (ItemStack stack : treePile) copy.add(stack.copy());
        return copy;
    }

    public int getTreePileCount() {
        return count(treePile);
    }

    /** Onde está o resto da árvore (nulo = não sobrou nada). */
    @Nullable
    public BlockPos getTreePilePos() {
        return treePile.isEmpty() ? null : treePilePos;
    }

    public void setTreePile(@Nullable BlockPos pos, List<ItemStack> items) {
        treePile.clear();
        for (ItemStack stack : items) if (!stack.isEmpty()) treePile.add(stack.copy());
        treePilePos = treePile.isEmpty() || pos == null ? null : pos.immutable();
    }

    private static int count(List<ItemStack> stacks) {
        int total = 0;
        for (ItemStack stack : stacks) total += stack.getCount();
        return total;
    }

    // ---------------------------------------------------------------- área de trabalho

    /** Centro da área (nulo = sem área). */
    @Nullable
    public BlockPos getAreaCenter() {
        return this.entityData.get(DATA_AREA_CENTER).orElse(null);
    }

    /** Raio da área: 1 = 3 × 3, 4 = 9 × 9. */
    public int getAreaRadius() {
        return this.entityData.get(DATA_AREA_RADIUS);
    }

    public boolean hasArea() {
        return getAreaCenter() != null;
    }

    /** A área já montada (refeita só quando o centro ou o raio mudam). */
    @Nullable private BoundingBox workArea;
    private boolean workAreaDirty = true;

    /**
     * A área de trabalho: o quadrado em volta do centro, de um bloco abaixo a dois acima dele (o centro
     * costuma ser a terra; as plantas ficam no bloco de cima; e aguenta um degrau). Nulo = sem área.
     */
    @Nullable
    public BoundingBox getWorkArea() {
        if (workAreaDirty) {
            workAreaDirty = false;
            BlockPos center = getAreaCenter();
            int r = getAreaRadius();
            workArea = center == null ? null : new BoundingBox(center.getX() - r, center.getY() - 1, center.getZ() - r,
                    center.getX() + r, center.getY() + 2, center.getZ() + r);
        }
        return workArea;
    }

    /** Marca a área (ou tira, com centro nulo). Esquece o que plantou fora dela. */
    public void setArea(@Nullable BlockPos center, int radius) {
        this.entityData.set(DATA_AREA_CENTER, Optional.ofNullable(center == null ? null : center.immutable()));
        this.entityData.set(DATA_AREA_RADIUS, center == null ? 0 : Math.max(1, radius));
        workAreaDirty = true;
        BoundingBox area = getWorkArea();
        if (area == null) planted.clear();
        else planted.keySet().removeIf(pos -> !area.isInside(pos));
        this.ordersChanged = true;
    }

    /** Raio máximo da área: o cérebro define (4 = 9×9; cérebros melhores = 7 = 15×15). O Aspirador soma +2 blocos. */
    public int getMaxAreaRadius() {
        int base = getBrainTier() >= 1 ? 7 : 4;
        return hasVacuumCore() ? base + 2 : base;
    }

    /** Equipado com Aspirador de Pó no coração (aumenta alcance de sucção e área de coleta). */
    public boolean hasVacuumCore() {
        refreshPartsIfNeeded();
        return hasVacuumCore;
    }

    /** Distância em que o golem consegue puxar itens soltos do chão (2,0 padrão; 4,5 com Aspirador). */
    public double getGroundCollectReach() {
        return hasVacuumCore() ? 4.5 : 2.0;
    }

    /** Quantos pontos de coleta (e de entrega) o cérebro deste golem suporta (§4.2). */
    public int getMaxRoutePoints() {
        int tier = getBrainTier();
        if (tier >= 2) return 8;
        if (tier == 1) return 4;
        return 1;
    }

    // ---------------------------------------------------------------- memória da plantação

    /** O que o golem plantou em cada lugar: assim replanta a mesma coisa quando a planta some. */
    private final Map<BlockPos, Item> planted = new HashMap<>();

    @Nullable
    public Item getPlanted(BlockPos pos) {
        return planted.get(pos);
    }

    public void rememberPlanted(BlockPos pos, Item item) {
        planted.put(pos.immutable(), item);
    }

    // ---------------------------------------------------------------- rota

    private final List<BlockPos> pickupPositions = new ArrayList<>();
    private final List<BlockPos> dropoffPositions = new ArrayList<>();
    private final List<BlockPos> waypoints = new ArrayList<>();
    private PointFilter pickupFilter = new PointFilter();
    private PointFilter dropoffFilter = new PointFilter();

    @Nullable
    public BlockPos getPickupPos() {
        if (!level().isClientSide) return pickupPositions.isEmpty() ? null : pickupPositions.get(0);
        return this.entityData.get(DATA_PICKUP).orElse(null);
    }

    /** Todos os pontos de coleta marcados neste golem (no cliente, lidos da sincronização). */
    public List<BlockPos> getPickupPositions() {
        if (!level().isClientSide) return List.copyOf(pickupPositions);
        return parsePosList(this.entityData.get(DATA_PICKUPS_SYNC), getPickupPos());
    }

    public boolean hasPickupPos(BlockPos pos) {
        return getPickupPositions().contains(pos);
    }

    public void setPickupPos(@Nullable BlockPos pos) {
        // Ponto novo (substituição direta): reseta o filtro se mudou o ponto principal.
        if (!java.util.Objects.equals(pos, getPickupPos())) pickupFilter = new PointFilter();
        pickupPositions.clear();
        if (pos != null) pickupPositions.add(pos.immutable());
        syncPickupPositions();
        this.ordersChanged = true;
    }

    public void setPickupPositions(List<BlockPos> positions) {
        pickupPositions.clear();
        int limit = getMaxRoutePoints();
        for (BlockPos pos : positions) {
            if (pos == null) continue;
            BlockPos imm = pos.immutable();
            if (!pickupPositions.contains(imm)) {
                pickupPositions.add(imm);
                if (pickupPositions.size() >= limit) break;
            }
        }
        syncPickupPositions();
        this.ordersChanged = true;
    }

    /** Adiciona um ponto de coleta (respeitando o limite do cérebro). Devolve true se adicionou. */
    public boolean addPickupPos(BlockPos pos) {
        BlockPos imm = pos.immutable();
        if (pickupPositions.contains(imm) || pickupPositions.size() >= getMaxRoutePoints()) return false;
        pickupPositions.add(imm);
        syncPickupPositions();
        this.ordersChanged = true;
        return true;
    }

    public boolean removePickupPos(BlockPos pos) {
        if (!pickupPositions.remove(pos)) return false;
        if (pickupPositions.isEmpty()) pickupFilter = new PointFilter();
        syncPickupPositions();
        this.ordersChanged = true;
        return true;
    }

    private void syncPickupPositions() {
        BlockPos first = pickupPositions.isEmpty() ? null : pickupPositions.get(0);
        this.entityData.set(DATA_PICKUP, Optional.ofNullable(first));
        this.entityData.set(DATA_PICKUPS_SYNC, encodePosList(pickupPositions));
    }

    @Nullable
    public BlockPos getDropoffPos() {
        if (!level().isClientSide) return dropoffPositions.isEmpty() ? null : dropoffPositions.get(0);
        return this.entityData.get(DATA_DROPOFF).orElse(null);
    }

    /** Todos os pontos de entrega marcados neste golem (no cliente, lidos da sincronização). */
    public List<BlockPos> getDropoffPositions() {
        if (!level().isClientSide) return List.copyOf(dropoffPositions);
        return parsePosList(this.entityData.get(DATA_DROPOFFS_SYNC), getDropoffPos());
    }

    public boolean hasDropoffPos(BlockPos pos) {
        return getDropoffPositions().contains(pos);
    }

    public void setDropoffPos(@Nullable BlockPos pos) {
        if (!java.util.Objects.equals(pos, getDropoffPos())) dropoffFilter = new PointFilter();
        dropoffPositions.clear();
        if (pos != null) dropoffPositions.add(pos.immutable());
        syncDropoffPositions();
        this.ordersChanged = true;
    }

    public void setDropoffPositions(List<BlockPos> positions) {
        dropoffPositions.clear();
        int limit = getMaxRoutePoints();
        for (BlockPos pos : positions) {
            if (pos == null) continue;
            BlockPos imm = pos.immutable();
            if (!dropoffPositions.contains(imm)) {
                dropoffPositions.add(imm);
                if (dropoffPositions.size() >= limit) break;
            }
        }
        syncDropoffPositions();
        this.ordersChanged = true;
    }

    /** Adiciona um ponto de entrega (respeitando o limite do cérebro). Devolve true se adicionou. */
    public boolean addDropoffPos(BlockPos pos) {
        BlockPos imm = pos.immutable();
        if (dropoffPositions.contains(imm) || dropoffPositions.size() >= getMaxRoutePoints()) return false;
        dropoffPositions.add(imm);
        syncDropoffPositions();
        this.ordersChanged = true;
        return true;
    }

    public boolean removeDropoffPos(BlockPos pos) {
        if (!dropoffPositions.remove(pos)) return false;
        if (dropoffPositions.isEmpty()) dropoffFilter = new PointFilter();
        syncDropoffPositions();
        this.ordersChanged = true;
        return true;
    }

    private void syncDropoffPositions() {
        BlockPos first = dropoffPositions.isEmpty() ? null : dropoffPositions.get(0);
        this.entityData.set(DATA_DROPOFF, Optional.ofNullable(first));
        this.entityData.set(DATA_DROPOFFS_SYNC, encodePosList(dropoffPositions));
    }

    public DistributionMode getDistributionMode() {
        return DistributionMode.byId(this.entityData.get(DATA_DISTRIBUTION));
    }

    public void setDistributionMode(DistributionMode mode) {
        this.entityData.set(DATA_DISTRIBUTION, mode.ordinal());
        this.ordersChanged = true;
    }

    public DistributionMode cycleDistributionMode() {
        DistributionMode next = getDistributionMode().next();
        setDistributionMode(next);
        return next;
    }

    public int getPercentProfile() {
        return Math.floorMod(this.entityData.get(DATA_PERCENT_PROFILE), PERCENT_PROFILES.length);
    }

    public void setPercentProfile(int profile) {
        this.entityData.set(DATA_PERCENT_PROFILE, Math.floorMod(profile, PERCENT_PROFILES.length));
        this.ordersChanged = true;
    }

    public void cyclePercentProfile() {
        setPercentProfile(getPercentProfile() + 1);
    }

    public String getPercentProfileLabel() {
        return PERCENT_LABELS[getPercentProfile()];
    }

    /** Peso percentual do ponto de entrega de índice {@code index} no perfil ativo (§4.2). */
    public int getDropoffWeight(int index) {
        int[] profile = PERCENT_PROFILES[getPercentProfile()];
        return index >= 0 && index < profile.length ? profile[index] : 10;
    }

    /** Pontos de caminho intermediários (Waypoints — §4.4) percorridos entre coleta e entrega. */
    public List<BlockPos> getWaypoints() {
        if (!level().isClientSide) return List.copyOf(waypoints);
        return parsePosList(this.entityData.get(DATA_WAYPOINTS_SYNC), null);
    }

    public boolean hasWaypoint(BlockPos pos) {
        return getWaypoints().contains(pos);
    }

    public boolean addWaypoint(BlockPos pos) {
        BlockPos imm = pos.immutable();
        if (waypoints.contains(imm) || waypoints.size() >= MAX_WAYPOINTS) return false;
        waypoints.add(imm);
        syncWaypoints();
        this.ordersChanged = true;
        return true;
    }

    public boolean removeWaypoint(BlockPos pos) {
        if (!waypoints.remove(pos)) return false;
        syncWaypoints();
        this.ordersChanged = true;
        return true;
    }

    public void setWaypoints(List<BlockPos> list) {
        waypoints.clear();
        for (BlockPos pos : list) {
            if (pos == null) continue;
            BlockPos imm = pos.immutable();
            if (!waypoints.contains(imm)) {
                waypoints.add(imm);
                if (waypoints.size() >= MAX_WAYPOINTS) break;
            }
        }
        syncWaypoints();
        this.ordersChanged = true;
    }

    public void clearWaypoints() {
        if (waypoints.isEmpty()) return;
        waypoints.clear();
        syncWaypoints();
        this.ordersChanged = true;
    }

    private void syncWaypoints() {
        this.entityData.set(DATA_WAYPOINTS_SYNC, encodePosList(waypoints));
    }

    // ---------------------------------------------------------------- programação avançada (§4.7)

    public GolemProgram getProgram() {
        return program;
    }

    public void setProgram(GolemProgram program) {
        this.program = program;
        this.programWorkUntil = 0L;
        this.programWorkPendingAdvance = false;
        this.entityData.set(DATA_WARDROBE, Optional.ofNullable(program.wardrobePos()));
        this.ordersChanged = true;
    }

    /** O golem tem um programa ligado, com passos e equipado com Cérebro Avançado (nível 2)? */
    public boolean hasActiveProgram() {
        return getBrainTier() >= 2 && program.isEnabled() && !program.steps().isEmpty();
    }

    @Nullable
    public BlockPos getWardrobePos() {
        return level().isClientSide ? this.entityData.get(DATA_WARDROBE).orElse(null) : program.wardrobePos();
    }

    public void setWardrobePos(@Nullable BlockPos pos) {
        program.setWardrobePos(pos);
        this.entityData.set(DATA_WARDROBE, Optional.ofNullable(program.wardrobePos()));
        this.ordersChanged = true;
    }

    public void startProgramWorkWindow(long untilTick) {
        this.programWorkUntil = untilTick;
        this.programWorkPendingAdvance = true;
    }

    public boolean isProgramWorkWindowActive(long now) {
        return programWorkPendingAdvance && now < programWorkUntil;
    }

    public boolean consumeProgramWorkWindowExpired(long now) {
        if (programWorkPendingAdvance && now >= programWorkUntil) {
            programWorkPendingAdvance = false;
            return true;
        }
        return false;
    }

    public void openProgramMenu(Player player) {
        if (getBrainTier() < 2) {
            player.displayClientMessage(Component.translatable("golemmancy.message.program_needs_advanced_brain"), true);
            return;
        }
        Component title = Component.translatable("golemmancy.screen.program.title", getDisplayName());
        player.openMenu(new SimpleMenuProvider(
                (containerId, inventory, p) -> new GolemProgramMenu(containerId, inventory, this), title),
                buf -> GolemProgramMenu.writeOpenData(buf, this));
    }

    /** Bloco de caminho preferido deste golem (+25% velocidade sobre ele; nulo = nenhum — §4.4). */
    @Nullable
    public Block getPathBlock() {
        String id = this.entityData.get(DATA_PATH_BLOCK);
        if (id.isEmpty()) {
            cachedPathBlockId = "";
            cachedPathBlock = null;
            return null;
        }
        if (!id.equals(cachedPathBlockId)) {
            cachedPathBlockId = id;
            ResourceLocation rl = ResourceLocation.tryParse(id);
            cachedPathBlock = rl == null ? null : BuiltInRegistries.BLOCK.getOptional(rl).orElse(null);
        }
        return cachedPathBlock;
    }

    public String getPathBlockId() {
        return this.entityData.get(DATA_PATH_BLOCK);
    }

    public void setPathBlock(@Nullable Block block) {
        if (block == null) {
            this.entityData.set(DATA_PATH_BLOCK, "");
            cachedPathBlockId = "";
            cachedPathBlock = null;
            if (!level().isClientSide) updatePathSpeedBonus(false);
            return;
        }
        ResourceLocation key = BuiltInRegistries.BLOCK.getKey(block);
        String id = key.toString();
        this.entityData.set(DATA_PATH_BLOCK, id);
        cachedPathBlockId = id;
        cachedPathBlock = block;
    }

    public void setPathBlockId(String id) {
        if (id == null || id.isEmpty()) {
            setPathBlock(null);
            return;
        }
        ResourceLocation rl = ResourceLocation.tryParse(id);
        Block block = rl == null ? null : BuiltInRegistries.BLOCK.getOptional(rl).orElse(null);
        setPathBlock(block);
    }

    /** Limite de caracteres para o nome dado ao golem na tela de peças. */
    public static final int MAX_NAME_LENGTH = 32;

    /** Define (ou limpa, se vazio) o nome customizado do golem a partir da tela dele. */
    public void applyCustomName(@Nullable String raw) {
        if (raw == null) {
            setCustomName(null);
            return;
        }
        StringBuilder clean = new StringBuilder();
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (!Character.isISOControl(c) && c != '§') clean.append(c);
        }
        String trimmed = clean.toString().trim();
        if (trimmed.length() > MAX_NAME_LENGTH) {
            trimmed = trimmed.substring(0, MAX_NAME_LENGTH).trim();
        }
        setCustomName(trimmed.isEmpty() ? null : Component.literal(trimmed));
    }

    private void updatePathSpeedBonus(boolean active) {
        if (onPreferredPath == active) return;
        onPreferredPath = active;
        AttributeInstance moveSpeed = getAttribute(Attributes.MOVEMENT_SPEED);
        if (moveSpeed == null) return;
        moveSpeed.removeModifier(PATH_SPEED_ID);
        if (active) {
            moveSpeed.addTransientModifier(new AttributeModifier(PATH_SPEED_ID, 0.25,
                    AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }

    private static String encodePosList(List<BlockPos> list) {
        if (list.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < list.size(); i++) {
            if (i > 0) sb.append(';');
            BlockPos p = list.get(i);
            sb.append(p.getX()).append(',').append(p.getY()).append(',').append(p.getZ());
        }
        return sb.toString();
    }

    private static List<BlockPos> parsePosList(String encoded, @Nullable BlockPos fallback) {
        if (encoded == null || encoded.isEmpty()) {
            return fallback == null ? List.of() : List.of(fallback);
        }
        List<BlockPos> result = new ArrayList<>();
        for (String part : encoded.split(";")) {
            String[] xyz = part.split(",");
            if (xyz.length != 3) continue;
            try {
                result.add(new BlockPos(Integer.parseInt(xyz[0]), Integer.parseInt(xyz[1]), Integer.parseInt(xyz[2])));
            } catch (NumberFormatException ignored) {
            }
        }
        return result;
    }

    public void setFilter(boolean dropoff, PointFilter filter) {
        if (dropoff) this.dropoffFilter = filter;
        else this.pickupFilter = filter;
        this.ordersChanged = true;
    }

    // ---------------------------------------------------------------- filtros dos pontos

    /** Filtro do ponto de coleta (ou de entrega). Depois de mudar, chame {@link #onFilterChanged()}. */
    public PointFilter getFilter(boolean dropoff) {
        return dropoff ? dropoffFilter : pickupFilter;
    }

    public void onFilterChanged() {
        this.ordersChanged = true;
    }

    /**
     * Quantos itens cabem na lista de cada filtro. Golems sem cérebro só lembram de poucos itens.
     */
    public int getFilterSize() {
        return hasBrain() ? PointFilter.MAX_SLOTS : 3;
    }

    // ---------------------------------------------------------------- posto de operador

    /** O controlador da estrutura que este golem opera (nulo se ele não for operador). */
    @Nullable
    public BlockPos getStationPos() {
        return stationPos;
    }

    /** Vira operador de uma estrutura (ou deixa de ser, com nulo). Operador não faz transporte. */
    public void setStationPos(@Nullable BlockPos pos) {
        this.stationPos = pos == null ? null : pos.immutable();
        if (pos != null) {
            setPickupPos(null);
            setDropoffPos(null);
        }
        this.ordersChanged = true;
    }

    /** Derruba árvores: tem uma área marcada e o Machado nos braços. */
    public boolean isLumberjack() {
        return hasArea() && getPart(PartSlot.ARMS).is(ModItems.GOLEM_AXE.get());
    }

    /** Trabalha na plantação: tem uma área marcada e o Plantador nos braços. */
    public boolean isFarmer() {
        return hasArea() && getPart(PartSlot.ARMS).is(ModItems.PLANTER.get());
    }

    /** Carregador de campo: tem uma área marcada e a peça Carregador de Campo nos braços. */
    public boolean isFieldCharger() {
        return hasArea() && getPart(PartSlot.ARMS).is(ModItems.FIELD_CHARGER.get());
    }

    /** Colocador de blocos (§3.2 / §3.4): área marcada + Colocador (ou Colocador Avançado) nos braços. */
    public boolean isBlockPlacer() {
        ItemStack arms = getPart(PartSlot.ARMS);
        return hasArea() && (arms.is(ModItems.BLOCK_PLACER.get()) || arms.is(ModItems.ADVANCED_BLOCK_PLACER.get()));
    }

    /** Colocador Avançado (§3.4 / §7.3): posições escolhidas por Waypoints ou grade espaçada de mudas. */
    public boolean isAdvancedBlockPlacer() {
        return hasArea() && getPart(PartSlot.ARMS).is(ModItems.ADVANCED_BLOCK_PLACER.get());
    }

    /** Quebrador de blocos (§3.2): área marcada + peça Quebrador nos braços. */
    public boolean isBlockBreaker() {
        return hasArea() && getPart(PartSlot.ARMS).is(ModItems.BLOCK_BREAKER.get());
    }

    /** Regador (§3.2): área marcada + peça Regador nos braços. */
    public boolean isWateringCan() {
        return hasArea() && getPart(PartSlot.ARMS).is(ModItems.WATERING_CAN.get());
    }

    /** Martelo de golem (§5.2): área marcada + peça Martelo nos braços. */
    public boolean isHammerWorker() {
        return hasArea() && getPart(PartSlot.ARMS).is(ModItems.GOLEM_HAMMER.get());
    }

    /** Peneira de golem (§5.2): área marcada + peça Peneira nos braços. */
    public boolean isSieveWorker() {
        return hasArea() && getPart(PartSlot.ARMS).is(ModItems.GOLEM_SIEVE.get());
    }

    /** Pá de golem (§3.4 / §12): área marcada + Pá de Golem nos braços. */
    public boolean isShovelWorker() {
        return hasArea() && getPart(PartSlot.ARMS).is(ModItems.GOLEM_SHOVEL.get());
    }

    /** Pescador (§3.4): área marcada + Vara de Pesca nos braços. */
    public boolean isFisher() {
        return hasArea() && getPart(PartSlot.ARMS).is(ModItems.FISHING_ROD_PART.get());
    }

    /** Trabalha em blocos/água na área (Colocador, Quebrador, Regador, Martelo, Peneira, Pá ou Vara de Pesca). */
    public boolean isWorldBlockWorker() {
        return stationPos == null
                && (isBlockPlacer() || isBlockBreaker() || isWateringCan() || isHammerWorker()
                || isSieveWorker() || isShovelWorker() || isFisher());
    }

    /** Tosquiador (§6): área marcada + Tesoura de Golem nos braços. */
    public boolean isShearer() {
        return hasArea() && getPart(PartSlot.ARMS).is(ModItems.GOLEM_SHEARS.get());
    }

    /** Balde de Ferro (§3.4): coleta lava, água e ordenha vacas na área marcada. */
    public boolean isIronBucketWorker() {
        return hasArea() && getPart(PartSlot.ARMS).is(ModItems.IRON_BUCKET_PART.get());
    }

    /** Ordenhador/Balde (§6 / §3.4): área marcada + Balde de Madeira ou Balde de Ferro nos braços. */
    public boolean isMilker() {
        return hasArea() && (getPart(PartSlot.ARMS).is(ModItems.WOODEN_BUCKET_PART.get())
                || getPart(PartSlot.ARMS).is(ModItems.IRON_BUCKET_PART.get()));
    }

    /** Reprodutor (§6): área marcada + Cesto de Ração nos braços. */
    public boolean isBreeder() {
        return hasArea() && getPart(PartSlot.ARMS).is(ModItems.FEED_BASKET.get());
    }

    /** Açougueiro controlado (§6): área marcada + Cutelo nos braços + Cérebro Simples (nível 1+). */
    public boolean isButcher() {
        return hasArea() && getBrainTier() >= 1 && getPart(PartSlot.ARMS).is(ModItems.GOLEM_CLEAVER.get());
    }

    /** Trabalha com pecuária na área (Tesoura, Balde de Madeira, Cesto de Ração ou Cutelo). */
    public boolean isRancher() {
        return stationPos == null && (isShearer() || isMilker() || isBreeder() || isButcher());
    }

    /** Caçador de borboletas (§5.1): área marcada + Cata-Insetos nos braços. */
    public boolean isBugCatcher() {
        return stationPos == null && hasArea() && getPart(PartSlot.ARMS).is(ModItems.BUG_NET.get());
    }

    /**
     * Coletor de itens do chão (§4.5): tem área marcada + ponto de entrega, sem outra função de área
     * (plantador, machado, carregador de campo, tanque, operador, trabalhador de blocos, pecuarista ou habitat) e sem ponto de coleta (ou com Aspirador).
     */
    public boolean isGroundCollector() {
        return hasArea()
                && getDropoffPos() != null
                && stationPos == null
                && !isFarmer()
                && !isLumberjack()
                && !isFieldCharger()
                && !isFluidCarrier()
                && !isFighter()
                && !isWorldBlockWorker()
                && !isRancher()
                && !isBugCatcher()
                && (getPickupPos() == null || hasVacuumCore());
    }

    public boolean hasRoute() {
        return getPickupPos() != null && getDropoffPos() != null;
    }

    /** Ordens mudaram desde a última vez que a IA olhou? (Lê e limpa.) Faz o golem reagir na hora a uma ordem nova. */
    public boolean consumeOrdersChanged() {
        boolean changed = ordersChanged;
        ordersChanged = false;
        return changed;
    }

    /**
     * O golem alcança o bloco? Mede a partir do meio do corpo (não dos pés), para alcançar também
     * blocos um pouco acima do chão, como os portos no meio da parede de uma estrutura.
     */
    public boolean isNear(BlockPos pos) {
        return position().add(0.0, getBbHeight() * 0.5, 0.0).closerThan(Vec3.atCenterOf(pos), REACH);
    }

    // ---------------------------------------------------------------- interação

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);

        // Troféu "Amor pelos Filhos": abençoa o golem com ★ Supervigoroso + vida/corda cheias (não consome).
        if (held.is(ModItems.LOVE_FOR_CHILDREN.get())) {
            if (!level().isClientSide) LoveForChildrenItem.blessGolem(player, this);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        // Varinha de recolher: guarda o golem inteiro (peças, carga, buff e ordens) num item (§3.8).
        if (held.is(ModItems.RECALL_WAND.get())) {
            if (!level().isClientSide) RecallWandItem.packGolem(player, this);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        // Cartão de configuração: Shift + clique salva as ordens; clique normal cola (§4.6).
        if (held.is(ModItems.CONFIG_CARD.get())) {
            if (!level().isClientSide) ConfigCardItem.interactGolem(player, held, this);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        // Batuta de Comando: no modo Copiar, copia/cola; no modo Programa, abre a tela; nos outros modos, seleciona.
        if (held.is(ModItems.COMMAND_BATON.get())) {
            BatonMode batonMode = ModDataComponents.batonMode(held);
            if (batonMode == BatonMode.COPY) {
                if (!level().isClientSide) CommandBatonItem.handleCopyMode(player, held, this);
                return InteractionResult.sidedSuccess(level().isClientSide);
            }
            if (batonMode == BatonMode.PROGRAM) {
                if (!level().isClientSide) {
                    held.set(ModDataComponents.SELECTED_GOLEM.get(), getUUID());
                    openProgramMenu(player);
                }
                return InteractionResult.sidedSuccess(level().isClientSide);
            }
            if (!level().isClientSide) {
                held.set(ModDataComponents.SELECTED_GOLEM.get(), getUUID());
                if (getWind() < getMaxWind()) {
                    windByHand();
                    player.displayClientMessage(Component.translatable("golemmancy.message.golem_selected_wound",
                            getDisplayName(), getWindPercent()), true);
                } else {
                    player.displayClientMessage(Component.translatable("golemmancy.message.golem_selected", getDisplayName()), true);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        // Agachado + mão vazia: abre a tela de peças.
        if (held.isEmpty() && player.isSecondaryUseActive()) {
            if (!level().isClientSide) openPartsMenu(player);
            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        // Clique com uma peça: encaixa direto (e devolve a peça antiga).
        if (held.getItem() instanceof GolemPartItem) {
            return equipFromHand(player, held);
        }

        // Motor a Combustão no coração: alimentar diretamente com qualquer combustível sólido (ex.: Carvão).
        if (!held.isEmpty() && hasCombustionEngine() && getWind() < getMaxWind()) {
            int burn = held.getBurnTime(net.minecraft.world.item.crafting.RecipeType.SMELTING);
            if (burn > 0) {
                if (!level().isClientSide) {
                    ItemStack remainder = held.getCraftingRemainingItem();
                    held.consume(1, player);
                    if (!remainder.isEmpty()) player.getInventory().placeItemBackInInventory(remainder);
                    addWind(burn * 3);
                    playSound(SoundEvents.FIRECHARGE_USE, 0.5F, 1.2F);
                    if (level() instanceof ServerLevel server) {
                        server.sendParticles(ParticleTypes.SMOKE, getX(), getY() + getBbHeight(), getZ(), 6, 0.2, 0.1, 0.2, 0.02);
                        server.sendParticles(ParticleTypes.FLAME, getX(), getY() + getBbHeight() * 0.6, getZ(), 4, 0.2, 0.1, 0.2, 0.01);
                    }
                    player.displayClientMessage(Component.translatable("golemmancy.message.combustion_fueled",
                            getDisplayName(), getWindPercent()), true);
                }
                return InteractionResult.sidedSuccess(level().isClientSide);
            }
        }

        // Mão vazia (em pé): dá corda se precisar; se já estiver cheia, mostra o que o golem está fazendo.
        if (held.isEmpty()) {
            if (!level().isClientSide) {
                if (!hasBrain()) {
                    player.displayClientMessage(Component.translatable("golemmancy.message.no_brain", getDisplayName()), true);
                    return InteractionResult.SUCCESS;
                }
                if (getWind() < getMaxWind()) {
                    windByHand();
                    player.displayClientMessage(Component.translatable("golemmancy.message.wound_by_hand",
                            getDisplayName(), getWindPercent()), true);
                    return InteractionResult.SUCCESS;
                }
                player.displayClientMessage(statusMessage(), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        return super.mobInteract(player, hand);
    }

    /** Dá corda à mão: soma um quarto da capacidade e toca o clique de catraca. */
    private void windByHand() {
        addWind(MANUAL_WIND_AMOUNT);
        float pitch = 0.8F + (getWindPercent() / 100.0F) * 0.7F;
        playSound(SoundEvents.LEVER_CLICK, 0.7F, pitch);
    }

    /** O que o golem está fazendo (mostrado ao clicar nele com a mão vazia). */
    protected Component statusMessage() {
        BoundingBox area = getWorkArea();
        if (area != null) {
            Component size = Component.literal(area.getXSpan() + "×" + area.getZSpan());
            if (isLumberjack()) {
                Component pile = getTreePilePos() == null ? Component.translatable("golemmancy.message.nothing")
                        : Component.literal(String.valueOf(getTreePileCount()));
                return Component.translatable("golemmancy.message.status_lumber", size, getTreeBagCount(), TREE_BAG_CAPACITY,
                        pile, describe(getDropoffPos()));
            }
            if (isFieldCharger()) {
                return Component.translatable("golemmancy.message.status_charger", size, getWindPercent());
            }
            if (isFighter()) {
                return Component.translatable("golemmancy.message.status_fighter", size,
                        (int) Math.ceil(getEffectiveAttackDamage()));
            }
            if (isGroundCollector()) {
                return Component.translatable("golemmancy.message.status_collector", size, getLoadCount(),
                        getCarryCapacity(), describePoints(getDropoffPositions()));
            }
            if (!isFarmer()) return Component.translatable("golemmancy.message.status_area_no_tool", size);
            return Component.translatable("golemmancy.message.status_farm", size, getLoadCount(), getCarryCapacity(),
                    describePoints(getPickupPositions()), describePoints(getDropoffPositions()));
        }
        return Component.translatable("golemmancy.message.status",
                isCarrying() ? describe(getCarried()) : Component.translatable("golemmancy.message.nothing"),
                describePoints(getPickupPositions()),
                describePoints(getDropoffPositions()));
    }

    protected static Component describePoints(List<BlockPos> points) {
        if (points.isEmpty()) return Component.translatable("golemmancy.message.unset");
        if (points.size() == 1) return Component.literal(points.get(0).toShortString());
        return Component.translatable("golemmancy.message.points_count", points.size());
    }

    public void openPartsMenu(Player player) {
        player.openMenu(new SimpleMenuProvider(
                (containerId, inventory, p) -> new GolemPartsMenu(containerId, inventory, this),
                getDisplayName()), buf -> GolemPartsMenu.writeOpenData(buf, this));
    }

    private InteractionResult equipFromHand(Player player, ItemStack held) {
        int index = findSlotFor(held);
        if (index < 0) {
            if (!level().isClientSide) {
                // Diz o motivo quando é o golem que não sabe usar a peça (D115).
                String key = canUsePart(held) ? "golemmancy.message.cannot_equip" : "golemmancy.message.cannot_use_part";
                player.displayClientMessage(Component.translatable(key, getDisplayName()), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        ItemStack old = getPart(index);
        if (ItemStack.isSameItemSameComponents(old, held)) return InteractionResult.PASS;

        if (!level().isClientSide) {
            setPart(index, held);
            held.consume(1, player);
            if (!old.isEmpty()) player.getInventory().placeItemBackInInventory(old);
            playSound(SoundEvents.ARMOR_EQUIP_GENERIC.value(), 0.8F, 1.0F);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** Onde a peça na mão encaixaria: o encaixe certo; para corações, o primeiro vazio (ou troca o primeiro). */
    private int findSlotFor(ItemStack stack) {
        int firstValid = -1;
        for (int i = 0; i < PartSlot.TOTAL; i++) {
            if (!canEquip(i, stack)) continue;
            if (getPart(i).isEmpty()) return i;
            if (firstValid < 0) firstValid = i;
        }
        return firstValid;
    }

    protected static Component describe(ItemStack stack) {
        return Component.literal(stack.getCount() + "x ").append(stack.getHoverName());
    }

    protected static Component describe(@Nullable BlockPos pos) {
        return pos == null ? Component.translatable("golemmancy.message.unset") : Component.literal(pos.toShortString());
    }

    // ---------------------------------------------------------------- comportamento geral

    @Override
    public void tick() {
        if (!GolemTickTimer.isEnabled() || level().isClientSide) {
            super.tick();
            return;
        }
        long start = System.nanoTime();
        super.tick();
        GolemTickTimer.record(System.nanoTime() - start);
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        com.golemmancy.dev.DevValues.applyAttributes(this);
    }

    @Override
    public void aiStep() {
        refreshPartsIfNeeded();
        if (!level().isClientSide && dockInside != null) tickDock();
        // Mobs comuns não atualizam a animação de "usar a mão"; os golems precisam dela.
        updateSwingTime();
        super.aiStep();
        if (!level().isClientSide && hasCombustionEngine() && (tickCount + getId()) % 40 == 0
                && wind < getMaxWind() / 2 && getLoadCount() > 0) {
            tryBurnCombustionFuelFromLoad();
        }
        if (!level().isClientSide && hasBrain() && !isWoundDown() && isMovingForWind()) {
            drainWind((int) Math.round(getMovementWindDrain() * com.golemmancy.dev.DevValues.get("wind.move_drain", 1.0)));
            // Boia nas pernas: sobe rapidamente para a superfície se entrar na água.
            if (hasFloatLegs() && isInWater()) {
                Vec3 v = getDeltaMovement();
                if (v.y < 0.08) setDeltaMovement(v.x, 0.08, v.z);
            }
            if ((tickCount + getId()) % 10 == 0) {
                Block pathBlock = getPathBlock();
                if (pathBlock != null) {
                    boolean onPath = level().getBlockState(getBlockPosBelowThatAffectsMyMovement()).is(pathBlock);
                    updatePathSpeedBonus(onPath);
                } else if (onPreferredPath) {
                    updatePathSpeedBonus(false);
                }
            }
        } else if (!level().isClientSide && onPreferredPath && (tickCount + getId()) % 20 == 0) {
            updatePathSpeedBonus(false);
        }
    }

    /** Motor a Combustão (§3.5): queima 1 combustível sólido da carga para recarregar a própria corda. */
    private void tryBurnCombustionFuelFromLoad() {
        for (ItemStack stack : getLoad()) {
            int burn = stack.getBurnTime(net.minecraft.world.item.crafting.RecipeType.SMELTING);
            if (burn <= 0) continue;
            ItemStack taken = takeFromLoad(s -> ItemStack.isSameItemSameComponents(s, stack), 1);
            if (taken.isEmpty()) continue;
            ItemStack remainder = taken.getCraftingRemainingItem();
            if (!remainder.isEmpty()) addToLoad(remainder);
            addWind(burn * 3);
            if (level() instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.SMOKE, getX(), getY() + getBbHeight(), getZ(), 4, 0.15, 0.1, 0.15, 0.02);
            }
            return;
        }
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new GolemNavigation(this, level);
    }

    @Override
    public GolemNavigation getNavigation() {
        return (GolemNavigation) super.getNavigation();
    }

    /**
     * Modo descanso: um golem parado no chão, sem caminho e sem ser empurrado, não precisa recalcular
     * gravidade e colisões todo tick. Isso é a maior parte do custo de um golem ocioso.
     * A cada 20 ticks a física roda mesmo assim, para ele cair se o chão sumir.
     */
    @Override
    public void travel(Vec3 travelVector) {
        if (isResting()) return;
        super.travel(travelVector);
    }

    /**
     * Golems não empurram ninguém: procurar quem está encostado custa uma busca por tick, e golems
     * aglomerados num baú se empurrariam sem parar. Jogadores e mobs ainda conseguem empurrar os golems.
     */
    @Override
    protected void pushEntities() {
    }

    private boolean isResting() {
        return !level().isClientSide
                && !isRemoteControlled()
                && (tickCount + getId()) % 20 != 0
                && onGround()
                && getNavigation().isDone()
                && getDeltaMovement().horizontalDistanceSqr() < 1.0E-6
                && zza == 0 && xxa == 0
                && hurtTime == 0
                && !isInWater() && !isInLava()
                && !isPassenger() && !isVehicle();
    }

    /** Golems nunca somem sozinhos quando o jogador se afasta. */
    @Override
    public boolean requiresCustomPersistence() {
        return true;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource damageSource, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, damageSource, recentlyHit);
        for (ItemStack stack : getLoad()) spawnAtLocation(stack);
        setLoad(List.of());
        for (ItemStack stack : getTreeBag()) spawnAtLocation(stack);
        setTreeBag(List.of());
        // O resto da árvore aparece no toco.
        BlockPos pile = getTreePilePos();
        if (pile != null) {
            for (ItemStack stack : getTreePile()) {
                level().addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(level(),
                        pile.getX() + 0.5, pile.getY() + 0.5, pile.getZ() + 0.5, stack));
            }
            setTreePile(null, List.of());
        }
        // As peças voltam para o jogador montar outro golem.
        for (int i = 0; i < PartSlot.TOTAL; i++) {
            if (!getPart(i).isEmpty()) {
                spawnAtLocation(getPart(i));
                setPart(i, ItemStack.EMPTY);
            }
        }
    }

    // ---------------------------------------------------------------- salvar e carregar

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        // Dentro de uma estrutura: grava onde sair; ao carregar o mundo ele já volta para fora.
        if (dockInside != null && dockExit != null) tag.putLong("DockExit", dockExit.asLong());
        if (!this.entityData.get(DATA_MATERIAL).isEmpty()) tag.putString("Material", this.entityData.get(DATA_MATERIAL));
        if (getPickupPos() != null) tag.putLong("PickupPos", getPickupPos().asLong());
        if (getDropoffPos() != null) tag.putLong("DropoffPos", getDropoffPos().asLong());
        if (pickupPositions.size() > 1) {
            long[] arr = new long[pickupPositions.size()];
            for (int i = 0; i < pickupPositions.size(); i++) arr[i] = pickupPositions.get(i).asLong();
            tag.put("PickupPositions", new LongArrayTag(arr));
        }
        if (dropoffPositions.size() > 1) {
            long[] arr = new long[dropoffPositions.size()];
            for (int i = 0; i < dropoffPositions.size(); i++) arr[i] = dropoffPositions.get(i).asLong();
            tag.put("DropoffPositions", new LongArrayTag(arr));
        }
        if (getDistributionMode() != DistributionMode.ROUND_ROBIN) {
            tag.putString("DistributionMode", getDistributionMode().name());
        }
        if (getPercentProfile() != 1) {
            tag.putInt("PercentProfile", getPercentProfile());
        }
        if (!getPathBlockId().isEmpty()) {
            tag.putString("PathBlock", getPathBlockId());
        }
        if (!waypoints.isEmpty()) {
            long[] arr = new long[waypoints.size()];
            for (int i = 0; i < waypoints.size(); i++) arr[i] = waypoints.get(i).asLong();
            tag.put("Waypoints", new LongArrayTag(arr));
        }
        if (stationPos != null) tag.putLong("StationPos", stationPos.asLong());
        if (getChargerPos() != null) tag.putLong("ChargerPos", getChargerPos().asLong());
        tag.putInt("Wind", wind);
        if (getBoostTier() > 0) tag.putInt("BoostTier", getBoostTier());
        if (!carriedFluid.isEmpty()) tag.put("CarriedFluid", carriedFluid.save(registryAccess()));
        if (isCarrying()) tag.put("Carried", getCarried().save(registryAccess()));
        if (!extraLoad.isEmpty()) {
            ListTag extra = new ListTag();
            for (ItemStack stack : extraLoad) extra.add(stack.save(registryAccess()));
            tag.put("ExtraLoad", extra);
        }
        if (!treeBag.isEmpty()) tag.put("TreeBag", saveStacks(treeBag));
        if (getTreePilePos() != null) {
            tag.put("TreePile", saveStacks(treePile));
            tag.putLong("TreePilePos", treePilePos.asLong());
        }
        if (hasArea()) {
            tag.putLong("AreaCenter", getAreaCenter().asLong());
            tag.putInt("AreaRadius", getAreaRadius());
        }
        if (!planted.isEmpty()) {
            ListTag memory = new ListTag();
            planted.forEach((pos, item) -> {
                CompoundTag entry = new CompoundTag();
                entry.putLong("Pos", pos.asLong());
                entry.putString("Item", BuiltInRegistries.ITEM.getKey(item).toString());
                memory.add(entry);
            });
            tag.put("Planted", memory);
        }
        if (!pickupFilter.isDefault()) tag.put("PickupFilter", pickupFilter.save(registryAccess()));
        if (!dropoffFilter.isDefault()) tag.put("DropoffFilter", dropoffFilter.save(registryAccess()));
        if (!program.isEmpty()) tag.put("Program", program.save(registryAccess()));
        // Sempre grava a lista (mesmo vazia): assim, ao carregar, sabemos que o golem já usa peças.
        ListTag parts = new ListTag();
        for (int i = 0; i < PartSlot.TOTAL; i++) {
            if (getPart(i).isEmpty()) continue;
            CompoundTag entry = new CompoundTag();
            entry.putByte("Slot", (byte) i);
            parts.add(getPart(i).save(registryAccess(), entry));
        }
        tag.put("Parts", parts);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("DockExit", Tag.TAG_LONG)) {
            Vec3 out = Vec3.atBottomCenterOf(BlockPos.of(tag.getLong("DockExit")));
            setPos(out.x, out.y, out.z);
        }
        if (tag.contains("Material", Tag.TAG_STRING)) this.entityData.set(DATA_MATERIAL, tag.getString("Material"));
        // Carrega as peças primeiro para que o limite de pontos do cérebro já esteja correto ao restaurar rotas múltiplas.
        if (tag.contains("Parts", Tag.TAG_LIST)) {
            for (int i = 0; i < PartSlot.TOTAL; i++) setPart(i, ItemStack.EMPTY);
            ListTag parts = tag.getList("Parts", Tag.TAG_COMPOUND);
            for (int n = 0; n < parts.size(); n++) {
                CompoundTag entry = parts.getCompound(n);
                int i = entry.getByte("Slot");
                if (i >= 0 && i < PartSlot.TOTAL) setPart(i, ItemStack.parseOptional(registryAccess(), entry));
            }
        }
        if (tag.contains("PickupPositions", Tag.TAG_LONG_ARRAY)) {
            long[] arr = tag.getLongArray("PickupPositions");
            List<BlockPos> list = new ArrayList<>(arr.length);
            for (long packed : arr) list.add(BlockPos.of(packed));
            setPickupPositions(list);
        } else {
            setPickupPos(tag.contains("PickupPos") ? BlockPos.of(tag.getLong("PickupPos")) : null);
        }
        if (tag.contains("DropoffPositions", Tag.TAG_LONG_ARRAY)) {
            long[] arr = tag.getLongArray("DropoffPositions");
            List<BlockPos> list = new ArrayList<>(arr.length);
            for (long packed : arr) list.add(BlockPos.of(packed));
            setDropoffPositions(list);
        } else {
            setDropoffPos(tag.contains("DropoffPos") ? BlockPos.of(tag.getLong("DropoffPos")) : null);
        }
        setDistributionMode(tag.contains("DistributionMode")
                ? DistributionMode.byName(tag.getString("DistributionMode")) : DistributionMode.ROUND_ROBIN);
        setPercentProfile(tag.contains("PercentProfile") ? tag.getInt("PercentProfile") : 1);
        setPathBlockId(tag.getString("PathBlock"));
        if (tag.contains("Waypoints", Tag.TAG_LONG_ARRAY)) {
            long[] arr = tag.getLongArray("Waypoints");
            List<BlockPos> wps = new ArrayList<>(arr.length);
            for (long packed : arr) wps.add(BlockPos.of(packed));
            setWaypoints(wps);
        } else {
            clearWaypoints();
        }
        stationPos = tag.contains("StationPos") ? BlockPos.of(tag.getLong("StationPos")) : null;
        setChargerPos(tag.contains("ChargerPos") ? BlockPos.of(tag.getLong("ChargerPos")) : null);
        // Carrega o buff antes da corda, para o limite máximo de corda já estar atualizado.
        setBoostTier(tag.getInt("BoostTier"));
        // Mundos salvos antes da corda existirem acordam com a corda cheia.
        setWind(tag.contains("Wind") ? tag.getInt("Wind") : getMaxWind());
        pickupFilter = tag.contains("PickupFilter") ? PointFilter.load(tag.getCompound("PickupFilter"), registryAccess()) : new PointFilter();
        dropoffFilter = tag.contains("DropoffFilter") ? PointFilter.load(tag.getCompound("DropoffFilter"), registryAccess()) : new PointFilter();
        setProgram(tag.contains("Program") ? GolemProgram.load(tag.getCompound("Program"), registryAccess()) : new GolemProgram());
        setCarried(tag.contains("Carried") ? ItemStack.parseOptional(registryAccess(), tag.getCompound("Carried")) : ItemStack.EMPTY);
        setCarriedFluid(tag.contains("CarriedFluid")
                ? FluidStack.parseOptional(registryAccess(), tag.getCompound("CarriedFluid")) : FluidStack.EMPTY);
        extraLoad.clear();
        ListTag extra = tag.getList("ExtraLoad", Tag.TAG_COMPOUND);
        for (int n = 0; n < extra.size(); n++) {
            ItemStack stack = ItemStack.parseOptional(registryAccess(), extra.getCompound(n));
            if (!stack.isEmpty()) extraLoad.add(stack);
        }
        setTreeBag(loadStacks(tag.getList("TreeBag", Tag.TAG_COMPOUND)));
        setTreePile(tag.contains("TreePilePos") ? BlockPos.of(tag.getLong("TreePilePos")) : null,
                loadStacks(tag.getList("TreePile", Tag.TAG_COMPOUND)));
        setArea(tag.contains("AreaCenter") ? BlockPos.of(tag.getLong("AreaCenter")) : null, tag.getInt("AreaRadius"));
        planted.clear();
        ListTag memory = tag.getList("Planted", Tag.TAG_COMPOUND);
        for (int n = 0; n < memory.size(); n++) {
            CompoundTag entry = memory.getCompound(n);
            ResourceLocation id = ResourceLocation.tryParse(entry.getString("Item"));
            Item item = id == null ? null : BuiltInRegistries.ITEM.getOptional(id).orElse(null);
            if (item != null) planted.put(BlockPos.of(entry.getLong("Pos")), item);
        }
    }

    private ListTag saveStacks(List<ItemStack> stacks) {
        ListTag list = new ListTag();
        for (ItemStack stack : stacks) list.add(stack.save(registryAccess()));
        return list;
    }

    private List<ItemStack> loadStacks(ListTag list) {
        List<ItemStack> stacks = new ArrayList<>();
        for (int n = 0; n < list.size(); n++) {
            ItemStack stack = ItemStack.parseOptional(registryAccess(), list.getCompound(n));
            if (!stack.isEmpty()) stacks.add(stack);
        }
        return stacks;
    }
}
