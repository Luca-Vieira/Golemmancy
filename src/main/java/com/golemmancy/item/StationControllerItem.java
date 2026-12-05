package com.golemmancy.item;

import java.util.List;

import javax.annotation.Nullable;

import com.golemmancy.structure.ControllerPlacement;
import com.golemmancy.structure.MultiblockDefinition;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;

/**
 * Item dos controladores de estrutura. Ao colocar, o controlador sobe o necessário para a base da
 * estrutura ficar no nível do chão (ver {@link ControllerPlacement}).
 */
public class StationControllerItem extends BlockItem {
    public StationControllerItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Nullable
    @Override
    public BlockPlaceContext updatePlacementContext(BlockPlaceContext context) {
        List<MultiblockDefinition.Entry> shape = ControllerPlacement.shapeFor(context.getLevel(), getBlock());
        if (shape == null) return context;
        BlockPos clicked = context.getClickedPos();
        BlockPos pos = ControllerPlacement.controllerPos(context.getLevel(), clicked, shape);
        if (pos.equals(clicked)) return context;
        if (!context.getLevel().getBlockState(pos).canBeReplaced()) return null;
        return BlockPlaceContext.at(context, pos, Direction.UP);
    }
}
