package com.golemmancy.entity;

import com.golemmancy.entity.ai.CollectGroundItemsGoal;
import com.golemmancy.entity.ai.FarmGoal;
import com.golemmancy.entity.ai.FieldChargeGoal;
import com.golemmancy.entity.ai.GolemCombatGoal;
import com.golemmancy.entity.ai.OperateStationGoal;
import com.golemmancy.entity.ai.ProgramExecutionGoal;
import com.golemmancy.entity.ai.RechargeAndRepairGoal;
import com.golemmancy.entity.ai.TransportFluidsGoal;
import com.golemmancy.entity.ai.TransportItemsGoal;
import com.golemmancy.entity.ai.AnimalHusbandryGoal;
import com.golemmancy.entity.ai.ButterflyHabitatGoal;
import com.golemmancy.entity.ai.WorldBlockWorkGoal;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.registry.ModItems;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Golem de ferro (§3.1 / §3.2): versão robusta e mais eficiente do Golem de Argila + futuro combate.
 *
 * <ul>
 *   <li><b>+50% mais rápido em estruturas de produção</b> (Fornão, Mesa Avançada, Montadora) e <b>+25% em Mineradoras</b>.</li>
 *   <li><b>3 encaixes de coração</b> (o máximo do mod!), 40 de vida, 6 de armadura natural, carga 20 e corda base 18.000.</li>
 *   <li>Opera a <b>Montadora de Golems</b> junto com o Golem de Argila (mais rápido!).</li>
 * </ul>
 */
public class IronGolem extends BaseGolem {
    public IronGolem(EntityType<? extends IronGolem> type, Level level) {
        super(type, level);
        if (!level.isClientSide) {
            setPart(PartSlot.HEAD_INDEX, new ItemStack(ModItems.STRAW_HAT.get()));
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.MOVEMENT_SPEED, 0.24);
    }

    @Override
    protected int getBaseCarryCapacity() {
        return 20;
    }

    @Override
    protected int getBaseMaxWind() {
        return 18000;
    }

    /** Versão avançada da argila: opera estruturas 50% mais rápido. */
    @Override
    protected float getBaseStationSpeedMultiplier() {
        return 1.5F;
    }

    @Override
    protected float getBaseMinerSpeedMultiplier() {
        return 1.25F;
    }

    /** Especialista em combate: +25% de dano com qualquer arma de golem. */
    @Override
    public float getCombatDamageMultiplier() {
        return 1.25F;
    }

    @Override
    public boolean hasLegsSlot() {
        return true;
    }

    /** Único material até aqui com todos os 3 encaixes de coração (§3.2). */
    @Override
    public int getCoreSlotCount() {
        return 3;
    }

    @Override
    public int getMaxBrainTier() {
        return 2;
    }

    @Override
    public int getGeneratorOutput() {
        return 9;
    }

    @Override
    public float getRepairAmount(ItemStack stack) {
        if (stack.is(Items.IRON_INGOT)) return 10.0F;
        if (stack.is(Items.IRON_BLOCK)) return 30.0F;
        return 0.0F;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new RechargeAndRepairGoal(this, 1.0));
        this.goalSelector.addGoal(1, new ProgramExecutionGoal(this, 1.0));
        this.goalSelector.addGoal(2, new GolemCombatGoal(this, 1.1));
        this.goalSelector.addGoal(2, new TransportItemsGoal(this, 1.0));
        this.goalSelector.addGoal(2, new TransportFluidsGoal(this, 1.0));
        this.goalSelector.addGoal(3, new OperateStationGoal(this, 1.0));
        this.goalSelector.addGoal(2, new FarmGoal(this, 1.0));
        this.goalSelector.addGoal(2, new CollectGroundItemsGoal(this, 1.0));
        this.goalSelector.addGoal(2, new WorldBlockWorkGoal(this, 1.0));
        this.goalSelector.addGoal(2, new AnimalHusbandryGoal(this, 1.0));
        this.goalSelector.addGoal(2, new ButterflyHabitatGoal(this, 1.0));
        this.goalSelector.addGoal(2, new FieldChargeGoal(this, 1.0));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.IRON_GOLEM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.IRON_GOLEM_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.IRON_GOLEM_STEP, 0.35F, 0.9F);
    }
}
