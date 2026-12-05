package com.golemmancy.structure.furnace;

import javax.annotation.Nullable;

import com.golemmancy.registry.ModMenus;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;

/**
 * Tela do Fornão: 3 entradas, combustível, 3 saídas, o espaço da <b>receita designada</b>
 * e o botão de <b>crafting livre</b>.
 */
public class GreatFurnaceMenu extends AbstractContainerMenu {
    public static final int BUTTON_FREE_CRAFTING = 0;

    public static final int[][] INPUT_POS = {{20, 17}, {38, 17}, {56, 17}};
    public static final int[] FUEL_POS = {56, 53};
    public static final int[][] OUTPUT_POS = {{116, 35}, {142, 22}, {142, 48}};
    public static final int[] RECIPE_POS = {20, 53};

    /** Índice do espaço da receita na lista de slots. */
    public static final int RECIPE_SLOT = GreatFurnaceBlockEntity.SIZE;
    private static final int PLAYER_START = RECIPE_SLOT + 1;
    private static final int HOTBAR_START = PLAYER_START + 27;
    private static final int END = HOTBAR_START + 9;

    @Nullable private final GreatFurnaceBlockEntity furnace;
    private final ContainerData data;
    private final BlockPos pos;
    private final Level level;

    /** Servidor. */
    public GreatFurnaceMenu(int containerId, Inventory inventory, GreatFurnaceBlockEntity furnace) {
        this(containerId, inventory, furnace, furnace.getItems(), new RecipeView(furnace), furnace.getData(), furnace.getBlockPos());
    }

    /** Cliente: recebe a posição do Fornão. */
    public GreatFurnaceMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, inventory, buf.readBlockPos());
    }

    private GreatFurnaceMenu(int containerId, Inventory inventory, BlockPos pos) {
        this(containerId, inventory,
                inventory.player.level().getBlockEntity(pos) instanceof GreatFurnaceBlockEntity f ? f : null,
                new ItemStackHandler(GreatFurnaceBlockEntity.SIZE), new SimpleContainer(1),
                new SimpleContainerData(GreatFurnaceBlockEntity.DATA_COUNT), pos);
    }

    private GreatFurnaceMenu(int containerId, Inventory inventory, @Nullable GreatFurnaceBlockEntity furnace,
                             IItemHandler items, Container recipe, ContainerData data, BlockPos pos) {
        super(ModMenus.GREAT_FURNACE.get(), containerId);
        this.furnace = furnace;
        this.data = data;
        this.pos = pos;
        this.level = inventory.player.level();

        for (int i = 0; i < GreatFurnaceBlockEntity.INPUT_COUNT; i++) {
            addSlot(new SlotItemHandler(items, GreatFurnaceBlockEntity.INPUT_START + i, INPUT_POS[i][0], INPUT_POS[i][1]) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return acceptsInput(stack);
                }
            });
        }
        addSlot(new SlotItemHandler(items, GreatFurnaceBlockEntity.FUEL_SLOT, FUEL_POS[0], FUEL_POS[1]) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return GreatFurnaceBlockEntity.isFuel(stack);
            }
        });
        for (int i = 0; i < GreatFurnaceBlockEntity.OUTPUT_COUNT; i++) {
            addSlot(new SlotItemHandler(items, GreatFurnaceBlockEntity.OUTPUT_START + i, OUTPUT_POS[i][0], OUTPUT_POS[i][1]) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
        }
        addSlot(new RecipeSlot(recipe, RECIPE_POS[0], RECIPE_POS[1]));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        }
        addDataSlots(data);
    }

    /**
     * O item pode ir na entrada? Só se ele for ao forno <b>e</b> virar a receita designada
     * (ou com o crafting livre ligado). No servidor, quem decide é o Fornão; no cliente, a tela confere
     * com a receita que aparece no espaço dourado, para o item nem "entrar e voltar".
     */
    private boolean acceptsInput(ItemStack stack) {
        if (!level.isClientSide && furnace != null) return furnace.isValidInput(stack);
        var recipe = level.getRecipeManager().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(stack.copyWithCount(1)), level);
        if (recipe.isEmpty()) return false;
        if (data.get(GreatFurnaceBlockEntity.DATA_FREE) != 0) return true;
        ItemStack designated = slots.get(RECIPE_SLOT).getItem();
        return !designated.isEmpty()
                && ItemStack.isSameItemSameComponents(recipe.get().value().getResultItem(level.registryAccess()), designated);
    }

    public int getData(int index) {
        return data.get(index);
    }

    /** Clicar no espaço da receita com um item na mão designa a receita; com a mão vazia, limpa. */
    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (slotId == RECIPE_SLOT) {
            if (furnace != null && !player.level().isClientSide && clickType == ClickType.PICKUP) {
                furnace.designateFrom(getCarried());
            }
            return;
        }
        super.clicked(slotId, button, clickType, player);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id == BUTTON_FREE_CRAFTING && furnace != null) {
            furnace.toggleFreeCrafting();
            return true;
        }
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        return furnace != null && !furnace.isRemoved()
                && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) < 144.0; // 12 blocos: a tela pode ser aberta de qualquer canto da estrutura
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (index == RECIPE_SLOT || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();

        if (index < RECIPE_SLOT) {
            if (!moveItemStackTo(stack, PLAYER_START, END, true)) return ItemStack.EMPTY;
        } else if (acceptsInput(stack)
                && moveItemStackTo(stack, GreatFurnaceBlockEntity.INPUT_START, GreatFurnaceBlockEntity.INPUT_COUNT, false)) {
            // Foi para a entrada.
        } else if (GreatFurnaceBlockEntity.isFuel(stack)
                && moveItemStackTo(stack, GreatFurnaceBlockEntity.FUEL_SLOT, GreatFurnaceBlockEntity.FUEL_SLOT + 1, false)) {
            // Foi para o combustível.
        } else if (index < HOTBAR_START) {
            if (!moveItemStackTo(stack, HOTBAR_START, END, false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, PLAYER_START, HOTBAR_START, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        if (stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return original;
    }

    /** O espaço da receita: só mostra o item designado (não guarda nada de verdade). */
    public static class RecipeSlot extends Slot {
        RecipeSlot(Container container, int x, int y) {
            super(container, 0, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public boolean mayPickup(Player player) {
            return false;
        }
    }

    /** Mostra (no servidor) a receita designada do Fornão como se fosse um espaço de inventário. */
    private static class RecipeView implements Container {
        private final GreatFurnaceBlockEntity furnace;

        RecipeView(GreatFurnaceBlockEntity furnace) {
            this.furnace = furnace;
        }

        @Override
        public int getContainerSize() {
            return 1;
        }

        @Override
        public boolean isEmpty() {
            return furnace.getDesignated().isEmpty();
        }

        @Override
        public ItemStack getItem(int slot) {
            return furnace.getDesignated();
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            return ItemStack.EMPTY;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            return ItemStack.EMPTY;
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
        }

        @Override
        public void setChanged() {
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }

        @Override
        public void clearContent() {
        }
    }
}
