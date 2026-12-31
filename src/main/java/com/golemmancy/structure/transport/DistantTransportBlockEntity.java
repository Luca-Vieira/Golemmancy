package com.golemmancy.structure.transport;

import java.util.List;

import javax.annotation.Nullable;

import com.golemmancy.registry.ModBlockEntities;
import com.golemmancy.registry.ModItems;
import com.golemmancy.structure.StationControllerBlockEntity;
import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.upgrade.StructureUpgradeBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.wrapper.RangedWrapper;

/**
 * Estação de Transporte Distante (§8.3): envia e recebe lotes de itens entre bases (inclusive em
 * chunks descarregados ou outras dimensões) usando balões de Golem de Lã e correio global.
 *
 * <ul>
 *   <li><b>Modo Envio:</b> exige 1 a 4 Golems de Lã montados no slot de balões e um nome de destino.
 *       Cada balão carrega 16 itens (até 64 por viagem) e acelera o despacho.</li>
 *   <li><b>Modo Recebimento:</b> puxa automaticamente pacotes pendentes do correio do seu endereço
 *       para os 6 slots de carga, onde golems retiram pelos Portos de Golem (não exige operador).</li>
 *   <li><b>Entre dimensões:</b> consome 500 RF de um Upgrade de Energia acoplado por viagem.</li>
 * </ul>
 */
public class DistantTransportBlockEntity extends StationControllerBlockEntity implements MenuProvider {
    public static final int BALLOON_SLOT = 0;
    public static final int CARGO_START = 1;
    public static final int CARGO_SLOTS = 6;
    public static final int SIZE = CARGO_START + CARGO_SLOTS;

    public static final int MAX_BALLOONS = 4;
    public static final int ITEMS_PER_BALLOON = 16;
    public static final int BASE_TICKS = 100;
    public static final int CROSS_DIM_RF = 500;

    public static final int DATA_PROGRESS = 0;
    public static final int DATA_TOTAL = 1;
    public static final int DATA_STATUS = 2;
    public static final int DATA_MODE = 3; // 0 = Envio, 1 = Recebimento
    public static final int DATA_BALLOONS = 4;
    public static final int DATA_MAIL = 5;
    public static final int DATA_CROSS_DIM = 6;
    public static final int DATA_UPGRADES = 7;
    public static final int DATA_COUNT = 8;

