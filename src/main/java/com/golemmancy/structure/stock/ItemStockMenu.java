package com.golemmancy.structure.stock;

import javax.annotation.Nullable;

import com.golemmancy.registry.ModMenus;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Menu do Estoque de Itens: mostra os 1 ou 4 compartimentos de grande capacidade.
 * Cliques nos compartimentos são tratados no servidor via {@link #clickMenuButton(Player, int)}.
 */
public class ItemStockMenu extends AbstractContainerMenu {
    public static final int ACTION_PRIMARY = 0;   // deposita cursor ou retira 1 pilha
    public static final int ACTION_SINGLE = 1;    // retira 1 unidade (botão direito)
    public static final int ACTION_SHIFT = 2;     // retira 1 pilha direto para o inventário

    private static final int PLAYER_START = ItemStockBlockEntity.MAX_SLOTS;
    private static final int HOTBAR_START = PLAYER_START + 27;
    private static final int END = HOTBAR_START + 9;

    @Nullable private final ItemStockBlockEntity stock;
    private final Container preview;
    private final ContainerData data;
    private final BlockPos pos;

    public ItemStockMenu(int containerId, Inventory inventory, ItemStockBlockEntity stock) {
        this(containerId, inventory, stock, new PreviewContainer(stock), stock.getData(), stock.getBlockPos());
    }

    public ItemStockMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, inventory, buf.readBlockPos());
    }

    private ItemStockMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory,
                inventory.player.level().getBlockEntity(pos) instanceof ItemStockBlockEntity s ? s : null,
                new SimpleContainer(ItemStockBlockEntity.MAX_SLOTS),
                new SimpleContainerData(ItemStockBlockEntity.DATA_COUNT), pos);
    }

    private ItemStockMenu(int containerId, Inventory inventory, @Nullable ItemStockBlockEntity stock,
                          Container preview, ContainerData data, BlockPos pos) {
        super(ModMenus.ITEM_STOCK.get(), containerId);
        this.stock = stock;
        this.preview = preview;
        this.data = data;
        this.pos = pos;

        // Slots ocultos (fora da tela) apenas para sincronizar o ItemStack de cada compartimento ao cliente.
        for (int i = 0; i < ItemStockBlockEntity.MAX_SLOTS; i++) {
            addSlot(new PreviewSlot(preview, i));
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 94 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, 152));
        }
        addDataSlots(data);
    }

    public int getSlotCount() {
        return Math.clamp(data.get(ItemStockBlockEntity.DATA_SLOT_COUNT), 1, ItemStockBlockEntity.MAX_SLOTS);
    }

    public int getCount(int slot) {
        return data.get(ItemStockBlockEntity.DATA_AMOUNT_START + slot);
    }

    public ItemStack getPreviewItem(int slot) {
        return slot >= 0 && slot < ItemStockBlockEntity.MAX_SLOTS ? preview.getItem(slot) : ItemStack.EMPTY;
    }

    public static int encodeButton(int slot, int action) {
        return slot * 4 + action;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (stock == null || stock.isRemoved()) return false;
        int slot = id / 4;
        int action = id % 4;
        if (slot < 0 || slot >= stock.getSlotCount()) return false;

        ItemStack carried = getCarried();
        if (!carried.isEmpty()) {
            // Deposita o item segurado no cursor neste compartimento.
            ItemStack remainder = stock.insertIntoSlot(slot, carried, false);
            setCarried(remainder);
            broadcastChanges();
            return true;
        }

        if (action == ACTION_SHIFT) {
            ItemStack extracted = stock.extractFromSlot(slot, 64, false);
            if (!extracted.isEmpty()) {
                moveItemStackTo(extracted, PLAYER_START, END, true);
                if (!extracted.isEmpty()) {
                    // Se o inventário do jogador encheu, devolve o resto ao estoque sem perder nada.
                    stock.insertIntoSlot(slot, extracted, false);
                }
            }
            broadcastChanges();
            return true;
        }

        int wanted = action == ACTION_SINGLE ? 1 : 64;
        ItemStack extracted = stock.extractFromSlot(slot, wanted, false);
        if (!extracted.isEmpty()) {
            setCarried(extracted);
        }
        broadcastChanges();
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        return stock != null && !stock.isRemoved()
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < 144.0;
    }

    /** Shift + clique no inventário do jogador deposita direto no Estoque de Itens. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (stock == null || index < PLAYER_START) return ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        ItemStack remainder = stock.insertAny(stack, false);
        if (remainder.getCount() == original.getCount()) return ItemStack.EMPTY;
        slot.setByPlayer(remainder);
        broadcastChanges();
        return original;
    }

    private static class PreviewSlot extends Slot {
        PreviewSlot(Container container, int index) {
            super(container, index, -2000, -2000);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }

        @Override
        public boolean isActive() {
            return false;
        }
    }

    private static class PreviewContainer implements Container {
        private final ItemStockBlockEntity stock;

        PreviewContainer(ItemStockBlockEntity stock) {
            this.stock = stock;
        }

        @Override
        public int getContainerSize() {
            return ItemStockBlockEntity.MAX_SLOTS;
        }

        @Override
        public boolean isEmpty() {
            for (int i = 0; i < ItemStockBlockEntity.MAX_SLOTS; i++) {
                if (!getItem(i).isEmpty()) return false;
            }
            return true;
        }

        @Override
        public ItemStack getItem(int slot) {
            return stock.getTemplate(slot);
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            return ItemStack.EMPTY;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            return ItemStack.EMPTY;
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
        }

        @Override
        public void setChanged() {
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }

        @Override
        public void clearContent() {
        }
    }
}
