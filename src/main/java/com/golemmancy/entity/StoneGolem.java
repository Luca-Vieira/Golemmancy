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
 * Golem de pedra (§3.1): largo, baixo e pesado — especialista em mineração e calor.
 *
 * <ul>
 *   <li><b>Imune a fogo e lava</b> (nunca sofre dano térmico).</li>
 *   <li><b>+30% mais rápido em Mineradoras</b> ({@link #getMinerSpeedMultiplier()}).</li>
 *   <li>Vida alta (30), 4 de armadura natural, carga 16, corda base 16.000 e 2 encaixes de coração.</li>
 * </ul>
 */
public class StoneGolem extends BaseGolem {
    public StoneGolem(EntityType<? extends StoneGolem> type, Level level) {
        super(type, level);
        if (!level.isClientSide) {
            setPart(PartSlot.HEAD_INDEX, new ItemStack(ModItems.STRAW_HAT.get()));
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.ARMOR, 4.0)
                .add(Attributes.MOVEMENT_SPEED, 0.21);
    }

    @Override
    protected int getBaseCarryCapacity() {
        return 16;
    }

    @Override
    protected int getBaseMaxWind() {
        return 16000;
    }

    /** Especialista em calor: completamente imune a fogo e lava. */
    @Override
    public boolean fireImmune() {
        return true;
    }

    /** Especialista em mineração: opera Mineradoras 30% mais rápido. */
    @Override
    protected float getBaseMinerSpeedMultiplier() {
        return 1.3F;
    }

    @Override
    public boolean hasLegsSlot() {
        return true;
    }

    @Override
    public int getCoreSlotCount() {
        return 2;
    }

    @Override
    public int getMaxBrainTier() {
        return 2;
    }

    @Override
    public int getGeneratorOutput() {
        return 8;
    }

    @Override
    public float getRepairAmount(ItemStack stack) {
        if (stack.is(Items.COBBLESTONE) || stack.is(Items.STONE) || stack.is(Items.COBBLED_DEEPSLATE)) return 5.0F;
        if (stack.is(Items.STONE_BRICKS) || stack.is(Items.SMOOTH_STONE) || stack.is(Items.DEEPSLATE)) return 10.0F;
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
        return SoundEvents.STONE_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.STONE_BREAK;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.STONE_STEP, 0.3F, 0.75F);
    }
}
