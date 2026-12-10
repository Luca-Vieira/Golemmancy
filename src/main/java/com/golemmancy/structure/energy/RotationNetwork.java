package com.golemmancy.structure.energy;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;

import com.golemmancy.registry.ModBlocks;
import com.golemmancy.structure.GolemPortBlockEntity;
import com.golemmancy.structure.StationControllerBlockEntity;
import com.golemmancy.structure.StructurePartBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Rede de rotação: liga Geradores de Energia às Estações de Carregamento por contato direto
 * ou por linhas de Caixas de Engrenagens.
 *
 * <p><b>Desempenho:</b> a busca só roda quando uma engrenagem, gerador ou carregador muda no mundo
 * (versão global {@link #topologyVersion()}). Em regime normal, o gerador só lê a lista em cache.
 */
public final class RotationNetwork {
    /** Limite de caixas de engrenagens percorridas a partir de um gerador (evita buscas infinitas). */
    public static final int MAX_GEARBOXES = 64;

    private static long version = 1L;

    private RotationNetwork() {}

    public static long topologyVersion() {
        return version;
    }

    /** Chame sempre que uma engrenagem é colocada/quebrada ou uma estrutura de energia monta/desmonta. */
    public static void markTopologyDirty() {
        version++;
    }

    /**
     * Descobre todas as Estações de Carregamento montadas ligadas a este gerador (encostadas em
     * qualquer bloco dele ou conectadas por Caixas de Engrenagens).
     */
    public static List<BlockPos> findConnectedChargers(Level level, PowerGeneratorBlockEntity generator) {
        Set<BlockPos> visited = new HashSet<>();
        Queue<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> chargers = new HashSet<>();

        // Começa em todos os blocos da estrutura do gerador (controlador + casca).
        BlockPos controllerPos = generator.getBlockPos();
        visited.add(controllerPos);
        queue.add(controllerPos);
        for (BlockPos member : generator.getMembers()) {
            if (visited.add(member)) queue.add(member);
        }

        int gearboxes = 0;
        while (!queue.isEmpty()) {
            BlockPos current = queue.poll();
            for (Direction dir : Direction.values()) {
                BlockPos neighbor = current.relative(dir);
                if (!visited.add(neighbor) || !level.isLoaded(neighbor)) continue;

                if (level.getBlockState(neighbor).is(ModBlocks.GEARBOX.get())) {
                    if (++gearboxes <= MAX_GEARBOXES) queue.add(neighbor);
                    continue;
                }

                ChargingStationBlockEntity charger = chargerAt(level, neighbor);
                if (charger != null) {
                    chargers.add(charger.getBlockPos().immutable());
                }
            }
        }
        return new ArrayList<>(chargers);
    }

    /** Se este bloco pertence a uma Estação de Carregamento montada (controlador, casca ou porto), devolve o controlador. */
    private static ChargingStationBlockEntity chargerAt(Level level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof ChargingStationBlockEntity charger && charger.isFormed()) return charger;
        StationControllerBlockEntity controller = null;
        if (be instanceof StructurePartBlockEntity part) controller = part.getController();
        else if (be instanceof GolemPortBlockEntity port) controller = port.getController();
        return controller instanceof ChargingStationBlockEntity charger && charger.isFormed() ? charger : null;
    }
}
