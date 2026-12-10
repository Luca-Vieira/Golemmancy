package com.golemmancy.structure.energy;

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

/** Tela do Gerador de Energia: mostra estado, reserva de rotação, produção e estações ligadas. */
public class PowerGeneratorMenu extends AbstractContainerMenu {
    @Nullable private final PowerGeneratorBlockEntity generator;
    private final ContainerData data;
    private final BlockPos pos;

    /** Servidor. */
    public PowerGeneratorMenu(int containerId, Inventory inventory, PowerGeneratorBlockEntity generator) {
        this(containerId, inventory, generator, generator.getData(), generator.getBlockPos());
    }

    /** Cliente. */
    public PowerGeneratorMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, inventory, buf.readBlockPos());
    }

    private PowerGeneratorMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory,
                inventory.player.level().getBlockEntity(pos) instanceof PowerGeneratorBlockEntity g ? g : null,
                new SimpleContainerData(PowerGeneratorBlockEntity.DATA_COUNT), pos);
    }

    private PowerGeneratorMenu(int containerId, Inventory inventory, @Nullable PowerGeneratorBlockEntity generator,
                               ContainerData data, BlockPos pos) {
        super(ModMenus.POWER_GENERATOR.get(), containerId);
        this.generator = generator;
        this.data = data;
        this.pos = pos;

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        }
        addDataSlots(data);
    }

    public int getData(int index) {
        return data.get(index);
    }

    @Override
    public boolean stillValid(Player player) {
        return generator != null && !generator.isRemoved()
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < 144.0;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
