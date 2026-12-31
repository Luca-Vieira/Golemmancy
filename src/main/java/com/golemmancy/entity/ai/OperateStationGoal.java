package com.golemmancy.entity.ai;

import java.util.EnumSet;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.structure.StationControllerBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import com.golemmancy.structure.StationControllerBlock;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/**
 * Operador de estrutura: o golem vai até o posto (o bloco na frente do controlador) e fica lá,
 * olhando para a máquina. A estrutura confere sozinha se ele está no posto.
 *
 * <p><b>Desempenho:</b> parado no posto, o golem entra no modo descanso (quase não custa nada).
 * O caminho até o posto só é recalculado se o anterior acabou.
 */
public class OperateStationGoal extends Goal {
    /** Distância (ao quadrado) do centro do posto em que o golem já se considera no lugar. */
    private static final double AT_SPOT_SQR = 0.8 * 0.8;
    /** Distância (ao quadrado) do posto em que o golem já pula para dentro da estrutura. */
    private static final double DOCK_RANGE_SQR = 1.6 * 1.6;
    /** Passos (de 2 ticks) entre um cálculo de caminho e outro. */
    private static final int REPATH_INTERVAL = 20;

    private final BaseGolem golem;
    private final double speed;
    private int repathCooldown;
    private int checkCooldown;
    /** Passos entre uma conferida e outra se o golem ainda é o operador (20 passos ≈ 2 s). */
    private static final int CHECK_INTERVAL = 20;

    public OperateStationGoal(BaseGolem golem, double speed) {
        this.golem = golem;
        this.speed = speed;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return golem.getStationPos() != null;
    }

    @Override
    public boolean canContinueToUse() {
        return golem.getStationPos() != null;
    }

    @Override
    public void start() {
        repathCooldown = 0;
        checkCooldown = 0;
    }

    @Override
    public void stop() {
        golem.getNavigation().stop();
        golem.setRunningWheel(false);
        golem.setWorkAnimation(com.golemmancy.entity.GolemWorkAnimation.NONE);
        golem.undock();
    }

    @Override
    public void tick() {
        BlockPos station = golem.getStationPos();
        if (station == null || !golem.level().isLoaded(station)) return;
        StationControllerBlockEntity controller = golem.level().getBlockEntity(station) instanceof StationControllerBlockEntity c ? c : null;
        // Uma estrutura tem um operador só. Se o controlador sumiu ou outro golem assumiu, larga o posto.
        if (--checkCooldown <= 0) {
            checkCooldown = CHECK_INTERVAL;
            if (controller == null || !controller.isOperator(golem)) {
                golem.setStationPos(null);
                return;
            }
        }
        BlockPos spot = controller != null ? controller.getOperatorSpot() : station;
        Vec3 spotCenter = Vec3.atBottomCenterOf(spot);
        BlockPos dock = controller != null ? controller.getDockSpot() : null;
        if (dock != null && !golem.isInDock() && !golem.canDockAt(dock)) dock = null;
        if (dock != null && golem.isInDock()) {
            // Lá dentro (na roda do Gerador): fica virado para a frente da estrutura.
            golem.holdDock();
            if (golem.isDocked()) faceFront(golem, controller);
            return;
        }

        if (repathCooldown > 0) repathCooldown--;
        // O caminho do jogo para a ~1 bloco do alvo: perto assim já dá para pular para dentro da roda.
        if (dock != null && golem.position().distanceToSqr(spotCenter) <= DOCK_RANGE_SQR) {
            golem.dockAt(dock, spot);
            return;
        }
        if (golem.position().distanceToSqr(spotCenter) > AT_SPOT_SQR) {
            golem.setWorkAnimation(com.golemmancy.entity.GolemWorkAnimation.NONE);
            if (golem.getNavigation().isDone() && repathCooldown == 0) {
                repathCooldown = REPATH_INTERVAL;
                golem.getNavigation().moveTo(spotCenter.x, spotCenter.y, spotCenter.z, speed);
            }
            return;
        }
        if (!golem.getNavigation().isDone()) golem.getNavigation().stop();
        golem.getLookControl().setLookAt(Vec3.atCenterOf(station));
        // No posto: faz a animação que a estrutura pede (nos dados) enquanto ela trabalha (bloco aceso).
        var definition = controller != null && controller.isLitForAnimation() ? controller.getDefinition() : null;
        golem.setWorkAnimation(definition != null ? definition.operatorAnimation() : com.golemmancy.entity.GolemWorkAnimation.NONE);
    }

    /** Vira o golem para a frente da estrutura (corpo e cabeça), como quem corre na roda. */
    static void faceFront(BaseGolem golem, StationControllerBlockEntity controller) {
        BlockState state = controller.getBlockState();
        if (!state.hasProperty(StationControllerBlock.FACING)) return;
        float yaw = state.getValue(StationControllerBlock.FACING).toYRot();
        golem.setYRot(yaw);
        golem.setYBodyRot(yaw);
        golem.setYHeadRot(yaw);
    }
}
