package com.golemmancy.structure;

import javax.annotation.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Bloco controlador de uma estrutura. Clique com a mão:
 * <ul>
 *   <li>desmontada: tenta montar (e avisa qual bloco falta);</li>
 *   <li>montada: abre a tela da estrutura.</li>
 * </ul>
 * Também tenta montar sozinho logo que é colocado.
 */
public abstract class StationControllerBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** A estrutura está montada (troca o modelo do controlador). */
    public static final BooleanProperty FORMED = BooleanProperty.create("formed");
    /** A estrutura está trabalhando (ex.: fogo aceso). */
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    /** Montada com modelo próprio: o controlador some e o modelo montado aparece no lugar. */
    public static final BooleanProperty HIDDEN = StructurePartBlock.HIDDEN;

    protected StationControllerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH).setValue(FORMED, false).setValue(LIT, false)
                .setValue(HIDDEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, FORMED, LIT, HIDDEN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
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

    /** Escondido, deixa a luz passar (senão o modelo montado, que é iluminado a partir daqui, fica escuro). */
    @Override
    protected VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(HIDDEN) ? Shapes.empty() : super.getOcclusionShape(state, level, pos);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof StationControllerBlockEntity station) {
            // Se a estrutura já estiver construída em volta, monta na hora (sem mensagem de erro).
            MultiblockDefinition definition = station.getDefinition();
            if (definition != null && definition.findRotation(level, pos, state.getValue(FACING)) != null
                    && placer instanceof Player player) {
                player.displayClientMessage(station.tryForm(), true);
                if (player instanceof ServerPlayer serverPlayer) station.sendProblems(serverPlayer);
            }
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof StationControllerBlockEntity station)) return InteractionResult.PASS;
        if (!station.isFormed()) {
            // Com Shift: constrói o que falta com os blocos do inventário. Depois tenta montar.
            Component built = player.isShiftKeyDown() ? station.autoBuild(player) : null;
            Component result = station.tryForm();
            player.displayClientMessage(station.isFormed() || built == null ? result : built, true);
            if (player instanceof ServerPlayer serverPlayer) station.sendProblems(serverPlayer);
        } else if (station instanceof MenuProvider provider) {
            player.openMenu(provider, pos);
        }
        return InteractionResult.CONSUME;
    }

    /**
     * Abre a tela da estrutura a partir de qualquer bloco dela (casca, portos...).
     * Devolve PASS se a estrutura não estiver montada (o bloco se comporta como um bloco comum).
     */
    public static InteractionResult openFromMember(Level level, @Nullable BlockPos controllerPos, Player player) {
        if (controllerPos == null) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (level.getBlockEntity(controllerPos) instanceof StationControllerBlockEntity station && station.isFormed()
                && station instanceof MenuProvider provider) {
            player.openMenu(provider, controllerPos);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide
                && level.getBlockEntity(pos) instanceof StationControllerBlockEntity station) {
            station.unform(null);
            station.dropContents();
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide) return null;
        return (lvl, pos, st, be) -> {
            if (be instanceof StationControllerBlockEntity station) StationControllerBlockEntity.serverTick(lvl, pos, st, station);
        };
    }
}
