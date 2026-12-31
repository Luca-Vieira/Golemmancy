package com.golemmancy.research;

import com.golemmancy.structure.StationControllerBlock;
import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Bancada de Pesquisa (§11.1): controlador de uma estrutura 2×1 (Bancada + Estante de livros ao lado; a forma
 * fica nos dados, em {@code golemmancy_multiblock/research_bench.json}). Montada, vira uma mesa com livro
 * aberto que vira as páginas enquanto a pesquisa anda. Sem montar, não pesquisa.
 */
public class ResearchBenchBlock extends StationControllerBlock {
    public static final MapCodec<ResearchBenchBlock> CODEC = simpleCodec(ResearchBenchBlock::new);

    public ResearchBenchBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ResearchBenchBlockEntity(pos, state);
    }
}
