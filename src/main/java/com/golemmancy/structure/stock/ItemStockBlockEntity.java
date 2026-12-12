package com.golemmancy.structure.stock;

import javax.annotation.Nullable;

import com.golemmancy.registry.ModBlockEntities;
import com.golemmancy.structure.StationControllerBlockEntity;
import com.golemmancy.structure.StationStatus;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Estoque de Itens (§8.7): guarda grande volume de poucos tipos para linhas de produção.
 * <ul>
 *   <li><b>Pequeno:</b> 1 tipo, até {@link #SLOT_CAPACITY} (4.096) itens.</li>
 *   <li><b>Grande:</b> até 4 tipos diferentes, {@link #SLOT_CAPACITY} itens cada.</li>
 * </ul>
 * Não precisa de operador; desmontar preserva os itens no controlador (quebrar o controlador solta tudo).
 */
public class ItemStockBlockEntity extends StationControllerBlockEntity implements MenuProvider {
    public static final int MAX_SLOTS = 4;
    /** Capacidade de cada compartimento: 64 pilhas de 64 = 4.096 itens (cabe no short do ContainerData). */
    public static final int SLOT_CAPACITY = 4096;

    public static final int DATA_SLOT_COUNT = 0;
    public static final int DATA_AMOUNT_START = 1;
    public static final int DATA_LOCK_MASK = 1 + MAX_SLOTS;
    public static final int DATA_COUNT = 2 + MAX_SLOTS;

    /** Cada compartimento guarda 1 template (count=1), a quantidade real (0..SLOT_CAPACITY) e se está travado no filtro. */
    private final ItemStack[] templates = new ItemStack[MAX_SLOTS];
    private final int[] counts = new int[MAX_SLOTS];
    private final boolean[] locked = new boolean[MAX_SLOTS];
    private final IItemHandler handler = new BulkItemHandler();

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            if (index == DATA_SLOT_COUNT) return getSlotCount();
            if (index == DATA_LOCK_MASK) {
                int mask = 0;
                for (int i = 0; i < MAX_SLOTS; i++) if (locked[i]) mask |= (1 << i);
                return mask;
            }
            int slot = index - DATA_AMOUNT_START;
            if (slot >= 0 && slot < MAX_SLOTS) return counts[slot];
            return 0;
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public ItemStockBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ITEM_STOCK.get(), pos, state);
        for (int i = 0; i < MAX_SLOTS; i++) {
            templates[i] = ItemStack.EMPTY;
        }
    }

    @Override
    public boolean needsOperator() {
        return false;
    }

    public int getSlotCount() {
        return getBlockState().getBlock() instanceof ItemStockBlock block ? block.getSlotCount() : 1;
    }

    public ItemStack getTemplate(int slot) {
        if (slot < 0 || slot >= MAX_SLOTS) return ItemStack.EMPTY;
        return (counts[slot] > 0 || locked[slot]) ? templates[slot] : ItemStack.EMPTY;
    }

    public boolean isLocked(int slot) {
        return slot >= 0 && slot < MAX_SLOTS && locked[slot];
    }

    /**
     * Configuração do jogador: trava o compartimento num item fantasma (sem consumir o item do jogador).
     * Se o compartimento já contém itens de outro tipo, não muda o tipo enquanto houver itens dentro.
     */
    public boolean setSlotFilter(int slot, ItemStack ghost) {
        if (slot < 0 || slot >= getSlotCount()) return false;
        if (ghost.isEmpty()) {
            locked[slot] = false;
            if (counts[slot] <= 0) templates[slot] = ItemStack.EMPTY;
            setChanged();
            return true;
        }
        if (counts[slot] > 0 && !ItemStack.isSameItemSameComponents(templates[slot], ghost)) return false;
        // Evita duplicar o mesmo item travado em dois compartimentos.
        for (int i = 0; i < getSlotCount(); i++) {
            if (i != slot && !getTemplate(i).isEmpty() && ItemStack.isSameItemSameComponents(getTemplate(i), ghost)) {
                return false;
            }
        }
        templates[slot] = ghost.copyWithCount(1);
        locked[slot] = true;
        setChanged();
        return true;
    }

    /** Alterna a trava do compartimento atual (se tiver item dentro ou filtro) ou limpa se já estiver travado e vazio. */
    public void toggleLock(int slot) {
        if (slot < 0 || slot >= getSlotCount()) return;
        if (locked[slot]) {
            locked[slot] = false;
            if (counts[slot] <= 0) templates[slot] = ItemStack.EMPTY;
        } else if (counts[slot] > 0 && !templates[slot].isEmpty()) {
            locked[slot] = true;
        }
        setChanged();
    }

    public int getCount(int slot) {
        return slot >= 0 && slot < MAX_SLOTS ? counts[slot] : 0;
    }

    public ContainerData getData() {
        return data;
    }

    /** Insere o máximo possível de {@code stack} (no compartimento compatível ou num vazio destravado); devolve o resto. */
    public ItemStack insertAny(ItemStack stack, boolean simulate) {
        if (stack.isEmpty()) return ItemStack.EMPTY;
        int slots = getSlotCount();
        // 1. Procura compartimento que já guarda ou está travado exatamente nesse item.
        for (int i = 0; i < slots; i++) {
            ItemStack tpl = getTemplate(i);
            if (!tpl.isEmpty() && ItemStack.isSameItemSameComponents(tpl, stack)) {
                return insertIntoSlot(i, stack, simulate);
            }
        }
        // 2. Senão, procura o primeiro compartimento vazio e destravado.
        for (int i = 0; i < slots; i++) {
            if (counts[i] == 0 && !locked[i]) {
                return insertIntoSlot(i, stack, simulate);
            }
        }
        return stack;
    }

    public ItemStack insertIntoSlot(int slot, ItemStack stack, boolean simulate) {
        if (slot < 0 || slot >= getSlotCount() || stack.isEmpty()) return stack;
        ItemStack current = getTemplate(slot);
        if (!current.isEmpty() && !ItemStack.isSameItemSameComponents(current, stack)) return stack;
        // Evita duplicar o mesmo tipo de item em dois compartimentos diferentes do Estoque Grande.
        if (current.isEmpty()) {
            for (int i = 0; i < getSlotCount(); i++) {
                if (i != slot && !getTemplate(i).isEmpty() && ItemStack.isSameItemSameComponents(getTemplate(i), stack)) {
                    return stack;
                }
            }
        }
        int space = SLOT_CAPACITY - counts[slot];
        if (space <= 0) return stack;
        int added = Math.min(space, stack.getCount());
        if (!simulate) {
            if (counts[slot] == 0 && !locked[slot]) templates[slot] = stack.copyWithCount(1);
            counts[slot] += added;
            setChanged();
        }
        return added == stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - added);
    }

    public ItemStack extractFromSlot(int slot, int maxAmount, boolean simulate) {
        if (slot < 0 || slot >= getSlotCount() || maxAmount <= 0 || counts[slot] <= 0) return ItemStack.EMPTY;
        int limit = Math.min(maxAmount, templates[slot].getMaxStackSize());
        int taken = Math.min(counts[slot], limit);
        ItemStack result = templates[slot].copyWithCount(taken);
        if (!simulate) {
            counts[slot] -= taken;
            if (counts[slot] <= 0) {
                counts[slot] = 0;
                if (!locked[slot]) templates[slot] = ItemStack.EMPTY;
            }
            setChanged();
        }
        return result;
    }

    @Override
    protected StationStatus work() {
        return StationStatus.READY;
    }

    @Override
    public IItemHandler getPortItemHandler() {
        return handler;
    }

    @Override
    public void dropContents() {
        if (level == null) return;
        for (int i = 0; i < MAX_SLOTS; i++) {
            while (counts[i] > 0 && !templates[i].isEmpty()) {
                int drop = Math.min(counts[i], templates[i].getMaxStackSize());
                Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
                        templates[i].copyWithCount(drop));
                counts[i] -= drop;
            }
            counts[i] = 0;
            templates[i] = ItemStack.EMPTY;
        }
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new ItemStockMenu(containerId, inventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag list = new ListTag();
        for (int i = 0; i < MAX_SLOTS; i++) {
            if ((counts[i] <= 0 && !locked[i]) || templates[i].isEmpty()) continue;
            CompoundTag entry = new CompoundTag();
            entry.putInt("Slot", i);
            entry.putInt("Count", counts[i]);
            entry.putBoolean("Locked", locked[i]);
            entry.put("Item", templates[i].save(registries));
            list.add(entry);
        }
        tag.put("Stock", list);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        for (int i = 0; i < MAX_SLOTS; i++) {
            templates[i] = ItemStack.EMPTY;
            counts[i] = 0;
            locked[i] = false;
        }
        ListTag list = tag.getList("Stock", Tag.TAG_COMPOUND);
        for (int n = 0; n < list.size(); n++) {
            CompoundTag entry = list.getCompound(n);
            int slot = entry.getInt("Slot");
            int count = Math.clamp(entry.getInt("Count"), 0, SLOT_CAPACITY);
            boolean lock = entry.getBoolean("Locked");
            ItemStack item = ItemStack.parseOptional(registries, entry.getCompound("Item"));
            if (slot >= 0 && slot < MAX_SLOTS && (count > 0 || lock) && !item.isEmpty()) {
                templates[slot] = item.copyWithCount(1);
                counts[slot] = count;
                locked[slot] = lock;
            }
        }
    }

    private class BulkItemHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return getSlotCount();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            if (slot < 0 || slot >= getSlotCount() || counts[slot] <= 0 || templates[slot].isEmpty()) {
                return ItemStack.EMPTY;
            }
            return templates[slot].copyWithCount(counts[slot]);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return insertIntoSlot(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return extractFromSlot(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return SLOT_CAPACITY;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot < 0 || slot >= getSlotCount() || stack.isEmpty()) return false;
            ItemStack current = getTemplate(slot);
            if (!current.isEmpty()) return ItemStack.isSameItemSameComponents(current, stack);
            for (int i = 0; i < getSlotCount(); i++) {
                if (i != slot && !getTemplate(i).isEmpty() && ItemStack.isSameItemSameComponents(getTemplate(i), stack)) {
                    return false;
                }
            }
            return true;
        }
    }
}
