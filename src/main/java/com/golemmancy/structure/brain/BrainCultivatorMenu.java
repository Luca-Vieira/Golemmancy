package com.golemmancy.structure.brain;

import com.golemmancy.registry.ModItems;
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

/** Menu do Cultivador de Cérebros: 3 entradas, 1 saída, alternador Simples/Avançado e bônus de Pesquisa. */
public class BrainCultivatorMenu extends AbstractContainerMenu {
    public static final int BUTTON_TOGGLE_MODE = 0;

    public static final int INPUT_X = 24;
    public static final int INPUT_Y = 44;
    public static final int OUTPUT_X = 136;
    public static final int OUTPUT_Y = 44;
    /** Balde de Suco (entra) e balde vazio (sai), embaixo do tanque. */
    public static final int BUCKET_IN_X = 24;
    public static final int BUCKET_OUT_X = 64;
    public static final int BUCKET_Y = 66;
    public static final int INVENTORY_Y = 112;

    private static final int PLAYER_START = BrainCultivatorBlockEntity.SIZE;
    private static final int HOTBAR_START = PLAYER_START + 27;
    private static final int END = HOTBAR_START + 9;

    @Nullable private final BrainCultivatorBlockEntity cultivator;
    private final ContainerData data;
    private final BlockPos pos;

    public BrainCultivatorMenu(int containerId, Inventory inventory, BrainCultivatorBlockEntity cultivator) {
        this(containerId, inventory, cultivator, cultivator.getItems(), cultivator.getData(), cultivator.getBlockPos());
    }

    public BrainCultivatorMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, inventory, buf.readBlockPos());
    }

    private BrainCultivatorMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory,
                inventory.player.level().getBlockEntity(pos) instanceof BrainCultivatorBlockEntity c ? c : null,
                new ItemStackHandler(BrainCultivatorBlockEntity.SIZE),
                new SimpleContainerData(BrainCultivatorBlockEntity.DATA_COUNT), pos);
    }

    private BrainCultivatorMenu(int containerId, Inventory inventory, @Nullable BrainCultivatorBlockEntity cultivator,
                                IItemHandler items, ContainerData data, BlockPos pos) {
        super(ModMenus.BRAIN_CULTIVATOR.get(), containerId);
        this.cultivator = cultivator;
        this.data = data;
        this.pos = pos;

        for (int i = 0; i < BrainCultivatorBlockEntity.INPUT_COUNT; i++) {
            addSlot(new SlotItemHandler(items, BrainCultivatorBlockEntity.INPUT_START + i, INPUT_X + i * 20, INPUT_Y));
        }
        addSlot(new SlotItemHandler(items, BrainCultivatorBlockEntity.OUTPUT_SLOT, OUTPUT_X, OUTPUT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        addSlot(new SlotItemHandler(items, BrainCultivatorBlockEntity.BUCKET_IN_SLOT, BUCKET_IN_X, BUCKET_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(ModItems.JUICE_BUCKET.get());
            }
        });
        addSlot(new SlotItemHandler(items, BrainCultivatorBlockEntity.BUCKET_OUT_SLOT, BUCKET_OUT_X, BUCKET_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });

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

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (cultivator == null) return false;
        if (id == BUTTON_TOGGLE_MODE) {
            cultivator.toggleMode();
            return true;
        }
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        return cultivator != null && !cultivator.isRemoved()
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
        } else if (stack.is(ModItems.JUICE_BUCKET.get())
                && moveItemStackTo(stack, BrainCultivatorBlockEntity.BUCKET_IN_SLOT, BrainCultivatorBlockEntity.BUCKET_IN_SLOT + 1, false)) {
            // Balde de Suco foi para o espaço do balde.
        } else if (moveItemStackTo(stack, 0, BrainCultivatorBlockEntity.INPUT_COUNT, false)) {
            // Entrou nos ingredientes.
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
