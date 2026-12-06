package com.golemmancy.storage;

import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.golemmancy.network.StorageMessagePayload;
import com.golemmancy.network.StorageQueuePayload;
import com.golemmancy.registry.ModMenus;

import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.SlotItemHandler;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Tela da Interface, com três abas:
 * <ul>
 *   <li><b>Rede:</b> a lista mostra a rede inteira. Clicar num item <b>faz um pedido</b> (um golem de lã
 *       busca e deixa na saída). Itens colocados na entrada são guardados pelos golems.</li>
 *   <li><b>Crafting:</b> a grade 3x3 recebe só o desenho da receita (nada é gasto). Clicar no resultado pede
 *       o crafting: os golems buscam os ingredientes e a interface crafta na saída.</li>
 *   <li><b>Fila:</b> o que os golems estão fazendo e o que espera; cada pedido pode ser cancelado.</li>
 * </ul>
 */
public class StorageInterfaceMenu extends StorageMenu {
    public static final int ROWS = 4;
    public static final int INPUT_Y = GRID_Y + ROWS * 18 + 14;
    public static final int OUTPUT_Y = INPUT_Y + 32;
    /** Aba de crafting: a grade da receita (esquerda) e a saída em 3x3 (direita). */
    public static final int CRAFT_Y = GRID_Y + ROWS * 18 + 12;
    public static final int PATTERN_X = GRID_X;
    public static final int RESULT_X = GRID_X + 80;
    public static final int RESULT_Y = CRAFT_Y + 18;
    public static final int CRAFT_OUTPUT_X = GRID_X + 120;

    public static final int TAB_NETWORK = 0;
    public static final int TAB_CRAFTING = 1;
    public static final int TAB_QUEUE = 2;
    public static final int TABS = 3;

    public static final int BUTTON_CANCEL = 0;
    public static final int BUTTON_CLEAR_PATTERN = 1;
    /** Botões das abas: {@code BUTTON_TAB + aba}. */
    public static final int BUTTON_TAB = 10;

    // Índices dos espaços.
    public static final int INPUT_START = 0;
    public static final int OUTPUT_START = INPUT_START + StorageInterfaceBlockEntity.BUFFER_SLOTS;
    public static final int CRAFT_OUTPUT_START = OUTPUT_START + StorageInterfaceBlockEntity.BUFFER_SLOTS;
    public static final int PATTERN_START = CRAFT_OUTPUT_START + StorageInterfaceBlockEntity.BUFFER_SLOTS;
    public static final int RESULT_SLOT = PATTERN_START + StorageInterfaceBlockEntity.PATTERN_SLOTS;
    public static final int PLAYER_START = RESULT_SLOT + 1;

    @Nullable private final StorageInterfaceBlockEntity network;
    private final BlockPos pos;
    private final DataSlot pending = DataSlot.standalone();
    private final DataSlot tab = DataSlot.standalone();
    private int queueTimer;
    /** Servidor: a última fila enviada. Cliente: a fila recebida. */
    private List<QueueEntry> queue = List.of();
    @Nullable private Component message;
    private long messageTime;
    private int queueVersion;

    /** Servidor. */
    public StorageInterfaceMenu(int containerId, Inventory inventory, StorageInterfaceBlockEntity network) {
        this(containerId, inventory, network, network.getBlockPos(), network.getInput(), network.getOutput(),
                network.getPattern(), network.getPatternResult());
    }

    /** Cliente. */
    public StorageInterfaceMenu(int containerId, Inventory inventory, RegistryFriendlyByteBuf buf) {
        this(containerId, inventory, null, buf.readBlockPos(),
                new ItemStackHandler(StorageInterfaceBlockEntity.BUFFER_SLOTS),
                new ItemStackHandler(StorageInterfaceBlockEntity.BUFFER_SLOTS),
                new ItemStackHandler(StorageInterfaceBlockEntity.PATTERN_SLOTS),
                new ItemStackHandler(1));
    }

