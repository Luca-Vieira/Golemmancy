package com.golemmancy.entity.ai;

import java.util.EnumSet;
import java.util.List;

import javax.annotation.Nullable;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.logistics.DistributionMode;
import com.golemmancy.program.GolemProgram;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * Executa a sequência da Programação Avançada (§4.7 — Cérebro Avançado):
 * troca peças no Armário de Peças, avalia as 16 condições das Runas, move entre pontos específicos
 * (Coleta #N, Entrega #N, Waypoints #N), interage com mecanismos (alavancas/botões/portas),
 * alterna modos de distribuição, recarrega e abre janelas de trabalho para as demais IAs.
 *
 * <p><b>Desempenho:</b> custo zero para golems sem programa ativo (sai na 1ª linha de {@link #canUse}).
 */
public class ProgramExecutionGoal extends Goal {
    private static final int MIN_REPATH_INTERVAL = 10;
    private static final int MAX_TRAVEL_STEPS = 220;

    private final BaseGolem golem;
    private final double speed;

    private int repathCooldown;
    private int travelSteps;
    private int waitTicks;
    private int retryCooldown;
    private int waypointCursor;
    @Nullable private BlockPos pathTarget;
    private boolean finishedCurrentAction;

    public ProgramExecutionGoal(BaseGolem golem, double speed) {
        this.golem = golem;
        this.speed = speed;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!golem.hasActiveProgram() || golem.isRemoteControlled()) return false;
        long now = golem.level().getGameTime();
        if (golem.isProgramWorkWindowActive(now)) return false;
        if (golem.consumeProgramWorkWindowExpired(now)) {
            golem.getProgram().advanceStep();
        }
        if (retryCooldown > 0) {
            retryCooldown--;
            return false;
        }
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return golem.hasActiveProgram() && !golem.isRemoteControlled()
                && !finishedCurrentAction
                && !golem.isProgramWorkWindowActive(golem.level().getGameTime())
                && travelSteps < MAX_TRAVEL_STEPS;
    }

    @Override
    public void start() {
        repathCooldown = 0;
        travelSteps = 0;
        waitTicks = 0;
        waypointCursor = 0;
        pathTarget = null;
        finishedCurrentAction = false;
    }

    @Override
    public void stop() {
        golem.getNavigation().stop();
        pathTarget = null;
        if (travelSteps >= MAX_TRAVEL_STEPS) {
            retryCooldown = 40;
        }
    }

    @Override
    public void tick() {
        GolemProgram program = golem.getProgram();
        if (program.steps().isEmpty()) {
            finishedCurrentAction = true;
            return;
        }

        // No modo Runas, pula passos cuja condição lógica seja falsa (no máx. 1 volta inteira).
        int checked = 0;
        GolemProgram.Step step = program.steps().get(program.currentStep());
        while (!program.evaluateCondition(golem, step)) {
            program.advanceStep();
            checked++;
            if (checked >= program.steps().size()) {
                retryCooldown = 20;
                finishedCurrentAction = true;
                return;
            }
            step = program.steps().get(program.currentStep());
        }

        switch (step.action()) {
            case JUMP_START -> {
                program.setCurrentStep(0);
                finishedCurrentAction = true;
            }
            case WORK_AREA, TRANSPORT, COLLECT_GROUND, OPERATE_STATION, PATROL_COMBAT -> {
                // Para operar estrutura, caminha até ela antes de liberar a janela (se ainda estiver longe).
                if (step.action() == GolemProgram.StepAction.OPERATE_STATION) {
                    BlockPos st = golem.getStationPos();
                    if (st != null && !moveNear(st)) return;
                }
                long durationTicks = Math.max(20L, step.durationSeconds() * 20L);
                golem.startProgramWorkWindow(golem.level().getGameTime() + durationTicks);
                finishedCurrentAction = true;
            }
            case WAIT -> {
                golem.getNavigation().stop();
                int targetTicks = Math.max(20, step.durationSeconds() * 20);
                if (++waitTicks >= targetTicks) {
                    waitTicks = 0;
                    program.advanceStep();
                    finishedCurrentAction = true;
                }
            }
            case EQUIP_ARM -> tickEquipArm(program, step);
            case STORE_ARM -> tickStoreArm(program);
            case MOVE_TO_PICKUP -> tickMoveTo(program, GolemProgram.resolvePos(golem.getPickupPositions(), step.targetIndex()));
            case MOVE_TO_DROPOFF -> tickMoveTo(program, GolemProgram.resolvePos(golem.getDropoffPositions(), step.targetIndex()));
            case MOVE_TO_WAYPOINT -> tickMoveTo(program, GolemProgram.resolvePos(golem.getWaypoints(), step.targetIndex()));
            case FOLLOW_WAYPOINTS -> tickFollowWaypoints(program);
            case RECHARGE_SELF -> tickRechargeSelf(program);
            case SELECT_DISTRIBUTION -> {
                golem.setDistributionMode(DistributionMode.byId(step.targetIndex()));
                program.advanceStep();
                finishedCurrentAction = true;
            }
            case INTERACT_WAYPOINT -> tickInteractWaypoint(program, step);
        }
    }

    private void tickFollowWaypoints(GolemProgram program) {
        List<BlockPos> waypoints = golem.getWaypoints();
        if (waypoints.isEmpty() || waypointCursor >= waypoints.size()) {
            waypointCursor = 0;
            program.advanceStep();
            finishedCurrentAction = true;
            return;
        }
        if (moveNear(waypoints.get(waypointCursor))) {
            waypointCursor++;
            if (waypointCursor >= waypoints.size()) {
                waypointCursor = 0;
                program.advanceStep();
                finishedCurrentAction = true;
            }
        }
    }

    private void tickRechargeSelf(GolemProgram program) {
        BlockPos charger = golem.getChargerPos();
        if (charger == null || golem.getWindPercent() >= 95) {
            program.advanceStep();
            finishedCurrentAction = true;
            return;
        }
        if (moveNear(charger)) {
            // Aguarda no carregador até recarregar >= 95% (RechargeAndRepairGoal / estação cuida da carga).
            if (++waitTicks >= 40) {
                waitTicks = 0;
                golem.startProgramWorkWindow(golem.level().getGameTime() + 60L);
                finishedCurrentAction = true;
            }
        }
    }

    private void tickInteractWaypoint(GolemProgram program, GolemProgram.Step step) {
        BlockPos target = GolemProgram.resolvePos(golem.getWaypoints(), step.targetIndex());
        if (target == null) {
            program.advanceStep();
            finishedCurrentAction = true;
            return;
        }
        if (!moveNear(target)) return;
        toggleInteractiveBlock(golem.level(), target);
        golem.swing(InteractionHand.MAIN_HAND);
        program.advanceStep();
        finishedCurrentAction = true;
    }

    /** Aciona alavanca, botão, porta, portão ou alçapão na posição (ou 1 bloco acima) sem precisar de jogador. */
    private static void toggleInteractiveBlock(Level level, BlockPos pos) {
        for (BlockPos candidate : new BlockPos[]{pos, pos.above()}) {
            BlockState state = level.getBlockState(candidate);
            if (state.getBlock() instanceof LeverBlock lever) {
                lever.pull(state, level, candidate, null);
                level.playSound(null, candidate, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.5F, 0.9F);
                return;
            }
            if (state.getBlock() instanceof ButtonBlock button) {
                button.press(state, level, candidate, null);
                return;
            }
            if (state.getBlock() instanceof DoorBlock door) {
                door.setOpen(null, level, state, candidate, !door.isOpen(state));
                return;
            }
            if (state.getBlock() instanceof FenceGateBlock && state.hasProperty(FenceGateBlock.OPEN)) {
                boolean open = !state.getValue(FenceGateBlock.OPEN);
                level.setBlock(candidate, state.setValue(FenceGateBlock.OPEN, open), 10);
                level.playSound(null, candidate,
                        open ? SoundEvents.FENCE_GATE_OPEN : SoundEvents.FENCE_GATE_CLOSE, SoundSource.BLOCKS, 0.7F, 1.0F);
                return;
            }
            if (state.getBlock() instanceof TrapDoorBlock && state.hasProperty(TrapDoorBlock.OPEN)) {
                boolean open = !state.getValue(TrapDoorBlock.OPEN);
                level.setBlock(candidate, state.setValue(TrapDoorBlock.OPEN, open), 2);
                level.playSound(null, candidate,
                        open ? SoundEvents.WOODEN_TRAPDOOR_OPEN : SoundEvents.WOODEN_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 0.7F, 1.0F);
                return;
            }
        }
    }

    private void tickEquipArm(GolemProgram program, GolemProgram.Step step) {
        ItemStack wanted = step.partItem();
        // Peça vazia, ou que este golem não sabe usar (D115): pula o passo em vez de encaixar à toa.
        if (wanted.isEmpty() || !golem.canUsePart(wanted)) {
            program.advanceStep();
            finishedCurrentAction = true;
            return;
        }
        ItemStack current = golem.getPart(PartSlot.ARMS_INDEX);
        if (ItemStack.isSameItem(current, wanted)) {
            program.advanceStep();
            finishedCurrentAction = true;
            return;
        }
        BlockPos wardrobe = program.wardrobePos();
        if (wardrobe == null) {
            retryCooldown = 40;
            finishedCurrentAction = true;
            return;
        }
        if (!moveNear(wardrobe)) return;

        IItemHandler handler = golem.level().getCapability(Capabilities.ItemHandler.BLOCK, wardrobe, null);
        if (handler == null) {
            retryCooldown = 40;
            finishedCurrentAction = true;
            return;
        }
        int wantedSlot = findMatchingSlot(handler, wanted);
        if (wantedSlot < 0) {
            retryCooldown = 40;
            finishedCurrentAction = true;
            return;
        }
        // Cheio = parar e esperar: só troca se a peça antiga couber de volta no Armário.
        if (!current.isEmpty() && !ItemHandlerHelper.insertItemStacked(handler, current.copy(), true).isEmpty()) {
            retryCooldown = 40;
            finishedCurrentAction = true;
            return;
        }
        ItemStack extracted = handler.extractItem(wantedSlot, 1, false);
        if (extracted.isEmpty()) {
            retryCooldown = 40;
            finishedCurrentAction = true;
            return;
        }
        if (!current.isEmpty()) {
            ItemHandlerHelper.insertItemStacked(handler, current.copy(), false);
        }
        golem.setPart(PartSlot.ARMS_INDEX, extracted);
        golem.swing(InteractionHand.MAIN_HAND);
        golem.level().playSound(null, wardrobe, SoundEvents.ARMOR_EQUIP_GENERIC.value(), SoundSource.NEUTRAL, 0.7F, 1.1F);
        program.advanceStep();
        finishedCurrentAction = true;
    }

    private void tickStoreArm(GolemProgram program) {
        ItemStack current = golem.getPart(PartSlot.ARMS_INDEX);
        if (current.isEmpty()) {
            program.advanceStep();
            finishedCurrentAction = true;
            return;
        }
        BlockPos wardrobe = program.wardrobePos();
        if (wardrobe == null) {
            retryCooldown = 40;
            finishedCurrentAction = true;
            return;
        }
        if (!moveNear(wardrobe)) return;

        IItemHandler handler = golem.level().getCapability(Capabilities.ItemHandler.BLOCK, wardrobe, null);
        if (handler == null || !ItemHandlerHelper.insertItemStacked(handler, current.copy(), true).isEmpty()) {
            retryCooldown = 40;
            finishedCurrentAction = true;
            return;
        }
        ItemHandlerHelper.insertItemStacked(handler, current.copy(), false);
        golem.setPart(PartSlot.ARMS_INDEX, ItemStack.EMPTY);
        golem.swing(InteractionHand.MAIN_HAND);
        golem.level().playSound(null, wardrobe, SoundEvents.ARMOR_EQUIP_GENERIC.value(), SoundSource.NEUTRAL, 0.7F, 0.9F);
        program.advanceStep();
        finishedCurrentAction = true;
    }

    private void tickMoveTo(GolemProgram program, @Nullable BlockPos target) {
        if (target == null) {
            program.advanceStep();
            finishedCurrentAction = true;
            return;
        }
        if (moveNear(target)) {
            program.advanceStep();
            finishedCurrentAction = true;
        }
    }

    private boolean moveNear(BlockPos target) {
        if (golem.isNear(target)) {
            golem.getNavigation().stop();
            pathTarget = null;
            travelSteps = 0;
            golem.getLookControl().setLookAt(Vec3.atCenterOf(target));
            return true;
        }
        travelSteps++;
        if (repathCooldown > 0) repathCooldown--;
        boolean needsPath = !target.equals(pathTarget) || golem.getNavigation().isDone();
        if (needsPath && repathCooldown == 0) {
            repathCooldown = MIN_REPATH_INTERVAL;
            pathTarget = target;
            golem.getNavigation().moveToBlock(target, speed);
        }
        return false;
    }

    private static int findMatchingSlot(IItemHandler handler, ItemStack wanted) {
        for (int i = 0; i < handler.getSlots(); i++) {
            ItemStack s = handler.getStackInSlot(i);
            if (!s.isEmpty() && ItemStack.isSameItem(s, wanted)) return i;
        }
        return -1;
    }
}
