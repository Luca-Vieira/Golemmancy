package com.golemmancy.entity.ai;

import java.util.EnumSet;

import javax.annotation.Nullable;

import com.golemmancy.entity.BaseGolem;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * Ordem simples de transporte: vai até o baú de coleta, pega itens, leva até o baú de entrega e guarda.
 * Funciona com qualquer inventário que o NeoForge reconheça (baús, barris, máquinas de outros mods...).
 *
 * <p><b>Desempenho</b> (o mod terá muitos golems):
 * <ul>
 *   <li>O caminho é calculado uma vez por trecho, e não a cada poucos ticks. Só é refeito quando o
 *       caminho atual termina ou trava.</li>
 *   <li>O inventário só é consultado ao chegar no baú, ou a cada ~2 segundos quando o golem está ocioso.</li>
 *   <li>As consultas de golems diferentes são espalhadas no tempo, para não caírem todas no mesmo tick.</li>
 *   <li>O objetivo roda a cada 2 ticks, como a maioria das IAs do Minecraft. Por isso os tempos abaixo
 *       estão em "passos" de 2 ticks.</li>
 * </ul>
 */
public class TransportItemsGoal extends Goal {
    /** Passos ociosos entre uma olhada e outra no baú de coleta (40 passos ≈ 4 s). */
    private static final int IDLE_CHECK_INTERVAL = 40;
    /** Tempo máximo tentando chegar a um ponto antes de desistir por um tempo (200 passos ≈ 20 s). */
    private static final int MAX_TRAVEL_STEPS = 200;
    /** Intervalo mínimo entre dois cálculos de caminho (10 passos ≈ 1 s). */
    private static final int MIN_REPATH_INTERVAL = 10;

    private final BaseGolem golem;
    private final double speed;

    private int checkCooldown;
    private int repathCooldown;
    private int travelSteps;
    private int pauseSteps;
    /** O golem chegou ao baú de coleta e não havia nada para pegar. */
    private boolean sourceEmpty;
    @Nullable private BlockPos pathTarget;

    public TransportItemsGoal(BaseGolem golem, double speed) {
        this.golem = golem;
        this.speed = speed;
        // Espalha a primeira checagem: 100 golems criados juntos não olham os baús no mesmo tick.
        this.checkCooldown = golem.getRandom().nextInt(IDLE_CHECK_INTERVAL);
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!golem.hasRoute()) return false;
        if (golem.isCarrying()) return true;
        // Ordem nova: olha o baú na hora, sem esperar a vez.
        if (golem.consumeOrdersChanged()) checkCooldown = 0;
        if (--checkCooldown > 0) return false;
        checkCooldown = IDLE_CHECK_INTERVAL;
        return hasSomethingToPickUp();
    }

    @Override
    public boolean canContinueToUse() {
        return golem.hasRoute() && travelSteps < MAX_TRAVEL_STEPS && !sourceEmpty;
    }

    @Override
    public void start() {
        travelSteps = 0;
        repathCooldown = 0;
        pauseSteps = 0;
        sourceEmpty = false;
        pathTarget = null;
    }

    @Override
    public void stop() {
        golem.getNavigation().stop();
        pathTarget = null;
        if (travelSteps >= MAX_TRAVEL_STEPS) {
            // Não conseguiu chegar: espera bem mais antes de tentar de novo.
            checkCooldown = IDLE_CHECK_INTERVAL * 3;
        }
    }

    @Override
    public void tick() {
        if (pauseSteps > 0) {
            pauseSteps--;
            return;
        }

        BlockPos target = golem.isCarrying() ? golem.getDropoffPos() : golem.getPickupPos();
        if (target == null) return;

        if (golem.isNear(target)) {
            golem.getNavigation().stop();
            pathTarget = null;
            travelSteps = 0;
            golem.getLookControl().setLookAt(Vec3.atCenterOf(target));
            if (golem.isCarrying()) {
                dropOff(target);
            } else {
                pickUp(target);
            }
            return;
        }

        travelSteps++;
        if (repathCooldown > 0) repathCooldown--;

        // Só calcula um caminho novo se o destino mudou ou se o caminho atual acabou (chegou ao fim ou travou).
        boolean needsPath = !target.equals(pathTarget) || golem.getNavigation().isDone();
        if (needsPath && repathCooldown == 0) {
            repathCooldown = MIN_REPATH_INTERVAL;
            pathTarget = target;
            golem.getNavigation().moveToBlock(target, speed);
        }
    }

    private void pickUp(BlockPos pos) {
        IItemHandler inventory = inventoryAt(pos);
        if (inventory != null) {
            for (int slot = 0; slot < inventory.getSlots(); slot++) {
                if (inventory.extractItem(slot, golem.getCarryCapacity(), true).isEmpty()) continue;
                golem.setCarried(inventory.extractItem(slot, golem.getCarryCapacity(), false));
                onHandled(pos);
                return;
            }
        }
        // Nada para pegar (ou o baú sumiu): encerra e volta a olhar só de vez em quando.
        sourceEmpty = true;
    }

    private void dropOff(BlockPos pos) {
        IItemHandler inventory = inventoryAt(pos);
        if (inventory == null) {
            pauseSteps = 20;
            return;
        }
        ItemStack carried = golem.getCarried();
        ItemStack remainder = ItemHandlerHelper.insertItemStacked(inventory, carried.copy(), false);
        if (remainder.getCount() == carried.getCount()) {
            // Baú de entrega cheio: espera e tenta de novo.
            pauseSteps = 20;
            return;
        }
        golem.setCarried(remainder);
        onHandled(pos);
    }

    private void onHandled(BlockPos pos) {
        golem.swing(InteractionHand.MAIN_HAND);
        golem.level().playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.3F, 1.0F);
        pauseSteps = 5;
    }

    private boolean hasSomethingToPickUp() {
        BlockPos pos = golem.getPickupPos();
        if (pos == null) return false;
        IItemHandler inventory = inventoryAt(pos);
        if (inventory == null) return false;
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            if (!inventory.extractItem(slot, 1, true).isEmpty()) return true;
        }
        return false;
    }

    @Nullable
    private IItemHandler inventoryAt(BlockPos pos) {
        if (!golem.level().isLoaded(pos)) return null;
        return golem.level().getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
    }
}
