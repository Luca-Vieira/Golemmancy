package com.golemmancy.storage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import com.golemmancy.entity.WoolGolem;
import com.golemmancy.registry.ModBlockEntities;
import com.golemmancy.structure.GolemPortBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Interface: o centro de uma rede de armazenamento.
 *
 * <ul>
 *   <li><b>Rede:</b> os conectores no alcance; cada inventário encostado num conector faz parte dela.</li>
 *   <li><b>Entrada:</b> o jogador deixa itens aqui; os golems de lã levam para a prateleira que já tem
 *       aquele item, ou para a primeira com espaço (D60).</li>
 *   <li><b>Pedidos:</b> o jogador pede um item na lista; um golem de lã busca no conector e deixa na
 *       <b>saída</b>. Nada se teletransporta.</li>
 * </ul>
 *
 * <p><b>Desempenho:</b> a interface não faz nada a cada tick. Os golems de lã parados perguntam se há
 * trabalho de vez em quando, e a lista só é contada com a tela aberta. Os inventários de cada conector
 * ficam num cache que o próprio NeoForge atualiza quando um bloco muda.
 */
public class StorageInterfaceBlockEntity extends BlockEntity implements MenuProvider {
    public static final int BUFFER_SLOTS = 9;
    /** Altura de cruzeiro padrão: tantos blocos acima da interface. */
    public static final int DEFAULT_CRUISE_HEIGHT = 6;

    private final ItemStackHandler input = new ItemStackHandler(BUFFER_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final ItemStackHandler output = new ItemStackHandler(BUFFER_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    private final Set<BlockPos> connectors = new LinkedHashSet<>();
    private final List<Request> requests = new ArrayList<>();
    @Nullable private Integer cruiseY;

    // Trabalho em andamento (não é salvo: os golems guardam o próprio serviço).
    private final Map<UUID, Integer> reservedOutput = new HashMap<>();
    private final Set<UUID> depositors = new HashSet<>();

    /** Cache dos inventários em volta dos conectores (refeito quando a lista de conectores muda). */
    @Nullable private List<Neighbor> neighbors;

    /** Um item pedido e quanto ainda falta mandar buscar. */
    public static final class Request {
        final ItemKey key;
        int remaining;

        Request(ItemKey key, int remaining) {
            this.key = key;
            this.remaining = remaining;
        }

        public ItemKey key() {
            return key;
        }

        public int remaining() {
            return remaining;
        }
    }

    /** Um inventário da rede e o conector por onde os golems chegam nele. */
    public record StoragePoint(BlockPos connector, BlockPos inventory, IItemHandler handler) {}

    /** Um serviço para um golem de lã: buscar (pedido) ou guardar (entrada). */
    public record Job(boolean fetch, ItemStack item, @Nullable BlockPos connector, @Nullable BlockPos inventory) {
        static Job deposit() {
            return new Job(false, ItemStack.EMPTY, null, null);
        }
    }

    private record Neighbor(BlockPos connector, BlockCapabilityCache<IItemHandler, Direction> sided,
                            BlockCapabilityCache<IItemHandler, Direction> any) {}

    public StorageInterfaceBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STORAGE_INTERFACE.get(), pos, state);
    }

    // ---------------------------------------------------------------- rede

    public Set<BlockPos> getConnectors() {
        return Collections.unmodifiableSet(connectors);
    }

    public void addConnector(BlockPos pos) {
        if (connectors.add(pos.immutable())) {
            neighbors = null;
            setChanged();
        }
    }

    public void removeConnector(BlockPos pos) {
        if (connectors.remove(pos)) {
            neighbors = null;
            setChanged();
        }
    }

    /** Recém-colocada: adota os conectores soltos (ou de interfaces que sumiram) no alcance. */
    public void adoptConnectors() {
        if (level == null || level.isClientSide) return;
        for (ConnectorBlockEntity connector : StorageNetworks.findInRange(level, worldPosition, ConnectorBlockEntity.class)) {
            if (connector.getInterface() == null) {
                addConnector(connector.getBlockPos());
                connector.setInterfacePos(worldPosition);
            }
        }
    }

