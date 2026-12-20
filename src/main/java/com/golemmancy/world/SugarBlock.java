package com.golemmancy.world;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/**
 * Bloco de Açúcar (§5.1): bloco central da Farm de Borboletas.
 * Suporta 24 capturas de borboleta (8 estágios × 3 capturas) antes de sumir para outro golem repor.
 */
public class SugarBlock extends Block {
    public static final int MAX_CHARGES = 8;
    public static final IntegerProperty CHARGES = IntegerProperty.create("charges", 1, MAX_CHARGES);

    public SugarBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(CHARGES, MAX_CHARGES));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CHARGES);
    }

    /** Consome 1 carga (a cada 3 borboletas); remove o bloco quando a última carga acaba. */
    public static void consumeCharge(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof SugarBlock)) return;
        int current = state.getValue(CHARGES);
        if (current <= 1) {
            level.removeBlock(pos, false);
        } else {
            level.setBlockAndUpdate(pos, state.setValue(CHARGES, current - 1));
        }
    }
}
