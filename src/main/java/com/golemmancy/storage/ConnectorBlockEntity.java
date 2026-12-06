package com.golemmancy.storage;

import javax.annotation.Nullable;

import com.golemmancy.registry.ModBlockEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Conector: guarda a qual interface ele pertence, e o filtro e a prioridade do inventário ligado. */
public class ConnectorBlockEntity extends BlockEntity implements MenuProvider {
    @Nullable private BlockPos interfacePos;
    private final StorageFilter filter = new StorageFilter();

    public ConnectorBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.CONNECTOR.get(), pos, state);
    }

    @Nullable
    public BlockPos getInterfacePos() {
        return interfacePos;
    }

    @Nullable
    public StorageInterfaceBlockEntity getInterface() {
        if (interfacePos == null || level == null || !level.isLoaded(interfacePos)) return null;
        return level.getBlockEntity(interfacePos) instanceof StorageInterfaceBlockEntity network ? network : null;
    }

    /** Liga (ou desliga, com nulo) e mostra no bloco. Não avisa a interface: quem chama cuida disso. */
    public void setInterfacePos(@Nullable BlockPos pos) {
        this.interfacePos = pos == null ? null : pos.immutable();
        setChanged();
        if (level != null && !level.isClientSide) {
            BlockState state = getBlockState();
            boolean linked = pos != null;
            if (state.hasProperty(ConnectorBlock.LINKED) && state.getValue(ConnectorBlock.LINKED) != linked) {
                level.setBlock(worldPosition, state.setValue(ConnectorBlock.LINKED, linked), Block.UPDATE_CLIENTS);
            }
        }
    }

    /** Procura a interface mais perto e entra na rede dela. Devolve a interface (ou nulo). */
    @Nullable
    public StorageInterfaceBlockEntity linkToNearest(@Nullable BlockPos except) {
        if (level == null || level.isClientSide) return null;
        StorageInterfaceBlockEntity network = StorageNetworks.nearestInterface(level, worldPosition, except);
        StorageInterfaceBlockEntity old = getInterface();
        if (old != null && old != network) old.removeConnector(worldPosition);
        if (network != null) network.addConnector(worldPosition);
        setInterfacePos(network == null ? null : network.getBlockPos());
        return network;
    }

    public StorageFilter getFilter() {
        return filter;
    }

    /** Depois de mexer no filtro (só salva; a interface lê o filtro na hora de guardar). */
    public void onFilterChanged() {
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (interfacePos != null) tag.putLong("Interface", interfacePos.asLong());
        if (!filter.isDefault()) tag.put("Filter", filter.save(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        interfacePos = tag.contains("Interface") ? BlockPos.of(tag.getLong("Interface")) : null;
        if (tag.contains("Filter")) filter.load(tag.getCompound("Filter"), registries);
        else filter.load(new CompoundTag(), registries);
    }

    // ---------------------------------------------------------------- tela

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.golemmancy.connector");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new ConnectorMenu(containerId, inventory, this);
    }
}
