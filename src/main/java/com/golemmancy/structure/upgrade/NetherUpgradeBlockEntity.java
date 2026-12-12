package com.golemmancy.structure.upgrade;

import java.util.List;

import com.golemmancy.registry.ModBlockEntities;
import com.golemmancy.structure.StationControllerBlockEntity;
import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.miner.MinerBlock;
import com.golemmancy.structure.miner.MinerBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Upgrade do Nether (multibloco 2×2 — §8.3): não precisa de operador. Quando montado e encostado
 * num Porto de Upgrade da <b>Mineradora Avançada</b>, substitui os minérios normais por recursos
 * do Nether (Quartzo, Pedra Luminosa, Ouro, Magma e Detritos Ancestrais).
 */
public class NetherUpgradeBlockEntity extends StationControllerBlockEntity {
    private static final IItemHandler EMPTY_ITEMS = new ItemStackHandler(0);

    public NetherUpgradeBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.NETHER_UPGRADE.get(), pos, state);
    }

    @Override
    public boolean needsOperator() {
        return false;
    }

    public int getAttachedStationCount() {
        if (!isFormed() || level == null) return 0;
        return StructureUpgradeBlock.findAttachedStationsForMultiblock(level, this).size();
    }

    /** Ativa o modo Nether se estiver montado e acoplado a uma Mineradora Avançada. */
    public boolean isActiveFor(BlockPos stationPos) {
        if (!isFormed() || level == null) return false;
        List<StationControllerBlockEntity> attached =
                StructureUpgradeBlock.findAttachedStationsForMultiblock(level, this);
        for (StationControllerBlockEntity station : attached) {
            if (station.getBlockPos().equals(stationPos)
                    && station instanceof MinerBlockEntity miner
                    && miner.getTier() == MinerBlock.Tier.ADVANCED) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected StationStatus work() {
        return StationStatus.READY;
    }

    @Override
    public IItemHandler getPortItemHandler() {
        return EMPTY_ITEMS;
    }

    @Override
    public void dropContents() {
    }
}
