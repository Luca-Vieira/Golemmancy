package com.golemmancy.structure.brain;

import com.golemmancy.structure.MachineRecipe;
import com.golemmancy.structure.MachineRecipes;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.FluidStack;
import javax.annotation.Nullable;

import com.golemmancy.registry.ModBlockEntities;
import com.golemmancy.registry.ModBlocks;
import com.golemmancy.registry.ModFluids;
import com.golemmancy.registry.ModItems;
import com.golemmancy.structure.StationControllerBlockEntity;
import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.upgrade.StructureUpgradeBlock;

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
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.wrapper.RangedWrapper;

/**
 * Cultivador de Cérebros (§3.3 / §8.3): produz <b>Cérebro Simples</b> (nível 1) e <b>Cérebro Avançado</b> (nível 2).
 *
 * <ul>
 *   <li><b>Cérebro Simples:</b> 4 Papel + 4 Redstone + 2 Lingotes de Ouro + 500 mB de Suco.</li>
 *   <li><b>Cérebro Avançado:</b> 1 Cérebro Simples + 2 Diamantes + 4 Pedras Luminosas + 1.000 mB de Suco + 2.000 RF (Upgrade de Energia).</li>
 *   <li><b>Suco:</b> tanque próprio de 8.000 mB, enchido por golem com Tanque de Líquido (pelo porto), por Balde de Suco
 *       entregue no porto (o balde vazio sai pela saída) ou pelo jogador com balde. Um Upgrade de Líquidos encostado
 *       continua valendo como reserva extra.</li>
 *   <li><b>Sinergia com Pesquisa (§8.3):</b> construído ao lado (até 4 blocos) de uma <b>Bancada de Pesquisa</b>,
 *       trabalha <b>+50% mais rápido</b>! Acumula com Manivela e Argila/Ferro.</li>
 * </ul>
 */
public class BrainCultivatorBlockEntity extends StationControllerBlockEntity implements MenuProvider {
    public static final int INPUT_START = 0;
    public static final int INPUT_COUNT = 3;
    public static final int OUTPUT_SLOT = 3;
    /** Balde de Suco entregue (pelo golem ou pelo jogador): vira suco no tanque. */
    public static final int BUCKET_IN_SLOT = 4;
    /** Balde vazio que sobra depois de despejar o suco. */
    public static final int BUCKET_OUT_SLOT = 5;
    public static final int SIZE = 6;
    public static final int TANK_CAPACITY = 8000;

    public static final int MODE_SIMPLE = 0;
    public static final int MODE_ADVANCED = 1;

    public static final int SIMPLE_TICKS = 120;
    public static final int ADVANCED_TICKS = 180;
    public static final int SIMPLE_JUICE_MB = 500;
    public static final int ADVANCED_JUICE_MB = 1000;
    public static final int ADVANCED_RF = 2000;

    private static final int BENCH_CHECK_INTERVAL = 40;

    public static final int DATA_PROGRESS = 0;
    public static final int DATA_TOTAL = 1;
    public static final int DATA_STATUS = 2;
    public static final int DATA_MODE = 3;
    public static final int DATA_BENCH_BONUS = 4;
    public static final int DATA_UPGRADES = 5;
    public static final int DATA_TANK_MB = 6;
    public static final int DATA_COUNT = 7;

    private final ItemStackHandler items = new ItemStackHandler(SIZE) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final IItemHandler outputs = new RangedWrapper(items, OUTPUT_SLOT, OUTPUT_SLOT + 1);
    private final FluidTank tank = new FluidTank(TANK_CAPACITY, fs -> fs.getFluid().isSame(ModFluids.JUICE.get())) {
        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };
    /** O que os golems com Tanque de Líquido e os baldes do jogador enxergam: só entra suco, nada sai. */
    private final IFluidHandler fillOnly = new IFluidHandler() {
        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int t) {
            return tank.getFluid();
        }

        @Override
        public int getTankCapacity(int t) {
            return TANK_CAPACITY;
        }

        @Override
        public boolean isFluidValid(int t, FluidStack stack) {
            return tank.isFluidValid(stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return tank.fill(resource, action);
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }
    };
    private final IItemHandler portHandler = new PortItemHandler();

    private int mode = MODE_SIMPLE;
    private int progress;
    private int workTotal = SIMPLE_TICKS;
    private int benchCooldown;
    private boolean nearResearchBench;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_PROGRESS -> progress;
                case DATA_TOTAL -> workTotal;
                case DATA_STATUS -> getStatus().ordinal();
                case DATA_MODE -> mode;
                case DATA_BENCH_BONUS -> nearResearchBench ? 1 : 0;
                case DATA_UPGRADES -> getUpgradeSummaryMask();
                case DATA_TANK_MB -> tank.getFluidAmount();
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

