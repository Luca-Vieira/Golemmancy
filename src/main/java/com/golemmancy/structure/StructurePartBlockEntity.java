package com.golemmancy.structure;

import javax.annotation.Nullable;

import com.golemmancy.registry.ModBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;

/**
 * Lembra qual bloco estava aqui antes da estrutura ser montada (para desenhar igual e devolver ao desmontar)
 * e qual é o controlador da estrutura.
 */
public class StructurePartBlockEntity extends BlockEntity {
    /** Passa o bloco original para o modelo que o imita (só no cliente). */
    public static final ModelProperty<BlockState> ORIGINAL = new ModelProperty<>();

    private BlockState original = Blocks.AIR.defaultBlockState();
    @Nullable private BlockPos controllerPos;

    public StructurePartBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STRUCTURE_PART.get(), pos, state);
    }

    public void setup(BlockState original, BlockPos controllerPos) {
        this.original = original;
        this.controllerPos = controllerPos.immutable();
        setChanged();
    }

    public BlockState getOriginal() {
        return original;
    }

    @Nullable
    public BlockPos getControllerPos() {
        return controllerPos;
    }

    /** O controlador da estrutura (nulo se não estiver carregado). */
    @Nullable
    public StationControllerBlockEntity getController() {
        if (controllerPos == null || level == null || !level.isLoaded(controllerPos)) return null;
        return level.getBlockEntity(controllerPos) instanceof StationControllerBlockEntity controller ? controller : null;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Original", NbtUtils.writeBlockState(original));
        if (controllerPos != null) tag.putLong("Controller", controllerPos.asLong());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        original = NbtUtils.readBlockState(registries.lookupOrThrow(Registries.BLOCK), tag.getCompound("Original"));
        controllerPos = tag.contains("Controller") ? BlockPos.of(tag.getLong("Controller")) : null;
        if (level != null && level.isClientSide) {
            // O bloco original chegou do servidor: redesenha com a aparência dele.
            requestModelDataUpdate();
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 8);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public ModelData getModelData() {
        return ModelData.builder().with(ORIGINAL, original).build();
    }
}
