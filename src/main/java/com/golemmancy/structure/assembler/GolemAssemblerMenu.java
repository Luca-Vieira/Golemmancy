package com.golemmancy.structure.assembler;

import javax.annotation.Nullable;

import com.golemmancy.registry.ModMenus;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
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

/** Menu da Montadora de Golems: seletor de receita, 4 entradas e 2 saídas. */
public class GolemAssemblerMenu extends AbstractContainerMenu {
    public static final int BUTTON_PREV = 0;
    public static final int BUTTON_NEXT = 1;
    public static final int BUTTON_CLEAR = 2;

    public static final int INPUT_X = 16;
    public static final int INPUT_Y = 60;
    public static final int CATALYST_X = 100;
    public static final int CATALYST_Y = 39;
    public static final int OUTPUT_X = 128;
    public static final int OUTPUT_Y = 60;
    public static final int INVENTORY_Y = 92;

    private static final int PLAYER_START = GolemAssemblerBlockEntity.SIZE;
    private static final int HOTBAR_START = PLAYER_START + 27;
    private static final int END = HOTBAR_START + 9;

    @Nullable private final GolemAssemblerBlockEntity assembler;
    private final ContainerData data;
    private final BlockPos pos;

    /** Servidor. */
    public GolemAssemblerMenu(int containerId, Inventory inventory, GolemAssemblerBlockEntity assembler) {
        this(containerId, inventory, assembler, assembler.getItems(), assembler.getData(), assembler.getBlockPos());
    }

    /** Cliente. */
    public GolemAssemblerMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, inventory, buf.readBlockPos());
    }

    private GolemAssemblerMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory,
                inventory.player.level().getBlockEntity(pos) instanceof GolemAssemblerBlockEntity a ? a : null,
                new ItemStackHandler(GolemAssemblerBlockEntity.SIZE),
                new SimpleContainerData(GolemAssemblerBlockEntity.DATA_COUNT), pos);
    }

    private GolemAssemblerMenu(int containerId, Inventory inventory, @Nullable GolemAssemblerBlockEntity assembler,
                               IItemHandler items, ContainerData data, BlockPos pos) {
        super(ModMenus.GOLEM_ASSEMBLER.get(), containerId);
        this.assembler = assembler;
        this.data = data;
        this.pos = pos;

        for (int i = 0; i < GolemAssemblerBlockEntity.INPUT_COUNT; i++) {
            addSlot(new SlotItemHandler(items, GolemAssemblerBlockEntity.INPUT_START + i, INPUT_X + i * 18, INPUT_Y));
        }
        addSlot(new SlotItemHandler(items, GolemAssemblerBlockEntity.CATALYST_SLOT, CATALYST_X, CATALYST_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return GolemAssemblerBlockEntity.isCatalyst(stack);
            }
        });
        for (int i = 0; i < GolemAssemblerBlockEntity.OUTPUT_COUNT; i++) {
            addSlot(new SlotItemHandler(items, GolemAssemblerBlockEntity.OUTPUT_START + i, OUTPUT_X + i * 18, OUTPUT_Y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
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

    /** Aplicado pelo servidor quando o jogador clica no botão "+" do JEI. */
    public void selectRecipe(ResourceLocation id) {
        if (assembler != null) assembler.selectRecipe(id);
    }

    public static final int BUTTON_SELECT_BASE = 100;

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (assembler == null) return false;
        if (id >= BUTTON_SELECT_BASE) {
            assembler.selectRecipe(id - BUTTON_SELECT_BASE);
            return true;
        }
        switch (id) {
            case BUTTON_PREV -> assembler.cycleRecipe(-1);
            case BUTTON_NEXT -> assembler.cycleRecipe(1);
            case BUTTON_CLEAR -> assembler.selectRecipe(-1);
            default -> { return false; }
        }
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        return assembler != null && !assembler.isRemoved()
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
        } else if (GolemAssemblerBlockEntity.isCatalyst(stack)
                && moveItemStackTo(stack, GolemAssemblerBlockEntity.CATALYST_SLOT, GolemAssemblerBlockEntity.CATALYST_SLOT + 1, false)) {
            // Foi para o espaço de catalisador.
        } else if (moveItemStackTo(stack, 0, GolemAssemblerBlockEntity.INPUT_COUNT, false)) {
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
}
