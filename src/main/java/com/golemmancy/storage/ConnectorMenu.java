package com.golemmancy.storage;

import java.util.Optional;

import javax.annotation.Nullable;

import com.golemmancy.registry.ModMenus;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Tela do conector: o filtro (27 espaços "fantasmas") e a prioridade do inventário ligado.
 * Clicar num espaço com um item marca o item (sem gastar); com a mão vazia, limpa.
 * Shift + clique num item do inventário põe ele no filtro.
 */
public class ConnectorMenu extends AbstractContainerMenu {
    public static final int BUTTON_MODE = 0;
    public static final int BUTTON_CLEAR = 1;
    public static final int BUTTON_MINUS = 2;
    public static final int BUTTON_PLUS = 3;
    public static final int BUTTON_MINUS_10 = 4;
    public static final int BUTTON_PLUS_10 = 5;

    public static final int FILTER_Y = 84;
    public static final int INVENTORY_Y = 152;

    @Nullable private final ConnectorBlockEntity connector;
    private final BlockPos pos;
    /** Cliente: onde fica a interface da rede (vazio = solto). */
    private final Optional<BlockPos> networkPos;
    private final DataSlot deny = DataSlot.standalone();
    private final DataSlot priority = DataSlot.standalone();

    /** Servidor. */
    public ConnectorMenu(int containerId, Inventory inventory, ConnectorBlockEntity connector) {
        this(containerId, inventory, connector, connector.getBlockPos(), Optional.ofNullable(connector.getInterfacePos()),
                new FilterView(connector));
    }

    /** Cliente. */
    public ConnectorMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, inventory, null, buf.readBlockPos(),
                buf.readBoolean() ? Optional.of(buf.readBlockPos()) : Optional.empty(),
                new SimpleContainer(StorageFilter.SLOTS));
    }

    private ConnectorMenu(int containerId, Inventory inventory, @Nullable ConnectorBlockEntity connector, BlockPos pos,
                          Optional<BlockPos> networkPos, Container filter) {
        super(ModMenus.CONNECTOR.get(), containerId);
        this.connector = connector;
        this.pos = pos;
        this.networkPos = networkPos;
        for (int i = 0; i < StorageFilter.SLOTS; i++) {
            addSlot(new Slot(filter, i, 8 + (i % 9) * 18, FILTER_Y + (i / 9) * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }

                @Override
                public boolean mayPickup(Player player) {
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
        addDataSlot(deny);
        addDataSlot(priority);
    }

    /** O que o cliente precisa para abrir a tela. */
    public static void writeOpenData(RegistryFriendlyByteBuf buf, ConnectorBlockEntity connector) {
        buf.writeBlockPos(connector.getBlockPos());
        BlockPos network = connector.getInterfacePos();
        buf.writeBoolean(network != null);
        if (network != null) buf.writeBlockPos(network);
    }

    public Optional<BlockPos> getNetworkPos() {
        return networkPos;
    }

    public boolean isDeny() {
        return deny.get() != 0;
    }

    public int getPriority() {
        return priority.get();
    }

    @Override
    public void broadcastChanges() {
        if (connector != null) {
            deny.set(connector.getFilter().isDeny() ? 1 : 0);
            priority.set(connector.getFilter().priority());
        }
        super.broadcastChanges();
    }

    /** Clique num espaço do filtro: marca o item da mão (ou limpa, com a mão vazia). */
    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (slotId >= 0 && slotId < StorageFilter.SLOTS) {
            if (connector != null && (clickType == ClickType.PICKUP || clickType == ClickType.QUICK_MOVE)) {
                connector.getFilter().setItem(slotId, getCarried());
                connector.onFilterChanged();
            }
            return;
        }
        super.clicked(slotId, button, clickType, player);
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.index >= StorageFilter.SLOTS;
    }

    /** Shift + clique num item do inventário: entra no primeiro espaço livre do filtro. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (connector == null || index < StorageFilter.SLOTS) return ItemStack.EMPTY;
        ItemStack stack = slots.get(index).getItem();
        if (!stack.isEmpty()) {
            connector.getFilter().add(stack);
            connector.onFilterChanged();
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (connector == null) return false;
        StorageFilter filter = connector.getFilter();
        switch (id) {
            case BUTTON_MODE -> filter.setDeny(!filter.isDeny());
            case BUTTON_CLEAR -> filter.clear();
            case BUTTON_MINUS -> filter.setPriority(filter.priority() - 1);
            case BUTTON_PLUS -> filter.setPriority(filter.priority() + 1);
            case BUTTON_MINUS_10 -> filter.setPriority(filter.priority() - 10);
            case BUTTON_PLUS_10 -> filter.setPriority(filter.priority() + 10);
            default -> {
                return false;
            }
        }
        connector.onFilterChanged();
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        if (connector == null) return true;
        return !connector.isRemoved() && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }

    /** No servidor, os espaços do filtro mostram direto o filtro do conector. */
    private static final class FilterView extends SimpleContainer {
        private final ConnectorBlockEntity connector;

        FilterView(ConnectorBlockEntity connector) {
            super(StorageFilter.SLOTS);
            this.connector = connector;
        }

        @Override
        public ItemStack getItem(int index) {
            return connector.getFilter().getItem(index);
        }

        @Override
        public void setItem(int index, ItemStack stack) {
            connector.getFilter().setItem(index, stack);
        }

        @Override
        public ItemStack removeItem(int index, int count) {
            return ItemStack.EMPTY;
        }

        @Override
        public ItemStack removeItemNoUpdate(int index) {
            return ItemStack.EMPTY;
        }
    }
}
