package com.golemmancy.storage;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Interface de Entrega (§8.6, D96): ponto de acesso remoto ligado à Interface de Armazenamento mais
 * próxima (até 32 blocos). Os golems de lã recolhem itens da Entrada para a rede e trazem itens
 * pedidos para a Saída — acessível por jogadores e por golems terrestres comuns!
 */
public class DeliveryInterfaceBlock extends BaseEntityBlock {
    public static final MapCodec<DeliveryInterfaceBlock> CODEC = simpleCodec(DeliveryInterfaceBlock::new);
    public static final BooleanProperty LINKED = BooleanProperty.create("linked");

    public DeliveryInterfaceBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(LINKED, false));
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

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new DeliveryInterfaceBlockEntity(pos, state);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof DeliveryInterfaceBlockEntity delivery) {
            delivery.linkToNearest(null);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (level.getBlockEntity(pos) instanceof DeliveryInterfaceBlockEntity delivery) {
            if (delivery.getInterface() == null) delivery.linkToNearest(null);
            player.openMenu(delivery, pos);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide
                && level.getBlockEntity(pos) instanceof DeliveryInterfaceBlockEntity delivery) {
            StorageInterfaceBlockEntity network = delivery.getInterface();
            if (network != null) network.removeDeliveryInterface(pos);
            delivery.dropContents();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