    private StorageInterfaceMenu(int containerId, Inventory inventory, @Nullable StorageInterfaceBlockEntity network,
                                 BlockPos pos, IItemHandler input, IItemHandler output, IItemHandler pattern,
                                 IItemHandler result) {
        super(ModMenus.STORAGE_INTERFACE.get(), containerId, inventory);
        this.network = network;
        this.pos = pos;
        for (int i = 0; i < StorageInterfaceBlockEntity.BUFFER_SLOTS; i++) {
            addSlot(new TabSlot(input, i, GRID_X + i * 18, INPUT_Y, false, true));
        }
        for (int i = 0; i < StorageInterfaceBlockEntity.BUFFER_SLOTS; i++) {
            // A saída é só para tirar: quem coloca ali são os golems.
            addSlot(new TabSlot(output, i, GRID_X + i * 18, OUTPUT_Y, false, false));
        }
        // A mesma saída, em 3x3, na aba de crafting.
        for (int i = 0; i < StorageInterfaceBlockEntity.BUFFER_SLOTS; i++) {
            addSlot(new TabSlot(output, i, CRAFT_OUTPUT_X + (i % 3) * 18, CRAFT_Y + (i / 3) * 18, true, false));
        }
        for (int i = 0; i < StorageInterfaceBlockEntity.PATTERN_SLOTS; i++) {
            addSlot(new GhostSlot(pattern, i, PATTERN_X + (i % 3) * 18, CRAFT_Y + (i / 3) * 18));
        }
        addSlot(new GhostSlot(result, 0, RESULT_X, RESULT_Y));
        addPlayerInventory(inventory);
        addDataSlot(pending);
        addDataSlot(tab);
    }

    /** Um espaço que só aparece numa aba (ou em todas menos ela). */
    private class TabSlot extends SlotItemHandler {
        private final boolean craftingOnly;
        private final boolean placeable;

        TabSlot(IItemHandler handler, int index, int x, int y, boolean craftingOnly, boolean placeable) {
            super(handler, index, x, y);
            this.craftingOnly = craftingOnly;
            this.placeable = placeable;
        }

        @Override
        public boolean isActive() {
            return (getTab() == TAB_CRAFTING) == craftingOnly;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return placeable && super.mayPlace(stack);
        }
    }

    /** Espaço só de mostrar (o desenho da receita e o resultado): ninguém tira nem põe itens de verdade. */
    private class GhostSlot extends SlotItemHandler {
        GhostSlot(IItemHandler handler, int index, int x, int y) {
            super(handler, index, x, y);
        }

