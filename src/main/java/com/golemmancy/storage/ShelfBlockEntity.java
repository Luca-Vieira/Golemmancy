package com.golemmancy.storage;

import javax.annotation.Nullable;

import com.golemmancy.registry.ModBlockEntities;
import com.golemmancy.structure.StationControllerBlockEntity;
import com.golemmancy.structure.StationStatus;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Prateleiras: o armazenamento do jogador. Uma estrutura de tamanho fixo com muito espaço, aberta
 * por uma tela com barra de busca (D62). Para guardar mais, coloque várias e ligue ao sistema com conectores.
 *
 * <p>Não precisa de operador. Os golems enxergam o inventário pelo porto (e pelo próprio controlador);
 * funis e canos não (só quem pergunta "sem lado", como nas outras estruturas).
 */
public class ShelfBlockEntity extends StationControllerBlockEntity implements MenuProvider {
    /** Quantos montes cabem (216 = quatro baús grandes). */
    public static final int SLOTS = 216;

    private final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    public ShelfBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SHELF.get(), pos, state);
    }

    @Override
    public boolean needsOperator() {
        return false;
    }

    @Override
    protected StationStatus work() {
        return StationStatus.WORKING;
    }

    @Override
    public IItemHandler getPortItemHandler() {
        return items;
    }

    /** O inventário, só com a estrutura montada (desmontada, os itens ficam guardados no controlador). */
    @Nullable
    public IItemHandler getStorage() {
        return isFormed() ? items : null;
    }

    public ItemStackHandler getItems() {
        return items;
    }

    @Override
    public void dropContents() {
        if (level == null) return;
        for (int i = 0; i < SLOTS; i++) {
            ItemStack stack = items.getStackInSlot(i);
            if (stack.isEmpty()) continue;
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack);
            items.setStackInSlot(i, ItemStack.EMPTY);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Items", items.serializeNBT(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Items")) items.deserializeNBT(registries, tag.getCompound("Items"));
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new ShelfMenu(containerId, inventory, this);
    }
}