    public BrainCultivatorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.BRAIN_CULTIVATOR.get(), pos, state);
    }

    public ItemStackHandler getItems() {
        return items;
    }

    public ContainerData getData() {
        return data;
    }

    public FluidTank getTank() {
        return tank;
    }

    /** Tanque visto pelos baldes do jogador e pelos golems: só aceita suco. */
    public IFluidHandler getFillHandler() {
        return fillOnly;
    }

    @Override
    public IFluidHandler getPortFluidHandler() {
        return fillOnly;
    }

    public int getMode() {
        return mode;
    }

    /** {@code mode} é o número do processo escolhido (0 = o primeiro, o cérebro simples). */
    public void setMode(int mode) {
        int count = MachineRecipes.count(level, MachineRecipe.Kind.BRAIN_CULTIVATION);
        this.mode = count == 0 ? 0 : Math.floorMod(mode, count);
        this.progress = 0;
        setChanged();
    }

    public void toggleMode() {
        setMode(mode + 1);
    }

    public boolean isNearResearchBench() {
        return nearResearchBench;
    }

    @Override
    protected void onFormed() {
        benchCooldown = 0;
        refreshResearchBenchBonus();
    }

    @Override
    protected StationStatus work() {
        if (level == null) return StationStatus.NOT_FORMED;
        if (--benchCooldown <= 0) {
            benchCooldown = BENCH_CHECK_INTERVAL;
            refreshResearchBenchBonus();
        }

        pourBucket();
        MachineRecipe r = recipe();
        if (r == null || !hasRequiredItems(r)) {
            progress = 0;
            setLit(false);
            return StationStatus.NO_INPUT;
        }
        int juiceNeeded = r.fluid().getAmount();
        if (availableJuice() < juiceNeeded) {
            setLit(false);
            return StationStatus.NO_FLUID;
        }
        boolean needsEnergy = r.energy() > 0;
        if (needsEnergy) {
            if (!hasUpgrade(StructureUpgradeBlock.Kind.ENERGY)) {
                progress = 0;
                setLit(false);
                return StationStatus.MISSING_UPGRADE;
            }
            if (!hasUpgradeEnergy(r.energy())) {
                setLit(false);
                return StationStatus.NO_ENERGY;
            }
        }

        ItemStack result = r.result().copy();
        if (result.isEmpty() || !ItemHandlerHelper.insertItemStacked(outputs, result.copy(), true).isEmpty()) {
            setLit(false);
            return StationStatus.OUTPUT_FULL;
        }

        var op = getOperatorGolem();
        if (op != null && (level.getGameTime() & 1L) == 0) {
            op.drainWind(1);
        }

        float speed = (op == null ? 1.0F : op.getStationSpeedMultiplier()) * getUpgradeSpeedMultiplier();
        if (nearResearchBench) speed *= 1.5F;
        workTotal = Math.max(1, Math.round(Math.max(1, r.ticks()) / speed));
        setLit(true);

        if (++progress >= workTotal) {
            progress = 0;
            consumeRequiredItems(r);
            consumeJuice(juiceNeeded);
            if (needsEnergy) consumeUpgradeEnergy(r.energy());
            ItemHandlerHelper.insertItemStacked(outputs, result, false);
            setChanged();
        }
        return StationStatus.WORKING;
    }

    @Override
    protected void onIdle() {
        setLit(false);
    }

    /** Suco disponível: o tanque próprio mais a reserva de um Upgrade de Líquidos encostado (se houver). */
    public int availableJuice() {
        int fromTank = tank.getFluidAmount();
        if (!hasUpgrade(StructureUpgradeBlock.Kind.FLUID)) return fromTank;
        // Pergunta à reserva só o que falta para a receita mais cara, para não varrer o upgrade à toa.
        int most = 0;
        for (var r : com.golemmancy.structure.MachineRecipes.of(level, com.golemmancy.structure.MachineRecipe.Kind.BRAIN_CULTIVATION)) {
            most = Math.max(most, r.fluid().getAmount());
        }
        int need = Math.max(0, most - fromTank);
        return need == 0 || !hasUpgradeFluid(ModFluids.JUICE.get(), need) ? fromTank : fromTank + need;
    }

    /** Gasta primeiro o tanque próprio; o que faltar sai do Upgrade de Líquidos. */
    private void consumeJuice(int amount) {
        int fromTank = Math.min(amount, tank.getFluidAmount());
        if (fromTank > 0) tank.drain(fromTank, IFluidHandler.FluidAction.EXECUTE);
        if (amount > fromTank) consumeUpgradeFluid(ModFluids.JUICE.get(), amount - fromTank);
    }

    /** Despeja um Balde de Suco no tanque quando cabe, e guarda o balde vazio na saída de baldes. */
    private void pourBucket() {
        ItemStack bucket = items.getStackInSlot(BUCKET_IN_SLOT);
        if (bucket.isEmpty() || !bucket.is(ModItems.JUICE_BUCKET.get())) return;
        if (TANK_CAPACITY - tank.getFluidAmount() < 1000) return;
        ItemStack empty = new ItemStack(Items.BUCKET);
        if (!items.insertItem(BUCKET_OUT_SLOT, empty, true).isEmpty()) return; // saída de baldes cheia: espera
        tank.fill(new FluidStack(ModFluids.JUICE.get(), 1000), IFluidHandler.FluidAction.EXECUTE);
        items.extractItem(BUCKET_IN_SLOT, 1, false);
        items.insertItem(BUCKET_OUT_SLOT, empty, false);
    }

    private void refreshResearchBenchBonus() {
        if (level == null) {
            nearResearchBench = false;
            return;
        }
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -4; dx <= 4; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -4; dz <= 4; dz++) {
                    cursor.set(worldPosition.getX() + dx, worldPosition.getY() + dy, worldPosition.getZ() + dz);
                    if (level.isLoaded(cursor) && level.getBlockState(cursor).is(ModBlocks.RESEARCH_BENCH.get())) {
                        nearResearchBench = true;
                        return;
                    }
                }
            }
        }
        nearResearchBench = false;
    }

    private boolean hasRequiredItems(MachineRecipe r) {
        for (var ing : r.ingredients()) {
            if (countItem(ing.ingredient()) < ing.count()) return false;
        }
        return true;
    }

    private void consumeRequiredItems(MachineRecipe r) {
        for (var ing : r.ingredients()) takeItem(ing.ingredient(), ing.count());
    }

    /** Processo escolhido (dos dados: {@code data/golemmancy/recipe/brain_cultivation/}). */
    @Nullable
    public MachineRecipe recipe() {
        return MachineRecipes.at(level, MachineRecipe.Kind.BRAIN_CULTIVATION, mode);
    }

    private int countItem(net.minecraft.world.item.crafting.Ingredient item) {
        int total = 0;
        for (int i = INPUT_START; i < INPUT_START + INPUT_COUNT; i++) {
            ItemStack s = items.getStackInSlot(i);
            if (!s.isEmpty() && item.test(s)) total += s.getCount();
        }
        return total;
    }

    private void takeItem(net.minecraft.world.item.crafting.Ingredient item, int count) {
        int rem = count;
        for (int i = INPUT_START; i < INPUT_START + INPUT_COUNT && rem > 0; i++) {
            ItemStack s = items.getStackInSlot(i);
            if (s.isEmpty() || !item.test(s)) continue;
            int take = Math.min(rem, s.getCount());
            items.extractItem(i, take, false);
            rem -= take;
        }
    }

    @Override
    public IItemHandler getPortItemHandler() {
        return portHandler;
    }

    @Override
    public void dropContents() {
        if (level == null) return;
        for (int i = 0; i < SIZE; i++) {
            ItemStack s = items.getStackInSlot(i);
            if (s.isEmpty()) continue;
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), s);
            items.setStackInSlot(i, ItemStack.EMPTY);
        }
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new BrainCultivatorMenu(containerId, inventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        tag.putInt("Mode", mode);
        tag.putInt("Progress", progress);
        tag.put("Tank", tank.writeToNBT(registries, new CompoundTag()));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Items")) items.deserializeNBT(registries, tag.getCompound("Items"));
        mode = Math.max(0, tag.getInt("Mode"));
        progress = tag.getInt("Progress");
        if (tag.contains("Tank")) tank.readFromNBT(registries, tag.getCompound("Tank"));
    }

    private class PortItemHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return SIZE;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return items.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return isItemValid(slot, stack) ? items.insertItem(slot, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == OUTPUT_SLOT || slot == BUCKET_OUT_SLOT ? items.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (slot == BUCKET_IN_SLOT) return stack.is(ModItems.JUICE_BUCKET.get());
            if (slot >= INPUT_START && slot < INPUT_START + INPUT_COUNT) {
                MachineRecipe r = recipe();
                var ing = r == null ? null : r.ingredient(slot - INPUT_START);
                return ing != null && ing.ingredient().test(stack);
            }
            return false;
        }
    }
}
