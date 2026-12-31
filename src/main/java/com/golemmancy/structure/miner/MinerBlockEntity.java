package com.golemmancy.structure.miner;

import javax.annotation.Nullable;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.registry.ModBlockEntities;
import com.golemmancy.registry.ModFluids;
import com.golemmancy.research.ResearchSavedData;
import com.golemmancy.structure.StationControllerBlockEntity;
import com.golemmancy.structure.StationStatus;
import com.golemmancy.world.SpecialChunks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Mineradora (Inicial, Média e Avançada — §8.1 / §8.3): extrai minérios sem fim numa
 * <b>Chunk Rica em Minérios</b> (máximo <b>4 de cada nível por chunk</b>).
 *
 * <ul>
 *   <li><b>Picareta exigida:</b> Pedra (Inicial), Ferro (Média) ou Diamante (Avançada).</li>
 *   <li><b>Especialistas:</b> Golem de Pedra (+30% rápido) e Golem de Ferro (+25% rápido).</li>
 *   <li><b>Upgrades opcionais:</b> Manivela (+50% vel.), Energia (200 RF/ciclo = +50% vel.),
 *       Líquidos (100 mB Suco = 2× produção · 100 mB Água = +25% vel.) e <b>Upgrade do Nether</b>
 *       na Mineradora Avançada (troca para recursos do Nether!).</li>
 *   <li><b>Cheio = parar e esperar:</b> 6 espaços de saída (golems retiram pelos Portos de Golem).</li>
 * </ul>
 */
public class MinerBlockEntity extends StationControllerBlockEntity implements MenuProvider {
    public static final int OUTPUT_COUNT = 6;
    /** Máximo de mineradoras montadas do mesmo nível numa única chunk (§8.1). */
    public static final int MAX_PER_TIER_PER_CHUNK = 4;
    public static final int ENERGY_BOOST_RF = 200;
    public static final int FLUID_BOOST_MB = 100;
    private static final int CHUNK_CHECK_INTERVAL = 40;

    public static final int DATA_PROGRESS = 0;
    public static final int DATA_TOTAL = 1;
    public static final int DATA_STATUS = 2;
    public static final int DATA_TIER = 3;
    public static final int DATA_UPGRADES = 4;
    public static final int DATA_NETHER = 5;
    public static final int DATA_COUNT = 6;

    private final ItemStackHandler outputs = new ItemStackHandler(OUTPUT_COUNT) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final IItemHandler portHandler = new ExtractOnlyItemHandler();

    private int progress;
    private int cycleTotal = 80;
    private int chunkCheckCooldown;
    private boolean chunkValid = true;
    private boolean withinChunkLimit = true;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_PROGRESS -> progress;
                case DATA_TOTAL -> cycleTotal;
                case DATA_STATUS -> getStatus().ordinal();
                case DATA_TIER -> getTier().ordinal();
                case DATA_UPGRADES -> getUpgradeSummaryMask();
                case DATA_NETHER -> isNetherMode() ? 1 : 0;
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

