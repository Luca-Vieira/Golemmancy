package com.golemmancy.storage;

import java.util.EnumMap;
import java.util.Map;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Conector: o inventário em que ele está grudado entra no sistema de armazenamento (D59).
 * É <b>direcional</b>: gruda no bloco em que o jogador clicou (como uma tocha) e só enxerga esse bloco.
 * Nas Prateleiras, pode grudar em qualquer bloco da estrutura.
 * Ao ser colocado, entra sozinho na rede da interface mais perto (até {@link StorageNetworks#RANGE} blocos).
 * É também onde os golens de lã descem para pegar e deixar itens.
 * Clique com a mão: mostra a rede (e tenta entrar numa, se estiver solto).
 */
public class ConnectorBlock extends BaseEntityBlock {
    public static final MapCodec<ConnectorBlock> CODEC = simpleCodec(ConnectorBlock::new);
    /** Ligado a uma interface (muda o visual). */
    public static final BooleanProperty LINKED = BooleanProperty.create("linked");
    /** Para onde o conector aponta; o inventário fica atrás (no lado oposto). */
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Map.of(
            Direction.UP, Block.box(3, 0, 3, 13, 10, 13),
            Direction.DOWN, Block.box(3, 6, 3, 13, 16, 13),
            Direction.NORTH, Block.box(3, 3, 6, 13, 13, 16),
            Direction.SOUTH, Block.box(3, 3, 0, 13, 13, 10),
            Direction.EAST, Block.box(0, 3, 3, 10, 13, 13),
            Direction.WEST, Block.box(6, 3, 3, 16, 13, 13)));

    public ConnectorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LINKED, false).setValue(FACING, Direction.UP));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LINKED, FACING);
    }

    /** Gruda no bloco clicado. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    /** O bloco em que o conector está grudado (o inventário que ele liga à rede). */
    public static BlockPos attachedPos(BlockState state, BlockPos pos) {
        Direction facing = state.hasProperty(FACING) ? state.getValue(FACING) : Direction.UP;
        return pos.relative(facing.getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ConnectorBlockEntity(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (level.isClientSide || !(level.getBlockEntity(pos) instanceof ConnectorBlockEntity connector)) return;
        StorageInterfaceBlockEntity network = connector.linkToNearest(null);
        if (placer instanceof Player player) player.displayClientMessage(describe(network), true);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof ConnectorBlockEntity connector)) return InteractionResult.PASS;
        if (connector.getInterface() == null) connector.linkToNearest(null);
        // A tela mostra a rede, o filtro e a prioridade.
        player.openMenu(connector, buf -> ConnectorMenu.writeOpenData(buf, connector));
        return InteractionResult.CONSUME;
    }

    private static Component describe(@Nullable StorageInterfaceBlockEntity network) {
        return network == null
                ? Component.translatable("golemmancy.message.connector_unlinked", StorageNetworks.RANGE)
                : Component.translatable("golemmancy.message.connector_linked", network.getBlockPos().toShortString());
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide
                && level.getBlockEntity(pos) instanceof ConnectorBlockEntity connector) {
            StorageInterfaceBlockEntity network = connector.getInterface();
            if (network != null) network.removeConnector(pos);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
