package com.golemmancy.storage;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.golemmancy.network.StorageContentsPayload;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Tela de armazenamento com lista de itens e busca (Prateleiras e Interface).
 *
 * <p>A lista não usa espaços de inventário comuns (seriam milhares): o servidor conta o que existe e
 * manda a lista pronta, e só quando ela muda. Os cliques na lista voltam como {@link Action}.
 *
 * <p><b>Desempenho:</b> a contagem só acontece com a tela aberta, a cada {@link #REFRESH_INTERVAL} ticks.
 */
public abstract class StorageMenu extends AbstractContainerMenu {
    /** De quantos em quantos ticks a lista é recontada (com a tela aberta). */
    public static final int REFRESH_INTERVAL = 10;
    public static final int COLUMNS = 9;
    public static final int GRID_X = 8;
    public static final int GRID_Y = 20;
    public static final int WIDTH = 190;

    /** O que um clique na lista pede. */
    public enum Action {
        /** Clique: um monte (na Interface, pede um monte aos golems). */
        TAKE_STACK,
        /** Botão direito: um item só. */
        TAKE_ONE,
        /** Shift + clique: um monte direto para o inventário. */
        TAKE_TO_INVENTORY,
        /** Clique com item no cursor: guarda tudo. */
        INSERT_CARRIED,
        /** Botão direito com item no cursor: guarda um. */
        INSERT_ONE,
        /** Interface, aba de crafting: põe o item na grade da receita. */
        SET_PATTERN,
        /** Interface, aba da fila: cancela um pedido. */
        CANCEL_FETCH,
        /** Interface, aba da fila: cancela os ingredientes de um crafting. */
        CANCEL_INGREDIENT,
        /** Interface, aba da fila: cancela o crafting. */
        CANCEL_CRAFT;

        public static Action byId(int id) {
            Action[] all = values();
            return id >= 0 && id < all.length ? all[id] : TAKE_STACK;
        }
    }

    protected final Player player;
    private int refreshTimer;
    /** Servidor: a última lista enviada. */
    @Nullable private Map<ItemKey, Long> lastSent;
    /** Cliente: a lista recebida, e um número que muda a cada lista nova. */
    private List<StorageEntry> entries = List.of();
    private int version;

    protected StorageMenu(@Nullable MenuType<?> type, int containerId, Inventory inventory) {
        super(type, containerId);
        this.player = inventory.player;
    }

    /** Quantas linhas a lista de itens mostra. */
    public abstract int gridRows();

    /** Onde começa o inventário do jogador (em pixels, do topo da tela). */
    public int inventoryY() {
        return GRID_Y + gridRows() * 18 + 23;
    }

    public int height() {
        return inventoryY() + 82;
    }

    /** Servidor: conta tudo o que a tela mostra. */
    protected abstract Map<ItemKey, Long> computeContents();

    /** Servidor: o jogador clicou na lista. {@code item} vazio = clicou num espaço vazio. */
    public abstract void handleAction(ServerPlayer player, ItemStack item, Action action);

    /** Explica o que um clique faz nesta tela (dica no rodapé da lista). */
    public abstract String hintKey();

    protected void addPlayerInventory(Inventory inventory) {
        int y = inventoryY();
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, GRID_X + col * 18, y + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, GRID_X + col * 18, y + 58));
        }
    }

    /** Recontar na próxima oportunidade (depois de um clique, para a lista responder na hora). */
    protected void refreshSoon() {
        refreshTimer = 0;
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (!(player instanceof ServerPlayer serverPlayer) || --refreshTimer > 0) return;
        refreshTimer = REFRESH_INTERVAL;
        Map<ItemKey, Long> now = computeContents();
        if (now.equals(lastSent)) return;
        lastSent = now;
        PacketDistributor.sendToPlayer(serverPlayer, new StorageContentsPayload(containerId, StorageUtil.toEntries(now)));
    }

    protected static Map<ItemKey, Long> newContents() {
        return new HashMap<>();
    }

    // ---------------------------------------------------------------- cliente

    public void setEntries(List<StorageEntry> entries) {
        this.entries = List.copyOf(entries);
        this.version++;
    }

    public List<StorageEntry> getEntries() {
        return entries;
    }

    public int getVersion() {
        return version;
    }

    // ---------------------------------------------------------------- ajuda para as telas

    /** Junta o item no cursor do jogador (se couber). Devolve o que não coube. */
    protected ItemStack addToCarried(ItemStack stack) {
        ItemStack carried = getCarried();
        if (carried.isEmpty()) {
            setCarried(stack);
            return ItemStack.EMPTY;
        }
        if (!ItemStack.isSameItemSameComponents(carried, stack)) return stack;
        int room = carried.getMaxStackSize() - carried.getCount();
        int moved = Math.min(room, stack.getCount());
        carried.grow(moved);
        stack.shrink(moved);
        return stack;
    }
}
