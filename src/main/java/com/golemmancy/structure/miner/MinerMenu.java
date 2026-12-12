package com.golemmancy.structure.miner;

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

/** Menu das Mineradoras: 6 espaços de saída, barra de progresso, modo Overworld/Nether e selos de upgrades. */
public class MinerMenu extends AbstractContainerMenu {
    public static final int OUTPUT_X = 35;
    public static final int OUTPUT_Y = 38;
    public static final int INVENTORY_Y = 88;

    private static final int PLAYER_START = MinerBlockEntity.OUTPUT_COUNT;
    private static final int HOTBAR_START = PLAYER_START + 27;
    private static final int END = HOTBAR_START + 9;

    @Nullable private final MinerBlockEntity miner;
    private final ContainerData data;
    private final BlockPos pos;

    public MinerMenu(int containerId, Inventory inventory, MinerBlockEntity miner) {
        this(containerId, inventory, miner, miner.getOutputs(), miner.getData(), miner.getBlockPos());
    }

    public MinerMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, inventory, buf.readBlockPos());
    }

    private MinerMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory,
                inventory.player.level().getBlockEntity(pos) instanceof MinerBlockEntity m ? m : null,
                new ItemStackHandler(MinerBlockEntity.OUTPUT_COUNT),
                new SimpleContainerData(MinerBlockEntity.DATA_COUNT), pos);
    }

    private MinerMenu(int containerId, Inventory inventory, @Nullable MinerBlockEntity miner,
                      IItemHandler outputs, ContainerData data, BlockPos pos) {
        super(ModMenus.MINER.get(), containerId);
        this.miner = miner;
        this.data = data;
        this.pos = pos;

        for (int i = 0; i < MinerBlockEntity.OUTPUT_COUNT; i++) {
            addSlot(new SlotItemHandler(outputs, i, OUTPUT_X + i * 18, OUTPUT_Y) {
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

    @Override
    public boolean stillValid(Player player) {
        return miner != null && !miner.isRemoved()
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
