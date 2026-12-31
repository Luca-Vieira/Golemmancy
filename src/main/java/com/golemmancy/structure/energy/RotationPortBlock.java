package com.golemmancy.structure.energy;

import com.golemmancy.structure.StationControllerBlock;
import com.golemmancy.structure.StationControllerBlockEntity;
import com.golemmancy.structure.StructurePartBlock;
import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Porto de Rotação: a entrada/saída de rotação do Gerador de Energia e das Estações de Carregamento.
 * Caixas de Engrenagens (e futuramente eixos do Create) conectam exclusivamente neste porto.
 */
public class RotationPortBlock extends BaseEntityBlock {
    public static final MapCodec<RotationPortBlock> CODEC = simpleCodec(RotationPortBlock::new);

    public RotationPortBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(StructurePartBlock.HIDDEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(StructurePartBlock.HIDDEN);
    }

    /** Escondido = a estrutura tem modelo montado e o desenha; o bloco some, mas continua clicável. */
    @Override
    protected VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(StructurePartBlock.HIDDEN) ? Shapes.empty() : super.getOcclusionShape(state, level, pos);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RotationPortBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return state.getValue(StructurePartBlock.HIDDEN) ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        BlockPos controller = level.getBlockEntity(pos) instanceof RotationPortBlockEntity port ? port.getControllerPos() : null;
        return StationControllerBlock.openFromMember(level, controller, player);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide) {
            if (level.getBlockEntity(pos) instanceof RotationPortBlockEntity port && port.getControllerPos() != null
                    && level.getBlockEntity(port.getControllerPos()) instanceof StationControllerBlockEntity controller) {
                controller.onMemberRemoved(pos);
            }
            RotationNetwork.markTopologyDirty();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
