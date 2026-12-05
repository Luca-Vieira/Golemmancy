package com.golemmancy.structure;

import java.util.List;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Um bloco da "casca" de uma estrutura montada. Ele se passa pelo bloco que estava ali antes:
 * mesma aparência, mesmo som, mesma demora para quebrar e o mesmo item ao quebrar.
 *
 * <p>Quando a estrutura tem um modelo montado próprio, a peça fica invisível ({@link #HIDDEN}) e o
 * controlador desenha o modelo da máquina inteira.
 *
 * <p>Quebrar qualquer peça desmonta a estrutura: as outras peças voltam a ser os blocos originais.
 */
public class StructurePartBlock extends BaseEntityBlock {
    /** Clique em qualquer peça da casca: abre a tela da estrutura. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        BlockPos controller = level.getBlockEntity(pos) instanceof StructurePartBlockEntity part ? part.getControllerPos() : null;
        return StationControllerBlock.openFromMember(level, controller, player);
    }

    public static final MapCodec<StructurePartBlock> CODEC = simpleCodec(StructurePartBlock::new);
    public static final BooleanProperty HIDDEN = BooleanProperty.create("hidden");

    public StructurePartBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(HIDDEN, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HIDDEN);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StructurePartBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    /** Invisível: não esconde as faces dos blocos vizinhos (senão ficariam buracos). */
    @Override
    protected VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(HIDDEN) ? Shapes.empty() : Shapes.block();
    }

    @Nullable
    private static BlockState originalAt(BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof StructurePartBlockEntity part ? part.getOriginal() : null;
    }

    @Override
    protected float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        BlockState original = originalAt(level, pos);
        return original != null && !original.isAir() ? original.getDestroyProgress(player, level, pos)
                : super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    public SoundType getSoundType(BlockState state, LevelReader level, BlockPos pos, @Nullable Entity entity) {
        BlockState original = originalAt(level, pos);
        return original != null && !original.isAir() ? original.getSoundType(level, pos, entity)
                : super.getSoundType(state, level, pos, entity);
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        BlockState original = originalAt(level, pos);
        return original != null ? original.getCloneItemStack(target, level, pos, player) : ItemStack.EMPTY;
    }

    /** Quebrou: solta o que o bloco original soltaria. */
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        BlockEntity blockEntity = params.getOptionalParameter(LootContextParams.BLOCK_ENTITY);
        if (blockEntity instanceof StructurePartBlockEntity part && !part.getOriginal().isAir()) {
            return part.getOriginal().getDrops(params);
        }
        return List.of();
    }

    /** Saiu do lugar (quebrado, explodido...): avisa o controlador para desmontar a estrutura. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && !level.isClientSide
                && level.getBlockEntity(pos) instanceof StructurePartBlockEntity part && part.getControllerPos() != null
                && level.getBlockEntity(part.getControllerPos()) instanceof StationControllerBlockEntity controller) {
            controller.onMemberRemoved(pos);
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
