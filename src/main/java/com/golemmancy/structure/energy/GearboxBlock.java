package com.golemmancy.structure.energy;

import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.util.RandomSource;
import net.minecraft.server.level.ServerLevel;
import java.util.WeakHashMap;
import java.util.Map;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Caixa de Engrenagens: transmite rotação em qualquer direção entre Geradores de Energia e
 * Estações de Carregamento. A engrenagem da janela gira (estado {@link #SPINNING}) enquanto passa rotação.
 *
 * <p><b>Desempenho:</b> bloco comum, sem BlockEntity e sem tick. Só avisa a {@link RotationNetwork}
 * quando é colocada ou quebrada. O Gerador que está mandando rotação chama {@link #keepSpinning} a cada
 * segundo; a caixa para sozinha (um tick agendado) quando ninguém mais chama. O estado só muda nas
 * transições, então centenas de caixas girando não custam nada a cada tick.
 */
public class GearboxBlock extends Block {
    public static final BooleanProperty SPINNING = BooleanProperty.create("spinning");
    /** Quantos ticks a caixa continua girando depois do último aviso de um Gerador. */
    public static final int SPIN_HOLD_TICKS = 50;

    /** Último aviso de rotação por caixa (por mundo). Sai do mapa quando a caixa para ou é quebrada. */
    private static final Map<Level, Long2LongOpenHashMap> LAST_SPIN = new WeakHashMap<>();

    public GearboxBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(SPINNING, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SPINNING);
    }

    /** Chamado pelo Gerador enquanto manda rotação por esta caixa. */
    public static void keepSpinning(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof GearboxBlock)) return;
        LAST_SPIN.computeIfAbsent(level, l -> new Long2LongOpenHashMap()).put(pos.asLong(), level.getGameTime());
        if (!state.getValue(SPINNING)) {
            level.setBlock(pos, state.setValue(SPINNING, true), Block.UPDATE_CLIENTS);
            level.scheduleTick(pos, state.getBlock(), SPIN_HOLD_TICKS);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(SPINNING)) return;
        Long2LongOpenHashMap map = LAST_SPIN.get(level);
        long last = map == null ? Long.MIN_VALUE / 2 : map.getOrDefault(pos.asLong(), Long.MIN_VALUE / 2);
        long idle = level.getGameTime() - last;
        if (idle >= SPIN_HOLD_TICKS) {
            if (map != null) map.remove(pos.asLong());
            level.setBlock(pos, state.setValue(SPINNING, false), Block.UPDATE_CLIENTS);
        } else {
            level.scheduleTick(pos, this, (int) (SPIN_HOLD_TICKS - idle));
        }
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!level.isClientSide && !oldState.is(state.getBlock())) {
            RotationNetwork.markTopologyDirty();
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!level.isClientSide && !state.is(newState.getBlock())) {
            RotationNetwork.markTopologyDirty();
            Long2LongOpenHashMap map = LAST_SPIN.get(level);
            if (map != null) map.remove(pos.asLong());
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
