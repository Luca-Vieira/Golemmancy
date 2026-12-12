package com.golemmancy.structure.table;

import java.util.List;

import javax.annotation.Nullable;

import com.golemmancy.registry.ModMenus;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

/**
 * Menu da Mesa Avançada: grade 3×3 fantasma (receita designada), prévia do resultado,
 * 9 entradas reais, 3 saídas e botões de limpar / crafting livre.
 */
public class AdvancedTableMenu extends AbstractContainerMenu {
    public static final int BUTTON_FREE_CRAFTING = 0;
    public static final int BUTTON_CLEAR_PATTERN = 1;
    public static final int BUTTON_ADV_PREV = 2;
    public static final int BUTTON_ADV_NEXT = 3;

    public static final int PATTERN_X = 8;
    public static final int PATTERN_Y = 24;
    public static final int PREVIEW_X = 67;
    public static final int PREVIEW_Y = 24;
    public static final int INPUT_X = 89;
    public static final int INPUT_Y = 24;
    public static final int OUTPUT_X = 150;
    public static final int OUTPUT_Y = 24;
    public static final int INVENTORY_Y = 118;

    public static final int PATTERN_START = 0;
    public static final int PREVIEW_SLOT = PATTERN_START + AdvancedTableBlockEntity.PATTERN_SLOTS;
    public static final int INPUT_SLOT_START = PREVIEW_SLOT + 1;
    public static final int OUTPUT_SLOT_START = INPUT_SLOT_START + AdvancedTableBlockEntity.INPUT_COUNT;
    private static final int PLAYER_START = OUTPUT_SLOT_START + AdvancedTableBlockEntity.OUTPUT_COUNT;
    private static final int HOTBAR_START = PLAYER_START + 27;
    private static final int END = HOTBAR_START + 9;

    @Nullable private final AdvancedTableBlockEntity table;
    private final ContainerData data;
    private final BlockPos pos;

    /** Servidor. */
    public AdvancedTableMenu(int containerId, Inventory inventory, AdvancedTableBlockEntity table) {
        this(containerId, inventory, table, table.getItems(), table.getPattern(), new PreviewView(table),
                table.getData(), table.getBlockPos());
    }

    /** Cliente. */
    public AdvancedTableMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, inventory, buf.readBlockPos());
    }

    private AdvancedTableMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory,
                inventory.player.level().getBlockEntity(pos) instanceof AdvancedTableBlockEntity t ? t : null,
                new ItemStackHandler(AdvancedTableBlockEntity.SIZE),
                new ItemStackHandler(AdvancedTableBlockEntity.PATTERN_SLOTS),
                new SimpleContainer(1),
                new SimpleContainerData(AdvancedTableBlockEntity.DATA_COUNT), pos);
    }

    private AdvancedTableMenu(int containerId, Inventory inventory, @Nullable AdvancedTableBlockEntity table,
                              IItemHandler items, IItemHandler pattern, Container preview,
                              ContainerData data, BlockPos pos) {
        super(ModMenus.ADVANCED_TABLE.get(), containerId);
        this.table = table;
        this.data = data;
        this.pos = pos;

        // 0..8: grade 3×3 fantasma da receita designada.
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                int idx = row * 3 + col;
                addSlot(new PatternSlot(pattern, idx, PATTERN_X + col * 18, PATTERN_Y + row * 18));
            }
        }
        // 9: prévia do resultado da receita designada.
        addSlot(new PreviewSlot(preview, PREVIEW_X, PREVIEW_Y));

        // 10..18: 9 espaços de entrada reais.
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                int idx = row * 3 + col;
                addSlot(new SlotItemHandler(items, AdvancedTableBlockEntity.INPUT_START + idx,
                        INPUT_X + col * 18, INPUT_Y + row * 18));
            }
        }
        // 19..21: 3 espaços de saída.
        for (int i = 0; i < AdvancedTableBlockEntity.OUTPUT_COUNT; i++) {
            addSlot(new SlotItemHandler(items, AdvancedTableBlockEntity.OUTPUT_START + i,
                    OUTPUT_X, OUTPUT_Y + i * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
        }

        // Inventário do jogador.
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

    /** Aplicado pelo servidor quando o jogador usa o "+" do JEI (receita 3×3). */
    public void applyPattern(List<ItemStack> stacks) {
        if (table != null) table.setPattern(stacks);
    }

    /** Aplicado pelo servidor quando o jogador usa o "+" do JEI (receita avançada de líquido/RF). */
    public void selectAdvancedRecipe(ResourceLocation recipeId) {
        if (table != null) table.selectAdvancedRecipe(recipeId);
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (slotId >= PATTERN_START && slotId < PATTERN_START + AdvancedTableBlockEntity.PATTERN_SLOTS) {
            if (table != null && !player.level().isClientSide
                    && (clickType == ClickType.PICKUP || clickType == ClickType.QUICK_MOVE)) {
                ItemStack carried = clickType == ClickType.QUICK_MOVE ? ItemStack.EMPTY : getCarried();
                table.setPatternSlot(slotId - PATTERN_START, carried);
            }
            return;
        }
        if (slotId == PREVIEW_SLOT) return;
        super.clicked(slotId, button, clickType, player);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (table == null) return false;
        if (id == BUTTON_FREE_CRAFTING) {
            table.toggleFreeCrafting();
            return true;
        }
        if (id == BUTTON_CLEAR_PATTERN) {
            table.clearPattern();
            return true;
        }
        if (id == BUTTON_ADV_PREV) {
            table.cycleAdvancedRecipe(-1);
            return true;
        }
        if (id == BUTTON_ADV_NEXT) {
            table.cycleAdvancedRecipe(1);
            return true;
        }
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        return table != null && !table.isRemoved()
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < 144.0;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < INPUT_SLOT_START) return ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < PLAYER_START) {
            if (!moveItemStackTo(stack, PLAYER_START, END, true)) return ItemStack.EMPTY;
        } else if (moveItemStackTo(stack, INPUT_SLOT_START, OUTPUT_SLOT_START, false)) {
            // Foi para as entradas.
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

    public static class PatternSlot extends SlotItemHandler {
        PatternSlot(IItemHandler handler, int index, int x, int y) {
            super(handler, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }
    }

    public static class PreviewSlot extends Slot {
        PreviewSlot(Container container, int x, int y) {
            super(container, 0, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }
    }

    private static class PreviewView implements Container {
        private final AdvancedTableBlockEntity table;

        PreviewView(AdvancedTableBlockEntity table) {
            this.table = table;
        }

        @Override public int getContainerSize() { return 1; }
        @Override public boolean isEmpty() { return table.getDesignatedResult().isEmpty(); }
        @Override public ItemStack getItem(int slot) { return table.getDesignatedResult(); }
        @Override public ItemStack removeItem(int slot, int amount) { return ItemStack.EMPTY; }
        @Override public ItemStack removeItemNoUpdate(int slot) { return ItemStack.EMPTY; }
        @Override public void setItem(int slot, ItemStack stack) {}
        @Override public void setChanged() {}
        @Override public boolean stillValid(Player player) { return true; }
        @Override public void clearContent() {}
    }
}
