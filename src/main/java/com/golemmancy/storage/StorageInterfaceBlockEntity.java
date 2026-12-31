package com.golemmancy.storage;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import com.golemmancy.entity.WoolGolem;
import com.golemmancy.registry.ModBlockEntities;
import com.golemmancy.structure.GolemPortBlockEntity;
import com.golemmancy.structure.StructurePartBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Interface: o centro de uma rede de armazenamento.
 *
 * <ul>
 *   <li><b>Rede:</b> os conectores no alcance; cada conector liga à rede o inventário em que está grudado.</li>
 *   <li><b>Entrada:</b> o jogador deixa itens aqui; os golems de lã levam para a prateleira que já tem
 *       aquele item, ou para a primeira com espaço (D60).</li>
 *   <li><b>Pedidos:</b> o jogador pede um item na lista; um golem de lã busca e deixa na <b>saída</b>.</li>
 *   <li><b>Crafting (D61):</b> o jogador desenha a receita na grade (sem gastar itens) e pede; os golems
 *       buscam os ingredientes, e a interface crafta e põe o resultado na saída.</li>
 * </ul>
 * Nada se teletransporta: tudo passa pelas mãos dos golems. Exceção: os inventários <b>encostados</b> na
 * interface, que ela mesma usa (veja {@link #directWork()}).
 *
 * <p><b>Serviços divididos:</b> cada golem que pega um serviço fica com uma <b>reserva</b>: a parte do
 * pedido, os itens do baú de origem e os itens da entrada que ele vai levar. Outro golem só pega o que
 * sobrou: dois golems nunca vão atrás da mesma coisa, e um pedido grande é dividido entre vários.
 * Entre os baús que têm o item, o golem vai no mais perto dele.
 *
 * <p><b>Desempenho:</b> sem crafting em andamento, a interface não faz nada a cada tick. Os golems parados
 * perguntam por serviço de vez em quando, e a lista só é contada com a tela aberta.
 */
public class StorageInterfaceBlockEntity extends BlockEntity implements MenuProvider {
    public static final int BUFFER_SLOTS = 9;
    public static final int PATTERN_SLOTS = 9;
    /** Onde os ingredientes de um crafting esperam (não aparece na tela). */
    public static final int CRAFT_BUFFER_SLOTS = 27;
    /** Altura de cruzeiro padrão: tantos blocos acima da interface. */
    public static final int DEFAULT_CRUISE_HEIGHT = 6;
    /** De quantos em quantos ticks o crafting confere se os ingredientes chegaram. */
    private static final int CRAFT_INTERVAL = 10;
    /** Quantos craftings por vez, no máximo, a cada conferida. */
    private static final int CRAFTS_PER_CHECK = 8;
    /** Uma rede incompleta (conector numa chunk descarregada) é remontada no máximo a cada tantos ticks. */
    private static final int NEIGHBOR_RETRY = 100;
    /** De quantos em quantos ticks as reservas de golems que sumiram são liberadas. */
    private static final int PRUNE_INTERVAL = 20;

    private final ItemStackHandler input = handler(BUFFER_SLOTS);
    private final ItemStackHandler output = handler(BUFFER_SLOTS);
    private final ItemStackHandler craftBuffer = handler(CRAFT_BUFFER_SLOTS);
    /** A receita desenhada na grade (só o desenho: 1 item de cada, nada é gasto). */
    private final ItemStackHandler pattern = new ItemStackHandler(PATTERN_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            updatePatternResult();
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }
    };
    /** O que a receita desenhada produz (só para mostrar). */
    private final ItemStackHandler patternResult = new ItemStackHandler(1);

    private final Set<BlockPos> connectors = new LinkedHashSet<>();
    private final Set<BlockPos> deliveryInterfaces = new LinkedHashSet<>();
    private final List<Request> requests = new ArrayList<>();
    @Nullable private CraftOrder craftOrder;
    @Nullable private Integer cruiseY;

    // Serviços em andamento, um por golem. Não é salvo: os golems guardam o próprio serviço e o
    // devolvem aqui quando voltam a trabalhar.
    private final Map<UUID, Job> assignments = new HashMap<>();
    private long lastPrune = Long.MIN_VALUE / 2;

    @Nullable private List<Neighbor> neighbors;
    private boolean neighborsIncomplete;
    private long neighborsBuiltAt;
    private final int tickOffset;

    /** Um item pedido e quanto ainda falta mandar buscar. {@code craft} = ingrediente do crafting. */
    private static final class Request {
        final ItemKey key;
        int remaining;
        final boolean craft;

        Request(ItemKey key, int remaining, boolean craft) {
            this.key = key;
            this.remaining = remaining;
            this.craft = craft;
        }
    }

    /** O crafting em andamento: a receita, o resultado e quantas vezes ainda falta craftar. */
    private static final class CraftOrder {
        final List<ItemStack> pattern;
        final ItemStack result;
        int crafts;
        @Nullable RecipeHolder<CraftingRecipe> recipe;
        /** O que cada espaço aceita (montado da receita; não é salvo, refaz ao carregar). */
        @Nullable List<Ingredient> slots;

        CraftOrder(List<ItemStack> pattern, ItemStack result, int crafts) {
            this.pattern = pattern;
            this.result = result;
            this.crafts = crafts;
        }
    }

    public enum Kind { FETCH, DEPOSIT }

    /**
     * Um serviço de golem de lã.
     *
     * @param item      buscar: o item e quanto; guardar: o que estava no espaço da entrada e quanto levar
     * @param connector buscar: por onde chegar no inventário de origem
     * @param inventory buscar: o inventário de origem
     * @param slot      guardar: o espaço da entrada
     * @param craft     buscar: é ingrediente do crafting (vai para a reserva do crafting, não para a saída)
     */
    public record Job(Kind kind, ItemStack item, @Nullable BlockPos connector, @Nullable BlockPos inventory,
                      int slot, boolean craft, @Nullable BlockPos deliveryPos) {
        public Job(Kind kind, ItemStack item, @Nullable BlockPos connector, @Nullable BlockPos inventory,
                   int slot, boolean craft) {
            this(kind, item, connector, inventory, slot, craft, null);
        }
    }

    /**
     * Um inventário da rede.
     *
     * @param connector por onde os golems chegam nele (a própria interface, se ele encosta nela)
     * @param filter    o filtro do conector (nulo = aceita tudo, prioridade 0)
     * @param direct    encosta na interface: ela mesma tira e guarda, sem golem
     */
    public record StoragePoint(BlockPos connector, BlockPos inventory, IItemHandler handler,
                               @Nullable StorageFilter filter, boolean direct) {
        public int priority() {
            return filter == null ? 0 : filter.priority();
        }

        public boolean accepts(ItemStack stack) {
            return filter == null || filter.accepts(stack);
        }
    }

    /** {@code owner}: o conector (nulo = inventário encostado na interface). */
    private record Neighbor(BlockPos connector, @Nullable ConnectorBlockEntity owner,
                            BlockCapabilityCache<IItemHandler, Direction> sided,
                            BlockCapabilityCache<IItemHandler, Direction> any) {}

    private record QueueKey(ItemKey key, boolean craft) {}

    public StorageInterfaceBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.STORAGE_INTERFACE.get(), pos, state);
        this.tickOffset = Math.floorMod(pos.hashCode(), CRAFT_INTERVAL);
    }

    private ItemStackHandler handler(int size) {
        return new ItemStackHandler(size) {
            @Override
            protected void onContentsChanged(int slot) {
                setChanged();
            }
        };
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

    public Set<BlockPos> getDeliveryInterfaces() {
        return Collections.unmodifiableSet(deliveryInterfaces);
    }

    public void addDeliveryInterface(BlockPos pos) {
        if (deliveryInterfaces.add(pos.immutable())) {
            setChanged();
        }
    }

    public void removeDeliveryInterface(BlockPos pos) {
        if (deliveryInterfaces.remove(pos)) {
            setChanged();
        }
    }

    /** Recém-colocada: adota os conectores e interfaces de entrega soltos no alcance. */
    public void adoptConnectors() {
        if (level == null || level.isClientSide) return;
        for (ConnectorBlockEntity connector : StorageNetworks.findInRange(level, worldPosition, ConnectorBlockEntity.class)) {
            if (connector.getInterface() == null) {
                addConnector(connector.getBlockPos());
                connector.setInterfacePos(worldPosition);
            }
        }
        for (DeliveryInterfaceBlockEntity delivery : StorageNetworks.findInRange(level, worldPosition, DeliveryInterfaceBlockEntity.class)) {
            if (delivery.getInterface() == null) {
                addDeliveryInterface(delivery.getBlockPos());
                delivery.setInterfacePos(worldPosition);
            }
        }
    }

    /** Quebrada: os conectores e interfaces de entrega procuram outra interface no alcance (ou ficam soltos). */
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
        for (BlockPos pos : List.copyOf(deliveryInterfaces)) {
            if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof DeliveryInterfaceBlockEntity delivery
                    && worldPosition.equals(delivery.getInterfacePos())) {
                delivery.setInterfacePos(null);
                delivery.linkToNearest(worldPosition);
            }
        }
        deliveryInterfaces.clear();
        neighbors = null;
    }

    private List<Neighbor> neighbors() {
        if (neighbors != null && !(neighborsIncomplete && level != null
                && level.getGameTime() - neighborsBuiltAt > NEIGHBOR_RETRY)) {
            return neighbors;
        }
        List<Neighbor> list = new ArrayList<>();
        neighborsIncomplete = false;
        if (level instanceof ServerLevel serverLevel) {
            neighborsBuiltAt = serverLevel.getGameTime();
            for (Iterator<BlockPos> it = connectors.iterator(); it.hasNext(); ) {
                BlockPos connector = it.next();
                if (!serverLevel.isLoaded(connector)) {
                    neighborsIncomplete = true;
                    continue;
                }
                if (!(serverLevel.getBlockEntity(connector) instanceof ConnectorBlockEntity owner)) {
                    it.remove(); // o conector sumiu
                    continue;
                }
                // Só o bloco em que o conector está grudado, perguntando pelo lado que encosta nele.
                BlockState state = serverLevel.getBlockState(connector);
                BlockPos attached = ConnectorBlock.attachedPos(state, connector);
                Direction face = state.hasProperty(ConnectorBlock.FACING) ? state.getValue(ConnectorBlock.FACING) : Direction.UP;
                list.add(new Neighbor(connector, owner,
                        BlockCapabilityCache.create(Capabilities.ItemHandler.BLOCK, serverLevel, attached, face),
                        BlockCapabilityCache.create(Capabilities.ItemHandler.BLOCK, serverLevel, attached, null)));
            }
            // Os blocos encostados na interface também entram (sem conector): ela mexe neles direto.
            for (Direction direction : Direction.values()) {
                BlockPos adjacent = worldPosition.relative(direction);
                list.add(new Neighbor(worldPosition, null,
                        BlockCapabilityCache.create(Capabilities.ItemHandler.BLOCK, serverLevel, adjacent, direction.getOpposite()),
                        BlockCapabilityCache.create(Capabilities.ItemHandler.BLOCK, serverLevel, adjacent, null)));
            }
        }
        neighbors = list;
        return list;
    }

    /**
     * Todos os inventários da rede, sem repetir (um baú com dois conectores conta uma vez; as duas
     * metades de um baú grande e os vários blocos das prateleiras também). Um inventário que também
     * encosta na interface fica marcado como direto (e usa o filtro do conector, se tiver um).
     */
    public List<StoragePoint> points() {
        List<StoragePoint> points = new ArrayList<>();
        if (level == null) return points;
        Map<BlockPos, Integer> seen = new HashMap<>();
        Map<IItemHandler, Integer> seenHandlers = new IdentityHashMap<>();
        for (Neighbor neighbor : neighbors()) {
            if (neighbor.owner() != null && neighbor.owner().isRemoved()) {
                neighbors = null; // o conector foi trocado: remonta na próxima vez
                continue;
            }
            BlockPos pos = neighbor.sided().pos();
            if (!level.isLoaded(pos)) continue;
            IItemHandler handler = neighbor.sided().getCapability();
            if (handler == null) handler = neighbor.any().getCapability();
            if (handler == null || !isStorage(pos)) continue;
            boolean direct = neighbor.owner() == null;
            BlockPos key = canonical(pos);
            Integer index = seen.get(key);
            if (index == null) index = seenHandlers.get(handler);
            if (index != null) {
                StoragePoint old = points.get(index);
                if (direct && !old.direct()) {
                    points.set(index, new StoragePoint(old.connector(), old.inventory(), old.handler(), old.filter(), true));
                }
                continue;
            }
            seen.put(key, points.size());
            seenHandlers.put(handler, points.size());
            StorageFilter filter = neighbor.owner() == null ? null : neighbor.owner().getFilter();
            points.add(new StoragePoint(direct ? worldPosition : neighbor.connector(), pos, handler, filter, direct));
        }
        return points;
    }

    /** Portos e blocos de estruturas que não guardam coisas (ex.: o Fornão) ficam de fora. */
    private boolean isStorage(BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof ConnectorBlockEntity || be instanceof StorageInterfaceBlockEntity) return false;
        if (be instanceof GolemPortBlockEntity port) return port.getController() instanceof ShelfBlockEntity;
        if (be instanceof StructurePartBlockEntity part) return part.getController() instanceof ShelfBlockEntity;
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

    /** Tudo o que a rede guarda (sem contar a entrada, a saída e a reserva do crafting). */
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

    /** Quantos itens pedidos para a saída ainda não chegaram (esperando + a caminho). */
    public int pendingCount() {
        int total = 0;
        for (Request request : requests) if (!request.craft) total += request.remaining;
        for (Job job : assignments.values()) if (job.kind() == Kind.FETCH && !job.craft()) total += job.item().getCount();
        return total;
    }

    /** Quanto deste item já foi pedido e ainda espera um golem. */
    private int requested(ItemKey key) {
        int total = 0;
        for (Request request : requests) if (request.key.equals(key)) total += request.remaining;
        return total;
    }

    private long available(ItemKey key) {
        long available = 0;
        for (StoragePoint point : points()) available += StorageUtil.count(point.handler(), key);
        return available - requested(key);
    }

    private void addRequest(ItemKey key, int amount, boolean craft) {
        if (amount <= 0) return;
        for (Request request : requests) {
            if (request.craft == craft && request.key.equals(key)) {
                request.remaining += amount;
                setChanged();
                return;
            }
        }
        requests.add(new Request(key, amount, craft));
        setChanged();
    }

    /**
     * O jogador pediu {@code amount} itens. Pede só o que existe na rede (descontando o que já foi pedido).
     * Devolve quantos foram pedidos de fato.
     */
    public int request(ItemStack item, int amount) {
        if (item.isEmpty() || amount <= 0) return 0;
        ItemKey key = ItemKey.of(item);
        int asked = (int) Math.min(amount, Math.max(0, available(key)));
        addRequest(key, asked, false);
        return asked;
    }

    /**
     * Quantos deste item estão nos inventários encostados na interface (os que ela atende sozinha,
     * sem golem).
     */
    public long availableDirect(ItemKey key) {
        long count = 0;
        for (StoragePoint point : points()) {
            if (point.direct()) count += StorageUtil.count(point.handler(), key);
        }
        return count;
    }

    /** Cancela uma linha da fila (o que já está com um golem termina a viagem). */
    public void cancel(int kind, ItemStack item) {
        if (kind == QueueEntry.CRAFT) {
            cancelCraft();
            return;
        }
        if (kind != QueueEntry.FETCH && kind != QueueEntry.INGREDIENT) return;
        boolean craft = kind == QueueEntry.INGREDIENT;
        requests.removeIf(request -> request.craft == craft && request.key.matches(item));
        setChanged();
    }

    public void cancelAll() {
        requests.clear();
        craftOrder = null;
        setChanged();
    }

    // ---------------------------------------------------------------- serviço dos golems de lã

    /**
     * Um golem de lã parado pede serviço. Primeiro os pedidos (buscar), depois a entrada (guardar).
     * O serviço fica reservado para ele. Devolve nulo se não há nada a fazer.
     *
     * @param from onde o golem está (entre os baús que têm o item, ele vai no mais perto)
     */
    @Nullable
    public Job claimJob(UUID golem, int capacity, Vec3 from) {
        pruneStaleWork();
        assignments.remove(golem);
        for (Iterator<Request> it = requests.iterator(); it.hasNext(); ) {
            Request request = it.next();
            int room = (request.craft ? room(craftBuffer, request.key) : room(output, request.key)) - inFlight(request.craft);
            if (room <= 0) continue;
            int amount = Math.min(Math.min(request.remaining, capacity), Math.min(room, request.key.stack().getMaxStackSize()));
            StoragePoint best = null;
            int bestAvailable = 0;
            double bestDistance = Double.MAX_VALUE;
            for (StoragePoint point : points()) {
                if (point.direct()) continue; // a interface mesma tira dos inventários encostados nela
                int there = StorageUtil.count(point.handler(), request.key) - reservedFrom(point.inventory(), request.key);
                if (there <= 0) continue;
                double distance = from.distanceToSqr(Vec3.atCenterOf(point.connector()));
                if (distance < bestDistance) {
                    best = point;
                    bestAvailable = there;
                    bestDistance = distance;
                }
            }
            if (best == null) continue;
            amount = Math.min(amount, bestAvailable);
            request.remaining -= amount;
            if (request.remaining <= 0) it.remove();
            Job job = new Job(Kind.FETCH, request.key.toStack(amount), best.connector(), best.inventory(), -1, request.craft);
            assignments.put(golem, job);
            setChanged();
            return job;
        }
        // Guardar: só o que ainda não foi reservado, e só se tiver para onde ir
        // (senão o golem iria e voltaria sem parar).
        for (int slot = 0; slot < BUFFER_SLOTS; slot++) {
            ItemStack stack = input.getStackInSlot(slot);
            int free = stack.getCount() - reservedSlot(slot);
            if (stack.isEmpty() || free <= 0) continue;
            int amount = Math.min(free, capacity);
            StoragePoint target = findDepositTarget(stack.copyWithCount(amount), Set.of());
            if (target == null || target.direct()) continue; // encostado na interface: ela mesma guarda
            Job job = new Job(Kind.DEPOSIT, stack.copyWithCount(amount), null, null, slot, false);
            assignments.put(golem, job);
            return job;
        }
        // Interfaces de Entrega remotas ligadas a esta rede (§8.6, D96):
        // 1) Abastece pedidos contínuos na Saída da Interface de Entrega;
        // 2) Recolhe itens da Entrada da Interface de Entrega para o armazenamento.
        if (level != null && !deliveryInterfaces.isEmpty()) {
            for (BlockPos dPos : deliveryInterfaces) {
                if (!level.isLoaded(dPos) || !(level.getBlockEntity(dPos) instanceof DeliveryInterfaceBlockEntity delivery)) {
                    continue;
                }
                int targetAmt = delivery.getTargetAmount();
                for (int rSlot = 0; rSlot < DeliveryInterfaceBlockEntity.REQUEST_SLOTS; rSlot++) {
                    ItemStack ghost = delivery.getRequests().getStackInSlot(rSlot);
                    if (ghost.isEmpty()) continue;
                    ItemKey key = ItemKey.of(ghost);
                    int have = StorageUtil.count(delivery.getOutput(), key) + inFlightToDelivery(dPos, key);
                    int need = targetAmt - have;
                    if (need <= 0) continue;
                    int outRoom = room(delivery.getOutput(), key);
                    if (outRoom <= 0) continue;
                    int amount = Math.min(Math.min(need, capacity), Math.min(outRoom, ghost.getMaxStackSize()));
                    StoragePoint best = null;
                    int bestAvailable = 0;
                    double bestDistance = Double.MAX_VALUE;
                    for (StoragePoint point : points()) {
                        int there = StorageUtil.count(point.handler(), key) - reservedFrom(point.inventory(), key);
                        if (there <= 0) continue;
                        double distance = from.distanceToSqr(Vec3.atCenterOf(point.connector()));
                        if (distance < bestDistance) {
                            best = point;
                            bestAvailable = there;
                            bestDistance = distance;
                        }
                    }
                    if (best == null) continue;
                    amount = Math.min(amount, bestAvailable);
                    Job job = new Job(Kind.FETCH, key.toStack(amount), best.connector(), best.inventory(), -1, false, dPos);
                    assignments.put(golem, job);
                    return job;
                }
                for (int slot = 0; slot < DeliveryInterfaceBlockEntity.BUFFER_SLOTS; slot++) {
                    ItemStack stack = delivery.getInput().getStackInSlot(slot);
                    int free = stack.getCount() - reservedDeliverySlot(dPos, slot);
                    if (stack.isEmpty() || free <= 0) continue;
                    int amount = Math.min(free, capacity);
                    StoragePoint target = findDepositTarget(stack.copyWithCount(amount), Set.of());
                    if (target == null) continue;
                    Job job = new Job(Kind.DEPOSIT, stack.copyWithCount(amount), null, null, slot, false, dPos);
                    assignments.put(golem, job);
                    return job;
                }
            }
        }
        return null;
    }

    /** O golem terminou (ou desistiu do) serviço: libera a reserva dele. */
    public void finishJob(UUID golem) {
        assignments.remove(golem);
    }

    public boolean hasJob(UUID golem) {
        return assignments.containsKey(golem);
    }

    /** Um golem voltou a trabalhar (o mundo foi recarregado) no meio de um serviço: refaz a reserva. */
    public void restoreJob(UUID golem, Job job) {
        assignments.put(golem, job);
    }

    /** Parte de um pedido não pôde ser buscada: volta para a fila. */
    public void returnToRequests(ItemStack item, int amount, boolean craft) {
        if (amount <= 0 || item.isEmpty()) return;
        if (craft && craftOrder == null) return; // o crafting foi cancelado
        addRequest(ItemKey.of(item), amount, craft);
    }

    /** Golems que sumiram (morreram, foram recolhidos, mudaram de rede) não seguram mais reservas. */
    private void pruneStaleWork() {
        if (!(level instanceof ServerLevel serverLevel)) return;
        // Uma vez por segundo basta (com muitos golems pedindo serviço, seria uma conta por golem).
        long now = serverLevel.getGameTime();
        if (now - lastPrune < PRUNE_INTERVAL) return;
        lastPrune = now;
        assignments.keySet().removeIf(id -> !(serverLevel.getEntity(id) instanceof WoolGolem golem && golem.isAlive()
                && worldPosition.equals(golem.getNetworkPos())));
    }

    /** Quanto já está a caminho da saída (ou da reserva do crafting) desta interface principal. */
    private int inFlight(boolean craft) {
        int total = 0;
        for (Job job : assignments.values()) {
            if (job.kind() == Kind.FETCH && job.craft() == craft && job.deliveryPos() == null) {
                total += job.item().getCount();
            }
        }
        return total;
    }

    /** Quanto deste item já está a caminho de uma Interface de Entrega específica. */
    private int inFlightToDelivery(BlockPos deliveryPos, ItemKey key) {
        int total = 0;
        for (Job job : assignments.values()) {
            if (job.kind() == Kind.FETCH && deliveryPos.equals(job.deliveryPos()) && key.matches(job.item())) {
                total += job.item().getCount();
            }
        }
        return total;
    }

    /** Quanto deste item, neste inventário, já está reservado para outros golems. */
    private int reservedFrom(BlockPos inventory, ItemKey key) {
        int total = 0;
        for (Job job : assignments.values()) {
            if (job.kind() == Kind.FETCH && inventory.equals(job.inventory()) && key.matches(job.item())) {
                total += job.item().getCount();
            }
        }
        return total;
    }

    /** Quanto deste espaço da entrada já tem golem para levar. */
    private int reservedSlot(int slot) {
        int total = 0;
        for (Job job : assignments.values()) {
            if (job.kind() == Kind.DEPOSIT && job.deliveryPos() == null && job.slot() == slot) {
                total += job.item().getCount();
            }
        }
        return total;
    }

    /** Quanto deste espaço da entrada de uma Interface de Entrega já tem golem para levar. */
    private int reservedDeliverySlot(BlockPos deliveryPos, int slot) {
        int total = 0;
        for (Job job : assignments.values()) {
            if (job.kind() == Kind.DEPOSIT && deliveryPos.equals(job.deliveryPos()) && job.slot() == slot) {
                total += job.item().getCount();
            }
        }
        return total;
    }

    private static int room(IItemHandler handler, ItemKey key) {
        int room = 0;
        for (int i = 0; i < handler.getSlots(); i++) {
            ItemStack stack = handler.getStackInSlot(i);
            if (stack.isEmpty()) room += key.stack().getMaxStackSize();
            else if (key.matches(stack)) room += Math.max(0, stack.getMaxStackSize() - stack.getCount());
        }
        return room;
    }

    /** Tira da entrada (do espaço reservado) até {@code max} itens para um golem levar. */
    public ItemStack takeFromInput(int slot, int max) {
        if (slot < 0 || slot >= BUFFER_SLOTS || max <= 0) return ItemStack.EMPTY;
        return input.extractItem(slot, max, false);
    }

    /**
     * Para onde guardar este item (D60): o inventário que já tem dele; se nenhum tiver, o primeiro com espaço.
     */
    @Nullable
    public StoragePoint findDepositTarget(ItemStack stack, Set<BlockPos> exclude) {
        if (stack.isEmpty()) return null;
        ItemKey key = ItemKey.of(stack);
        // A maior prioridade ganha; entre iguais, o que já tem o item; senão, o primeiro com espaço.
        StoragePoint best = null;
        int bestPriority = Integer.MIN_VALUE;
        boolean bestHasItem = false;
        for (StoragePoint point : points()) {
            if (exclude.contains(point.inventory()) || !point.accepts(stack)) continue;
            int priority = point.priority();
            if (best != null && (priority < bestPriority || (priority == bestPriority && bestHasItem))) continue;
            boolean fits = StorageUtil.insert(point.handler(), stack, true).getCount() < stack.getCount();
            if (!fits) continue;
            boolean hasItem = StorageUtil.count(point.handler(), key) > 0;
            if (best == null || priority > bestPriority || (hasItem && !bestHasItem)) {
                best = point;
                bestPriority = priority;
                bestHasItem = hasItem;
            }
        }
        return best;
    }

    /**
     * Um golem entrega o que buscou. Pedido: na saída. Ingrediente: na reserva do crafting (se o crafting
     * foi cancelado, na entrada, para ser guardado de volta). Devolve o que não coube.
     */
    public ItemStack deliver(ItemStack stack, boolean craft) {
        if (!craft) return StorageUtil.insert(output, stack, false);
        if (craftOrder == null) return StorageUtil.insert(input, stack, false);
        ItemStack rest = StorageUtil.insert(craftBuffer, stack, false);
        return rest.isEmpty() ? rest : StorageUtil.insert(input, rest, false);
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

    public ItemStackHandler getPattern() {
        return pattern;
    }

    public ItemStackHandler getPatternResult() {
        return patternResult;
    }

    // ---------------------------------------------------------------- crafting (D61)

    private List<ItemStack> patternList() {
        List<ItemStack> list = new ArrayList<>(PATTERN_SLOTS);
        for (int i = 0; i < PATTERN_SLOTS; i++) {
            ItemStack stack = pattern.getStackInSlot(i);
            list.add(stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1));
        }
        return list;
    }

    private Optional<RecipeHolder<CraftingRecipe>> findRecipe(List<ItemStack> items) {
        if (level == null || items.stream().allMatch(ItemStack::isEmpty)) return Optional.empty();
        return level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, CraftingInput.of(3, 3, items), level);
    }

    /** Recalcula o resultado mostrado ao lado da grade. */
    private void updatePatternResult() {
        if (level == null || level.isClientSide) return;
        List<ItemStack> items = patternList();
        ItemStack result = findRecipe(items)
                .map(holder -> holder.value().assemble(CraftingInput.of(3, 3, items), level.registryAccess()))
                .orElse(ItemStack.EMPTY);
        patternResult.setStackInSlot(0, result);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        updatePatternResult();
    }

    /** Põe um item no primeiro espaço livre da grade (clicar num item da lista na aba de crafting). */
    public void addToPattern(ItemStack item) {
        for (int i = 0; i < PATTERN_SLOTS; i++) {
            if (pattern.getStackInSlot(i).isEmpty()) {
                pattern.setStackInSlot(i, item.copyWithCount(1));
                return;
            }
        }
    }

    public void clearPattern() {
        for (int i = 0; i < PATTERN_SLOTS; i++) pattern.setStackInSlot(i, ItemStack.EMPTY);
    }

    /**
     * Pede {@code crafts} craftings da receita desenhada. Faz só o que os ingredientes da rede permitem.
     * Os golems buscam os ingredientes; a interface crafta quando eles chegam. Devolve a mensagem.
     */
    public Component orderCraft(int crafts) {
        List<ItemStack> items = patternList();
        Optional<RecipeHolder<CraftingRecipe>> recipe = findRecipe(items);
        if (recipe.isEmpty()) return Component.translatable("golemmancy.message.craft_no_recipe");
        if (craftOrder != null && !samePattern(craftOrder.pattern, items)) {
            return Component.translatable("golemmancy.message.craft_busy", craftOrder.result.getHoverName());
        }
        List<Ingredient> slots = slotIngredients(recipe.get().value(), items);
        Map<Ingredient, Integer> perCraft = perCraft(slots);
        Map<Ingredient, ItemStack> shown = shownItems(slots, items);
        Map<Ingredient, Map<ItemKey, Long>> variants = new IdentityHashMap<>();
        int possible = crafts;
        MutableComponent missing = Component.empty();
        for (Map.Entry<Ingredient, Integer> entry : perCraft.entrySet()) {
            Map<ItemKey, Long> found = networkMatching(entry.getKey());
            variants.put(entry.getKey(), found);
            long available = 0;
            for (long n : found.values()) available += n;
            int enough = (int) Math.max(0, Math.min(Integer.MAX_VALUE, available / entry.getValue()));
            if (enough < 1) {
                if (!missing.getSiblings().isEmpty()) missing.append(", ");
                missing.append(shown.get(entry.getKey()).getHoverName());
            }
            possible = Math.min(possible, enough);
        }
        // A reserva do crafting tem tamanho limitado.
        while (possible > 0 && stacksNeeded(perCraft, shown, possible) > CRAFT_BUFFER_SLOTS) possible--;
        if (possible <= 0) return Component.translatable("golemmancy.message.craft_missing", missing);

        // Cada espaço aceita qualquer item da receita (ex.: qualquer tábua): pede primeiro o que a rede tem mais.
        boolean direct = true;
        for (Map.Entry<Ingredient, Integer> entry : perCraft.entrySet()) {
            int left = entry.getValue() * possible;
            List<Map.Entry<ItemKey, Long>> options = new ArrayList<>(variants.get(entry.getKey()).entrySet());
            options.sort((x, y) -> Long.compare(y.getValue(), x.getValue()));
            for (Map.Entry<ItemKey, Long> option : options) {
                if (left <= 0) break;
                int take = (int) Math.min(left, option.getValue());
                addRequest(option.getKey(), take, true);
                if (availableDirect(option.getKey()) < take) direct = false;
                left -= take;
            }
        }
        ItemStack result = patternResult.getStackInSlot(0).copy();
        if (craftOrder == null) {
            craftOrder = new CraftOrder(items, result, possible);
            craftOrder.recipe = recipe.get();
            craftOrder.slots = slots;
        } else {
            craftOrder.crafts += possible;
        }
        setChanged();
        // Todos os ingredientes estão encostados na interface: nenhum golem precisa buscar.
        return Component.translatable(direct ? "golemmancy.message.craft_ordered_direct" : "golemmancy.message.craft_ordered",
                possible, result.getHoverName());
    }

    /**
     * O que cada espaço da grade aceita: o ingrediente da receita que aceita o item desenhado ali. Se mais de
     * um aceita, fica o mais restrito (menos opções), para não trocar um item por outro que a receita recusaria.
     */
    static List<Ingredient> slotIngredients(CraftingRecipe recipe, List<ItemStack> pattern) {
        List<Ingredient> out = new ArrayList<>(pattern.size());
        for (ItemStack stack : pattern) {
            if (stack.isEmpty()) {
                out.add(Ingredient.EMPTY);
                continue;
            }
            Ingredient best = null;
            for (Ingredient ing : recipe.getIngredients()) {
                if (ing.isEmpty() || !ing.test(stack)) continue;
                if (best == null || ing.getItems().length < best.getItems().length) best = ing;
            }
            out.add(best != null ? best : Ingredient.of(stack));
        }
        return out;
    }

    /** Quantos de cada ingrediente um crafting gasta (espaços com o mesmo ingrediente somam). */
    private static Map<Ingredient, Integer> perCraft(List<Ingredient> slots) {
        Map<Ingredient, Integer> perCraft = new IdentityHashMap<>();
        for (Ingredient ing : slots) if (!ing.isEmpty()) perCraft.merge(ing, 1, Integer::sum);
        return perCraft;
    }

    /** O item desenhado na grade para cada ingrediente (para nomes e tamanho de pilha). */
    private static Map<Ingredient, ItemStack> shownItems(List<Ingredient> slots, List<ItemStack> pattern) {
        Map<Ingredient, ItemStack> shown = new IdentityHashMap<>();
        for (int i = 0; i < slots.size(); i++) if (!slots.get(i).isEmpty()) shown.putIfAbsent(slots.get(i), pattern.get(i));
        return shown;
    }

    /** Itens da rede que servem para o ingrediente, com quanto há de cada (descontando o já pedido). */
    private Map<ItemKey, Long> networkMatching(Ingredient ing) {
        Map<ItemKey, Long> found = new LinkedHashMap<>();
        for (StoragePoint point : points()) {
            IItemHandler handler = point.handler();
            for (int i = 0; i < handler.getSlots(); i++) {
                ItemStack stack = handler.getStackInSlot(i);
                if (!stack.isEmpty() && ing.test(stack)) found.merge(ItemKey.of(stack), (long) stack.getCount(), Long::sum);
            }
        }
        found.replaceAll((key, n) -> Math.max(0, n - requested(key)));
        found.values().removeIf(n -> n <= 0);
        return found;
    }

    private static int stacksNeeded(Map<Ingredient, Integer> perCraft, Map<Ingredient, ItemStack> shown, int crafts) {
        int stacks = 0;
        for (Map.Entry<Ingredient, Integer> entry : perCraft.entrySet()) {
            int max = Math.max(1, shown.get(entry.getKey()).getMaxStackSize());
            stacks += (entry.getValue() * crafts + max - 1) / max;
        }
        return stacks;
    }

    private static boolean samePattern(List<ItemStack> a, List<ItemStack> b) {
        for (int i = 0; i < PATTERN_SLOTS; i++) {
            if (!ItemStack.isSameItemSameComponents(a.get(i), b.get(i))) return false;
        }
        return true;
    }

    public void cancelCraft() {
        craftOrder = null;
        requests.removeIf(request -> request.craft);
        setChanged();
    }

    /** Tick do servidor: só faz algo com um crafting em andamento (ou ingredientes sobrando). */
    public static void serverTick(Level level, BlockPos pos, BlockState state, StorageInterfaceBlockEntity network) {
        if ((level.getGameTime() + network.tickOffset) % CRAFT_INTERVAL != 0) return;
        network.directWork();
        if (network.craftOrder != null) {
            for (int i = 0; i < CRAFTS_PER_CHECK && network.craftOrder != null && network.craftOnce(); i++) {
                if (network.craftOrder.crafts <= 0) network.cancelCraft();
            }
        } else {
            network.flushCraftBuffer();
        }
    }

    // ---------------------------------------------------------------- inventários encostados

    /**
     * Inventários encostados na interface não precisam de golem: ela mesma atende os pedidos com o que
     * eles têm e guarda neles a entrada (quando são o melhor lugar, pelas prioridades e filtros).
     * Sem pedidos e com a entrada vazia, não faz nada.
     */
    private void directWork() {
        if (requests.isEmpty() && isEmpty(input)) return;
        List<StoragePoint> direct = new ArrayList<>();
        for (StoragePoint point : points()) if (point.direct()) direct.add(point);
        if (direct.isEmpty()) return;
        boolean changed = false;
        for (Iterator<Request> it = requests.iterator(); it.hasNext(); ) {
            Request request = it.next();
            ItemStackHandler destination = request.craft ? (craftOrder == null ? null : craftBuffer) : output;
            if (destination == null) continue;
            int want = Math.min(request.remaining, room(destination, request.key));
            for (StoragePoint point : direct) {
                while (want > 0) {
                    ItemStack got = StorageUtil.extract(point.handler(), request.key, want, false);
                    if (got.isEmpty()) break;
                    ItemStack rest = StorageUtil.insert(destination, got, false);
                    int moved = got.getCount() - rest.getCount();
                    if (!rest.isEmpty()) StorageUtil.insert(point.handler(), rest, false);
                    want -= moved;
                    request.remaining -= moved;
                    changed |= moved > 0;
                    if (moved == 0) break;
                }
            }
            if (request.remaining <= 0) it.remove();
        }
        for (int slot = 0; slot < BUFFER_SLOTS; slot++) {
            ItemStack stack = input.getStackInSlot(slot);
            int free = stack.getCount() - reservedSlot(slot);
            if (stack.isEmpty() || free <= 0) continue;
            StoragePoint target = findDepositTarget(stack.copyWithCount(free), Set.of());
            if (target == null || !target.direct()) continue;
            ItemStack moving = input.extractItem(slot, free, false);
            ItemStack rest = StorageUtil.insert(target.handler(), moving, false);
            if (!rest.isEmpty()) {
                rest = input.insertItem(slot, rest, false);
                if (!rest.isEmpty()) StorageUtil.insert(input, rest, false);
            }
            changed = true;
        }
        if (changed) setChanged();
    }

    private static boolean isEmpty(IItemHandler handler) {
        for (int i = 0; i < handler.getSlots(); i++) if (!handler.getStackInSlot(i).isEmpty()) return false;
        return true;
    }

    /** Crafta uma vez, se os ingredientes já chegaram e a saída tem espaço. */
    private boolean craftOnce() {
        CraftOrder order = craftOrder;
        if (order == null || level == null) return false;
        if (order.recipe == null) {
            order.recipe = findRecipe(order.pattern).orElse(null);
            if (order.recipe == null) {
                cancelCraft();
                return false;
            }
        }
        if (order.slots == null) order.slots = slotIngredients(order.recipe.value(), order.pattern);
        // Monta a grade com o que chegou na reserva: cada espaço pega um item que o ingrediente aceita
        // (as tábuas podem vir misturadas).
        List<ItemStack> grid = new ArrayList<>(PATTERN_SLOTS);
        int[] used = new int[CRAFT_BUFFER_SLOTS];
        int[] from = new int[PATTERN_SLOTS];
        for (int i = 0; i < PATTERN_SLOTS; i++) {
            Ingredient ing = i < order.slots.size() ? order.slots.get(i) : Ingredient.EMPTY;
            from[i] = -1;
            if (ing.isEmpty()) {
                grid.add(ItemStack.EMPTY);
                continue;
            }
            for (int b = 0; b < CRAFT_BUFFER_SLOTS && from[i] < 0; b++) {
                ItemStack have = craftBuffer.getStackInSlot(b);
                if (have.getCount() - used[b] > 0 && ing.test(have)) {
                    used[b]++;
                    from[i] = b;
                }
            }
            if (from[i] < 0) return false;
            grid.add(craftBuffer.getStackInSlot(from[i]).copyWithCount(1));
        }
        CraftingInput craftInput = CraftingInput.of(3, 3, grid);
        if (!order.recipe.value().matches(craftInput, level)) return false;
        ItemStack result = order.recipe.value().assemble(craftInput, level.registryAccess());
        if (result.isEmpty() || !StorageUtil.insert(output, result, true).isEmpty()) return false;
        NonNullList<ItemStack> remaining = order.recipe.value().getRemainingItems(craftInput);

        for (int b = 0; b < CRAFT_BUFFER_SLOTS; b++) if (used[b] > 0) craftBuffer.extractItem(b, used[b], false);
        StorageUtil.insert(output, result, false);
        // O que sobra da receita (ex.: baldes vazios) vai para a entrada, para ser guardado.
        for (ItemStack leftover : remaining) {
            if (leftover.isEmpty()) continue;
            ItemStack rest = StorageUtil.insert(input, leftover, false);
            if (!rest.isEmpty()) rest = StorageUtil.insert(output, rest, false);
            if (!rest.isEmpty()) {
                Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY() + 1, worldPosition.getZ(), rest);
            }
        }
        order.crafts--;
        setChanged();
        return true;
    }

    /** Sem crafting: ingredientes que sobraram voltam para a entrada (e daí para as prateleiras). */
    private void flushCraftBuffer() {
        for (int i = 0; i < CRAFT_BUFFER_SLOTS; i++) {
            ItemStack stack = craftBuffer.getStackInSlot(i);
            if (stack.isEmpty()) continue;
            craftBuffer.setStackInSlot(i, StorageUtil.insert(input, stack, false));
        }
    }

    // ---------------------------------------------------------------- fila (para a tela)

    /** A fila: o crafting, os pedidos (com quanto espera e quanto está a caminho) e o que está sendo guardado. */
    public List<QueueEntry> queue() {
        List<QueueEntry> list = new ArrayList<>();
        if (craftOrder != null) {
            int golems = 0;
            for (Job job : assignments.values()) if (job.kind() == Kind.FETCH && job.craft()) golems++;
            list.add(new QueueEntry(QueueEntry.CRAFT, craftOrder.result, craftOrder.crafts, 0, golems));
        }
        Map<QueueKey, int[]> fetches = new LinkedHashMap<>();
        for (Request request : requests) {
            fetches.computeIfAbsent(new QueueKey(request.key, request.craft), k -> new int[3])[0] += request.remaining;
        }
        for (Job job : assignments.values()) {
            if (job.kind() != Kind.FETCH || job.item().isEmpty()) continue;
            int[] counts = fetches.computeIfAbsent(new QueueKey(ItemKey.of(job.item()), job.craft()), k -> new int[3]);
            counts[1] += job.item().getCount();
            counts[2]++;
        }
        fetches.forEach((key, counts) -> list.add(new QueueEntry(key.craft() ? QueueEntry.INGREDIENT : QueueEntry.FETCH,
                key.key().stack(), counts[0], counts[1], counts[2])));

        Map<ItemKey, int[]> deposits = new LinkedHashMap<>();
        for (int slot = 0; slot < BUFFER_SLOTS; slot++) {
            ItemStack stack = input.getStackInSlot(slot);
            if (stack.isEmpty()) continue;
            deposits.computeIfAbsent(ItemKey.of(stack), k -> new int[3])[0] += Math.max(0, stack.getCount() - reservedSlot(slot));
        }
        for (Job job : assignments.values()) {
            if (job.kind() != Kind.DEPOSIT || job.item().isEmpty()) continue;
            int[] counts = deposits.computeIfAbsent(ItemKey.of(job.item()), k -> new int[3]);
            counts[1] += job.item().getCount();
            counts[2]++;
        }
        deposits.forEach((key, counts) -> list.add(new QueueEntry(QueueEntry.DEPOSIT, key.stack(), counts[0], counts[1], counts[2])));
        return list;
    }

    public void dropContents() {
        if (level == null) return;
        for (ItemStackHandler handler : List.of(input, output, craftBuffer)) {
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
        tag.put("CraftBuffer", craftBuffer.serializeNBT(registries));
        tag.put("Pattern", pattern.serializeNBT(registries));
        ListTag list = new ListTag();
        for (BlockPos pos : connectors) list.add(LongTag.valueOf(pos.asLong()));
        tag.put("Connectors", list);
        ListTag delList = new ListTag();
        for (BlockPos pos : deliveryInterfaces) delList.add(LongTag.valueOf(pos.asLong()));
        tag.put("DeliveryInterfaces", delList);
        ListTag requestList = new ListTag();
        for (Request request : requests) {
            CompoundTag entry = new CompoundTag();
            entry.put("Item", request.key.stack().save(registries));
            entry.putInt("Remaining", request.remaining);
            if (request.craft) entry.putBoolean("Craft", true);
            requestList.add(entry);
        }
        tag.put("Requests", requestList);
        if (craftOrder != null) {
            CompoundTag order = new CompoundTag();
            ListTag patternTag = new ListTag();
            for (ItemStack stack : craftOrder.pattern) patternTag.add(stack.saveOptional(registries));
            order.put("Pattern", patternTag);
            order.put("Result", craftOrder.result.saveOptional(registries));
            order.putInt("Crafts", craftOrder.crafts);
            tag.put("CraftOrder", order);
        }
        if (cruiseY != null) tag.putInt("CruiseY", cruiseY);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Input")) input.deserializeNBT(registries, tag.getCompound("Input"));
        if (tag.contains("Output")) output.deserializeNBT(registries, tag.getCompound("Output"));
        if (tag.contains("CraftBuffer")) craftBuffer.deserializeNBT(registries, tag.getCompound("CraftBuffer"));
        if (tag.contains("Pattern")) pattern.deserializeNBT(registries, tag.getCompound("Pattern"));
        connectors.clear();
        for (Tag entry : tag.getList("Connectors", Tag.TAG_LONG)) connectors.add(BlockPos.of(((LongTag) entry).getAsLong()));
        deliveryInterfaces.clear();
        for (Tag entry : tag.getList("DeliveryInterfaces", Tag.TAG_LONG)) deliveryInterfaces.add(BlockPos.of(((LongTag) entry).getAsLong()));
        requests.clear();
        ListTag requestList = tag.getList("Requests", Tag.TAG_COMPOUND);
        for (int i = 0; i < requestList.size(); i++) {
            CompoundTag entry = requestList.getCompound(i);
            ItemStack item = ItemStack.parseOptional(registries, entry.getCompound("Item"));
            int remaining = entry.getInt("Remaining");
            if (!item.isEmpty() && remaining > 0) requests.add(new Request(ItemKey.of(item), remaining, entry.getBoolean("Craft")));
        }
        craftOrder = null;
        if (tag.contains("CraftOrder")) {
            CompoundTag order = tag.getCompound("CraftOrder");
            ListTag patternTag = order.getList("Pattern", Tag.TAG_COMPOUND);
            List<ItemStack> items = new ArrayList<>(PATTERN_SLOTS);
            for (int i = 0; i < PATTERN_SLOTS; i++) {
                items.add(i < patternTag.size() ? ItemStack.parseOptional(registries, patternTag.getCompound(i)) : ItemStack.EMPTY);
            }
            int crafts = order.getInt("Crafts");
            if (crafts > 0) craftOrder = new CraftOrder(items, ItemStack.parseOptional(registries, order.getCompound("Result")), crafts);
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
