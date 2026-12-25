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
import net.minecraft.tags.ItemTags;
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
 * Golem de argila: especialista em produção e pesquisa. Humanoide médio, feito de terracota.
 * Nasce colocando o chapéu de palha sobre dois blocos de terracota (ou mais barato na Montadora).
 *
 * <ul>
 *   <li>Trabalha <b>25% mais rápido</b> operando estruturas (Fornão, Mesa Avançada, Montadora).</li>
 *   <li>Encaixes: cabeça, braços, pernas e 2 corações. Aceita todos os cérebros (até avançado).</li>
 * </ul>
 */
public class ClayGolem extends BaseGolem {
    public ClayGolem(EntityType<? extends ClayGolem> type, Level level) {
        super(type, level);
        if (!level.isClientSide) {
            setPart(PartSlot.HEAD_INDEX, new ItemStack(ModItems.STRAW_HAT.get()));
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 16.0)
                .add(Attributes.MOVEMENT_SPEED, 0.26);
    }

    @Override
    protected int getBaseCarryCapacity() {
        return 12;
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

    /** Especialista em produção: opera estruturas 25% mais rápido que os outros golems. */
    @Override
    protected float getBaseStationSpeedMultiplier() {
        return 1.25F;
    }

    @Override
    public int getGeneratorOutput() {
        return 10;
    }

    @Override
    public float getRepairAmount(ItemStack stack) {
        if (stack.is(Items.CLAY_BALL)) return 4.0F;
        if (stack.is(Items.BRICK)) return 6.0F;
        if (stack.is(ItemTags.TERRACOTTA)) return 8.0F;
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

    // ---------------------------------------------------------------- sons de argila/terracota

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.DECORATED_POT_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.DECORATED_POT_BREAK;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.STONE_STEP, 0.2F, 1.1F);
    }
}
