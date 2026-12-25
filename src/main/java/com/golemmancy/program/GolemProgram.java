package com.golemmancy.program;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import com.golemmancy.entity.BaseGolem;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Programação Avançada de um golem (§4.7 — exige Cérebro Avançado nível 2):
 * guarda o Armário de Peças, o modo de edição (Simples = lista de passos; Runas = nós de condição → ação)
 * e até {@link #MAX_STEPS} passos sequenciais.
 */
public final class GolemProgram {
    public static final int MAX_STEPS = 8;
    public static final int[] DURATION_OPTIONS = {5, 10, 20, 30, 60};

    public enum UiMode {
        SIMPLE, RUNES;

        public static UiMode byId(int id) {
            return id == 1 ? RUNES : SIMPLE;
        }
    }

    public enum StepAction {
        /** Vai ao Armário de Peças, guarda a peça atual de braço e equipa a peça escolhida. */
        EQUIP_ARM(true, false),
        /** Vai ao Armário de Peças e devolve a peça atual de braço. */
        STORE_ARM(false, false),
        /** Libera a ferramenta atual para trabalhar na Área por X segundos. */
        WORK_AREA(false, true),
        /** Libera o transporte de itens (coleta → entrega) por X segundos. */
        TRANSPORT(false, true),
        /** Vai até o ponto de coleta. */
        MOVE_TO_PICKUP(false, false),
        /** Vai até o ponto de entrega. */
        MOVE_TO_DROPOFF(false, false),
        /** Espera parado por X segundos. */
        WAIT(false, true),
        /** Volta imediatamente ao passo 1. */
        JUMP_START(false, false);

        private final boolean usesPart;
        private final boolean usesDuration;

        StepAction(boolean usesPart, boolean usesDuration) {
            this.usesPart = usesPart;
            this.usesDuration = usesDuration;
        }

        public boolean usesPart() {
            return usesPart;
        }

        public boolean usesDuration() {
            return usesDuration;
        }

        public StepAction next() {
            StepAction[] all = values();
            return all[(ordinal() + 1) % all.length];
        }

        public Component label() {
            return Component.translatable("golemmancy.program.action." + name().toLowerCase());
        }

        public static StepAction byName(String name) {
            try {
                return valueOf(name);
            } catch (IllegalArgumentException e) {
                return WORK_AREA;
            }
        }
    }

    /** Condições das Runas no modo complexo (§4.7): se falsa, pula o passo atual. */
    public enum RuneCondition {
        ALWAYS,
        IF_DAY,
        IF_NIGHT,
        IF_LOW_WIND,
        IF_PICKUP_HAS_ITEMS,
        IF_DROPOFF_FULL,
        IF_DROPOFF_NOT_FULL,
        IF_WARDROBE_HAS_PART;

        public RuneCondition next() {
            RuneCondition[] all = values();
            return all[(ordinal() + 1) % all.length];
        }

        public Component label() {
            return Component.translatable("golemmancy.program.cond." + name().toLowerCase());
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

        public Step(StepAction action, RuneCondition condition, ItemStack partItem, int durationSeconds) {
            this.action = action;
            this.condition = condition;
            this.partItem = partItem.isEmpty() ? ItemStack.EMPTY : partItem.copyWithCount(1);
            this.durationSeconds = Math.clamp(durationSeconds, 1, 120);
        }

        public static Step createDefault() {
            return new Step(StepAction.WORK_AREA, RuneCondition.ALWAYS, ItemStack.EMPTY, 20);
        }

        public Step copy() {
            return new Step(action, condition, partItem.copy(), durationSeconds);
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
            if (!partItem.isEmpty()) tag.put("Part", partItem.save(registries));
            return tag;
        }

        public static Step load(CompoundTag tag, HolderLookup.Provider registries) {
            StepAction act = StepAction.byName(tag.getString("Action"));
            RuneCondition cond = RuneCondition.byName(tag.getString("Cond"));
            int dur = tag.contains("Dur") ? tag.getInt("Dur") : 20;
            ItemStack part = tag.contains("Part") ? ItemStack.parseOptional(registries, tag.getCompound("Part")) : ItemStack.EMPTY;
            return new Step(act, cond, part, dur);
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

    /** Avalia a condição de uma runa no mundo atual do golem. */
    public boolean evaluateCondition(BaseGolem golem, Step step) {
        if (uiMode != UiMode.RUNES) return true;
        Level level = golem.level();
        return switch (step.condition()) {
            case ALWAYS -> true;
            case IF_DAY -> level.isDay();
            case IF_NIGHT -> !level.isDay();
            case IF_LOW_WIND -> golem.getWindPercent() < 40;
            case IF_PICKUP_HAS_ITEMS -> hasAnyItem(level, golem.getPickupPos());
            case IF_DROPOFF_FULL -> isInventoryFull(level, golem.getDropoffPos());
            case IF_DROPOFF_NOT_FULL -> !isInventoryFull(level, golem.getDropoffPos());
            case IF_WARDROBE_HAS_PART -> wardrobeHasPart(level, step.partItem());
        };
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
        tag.putString("UiMode", uiMode.name());
        tag.putInt("StepIndex", currentStep);
        if (wardrobePos != null) tag.putLong("Wardrobe", wardrobePos.asLong());
        ListTag list = new ListTag();
        for (int i = 0; i < Math.min(steps.size(), MAX_STEPS); i++) {
            list.add(steps.get(i).save(registries));
        }
        tag.put("Steps", list);
        return tag;
    }

    public static GolemProgram load(CompoundTag tag, HolderLookup.Provider registries) {
        GolemProgram program = new GolemProgram();
        program.enabled = tag.getBoolean("Enabled");
        try {
            program.uiMode = UiMode.valueOf(tag.getString("UiMode"));
        } catch (IllegalArgumentException ignored) {
            program.uiMode = UiMode.SIMPLE;
        }
        if (tag.contains("Wardrobe")) program.wardrobePos = BlockPos.of(tag.getLong("Wardrobe"));
        ListTag list = tag.getList("Steps", Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(list.size(), MAX_STEPS); i++) {
            program.steps.add(Step.load(list.getCompound(i), registries));
        }
        program.setCurrentStep(tag.getInt("StepIndex"));
        return program;
    }
}
