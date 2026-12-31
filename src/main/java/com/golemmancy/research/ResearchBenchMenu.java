package com.golemmancy.research;

import javax.annotation.Nullable;

import com.golemmancy.registry.ModMenus;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

/**
 * Menu da Bancada de Pesquisa: grafo de projetos com fila, amostras entregues pelos golems e o minigame.
 * Não tem espaços de itens: só golems entregam amostras e suco.
 */
public class ResearchBenchMenu extends AbstractContainerMenu {
    /** Clique num nó do grafo: põe ou tira da fila (id = base + índice do projeto). */
    public static final int BUTTON_QUEUE_BASE = 100;
    /** Cliques nas casas do minigame (16 botões). */
    public static final int BUTTON_PUZZLE_BASE = 50;

    @Nullable private final ResearchBenchBlockEntity bench;
    private final ContainerData data;
    private final BlockPos pos;

    public ResearchBenchMenu(int containerId, Inventory inventory, ResearchBenchBlockEntity bench) {
        this(containerId, bench, bench.getData(), bench.getBlockPos());
    }

    public ResearchBenchMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, inventory, buf.readBlockPos());
    }

    private ResearchBenchMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId,
                inventory.player.level().getBlockEntity(pos) instanceof ResearchBenchBlockEntity b ? b : null,
                new SimpleContainerData(ResearchBenchBlockEntity.DATA_COUNT), pos);
    }

    private ResearchBenchMenu(int containerId, @Nullable ResearchBenchBlockEntity bench, ContainerData data, BlockPos pos) {
        super(ModMenus.RESEARCH_BENCH.get(), containerId);
        this.bench = bench;
        this.data = data;
        this.pos = pos;
        addDataSlots(data);
    }

    public int getData(int index) {
        return data.get(index);
    }

    public BlockPos getPos() {
        return pos;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (bench == null) return false;
        if (id >= BUTTON_PUZZLE_BASE && id < BUTTON_PUZZLE_BASE + CircuitPuzzle.CELLS) {
            return bench.rotatePuzzleTile(player, id - BUTTON_PUZZLE_BASE);
        }
        if (id >= BUTTON_QUEUE_BASE) {
            return bench.toggleQueue(id - BUTTON_QUEUE_BASE);
        }
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        return bench != null && !bench.isRemoved() && bench.isFormed()
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < 144.0;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