    public MinerBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MINER.get(), pos, state);
    }

    public MinerBlock.Tier getTier() {
        return getBlockState().getBlock() instanceof MinerBlock block ? block.getTier() : MinerBlock.Tier.BASIC;
    }

    public boolean isNetherMode() {
        return getTier() == MinerBlock.Tier.ADVANCED && hasNetherUpgrade();
    }

    public MiningRecipe.Tier getEffectiveRecipeTier() {
        return isNetherMode() ? MiningRecipe.Tier.NETHER : getTier().recipeTier();
    }

    public ItemStackHandler getOutputs() {
        return outputs;
    }

    public ContainerData getData() {
        return data;
    }

    @Override
    public boolean canOperate(BaseGolem golem) {
        return golem.getPickaxeTier() >= getTier().requiredPickaxeTier();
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
        if (level == null) return StationStatus.NOT_FORMED;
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
        if (isOutputCompletelyFull()) {
            setLit(false);
            return StationStatus.OUTPUT_FULL;
        }

        BaseGolem op = getOperatorGolem();
        if (op != null && (level.getGameTime() & 1L) == 0) {
            op.drainWind(1);
        }

        boolean energyBoost = hasUpgradeEnergy(setting("energy_boost_rf", ENERGY_BOOST_RF));
        boolean juiceDouble = hasUpgradeFluid(ModFluids.JUICE.get(), setting("fluid_boost_mb", FLUID_BOOST_MB));
        boolean waterSpeed = !juiceDouble && hasUpgradeFluid(Fluids.WATER, setting("fluid_boost_mb", FLUID_BOOST_MB));

        float speed = (op == null ? 1.0F : op.getMinerSpeedMultiplier()) * getUpgradeSpeedMultiplier()
                * (1.0F + ResearchSavedData.getBonuses(level).miningSpeedBonus());
        if (energyBoost) speed *= 1.5F;
        if (waterSpeed) speed *= 1.25F;
        cycleTotal = Math.max(1, Math.round(getTier().baseTicks() / speed));
        setLit(true);

        if (++progress >= cycleTotal) {
            ItemStack drop = MiningRecipes.roll(level, getEffectiveRecipeTier(), level.random);
            if (drop.isEmpty()) {
                progress = 0;
                return StationStatus.NO_RECIPE;
            }
            if (juiceDouble) {
                drop.setCount(Math.min(drop.getMaxStackSize(), drop.getCount() * 2));
            }
            if (!ItemHandlerHelper.insertItemStacked(outputs, drop.copy(), true).isEmpty()) {
                progress = cycleTotal;
                setLit(false);
                return StationStatus.OUTPUT_FULL;
            }
            progress = 0;
            if (energyBoost) consumeUpgradeEnergy(setting("energy_boost_rf", ENERGY_BOOST_RF));
            if (juiceDouble) consumeUpgradeFluid(ModFluids.JUICE.get(), setting("fluid_boost_mb", FLUID_BOOST_MB));
            else if (waterSpeed) consumeUpgradeFluid(Fluids.WATER, setting("fluid_boost_mb", FLUID_BOOST_MB));
            ItemHandlerHelper.insertItemStacked(outputs, drop, false);
            setChanged();
        }
        return StationStatus.WORKING;
    }

    @Override
    protected void onIdle() {
        setLit(false);
    }

    private boolean isOutputCompletelyFull() {
        for (int i = 0; i < OUTPUT_COUNT; i++) {
            ItemStack s = outputs.getStackInSlot(i);
            if (s.isEmpty() || s.getCount() < s.getMaxStackSize()) return false;
        }
        return true;
    }

    private void refreshChunkValidity() {
        if (!(level instanceof ServerLevel serverLevel)) {
            chunkValid = true;
            withinChunkLimit = true;
            return;
        }
        ChunkPos chunk = new ChunkPos(worldPosition);
        chunkValid = SpecialChunks.has(serverLevel, chunk, SpecialChunks.Resource.ORE_RICH);

        MinerBlock.Tier myTier = getTier();
        int count = 0;
        for (BlockEntity be : serverLevel.getChunk(chunk.x, chunk.z).getBlockEntities().values()) {
            if (be instanceof MinerBlockEntity other && other.isFormed() && other.getTier() == myTier) {
                count++;
            }
        }
        withinChunkLimit = count <= MAX_PER_TIER_PER_CHUNK;
    }

    @Override
    public IItemHandler getPortItemHandler() {
        return portHandler;
    }

    @Override
    public void dropContents() {
        if (level == null) return;
        for (int i = 0; i < OUTPUT_COUNT; i++) {
            ItemStack s = outputs.getStackInSlot(i);
            if (s.isEmpty()) continue;
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), s);
            outputs.setStackInSlot(i, ItemStack.EMPTY);
        }
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new MinerMenu(containerId, inventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Outputs", outputs.serializeNBT(registries));
        tag.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Outputs")) outputs.deserializeNBT(registries, tag.getCompound("Outputs"));
        progress = tag.getInt("Progress");
    }

    /** Pelos Portos de Golem, os golems só retiram os minérios extraídos. */
    private class ExtractOnlyItemHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return OUTPUT_COUNT;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return outputs.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return outputs.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return outputs.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }
    }
}
