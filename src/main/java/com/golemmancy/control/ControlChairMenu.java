package com.golemmancy.control;

import javax.annotation.Nullable;

import com.golemmancy.registry.ModMenus;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Menu da Cadeira de Controle: sincroniza telemetria do golem vinculado em tempo real. */
public class ControlChairMenu extends AbstractContainerMenu {
    private final BlockPos chairPos;
    private final String golemName;
    @Nullable private final ControlChairBlockEntity chair;
    private final ContainerData data;

    /** Servidor. */
    public ControlChairMenu(int containerId, Inventory inventory, ControlChairBlockEntity chair) {
        this(containerId, chair.getBlockPos(), chair.getLinkedGolemName(), chair, chair.getData());
    }

    /** Cliente. */
    public ControlChairMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, buf.readBlockPos(), buf.readUtf(64), null,
                new SimpleContainerData(ControlChairBlockEntity.DATA_COUNT));
    }

    private ControlChairMenu(int containerId, BlockPos chairPos, String golemName,
                             @Nullable ControlChairBlockEntity chair, ContainerData data) {
        super(ModMenus.CONTROL_CHAIR.get(), containerId);
        this.chairPos = chairPos;
        this.golemName = golemName;
        this.chair = chair;
        this.data = data;
        addDataSlots(data);
    }

    public BlockPos getChairPos() {
        return chairPos;
    }

    public String getGolemName() {
        return golemName;
    }

    public int getData(int index) {
        return data.get(index);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        if (chair == null || chair.isRemoved()) return false;
        return player.distanceToSqr(Vec3.atCenterOf(chairPos)) <= 64.0;
    }
}
