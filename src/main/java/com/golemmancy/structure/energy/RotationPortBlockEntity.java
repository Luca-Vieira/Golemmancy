package com.golemmancy.structure.energy;

import javax.annotation.Nullable;

import com.golemmancy.registry.ModBlockEntities;
import com.golemmancy.structure.StationControllerBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Liga um Porto de Rotação ao controlador da sua estrutura montada (Gerador ou Carregador). */
public class RotationPortBlockEntity extends BlockEntity implements RotationPortLink {
    @Nullable private BlockPos controllerPos;

    public RotationPortBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ROTATION_PORT.get(), pos, state);
    }

    @Override
    public void link(@Nullable BlockPos controllerPos) {
        this.controllerPos = controllerPos == null ? null : controllerPos.immutable();
        setChanged();
        RotationNetwork.markTopologyDirty();
    }

    /**
     * Um porto que carrega (chunk que entra no mundo depois do gerador) ou sai do mundo muda quem está ligado
     * a quem: avisa a rede para o gerador refazer a busca. Sem isso, um carregador numa chunk que carregou
     * depois do gerador ficaria sem rotação até alguém mexer numa engrenagem.
     */
    @Override
    public void onLoad() {
        super.onLoad();
        if (level != null && !level.isClientSide) RotationNetwork.markTopologyDirty();
    }

    @Override
    public void onChunkUnloaded() {
        super.onChunkUnloaded();
        if (level != null && !level.isClientSide) RotationNetwork.markTopologyDirty();
    }

    @Nullable
    @Override
    public BlockPos getControllerPos() {
        return controllerPos;
    }

    @Nullable
    @Override
    public StationControllerBlockEntity getController() {
        if (controllerPos == null || level == null || !level.isLoaded(controllerPos)) return null;
        return level.getBlockEntity(controllerPos) instanceof StationControllerBlockEntity controller && controller.isFormed()
                ? controller : null;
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
