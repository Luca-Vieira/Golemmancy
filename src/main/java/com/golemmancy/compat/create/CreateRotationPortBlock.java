package com.golemmancy.compat.create;

import com.golemmancy.registry.ModBlockEntities;
import com.golemmancy.structure.StationControllerBlock;
import com.golemmancy.structure.StationControllerBlockEntity;
import com.golemmancy.structure.StructurePartBlock;
import com.golemmancy.structure.energy.RotationNetwork;
import com.golemmancy.structure.energy.RotationPortLink;
import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Porto de Rotação com o Create instalado: igual ao comum (pertence a uma estrutura, some quando ela tem
 * modelo montado, abre a tela dela) e, além disso, é uma peça cinética do Create com eixo em todas as faces.
 */
public class CreateRotationPortBlock extends KineticBlock implements IBE<CreateRotationPortBlockEntity> {
    public CreateRotationPortBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(StructurePartBlock.HIDDEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(StructurePartBlock.HIDDEN);
    }

    @Override
    public boolean hasShaftTowards(LevelReader level, BlockPos pos, BlockState state, Direction face) {
        return true;
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return Direction.Axis.Y;
    }

    @Override
    public Class<CreateRotationPortBlockEntity> getBlockEntityClass() {
        return CreateRotationPortBlockEntity.class;
    }

    @SuppressWarnings("unchecked")
    @Override
    public BlockEntityType<? extends CreateRotationPortBlockEntity> getBlockEntityType() {
        return (BlockEntityType<? extends CreateRotationPortBlockEntity>) (BlockEntityType<?>) ModBlockEntities.ROTATION_PORT.get();
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(StructurePartBlock.HIDDEN) ? Shapes.empty() : super.getOcclusionShape(state, level, pos);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return state.getValue(StructurePartBlock.HIDDEN) ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        BlockPos controller = level.getBlockEntity(pos) instanceof RotationPortLink port ? port.getControllerPos() : null;
        return StationControllerBlock.openFromMember(level, controller, player);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide) {
            if (level.getBlockEntity(pos) instanceof RotationPortLink port && port.getControllerPos() != null
                    && level.getBlockEntity(port.getControllerPos()) instanceof StationControllerBlockEntity controller) {
                controller.onMemberRemoved(pos);
            }
            RotationNetwork.markTopologyDirty();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
