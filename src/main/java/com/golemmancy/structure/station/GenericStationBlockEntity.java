package com.golemmancy.structure.station;

import javax.annotation.Nullable;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.registry.ModBlockEntities;
import com.golemmancy.structure.MultiblockDefinition;
import com.golemmancy.structure.StationControllerBlockEntity;
import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.upgrade.StructureUpgradeBlock;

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
 * Entidade de bloco para as estruturas multibloco que já podem ser construídas, montadas,
 * operadas pela Batuta e consultadas no JEI enquanto suas mecânicas específicas entram nas
 * próximas etapas.
 *
 * <p><b>Desempenho:</b> não executa nada caro por tick; apenas responde ao estado da estrutura e
 * mantém em cache as contagens de portos ao montar.
 */
public class GenericStationBlockEntity extends StationControllerBlockEntity implements MenuProvider {
    public static final int DATA_STATUS = 0;
    public static final int DATA_GOLEM_PORTS = 1;
    public static final int DATA_UPGRADE_PORTS = 2;
    public static final int DATA_ROTATION_PORTS = 3;
    public static final int DATA_SPEC = 4;
    public static final int DATA_ATTACHED = 5;
    public static final int DATA_COUNT = 6;

    private static final IItemHandler EMPTY_HANDLER = new ItemStackHandler(0);

    private int golemPortCount;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case DATA_STATUS -> getStatus().ordinal();
                case DATA_GOLEM_PORTS -> getGolemPortCount();
                case DATA_UPGRADE_PORTS -> getUpgradePorts().size();
                case DATA_ROTATION_PORTS -> getRotationPorts().size();
                case DATA_SPEC -> getSpec().ordinal();
                case DATA_ATTACHED -> getAttachedStationCount();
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

    public GenericStationBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GENERIC_STATION.get(), pos, state);
    }

    public StationSpec getSpec() {
        return getBlockState().getBlock() instanceof GenericStationBlock block ? block.getSpec() : StationSpec.BASIC_MINER;
    }

    @Override
    public boolean needsOperator() {
        return getSpec().needsOperator();
    }

    @Override
    public boolean canOperate(BaseGolem golem) {
        if (getSpec() == StationSpec.CRANK_UPGRADE) return golem.canRunGenerator();
        return true;
    }

    public int getGolemPortCount() {
        if (golemPortCount == 0 && isFormed()) refreshGolemPortCount();
        return golemPortCount;
    }

    /** Para upgrades multibloco (Manivela / Nether): quantas estruturas montadas estão encostadas pelos Portos de Upgrade. */
    public int getAttachedStationCount() {
        if (!isFormed() || level == null || !getSpec().isUpgradeMultiblock()) return 0;
        return StructureUpgradeBlock.findAttachedStationsForMultiblock(level, this).size();
    }

    public ContainerData getData() {
        return data;
    }

    @Override
    protected void onFormed() {
        refreshGolemPortCount();
    }

    @Override
    protected void onUnformed() {
        golemPortCount = 0;
    }

    private void refreshGolemPortCount() {
        MultiblockDefinition def = getDefinition();
        if (def == null) {
            golemPortCount = 0;
            return;
        }
        int count = 0;
        for (MultiblockDefinition.Entry entry : def.entries()) {
            if (entry.role() == MultiblockDefinition.Role.PORT) count++;
        }
        golemPortCount = count;
    }

    @Override
    protected StationStatus work() {
        return StationStatus.READY;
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
        return new GenericStationMenu(containerId, inventory, this);
    }
}
