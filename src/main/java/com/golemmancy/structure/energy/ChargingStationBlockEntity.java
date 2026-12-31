package com.golemmancy.structure.energy;

import com.golemmancy.structure.upgrade.StructureUpgradeBlock;
import java.util.UUID;

import javax.annotation.Nullable;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.registry.ModBlockEntities;
import com.golemmancy.structure.StationControllerBlock;
import com.golemmancy.structure.StationControllerBlockEntity;
import com.golemmancy.structure.StationStatus;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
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
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Estação de Carregamento: recebe rotação de um Gerador pelos Portos de Rotação, recarrega a corda
 * dos golems e conserta golems feridos usando ingredientes do material deles (D101).
 *
 * <p>Existe em três tamanhos ({@link #getCapacity()} = 1, 2 ou 4): o estoque de rotação e o número
 * de golems atendidos ao mesmo tempo crescem com o tamanho da estrutura. Não precisa de operador
 * próprio: os golems vêm até as vagas na frente dela quando precisam.
 */
public class ChargingStationBlockEntity extends StationControllerBlockEntity implements MenuProvider {
    /** Maior número de vagas suportado por qualquer variante da estação. */
    public static final int MAX_CAPACITY = 4;
    /** Rotação máxima guardada por vaga (2.400 = 24.000 de corda por vaga). */
    public static final int MAX_ROTATION = 2400;
    /** Quanta corda cada unidade de rotação gera. */
    public static final int WIND_PER_ROTATION = 10;
    /** RF por tick de recarga com o Upgrade de Energia acoplado (+50% de velocidade). */
    public static final int ENERGY_BOOST_RF_PER_TICK = 10;
    /** Rotação gasta por tick ao dar corda (120 corda/tick = 0% a 100% em 5 segundos). */
    public static final int CHARGE_RATE_ROTATION = 12;
    /** Intervalo em ticks entre cada ingrediente gasto no conserto (1 segundo). */
    public static final int REPAIR_INTERVAL = 20;
    /** Espaços para ingredientes de conserto (trigo, madeira, lã, argila...). */
    public static final int REPAIR_SLOTS = 3;
    /** Tempo sem contato até uma vaga reservada expirar (evita vaga presa se o golem morrer ou sumir). */
    private static final long SLOT_TIMEOUT = 30L;

    public static final int DATA_ROTATION = 0;
    public static final int DATA_MAX_ROTATION = 1;
    public static final int DATA_STATUS = 2;
    public static final int DATA_ACTIVE_GOLEMS = 3;
    public static final int DATA_CAPACITY = 4;
    public static final int DATA_COUNT = 5;

    private final ItemStackHandler items = new ItemStackHandler(REPAIR_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final IItemHandler portHandler = new PortItemHandler();

    private int rotation;
    private int activeTicks;
    private final UUID[] slotOwners = new UUID[MAX_CAPACITY];
    private final long[] slotLastTick = new long[MAX_CAPACITY];

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_ROTATION -> rotation;
                case DATA_MAX_ROTATION -> getMaxRotation();
                case DATA_STATUS -> getStatus().ordinal();
                case DATA_ACTIVE_GOLEMS -> getActiveGolemCount();
                case DATA_CAPACITY -> getCapacity();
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

    public ChargingStationBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CHARGING_STATION.get(), pos, state);
    }

    @Override
    public boolean needsOperator() {
        return false;
    }

    /** Quantos golems esta estação consegue recarregar ao mesmo tempo (1, 2 ou 4). */
    public int getCapacity() {
        return getBlockState().getBlock() instanceof ChargingStationBlock block ? block.getCapacity() : 1;
    }

    /** Rotação máxima acumulada (escala com o tamanho da estação: 2.400 / 4.800 / 9.600). */
    public int getMaxRotation() {
        return MAX_ROTATION * getCapacity();
    }

    public ItemStackHandler getItems() {
        return items;
    }

    public ContainerData getData() {
        return data;
    }

    public int getRotation() {
        return rotation;
    }

    public Direction getFacing() {
        return getBlockState().getValue(StationControllerBlock.FACING);
    }

    /** Vaga principal (na frente do controlador, no chão). */
    public BlockPos getChargingSpot() {
        return getOperatorSpot();
    }

    /**
     * Devolve o ponto de parada próprio deste golem na frente da estação, para que vários golems
     * não fiquem empilhados no mesmo bloco em carregadores de 2 ou 4 vagas.
     */
    public BlockPos getChargingSpotFor(BaseGolem golem) {
        int capacity = getCapacity();
        if (capacity <= 1) return getOperatorSpot();
        int slot = findSlotIndex(golem.getUUID());
        if (slot < 0) slot = Math.floorMod(golem.getId(), capacity);
        return getSlotSpot(slot, capacity);
    }

    /**
     * Vaga deste golem dentro da estação (ele pula para lá). 1 vaga: o meio; 2 vagas: os lados do meio;
     * 4 vagas: os quatro cantos de dentro.
     */
    public BlockPos getDockSpotFor(BaseGolem golem) {
        int capacity = getCapacity();
        Direction back = getFacing().getOpposite();
        Direction right = getFacing().getClockWise();
        BlockPos center = worldPosition.relative(back);
        if (capacity <= 1) return center;
        int slot = findSlotIndex(golem.getUUID());
        if (slot < 0) slot = Math.floorMod(golem.getId(), capacity);
        if (capacity == 2) return center.relative(right, slot == 0 ? -1 : 1);
        BlockPos row = worldPosition.relative(back, slot < 2 ? 1 : 3);
        return row.relative(right, slot % 2 == 0 ? -1 : 1);
    }

    private BlockPos getSlotSpot(int slot, int capacity) {
        BlockPos base = getOperatorSpot();
        Direction right = getFacing().getClockWise();
        if (capacity == 2) {
            return base.relative(right, slot == 0 ? -1 : 1);
        }
        int offset = switch (slot) {
            case 0 -> -2;
            case 1 -> -1;
            case 2 -> 1;
            default -> 2;
        };
        return base.relative(right, offset);
    }

    /** Há vaga livre (ou o próprio golem já tem uma vaga reservada)? */
    public boolean canAccept(BaseGolem golem) {
        if (!isFormed()) return false;
        pruneExpiredSlots();
        UUID id = golem.getUUID();
        int cap = getCapacity();
        for (int i = 0; i < cap; i++) {
            if (id.equals(slotOwners[i])) return true;
        }
        for (int i = 0; i < cap; i++) {
            if (slotOwners[i] == null) return true;
        }
        return false;
    }

    /** Reserva ou renova a vaga deste golem. Devolve false se todas as vagas estiverem ocupadas. */
    public boolean claimSlot(BaseGolem golem) {
        if (!isFormed() || level == null) return false;
        pruneExpiredSlots();
        UUID id = golem.getUUID();
        long now = level.getGameTime();
        int cap = getCapacity();
        int free = -1;
        for (int i = 0; i < cap; i++) {
            if (id.equals(slotOwners[i])) {
                slotLastTick[i] = now;
                return true;
            }
            if (free < 0 && slotOwners[i] == null) free = i;
        }
        if (free < 0) return false;
        slotOwners[free] = id;
        slotLastTick[free] = now;
        return true;
    }

    /** Libera imediatamente a vaga ocupada por este golem. */
    public void releaseSlot(BaseGolem golem) {
        UUID id = golem.getUUID();
        for (int i = 0; i < MAX_CAPACITY; i++) {
            if (id.equals(slotOwners[i])) {
                slotOwners[i] = null;
                slotLastTick[i] = 0L;
            }
        }
    }

    /** Quantas vagas estão ocupadas neste momento. */
    public int getActiveGolemCount() {
        pruneExpiredSlots();
        int count = 0;
        int cap = getCapacity();
        for (int i = 0; i < cap; i++) {
            if (slotOwners[i] != null) count++;
        }
        return count;
    }

    private int findSlotIndex(UUID id) {
        int cap = getCapacity();
        for (int i = 0; i < cap; i++) {
            if (id.equals(slotOwners[i])) return i;
        }
        return -1;
    }

    private void pruneExpiredSlots() {
        if (level == null) return;
        long now = level.getGameTime();
        for (int i = 0; i < MAX_CAPACITY; i++) {
            if (slotOwners[i] != null && now - slotLastTick[i] > SLOT_TIMEOUT) {
                slotOwners[i] = null;
                slotLastTick[i] = 0L;
            }
        }
    }

    private void clearSlots() {
        for (int i = 0; i < MAX_CAPACITY; i++) {
            slotOwners[i] = null;
            slotLastTick[i] = 0L;
        }
    }

    /** RF/FE que vale 1 de rotação (D112). Ajustável em {@code charger.rf_per_rotation}. */
    public static final int RF_PER_ROTATION = 20;
    /** Pedaço de RF que ainda não fechou 1 de rotação (não se perde entre ticks). */
    private int rfRemainder;
    private final net.neoforged.neoforge.energy.IEnergyStorage rfInput = new RfInput();

    /**
     * Entrada de RF/FE de outros mods pelos Portos de Rotação (D112): cada {@code charger.rf_per_rotation} RF vira
     * 1 de rotação. Só funciona depois da pesquisa que libera o recurso {@code charger_rf} (nos dados).
     */
    public net.neoforged.neoforge.energy.IEnergyStorage getRfInput() {
        return rfInput;
    }

    public boolean acceptsRf() {
        return isFormed() && level != null
                && com.golemmancy.research.ResearchLocks.isUnlocked(level,
                        com.golemmancy.research.ResearchLocks.forFeature("charger_rf"));
    }

    private int rfPerRotation() {
        return Math.max(1, com.golemmancy.dev.DevValues.getInt("charger.rf_per_rotation", RF_PER_ROTATION));
    }

    private class RfInput implements net.neoforged.neoforge.energy.IEnergyStorage {
        @Override
        public int receiveEnergy(int max, boolean simulate) {
            if (max <= 0 || !acceptsRf()) return 0;
            int per = rfPerRotation();
            int room = getMaxRotation() - rotation;
            if (room <= 0) return 0;
            // RF que cabe: o que falta para encher, menos o pedaço já guardado.
            long canTake = (long) room * per - rfRemainder;
            int take = (int) Math.max(0, Math.min(max, canTake));
            if (take <= 0 || simulate) return take;
            int total = rfRemainder + take;
            int rot = total / per;
            rfRemainder = total % per;
            if (rot > 0) receiveRotation(rot);
            setChanged();
            return take;
        }

        @Override
        public int extractEnergy(int max, boolean simulate) {
            return 0;
        }

        @Override
        public int getEnergyStored() {
            return rotation * rfPerRotation() + rfRemainder;
        }

        @Override
        public int getMaxEnergyStored() {
            return getMaxRotation() * rfPerRotation();
        }

        @Override
        public boolean canExtract() {
            return false;
        }

        @Override
        public boolean canReceive() {
            return acceptsRf();
        }
    }

    /** Recebe rotação de um Gerador; devolve quanto realmente coube. */
    public int receiveRotation(int amount) {
        int maxRot = getMaxRotation();
        if (!isFormed() || amount <= 0 || rotation >= maxRot) return 0;
        int accepted = Math.min(amount, maxRot - rotation);
        rotation += accepted;
        setChanged();
        return accepted;
    }

    public boolean canRecharge() {
        return isFormed() && rotation > 0;
    }

    public boolean canRepair(BaseGolem golem) {
        if (!isFormed()) return false;
        return findRepairSlot(golem) >= 0;
    }

    /**
     * Atende um golem que está na sua vaga: dá corda usando a rotação acumulada e, se estiver ferido,
     * consome um ingrediente compatível para curá-lo. Respeita o limite de vagas simultâneas.
     */
    public void serviceGolem(BaseGolem golem) {
        if (!isFormed() || level == null || level.isClientSide) return;
        if (!claimSlot(golem)) return;
        boolean worked = false;

        if (golem.getWind() < golem.getMaxWind() && rotation > 0) {
            int windPerRotation = Math.max(1, com.golemmancy.dev.DevValues.getInt("charger.wind_per_rotation", WIND_PER_ROTATION));
            int neededWind = golem.getMaxWind() - golem.getWind();
            int neededRot = (neededWind + windPerRotation - 1) / windPerRotation;
            // Manivela: +50% de velocidade; Upgrade de Energia: +50% gastando RF (papéis fixos, §9.1).
            boolean rfBoost = hasUpgrade(StructureUpgradeBlock.Kind.ENERGY) && hasUpgradeEnergy(ENERGY_BOOST_RF_PER_TICK);
            float speed = getUpgradeSpeedMultiplier() * (rfBoost ? 1.5F : 1.0F);
            int rate = Math.max(1, Math.round(com.golemmancy.dev.DevValues.getInt("charger.rate", CHARGE_RATE_ROTATION) * speed));
            int used = Math.min(rotation, Math.min(rate, neededRot));
            if (used > 0) {
                rotation -= used;
                if (rfBoost) consumeUpgradeEnergy(ENERGY_BOOST_RF_PER_TICK);
                golem.addWind(used * windPerRotation);
                worked = true;
                if ((level.getGameTime() & 15L) == 0) {
                    float pitch = 0.85F + (golem.getWindPercent() / 100.0F) * 0.65F;
                    level.playSound(null, worldPosition, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.3F, pitch);
                }
            }
        }

        if (golem.isDamaged() && level.getGameTime() % REPAIR_INTERVAL == 0) {
            int slot = findRepairSlot(golem);
            if (slot >= 0) {
                ItemStack stack = items.getStackInSlot(slot);
                float heal = golem.getRepairAmount(stack);
                if (heal > 0.0F) {
                    items.extractItem(slot, 1, false);
                    golem.heal(heal);
                    worked = true;
                    level.playSound(null, worldPosition, SoundEvents.ARMOR_EQUIP_GENERIC.value(),
                            SoundSource.BLOCKS, 0.5F, 1.25F);
                }
            }
        }

        if (worked) {
            activeTicks = 20;
            setChanged();
        }
    }

    private int findRepairSlot(BaseGolem golem) {
        for (int i = 0; i < REPAIR_SLOTS; i++) {
            ItemStack stack = items.getStackInSlot(i);
            if (!stack.isEmpty() && golem.getRepairAmount(stack) > 0.0F) return i;
        }
        return -1;
    }

    /** Este item serve para consertar algum golem? (Usado pelo porto inteligente e pela tela.) */
    public static boolean isRepairIngredient(ItemStack stack) {
        if (stack.isEmpty()) return false;
        return stack.is(Items.WHEAT)
                || stack.is(Items.HAY_BLOCK)
                || stack.is(ItemTags.PLANKS)
                || stack.is(ItemTags.LOGS)
                || stack.is(ItemTags.WOOL)
                || stack.is(Items.CLAY_BALL)
                || stack.is(Items.BRICK)
                || stack.is(ItemTags.TERRACOTTA)
                || stack.is(Items.COPPER_INGOT)
                || stack.is(Items.COPPER_BLOCK)
                || stack.is(Items.CUT_COPPER);
    }

    @Override
    protected StationStatus work() {
        if (level != null && (level.getGameTime() % 20L) == 0) {
            pruneExpiredSlots();
        }
        if (activeTicks > 0) {
            activeTicks--;
            setLit(true);
            return StationStatus.WORKING;
        }
        setLit(false);
        return rotation > 0 ? StationStatus.READY : StationStatus.NO_ROTATION;
    }

    @Override
    protected void onFormed() {
        RotationNetwork.markTopologyDirty();
    }

    @Override
    protected void onUnformed() {
        activeTicks = 0;
        clearSlots();
        RotationNetwork.markTopologyDirty();
    }

    @Override
    public IItemHandler getPortItemHandler() {
        return portHandler;
    }

    /** Pelo porto, os golems só entregam ingredientes de conserto (nunca retiram). */
    private class PortItemHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return REPAIR_SLOTS;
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
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return items.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return isRepairIngredient(stack);
        }
    }

    @Override
    public void dropContents() {
        if (level == null) return;
        for (int i = 0; i < REPAIR_SLOTS; i++) {
            ItemStack stack = items.getStackInSlot(i);
            if (stack.isEmpty()) continue;
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack);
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
        return new ChargingStationMenu(containerId, inventory, this);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
        tag.putInt("Rotation", rotation);
        tag.putInt("RfRemainder", rfRemainder);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Items")) items.deserializeNBT(registries, tag.getCompound("Items"));
        rotation = Math.clamp(tag.getInt("Rotation"), 0, getMaxRotation());
        rfRemainder = Math.max(0, tag.getInt("RfRemainder"));
    }
}
