package com.golemmancy.storage;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Busca de conectores e interfaces por perto.
 *
 * <p><b>Desempenho:</b> só olha os "blocos com dados" das chunks carregadas no alcance (nunca bloco a
 * bloco), e só quando um conector ou uma interface é colocado ou quebrado.
 */
public final class StorageNetworks {
    /** Alcance da rede: um conector entra na rede da interface a até tantos blocos (em cada eixo). */
    public static final int RANGE = 32;

    public static boolean inRange(BlockPos a, BlockPos b) {
        return Math.abs(a.getX() - b.getX()) <= RANGE && Math.abs(a.getY() - b.getY()) <= RANGE
                && Math.abs(a.getZ() - b.getZ()) <= RANGE;
    }

    /** Todos os blocos com dados deste tipo no alcance de {@code center} (só chunks carregadas). */
    public static <T extends BlockEntity> List<T> findInRange(Level level, BlockPos center, Class<T> type) {
        List<T> found = new ArrayList<>();
        int minX = (center.getX() - RANGE) >> 4;
        int maxX = (center.getX() + RANGE) >> 4;
        int minZ = (center.getZ() - RANGE) >> 4;
        int maxZ = (center.getZ() + RANGE) >> 4;
        for (int cx = minX; cx <= maxX; cx++) {
            for (int cz = minZ; cz <= maxZ; cz++) {
                if (!level.hasChunk(cx, cz)) continue;
                LevelChunk chunk = level.getChunk(cx, cz);
                for (BlockEntity be : chunk.getBlockEntities().values()) {
                    if (type.isInstance(be) && !be.isRemoved() && inRange(center, be.getBlockPos())) found.add(type.cast(be));
                }
            }
        }
        return found;
    }

    /** A interface mais perto no alcance (ignorando {@code except}). */
    @Nullable
    public static StorageInterfaceBlockEntity nearestInterface(Level level, BlockPos pos, @Nullable BlockPos except) {
        StorageInterfaceBlockEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (StorageInterfaceBlockEntity candidate : findInRange(level, pos, StorageInterfaceBlockEntity.class)) {
            if (candidate.getBlockPos().equals(except)) continue;
            double distance = candidate.getBlockPos().distSqr(pos);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = candidate;
            }
        }
        return best;
    }

    private StorageNetworks() {}
}
