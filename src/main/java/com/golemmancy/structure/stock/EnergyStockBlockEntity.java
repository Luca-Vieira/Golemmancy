package com.golemmancy.structure.stock;

import javax.annotation.Nullable;

import com.golemmancy.registry.ModBlockEntities;
import com.golemmancy.structure.StationControllerBlockEntity;
import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.energy.RotationNetwork;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Estoque de Energia / RF (§8.7): armazena RF (FE do NeoForge) em grande volume para a produção.
 * <ul>
 *   <li><b>Pequeno:</b> 100.000 RF (2.000 RF/t), 1 Porto de Rotação + 1 Porto de Golem.</li>
 *   <li><b>Grande:</b> 500.000 RF (8.000 RF/t), 2 Portos de Rotação + 2 Portos de Golem.</li>
 * </ul>
 * Também pode ser carregado por um Gerador de Energia conectado aos seus Portos de Rotação
 * ({@link #RF_PER_ROTATION} RF por unidade de rotação). Não precisa de operador.
 */
public class EnergyStockBlockEntity extends StationControllerBlockEntity implements MenuProvider {
    /** Regra de fluxo configurada pelo jogador na tela do Estoque de Energia. */
    public enum TransferMode {
        BOTH(true, true),
        INPUT_ONLY(true, false),
        OUTPUT_ONLY(false, true);

        public final boolean allowIn;
        public final boolean allowOut;

        TransferMode(boolean allowIn, boolean allowOut) {
            this.allowIn = allowIn;
            this.allowOut = allowOut;
        }

        public TransferMode next() {
            TransferMode[] all = values();
            return all[(ordinal() + 1) % all.length];
        }

        public static TransferMode byOrdinal(int ordinal) {
            TransferMode[] all = values();
            return ordinal >= 0 && ordinal < all.length ? all[ordinal] : BOTH;
        }
    }

    public static final int SMALL_CAPACITY = 100_000;
    public static final int LARGE_CAPACITY = 500_000;
    public static final int SMALL_MAX_IO = 2_000;
    public static final int LARGE_MAX_IO = 8_000;
    /** Conversão ao receber rotação de um Gerador de Energia pelos Portos de Rotação. */
    public static final int RF_PER_ROTATION = 10;

    // 32-bit values split into 2×16-bit slots for ContainerData sync.
    public static final int DATA_ENERGY_LO = 0;
    public static final int DATA_ENERGY_HI = 1;
    public static final int DATA_CAP_LO = 2;
    public static final int DATA_CAP_HI = 3;
    public static final int DATA_IO = 4;
    public static final int DATA_MODE = 5;
    public static final int DATA_COUNT = 6;

    private static final IItemHandler EMPTY_ITEMS = new ItemStackHandler(0);

    private int energy;
    private TransferMode transferMode = TransferMode.BOTH;
    private final IEnergyStorage energyStorage = new StockEnergyStorage();

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            int cap = getMaxEnergy();
            return switch (index) {
                case DATA_ENERGY_LO -> energy & 0xFFFF;
                case DATA_ENERGY_HI -> (energy >>> 16) & 0xFFFF;
                case DATA_CAP_LO -> cap & 0xFFFF;
                case DATA_CAP_HI -> (cap >>> 16) & 0xFFFF;
                case DATA_IO -> getMaxTransfer();
                case DATA_MODE -> transferMode.ordinal();
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    };

    public EnergyStockBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ENERGY_STOCK.get(), pos, state);
    }

    @Override
    public boolean needsOperator() {
        return false;
    }

    public boolean isLarge() {
        return getBlockState().getBlock() instanceof EnergyStockBlock block && block.isLarge();
    }

    public int getMaxEnergy() {
        return isLarge() ? LARGE_CAPACITY : SMALL_CAPACITY;
    }

    public int getMaxTransfer() {
        return isLarge() ? LARGE_MAX_IO : SMALL_MAX_IO;
    }

    public int getEnergyStored() {
        return energy;
    }

    public TransferMode getTransferMode() {
        return transferMode;
    }

    public void cycleTransferMode() {
        this.transferMode = this.transferMode.next();
        setChanged();
    }

    public void setTransferMode(TransferMode mode) {
        this.transferMode = mode;
        setChanged();
    }

    public IEnergyStorage getEnergyStorage() {
        return energyStorage;
    }

    public ContainerData getData() {
        return data;
    }

    /** Recebe rotação de um Gerador ligado ao Porto de Rotação e converte em RF; devolve quanta rotação foi consumida. */
    public int receiveRotation(int rotationAmount) {
        if (!isFormed() || !transferMode.allowIn || rotationAmount <= 0) return 0;
        int cap = getMaxEnergy();
        int spaceRf = cap - energy;
        if (spaceRf < RF_PER_ROTATION) return 0;
        int acceptedRot = Math.min(rotationAmount, spaceRf / RF_PER_ROTATION);
        if (acceptedRot <= 0) return 0;
        energy += acceptedRot * RF_PER_ROTATION;
        setChanged();
        return acceptedRot;
    }

    @Override
    protected void onFormed() {
        RotationNetwork.markTopologyDirty();
    }

    @Override
    protected void onUnformed() {
        RotationNetwork.markTopologyDirty();
    }

    @Override
    protected StationStatus work() {
        return StationStatus.READY;
    }

    @Override
    public IItemHandler getPortItemHandler() {
        return EMPTY_ITEMS;
    }

    @Override
    public void dropContents() {
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new EnergyStockMenu(containerId, inventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Energy", energy);
        tag.putInt("TransferMode", transferMode.ordinal());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        energy = Math.clamp(tag.getInt("Energy"), 0, getMaxEnergy());
        transferMode = TransferMode.byOrdinal(tag.getInt("TransferMode"));
    }

    private class StockEnergyStorage implements IEnergyStorage {
        @Override
        public int receiveEnergy(int toReceive, boolean simulate) {
            if (!isFormed() || !transferMode.allowIn || toReceive <= 0) return 0;
            int accepted = Math.min(getMaxEnergy() - energy, Math.min(getMaxTransfer(), toReceive));
            if (accepted > 0 && !simulate) {
                energy += accepted;
                setChanged();
            }
            return accepted;
        }

        @Override
        public int extractEnergy(int toExtract, boolean simulate) {
            if (!isFormed() || !transferMode.allowOut || toExtract <= 0) return 0;
            int extracted = Math.min(energy, Math.min(getMaxTransfer(), toExtract));
            if (extracted > 0 && !simulate) {
                energy -= extracted;
                setChanged();
            }
            return extracted;
        }

        @Override
        public int getEnergyStored() {
            return energy;
        }

        @Override
        public int getMaxEnergyStored() {
            return getMaxEnergy();
        }

        @Override
        public boolean canExtract() {
            return isFormed() && transferMode.allowOut;
        }

        @Override
        public boolean canReceive() {
            return isFormed() && transferMode.allowIn;
        }
    }
}
