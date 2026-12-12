package com.golemmancy.structure.upgrade;

import java.util.List;

import javax.annotation.Nullable;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.registry.ModBlockEntities;
import com.golemmancy.structure.StationControllerBlockEntity;
import com.golemmancy.structure.StationStatus;

import net.minecraft.core.BlockPos;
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
 * Upgrade de Manivela (multibloco 2×2 — §9.1): um golem terrestre gira a manivela e acelera em
 * <b>+50%</b> a estrutura acoplada ao seu Porto de Upgrade.
 *
 * <p>Regra §9.1: <b>não pode ser dividida entre duas estruturas</b>. Se encostar em 2 ou mais
 * estruturas montadas ao mesmo tempo, para com aviso ({@link StationStatus#SHARED_CRANK}).
 */
public class CrankUpgradeBlockEntity extends StationControllerBlockEntity implements MenuProvider {
    public static final float SPEED_MULTIPLIER = 1.5F;
    private static final int ATTACH_CHECK_INTERVAL = 20;

    public static final int DATA_STATUS = 0;
    public static final int DATA_ATTACHED = 1;
    public static final int DATA_ACTIVE = 2;
    public static final int DATA_COUNT = 3;

    private static final IItemHandler EMPTY_ITEMS = new ItemStackHandler(0);

    private int attachCooldown;
    private int attachedCount;
    @Nullable private BlockPos targetStationPos;
    private boolean providingBoost;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_STATUS -> getStatus().ordinal();
                case DATA_ATTACHED -> attachedCount;
                case DATA_ACTIVE -> providingBoost ? 1 : 0;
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

    public CrankUpgradeBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CRANK_UPGRADE.get(), pos, state);
    }

    public ContainerData getData() {
        return data;
    }

    public int getAttachedCount() {
        return attachedCount;
    }

    /** Esta Manivela está ativa agora e acelerando exatamente a estrutura em {@code stationPos}? */
    public boolean isProvidingBoostTo(BlockPos stationPos) {
        return isFormed() && providingBoost && stationPos.equals(targetStationPos);
    }

    @Override
    public boolean canOperate(BaseGolem golem) {
        return golem.canRunGenerator();
    }

    @Override
    protected void onFormed() {
        attachCooldown = 0;
        refreshAttached();
    }

    @Override
    protected void onUnformed() {
        providingBoost = false;
        attachedCount = 0;
        targetStationPos = null;
    }

    @Override
    protected StationStatus work() {
        if (--attachCooldown <= 0) {
            attachCooldown = ATTACH_CHECK_INTERVAL;
            refreshAttached();
        }
        BaseGolem operator = getOperatorGolem();
        if (attachedCount > 1) {
            providingBoost = false;
            if (operator != null) operator.setRunningWheel(false);
            setLit(false);
            return StationStatus.SHARED_CRANK;
        }
        if (attachedCount == 0 || targetStationPos == null) {
            providingBoost = false;
            if (operator != null) operator.setRunningWheel(false);
            setLit(false);
            return StationStatus.READY;
        }
        if (operator == null || operator.isWoundDown() || !canOperate(operator)) {
            providingBoost = false;
            setLit(false);
            return StationStatus.NO_OPERATOR;
        }
        operator.setRunningWheel(true);
        if (level != null && (level.getGameTime() & 1L) == 0) {
            operator.drainWind(1);
        }
        providingBoost = true;
        setLit(true);
        return StationStatus.WORKING;
    }

    @Override
    protected void onIdle() {
        providingBoost = false;
        BaseGolem operator = getOperatorGolem();
        if (operator != null) operator.setRunningWheel(false);
        setLit(false);
    }

    private void refreshAttached() {
        if (level == null || !isFormed()) {
            attachedCount = 0;
            targetStationPos = null;
            return;
        }
        List<StationControllerBlockEntity> attached =
                StructureUpgradeBlock.findAttachedStationsForMultiblock(level, this);
        attachedCount = attached.size();
        targetStationPos = attachedCount == 1 ? attached.getFirst().getBlockPos().immutable() : null;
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
        return new CrankUpgradeMenu(containerId, inventory, this);
    }
}
