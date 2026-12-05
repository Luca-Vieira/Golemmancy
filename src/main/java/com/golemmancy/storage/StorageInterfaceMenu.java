package com.golemmancy.storage;

import java.util.Map;

import javax.annotation.Nullable;

import com.golemmancy.registry.ModMenus;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

/**
 * Tela da Interface: a lista mostra a rede inteira. Clicar num item <b>faz um pedido</b> (um golem de lã
 * busca e deixa na saída). Itens colocados na entrada são guardados pelos golems.
 */
public class StorageInterfaceMenu extends StorageMenu {
    public static final int ROWS = 4;
    public static final int INPUT_Y = GRID_Y + ROWS * 18 + 14;
    public static final int OUTPUT_Y = INPUT_Y + 32;
    public static final int BUTTON_CANCEL = 0;

    @Nullable private final StorageInterfaceBlockEntity network;
    private final BlockPos pos;
    private final DataSlot pending = DataSlot.standalone();

    /** Servidor. */
    public StorageInterfaceMenu(int containerId, Inventory inventory, StorageInterfaceBlockEntity network) {
        this(containerId, inventory, network, network.getBlockPos(), network.getInput(), network.getOutput());
    }

    /** Cliente. */
    public StorageInterfaceMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, inventory, null, buf.readBlockPos(),
                new ItemStackHandler(StorageInterfaceBlockEntity.BUFFER_SLOTS),
                new ItemStackHandler(StorageInterfaceBlockEntity.BUFFER_SLOTS));
    }

    private StorageInterfaceMenu(int containerId, Inventory inventory, @Nullable StorageInterfaceBlockEntity network,
                                 BlockPos pos, IItemHandler input, IItemHandler output) {
        super(ModMenus.STORAGE_INTERFACE.get(), containerId, inventory);
        this.network = network;
        this.pos = pos;
        for (int i = 0; i < StorageInterfaceBlockEntity.BUFFER_SLOTS; i++) {
            addSlot(new SlotItemHandler(input, i, GRID_X + i * 18, INPUT_Y));
        }
        for (int i = 0; i < StorageInterfaceBlockEntity.BUFFER_SLOTS; i++) {
            // A saída é só para tirar: quem coloca ali são os golems.
            addSlot(new SlotItemHandler(output, i, GRID_X + i * 18, OUTPUT_Y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
        }
        addPlayerInventory(inventory);
        addDataSlot(pending);
    }

    @Override
    public int gridRows() {
        return ROWS;
    }

    @Override
    public int inventoryY() {
        return OUTPUT_Y + 30;
    }

    @Override
    public String hintKey() {
        return "golemmancy.screen.storage.hint.interface";
    }

    /** Quantos itens pedidos ainda não chegaram (aparece na tela). */
    public int getPending() {
        return pending.get();
    }

    @Override
    public void broadcastChanges() {
        if (network != null) pending.set(Math.min(Short.MAX_VALUE, network.pendingCount()));
        super.broadcastChanges();
    }

    @Override
    protected Map<ItemKey, Long> computeContents() {
        return network == null || network.isRemoved() ? newContents() : network.contents();
    }

    @Override
    public void handleAction(ServerPlayer player, ItemStack item, Action action) {
        if (network == null || network.isRemoved()) return;
        switch (action) {
            case TAKE_STACK, TAKE_ONE, TAKE_TO_INVENTORY -> {
                if (item.isEmpty()) return;
                int wanted = action == Action.TAKE_ONE ? 1 : item.getMaxStackSize();
                int asked = network.request(item, wanted);
                player.displayClientMessage(asked > 0
                        ? Component.translatable("golemmancy.message.requested", asked, item.getHoverName())
                        : Component.translatable("golemmancy.message.request_none", item.getHoverName()), true);
            }
            case INSERT_CARRIED -> setCarried(StorageUtil.insert(network.getInput(), getCarried(), false));
            case INSERT_ONE -> {
                ItemStack carried = getCarried();
                if (carried.isEmpty()) return;
                if (StorageUtil.insert(network.getInput(), carried.copyWithCount(1), false).isEmpty()) carried.shrink(1);
            }
        }
        refreshSoon();
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == BUTTON_CANCEL && network != null) {
            network.cancelRequests();
            return true;
        }
        return false;
    }

    /** Shift + clique: da entrada ou da saída para o jogador; do jogador para a entrada. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int buffers = StorageInterfaceBlockEntity.BUFFER_SLOTS * 2;
        if (index < buffers) {
            if (!moveItemStackTo(stack, buffers, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, StorageInterfaceBlockEntity.BUFFER_SLOTS, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        if (network == null) return true;
        return !network.isRemoved() && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }
}
