package com.golemmancy.structure.upgrade;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.golemmancy.structure.StationControllerBlockEntity;
import com.golemmancy.structure.StructurePartBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.material.Fluid;

/**
 * Cache leve dos upgrades encostados nos Portos de Upgrade de uma estrutura montada.
 *
 * <p>Só escaneia os vizinhos dos Portos de Upgrade no máximo a cada {@link #REFRESH_INTERVAL} ticks
 * (ou ao montar/desmontar). Estruturas sem Portos de Upgrade têm custo zero.
 */
public final class StructureUpgrades {
    private static final int REFRESH_INTERVAL = 20;

    public static final int MASK_COMBUSTION = 1;
    public static final int MASK_ENERGY = 2;
    public static final int MASK_FLUID = 4;
    public static final int MASK_CRANK_ACTIVE = 8;
    public static final int MASK_NETHER = 16;

    private final List<BlockPos> combustionPositions = new ArrayList<>();
    private final List<BlockPos> fluidPositions = new ArrayList<>();
    private final List<BlockPos> energyPositions = new ArrayList<>();
    private final List<BlockPos> crankPositions = new ArrayList<>();
    private final List<BlockPos> netherPositions = new ArrayList<>();
    private long lastRefreshTick = Long.MIN_VALUE;

    public void clear() {
        combustionPositions.clear();
        fluidPositions.clear();
        energyPositions.clear();
        crankPositions.clear();
        netherPositions.clear();
        lastRefreshTick = Long.MIN_VALUE;
    }

    public void markDirty() {
        lastRefreshTick = Long.MIN_VALUE;
    }

    public void refreshIfNeeded(StationControllerBlockEntity station) {
        Level level = station.getLevel();
        if (level == null || !station.isFormed()) {
            clear();
            return;
        }
        List<BlockPos> ports = station.getUpgradePorts();
        if (ports.isEmpty()) {
            return;
        }
        long now = level.getGameTime();
        if (lastRefreshTick != Long.MIN_VALUE && now - lastRefreshTick < REFRESH_INTERVAL) {
            return;
        }
        lastRefreshTick = now;

        combustionPositions.clear();
        fluidPositions.clear();
        energyPositions.clear();
        crankPositions.clear();
        netherPositions.clear();

        Set<BlockPos> seen = new LinkedHashSet<>();
        for (BlockPos portPos : ports) {
            for (Direction dir : Direction.values()) {
                BlockPos neighbor = portPos.relative(dir);
                if (!level.isLoaded(neighbor)) continue;
                BlockEntity be = level.getBlockEntity(neighbor);
                if (be instanceof StructureUpgradeBlockEntity upgrade) {
                    if (!seen.add(neighbor)) continue;
                    switch (upgrade.getKind()) {
                        case COMBUSTION -> combustionPositions.add(neighbor.immutable());
                        case FLUID -> fluidPositions.add(neighbor.immutable());
                        case ENERGY -> energyPositions.add(neighbor.immutable());
                    }
                } else if (be instanceof CrankUpgradeBlockEntity crank && crank.isFormed()) {
                    BlockPos ctrlPos = crank.getBlockPos();
                    if (seen.add(ctrlPos)) crankPositions.add(ctrlPos.immutable());
                } else if (be instanceof NetherUpgradeBlockEntity nether && nether.isFormed()) {
                    BlockPos ctrlPos = nether.getBlockPos();
                    if (seen.add(ctrlPos)) netherPositions.add(ctrlPos.immutable());
                } else if (be instanceof StructurePartBlockEntity part) {
                    StationControllerBlockEntity ctrl = part.getController();
                    if (ctrl instanceof CrankUpgradeBlockEntity crank && crank.isFormed()) {
                        BlockPos ctrlPos = crank.getBlockPos();
                        if (seen.add(ctrlPos)) crankPositions.add(ctrlPos.immutable());
                    } else if (ctrl instanceof NetherUpgradeBlockEntity nether && nether.isFormed()) {
                        BlockPos ctrlPos = nether.getBlockPos();
                        if (seen.add(ctrlPos)) netherPositions.add(ctrlPos.immutable());
                    }
                }
            }
        }
    }

