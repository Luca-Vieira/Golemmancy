package com.golemmancy.menu;

import javax.annotation.Nullable;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.item.GolemPartItem;
import com.golemmancy.registry.ModMenus;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Tela de peças do golem: mostra só os encaixes que aquele golem tem.
 * Abre com agachar + clique de mão vazia no golem.
 */
public class GolemPartsMenu extends AbstractContainerMenu {
    /** Posição (na tela) de cada encaixe, na ordem de {@link PartSlot}: cabeça, braços, pernas, corações. */
    public static final int[][] SLOT_POSITIONS = {
            {8, 18}, {8, 36}, {8, 54}, {82, 18}, {100, 18}, {118, 18},
    };
    /** Posição (na tela) da carga do golem. */
    public static final int CARRIED_X = 152;
    public static final int CARRIED_Y = 18;
    /** Altura do inventário do jogador na tela (folga extra para os textos de status abaixo dos corações). */
    public static final int PLAYER_INV_Y = 102;
    public static final int HOTBAR_Y = 160;

    @Nullable private final BaseGolem golem;
    private final int partSlotCount;

    /** Servidor: as peças são as do próprio golem. */
    public GolemPartsMenu(int containerId, Inventory playerInventory, BaseGolem golem) {
        this(containerId, playerInventory, golem, new GolemPartsContainer(golem), availableMask(golem));
    }

    /** Cliente: recebe do servidor qual golem é e quais encaixes ele tem. */
    public GolemPartsMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf buf) {
        this(containerId, playerInventory, findGolem(playerInventory.player, buf.readVarInt()),
                new SimpleContainer(GolemPartsContainer.SIZE), buf.readVarInt());
    }

    private GolemPartsMenu(int containerId, Inventory playerInventory, @Nullable BaseGolem golem,
                           Container parts, int availableMask) {
        super(ModMenus.GOLEM_PARTS.get(), containerId);
        this.golem = golem;

        int count = 0;
        for (int i = 0; i < PartSlot.TOTAL; i++) {
            if ((availableMask & (1 << i)) == 0) continue;
            addSlot(new PartSlotSlot(parts, i, SLOT_POSITIONS[i][0], SLOT_POSITIONS[i][1]));
            count++;
        }
        this.partSlotCount = count;
        // Logo depois das peças: a carga. Só dá para retirar (útil quando a entrega está cheia).
        addSlot(new CarriedSlot(parts, CARRIED_X, CARRIED_Y));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, PLAYER_INV_Y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(playerInventory, col, 8 + col * 18, HOTBAR_Y));
        }
    }

    /** O que o servidor manda junto ao abrir a tela: qual golem e quais encaixes ele tem. */
    public static void writeOpenData(RegistryFriendlyByteBuf buf, BaseGolem golem) {
        buf.writeVarInt(golem.getId());
        buf.writeVarInt(availableMask(golem));
    }

    private static int availableMask(BaseGolem golem) {
        int mask = 0;
        for (int i = 0; i < PartSlot.TOTAL; i++) {
            if (golem.isSlotAvailable(i)) mask |= 1 << i;
        }
        return mask;
    }

    @Nullable
    private static BaseGolem findGolem(Player player, int entityId) {
        Entity entity = player.level().getEntity(entityId);
        return entity instanceof BaseGolem golem ? golem : null;
    }

    /** O golem desta tela (no cliente pode ser nulo se ele não estiver carregado). */
    @Nullable
    public BaseGolem getGolem() {
        return golem;
    }

    @Override
    public boolean stillValid(Player player) {
        if (golem == null) return true;
        return golem.isAlive() && player.distanceToSqr(golem) < 8.0 * 8.0;
    }

    /** Shift + clique: peça vai para o golem; do golem, volta para o inventário. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;

        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int carriedIndex = partSlotCount;
        int inventoryStart = carriedIndex + 1;
        int hotbarStart = inventoryStart + 27;
        int end = hotbarStart + 9;

        if (index <= carriedIndex) {
            // Peça ou carga do golem: vai para o inventário do jogador.
            if (!moveItemStackTo(stack, inventoryStart, end, true)) return ItemStack.EMPTY;
        } else if (stack.getItem() instanceof GolemPartItem && moveItemStackTo(stack, 0, partSlotCount, false)) {
            // Encaixou no golem.
        } else if (index < hotbarStart) {
            if (!moveItemStackTo(stack, hotbarStart, end, false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, inventoryStart, hotbarStart, false)) {
            return ItemStack.EMPTY;
        }

        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            // Grava de novo (em vez de só avisar): a carga e as peças do golem são sincronizadas
            // com os outros jogadores só quando trocadas por inteiro.
            slot.set(stack);
        }
        if (stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        slot.onTake(player, stack);
        return original;
    }

    /** A carga do golem: dá para retirar, mas não para colocar. */
    public static class CarriedSlot extends Slot {
        CarriedSlot(Container container, int x, int y) {
            super(container, GolemPartsContainer.CARRIED_INDEX, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public int getMaxStackSize() {
            return 64;
        }
    }

    /** Um encaixe: só aceita 1 peça do tipo certo. */
    public class PartSlotSlot extends Slot {
        private final int partIndex;

        PartSlotSlot(Container container, int partIndex, int x, int y) {
            super(container, partIndex, x, y);
            this.partIndex = partIndex;
        }

        public PartSlot getPartSlot() {
            return PartSlot.ofIndex(partIndex);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            if (golem != null) return golem.canEquip(partIndex, stack);
            return stack.getItem() instanceof GolemPartItem part && part.getSlot() == getPartSlot();
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }
}
