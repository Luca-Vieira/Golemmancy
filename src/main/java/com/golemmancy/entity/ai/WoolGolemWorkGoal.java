package com.golemmancy.entity.ai;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

import javax.annotation.Nullable;

import com.golemmancy.entity.WoolGolem;
import com.golemmancy.entity.WoolGolem.Flight;
import com.golemmancy.entity.WoolGolem.Phase;
import com.golemmancy.storage.ConnectorBlock;
import com.golemmancy.storage.DeliveryInterfaceBlockEntity;
import com.golemmancy.storage.ItemKey;
import com.golemmancy.storage.StorageInterfaceBlockEntity;
import com.golemmancy.storage.StorageInterfaceBlockEntity.Job;
import com.golemmancy.storage.StorageInterfaceBlockEntity.Kind;
import com.golemmancy.storage.StorageInterfaceBlockEntity.StoragePoint;
import com.golemmancy.storage.StorageUtil;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * O serviço do golem de lã, como uma sequência de fases (veja {@link Phase}):
 * <ul>
 *   <li><b>Buscar:</b> conector → pega o pedido → interface → deixa na saída.</li>
 *   <li><b>Guardar:</b> interface → pega da entrada → conector escolhido (D60) → guarda.
 *       Se não couber, tenta outro inventário; se nenhum tiver espaço, devolve à entrada.</li>
 * </ul>
 * Sem serviço, espera parado no ar acima da interface e pergunta por trabalho a cada {@link #ASK_INTERVAL} ticks.
 *
 * <p>Cada serviço fica reservado na interface enquanto o golem trabalha (veja
 * {@link StorageInterfaceBlockEntity#claimJob}): vários golems na mesma rede dividem o trabalho.
 */
public class WoolGolemWorkGoal extends Goal {
    private static final int ASK_INTERVAL = 20;
    /** De quanto em quanto tempo tenta de novo quando a saída (ou a entrada) está cheia. */
    private static final int RETRY_INTERVAL = 20;

    private final WoolGolem golem;
    private int waitTicks;
    private boolean parked;
    /** Inventários que já recusaram a carga atual (para tentar outro). */
    private final Set<BlockPos> refused = new HashSet<>();

    public WoolGolemWorkGoal(WoolGolem golem) {
        this.golem = golem;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return golem.hasBrain() && golem.getNetworkPos() != null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void stop() {
        golem.hover();
    }

    @Override
    public void tick() {
        StorageInterfaceBlockEntity network = golem.getNetwork();
        if (network == null) {
            golem.hover();
            return;
        }
        if (waitTicks > 0) waitTicks--;
        // Mundo recarregado no meio de um serviço: a interface não lembra a reserva; o golem lembra.
        if (golem.getPhase() != Phase.IDLE && !network.hasJob(golem.getUUID())) {
            network.restoreJob(golem.getUUID(), currentJob());
        }
        switch (golem.getPhase()) {
            case IDLE -> idle(network);
            case FETCH -> fetch(network);
            case DELIVER -> deliver(network, false);
            case RETURN -> deliver(network, true);
            case PICK_UP -> pickUp(network);
            case STORE -> store(network);
        }
    }

    // ---------------------------------------------------------------- fases

    private void idle(StorageInterfaceBlockEntity network) {
        if (golem.isCarrying()) {
            // Voltou de um carregamento do mundo carregando algo, sem serviço: guarda.
            refused.clear();
            chooseStorage(network);
            return;
        }
        // Não deu para chegar no lugar de espera (um teto, por exemplo): estaciona onde está.
        if (parked) golem.hover();
        else if (golem.flyTo(idleSpot(network), network.getCruiseY()) == Flight.STUCK) parked = true;
        if ((golem.tickCount + golem.getId()) % ASK_INTERVAL != 0) return;
        Job job = network.claimJob(golem.getUUID(), golem.getCarryCapacity(), golem.position());
        if (job == null) return;
        parked = false;
        if (job.kind() == Kind.FETCH) {
            golem.setJob(Phase.FETCH, job.item(), job.connector(), job.inventory(), -1, job.craft(), job.deliveryPos());
        } else {
            golem.setJob(Phase.PICK_UP, job.item(), null, null, job.slot(), false, job.deliveryPos());
        }
    }

    private void fetch(StorageInterfaceBlockEntity network) {
        BlockPos connector = golem.getJobConnector();
        BlockPos inventory = golem.getJobInventory();
        ItemStack wanted = golem.getJobItem();
        if (connector == null || inventory == null || wanted.isEmpty()) {
            giveUp(network);
            return;
        }
        Flight flight = golem.flyTo(approach(connector), network.getCruiseY());
        if (flight == Flight.STUCK) {
            giveUp(network);
            return;
        }
        if (!reached(flight, connector)) return;
        IItemHandler handler = network.handlerAt(inventory);
        ItemStack taken = handler == null ? ItemStack.EMPTY
                : StorageUtil.extract(handler, ItemKey.of(wanted), wanted.getCount(), false);
        // O que faltou volta para a fila de pedidos (outro inventário pode ter).
        boolean craft = golem.isJobCraft();
        BlockPos deliveryPos = golem.getJobDelivery();
        if (deliveryPos == null) {
            network.returnToRequests(wanted, wanted.getCount() - taken.getCount(), craft);
        }
        if (taken.isEmpty()) {
            network.finishJob(golem.getUUID());
            golem.setPhase(Phase.IDLE);
            return;
        }
        golem.setCarried(taken);
        golem.swing(InteractionHand.MAIN_HAND);
        golem.setJob(Phase.DELIVER, ItemStack.EMPTY, null, null, -1, craft, deliveryPos);
        network.restoreJob(golem.getUUID(), currentJob()); // a reserva no baú de origem acabou
    }

    /** Leva a carga para a interface (ou Interface de Entrega): pedidos na saída; sobras (RETURN) na entrada. */
    private void deliver(StorageInterfaceBlockEntity network, boolean toInput) {
        if (!golem.isCarrying()) {
            network.finishJob(golem.getUUID());
            golem.setPhase(Phase.IDLE);
            return;
        }
        BlockPos deliveryPos = golem.getJobDelivery();
        DeliveryInterfaceBlockEntity delivery = deliveryPos != null && golem.level().getBlockEntity(deliveryPos) instanceof DeliveryInterfaceBlockEntity d
                ? d : null;
        BlockPos destPos = delivery != null ? deliveryPos : network.getBlockPos();
        Flight flight = golem.flyTo(golem.approachPoint(destPos), network.getCruiseY());
        if (!reached(flight, destPos) || waitTicks > 0) return;
        ItemStack carried = golem.getCarried();
        ItemStack rest;
        if (delivery != null) {
            rest = toInput ? delivery.returnToInput(carried) : delivery.deliver(carried);
        } else {
            rest = toInput ? network.returnToInput(carried) : network.deliver(carried, golem.isJobCraft());
        }
        if (rest.getCount() != carried.getCount()) golem.swing(InteractionHand.MAIN_HAND);
        golem.setCarried(rest);
        if (rest.isEmpty()) {
            network.finishJob(golem.getUUID());
            golem.setPhase(Phase.IDLE);
        } else {
            waitTicks = RETRY_INTERVAL; // cheia: espera o jogador tirar
        }
    }

    private void pickUp(StorageInterfaceBlockEntity network) {
        BlockPos deliveryPos = golem.getJobDelivery();
        DeliveryInterfaceBlockEntity delivery = deliveryPos != null && golem.level().getBlockEntity(deliveryPos) instanceof DeliveryInterfaceBlockEntity d
                ? d : null;
        BlockPos srcPos = delivery != null ? deliveryPos : network.getBlockPos();
        Flight flight = golem.flyTo(golem.approachPoint(srcPos), network.getCruiseY());
        if (!reached(flight, srcPos)) return;
        int slot = golem.getJobSlot();
        int amount = slot < 0 ? 0 : Math.min(golem.getJobItem().getCount(), golem.getCarryCapacity());
        ItemStack taken = delivery != null ? delivery.takeFromInput(slot, amount) : network.takeFromInput(slot, amount);
        if (taken.isEmpty()) {
            network.finishJob(golem.getUUID());
            golem.setPhase(Phase.IDLE);
            return;
        }
        golem.setCarried(taken);
        golem.swing(InteractionHand.MAIN_HAND);
        refused.clear();
        chooseStorage(network);
        network.restoreJob(golem.getUUID(), currentJob()); // o espaço da entrada já foi esvaziado
    }

    private void store(StorageInterfaceBlockEntity network) {
        BlockPos connector = golem.getJobConnector();
        BlockPos inventory = golem.getJobInventory();
        if (!golem.isCarrying()) {
            network.finishJob(golem.getUUID());
            golem.setPhase(Phase.IDLE);
            return;
        }
        if (connector == null || inventory == null) {
            chooseStorage(network);
            return;
        }
        Flight flight = golem.flyTo(approach(connector), network.getCruiseY());
        if (flight == Flight.STUCK) {
            refused.add(inventory);
            chooseStorage(network);
            return;
        }
        if (!reached(flight, connector)) return;
        IItemHandler handler = network.handlerAt(inventory);
        ItemStack carried = golem.getCarried();
        ItemStack rest = handler == null ? carried : StorageUtil.insert(handler, carried, false);
        if (rest.getCount() != carried.getCount()) {
            golem.swing(InteractionHand.MAIN_HAND);
            golem.playSound(SoundEvents.WOOL_PLACE, 0.4F, 1.4F);
        }
        golem.setCarried(rest);
        if (rest.isEmpty()) {
            network.finishJob(golem.getUUID());
            golem.setPhase(Phase.IDLE);
            return;
        }
        refused.add(inventory);
        chooseStorage(network);
    }

    /** Escolhe onde guardar a carga; se nenhum lugar tiver espaço, devolve à entrada da interface. */
    private void chooseStorage(StorageInterfaceBlockEntity network) {
        StoragePoint target = network.findDepositTarget(golem.getCarried(), refused);
        if (target == null) {
            golem.setJob(Phase.RETURN, ItemStack.EMPTY, null, null);
        } else {
            golem.setJob(Phase.STORE, ItemStack.EMPTY, target.connector(), target.inventory());
        }
    }

    private void giveUp(StorageInterfaceBlockEntity network) {
        ItemStack wanted = golem.getJobItem();
        if (golem.getPhase() == Phase.FETCH && !wanted.isEmpty() && golem.getJobDelivery() == null) {
            network.returnToRequests(wanted, wanted.getCount(), golem.isJobCraft());
        }
        network.finishJob(golem.getUUID());
        golem.setPhase(Phase.IDLE);
    }

    // ---------------------------------------------------------------- ajuda

    /** O serviço atual, como reserva na interface. */
    private Job currentJob() {
        return switch (golem.getPhase()) {
            case FETCH -> new Job(Kind.FETCH, golem.getJobItem(), golem.getJobConnector(), golem.getJobInventory(), -1,
                    golem.isJobCraft(), golem.getJobDelivery());
            case DELIVER -> new Job(Kind.FETCH, golem.getCarried(), null, null, -1,
                    golem.isJobCraft(), golem.getJobDelivery());
            case PICK_UP -> new Job(Kind.DEPOSIT, golem.getJobItem(), null, null,
                    golem.getJobSlot(), false, golem.getJobDelivery());
            // Já tirou da entrada: só aparece na fila (espaço -1 não reserva nada).
            default -> new Job(Kind.DEPOSIT, golem.getCarried(), null, null, -1, false, golem.getJobDelivery());
        };
    }

    /** Chega no conector pela frente dele (o lado oposto ao bloco em que está grudado). */
    private Vec3 approach(BlockPos connector) {
        BlockState state = golem.level().getBlockState(connector);
        Direction front = state.hasProperty(ConnectorBlock.FACING) ? state.getValue(ConnectorBlock.FACING) : null;
        return golem.approachPoint(connector, front);
    }

    /**
     * O golem chegou (ou parou perto o bastante) e alcança o bloco? Só assim mexe nele: nada de pegar
     * itens de longe.
     */
    private boolean reached(Flight flight, BlockPos block) {
        return flight != Flight.MOVING && golem.isNear(block);
    }

    /** Onde esperar: acima da interface, na altura de cruzeiro (cada golem num ponto de uma roda). */
    @Nullable
    private Vec3 idleSpot(StorageInterfaceBlockEntity network) {
        BlockPos pos = network.getBlockPos();
        double angle = (golem.getId() % 8) * (Math.PI / 4.0);
        return new Vec3(pos.getX() + 0.5 + Math.cos(angle) * 1.5, network.getCruiseY(), pos.getZ() + 0.5 + Math.sin(angle) * 1.5);
    }
}
