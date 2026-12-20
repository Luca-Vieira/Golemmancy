package com.golemmancy.storage;

import javax.annotation.Nullable;

import com.golemmancy.registry.ModBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Dados da Interface de Entrega (§8.6, D96):
 * <ul>
 *   <li><b>Entrada (9 slots):</b> jogador ou golems terrestres deixam itens; golems de lã levam para a rede.</li>
 *   <li><b>Pedidos contínuos (6 slots fantasma):</b> itens que os golems de lã mantêm abastecidos na Saída
 *       (meta de 16, 32 ou 64 por slot).</li>
 *   <li><b>Saída (9 slots):</b> jogador ou golems terrestres retiram os itens entregues pela rede.</li>
 * </ul>
 */
public class DeliveryInterfaceBlockEntity extends BlockEntity implements MenuProvider {
    public static final int BUFFER_SLOTS = 9;
    public static final int REQUEST_SLOTS = 6;
    public static final int[] TARGET_AMOUNTS = {16, 32, 64};

    public static final int DATA_LINKED = 0;
    public static final int DATA_TARGET_AMOUNT = 1;
    public static final int DATA_COUNT = 2;

    @Nullable private BlockPos interfacePos;
    private int targetAmountIndex = 0;

    private final ItemStackHandler input = handler(BUFFER_SLOTS);
    private final ItemStackHandler output = handler(BUFFER_SLOTS);
    private final ItemStackHandler requests = new ItemStackHandler(REQUEST_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }
    };
    private final IItemHandler golemPortHandler = new GolemPortHandler();

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_LINKED -> getInterface() != null ? 1 : 0;
                case DATA_TARGET_AMOUNT -> getTargetAmount();
                default -> 0;
            };
        }

        @Override public void set(int index, int value) {}
        @Override public int getCount() { return DATA_COUNT; }
    };

    public DeliveryInterfaceBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DELIVERY_INTERFACE.get(), pos, state);
    }

    private ItemStackHandler handler(int size) {
        return new ItemStackHandler(size) {
            @Override
            protected void onContentsChanged(int slot) {
                setChanged();
            }
        };
    }

    public ItemStackHandler getInput() {
        return input;
    }

    public ItemStackHandler getOutput() {
        return output;
    }

    public ItemStackHandler getRequests() {
        return requests;
    }

    public ContainerData getData() {
        return data;
    }

    /** Capability sem lado: golems terrestres inserem na Entrada e retiram da Saída! */
    public IItemHandler getGolemItemHandler() {
        return golemPortHandler;
    }

    public int getTargetAmount() {
        return TARGET_AMOUNTS[Math.floorMod(targetAmountIndex, TARGET_AMOUNTS.length)];
    }

    public void cycleTargetAmount() {
        targetAmountIndex = (targetAmountIndex + 1) % TARGET_AMOUNTS.length;
        setChanged();
    }

    public void setRequestGhost(int slot, ItemStack stack) {
        if (slot < 0 || slot >= REQUEST_SLOTS) return;
        requests.setStackInSlot(slot, stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1));
        setChanged();
    }

    @Nullable
    public BlockPos getInterfacePos() {
        return interfacePos;
    }

    @Nullable
    public StorageInterfaceBlockEntity getInterface() {
        if (interfacePos == null || level == null || !level.isLoaded(interfacePos)) return null;
        return level.getBlockEntity(interfacePos) instanceof StorageInterfaceBlockEntity network ? network : null;
    }

    public void setInterfacePos(@Nullable BlockPos pos) {
        this.interfacePos = pos == null ? null : pos.immutable();
        setChanged();
        if (level != null && !level.isClientSide) {
            BlockState state = getBlockState();
            boolean linked = pos != null;
            if (state.hasProperty(DeliveryInterfaceBlock.LINKED) && state.getValue(DeliveryInterfaceBlock.LINKED) != linked) {
                level.setBlock(worldPosition, state.setValue(DeliveryInterfaceBlock.LINKED, linked), Block.UPDATE_CLIENTS);
            }
        }
    }

    @Nullable
    public StorageInterfaceBlockEntity linkToNearest(@Nullable BlockPos except) {
        if (level == null || level.isClientSide) return null;
        StorageInterfaceBlockEntity network = StorageNetworks.nearestInterface(level, worldPosition, except);
        StorageInterfaceBlockEntity old = getInterface();
        if (old != null && old != network) old.removeDeliveryInterface(worldPosition);
        if (network != null) network.addDeliveryInterface(worldPosition);
        setInterfacePos(network == null ? null : network.getBlockPos());
        return network;
    }

    /** Retira itens da Entrada para um golem de lã levar ao armazenamento. */
    public ItemStack takeFromInput(int slot, int max) {
        if (slot < 0 || slot >= BUFFER_SLOTS || max <= 0) return ItemStack.EMPTY;
        return input.extractItem(slot, max, false);
    }

    /** Devolve à Entrada o que não coube no armazenamento. */
    public ItemStack returnToInput(ItemStack stack) {
        return StorageUtil.insert(input, stack, false);
    }

    /** Recebe na Saída o item trazido por um golem de lã. */
    public ItemStack deliver(ItemStack stack) {
        return StorageUtil.insert(output, stack, false);
    }

    public void dropContents() {
        if (level == null) return;
        for (ItemStackHandler h : java.util.List.of(input, output)) {
            for (int i = 0; i < h.getSlots(); i++) {
                ItemStack s = h.getStackInSlot(i);
                if (!s.isEmpty()) {
                    Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), s);
                    h.setStackInSlot(i, ItemStack.EMPTY);
                }
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (interfacePos != null) tag.putLong("Interface", interfacePos.asLong());
        tag.putInt("TargetAmountIdx", targetAmountIndex);
        tag.put("Input", input.serializeNBT(registries));
        tag.put("Output", output.serializeNBT(registries));
        tag.put("Requests", requests.serializeNBT(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        interfacePos = tag.contains("Interface") ? BlockPos.of(tag.getLong("Interface")) : null;
        targetAmountIndex = Math.floorMod(tag.getInt("TargetAmountIdx"), TARGET_AMOUNTS.length);
        if (tag.contains("Input")) input.deserializeNBT(registries, tag.getCompound("Input"));
        if (tag.contains("Output")) output.deserializeNBT(registries, tag.getCompound("Output"));
        if (tag.contains("Requests")) requests.deserializeNBT(registries, tag.getCompound("Requests"));
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.golemmancy.delivery_interface");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new DeliveryInterfaceMenu(containerId, inventory, this);
    }

    /** Golems terrestres inserem nos slots 0..8 (Entrada) e extraem dos slots 9..17 (Saída). */
    private class GolemPortHandler implements IItemHandler {
        @Override public int getSlots() { return BUFFER_SLOTS * 2; }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot < BUFFER_SLOTS ? input.getStackInSlot(slot) : output.getStackInSlot(slot - BUFFER_SLOTS);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot < 0 || slot >= BUFFER_SLOTS) return stack;
            return input.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot < BUFFER_SLOTS || slot >= BUFFER_SLOTS * 2) return ItemStack.EMPTY;
            return output.extractItem(slot - BUFFER_SLOTS, amount, simulate);
        }

        @Override public int getSlotLimit(int slot) { return 64; }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot >= 0 && slot < BUFFER_SLOTS;
        }
    }
}
