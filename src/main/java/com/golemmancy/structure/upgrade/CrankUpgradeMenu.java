package com.golemmancy.structure.upgrade;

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

/** Menu enxuto da Manivela 2×2: mostra estado, estrutura acoplada e aviso se encostar em 2+ estruturas. */
public class CrankUpgradeMenu extends AbstractContainerMenu {
    @Nullable private final CrankUpgradeBlockEntity crank;
    private final ContainerData data;
    private final BlockPos pos;

    public CrankUpgradeMenu(int containerId, Inventory inventory, CrankUpgradeBlockEntity crank) {
        this(containerId, crank, crank.getData(), crank.getBlockPos());
    }

    public CrankUpgradeMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, inventory, buf.readBlockPos());
    }

    private CrankUpgradeMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId,
                inventory.player.level().getBlockEntity(pos) instanceof CrankUpgradeBlockEntity be ? be : null,
                new SimpleContainerData(CrankUpgradeBlockEntity.DATA_COUNT), pos);
    }

    private CrankUpgradeMenu(int containerId, @Nullable CrankUpgradeBlockEntity crank, ContainerData data, BlockPos pos) {
        super(ModMenus.CRANK_UPGRADE.get(), containerId);
        this.crank = crank;
        this.data = data;
        this.pos = pos;
        addDataSlots(data);
    }

    public int getData(int index) {
        return data.get(index);
    }

    @Override
    public boolean stillValid(Player player) {
        return crank != null && !crank.isRemoved()
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < 144.0;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