        @Override
        public boolean isActive() {
            return getTab() == TAB_CRAFTING;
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

    @Override
    public int gridRows() {
        return ROWS;
    }

    @Override
    public int inventoryY() {
        return OUTPUT_Y + 36;
    }

    @Override
    public String hintKey() {
        return getTab() == TAB_CRAFTING ? "golemmancy.screen.storage.hint.crafting" : "golemmancy.screen.storage.hint.interface";
    }

    public int getTab() {
        int value = tab.get();
        return value >= 0 && value < TABS ? value : TAB_NETWORK;
    }

    /** Cliente: troca de aba na hora (o servidor confirma pelo botão). */
    public void setTab(int value) {
        tab.set(value);
    }

    /** Quantos itens pedidos ainda não chegaram (aparece na tela). */
    public int getPending() {
        return pending.get();
    }

    // ---------------------------------------------------------------- fila

    public List<QueueEntry> getQueue() {
        return queue;
    }

    public int getQueueVersion() {
        return queueVersion;
    }

    public void setQueue(List<QueueEntry> entries) {
        this.queue = List.copyOf(entries);
        this.queueVersion++;
    }

    // ---------------------------------------------------------------- avisos

    /** Servidor: manda um aviso para a tela aberta (em vez da barra acima da hotbar). */
    private void tell(Player player, Component text) {
        if (player instanceof ServerPlayer serverPlayer) {
            PacketDistributor.sendToPlayer(serverPlayer, new StorageMessagePayload(containerId, text));
        }
    }

    /** Cliente: o aviso chegou; a tela mostra por alguns segundos. */
    public void showMessage(Component text) {
        this.message = text;
        this.messageTime = Util.getMillis();
    }

    @Nullable
    public Component getMessage() {
        return message;
    }

    /** Quando o aviso chegou (relógio do cliente, em ms). */
    public long getMessageTime() {
        return messageTime;
    }

    @Override
    public void broadcastChanges() {
        if (network != null) pending.set(Math.min(Short.MAX_VALUE, network.pendingCount()));
        super.broadcastChanges();
        if (network == null || network.isRemoved() || !(player instanceof ServerPlayer serverPlayer) || --queueTimer > 0) return;
        queueTimer = REFRESH_INTERVAL;
        List<QueueEntry> now = network.queue();
        if (QueueEntry.same(now, queue)) return;
        queue = now;
        PacketDistributor.sendToPlayer(serverPlayer, new StorageQueuePayload(containerId, now));
    }

    @Override
    protected Map<ItemKey, Long> computeContents() {
        return network == null || network.isRemoved() ? newContents() : network.contents();
    }

    // ---------------------------------------------------------------- cliques

    @Override
    public void handleAction(ServerPlayer player, ItemStack item, Action action) {
        if (network == null || network.isRemoved()) return;
        switch (action) {
            case TAKE_STACK, TAKE_ONE, TAKE_TO_INVENTORY -> {
                if (item.isEmpty()) return;
                int wanted = action == Action.TAKE_ONE ? 1 : item.getMaxStackSize();
                int asked = network.request(item, wanted);
                if (asked <= 0) {
                    tell(player, Component.translatable("golemmancy.message.request_none", item.getHoverName()));
                } else if (network.availableDirect(ItemKey.of(item)) < asked) {
                    // Só avisa quando um golem precisa ir buscar (de um inventário encostado o item chega sozinho).
                    tell(player, Component.translatable("golemmancy.message.requested", asked, item.getHoverName()));
                }
            }
            case INSERT_CARRIED -> setCarried(StorageUtil.insert(network.getInput(), getCarried(), false));
            case INSERT_ONE -> {
                ItemStack carried = getCarried();
                if (carried.isEmpty()) return;
                if (StorageUtil.insert(network.getInput(), carried.copyWithCount(1), false).isEmpty()) carried.shrink(1);
            }
            case SET_PATTERN -> {
                if (!item.isEmpty()) network.addToPattern(item);
            }
            case CANCEL_FETCH -> network.cancel(QueueEntry.FETCH, item);
            case CANCEL_INGREDIENT -> network.cancel(QueueEntry.INGREDIENT, item);
            case CANCEL_CRAFT -> network.cancel(QueueEntry.CRAFT, item);
        }
        queueTimer = 0;
        refreshSoon();
    }

    /**
     * Troca a receita da grade inteira (cursor fantasma ou botão "+" do JEI) e, se {@code crafts > 0},
     * já pede os craftings. Também abre a aba de crafting.
     */
    public void applyPattern(Player player, List<ItemStack> items, int crafts) {
        if (network == null || network.isRemoved() || items.size() != StorageInterfaceBlockEntity.PATTERN_SLOTS) return;
        for (int i = 0; i < items.size(); i++) {
            ItemStack item = items.get(i);
            network.getPattern().setStackInSlot(i, item.isEmpty() ? ItemStack.EMPTY : item.copyWithCount(1));
        }
        tab.set(TAB_CRAFTING);
        if (crafts > 0) {
            tell(player, network.orderCraft(Math.min(crafts, 64)));
            queueTimer = 0;
        }
    }

    /** Quantos craftings dão "um monte" do resultado. */
    public static int stackCrafts(ItemStack result) {
        if (result.isEmpty()) return 1;
        return Math.max(1, result.getMaxStackSize() / Math.max(1, result.getCount()));
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id >= BUTTON_TAB && id < BUTTON_TAB + TABS) {
            tab.set(id - BUTTON_TAB);
            return true;
        }
        if (network == null) return false;
        if (id == BUTTON_CANCEL) {
            network.cancelAll();
            queueTimer = 0;
            return true;
        }
        if (id == BUTTON_CLEAR_PATTERN) {
            network.clearPattern();
            return true;
        }
        return false;
    }

    /**
     * A grade da receita e o resultado não guardam itens de verdade:
     * <ul>
     *   <li>Grade: clicar com um item no cursor desenha aquele item; clicar sem nada (ou com o botão direito) apaga.</li>
     *   <li>Resultado: clique pede um crafting; shift + clique pede um monte.</li>
     * </ul>
     */
    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (slotId >= PATTERN_START && slotId < RESULT_SLOT) {
            if (network != null && (clickType == ClickType.PICKUP || clickType == ClickType.QUICK_MOVE)) {
                ItemStack carried = getCarried();
                int index = slotId - PATTERN_START;
                network.getPattern().setStackInSlot(index,
                        button == 0 && !carried.isEmpty() ? carried.copyWithCount(1) : ItemStack.EMPTY);
            }
            return;
        }
        if (slotId == RESULT_SLOT) {
            if (network != null && (clickType == ClickType.PICKUP || clickType == ClickType.QUICK_MOVE)) {
                ItemStack result = network.getPatternResult().getStackInSlot(0);
                int crafts = clickType == ClickType.QUICK_MOVE ? stackCrafts(result) : 1;
                Component message = network.orderCraft(crafts);
                tell(player, message);
                queueTimer = 0;
            }
            return;
        }
        super.clicked(slotId, button, clickType, player);
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.index < PATTERN_START || slot.index > RESULT_SLOT;
    }

    /** Shift + clique: da entrada ou da saída para o jogador; do jogador para a entrada. */
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem() || (index >= PATTERN_START && index < PLAYER_START)) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < PATTERN_START) {
            if (!moveItemStackTo(stack, PLAYER_START, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, INPUT_START, OUTPUT_START, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        if (network == null) return true;
        return !network.isRemoved() && player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }
}
