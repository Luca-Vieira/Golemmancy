package com.golemmancy.structure.energy;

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
 * Estação de Carregamento: recebe rotação de um Gerador (encostado ou por Caixas de Engrenagens),
 * recarrega a corda dos golems e conserta golems feridos usando ingredientes do material deles (D101).
 *
 * <p>Não precisa de operador próprio: os golems vêm até a frente dela quando precisam.
 */
public class ChargingStationBlockEntity extends StationControllerBlockEntity implements MenuProvider {
    /** Rotação máxima guardada (equivale a 24.000 de corda: recarrega 2 golems inteiros do zero). */
    public static final int MAX_ROTATION = 2400;
    /** Quanta corda cada unidade de rotação gera. */
    public static final int WIND_PER_ROTATION = 10;
    /** Rotação gasta por tick ao dar corda (120 corda/tick = 0% a 100% em 5 segundos). */
    public static final int CHARGE_RATE_ROTATION = 12;
    /** Intervalo em ticks entre cada ingrediente gasto no conserto (1 segundo). */
    public static final int REPAIR_INTERVAL = 20;
    /** Espaços para ingredientes de conserto (trigo, madeira, lã...). */
    public static final int REPAIR_SLOTS = 3;

    public static final int DATA_ROTATION = 0;
    public static final int DATA_MAX_ROTATION = 1;
    public static final int DATA_STATUS = 2;
    public static final int DATA_COUNT = 3;

    private final ItemStackHandler items = new ItemStackHandler(REPAIR_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final IItemHandler portHandler = new PortItemHandler();

    private int rotation;
    private int activeTicks;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_ROTATION -> rotation;
                case DATA_MAX_ROTATION -> MAX_ROTATION;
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

    public ChargingStationBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CHARGING_STATION.get(), pos, state);
    }

    @Override
    public boolean needsOperator() {
        return false;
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

    /** Onde o golem para para recarregar e ser consertado (na frente do controlador, no chão). */
    public BlockPos getChargingSpot() {
        return getOperatorSpot();
    }

    /** Recebe rotação de um Gerador; devolve quanto realmente coube. */
    public int receiveRotation(int amount) {
        if (!isFormed() || amount <= 0 || rotation >= MAX_ROTATION) return 0;
        int accepted = Math.min(amount, MAX_ROTATION - rotation);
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
     * Atende um golem que está no posto: dá corda usando a rotação acumulada e, se estiver ferido,
     * consome um ingrediente compatível para curá-lo.
     */
    public void serviceGolem(BaseGolem golem) {
        if (!isFormed() || level == null || level.isClientSide) return;
        boolean worked = false;

        if (golem.getWind() < golem.getMaxWind() && rotation > 0) {
            int neededWind = golem.getMaxWind() - golem.getWind();
            int neededRot = (neededWind + WIND_PER_ROTATION - 1) / WIND_PER_ROTATION;
            int used = Math.min(rotation, Math.min(CHARGE_RATE_ROTATION, neededRot));
            if (used > 0) {
                rotation -= used;
                golem.addWind(used * WIND_PER_ROTATION);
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
                || stack.is(ItemTags.TERRACOTTA);
    }

    @Override
    protected StationStatus work() {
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
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Items")) items.deserializeNBT(registries, tag.getCompound("Items"));
        rotation = Math.clamp(tag.getInt("Rotation"), 0, MAX_ROTATION);
    }
}
