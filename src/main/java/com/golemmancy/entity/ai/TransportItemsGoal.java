package com.golemmancy.entity.ai;

import java.util.EnumSet;

import javax.annotation.Nullable;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.logistics.PointFilter;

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
 * <p><b>Transporte inteligente ("cheio = parar e esperar"):</b>
 * <ul>
 *   <li>O golem só pega o que <b>o destino aceita</b> e só <b>quanto cabe</b> lá. Ex.: um Fornão que faz
 *       ferro só recebe minério de ferro e combustível; o golem nem pega a pedra do baú.</li>
 *   <li>Destino cheio: o golem não sai buscando; fica parado esperando abrir espaço.</li>
 *   <li>Respeita os filtros dos dois pontos (lista e quantidade).</li>
 *   <li>Se a ordem mudar e o que ele carrega não servir mais para o destino, ele devolve à origem.</li>
 * </ul>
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
        // Na plantação, no corte de árvores, no carregador de campo e no transporte de líquidos, o golem tem outro papel.
        if (!golem.hasRoute() || golem.isFarmer() || golem.isLumberjack() || golem.isFieldCharger() || golem.isFluidCarrier()) return false;
        if (golem.isCarrying()) return true;
        // Ordem nova: olha o baú na hora, sem esperar a vez.
        if (golem.consumeOrdersChanged()) checkCooldown = 0;
        if (--checkCooldown > 0) return false;
        checkCooldown = IDLE_CHECK_INTERVAL;
        return hasSomethingToPickUp();
    }

    @Override
    public boolean canContinueToUse() {
        return golem.hasRoute() && !golem.isFarmer() && !golem.isLumberjack() && !golem.isFieldCharger() && !golem.isFluidCarrier()
                && travelSteps < MAX_TRAVEL_STEPS && !sourceEmpty;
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

        boolean returning = golem.isCarrying() && !fitsDropoffFilter(golem.getCarried());
        BlockPos target = golem.isCarrying() && !returning ? golem.getDropoffPos() : golem.getPickupPos();
        if (target == null) return;

        if (golem.isNear(target)) {
            golem.getNavigation().stop();
            pathTarget = null;
            travelSteps = 0;
            golem.getLookControl().setLookAt(Vec3.atCenterOf(target));
            if (returning) {
                giveBack(target);
            } else if (golem.isCarrying()) {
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
        IItemHandler source = inventoryAt(pos);
        BlockPos dropoff = golem.getDropoffPos();
        IItemHandler target = dropoff == null ? null : inventoryAt(dropoff);
        if (source != null && target != null) {
            Pick pick = findPick(source, target);
            if (pick != null) {
                ItemStack taken = source.extractItem(pick.slot(), pick.count(), false);
                if (!taken.isEmpty()) {
                    golem.setCarried(taken);
                    onHandled(pos);
                    return;
                }
            }
        }
        // Nada que o destino aceite (ou o destino está cheio): encerra e volta a olhar só de vez em quando.
        sourceEmpty = true;
    }

    private void dropOff(BlockPos pos) {
        IItemHandler inventory = inventoryAt(pos);
        if (inventory == null) {
            pauseSteps = 20;
            return;
        }
        ItemStack carried = golem.getCarried();
        // "Manter X no destino": só entrega até completar X.
        int room = roomAtDropoff(inventory, carried);
        ItemStack toInsert = carried.copyWithCount(Math.min(carried.getCount(), room));
        ItemStack remainder = toInsert.isEmpty() ? toInsert : ItemHandlerHelper.insertItemStacked(inventory, toInsert, false);
        int inserted = toInsert.getCount() - remainder.getCount();
        if (inserted <= 0) {
            // Destino cheio: cheio = parar e esperar.
            pauseSteps = 20;
            return;
        }
        golem.setCarried(carried.copyWithCount(carried.getCount() - inserted));
        onHandled(pos);
    }

    /** O que o golem carrega não serve mais para o destino: devolve na origem. */
    private void giveBack(BlockPos pos) {
        IItemHandler inventory = inventoryAt(pos);
        if (inventory == null) {
            pauseSteps = 20;
            return;
        }
        ItemStack carried = golem.getCarried();
        ItemStack remainder = ItemHandlerHelper.insertItemStacked(inventory, carried.copy(), false);
        if (remainder.getCount() == carried.getCount()) {
            pauseSteps = 20;
            return;
        }
        golem.setCarried(remainder);
        onHandled(pos);
    }

    private boolean fitsDropoffFilter(ItemStack stack) {
        return golem.getFilter(true).matches(stack, golem.getFilterSize());
    }

    /** Quanto deste item ainda pode ir ao destino, pelo filtro "manter X no destino". */
    private int roomAtDropoff(IItemHandler target, ItemStack stack) {
        PointFilter filter = golem.getFilter(true);
        if (filter.amountMode() != PointFilter.Amount.KEEP) return Integer.MAX_VALUE;
        return Math.max(0, filter.amount() - PointFilter.count(target, stack));
    }

    /** Um espaço da origem e quanto pegar dele. */
    private record Pick(int slot, int count) {}

    /**
     * Escolhe o que pegar: o primeiro item da origem que passa pelos filtros dos dois pontos e que o
     * destino aceita agora, na quantidade que cabe. Nulo = nada a fazer (origem vazia ou destino cheio).
     */
    @Nullable
    private Pick findPick(IItemHandler source, IItemHandler target) {
        PointFilter pickupFilter = golem.getFilter(false);
        PointFilter dropoffFilter = golem.getFilter(true);
        int filterSize = golem.getFilterSize();
        for (int slot = 0; slot < source.getSlots(); slot++) {
            ItemStack available = source.extractItem(slot, golem.getCarryCapacity(), true);
            if (available.isEmpty()) continue;
            if (!pickupFilter.matches(available, filterSize) || !dropoffFilter.matches(available, filterSize)) continue;

            int want = Math.min(available.getCount(), Math.min(pickupFilter.perTripLimit(), dropoffFilter.perTripLimit()));
            if (pickupFilter.amountMode() == PointFilter.Amount.KEEP) {
                // "Deixar X na origem".
                want = Math.min(want, PointFilter.count(source, available) - pickupFilter.amount());
            }
            want = Math.min(want, roomAtDropoff(target, available));
            if (want <= 0) continue;
            // Quanto cabe no destino agora (máquinas só aceitam o que conseguem usar).
            ItemStack remainder = ItemHandlerHelper.insertItemStacked(target, available.copyWithCount(want), true);
            int fits = want - remainder.getCount();
            if (fits > 0) return new Pick(slot, fits);
        }
        return null;
    }

    private void onHandled(BlockPos pos) {
        golem.swing(InteractionHand.MAIN_HAND);
        golem.level().playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.3F, 1.0F);
        pauseSteps = 5;
    }

    private boolean hasSomethingToPickUp() {
        BlockPos pickup = golem.getPickupPos();
        BlockPos dropoff = golem.getDropoffPos();
        if (pickup == null || dropoff == null) return false;
        IItemHandler source = inventoryAt(pickup);
        IItemHandler target = inventoryAt(dropoff);
        return source != null && target != null && findPick(source, target) != null;
    }

    @Nullable
    private IItemHandler inventoryAt(BlockPos pos) {
        if (!golem.level().isLoaded(pos)) return null;
        return golem.level().getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
    }
}
