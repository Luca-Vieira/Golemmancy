package com.golemmancy.structure.electrifier;

import com.golemmancy.structure.MachineRecipe;
import com.golemmancy.structure.MachineRecipes;
import java.util.List;

import javax.annotation.Nullable;

import com.golemmancy.entity.CopperGolem;
import com.golemmancy.registry.ModBlockEntities;
import com.golemmancy.structure.StationControllerBlockEntity;
import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.upgrade.StructureUpgradeBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.wrapper.RangedWrapper;

/**
 * Eletrificador (§8.3): acumula carga elétrica interna (até {@link #MAX_CHARGE} RF) vinda de:
 * <ul>
 *   <li><b>Upgrade de Energia</b> acoplado (até 500 RF/t);</li>
 *   <li><b>Chuva</b> (+25 RF/t quando o para-raios no topo vê o céu);</li>
 *   <li><b>Tempestade</b> (+120 RF/t) e <b>raios reais</b> próximos (+15.000 RF por raio!).</li>
 * </ul>
 * Transforma itens automaticamente (Lingote de Ferro → Lingote Eletrificado; 2 Pedra Luminosa → 4 Redstone;
 * 4 Carvão → 1 Diamante; 2 Essências de Blob → 1 Núcleo de Blob). Golem de Cobre trabalha +25% mais rápido.
 */
public class ElectrifierBlockEntity extends StationControllerBlockEntity implements MenuProvider {
    public static final int INPUT_SLOT = 0;
    public static final int OUTPUT_SLOT = 1;
    public static final int SIZE = 2;

    public static final int MAX_CHARGE = 100_000;
    public static final int RAIN_RF_PER_TICK = 25;
    public static final int THUNDER_RF_PER_TICK = 120;
    public static final int LIGHTNING_BONUS_RF = 15_000;
    public static final int BASE_TICKS = 80;

    public static final int DATA_PROGRESS = 0;
    public static final int DATA_TOTAL = 1;
    public static final int DATA_CHARGE_LO = 2;
    public static final int DATA_CHARGE_HI = 3;
    public static final int DATA_STATUS = 4;
    public static final int DATA_WEATHER = 5; // 0 = limpo, 1 = chuva, 2 = tempestade
    public static final int DATA_UPGRADES = 6;
    public static final int DATA_COUNT = 7;

    /** Processo para o item de entrada (dos dados: {@code data/golemmancy/recipe/electrifying/}). */
    @Nullable
    public MachineRecipe findRecipe(ItemStack stack) {
        return findRecipe(level, stack);
    }

    @Nullable
    public static MachineRecipe findRecipe(@Nullable net.minecraft.world.level.Level level, ItemStack stack) {
        if (stack.isEmpty()) return null;
        for (MachineRecipe r : MachineRecipes.of(level, MachineRecipe.Kind.ELECTRIFYING)) {
            var ing = r.ingredient(0);
            if (ing != null && ing.ingredient().test(stack)) return r;
        }
        return null;
    }