    private final ItemStackHandler items = new ItemStackHandler(SIZE) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }

        @Override
        public int getSlotLimit(int slot) {
            return slot == BALLOON_SLOT ? MAX_BALLOONS : super.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot == BALLOON_SLOT) {
                return stack.is(ModItems.ASSEMBLED_WOOL_GOLEM.get());
            }
            return true;
        }
    };
    private final IItemHandler cargoWrapper = new RangedWrapper(items, CARGO_START, SIZE);
    private final IItemHandler portHandler = new PortItemHandler();

    private boolean receiveMode;
    private String stationName = "";
    private String targetName = "";
    private int progress;
    private int workTotal = BASE_TICKS;
    private int cachedMailCount;
    private boolean cachedCrossDim;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_PROGRESS -> progress;
                case DATA_TOTAL -> workTotal;
                case DATA_STATUS -> getStatus().ordinal();
                case DATA_MODE -> receiveMode ? 1 : 0;
                case DATA_BALLOONS -> getBalloonCount();
                case DATA_MAIL -> cachedMailCount;
                case DATA_CROSS_DIM -> cachedCrossDim ? 1 : 0;
                case DATA_UPGRADES -> getUpgradeSummaryMask();
                default -> 0;
            };
        }

        @Override public void set(int index, int value) {}
        @Override public int getCount() { return DATA_COUNT; }
    };

    public DistantTransportBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.DISTANT_TRANSPORT.get(), pos, state);
    }

    public ItemStackHandler getItems() {
        return items;
    }

    public ContainerData getData() {
        return data;
    }

    public boolean isReceiveMode() {
        return receiveMode;
    }

    public void setReceiveMode(boolean receiveMode) {
        if (this.receiveMode != receiveMode) {
            this.receiveMode = receiveMode;
            this.progress = 0;
            setChanged();
        }
    }

    public void toggleMode() {
        setReceiveMode(!receiveMode);
    }

    public String getStationName() {
        return stationName;
    }

    public String getTargetName() {
        return targetName;
    }

    public int getBalloonCount() {
        ItemStack s = items.getStackInSlot(BALLOON_SLOT);
        return s.is(ModItems.ASSEMBLED_WOOL_GOLEM.get()) ? Math.min(MAX_BALLOONS, s.getCount()) : 0;
    }

    public void setNames(String rawStation, String rawTarget) {
        this.stationName = DistantTransportSavedData.sanitizeName(rawStation);
        this.targetName = DistantTransportSavedData.sanitizeName(rawTarget);
        this.progress = 0;
        registerToGlobal();
        setChanged();
    }

    /** Avança o destino para a próxima estação registrada (pulando o próprio nome). */
    public void cycleTarget() {
        if (!(level instanceof ServerLevel serverLevel)) return;
        DistantTransportSavedData saved = DistantTransportSavedData.get(serverLevel);
        List<String> all = saved.listNames();
        String selfKey = DistantTransportSavedData.normalizeKey(stationName);
        List<String> candidates = all.stream()
                .filter(n -> !DistantTransportSavedData.normalizeKey(n).equals(selfKey))
                .toList();
        if (candidates.isEmpty()) return;

        String curKey = DistantTransportSavedData.normalizeKey(targetName);
        int idx = -1;
        for (int i = 0; i < candidates.size(); i++) {
            if (DistantTransportSavedData.normalizeKey(candidates.get(i)).equals(curKey)) {
                idx = i;
                break;
            }
        }
        this.targetName = candidates.get((idx + 1) % candidates.size());
        this.progress = 0;
        setChanged();
    }

    @Override
    public boolean needsOperator() {
        // Modo Recebimento puxa encomendas passivamente; Modo Envio precisa de operador para despachar.
        return !receiveMode;
    }

    @Override
    public Component tryForm() {
        boolean wasFormed = isFormed();
        Component msg = super.tryForm();
        if (!wasFormed && isFormed()) {
            if (stationName.isEmpty()) {
                stationName = "Posto-" + Math.abs(worldPosition.hashCode() % 1000);
            }
            registerToGlobal();
            setChanged();
        }
        return msg;
    }

    @Override
    public void unform(@Nullable BlockPos brokenPos) {
        unregisterFromGlobal();
        super.unform(brokenPos);
    }

    public void registerToGlobal() {
        if (level instanceof ServerLevel serverLevel && isFormed()) {
            DistantTransportSavedData.get(serverLevel).registerStation(stationName, serverLevel, worldPosition);
        }
    }

    public void unregisterFromGlobal() {
        if (level instanceof ServerLevel serverLevel) {
            DistantTransportSavedData.get(serverLevel).unregisterStation(serverLevel, worldPosition);
        }
    }

    @Override
    protected StationStatus work() {
        if (!(level instanceof ServerLevel serverLevel)) return StationStatus.NOT_FORMED;
        DistantTransportSavedData saved = DistantTransportSavedData.get(serverLevel);

        if (receiveMode) {
            return workReceive(serverLevel, saved);
        }
        return workSend(serverLevel, saved);
    }

    private StationStatus workReceive(ServerLevel serverLevel, DistantTransportSavedData saved) {
        cachedCrossDim = false;
        cachedMailCount = saved.getPendingItemCount(stationName);
        if (stationName.isEmpty()) {
            setLit(false);
            return StationStatus.NO_INPUT;
        }
        if (cachedMailCount <= 0) {
            setLit(false);
            return StationStatus.READY;
        }
        // Puxa do correio a cada 10 ticks para manter custo próximo de zero.
        if ((serverLevel.getGameTime() % 10L) == 0L) {
            int pulled = saved.dequeueToHandler(stationName, cargoWrapper);
            cachedMailCount = saved.getPendingItemCount(stationName);
            if (pulled > 0) {
                setLit(true);
                return StationStatus.WORKING;
            }
            if (cachedMailCount > 0) {
                setLit(false);
                return StationStatus.OUTPUT_FULL;
            }
        }
        setLit(cachedMailCount > 0);
        return cachedMailCount > 0 ? StationStatus.WORKING : StationStatus.READY;
    }

    private StationStatus workSend(ServerLevel serverLevel, DistantTransportSavedData saved) {
        int balloons = getBalloonCount();
        cachedMailCount = saved.getPendingItemCount(targetName);

        if (balloons <= 0 || targetName.isEmpty() || !hasAnyCargo()) {
            progress = 0;
            cachedCrossDim = false;
            setLit(false);
            return StationStatus.NO_INPUT;
        }

        // Checa se o destino conhecido está em outra dimensão.
        DistantTransportSavedData.StationEntry dest = saved.getStation(targetName);
        String myDim = serverLevel.dimension().location().toString();
        boolean crossDim = dest != null && !dest.dimensionId().equals(myDim);
        cachedCrossDim = crossDim;

        if (crossDim) {
            if (!hasUpgrade(StructureUpgradeBlock.Kind.ENERGY)) {
                progress = 0;
                setLit(false);
                return StationStatus.MISSING_UPGRADE;
            }
            if (!hasUpgradeEnergy(setting("cross_dim_rf", CROSS_DIM_RF))) {
                setLit(false);
                return StationStatus.NO_ENERGY;
            }
        }

        if (!saved.canAcceptMail(targetName)) {
            setLit(false);
            return StationStatus.OUTPUT_FULL;
        }

        var op = getOperatorGolem();
        if (op != null && (serverLevel.getGameTime() & 1L) == 0L) {
            op.drainWind(1);
        }

        float balloonSpeed = 1.0F + 0.25F * (balloons - 1);
        float opSpeed = op == null ? 1.0F : op.getStationSpeedMultiplier();
        workTotal = Math.max(25, Math.round(setting("work_ticks", BASE_TICKS) / (balloonSpeed * opSpeed * getUpgradeSpeedMultiplier())));
        setLit(true);

        if (++progress >= workTotal) {
            progress = 0;
            int budget = balloons * ITEMS_PER_BALLOON;
            int dispatched = dispatchCargo(saved, targetName, budget);
            if (dispatched > 0) {
                if (crossDim) consumeUpgradeEnergy(setting("cross_dim_rf", CROSS_DIM_RF));
                spawnBalloonParticles(serverLevel);
                cachedMailCount = saved.getPendingItemCount(targetName);
                setChanged();
            }
        }
        return StationStatus.WORKING;
    }

    private boolean hasAnyCargo() {
        for (int i = CARGO_START; i < SIZE; i++) {
            if (!items.getStackInSlot(i).isEmpty()) return true;
        }
        return false;
    }

    private int dispatchCargo(DistantTransportSavedData saved, String destination, int maxItems) {
        int remainingBudget = maxItems;
        int sentTotal = 0;
        for (int i = CARGO_START; i < SIZE && remainingBudget > 0; i++) {
            ItemStack inSlot = items.getStackInSlot(i);
            if (inSlot.isEmpty()) continue;
            int toTake = Math.min(remainingBudget, inSlot.getCount());
            ItemStack batch = inSlot.copyWithCount(toTake);
            ItemStack leftover = saved.enqueueMail(destination, batch);
            int sent = toTake - leftover.getCount();
            if (sent > 0) {
                items.extractItem(i, sent, false);
                remainingBudget -= sent;
                sentTotal += sent;
            }
        }
        return sentTotal;
    }

    private void spawnBalloonParticles(ServerLevel serverLevel) {
        serverLevel.sendParticles(ParticleTypes.CLOUD,
                worldPosition.getX() + 0.5, worldPosition.getY() + 3.2, worldPosition.getZ() + 0.5,
                10, 0.45, 0.5, 0.45, 0.06);
    }

    @Override
    protected void onIdle() {
        setLit(false);
    }

    @Nullable
    @Override
    public IItemHandler getPortItemHandler() {
        return isFormed() ? portHandler : null;
    }

    @Override
    public void dropContents() {
        if (level == null) return;
        for (int i = 0; i < SIZE; i++) {
            ItemStack s = items.getStackInSlot(i);
            if (!s.isEmpty()) {
                Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), s);
                items.setStackInSlot(i, ItemStack.EMPTY);
            }
        }
    }

    public void writeMenuOpenData(RegistryFriendlyByteBuf buf) {
        buf.writeBlockPos(worldPosition);
        buf.writeUtf(stationName, 24);
        buf.writeUtf(targetName, 24);
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new DistantTransportMenu(containerId, playerInventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        tag.putBoolean("ReceiveMode", receiveMode);
        tag.putString("StationName", stationName);
        tag.putString("TargetName", targetName);
        tag.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Items")) items.deserializeNBT(registries, tag.getCompound("Items"));
        receiveMode = tag.getBoolean("ReceiveMode");
        stationName = DistantTransportSavedData.sanitizeName(tag.getString("StationName"));
        targetName = DistantTransportSavedData.sanitizeName(tag.getString("TargetName"));
        progress = tag.getInt("Progress");
    }

    private class PortItemHandler implements IItemHandler {
        @Override public int getSlots() { return CARGO_SLOTS; }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.getStackInSlot(CARGO_START + slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (receiveMode) return stack;
            return items.insertItem(CARGO_START + slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (!receiveMode) return ItemStack.EMPTY;
            return items.extractItem(CARGO_START + slot, amount, simulate);
        }

        @Override public int getSlotLimit(int slot) { return items.getSlotLimit(CARGO_START + slot); }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return !receiveMode;
        }
    }
}
