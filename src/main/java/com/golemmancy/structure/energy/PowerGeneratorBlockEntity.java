package com.golemmancy.structure.energy;

import java.util.List;

import javax.annotation.Nullable;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.registry.ModBlockEntities;
import com.golemmancy.structure.StationControllerBlockEntity;
import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.stock.EnergyStockBlockEntity;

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
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Gerador de Energia: um golem terrestre corre na roda e gera rotação (golems mais leves/rápidos,
 * como o de palha, rendem mais — D108).
 *
 * <ul>
 *   <li>O corredor gasta menos corda que outros golems (1 ponto a cada 2 ticks), mas ainda precisa recarregar (D100).</li>
 *   <li>Um pequeno estoque interno de rotação segura as estações de carregamento enquanto o corredor sai para recarregar.</li>
 *   <li>A lista de estações conectadas fica em cache e só recalcula quando uma engrenagem ou estrutura muda.</li>
 * </ul>
 */
public class PowerGeneratorBlockEntity extends StationControllerBlockEntity implements MenuProvider {
    /** Reserva interna de rotação (segura a rede enquanto o corredor vai recarregar). */
    public static final int MAX_BUFFER = 3200;
    /** Máximo de rotação enviada por tick a cada Estação de Carregamento conectada. */
    public static final int SEND_PER_STATION = 20;

    public static final int DATA_BUFFER = 0;
    public static final int DATA_MAX_BUFFER = 1;
    public static final int DATA_OUTPUT = 2;
    public static final int DATA_CHARGERS = 3;
    public static final int DATA_STATUS = 4;
    public static final int DATA_COUNT = 5;

    private static final IItemHandler EMPTY_HANDLER = new ItemStackHandler(0);

    private int buffer;
    private int currentOutput;
    private long cachedTopologyVersion = -1L;
    private List<BlockPos> connectedChargers = List.of();
    private List<BlockPos> connectedGearboxes = List.of();
    private long lastGearboxSpin = Long.MIN_VALUE / 2;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_BUFFER -> buffer;
                case DATA_MAX_BUFFER -> MAX_BUFFER;
                case DATA_OUTPUT -> currentOutput;
                case DATA_CHARGERS -> connectedChargers.size();
                case DATA_STATUS -> getStatus().ordinal();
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

    public PowerGeneratorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.POWER_GENERATOR.get(), pos, state);
    }

    public ContainerData getData() {
        return data;
    }

    public int getBuffer() {
        return buffer;
    }

    public int getCurrentOutput() {
        return currentOutput;
    }

    public int getConnectedChargerCount() {
        refreshTopologyIfNeeded();
        return connectedChargers.size();
    }

    /** O corredor pula para dentro da roda, no meio da estrutura (logo atrás do controlador). */
    @Override
    @Nullable
    public BlockPos getDockSpot() {
        return worldPosition.relative(getBlockState().getValue(com.golemmancy.structure.StationControllerBlock.FACING).getOpposite());
    }

    @Override
    public boolean canOperate(BaseGolem golem) {
        return golem.canRunGenerator();
    }

    @Override
    protected StationStatus work() {
        BaseGolem operator = getOperatorGolem();
        if (operator == null || operator.isWoundDown() || !canOperate(operator)) {
            currentOutput = 0;
            return StationStatus.NO_OPERATOR;
        }
        operator.setRunningWheel(true);
        // O corredor gasta menos corda que outros golems (1 ponto a cada 2 ticks = 4× menos que andar).
        if (level != null && (level.getGameTime() & 1L) == 0) {
            operator.drainWind(1);
        }
        currentOutput = Math.round(operator.getEffectiveGeneratorOutput() * getUpgradeSpeedMultiplier());
        if (buffer < MAX_BUFFER) {
            buffer = Math.min(MAX_BUFFER, buffer + currentOutput);
        }
        distributeRotation();
        chargeEnergyUpgrades(currentOutput * EnergyStockBlockEntity.RF_PER_ROTATION);
        setLit(true);
        return StationStatus.WORKING;
    }

    /** Enquanto o corredor saiu para recarregar, o estoque interno continua abastecendo os carregadores. */
    @Override
    protected void passiveTick() {
        currentOutput = 0;
        if (buffer > 0) {
            distributeRotation();
            setLit(true);
            if (getStatus() == StationStatus.NO_OPERATOR) {
                setStatus(StationStatus.BUFFER_RUNNING);
            }
        } else {
            setLit(false);
        }
    }

    @Override
    protected void onIdle() {
        currentOutput = 0;
        BaseGolem operator = getOperatorGolem();
        if (operator != null) operator.setRunningWheel(false);
        if (buffer <= 0) setLit(false);
    }

    @Override
    protected void onFormed() {
        cachedTopologyVersion = -1L;
        RotationNetwork.markTopologyDirty();
    }

    @Override
    protected void onUnformed() {
        currentOutput = 0;
        connectedChargers = List.of();
        connectedGearboxes = List.of();
        cachedTopologyVersion = -1L;
        RotationNetwork.markTopologyDirty();
    }

    private void refreshTopologyIfNeeded() {
        if (level == null || !isFormed()) return;
        long current = RotationNetwork.topologyVersion();
        if (cachedTopologyVersion == current) return;
        cachedTopologyVersion = current;
        RotationNetwork.Result found = RotationNetwork.find(level, this);
        connectedChargers = found.receivers();
        connectedGearboxes = found.gearboxes();
    }

    /** Faz as Caixas de Engrenagens do caminho girarem (no máximo uma vez por segundo). */
    private void spinGearboxes() {
        if (!(level instanceof net.minecraft.server.level.ServerLevel server) || connectedGearboxes.isEmpty()) return;
        if (server.getGameTime() - lastGearboxSpin < 20L) return;
        lastGearboxSpin = server.getGameTime();
        for (BlockPos box : connectedGearboxes) {
            if (server.isLoaded(box)) GearboxBlock.keepSpinning(server, box);
        }
    }

    private void distributeRotation() {
        if (level == null || buffer <= 0) return;
        refreshTopologyIfNeeded();
        if (connectedChargers.isEmpty()) return;
        int before = buffer;
        for (BlockPos pos : connectedChargers) {
            if (buffer <= 0) break;
            if (!level.isLoaded(pos)) continue;
            if (level.getBlockEntity(pos) instanceof ChargingStationBlockEntity charger && charger.isFormed()) {
                int maxSend = SEND_PER_STATION * charger.getCapacity();
                int sent = charger.receiveRotation(Math.min(maxSend, buffer));
                buffer -= sent;
            } else if (level.getBlockEntity(pos) instanceof EnergyStockBlockEntity energyStock && energyStock.isFormed()) {
                int maxSend = SEND_PER_STATION * (energyStock.isLarge() ? 4 : 2);
                int sent = energyStock.receiveRotation(Math.min(maxSend, buffer));
                buffer -= sent;
            }
        }
        if (buffer < before) spinGearboxes();
    }

    @Override
    public IItemHandler getPortItemHandler() {
        return EMPTY_HANDLER;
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
        return new PowerGeneratorMenu(containerId, inventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("Buffer", buffer);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        buffer = Math.clamp(tag.getInt("Buffer"), 0, MAX_BUFFER);
        cachedTopologyVersion = -1L;
    }
}
