package com.golemmancy.program;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.entity.FleshBlob;
import com.golemmancy.entity.MotherGolem;
import com.golemmancy.logistics.DistributionMode;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Programação Avançada de um golem (§4.7 — exige Cérebro Avançado nível 2):
 * guarda o Armário de Peças, o modo de edição (Simples = lista de passos; Runas = nós de condição → ação)
 * e até {@link #MAX_STEPS} passos sequenciais com 16 ações e 16 condições lógicas.
 */
public final class GolemProgram {
    public static final int MAX_STEPS = 12;
    public static final int[] DURATION_OPTIONS = {5, 10, 20, 30, 60};
    public static final int MAX_POINT_INDEX = 8;

    public enum UiMode {
        SIMPLE, RUNES;

        public static UiMode byId(int id) {
            return id == 1 ? RUNES : SIMPLE;
        }
    }

    /** Tipo de parâmetro exibido no select à direita de cada ação. */
    public enum ParamKind {
        NONE,
        PART,
        DURATION,
        PICKUP_INDEX,
        DROPOFF_INDEX,
        WAYPOINT_INDEX,
        DISTRIBUTION
    }

    public enum StepAction {
        /** Vai ao Armário de Peças, guarda a peça atual de braço e equipa a peça escolhida. */
        EQUIP_ARM(ParamKind.PART),
        /** Vai ao Armário de Peças e devolve a peça atual de braço. */
        STORE_ARM(ParamKind.NONE),
        /** Libera a ferramenta atual para trabalhar na Área por X segundos. */
        WORK_AREA(ParamKind.DURATION),
        /** Libera o transporte de itens (coleta → entrega) por X segundos. */
        TRANSPORT(ParamKind.DURATION),
        /** Vai até o ponto de coleta #N (ou 1º). */
        MOVE_TO_PICKUP(ParamKind.PICKUP_INDEX),
        /** Vai até o ponto de entrega #N (ou 1º). */
        MOVE_TO_DROPOFF(ParamKind.DROPOFF_INDEX),
        /** Percorre todos os pontos de caminho (Waypoints) em sequência. */
        FOLLOW_WAYPOINTS(ParamKind.NONE),
        /** Vai até o ponto de caminho (Waypoint) #N. */
        MOVE_TO_WAYPOINT(ParamKind.WAYPOINT_INDEX),
        /** Coleta itens soltos no chão dentro da Área por X segundos. */
        COLLECT_GROUND(ParamKind.DURATION),
        /** Vai ao Carregador atribuído e recarrega a corda até encher. */
        RECHARGE_SELF(ParamKind.NONE),
        /** Vai até a estrutura atribuída e a opera por X segundos. */
        OPERATE_STATION(ParamKind.DURATION),
        /** Patrulha a Área e combate inimigos próximos por X segundos. */
        PATROL_COMBAT(ParamKind.DURATION),
        /** Troca dinamicamente o modo de distribuição do golem (Rodízio, Prioridade, Porcentagem...). */
        SELECT_DISTRIBUTION(ParamKind.DISTRIBUTION),
        /** Vai ao ponto de caminho #N e aciona alavanca, botão, porta ou portão ali. */
        INTERACT_WAYPOINT(ParamKind.WAYPOINT_INDEX),
        /** Espera parado por X segundos. */
        WAIT(ParamKind.DURATION),
        /** Volta imediatamente ao passo 1. */
        JUMP_START(ParamKind.NONE);

        private final ParamKind paramKind;

        StepAction(ParamKind paramKind) {
            this.paramKind = paramKind;
        }

        public ParamKind paramKind() {
            return paramKind;
        }

        public boolean usesPart() {
            return paramKind == ParamKind.PART;
        }

        public boolean usesDuration() {
            return paramKind == ParamKind.DURATION;
        }

        public boolean usesPointIndex() {
            return paramKind == ParamKind.PICKUP_INDEX
                    || paramKind == ParamKind.DROPOFF_INDEX
                    || paramKind == ParamKind.WAYPOINT_INDEX;
        }

        public StepAction next() {
            StepAction[] all = values();
            return all[(ordinal() + 1) % all.length];
        }

        public Component label() {
            return Component.translatable("golemmancy.program.action." + name().toLowerCase());
        }

        public Component description() {
            return Component.translatable("golemmancy.program.action." + name().toLowerCase() + ".desc");
        }

        public static StepAction byName(String name) {
            try {
                return valueOf(name);
            } catch (IllegalArgumentException e) {
                return WORK_AREA;
            }
        }
    }

    /** 16 condições lógicas das Runas (§4.7): se falsa, pula o passo atual. */
    public enum RuneCondition {
        ALWAYS,
        IF_DAY,
        IF_NIGHT,
        IF_RAINING,
        IF_LOW_WIND,
        IF_HIGH_WIND,
        IF_LOW_HEALTH,
        IF_CARRYING_ITEMS,
        IF_INVENTORY_EMPTY,
        IF_PICKUP_HAS_ITEMS,
        IF_PICKUP_EMPTY,
        IF_DROPOFF_FULL,
        IF_DROPOFF_NOT_FULL,
        IF_WARDROBE_HAS_PART,
        IF_ENEMIES_NEAR,
        IF_REDSTONE_AT_WAYPOINT;

        public RuneCondition next() {
            RuneCondition[] all = values();
            return all[(ordinal() + 1) % all.length];
        }

        public Component label() {
            return Component.translatable("golemmancy.program.cond." + name().toLowerCase());
        }

        public Component description() {
            return Component.translatable("golemmancy.program.cond." + name().toLowerCase() + ".desc");
        }

        public static RuneCondition byName(String name) {
            try {
                return valueOf(name);
            } catch (IllegalArgumentException e) {
                return ALWAYS;
            }
        }
    }

    public static final class Step {
        private StepAction action;
        private RuneCondition condition;
        private ItemStack partItem;
        private int durationSeconds;
        /** Índice do ponto (0..7 = #1..#8) ou ordinal de DistributionMode. */
        private int targetIndex;

        public Step(StepAction action, RuneCondition condition, ItemStack partItem, int durationSeconds) {
            this(action, condition, partItem, durationSeconds, 0);
        }

        public Step(StepAction action, RuneCondition condition, ItemStack partItem, int durationSeconds, int targetIndex) {
            this.action = action;
            this.condition = condition;
            this.partItem = partItem.isEmpty() ? ItemStack.EMPTY : partItem.copyWithCount(1);
            this.durationSeconds = Math.clamp(durationSeconds, 1, 120);
            this.targetIndex = Math.clamp(targetIndex, 0, MAX_POINT_INDEX - 1);
        }

        public static Step createDefault() {
            return new Step(StepAction.WORK_AREA, RuneCondition.ALWAYS, ItemStack.EMPTY, 20, 0);
        }

        public Step copy() {
            return new Step(action, condition, partItem.copy(), durationSeconds, targetIndex);
        }

        public StepAction action() {
            return action;
        }

        public void setAction(StepAction action) {
            this.action = action;
        }

        public RuneCondition condition() {
            return condition;
        }

        public void setCondition(RuneCondition condition) {
            this.condition = condition;
        }

        public ItemStack partItem() {
            return partItem;
        }

        public void setPartItem(ItemStack stack) {
            this.partItem = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
        }

        public int durationSeconds() {
            return durationSeconds;
        }

        public void setDurationSeconds(int seconds) {
            this.durationSeconds = Math.clamp(seconds, 1, 120);
        }

        public int targetIndex() {
            return targetIndex;
        }

        public void setTargetIndex(int index) {
            this.targetIndex = Math.clamp(index, 0, MAX_POINT_INDEX - 1);
        }

        public void cycleDuration() {
            for (int opt : DURATION_OPTIONS) {
                if (opt > durationSeconds) {
                    durationSeconds = opt;
                    return;
                }
            }
            durationSeconds = DURATION_OPTIONS[0];
        }

        public CompoundTag save(HolderLookup.Provider registries) {
            CompoundTag tag = new CompoundTag();
            tag.putString("Action", action.name());
            tag.putString("Cond", condition.name());
            tag.putInt("Dur", durationSeconds);
            if (targetIndex != 0) tag.putInt("TargetIdx", targetIndex);
            if (!partItem.isEmpty()) tag.put("Part", partItem.save(registries));
            return tag;
        }

        public static Step load(CompoundTag tag, HolderLookup.Provider registries) {
            StepAction act = StepAction.byName(tag.getString("Action"));
            RuneCondition cond = RuneCondition.byName(tag.getString("Cond"));
            int dur = tag.contains("Dur") ? tag.getInt("Dur") : 20;
            int idx = tag.contains("TargetIdx") ? tag.getInt("TargetIdx") : 0;
            ItemStack part = tag.contains("Part") ? ItemStack.parseOptional(registries, tag.getCompound("Part")) : ItemStack.EMPTY;
            return new Step(act, cond, part, dur, idx);
        }
    }

    private boolean enabled;
    private UiMode uiMode = UiMode.SIMPLE;
    @Nullable private BlockPos wardrobePos;
    private final List<Step> steps = new ArrayList<>();
    private int currentStep;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public UiMode uiMode() {
        return uiMode;
    }

    public void setUiMode(UiMode mode) {
        this.uiMode = mode;
    }

    @Nullable
    public BlockPos wardrobePos() {
        return wardrobePos;
    }

    public void setWardrobePos(@Nullable BlockPos pos) {
        this.wardrobePos = pos == null ? null : pos.immutable();
    }

    public List<Step> steps() {
        return steps;
    }

    public int currentStep() {
        if (steps.isEmpty()) return 0;
        return Math.floorMod(currentStep, steps.size());
    }

    public void setCurrentStep(int index) {
        this.currentStep = steps.isEmpty() ? 0 : Math.floorMod(index, steps.size());
    }

    public void advanceStep() {
        if (steps.isEmpty()) {
            currentStep = 0;
        } else {
            currentStep = (currentStep + 1) % steps.size();
        }
    }

    public boolean isEmpty() {
        return !enabled && wardrobePos == null && steps.isEmpty() && uiMode == UiMode.SIMPLE;
    }

    /** Avalia a condição lógica de uma runa no mundo atual do golem. */
    public boolean evaluateCondition(BaseGolem golem, Step step) {
        if (uiMode != UiMode.RUNES) return true;
        Level level = golem.level();
        return switch (step.condition()) {
            case ALWAYS -> true;
            case IF_DAY -> level.isDay();
            case IF_NIGHT -> !level.isDay();
            case IF_RAINING -> level.isRaining() || level.isThundering();
            case IF_LOW_WIND -> golem.getWindPercent() < 40;
            case IF_HIGH_WIND -> golem.getWindPercent() >= 80;
            case IF_LOW_HEALTH -> golem.getHealth() < golem.getMaxHealth() * 0.5F;
            case IF_CARRYING_ITEMS -> golem.isCarrying() || golem.isCarryingFluid();
            case IF_INVENTORY_EMPTY -> !golem.isCarrying() && !golem.isCarryingFluid();
            case IF_PICKUP_HAS_ITEMS -> hasAnyItem(level, resolvePos(golem.getPickupPositions(), step.targetIndex()));
            case IF_PICKUP_EMPTY -> !hasAnyItem(level, resolvePos(golem.getPickupPositions(), step.targetIndex()));
            case IF_DROPOFF_FULL -> isInventoryFull(level, resolvePos(golem.getDropoffPositions(), step.targetIndex()));
            case IF_DROPOFF_NOT_FULL -> !isInventoryFull(level, resolvePos(golem.getDropoffPositions(), step.targetIndex()));
            case IF_WARDROBE_HAS_PART -> wardrobeHasPart(level, step.partItem());
            case IF_ENEMIES_NEAR -> hasEnemiesInArea(golem);
            case IF_REDSTONE_AT_WAYPOINT -> hasRedstoneAtWaypoint(golem, step.targetIndex());
        };
    }

    @Nullable
    public static BlockPos resolvePos(List<BlockPos> list, int index) {
        if (list.isEmpty()) return null;
        return list.get(Math.clamp(index, 0, list.size() - 1));
    }

    private boolean wardrobeHasPart(Level level, ItemStack wanted) {
        if (wardrobePos == null || wanted.isEmpty()) return false;
        IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, wardrobePos, null);
        if (handler == null) return false;
        for (int i = 0; i < handler.getSlots(); i++) {
            if (ItemStack.isSameItem(handler.getStackInSlot(i), wanted)) return true;
        }
        return false;
    }

    private static boolean hasEnemiesInArea(BaseGolem golem) {
        BoundingBox area = golem.getWorkArea();
        AABB box = area != null
                ? new AABB(area.minX(), area.minY() - 1, area.minZ(), area.maxX() + 1, area.maxY() + 2, area.maxZ() + 1)
                : golem.getBoundingBox().inflate(8.0);
        return !golem.level().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, box,
                e -> e.isAlive() && (e instanceof Enemy || e instanceof FleshBlob || e instanceof MotherGolem)).isEmpty();
    }

    private static boolean hasRedstoneAtWaypoint(BaseGolem golem, int idx) {
        BlockPos wp = resolvePos(golem.getWaypoints(), idx);
        if (wp == null) return false;
        Level level = golem.level();
        return level.hasNeighborSignal(wp) || level.getBestNeighborSignal(wp) > 0
                || level.hasNeighborSignal(wp.above());
    }

    private static boolean hasAnyItem(Level level, @Nullable BlockPos pos) {
        if (pos == null) return false;
        IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
        if (handler == null) return false;
        for (int i = 0; i < handler.getSlots(); i++) {
            if (!handler.getStackInSlot(i).isEmpty()) return true;
        }
        return false;
    }

    private static boolean isInventoryFull(Level level, @Nullable BlockPos pos) {
        if (pos == null) return false;
        IItemHandler handler = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
        if (handler == null) return false;
        for (int i = 0; i < handler.getSlots(); i++) {
            ItemStack s = handler.getStackInSlot(i);
            if (s.isEmpty() || s.getCount() < Math.min(s.getMaxStackSize(), handler.getSlotLimit(i))) {
                return false;
            }
        }
        return true;
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("Enabled", enabled);
        tag.putInt("UiMode", uiMode.ordinal());
        tag.putInt("Step", currentStep);
        if (wardrobePos != null) tag.putLong("Wardrobe", wardrobePos.asLong());
        ListTag list = new ListTag();
        for (Step step : steps) list.add(step.save(registries));
        tag.put("Steps", list);
        return tag;
    }

    public static GolemProgram load(CompoundTag tag, HolderLookup.Provider registries) {
        GolemProgram prog = new GolemProgram();
        prog.enabled = tag.getBoolean("Enabled");
        prog.uiMode = UiMode.byId(tag.getInt("UiMode"));
        prog.wardrobePos = tag.contains("Wardrobe") ? BlockPos.of(tag.getLong("Wardrobe")) : null;
        ListTag list = tag.getList("Steps", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size() && i < MAX_STEPS; i++) {
            prog.steps.add(Step.load(list.getCompound(i), registries));
        }
        prog.setCurrentStep(tag.getInt("Step"));
        return prog;
    }

    public GolemProgram copy() {
        GolemProgram copy = new GolemProgram();
        copy.enabled = this.enabled;
        copy.uiMode = this.uiMode;
        copy.wardrobePos = this.wardrobePos;
        for (Step s : this.steps) copy.steps.add(s.copy());
        copy.setCurrentStep(this.currentStep);
        return copy;
    }

    /** Nome legível do modo de distribuição pelo índice salvo no passo. */
    public static Component distributionLabelFor(int index) {
        return DistributionMode.byId(index).label();
    }
}
