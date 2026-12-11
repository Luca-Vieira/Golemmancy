package com.golemmancy.structure.energy;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;

import com.golemmancy.registry.ModBlocks;
import com.golemmancy.structure.StationControllerBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Rede de rotação: liga os <b>Portos de Rotação</b> de um Gerador de Energia aos <b>Portos de
 * Rotação</b> das Estações de Carregamento, por contato direto entre portos ou por linhas de
 * Caixas de Engrenagens.
 *
 * <p>A casca e o controlador não transmitem rotação: a Caixa de Engrenagens precisa tocar o Porto
 * de Rotação de cada estrutura.
 *
 * <p><b>Desempenho:</b> a busca só roda quando uma engrenagem, gerador, carregador ou porto muda
 * no mundo (versão global {@link #topologyVersion()}). Em regime normal, o gerador só lê a lista em cache.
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
     * Descobre todas as Estações de Carregamento montadas ligadas aos Portos de Rotação deste
     * gerador (diretamente porto com porto, ou por Caixas de Engrenagens).
     */
    public static List<BlockPos> findConnectedChargers(Level level, PowerGeneratorBlockEntity generator) {
        List<BlockPos> sources = generator.getRotationPorts();
        if (sources.isEmpty()) return List.of();

        Set<BlockPos> visited = new HashSet<>();
        Queue<BlockPos> queue = new ArrayDeque<>();
        Set<BlockPos> chargers = new HashSet<>();

        // Só sai rotação dos Portos de Rotação do gerador.
        for (BlockPos port : sources) {
            if (visited.add(port)) queue.add(port);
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

                ChargingStationBlockEntity charger = chargerAtRotationPort(level, neighbor);
                if (charger != null) {
                    chargers.add(charger.getBlockPos().immutable());
                }
            }
        }
        return new ArrayList<>(chargers);
    }

    /** Só aceita entrada de rotação num Porto de Rotação pertencente a uma Estação de Carregamento montada. */
    private static ChargingStationBlockEntity chargerAtRotationPort(Level level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof RotationPortBlockEntity port)) return null;
        StationControllerBlockEntity controller = port.getController();
        return controller instanceof ChargingStationBlockEntity charger && charger.isFormed() ? charger : null;
    }
}
