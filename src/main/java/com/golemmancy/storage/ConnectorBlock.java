package com.golemmancy.storage;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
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
 * Conector: qualquer inventário encostado num conector entra no sistema de armazenamento (D59).
 * Ao ser colocado, entra sozinho na rede da interface mais perto (até {@link StorageNetworks#RANGE} blocos).
 * É também onde os golens de lã descem para pegar e deixar itens.
 * Clique com a mão: mostra a rede (e tenta entrar numa, se estiver solto).
 */
public class ConnectorBlock extends BaseEntityBlock {
    public static final MapCodec<ConnectorBlock> CODEC = simpleCodec(ConnectorBlock::new);
    /** Ligado a uma interface (muda o visual). */
    public static final BooleanProperty LINKED = BooleanProperty.create("linked");
    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 10, 13);

    public ConnectorBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LINKED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LINKED);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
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
        StorageInterfaceBlockEntity network = connector.getInterface();
        if (network == null) network = connector.linkToNearest(null);
        player.displayClientMessage(describe(network), true);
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