    private final ItemStackHandler items = new ItemStackHandler(SIZE) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot != INPUT_SLOT || findRecipe(stack) != null;
        }
    };
    private final IItemHandler outputs = new RangedWrapper(items, OUTPUT_SLOT, SIZE);
    private final IItemHandler portHandler = new PortItemHandler();

    private int storedCharge;
    private int progress;
    private int workTotal = BASE_TICKS;
    private int weatherState;
    private long lastLightningTick = -100L;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_PROGRESS -> progress;
                case DATA_TOTAL -> workTotal;
                case DATA_CHARGE_LO -> storedCharge & 0xFFFF;
                case DATA_CHARGE_HI -> (storedCharge >>> 16) & 0xFFFF;
                case DATA_STATUS -> getStatus().ordinal();
                case DATA_WEATHER -> weatherState;
                case DATA_UPGRADES -> getUpgradeSummaryMask();
                default -> 0;
            };
        }

        @Override public void set(int index, int value) {}
        @Override public int getCount() { return DATA_COUNT; }
    };

    public ElectrifierBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ELECTRIFIER.get(), pos, state);
    }

    public ItemStackHandler getItems() {
        return items;
    }

    public ContainerData getData() {
        return data;
    }

    public int getStoredCharge() {
        return storedCharge;
    }

    public void addCharge(int rf) {
        if (rf <= 0) return;
        int next = Math.min(MAX_CHARGE, storedCharge + rf);
        if (next != storedCharge) {
            storedCharge = next;
            setChanged();
        }
    }

    /** Absorve energia do ambiente (chuva/tempestade/raios) e do Upgrade de Energia mesmo sem item na entrada. */
    private void harvestEnergy(ServerLevel server) {
        BlockPos top = worldPosition.above(3);
        boolean skyOpen = server.canSeeSky(top);
        if (skyOpen && server.isThundering()) {
            weatherState = 2;
            addCharge(THUNDER_RF_PER_TICK);
            if (server.getGameTime() - lastLightningTick >= 20L && server.getGameTime() % 5 == 0) {
                List<LightningBolt> bolts = server.getEntitiesOfClass(LightningBolt.class,
                        new AABB(top).inflate(16.0));
                if (!bolts.isEmpty()) {
                    lastLightningTick = server.getGameTime();
                    addCharge(setting("lightning_rf", LIGHTNING_BONUS_RF));
                    server.sendParticles(ParticleTypes.ELECTRIC_SPARK, top.getX() + 0.5, top.getY() + 0.5,
                            top.getZ() + 0.5, 24, 0.5, 0.5, 0.5, 0.15);
                }
            }
        } else if (skyOpen && server.isRaining()) {
            weatherState = 1;
            addCharge(RAIN_RF_PER_TICK);
        } else {
            weatherState = 0;
        }

        // Puxa RF de Upgrades de Energia acoplados para completar a reserva interna.
        int room = MAX_CHARGE - storedCharge;
        if (room > 0 && hasUpgrade(StructureUpgradeBlock.Kind.ENERGY)) {
            int pull = Math.min(500, room);
            if (consumeUpgradeEnergy(pull)) {
                addCharge(pull);
            }
        }
    }

    @Override
    protected StationStatus work() {
        if (!(level instanceof ServerLevel server)) return StationStatus.NOT_FORMED;
        harvestEnergy(server);

        ItemStack input = items.getStackInSlot(INPUT_SLOT);
        MachineRecipe recipe = findRecipe(input);
        if (recipe == null || input.getCount() < recipe.ingredient(0).count() || recipe.result().isEmpty()) {
            progress = 0;
            setLit(storedCharge > 0);
            return StationStatus.NO_INPUT;
        }

        ItemStack out = recipe.result().copy();
        if (!ItemHandlerHelper.insertItemStacked(outputs, out.copy(), true).isEmpty()) {
            setLit(false);
            return StationStatus.OUTPUT_FULL;
        }

        if (storedCharge < recipe.energy()) {
            setLit(false);
            return StationStatus.NO_ENERGY;
        }

        var op = getOperatorGolem();
        if (op != null && (server.getGameTime() & 1L) == 0) op.drainWind(1);

        float speed = (op == null ? 1.0F : op.getStationSpeedMultiplier()) * getUpgradeSpeedMultiplier();
        if (op != null) speed *= com.golemmancy.registry.ModDataMaps.stationSpeed(op.getType(), getBlockState().getBlock());
        workTotal = Math.max(15, Math.round(setting("work_ticks", BASE_TICKS) / speed));
        setLit(true);

        if (++progress >= workTotal) {
            progress = 0;
            storedCharge -= recipe.energy();
            items.extractItem(INPUT_SLOT, recipe.ingredient(0).count(), false);
            ItemHandlerHelper.insertItemStacked(outputs, out, false);
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, worldPosition.getX() + 0.5, worldPosition.getY() + 1.5,
                    worldPosition.getZ() + 0.5, 10, 0.3, 0.3, 0.3, 0.08);
            server.playSound(null, worldPosition, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.BLOCKS, 0.25F, 1.8F);
            setChanged();
        }
        return StationStatus.WORKING;
    }

    @Override
    protected void onIdle() {
        if (level instanceof ServerLevel server && isFormed()) {
            harvestEnergy(server);
        }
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
        for (int i = 0; i < items.getSlots(); i++) {
            ItemStack s = items.getStackInSlot(i);
            if (!s.isEmpty()) {
                Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), s);
                items.setStackInSlot(i, ItemStack.EMPTY);
            }
        }
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory playerInventory, Player player) {
        return new ElectrifierMenu(containerId, playerInventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        tag.putInt("StoredCharge", storedCharge);
        tag.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Items")) items.deserializeNBT(registries, tag.getCompound("Items"));
        storedCharge = Math.clamp(tag.getInt("StoredCharge"), 0, MAX_CHARGE);
        progress = tag.getInt("Progress");
    }

    private class PortItemHandler implements IItemHandler {
        @Override public int getSlots() { return SIZE; }
        @Override public ItemStack getStackInSlot(int slot) { return items.getStackInSlot(slot); }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (slot != INPUT_SLOT || findRecipe(stack) == null) return stack;
            return items.insertItem(INPUT_SLOT, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot != OUTPUT_SLOT) return ItemStack.EMPTY;
            return items.extractItem(OUTPUT_SLOT, amount, simulate);
        }

        @Override public int getSlotLimit(int slot) { return items.getSlotLimit(slot); }
        @Override public boolean isItemValid(int slot, ItemStack stack) { return slot == INPUT_SLOT && findRecipe(stack) != null; }
    }
}
