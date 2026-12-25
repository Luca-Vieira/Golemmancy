package com.golemmancy.entity.ai;

import java.util.EnumSet;

import javax.annotation.Nullable;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.program.GolemProgram;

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
 * Executa a sequência da Programação Avançada (§4.7 — Cérebro Avançado):
 * troca peças no Armário de Peças, aguarda condições das Runas, move entre pontos e alterna
 * janelas de trabalho onde as IAs especializadas das peças equipadas trabalham normalmente.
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
        // Durante uma janela WORK_AREA / TRANSPORT, deixa as IAs das peças trabalharem livremente.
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
        pathTarget = null;
        finishedCurrentAction = false;
    }

    @Override
    public void stop() {
        golem.getNavigation().stop();
        pathTarget = null;
        if (travelSteps >= MAX_TRAVEL_STEPS) {
            // Travou tentando alcançar um bloco: aguarda 2 s antes de tentar novamente.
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

        // No modo Runas, pula passos cuja condição seja falsa (no máx. 1 volta inteira por tick).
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
            case WORK_AREA, TRANSPORT -> {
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
            case MOVE_TO_PICKUP -> tickMoveTo(program, golem.getPickupPos());
            case MOVE_TO_DROPOFF -> tickMoveTo(program, golem.getDropoffPos());
        }
    }

    private void tickEquipArm(GolemProgram program, GolemProgram.Step step) {
        ItemStack wanted = step.partItem();
        if (wanted.isEmpty()) {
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
            // Peça ainda não disponível no Armário: para e espera.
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
