package com.golemmancy.structure.fluid;

import javax.annotation.Nullable;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.registry.ModBlockEntities;
import com.golemmancy.registry.ModFluids;
import com.golemmancy.structure.StationControllerBlockEntity;
import com.golemmancy.structure.StationStatus;
import com.golemmancy.world.SpecialChunks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Bomba de Líquidos (§8.1 / §8.3): extrai Água (qualquer chunk), Suco (chunk com Suco, máx. 1/chunk,
 * exige Chave Inglesa) ou Lava (chunk com Lava, máx. 2/chunk) sem fim.
 *
 * <p>Golems de Cobre operam bombas 25% mais rápido. Os golems com <b>Tanque de Líquido</b> retiram
 * pelos Portos de Golem (saída somente extração).
 */
public class FluidPumpBlockEntity extends StationControllerBlockEntity implements MenuProvider {
    public static final int CAPACITY = 16000;
    private static final int CYCLE_TICKS = 20;
    private static final int CHUNK_CHECK_INTERVAL = 40;

    public static final int DATA_AMOUNT = 0;
    public static final int DATA_CAPACITY = 1;
    public static final int DATA_STATUS = 2;
    public static final int DATA_KIND = 3;
    public static final int DATA_COUNT = 4;

    private static final IItemHandler EMPTY_ITEMS = new ItemStackHandler(0);

    private final FluidTank tank = new FluidTank(CAPACITY) {
        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };
    private final IFluidHandler portFluidHandler = new ExtractOnlyFluidHandler();

    private int progress;
    private int chunkCheckCooldown;
    private boolean chunkValid = true;
    private boolean withinChunkLimit = true;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_AMOUNT -> tank.getFluidAmount();
                case DATA_CAPACITY -> CAPACITY;
                case DATA_STATUS -> getStatus().ordinal();
                case DATA_KIND -> getKind().ordinal();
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

    public FluidPumpBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.FLUID_PUMP.get(), pos, state);
    }

    public FluidPumpBlock.Kind getKind() {
        return getBlockState().getBlock() instanceof FluidPumpBlock block ? block.getKind() : FluidPumpBlock.Kind.WATER;
    }

    public Fluid getOutputFluid() {
        return switch (getKind()) {
            case WATER -> Fluids.WATER;
            case JUICE -> ModFluids.JUICE.get();
            case LAVA -> Fluids.LAVA;
        };
    }

    @Nullable
    public SpecialChunks.Resource requiredChunkResource() {
        return switch (getKind()) {
            case WATER -> null;
            case JUICE -> SpecialChunks.Resource.JUICE;
            case LAVA -> SpecialChunks.Resource.LAVA;
        };
    }

    /** Limite de bombas montadas deste tipo por chunk (0 = sem limite). */
    public int chunkLimit() {
        return switch (getKind()) {
            case WATER -> 0;
            case JUICE -> 1;
            case LAVA -> 2;
        };
    }

    /** Volume produzido por segundo (20 ticks) por um golem comum. */
    public int baseRatePerSecond() {
        return switch (getKind()) {
            case WATER -> 250;
            case JUICE -> 200;
            case LAVA -> 125;
        };
    }

    public FluidTank getTank() {
        return tank;
    }

    public ContainerData getData() {
        return data;
    }

    @Override
    protected void onFormed() {
        chunkCheckCooldown = 0;
        refreshChunkValidity();
    }

    @Override
    protected void onUnformed() {
        progress = 0;
    }

    @Override
    protected StationStatus work() {
        if (--chunkCheckCooldown <= 0) {
            chunkCheckCooldown = CHUNK_CHECK_INTERVAL;
            refreshChunkValidity();
        }
        if (!chunkValid) {
            setLit(false);
            return StationStatus.WRONG_CHUNK;
        }
        if (!withinChunkLimit) {
            setLit(false);
            return StationStatus.CHUNK_LIMIT;
        }
        if (tank.getFluidAmount() >= CAPACITY) {
            setLit(false);
            return StationStatus.OUTPUT_FULL;
        }

        // Gasto leve de corda do operador (1 a cada 2 ticks, igual às demais estações).
        BaseGolem op = getOperatorGolem();
        if (level != null && op != null && (level.getGameTime() & 1L) == 0) {
            op.drainWind(1);
        }

        progress++;
        if (progress >= CYCLE_TICKS) {
            progress = 0;
            float mult = (op == null ? 1.0F : op.getFluidStationSpeedMultiplier())
                    * getUpgradeSpeedMultiplier() * getFluidResearchMultiplier();
            int amount = Math.round(baseRatePerSecond() * mult);
            tank.fill(new FluidStack(getOutputFluid(), amount), IFluidHandler.FluidAction.EXECUTE);
        }
        setLit(true);
        return StationStatus.WORKING;
    }

    @Override
    protected void onIdle() {
        setLit(false);
    }

    private void refreshChunkValidity() {
        if (!(level instanceof ServerLevel serverLevel)) {
            chunkValid = true;
            withinChunkLimit = true;
            return;
        }
        SpecialChunks.Resource req = requiredChunkResource();
        ChunkPos chunk = new ChunkPos(worldPosition);
        chunkValid = req == null || SpecialChunks.has(serverLevel, chunk, req);

        int limit = chunkLimit();
        if (limit <= 0) {
            withinChunkLimit = true;
            return;
        }
        FluidPumpBlock.Kind myKind = getKind();
        int count = 0;
        for (BlockEntity be : serverLevel.getChunk(chunk.x, chunk.z).getBlockEntities().values()) {
            if (be instanceof FluidPumpBlockEntity other && other.isFormed() && other.getKind() == myKind) {
                count++;
            }
        }
        withinChunkLimit = count <= limit;
    }

    @Override
    public IItemHandler getPortItemHandler() {
        return EMPTY_ITEMS;
    }

    @Override
    public IFluidHandler getPortFluidHandler() {
        return portFluidHandler;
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
        return new FluidPumpMenu(containerId, inventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tank.writeToNBT(registries, tag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        tank.readFromNBT(registries, tag);
    }

    /** Pelo porto de golem e baldes, a Bomba só entrega líquido (nunca aceita inserção). */
    private class ExtractOnlyFluidHandler implements IFluidHandler {
        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tankIndex) {
            return tank.getFluid();
        }

        @Override
        public int getTankCapacity(int tankIndex) {
            return CAPACITY;
        }

        @Override
        public boolean isFluidValid(int tankIndex, FluidStack stack) {
            return false;
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return 0;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return tank.drain(resource, action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return tank.drain(maxDrain, action);
        }
    }
}
