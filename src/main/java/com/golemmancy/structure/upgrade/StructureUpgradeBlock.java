package com.golemmancy.structure.upgrade;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.golemmancy.registry.ModBlocks;
import com.golemmancy.structure.StationControllerBlockEntity;
import com.golemmancy.structure.StructurePartBlockEntity;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Upgrade de estrutura em bloco único (Combustão, Energia ou Líquidos — D103).
 *
 * <p>Encosta diretamente num <b>Porto de Upgrade</b> de uma estrutura montada (ou entre duas
 * estruturas, atuando com metade da eficiência em cada — §9.1). Clicar com a mão vazia informa
 * na barra de ação em qual(is) estrutura(s) está acoplado.
 */
public class StructureUpgradeBlock extends HorizontalDirectionalBlock {
    public enum Kind {
        COMBUSTION("combustion"),
        ENERGY("energy"),
        FLUID("fluid");

        private final String id;

        Kind(String id) {
            this.id = id;
        }

        public String id() {
            return id;
        }

        public static Kind byId(String id) {
            for (Kind k : values()) {
                if (k.id.equals(id)) return k;
            }
            return COMBUSTION;
        }
    }

    public static final MapCodec<StructureUpgradeBlock> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    propertiesCodec(),
                    Codec.STRING.xmap(Kind::byId, Kind::id).fieldOf("kind").forGetter(StructureUpgradeBlock::getKind)
            ).apply(instance, StructureUpgradeBlock::new));

    private final Kind kind;

    public StructureUpgradeBlock(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public Kind getKind() {
        return kind;
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            List<StationControllerBlockEntity> attached = findAttachedStations(level, pos);
            if (attached.isEmpty()) {
                player.displayClientMessage(Component.translatable("golemmancy.message.upgrade_detached"), true);
            } else if (attached.size() == 1) {
                player.displayClientMessage(Component.translatable("golemmancy.message.upgrade_attached_one",
                        attached.getFirst().getBlockState().getBlock().getName()), true);
            } else {
                player.displayClientMessage(Component.translatable("golemmancy.message.upgrade_attached_shared",
                        attached.size()), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("block.golemmancy." + kind.id() + "_upgrade.desc")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("golemmancy.tooltip.upgrade_port_attach")
                .withStyle(ChatFormatting.DARK_AQUA));
    }

    /** Encontra todas as estruturas montadas tocadas por este bloco através de um Porto de Upgrade. */
    public static List<StationControllerBlockEntity> findAttachedStations(Level level, BlockPos pos) {
        Set<StationControllerBlockEntity> found = new LinkedHashSet<>();
        collectNeighbors(level, pos, null, found);
        return new ArrayList<>(found);
    }

    /** Encontra todas as estruturas montadas tocadas por um upgrade multibloco (Manivela / Nether) via Porto de Upgrade. */
    public static List<StationControllerBlockEntity> findAttachedStationsForMultiblock(
            Level level, StationControllerBlockEntity upgradeController) {
        Set<StationControllerBlockEntity> found = new LinkedHashSet<>();
        collectNeighbors(level, upgradeController.getBlockPos(), upgradeController, found);
        for (BlockPos member : upgradeController.getMembers()) {
            collectNeighbors(level, member, upgradeController, found);
        }
        return new ArrayList<>(found);
    }

    private static void collectNeighbors(Level level, BlockPos pos, StationControllerBlockEntity ignore,
                                         Set<StationControllerBlockEntity> out) {
        for (Direction dir : Direction.values()) {
            BlockPos neighbor = pos.relative(dir);
            if (!level.isLoaded(neighbor)) continue;
            if (level.getBlockEntity(neighbor) instanceof StructurePartBlockEntity part
                    && part.getOriginal().is(ModBlocks.UPGRADE_PORT.get())) {
                StationControllerBlockEntity controller = part.getController();
                if (controller != null && controller != ignore && controller.isFormed()) {
                    out.add(controller);
                }
            }
        }
    }
}
