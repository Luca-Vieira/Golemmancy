package com.golemmancy.structure.transport;

import javax.annotation.Nullable;

import com.golemmancy.network.DistantTransportPayload;
import com.golemmancy.registry.ModItems;
import com.golemmancy.registry.ModMenus;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;
import net.neoforged.neoforge.network.PacketDistributor;

/** Menu da Estação de Transporte Distante: slot de balões (Golem de Lã) + 6 slots de carga + nomes/modo. */
public class DistantTransportMenu extends AbstractContainerMenu {
    public static final int BALLOON_X = 14;
    public static final int CARGO_X = 52;
    public static final int SLOTS_Y = 78;
    public static final int INVENTORY_Y = 132;

    @Nullable private final DistantTransportBlockEntity station;
    @Nullable private final ServerPlayer viewer;
    private final ContainerData data;
    private final BlockPos pos;
    private String syncedStationName;
    private String syncedTargetName;
    @Nullable private Runnable onNamesSynced;

    public DistantTransportMenu(int containerId, Inventory playerInventory, DistantTransportBlockEntity station) {
        this(containerId, playerInventory, station, station.getItems(), station.getData(),
                station.getBlockPos(), station.getStationName(), station.getTargetName());
    }

    public DistantTransportMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf buf) {
        this(containerId, playerInventory, buf.readBlockPos());
    }

    private DistantTransportMenu(int containerId, Inventory playerInventory, BlockPos pos) {
        this(containerId, playerInventory,
                playerInventory.player.level().getBlockEntity(pos) instanceof DistantTransportBlockEntity s ? s : null,
                new ItemStackHandler(DistantTransportBlockEntity.SIZE),
                new SimpleContainerData(DistantTransportBlockEntity.DATA_COUNT),
                pos, "", "");
    }

    private DistantTransportMenu(int containerId, Inventory playerInventory,
                                 @Nullable DistantTransportBlockEntity station,
                                 ItemStackHandler items, ContainerData data,
                                 BlockPos pos, String stationName, String targetName) {
        super(ModMenus.DISTANT_TRANSPORT.get(), containerId);
        this.station = station;
        this.viewer = playerInventory.player instanceof ServerPlayer sp ? sp : null;
        this.data = data;
        this.pos = pos;
        this.syncedStationName = stationName;
        this.syncedTargetName = targetName;

        // Slot 0: Balões (Golems de Lã montados, máx. 4).
        addSlot(new SlotItemHandler(items, DistantTransportBlockEntity.BALLOON_SLOT, BALLOON_X, SLOTS_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(ModItems.ASSEMBLED_WOOL_GOLEM.get());
            }

            @Override
            public int getMaxStackSize() {
                return DistantTransportBlockEntity.MAX_BALLOONS;
            }
        });

        // Slots 1..6: Carga de envio ou recebimento.
        for (int i = 0; i < DistantTransportBlockEntity.CARGO_SLOTS; i++) {
            addSlot(new SlotItemHandler(items, DistantTransportBlockEntity.CARGO_START + i, CARGO_X + i * 18, SLOTS_Y));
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

    @Nullable
    public DistantTransportBlockEntity getStation() {
        return station;
    }

    public int getData(int index) {
        return data.get(index);
    }

    public String getSyncedStationName() {
        return syncedStationName;
    }

    public String getSyncedTargetName() {
        return syncedTargetName;
    }

    public void setOnNamesSynced(@Nullable Runnable listener) {
        this.onNamesSynced = listener;
    }

    public void applySyncedNames(String stationName, String targetName) {
        this.syncedStationName = stationName;
        this.syncedTargetName = targetName;
        if (onNamesSynced != null) onNamesSynced.run();
    }

    @Override
    public void sendAllDataToRemote() {
        super.sendAllDataToRemote();
        if (viewer != null && station != null) {
            PacketDistributor.sendToPlayer(viewer, new DistantTransportPayload(
                    containerId, DistantTransportPayload.ACTION_SYNC_NAMES,
                    station.getStationName(), station.getTargetName()));
        }
    }

    @Override
    public boolean stillValid(Player player) {
        return player.distanceToSqr(Vec3.atCenterOf(pos)) <= 64.0
                && (station == null || !station.isRemoved());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();

        if (index < DistantTransportBlockEntity.SIZE) {
            if (!moveItemStackTo(stack, DistantTransportBlockEntity.SIZE, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else {
            boolean moved = false;
            if (stack.is(ModItems.ASSEMBLED_WOOL_GOLEM.get())) {
                moved = moveItemStackTo(stack, DistantTransportBlockEntity.BALLOON_SLOT, DistantTransportBlockEntity.CARGO_START, false);
            }
            if (!moved && !moveItemStackTo(stack, DistantTransportBlockEntity.CARGO_START, DistantTransportBlockEntity.SIZE, false)) {
                return ItemStack.EMPTY;
            }
        }

        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }
}
