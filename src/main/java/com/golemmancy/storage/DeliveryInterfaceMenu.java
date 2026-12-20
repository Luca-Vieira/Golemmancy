package com.golemmancy.storage;

import javax.annotation.Nullable;

import com.golemmancy.registry.ModMenus;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

/** Menu da Interface de Entrega: 6 slots fantasma de pedido contínuo + 9 Entrada + 9 Saída. */
public class DeliveryInterfaceMenu extends AbstractContainerMenu {
    public static final int BUTTON_CYCLE_AMOUNT = 0;

    public static final int GHOST_START = 0;
    public static final int INPUT_START = DeliveryInterfaceBlockEntity.REQUEST_SLOTS;
    public static final int OUTPUT_START = INPUT_START + DeliveryInterfaceBlockEntity.BUFFER_SLOTS;
    public static final int PLAYER_START = OUTPUT_START + DeliveryInterfaceBlockEntity.BUFFER_SLOTS;

    public static final int GHOST_Y = 24;
    public static final int INPUT_Y = 56;
    public static final int OUTPUT_Y = 88;
    public static final int INVENTORY_Y = 122;

    @Nullable private final DeliveryInterfaceBlockEntity blockEntity;
    private final ContainerData data;
    private final BlockPos pos;

    public DeliveryInterfaceMenu(int containerId, Inventory playerInventory, DeliveryInterfaceBlockEntity be) {
        this(containerId, playerInventory, be, be.getRequests(), be.getInput(), be.getOutput(), be.getData(), be.getBlockPos());
    }

    public DeliveryInterfaceMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf buf) {
        this(containerId, playerInventory, buf.readBlockPos());
    }

    private DeliveryInterfaceMenu(int containerId, Inventory playerInventory, BlockPos pos) {
        this(containerId, playerInventory,
                playerInventory.player.level().getBlockEntity(pos) instanceof DeliveryInterfaceBlockEntity d ? d : null,
                new ItemStackHandler(DeliveryInterfaceBlockEntity.REQUEST_SLOTS),
                new ItemStackHandler(DeliveryInterfaceBlockEntity.BUFFER_SLOTS),
                new ItemStackHandler(DeliveryInterfaceBlockEntity.BUFFER_SLOTS),
                new SimpleContainerData(DeliveryInterfaceBlockEntity.DATA_COUNT),
                pos);
    }

    private DeliveryInterfaceMenu(int containerId, Inventory playerInventory,
                                  @Nullable DeliveryInterfaceBlockEntity be,
                                  ItemStackHandler requests, ItemStackHandler input, ItemStackHandler output,
                                  ContainerData data, BlockPos pos) {
        super(ModMenus.DELIVERY_INTERFACE.get(), containerId);
        this.blockEntity = be;
        this.data = data;
        this.pos = pos;

        // 0..5: slots fantasma de pedidos contínuos (clique com item para definir; vazio para limpar).
        for (int i = 0; i < DeliveryInterfaceBlockEntity.REQUEST_SLOTS; i++) {
            addSlot(new SlotItemHandler(requests, i, 8 + i * 18, GHOST_Y) {
                @Override public boolean mayPlace(ItemStack stack) { return false; }
                @Override public boolean mayPickup(Player player) { return false; }
            });
        }
        // 6..14: Entrada (para enviar à rede via Golems de Lã).
        for (int i = 0; i < DeliveryInterfaceBlockEntity.BUFFER_SLOTS; i++) {
            addSlot(new SlotItemHandler(input, i, 8 + i * 18, INPUT_Y));
        }
        // 15..23: Saída (onde chegam os itens pedidos da rede).
        for (int i = 0; i < DeliveryInterfaceBlockEntity.BUFFER_SLOTS; i++) {
            addSlot(new SlotItemHandler(output, i, 8 + i * 18, OUTPUT_Y) {
                @Override public boolean mayPlace(ItemStack stack) { return false; }
            });
        }

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col, 8 + col * 18, INVENTORY_Y + 58));
        }
        addDataSlots(data);
    }

    public int getData(int index) {
        return data.get(index);
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (slotId >= GHOST_START && slotId < INPUT_START) {
            if (blockEntity != null) {
                ItemStack carried = getCarried();
                blockEntity.setRequestGhost(slotId - GHOST_START, carried.isEmpty() ? ItemStack.EMPTY : carried);
            }
            return;
        }
        super.clicked(slotId, button, clickType, player);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == BUTTON_CYCLE_AMOUNT && blockEntity != null) {
            blockEntity.cycleTargetAmount();
            return true;
        }
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        return player.distanceToSqr(Vec3.atCenterOf(pos)) <= 64.0
                && (blockEntity == null || !blockEntity.isRemoved());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < INPUT_START) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();

        if (index < PLAYER_START) {
            if (!moveItemStackTo(stack, PLAYER_START, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            if (!moveItemStackTo(stack, INPUT_START, OUTPUT_START, false)) return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }
}
