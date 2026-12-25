package com.golemmancy.entity;

import com.golemmancy.entity.ai.CollectGroundItemsGoal;
import com.golemmancy.entity.ai.FarmGoal;
import com.golemmancy.entity.ai.FieldChargeGoal;
import com.golemmancy.entity.ai.GolemCombatGoal;
import com.golemmancy.entity.ai.LumberGoal;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Golem de madeira: fazendas e coleta. Alto e fino, tipo tronco.
 * Nasce do chapéu de palha em cima de dois troncos empilhados.
 * <ul>
 *   <li>Com o <b>Machado</b>: derruba árvores inteiras na área dele (veja {@link LumberGoal}).</li>
 *   <li>Com o <b>Plantador</b>: cuida de uma plantação, como o golem de palha (veja {@link FarmGoal}).</li>
 * </ul>
 * Encaixes: cabeça, braços, pernas e 2 corações. Aceita todos os cérebros.
 */
public class WoodGolem extends BaseGolem {
    public WoodGolem(EntityType<? extends WoodGolem> type, Level level) {
        super(type, level);
        if (!level.isClientSide) {
            setPart(PartSlot.HEAD_INDEX, new ItemStack(ModItems.STRAW_HAT.get()));
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25);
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

    @Override
    public int getGeneratorOutput() {
        return 12;
    }

    @Override
    public float getRepairAmount(ItemStack stack) {
        if (stack.is(ItemTags.LOGS)) return 10.0F;
        if (stack.is(ItemTags.PLANKS)) return 5.0F;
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
        this.goalSelector.addGoal(2, new LumberGoal(this, 1.0));
        this.goalSelector.addGoal(2, new CollectGroundItemsGoal(this, 1.0));
        this.goalSelector.addGoal(2, new WorldBlockWorkGoal(this, 1.0));
        this.goalSelector.addGoal(2, new AnimalHusbandryGoal(this, 1.0));
        this.goalSelector.addGoal(2, new ButterflyHabitatGoal(this, 1.0));
        this.goalSelector.addGoal(2, new FieldChargeGoal(this, 1.0));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 6.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    // ---------------------------------------------------------------- sons de madeira

    @Override
    protected SoundEvent getHurtSound(DamageSource damageSource) {
        return SoundEvents.WOOD_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WOOD_BREAK;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.WOOD_STEP, 0.25F, 0.9F);
    }
}