    public boolean hasKind(StationControllerBlockEntity station, StructureUpgradeBlock.Kind kind) {
        refreshIfNeeded(station);
        Level level = station.getLevel();
        if (level == null) return false;
        List<BlockPos> list = switch (kind) {
            case COMBUSTION -> combustionPositions;
            case FLUID -> fluidPositions;
            case ENERGY -> energyPositions;
        };
        for (BlockPos pos : list) {
            if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof StructureUpgradeBlockEntity u
                    && u.getKind() == kind) {
                return true;
            }
        }
        return false;
    }

    public float getSpeedMultiplier(StationControllerBlockEntity station) {
        refreshIfNeeded(station);
        Level level = station.getLevel();
        if (level == null || crankPositions.isEmpty()) return 1.0F;
        for (BlockPos pos : crankPositions) {
            if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof CrankUpgradeBlockEntity crank
                    && crank.isProvidingBoostTo(station.getBlockPos())) {
                return CrankUpgradeBlockEntity.SPEED_MULTIPLIER;
            }
        }
        return 1.0F;
    }

    public int consumeCombustionFuel(StationControllerBlockEntity station) {
        refreshIfNeeded(station);
        Level level = station.getLevel();
        if (level == null) return 0;
        for (BlockPos pos : combustionPositions) {
            if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof StructureUpgradeBlockEntity upgrade) {
                int burn = upgrade.consumeCombustionFuel();
                if (burn > 0) return burn;
            }
        }
        return 0;
    }

    public int consumeFurnaceFluid(StationControllerBlockEntity station) {
        refreshIfNeeded(station);
        Level level = station.getLevel();
        if (level == null) return 0;
        for (BlockPos pos : fluidPositions) {
            if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof StructureUpgradeBlockEntity upgrade) {
                int burn = upgrade.consumeFurnaceFluid();
                if (burn > 0) return burn;
            }
        }
        return 0;
    }

    public boolean hasFluid(StationControllerBlockEntity station, Fluid required, int baseAmountMb) {
        refreshIfNeeded(station);
        Level level = station.getLevel();
        if (level == null) return false;
        for (BlockPos pos : fluidPositions) {
            if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof StructureUpgradeBlockEntity upgrade
                    && upgrade.hasFluid(required, baseAmountMb)) {
                return true;
            }
        }
        return false;
    }

    public boolean consumeFluid(StationControllerBlockEntity station, Fluid required, int baseAmountMb) {
        refreshIfNeeded(station);
        Level level = station.getLevel();
        if (level == null) return false;
        for (BlockPos pos : fluidPositions) {
            if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof StructureUpgradeBlockEntity upgrade
                    && upgrade.consumeFluid(required, baseAmountMb)) {
                return true;
            }
        }
        return false;
    }

    public boolean hasEnergy(StationControllerBlockEntity station, int baseRf) {
        refreshIfNeeded(station);
        Level level = station.getLevel();
        if (level == null) return false;
        for (BlockPos pos : energyPositions) {
            if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof StructureUpgradeBlockEntity upgrade
                    && upgrade.hasEnergy(baseRf)) {
                return true;
            }
        }
        return false;
    }

    public boolean consumeEnergy(StationControllerBlockEntity station, int baseRf) {
        refreshIfNeeded(station);
        Level level = station.getLevel();
        if (level == null) return false;
        for (BlockPos pos : energyPositions) {
            if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof StructureUpgradeBlockEntity upgrade
                    && upgrade.consumeEnergy(baseRf)) {
                return true;
            }
        }
        return false;
    }

    public int chargeEnergyUpgrades(StationControllerBlockEntity station, int baseRf) {
        refreshIfNeeded(station);
        Level level = station.getLevel();
        if (level == null || energyPositions.isEmpty() || baseRf <= 0) return 0;
        int remaining = baseRf;
        int totalSent = 0;
        for (BlockPos pos : energyPositions) {
            if (remaining <= 0) break;
            if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof StructureUpgradeBlockEntity upgrade) {
                int sent = upgrade.chargeFromGenerator(remaining);
                remaining -= sent;
                totalSent += sent;
            }
        }
        return totalSent;
    }

    public boolean hasNetherUpgrade(StationControllerBlockEntity station) {
        refreshIfNeeded(station);
        Level level = station.getLevel();
        if (level == null || netherPositions.isEmpty()) return false;
        for (BlockPos pos : netherPositions) {
            if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof NetherUpgradeBlockEntity nether
                    && nether.isActiveFor(station.getBlockPos())) {
                return true;
            }
        }
        return false;
    }

    public int getSummaryMask(StationControllerBlockEntity station) {
        int mask = 0;
        if (hasKind(station, StructureUpgradeBlock.Kind.COMBUSTION)) mask |= MASK_COMBUSTION;
        if (hasKind(station, StructureUpgradeBlock.Kind.ENERGY)) mask |= MASK_ENERGY;
        if (hasKind(station, StructureUpgradeBlock.Kind.FLUID)) mask |= MASK_FLUID;
        if (getSpeedMultiplier(station) > 1.0F) mask |= MASK_CRANK_ACTIVE;
        if (hasNetherUpgrade(station)) mask |= MASK_NETHER;
        return mask;
    }
}