    /** Quebrada: os conectores procuram outra interface no alcance (ou ficam soltos). */
    public void releaseConnectors() {
        if (level == null || level.isClientSide) return;
        for (BlockPos pos : List.copyOf(connectors)) {
            if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof ConnectorBlockEntity connector
                    && worldPosition.equals(connector.getInterfacePos())) {
                connector.setInterfacePos(null);
                connector.linkToNearest(worldPosition);
            }
        }
        connectors.clear();
        neighbors = null;
    }

    private List<Neighbor> neighbors() {
        if (neighbors != null) return neighbors;
        List<Neighbor> list = new ArrayList<>();
        if (level instanceof ServerLevel serverLevel) {
            for (Iterator<BlockPos> it = connectors.iterator(); it.hasNext(); ) {
                BlockPos connector = it.next();
                if (serverLevel.isLoaded(connector) && !(serverLevel.getBlockEntity(connector) instanceof ConnectorBlockEntity)) {
                    it.remove(); // o conector sumiu
                    continue;
                }
                for (Direction direction : Direction.values()) {
                    BlockPos pos = connector.relative(direction);
                    list.add(new Neighbor(connector,
                            BlockCapabilityCache.create(Capabilities.ItemHandler.BLOCK, serverLevel, pos, direction.getOpposite()),
                            BlockCapabilityCache.create(Capabilities.ItemHandler.BLOCK, serverLevel, pos, null)));
                }
            }
        }
        neighbors = list;
        return list;
    }

    /**
     * Todos os inventários da rede, sem repetir (um baú encostado em dois conectores conta uma vez;
     * as duas metades de um baú grande também).
     */
    public List<StoragePoint> points() {
        List<StoragePoint> points = new ArrayList<>();
        if (level == null) return points;
        Set<BlockPos> seen = new HashSet<>();
        Set<IItemHandler> seenHandlers = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Neighbor neighbor : neighbors()) {
            BlockPos pos = neighbor.sided().pos();
            if (!level.isLoaded(pos)) continue;
            IItemHandler handler = neighbor.sided().getCapability();
            if (handler == null) handler = neighbor.any().getCapability();
            if (handler == null || !isStorage(pos)) continue;
            if (!seen.add(canonical(pos)) || !seenHandlers.add(handler)) continue;
            points.add(new StoragePoint(neighbor.connector(), pos, handler));
        }
        return points;
    }

    /** Portos de estruturas que não guardam coisas (ex.: o Fornão) não fazem parte do armazenamento. */
    private boolean isStorage(BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof ConnectorBlockEntity || be instanceof StorageInterfaceBlockEntity) return false;
        if (be instanceof GolemPortBlockEntity port) return port.getController() instanceof ShelfBlockEntity;
        return true;
    }

    /** As duas metades de um baú grande viram a mesma posição. */
    private BlockPos canonical(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            BlockPos other = pos.relative(ChestBlock.getConnectedDirection(state));
            return other.asLong() < pos.asLong() ? other : pos;
        }
        return pos;
    }

    /** O inventário num ponto da rede agora (nulo se sumiu). */
    @Nullable
    public IItemHandler handlerAt(BlockPos inventory) {
        for (StoragePoint point : points()) {
            if (point.inventory().equals(inventory)) return point.handler();
        }
        return null;
    }

    /** Tudo o que a rede guarda (sem contar a entrada e a saída da interface). */
    public Map<ItemKey, Long> contents() {
        Map<ItemKey, Long> contents = new HashMap<>();
        for (StoragePoint point : points()) StorageUtil.count(point.handler(), contents);
        return contents;
    }

    // ---------------------------------------------------------------- altura de cruzeiro

    public int getCruiseY() {
        return cruiseY != null ? cruiseY : worldPosition.getY() + DEFAULT_CRUISE_HEIGHT;
    }

    public void setCruiseY(int y) {
        this.cruiseY = y;
        setChanged();
    }

    // ---------------------------------------------------------------- pedidos

    public List<Request> getRequests() {
        return Collections.unmodifiableList(requests);
    }

    /** Quantos itens ainda faltam buscar, somando todos os pedidos. */
    public int pendingCount() {
        int total = 0;
        for (Request request : requests) total += request.remaining;
        for (int amount : reservedOutput.values()) total += amount;
        return total;
    }

    /**
     * O jogador pediu {@code amount} itens. Pede só o que existe na rede (descontando o que já foi pedido).
     * Devolve quantos foram pedidos de fato.
     */
    public int request(ItemStack item, int amount) {
        if (item.isEmpty() || amount <= 0) return 0;
        ItemKey key = ItemKey.of(item);
        long available = 0;
        for (StoragePoint point : points()) available += StorageUtil.count(point.handler(), key);
        Request existing = null;
        for (Request request : requests) {
            if (request.key.equals(key)) {
                existing = request;
                available -= request.remaining;
            }
        }
        int asked = (int) Math.min(amount, Math.max(0, available));
        if (asked <= 0) return 0;
        if (existing != null) existing.remaining += asked;
        else requests.add(new Request(key, asked));
        setChanged();
        return asked;
    }

    public void cancelRequests() {
        requests.clear();
        setChanged();
    }

    // ---------------------------------------------------------------- serviço dos golems de lã

    /**
     * Um golem de lã parado pede serviço. Primeiro os pedidos do jogador (buscar), depois a entrada (guardar).
     * Devolve nulo se não há nada a fazer.
     */
    @Nullable
    public Job claimJob(UUID golem, int capacity) {
        pruneStaleWork();
        finishJob(golem);
        for (Iterator<Request> it = requests.iterator(); it.hasNext(); ) {
            Request request = it.next();
            int room = outputRoom(request.key) - reservedOutputTotal();
            if (room <= 0) continue;
            int amount = Math.min(Math.min(request.remaining, capacity), Math.min(room, request.key.stack().getMaxStackSize()));
            for (StoragePoint point : points()) {
                int there = StorageUtil.count(point.handler(), request.key);
                if (there <= 0) continue;
                amount = Math.min(amount, there);
                request.remaining -= amount;
                if (request.remaining <= 0) it.remove();
                reservedOutput.put(golem, amount);
                setChanged();
                return new Job(true, request.key.toStack(amount), point.connector(), point.inventory());
            }
        }
        // Guardar: só se algum monte da entrada tiver para onde ir (senão o golem iria e voltaria sem parar).
        int waiting = 0;
        boolean anyFits = false;
        for (int i = 0; i < BUFFER_SLOTS; i++) {
            ItemStack stack = input.getStackInSlot(i);
            if (stack.isEmpty()) continue;
            waiting++;
            if (!anyFits && findDepositTarget(stack, Set.of()) != null) anyFits = true;
        }
        if (anyFits && waiting > depositors.size()) {
            depositors.add(golem);
            return Job.deposit();
        }
        return null;
    }

    /** O golem terminou (ou desistiu do) serviço: libera o que estava reservado para ele. */
    public void finishJob(UUID golem) {
        reservedOutput.remove(golem);
        depositors.remove(golem);
    }

    /** Parte de um pedido não pôde ser buscada: volta para a fila. */
    public void returnToRequests(ItemStack item, int amount) {
        if (amount <= 0 || item.isEmpty()) return;
        ItemKey key = ItemKey.of(item);
        for (Request request : requests) {
            if (request.key.equals(key)) {
                request.remaining += amount;
                setChanged();
                return;
            }
        }
        requests.add(new Request(key, amount));
        setChanged();
    }

    /** Golems que sumiram (morreram, foram recolhidos, mudaram de rede) não seguram mais reservas. */
    private void pruneStaleWork() {
        if (!(level instanceof ServerLevel serverLevel)) return;
        reservedOutput.keySet().removeIf(id -> !isWorkingHere(serverLevel, id));
        depositors.removeIf(id -> !isWorkingHere(serverLevel, id));
    }

    private boolean isWorkingHere(ServerLevel serverLevel, UUID id) {
        return serverLevel.getEntity(id) instanceof WoolGolem golem && golem.isAlive()
                && worldPosition.equals(golem.getNetworkPos());
    }

    private int reservedOutputTotal() {
        int total = 0;
        for (int amount : reservedOutput.values()) total += amount;
        return total;
    }

    /** Quanto deste item ainda cabe na saída. */
    private int outputRoom(ItemKey key) {
        int room = 0;
        for (int i = 0; i < BUFFER_SLOTS; i++) {
            ItemStack stack = output.getStackInSlot(i);
            if (stack.isEmpty()) room += key.stack().getMaxStackSize();
            else if (key.matches(stack)) room += Math.max(0, stack.getMaxStackSize() - stack.getCount());
        }
        return room;
    }

    /** Tira da entrada o primeiro monte (até {@code max} itens) para um golem levar. */
    public ItemStack takeFromInput(int max) {
        for (int i = 0; i < BUFFER_SLOTS; i++) {
            if (!input.getStackInSlot(i).isEmpty()) return input.extractItem(i, max, false);
        }
        return ItemStack.EMPTY;
    }

    /**
     * Para onde guardar este item (D60): o inventário que já tem dele; se nenhum tiver, o primeiro com espaço.
     */
    @Nullable
    public StoragePoint findDepositTarget(ItemStack stack, Set<BlockPos> exclude) {
        if (stack.isEmpty()) return null;
        ItemKey key = ItemKey.of(stack);
        StoragePoint firstWithRoom = null;
        for (StoragePoint point : points()) {
            if (exclude.contains(point.inventory())) continue;
            boolean fits = StorageUtil.insert(point.handler(), stack, true).getCount() < stack.getCount();
            if (!fits) continue;
            if (StorageUtil.count(point.handler(), key) > 0) return point;
            if (firstWithRoom == null) firstWithRoom = point;
        }
        return firstWithRoom;
    }

    /** Um golem entrega um pedido na saída. Devolve o que não coube. */
    public ItemStack deliverToOutput(ItemStack stack) {
        ItemStack rest = StorageUtil.insert(output, stack, false);
        if (rest.getCount() < stack.getCount()) setChanged();
        return rest;
    }

    /** Um golem devolve à entrada o que não conseguiu guardar. Devolve o que não coube. */
    public ItemStack returnToInput(ItemStack stack) {
        return StorageUtil.insert(input, stack, false);
    }

    public ItemStackHandler getInput() {
        return input;
    }

    public ItemStackHandler getOutput() {
        return output;
    }

    public void dropContents() {
        if (level == null) return;
        for (ItemStackHandler handler : List.of(input, output)) {
            for (int i = 0; i < handler.getSlots(); i++) {
                Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
                        handler.getStackInSlot(i));
                handler.setStackInSlot(i, ItemStack.EMPTY);
            }
        }
    }

    // ---------------------------------------------------------------- salvar

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Input", input.serializeNBT(registries));
        tag.put("Output", output.serializeNBT(registries));
        ListTag list = new ListTag();
        for (BlockPos pos : connectors) list.add(LongTag.valueOf(pos.asLong()));
        tag.put("Connectors", list);
        ListTag requestList = new ListTag();
        for (Request request : requests) {
            CompoundTag entry = new CompoundTag();
            entry.put("Item", request.key.stack().save(registries));
            entry.putInt("Remaining", request.remaining);
            requestList.add(entry);
        }
        tag.put("Requests", requestList);
        if (cruiseY != null) tag.putInt("CruiseY", cruiseY);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Input")) input.deserializeNBT(registries, tag.getCompound("Input"));
        if (tag.contains("Output")) output.deserializeNBT(registries, tag.getCompound("Output"));
        connectors.clear();
        for (Tag entry : tag.getList("Connectors", Tag.TAG_LONG)) connectors.add(BlockPos.of(((LongTag) entry).getAsLong()));
        requests.clear();
        ListTag requestList = tag.getList("Requests", Tag.TAG_COMPOUND);
        for (int i = 0; i < requestList.size(); i++) {
            CompoundTag entry = requestList.getCompound(i);
            ItemStack item = ItemStack.parseOptional(registries, entry.getCompound("Item"));
            int remaining = entry.getInt("Remaining");
            if (!item.isEmpty() && remaining > 0) requests.add(new Request(ItemKey.of(item), remaining));
        }
        cruiseY = tag.contains("CruiseY") ? tag.getInt("CruiseY") : null;
        neighbors = null;
    }

    // ---------------------------------------------------------------- tela

    @Override
    public Component getDisplayName() {
        return Component.translatable("container.golemmancy.storage_interface");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new StorageInterfaceMenu(containerId, inventory, this);
    }
}
