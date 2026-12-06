package com.golemmancy.entity.ai;

import java.util.Set;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;

/**
 * Navegação dos golems.
 *
 * <p>O Minecraft limita a busca de caminho ao "alcance" do mob (16 blocos). Para um destino mais longe,
 * a busca gasta todos os nós tentando chegar lá, devolve um caminho pela metade e precisa ser refeita
 * várias vezes no mesmo trecho. Aqui o alcance se ajusta à distância do destino: uma busca só, direta.
 */
public class GolemNavigation extends GroundPathNavigation {
    private static final float MIN_RANGE = 16.0F;
    private static final float MAX_RANGE = 64.0F;
    /** Folga para contornar obstáculos no caminho. */
    private static final float RANGE_MARGIN = 8.0F;

    public GolemNavigation(Mob mob, Level level) {
        super(mob, level);
    }

    /** Anda até um bloco (ex.: um baú), calculando o caminho com alcance proporcional à distância. */
    public boolean moveToBlock(BlockPos target, double speed) {
        return moveToBlock(target, speed, 1);
    }

    /**
     * Igual, mas o caminho pode terminar a até {@code accuracy} blocos do alvo. Plantas usam 2: uma cana
     * em cima da areia, por exemplo, não tem chão de pé a 1 bloco dela, mas o braço do golem alcança.
     */
    public boolean moveToBlock(BlockPos target, double speed, int accuracy) {
        float distance = (float) Math.sqrt(mob.blockPosition().distSqr(target));
        float range = Mth.clamp(distance + RANGE_MARGIN, MIN_RANGE, MAX_RANGE);
        setMaxVisitedNodesMultiplier(range / MIN_RANGE);
        Path path = createPath(Set.of(target), 8, false, accuracy, range);
        resetMaxVisitedNodesMultiplier();
        return moveTo(path, speed);
    }
}
