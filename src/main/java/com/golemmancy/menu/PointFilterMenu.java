package com.golemmancy.menu;

import javax.annotation.Nullable;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.logistics.PointFilter;
import com.golemmancy.registry.ModMenus;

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

/**
 * Tela do filtro de um ponto (coleta ou entrega). Os espaços do filtro são "fantasmas": clicar com um item
 * marca o item (sem gastar), clicar com a mão vazia limpa.
 */
public class PointFilterMenu extends AbstractContainerMenu {
    public static final int BUTTON_MODE = 0;
    public static final int BUTTON_CLEAR = 1;
    public static final int BUTTON_AMOUNT_MODE = 2;
    public static final int BUTTON_MINUS = 3;
    public static final int BUTTON_PLUS = 4;
    public static final int BUTTON_MINUS_10 = 5;
    public static final int BUTTON_PLUS_10 = 6;
    public static final int BUTTON_FLAG_ENCHANT = 7;
    public static final int BUTTON_FLAG_DURABILITY = 8;
    public static final int BUTTON_FLAG_NAME = 9;
    public static final int BUTTON_FLAG_TAG = 10;

    public static final int DATA_MODE = 0;
    public static final int DATA_AMOUNT_MODE = 1;
    public static final int DATA_AMOUNT = 2;
    public static final int DATA_FLAGS = 3;
    private static final int DATA_COUNT = 4;

    public static final int FILTER_Y = 20;
    public static final int INVENTORY_Y = 122;

    @Nullable private final BaseGolem golem;
    private final boolean dropoff;
    private final int usableSlots;
    private final ContainerData data;

    /** Servidor. */
    public PointFilterMenu(int containerId, Inventory inventory, BaseGolem golem, boolean dropoff) {
        this(containerId, inventory, golem, dropoff, golem.getFilterSize(), new FilterView(golem, dropoff), dataOf(golem, dropoff));
    }

    /** Cliente. */
    public PointFilterMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, inventory, null, buf.readBoolean(), buf.readVarInt(),
                new SimpleContainer(PointFilter.MAX_SLOTS), new SimpleContainerData(DATA_COUNT));
    }

    private PointFilterMenu(int containerId, Inventory inventory, @Nullable BaseGolem golem, boolean dropoff,
                            int usableSlots, Container filter, ContainerData data) {
        super(ModMenus.POINT_FILTER.get(), containerId);
        this.golem = golem;
        this.dropoff = dropoff;
        this.usableSlots = usableSlots;
        this.data = data;
        for (int i = 0; i < PointFilter.MAX_SLOTS; i++) {
            final int index = i;
            addSlot(new Slot(filter, i, 8 + i * 18, FILTER_Y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }

                @Override
                public boolean mayPickup(Player player) {
                    return false;
                }

                @Override
                public boolean isActive() {
                    return index < PointFilterMenu.this.usableSlots;
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, INVENTORY_Y + 58));
        }
        addDataSlots(data);
    }

    private static ContainerData dataOf(BaseGolem golem, boolean dropoff) {
        return new ContainerData() {
            @Override
            public int get(int index) {
                PointFilter filter = golem.getFilter(dropoff);
                return switch (index) {
                    case DATA_MODE -> filter.mode().ordinal();
                    case DATA_AMOUNT_MODE -> filter.amountMode().ordinal();
                    case DATA_AMOUNT -> filter.amount();
                    case DATA_FLAGS -> filter.matchFlags();
                    default -> 0;
                };
            }

            @Override
            public void set(int index, int value) {
            }

            @Override
            public int getCount() {
                return DATA_COUNT;
            }
        };
    }

    public boolean isDropoff() {
        return dropoff;
    }

    public int getUsableSlots() {
        return usableSlots;
    }

    public boolean hasAdvancedFilter() {
        return usableSlots >= PointFilter.MAX_SLOTS;
    }

    public int getData(int index) {
        return data.get(index);
    }

    /** Clique num espaço do filtro: marca o item da mão (ou limpa, com a mão vazia). */
    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (slotId >= 0 && slotId < PointFilter.MAX_SLOTS) {
            if (golem != null && slotId < usableSlots && (clickType == ClickType.PICKUP || clickType == ClickType.QUICK_MOVE)) {
                golem.getFilter(dropoff).setItem(slotId, getCarried());
                golem.onFilterChanged();
            }
            return;
        }
        super.clicked(slotId, button, clickType, player);
    }

    /** Shift + clique num item do inventário: entra no primeiro espaço livre do filtro. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (golem == null || index < PointFilter.MAX_SLOTS) return ItemStack.EMPTY;
        ItemStack stack = slots.get(index).getItem();
        if (stack.isEmpty()) return ItemStack.EMPTY;
        PointFilter filter = golem.getFilter(dropoff);
        for (int i = 0; i < usableSlots; i++) {
            if (ItemStack.isSameItem(filter.getItem(i), stack)) return ItemStack.EMPTY;
        }
        for (int i = 0; i < usableSlots; i++) {
            if (filter.getItem(i).isEmpty()) {
                filter.setItem(i, stack);
                golem.onFilterChanged();
                break;
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (golem == null) return false;
        PointFilter filter = golem.getFilter(dropoff);
        switch (id) {
            case BUTTON_MODE -> filter.setMode(filter.mode() == PointFilter.Mode.ALLOW ? PointFilter.Mode.DENY : PointFilter.Mode.ALLOW);
            case BUTTON_CLEAR -> filter.clear();
            case BUTTON_AMOUNT_MODE -> filter.setAmountMode(
                    PointFilter.Amount.values()[(filter.amountMode().ordinal() + 1) % PointFilter.Amount.values().length]);
            case BUTTON_MINUS -> filter.setAmount(filter.amount() - 1);
            case BUTTON_PLUS -> filter.setAmount(filter.amount() + 1);
            case BUTTON_MINUS_10 -> filter.setAmount(filter.amount() - 10);
            case BUTTON_PLUS_10 -> filter.setAmount(filter.amount() + 10);
            case BUTTON_FLAG_ENCHANT -> { if (hasAdvancedFilter()) filter.toggleFlag(PointFilter.FLAG_ENCHANT); }
            case BUTTON_FLAG_DURABILITY -> { if (hasAdvancedFilter()) filter.toggleFlag(PointFilter.FLAG_DURABILITY); }
            case BUTTON_FLAG_NAME -> { if (hasAdvancedFilter()) filter.toggleFlag(PointFilter.FLAG_NAME); }
            case BUTTON_FLAG_TAG -> { if (hasAdvancedFilter()) filter.toggleFlag(PointFilter.FLAG_TAG); }
            default -> {
                return false;
            }
        }
        golem.onFilterChanged();
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        return golem != null && golem.isAlive();
    }

    /** No servidor, os espaços do filtro mostram direto o filtro do golem. */
    private static final class FilterView extends SimpleContainer {
        private final BaseGolem golem;
        private final boolean dropoff;

        FilterView(BaseGolem golem, boolean dropoff) {
            super(PointFilter.MAX_SLOTS);
            this.golem = golem;
            this.dropoff = dropoff;
        }

        @Override
        public ItemStack getItem(int index) {
            return golem.getFilter(dropoff).getItem(index);
        }

        @Override
        public void setItem(int index, ItemStack stack) {
            golem.getFilter(dropoff).setItem(index, stack);
        }

        @Override
        public ItemStack removeItem(int index, int count) {
            return ItemStack.EMPTY;
        }

        @Override
        public ItemStack removeItemNoUpdate(int index) {
            return ItemStack.EMPTY;
        }
    }
}
