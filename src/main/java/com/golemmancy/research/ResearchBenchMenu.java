package com.golemmancy.research;

import javax.annotation.Nullable;

import com.golemmancy.registry.ModMenus;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

/** Menu da Bancada de Pesquisa: seletor de projeto, 3 espaços de amostras e botão de pesquisa manual. */
public class ResearchBenchMenu extends AbstractContainerMenu {
    public static final int BUTTON_PREV = 0;
    public static final int BUTTON_NEXT = 1;
    public static final int BUTTON_RESEARCH = 2;

    public static final int SAMPLE_X = 8;
    public static final int SAMPLE_SPACING = 19;
    public static final int SAMPLE_Y = 58;
    public static final int INVENTORY_Y = 104;

    private static final int PLAYER_START = ResearchBenchBlockEntity.SAMPLE_SLOTS;
    private static final int HOTBAR_START = PLAYER_START + 27;
    private static final int END = HOTBAR_START + 9;

    @Nullable private final ResearchBenchBlockEntity bench;
    private final ContainerData data;
    private final BlockPos pos;

    public ResearchBenchMenu(int containerId, Inventory inventory, ResearchBenchBlockEntity bench) {
        this(containerId, inventory, bench, bench.getSamples(), bench.getData(), bench.getBlockPos());
    }

    public ResearchBenchMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, inventory, buf.readBlockPos());
    }

    private ResearchBenchMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory,
                inventory.player.level().getBlockEntity(pos) instanceof ResearchBenchBlockEntity b ? b : null,
                new ItemStackHandler(ResearchBenchBlockEntity.SAMPLE_SLOTS),
                new SimpleContainerData(ResearchBenchBlockEntity.DATA_COUNT), pos);
    }

    private ResearchBenchMenu(int containerId, Inventory inventory, @Nullable ResearchBenchBlockEntity bench,
                              IItemHandler samples, ContainerData data, BlockPos pos) {
        super(ModMenus.RESEARCH_BENCH.get(), containerId);
        this.bench = bench;
        this.data = data;
        this.pos = pos;

        for (int i = 0; i < ResearchBenchBlockEntity.SAMPLE_SLOTS; i++) {
            addSlot(new SlotItemHandler(samples, i, SAMPLE_X + i * SAMPLE_SPACING, SAMPLE_Y));
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, INVENTORY_Y + 58));
        }
        addDataSlots(data);
    }

    public int getData(int index) {
        return data.get(index);
    }

    public static final int BUTTON_SELECT_BASE = 100;
    /** Cliques nas casas do minigame (16 botões). */
    public static final int BUTTON_PUZZLE_BASE = 50;

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (bench == null) return false;
        if (id >= BUTTON_PUZZLE_BASE && id < BUTTON_PUZZLE_BASE + CircuitPuzzle.CELLS) {
            return bench.rotatePuzzleTile(player, id - BUTTON_PUZZLE_BASE);
        }
        if (id >= BUTTON_SELECT_BASE) {
            bench.selectNode(id - BUTTON_SELECT_BASE);
            return true;
        }
        if (id == BUTTON_PREV) {
            bench.cycleNode(-1);
            return true;
        }
        if (id == BUTTON_NEXT) {
            bench.cycleNode(1);
            return true;
        }
        if (id == BUTTON_RESEARCH) {
            return bench.manualResearchStep(player);
        }
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        return bench != null && !bench.isRemoved()
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < 144.0;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < PLAYER_START) {
            if (!moveItemStackTo(stack, PLAYER_START, END, true)) return ItemStack.EMPTY;
        } else if (moveItemStackTo(stack, 0, PLAYER_START, false)) {
            // Foi para amostras.
        } else if (index < HOTBAR_START) {
            if (!moveItemStackTo(stack, HOTBAR_START, END, false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, PLAYER_START, HOTBAR_START, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return original;
    }
}
