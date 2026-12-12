package com.golemmancy.structure;

import javax.annotation.Nullable;

import com.golemmancy.registry.ModBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Porto de golem: o ponto de entrada e saída de uma estrutura. Os golems tratam o porto como um baú:
 * entregam nele o que a estrutura consome e retiram dele o que ela produziu.
 * Fora de uma estrutura montada, o porto não guarda nada.
 */
public class GolemPortBlockEntity extends BlockEntity {
    @Nullable private BlockPos controllerPos;

    public GolemPortBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GOLEM_PORT.get(), pos, state);
    }

    public void link(@Nullable BlockPos controllerPos) {
        this.controllerPos = controllerPos == null ? null : controllerPos.immutable();
        setChanged();
        if (level != null) level.invalidateCapabilities(worldPosition);
    }

    @Nullable
    public BlockPos getControllerPos() {
        return controllerPos;
    }

    @Nullable
    public StationControllerBlockEntity getController() {
        if (controllerPos == null || level == null || !level.isLoaded(controllerPos)) return null;
        return level.getBlockEntity(controllerPos) instanceof StationControllerBlockEntity controller && controller.isFormed()
                ? controller : null;
    }

    /** O inventário que os golems enxergam neste porto (nulo se a estrutura não estiver montada). */
    @Nullable
    public IItemHandler getItemHandler() {
        StationControllerBlockEntity controller = getController();
        return controller == null ? null : controller.getPortItemHandler();
    }

    /** O tanque de líquidos que os golems enxergam neste porto (nulo se a estrutura não usa líquidos). */
    @Nullable
    public IFluidHandler getFluidHandler() {
        StationControllerBlockEntity controller = getController();
        return controller == null ? null : controller.getPortFluidHandler();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (controllerPos != null) tag.putLong("Controller", controllerPos.asLong());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        controllerPos = tag.contains("Controller") ? BlockPos.of(tag.getLong("Controller")) : null;
    }
}
