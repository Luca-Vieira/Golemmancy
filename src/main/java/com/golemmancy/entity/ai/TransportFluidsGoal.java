package com.golemmancy.entity.ai;

import java.util.EnumSet;

import javax.annotation.Nullable;

import com.golemmancy.entity.BaseGolem;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Transporte de líquidos para golems equipados com o <b>Tanque de Líquido</b> nos braços.
 *
 * <p><b>Regra do jogo (§2.1 — "cheio = parar e esperar"):</b>
 * <ul>
 *   <li>Nunca derrama líquidos.</li>
 *   <li>Só sai da origem se houver fluido lá e espaço compatível no destino.</li>
 *   <li>Se o destino encher no meio da viagem, para e espera abrir espaço sem desperdiçar nada.</li>
 * </ul>
 *
 * <p><b>Desempenho:</b> mesmo padrão do {@link TransportItemsGoal} — checa tanques só a cada ~4 s
 * quando ocioso (espalhado no tempo), calcula o caminho uma vez por trecho e desiste por um tempo
 * se travar.
 */
public class TransportFluidsGoal extends Goal {
    private static final int IDLE_CHECK_INTERVAL = 40;
    private static final int MAX_TRAVEL_STEPS = 200;
    private static final int MIN_REPATH_INTERVAL = 10;

    private final BaseGolem golem;
    private final double speed;

    private int checkCooldown;
    private int repathCooldown;
    private int travelSteps;
    private boolean stopCycle;
    @Nullable private BlockPos pathTarget;

    public TransportFluidsGoal(BaseGolem golem, double speed) {
        this.golem = golem;
        this.speed = speed;
        this.checkCooldown = golem.getRandom().nextInt(IDLE_CHECK_INTERVAL);
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!golem.hasRoute() || !golem.isFluidCarrier()) return false;
        if (golem.consumeOrdersChanged()) checkCooldown = 0;
        if (--checkCooldown > 0) return false;
        checkCooldown = IDLE_CHECK_INTERVAL;

        if (golem.isCarryingFluid()) {
            return canDeliverCarriedFluid();
        }
        return hasFluidToPickUp();
    }

    @Override
    public boolean canContinueToUse() {
        return golem.hasRoute() && golem.isFluidCarrier() && travelSteps < MAX_TRAVEL_STEPS && !stopCycle;
    }

    @Override
    public void start() {
        travelSteps = 0;
        repathCooldown = 0;
        stopCycle = false;
        pathTarget = null;
    }

    @Override
    public void stop() {
        golem.getNavigation().stop();
        pathTarget = null;
    }

    @Override
    public void tick() {
        BlockPos target = golem.isCarryingFluid() ? golem.getDropoffPos() : golem.getPickupPos();
        if (target == null) {
            stopCycle = true;
            return;
        }

        if (!golem.isNear(target)) {
            travelSteps++;
            if (repathCooldown > 0) repathCooldown--;
            if (!target.equals(pathTarget) || (golem.getNavigation().isDone() && repathCooldown == 0)) {
                pathTarget = target;
                repathCooldown = MIN_REPATH_INTERVAL;
                golem.getNavigation().moveToBlock(target, speed);
            }
            return;
        }

        golem.getNavigation().stop();
        golem.getLookControl().setLookAt(Vec3.atCenterOf(target));
        pathTarget = null;
        travelSteps = 0;

        if (golem.isCarryingFluid()) {
            deliverFluid(target);
        } else {
            pickUpFluid(target);
        }
    }

    private void pickUpFluid(BlockPos pickupPos) {
        IFluidHandler source = fluidHandlerAt(golem.level(), pickupPos);
        IFluidHandler dest = golem.getDropoffPos() == null ? null : fluidHandlerAt(golem.level(), golem.getDropoffPos());
        if (source == null || dest == null) {
            stopCycle = true;
            return;
        }
        int capacity = golem.getFluidCapacity();
        FluidStack available = source.drain(capacity, IFluidHandler.FluidAction.SIMULATE);
        if (available.isEmpty()) {
            stopCycle = true;
            return;
        }
        int space = dest.fill(available, IFluidHandler.FluidAction.SIMULATE);
        if (space <= 0) {
            stopCycle = true;
            return;
        }
        FluidStack drained = source.drain(available.copyWithAmount(Math.min(capacity, space)), IFluidHandler.FluidAction.EXECUTE);
        if (drained.isEmpty()) {
            stopCycle = true;
            return;
        }
        golem.setCarriedFluid(drained);
        golem.swing(InteractionHand.MAIN_HAND);
        golem.level().playSound(null, pickupPos, SoundEvents.BUCKET_FILL, SoundSource.NEUTRAL, 0.5F, 1.15F);
    }

    private void deliverFluid(BlockPos dropoffPos) {
        FluidStack carried = golem.getCarriedFluid();
        if (carried.isEmpty()) {
            stopCycle = true;
            return;
        }
        IFluidHandler dest = fluidHandlerAt(golem.level(), dropoffPos);
        if (dest == null) {
            stopCycle = true;
            return;
        }
        int filled = dest.fill(carried, IFluidHandler.FluidAction.EXECUTE);
        if (filled <= 0) {
            // Destino cheio: para e espera sem derramar.
            stopCycle = true;
            return;
        }
        int remaining = carried.getAmount() - filled;
        golem.setCarriedFluid(remaining > 0 ? carried.copyWithAmount(remaining) : FluidStack.EMPTY);
        golem.swing(InteractionHand.MAIN_HAND);
        golem.level().playSound(null, dropoffPos, SoundEvents.BUCKET_EMPTY, SoundSource.NEUTRAL, 0.5F, 1.1F);
        // Se terminou a entrega e ainda tem fluido para buscar, continua sem esperar cooldown.
        if (remaining > 0 || !hasFluidToPickUp()) {
            stopCycle = true;
        }
    }

    private boolean canDeliverCarriedFluid() {
        BlockPos dropoff = golem.getDropoffPos();
        if (dropoff == null) return false;
        IFluidHandler dest = fluidHandlerAt(golem.level(), dropoff);
        if (dest == null) return false;
        return dest.fill(golem.getCarriedFluid(), IFluidHandler.FluidAction.SIMULATE) > 0;
    }

    private boolean hasFluidToPickUp() {
        BlockPos pickup = golem.getPickupPos();
        BlockPos dropoff = golem.getDropoffPos();
        if (pickup == null || dropoff == null) return false;
        IFluidHandler source = fluidHandlerAt(golem.level(), pickup);
        IFluidHandler dest = fluidHandlerAt(golem.level(), dropoff);
        if (source == null || dest == null) return false;
        FluidStack available = source.drain(golem.getFluidCapacity(), IFluidHandler.FluidAction.SIMULATE);
        if (available.isEmpty()) return false;
        return dest.fill(available, IFluidHandler.FluidAction.SIMULATE) > 0;
    }

    /** Consulta primeiro sem lado (Portos de Golem das estruturas) e depois por cima (tanques de outros mods). */
    @Nullable
    public static IFluidHandler fluidHandlerAt(Level level, BlockPos pos) {
        if (!level.isLoaded(pos)) return null;
        IFluidHandler direct = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, null);
        if (direct != null) return direct;
        return level.getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.UP);
    }
}
