package com.golemmancy.compat.create;

import com.golemmancy.registry.ModBlockEntities;
import com.golemmancy.structure.StationControllerBlockEntity;
import com.golemmancy.structure.energy.ChargingStationBlockEntity;
import com.golemmancy.structure.energy.PowerGeneratorBlockEntity;
import com.golemmancy.structure.energy.RotationNetwork;
import com.golemmancy.structure.energy.RotationPortLink;
import com.golemmancy.structure.stock.EnergyStockBlockEntity;
import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;

/**
 * Porto de Rotação ligado ao Create, nos dois sentidos:
 * <ul>
 *   <li><b>No Gerador:</b> enquanto um golem corre na roda, o porto gira os eixos do Create encostados
 *       ({@link #SOURCE_RPM} RPM, força proporcional à saída do golem).</li>
 *   <li><b>Nos Carregadores e Estoques de Energia:</b> um eixo do Create girando no porto vira rotação para
 *       eles ({@value #RPM_PER_ROTATION} RPM = 1 de rotação por tick), pesando {@value #IMPACT_PER_RPM} de
 *       carga por RPM na rede do Create.</li>
 * </ul>
 * <p><b>Desempenho:</b> só olha o papel do porto e a saída do gerador a cada 10 ticks, e só avisa o Create
 * quando algo muda.
 */
public class CreateRotationPortBlockEntity extends GeneratingKineticBlockEntity implements RotationPortLink {
    public static final float SOURCE_RPM = 32F;
    public static final float IMPACT_PER_RPM = 4F;
    public static final float RPM_PER_ROTATION = 8F;

    @Nullable private BlockPos controllerPos;
    /** Rotação acumulada que ainda não fechou uma unidade. */
    private float pending;
    private int checkTimer;
    private int lastOutput;
    private boolean lastConsumer;

    public CreateRotationPortBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ROTATION_PORT.get(), pos, state);
    }

    @Override
    public void link(@Nullable BlockPos controllerPos) {
        this.controllerPos = controllerPos == null ? null : controllerPos.immutable();
        setChanged();
        RotationNetwork.markTopologyDirty();
        checkTimer = 10;
    }

    @Nullable
    @Override
    public BlockPos getControllerPos() {
        return controllerPos;
    }

    @Nullable
    @Override
    public StationControllerBlockEntity getController() {
        if (controllerPos == null || level == null || !level.isLoaded(controllerPos)) return null;
        return level.getBlockEntity(controllerPos) instanceof StationControllerBlockEntity controller && controller.isFormed()
                ? controller : null;
    }

    private boolean isConsumer(@Nullable StationControllerBlockEntity controller) {
        return controller instanceof ChargingStationBlockEntity || controller instanceof EnergyStockBlockEntity;
    }

    private int generatorOutput(@Nullable StationControllerBlockEntity controller) {
        return controller instanceof PowerGeneratorBlockEntity generator ? generator.getCurrentOutput() : 0;
    }

    @Override
    public float getGeneratedSpeed() {
        return generatorOutput(getController()) > 0 ? SOURCE_RPM : 0F;
    }

    /** Força que o Gerador dá à rede do Create, por RPM (o Create multiplica pela velocidade). */
    @Override
    public float calculateAddedStressCapacity() {
        float capacity = generatorOutput(getController());
        lastCapacityProvided = capacity;
        return capacity;
    }

    @Override
    public float calculateStressApplied() {
        float impact = isConsumer(getController()) ? IMPACT_PER_RPM : 0F;
        lastStressApplied = impact;
        return impact;
    }

    @Override
    public void initialize() {
        super.initialize();
        if (level != null && !level.isClientSide) RotationNetwork.markTopologyDirty();
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null || level.isClientSide) return;
        if (++checkTimer >= 10) {
            checkTimer = 0;
            StationControllerBlockEntity controller = getController();
            int output = generatorOutput(controller);
            if (output != lastOutput) {
                lastOutput = output;
                updateGeneratedRotation();
            }
            boolean consumer = isConsumer(controller);
            if (consumer != lastConsumer) {
                lastConsumer = consumer;
                if (hasNetwork()) {
                    getOrCreateNetwork().updateStressFor(this, calculateStressApplied());
                    getOrCreateNetwork().updateStress();
                }
            }
        }
        if (!lastConsumer || speed == 0F || isOverStressed() || isSource()) return;
        pending += Math.abs(speed) / RPM_PER_ROTATION;
        int whole = (int) pending;
        if (whole <= 0) return;
        pending -= whole;
        StationControllerBlockEntity controller = getController();
        if (controller instanceof ChargingStationBlockEntity charger) {
            charger.receiveRotation(whole);
        } else if (controller instanceof EnergyStockBlockEntity stock) {
            stock.receiveRotation(whole);
        }
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (controllerPos != null) tag.putLong("Controller", controllerPos.asLong());
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        controllerPos = tag.contains("Controller") ? BlockPos.of(tag.getLong("Controller")) : null;
    }
}
