package com.golemmancy.entity.ai;

import java.util.EnumSet;

import com.golemmancy.entity.WoolGolem;
import com.golemmancy.entity.WoolGolem.Flight;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;

/**
 * Transporte aéreo de energia (RF) pelo Golem de Lã (§3.6 / §9.2):
 * <ul>
 *   <li>Pega RF no ponto de coleta (Upgrade de Energia num Gerador ou Porto de um Estoque de Energia);</li>
 *   <li>Voa em linha reta na altura de cruzeiro até o ponto de entrega (Upgrade de Energia ou Estoque de Energia);</li>
 *   <li><b>Cheio = parar e esperar:</b> se o destino estiver cheio ou a origem vazia, paira e checa de tempos em tempos.</li>
 * </ul>
 */
public class WoolEnergyGoal extends Goal {
    /** Intervalo de espera (em ticks) quando a origem está vazia ou o destino está cheio. */
    private static final int RETRY_INTERVAL = 40;
    /** Máximo de iterações por transferência (para drenar/encher acima do limite por chamada sem travar). */
    private static final int MAX_TRANSFER_STEPS = 16;

    private final WoolGolem golem;
    private int waitTicks;

    public WoolEnergyGoal(WoolGolem golem) {
        this.golem = golem;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return golem.hasBrain() && golem.hasEnergyRoute();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        waitTicks = 0;
    }

    @Override
    public void stop() {
        golem.hover();
    }

    @Override
    public void tick() {
        BlockPos pickup = golem.getPickupPos();
        BlockPos dropoff = golem.getDropoffPos();
        if (pickup == null || dropoff == null) {
            golem.hover();
            return;
        }
        if (golem.consumeOrdersChanged()) {
            waitTicks = 0;
        }
        if (waitTicks > 0) {
            waitTicks--;
            golem.hover();
            return;
        }

        int cruiseY = Math.max(pickup.getY(), dropoff.getY()) + 3;
        if (!golem.isCarryingEnergy()) {
            Flight flight = golem.flyTo(golem.approachPoint(pickup), cruiseY);
            if (flight == Flight.STUCK) {
                waitTicks = RETRY_INTERVAL;
                return;
            }
            if (flight != Flight.MOVING && golem.isNear(pickup)) {
                int pulled = pullEnergy(pickup);
                if (pulled > 0) {
                    golem.swing(InteractionHand.MAIN_HAND);
                    golem.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.35F, 1.5F);
                } else {
                    waitTicks = RETRY_INTERVAL;
                }
            }
        } else {
            Flight flight = golem.flyTo(golem.approachPoint(dropoff), cruiseY);
            if (flight == Flight.STUCK) {
                waitTicks = RETRY_INTERVAL;
                return;
            }
            if (flight != Flight.MOVING && golem.isNear(dropoff)) {
                int pushed = pushEnergy(dropoff);
                if (pushed > 0) {
                    golem.swing(InteractionHand.MAIN_HAND);
                    golem.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.35F, 1.1F);
                }
                if (golem.isCarryingEnergy()) {
                    // Destino cheio (ou quase cheio): para e espera abrir espaço.
                    waitTicks = RETRY_INTERVAL;
                }
            }
        }
    }

    private int pullEnergy(BlockPos pos) {
        Level level = golem.level();
        if (!level.isLoaded(pos)) return 0;
        IEnergyStorage storage = level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, null);
        if (storage == null || !storage.canExtract()) return 0;

        int room = golem.getEnergyCapacity() - golem.getCarriedEnergy();
        if (room <= 0) return 0;
        int total = 0;
        for (int i = 0; i < MAX_TRANSFER_STEPS && room > 0; i++) {
            int got = storage.extractEnergy(room, false);
            if (got <= 0) break;
            total += got;
            room -= got;
        }
        if (total > 0) {
            golem.setCarriedEnergy(golem.getCarriedEnergy() + total);
        }
        return total;
    }

    private int pushEnergy(BlockPos pos) {
        Level level = golem.level();
        if (!level.isLoaded(pos)) return 0;
        IEnergyStorage storage = level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, null);
        if (storage == null || !storage.canReceive()) return 0;

        int carried = golem.getCarriedEnergy();
        if (carried <= 0) return 0;
        int total = 0;
        for (int i = 0; i < MAX_TRANSFER_STEPS && carried > 0; i++) {
            int sent = storage.receiveEnergy(carried, false);
            if (sent <= 0) break;
            total += sent;
            carried -= sent;
        }
        if (total > 0) {
            golem.setCarriedEnergy(carried);
        }
        return total;
    }
}
