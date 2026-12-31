package com.golemmancy.dev;

import com.golemmancy.registry.ModMenus;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Editor de receitas da interface de desenvolvedor: grade 3×3 + resultado.
 *
 * <p>Os espaços são "fantasmas": clicar com um item copia o item (a grade guarda 1, o resultado guarda a pilha
 * inteira) e clicar com a mão vazia limpa. Nada sai do inventário do jogador, e fechar a tela não devolve nada.
 */
public class DevRecipeMenu extends AbstractContainerMenu {
    public static final int GRID_X = 30;
    public static final int GRID_Y = 44;
    public static final int RESULT_X = 124;
    public static final int RESULT_Y = 62;
    public static final int INV_Y = 120;

    public final Container grid = new SimpleContainer(10);

    public DevRecipeMenu(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(id, inventory);
    }

    public DevRecipeMenu(int id, Inventory inventory) {
        super(ModMenus.DEV_RECIPE.get(), id);
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 3; c++) addSlot(new GhostSlot(grid, r * 3 + c, GRID_X + c * 18, GRID_Y + r * 18));
        }
        addSlot(new GhostSlot(grid, 9, RESULT_X, RESULT_Y));
        for (int r = 0; r < 3; r++) {
            for (int c = 0; c < 9; c++) addSlot(new Slot(inventory, 9 + r * 9 + c, 8 + c * 18, INV_Y + r * 18));
        }
        for (int c = 0; c < 9; c++) addSlot(new Slot(inventory, c, 8 + c * 18, INV_Y + 58));
    }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (slotId >= 0 && slotId < 10) {
            ItemStack carried = getCarried();
            if (clickType == ClickType.PICKUP || clickType == ClickType.QUICK_MOVE) {
                if (carried.isEmpty()) {
                    grid.setItem(slotId, ItemStack.EMPTY);
                } else if (slotId == 9) {
                    // Resultado: clique esquerdo copia a pilha; direito soma 1 se for o mesmo item.
                    ItemStack now = grid.getItem(9);
                    if (button == 1 && ItemStack.isSameItemSameComponents(now, carried)) {
                        now.setCount(Math.min(now.getMaxStackSize(), now.getCount() + 1));
                        grid.setItem(9, now);
                    } else {
                        grid.setItem(9, carried.copy());
                    }
                } else {
                    grid.setItem(slotId, carried.copyWithCount(1));
                }
                broadcastChanges();
            }
            return;
        }
        super.clicked(slotId, button, clickType, player);
    }

    /** Shift + clique no inventário: copia o item para o primeiro espaço vazio da grade. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 10) return ItemStack.EMPTY;
        ItemStack stack = slots.get(index).getItem();
        if (stack.isEmpty()) return ItemStack.EMPTY;
        for (int i = 0; i < 9; i++) {
            if (grid.getItem(i).isEmpty()) {
                grid.setItem(i, stack.copyWithCount(1));
                break;
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    private static final class GhostSlot extends Slot {
        GhostSlot(Container container, int index, int x, int y) {
            super(container, index, x, y);
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }
    }
}
