package com.golemmancy.entity.ai;

import javax.annotation.Nullable;

import com.golemmancy.entity.BaseGolem;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Onde um golem fica de pé para trabalhar num bloco (colher, plantar, cortar uma árvore...). */
public final class WorkSpots {
    private WorkSpots() {}

    /**
     * Ao lado do bloco, na mesma altura ou um bloco abaixo (uma cana em cima da areia, por exemplo), o
     * lugar mais perto do golem. Sem lugar ao lado, em cima do próprio bloco (dá para pisar numa
     * plantação). Nulo = não há onde ficar.
     *
     * <p>O golem anda até o lugar exato (não "perto dele"): de lá o braço alcança o bloco.
     */
    @Nullable
    public static BlockPos standingSpot(BaseGolem golem, BlockPos block) {
        Level level = golem.level();
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int dy = 0; dy >= -1; dy--) {
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos spot = block.relative(direction).above(dy);
                if (!canStand(level, spot)) continue;
                double distance = golem.distanceToSqr(Vec3.atBottomCenterOf(spot));
                if (distance < bestDistance) {
                    best = spot;
                    bestDistance = distance;
                }
            }
        }
        if (best == null && canStand(level, block)) return block;
        return best;
    }

    /** Dá para ficar de pé aqui? (Passagem livre de dois blocos, sem água, com chão firme embaixo.) */
    public static boolean canStand(Level level, BlockPos pos) {
        BlockState feet = level.getBlockState(pos);
        if (!feet.getCollisionShape(level, pos).isEmpty() || !feet.getFluidState().isEmpty()) return false;
        BlockState head = level.getBlockState(pos.above());
        if (!head.getCollisionShape(level, pos.above()).isEmpty()) return false;
        BlockPos below = pos.below();
        return !level.getBlockState(below).getCollisionShape(level, below).isEmpty();
    }
}
