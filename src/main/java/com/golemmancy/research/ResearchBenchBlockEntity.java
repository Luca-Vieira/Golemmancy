package com.golemmancy.research;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.annotation.Nullable;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.registry.ModBlockEntities;
import com.golemmancy.registry.ModItems;
import com.golemmancy.structure.StationControllerBlockEntity;
import com.golemmancy.structure.StationStatus;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Bancada de Pesquisa (§11.1), estrutura 2×1 (Bancada + Estante de livros; forma nos dados).
 * <ul>
 *   <li><b>Fila:</b> o jogador escolhe no grafo da tela até {@link #QUEUE_MAX} projetos. A Bancada pesquisa o
 *       primeiro e passa sozinha ao próximo. Pôr um projeto travado na fila põe antes o que falta para ele.</li>
 *   <li><b>Só golems:</b> as amostras e o suco só entram pelos golems (o jogador não põe nada). A Bancada
 *       guarda quanto já chegou de cada amostra (contadores, sem limite de pilha).</li>
 *   <li><b>A barra só anda com um golem pesquisando:</b> golem com Pena e Tinteiro do ramo ao lado.</li>
 *   <li><b>Minigame (D102):</b> o projeto marcado com {@code "minigame"} nos dados só começa depois que o
 *       jogador liga o circuito; daí em diante também é o golem quem pesquisa.</li>
 * </ul>
 */
public class ResearchBenchBlockEntity extends StationControllerBlockEntity implements MenuProvider {
    public static final int QUEUE_MAX = 5;
    public static final int MAX_SAMPLES = 4;
    private static final int RESEARCHER_SCAN_INTERVAL = 20;
    /** Tanque de suco da Bancada (as pesquisas pedem até 2.000 mB). */
    public static final int TANK_CAPACITY = 4000;

    public static final int DATA_NODE = 0;
    public static final int DATA_PROGRESS = 1;
    public static final int DATA_TOTAL = 2;
    public static final int DATA_STATE = 3;
    public static final int DATA_JUICE = 4;
    /** Minigame: 4 números com as casas do painel e 1 com entrada/saída. */
    public static final int DATA_PUZZLE_ROW0 = 5;
    public static final int DATA_PUZZLE_META = 9;
    /** Fila: índice do projeto + 1 (0 = vazio). */
    public static final int DATA_QUEUE0 = 10;
    /** Quanto já chegou de cada amostra do 1º da fila. */
    public static final int DATA_DELIVERED0 = DATA_QUEUE0 + QUEUE_MAX;
    public static final int DATA_COUNT = DATA_DELIVERED0 + MAX_SAMPLES;

    public static final int STATE_SELECT = 0;
    public static final int STATE_LOCKED = 1;
    public static final int STATE_DONE = 2;
    public static final int STATE_NEED_SAMPLES = 3;
    /** Amostras prontas: esperando um golem pesquisador ao lado. */
    public static final int STATE_READY = 4;
    public static final int STATE_GOLEM_WORKING = 5;
    /** Projeto com minigame: o jogador precisa ligar o circuito antes de o golem começar. */
    public static final int STATE_PUZZLE = 6;

    private final List<String> queue = new ArrayList<>();
    /** Amostras entregues, por projeto (o que chegou fica guardado mesmo trocando a fila). */
    private final Map<String, int[]> delivered = new HashMap<>();
    /** Projetos com minigame cujo circuito já foi ligado nesta Bancada. */
    private final Set<String> puzzlesSolved = new HashSet<>();
    private final IItemHandler portHandler = new SamplePortHandler();
    private final net.neoforged.neoforge.fluids.capability.templates.FluidTank tank =
            new net.neoforged.neoforge.fluids.capability.templates.FluidTank(TANK_CAPACITY,
                    fs -> fs.getFluid().isSame(com.golemmancy.registry.ModFluids.JUICE.get())) {
                @Override
                protected void onContentsChanged() {
                    setChanged();
                }
            };
    /** O que os golems com tanque enxergam: só entra suco, nada sai (cheio = recusa). */
    private final net.neoforged.neoforge.fluids.capability.IFluidHandler fillOnly =
            new net.neoforged.neoforge.fluids.capability.IFluidHandler() {
                @Override
                public int getTanks() {
                    return 1;
                }

                @Override
                public net.neoforged.neoforge.fluids.FluidStack getFluidInTank(int t) {
                    return tank.getFluid();
                }

                @Override
                public int getTankCapacity(int t) {
                    return TANK_CAPACITY;
                }

                @Override
                public boolean isFluidValid(int t, net.neoforged.neoforge.fluids.FluidStack stack) {
                    return tank.isFluidValid(stack);
                }

                @Override
                public int fill(net.neoforged.neoforge.fluids.FluidStack resource, FluidAction action) {
                    return tank.fill(resource, action);
                }

                @Override
                public net.neoforged.neoforge.fluids.FluidStack drain(net.neoforged.neoforge.fluids.FluidStack resource, FluidAction action) {
                    return net.neoforged.neoforge.fluids.FluidStack.EMPTY;
                }

                @Override
                public net.neoforged.neoforge.fluids.FluidStack drain(int maxDrain, FluidAction action) {
                    return net.neoforged.neoforge.fluids.FluidStack.EMPTY;
                }
            };

    private int progress;
    /** Projeto ao qual {@link #progress} pertence (trocou o 1º da fila, a barra recomeça). */
    private String progressFor = "";
    private int uiState = STATE_SELECT;
    private int scanCooldown;
    private boolean hasResearcherNearby;
    @Nullable
    private CircuitPuzzle puzzle;
    private String puzzleFor = "";

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            ResearchNodes.Node node = getSelectedNode();
            if (index >= DATA_QUEUE0 && index < DATA_QUEUE0 + QUEUE_MAX) {
                int i = index - DATA_QUEUE0;
                return i < queue.size() ? ResearchNodes.indexOf(queue.get(i)) + 1 : 0;
            }
            if (index >= DATA_DELIVERED0 && index < DATA_DELIVERED0 + MAX_SAMPLES) {
                if (node == null) return 0;
                int[] got = delivered.get(node.id());
                int i = index - DATA_DELIVERED0;
                return got != null && i < got.length ? got[i] : 0;
            }
            return switch (index) {
                case DATA_NODE -> node == null ? -1 : ResearchNodes.indexOf(node.id());
                case DATA_PROGRESS -> progress;
                case DATA_TOTAL -> node == null ? 100 : workTicks(node);
                case DATA_STATE -> uiState;
                case DATA_JUICE -> tank.getFluidAmount();
                case DATA_PUZZLE_ROW0, DATA_PUZZLE_ROW0 + 1, DATA_PUZZLE_ROW0 + 2, DATA_PUZZLE_ROW0 + 3 ->
                        puzzle == null ? 0 : puzzle.packRow(index - DATA_PUZZLE_ROW0);
                case DATA_PUZZLE_META -> puzzle == null ? 0 : puzzle.packMeta();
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

    public ResearchBenchBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.RESEARCH_BENCH.get(), pos, state);
    }

    @Override
    public boolean needsOperator() {
        return false;
    }

    public net.neoforged.neoforge.fluids.capability.IFluidHandler getFluidHandler() {
        return fillOnly;
    }

    @Override
    public net.neoforged.neoforge.fluids.capability.IFluidHandler getPortFluidHandler() {
        return fillOnly;
    }

    @Override
    public IItemHandler getPortItemHandler() {
        return portHandler;
    }

    public int getJuice() {
        return tank.getFluidAmount();
    }

    public ContainerData getData() {
        return data;
    }

    public List<String> getQueue() {
        return List.copyOf(queue);
    }

    /** Quanto já chegou da amostra {@code i} do projeto. */
    public int getDelivered(String nodeId, int i) {
        int[] got = delivered.get(nodeId);
        return got != null && i >= 0 && i < got.length ? got[i] : 0;
    }

    /** O projeto que está sendo pesquisado agora (o 1º da fila). */
    @Nullable
    public ResearchNodes.Node getSelectedNode() {
        return queue.isEmpty() ? null : ResearchNodes.byId(queue.getFirst());
    }

    // ---------------------------------------------------------------- fila

    /**
     * Clique num nó do grafo: tira da fila se já está nela; senão põe no fim, junto com o que falta antes
     * dele (na ordem certa). Recusa se passar de {@link #QUEUE_MAX} ou se o projeto já foi feito.
     */
    public boolean toggleQueue(int nodeIndex) {
        ResearchNodes.Node node = ResearchNodes.byIndex(nodeIndex);
        if (node == null || !(level instanceof ServerLevel serverLevel)) return false;
        if (queue.remove(node.id())) {
            setChanged();
            return true;
        }
        Set<String> completed = ResearchSavedData.get(serverLevel).getCompleted();
        if (completed.contains(node.id())) return false;
        List<String> chain = new ArrayList<>();
        collectMissing(node, completed, chain, new HashSet<>());
        if (queue.size() + chain.size() > QUEUE_MAX) return false;
        queue.addAll(chain);
        setChanged();
        return true;
    }

    /** O que falta (pré-requisitos ainda não feitos nem na fila), antes, e o próprio projeto, depois. */
    private void collectMissing(ResearchNodes.Node node, Set<String> completed, List<String> out, Set<String> seen) {
        if (!seen.add(node.id())) return;
        for (String pre : node.prereqs()) {
            ResearchNodes.Node p = ResearchNodes.byId(pre);
            if (p != null && !completed.contains(pre) && !queue.contains(pre)) collectMissing(p, completed, out, seen);
        }
        if (!out.contains(node.id()) && !queue.contains(node.id())) out.add(node.id());
    }

    /** Para os testes e comandos: a fila passa a ser só este projeto. */
    public void selectNodeById(String id) {
        if (ResearchNodes.byId(id) == null) return;
        queue.clear();
        queue.add(id);
        setChanged();
    }

    // ---------------------------------------------------------------- minigame

    /** Um clique numa casa do painel (gira 90°). Circuito ligado = o projeto pode começar. */
    public boolean rotatePuzzleTile(@Nullable Player player, int cell) {
        if (!(level instanceof ServerLevel serverLevel) || puzzle == null || !isFormed()) return false;
        ResearchNodes.Node node = getSelectedNode();
        if (node == null || !node.minigame() || !node.id().equals(puzzleFor) || puzzlesSolved.contains(node.id())) return false;
        puzzle.rotate(cell);
        serverLevel.playSound(null, worldPosition, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.3F, 1.6F);
        if (puzzle.isSolved()) {
            puzzlesSolved.add(node.id());
            serverLevel.playSound(null, worldPosition, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.5F, 1.6F);
        }
        setChanged();
        return true;
    }

    @Nullable
    public CircuitPuzzle getPuzzle() {
        return puzzle;
    }

    public boolean isPuzzleSolved(String nodeId) {
        return puzzlesSolved.contains(nodeId);
    }

    // ---------------------------------------------------------------- trabalho

    /** Montada: anda a pesquisa e acende (o livro vira as páginas) enquanto um golem pesquisa. */
    @Override
    protected StationStatus work() {
        if (!(level instanceof ServerLevel serverLevel)) return StationStatus.READY;
        researchTick(serverLevel);
        boolean busy = uiState == STATE_GOLEM_WORKING;
        setLit(busy);
        return busy ? StationStatus.WORKING : StationStatus.READY;
    }

    private void researchTick(ServerLevel serverLevel) {
        ResearchSavedData saved = ResearchSavedData.get(serverLevel);
        Set<String> completed = saved.getCompleted();
        // Projetos que já foram feitos (aqui ou em outra Bancada) saem da fila.
        if (queue.removeIf(id -> completed.contains(id) || ResearchNodes.byId(id) == null)) setChanged();
        ResearchNodes.Node node = getSelectedNode();
        if (node == null) {
            uiState = STATE_SELECT;
            progress = 0;
            return;
        }
        if (!node.id().equals(progressFor)) {
            progressFor = node.id();
            progress = 0;
        }
        if (!node.isUnlockedBy(completed)) {
            uiState = STATE_LOCKED;
            return;
        }
        if (node.minigame() && !puzzlesSolved.contains(node.id())) {
            if (puzzle == null || !node.id().equals(puzzleFor)) {
                puzzle = CircuitPuzzle.generate(serverLevel.random);
                puzzleFor = node.id();
                setChanged();
            }
            uiState = STATE_PUZZLE;
            return;
        }
        if (!hasAllSamples(node)) {
            uiState = STATE_NEED_SAMPLES;
            return;
        }
        if (--scanCooldown <= 0) {
            scanCooldown = RESEARCHER_SCAN_INTERVAL;
            hasResearcherNearby = findResearcher(serverLevel, node.branch()) != null;
        }
        if (!hasResearcherNearby) {
            uiState = STATE_READY;
            return;
        }
        uiState = STATE_GOLEM_WORKING;
        progress++;
        if (progress >= workTicks(node)) finishResearch(serverLevel, saved, node);
    }

    @Nullable
    private BaseGolem findResearcher(ServerLevel serverLevel, ResearchNodes.Branch branch) {
        AABB box = new AABB(worldPosition).inflate(3.5);
        List<BaseGolem> nearby = serverLevel.getEntitiesOfClass(BaseGolem.class, box,
                g -> g.isAlive() && g.hasBrain() && !g.isWoundDown()
                        && g.getPart(PartSlot.ARMS_INDEX).is(ModItems.QUILL_AND_INK.get())
                        && branch.matchesGolem(g));
        return nearby.isEmpty() ? null : nearby.getFirst();
    }

    private void finishResearch(ServerLevel serverLevel, ResearchSavedData saved, ResearchNodes.Node node) {
        if (node.juiceMb() > 0) tank.drain(node.juiceMb(), net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
        int[] got = delivered.remove(node.id());
        // O que passou do pedido (só acontece com Bancadas antigas) continua guardado para devolver.
        if (got != null) {
            List<ResearchNodes.Sample> samples = node.samples();
            for (int i = 0; i < got.length && i < samples.size(); i++) got[i] = Math.max(0, got[i] - samples.get(i).count());
            for (int v : got) {
                if (v > 0) {
                    delivered.put(node.id(), got);
                    break;
                }
            }
        }
        queue.remove(node.id());
        progress = 0;
        progressFor = "";
        saved.complete(serverLevel.getServer(), node.id());
        serverLevel.playSound(null, worldPosition, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.8F, 1.2F);
        Component msg = Component.translatable("golemmancy.message.research_completed", node.title())
                .withStyle(ChatFormatting.GREEN);
        for (Player p : serverLevel.players()) {
            if (p.distanceToSqr(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ()) < 64 * 64) {
                p.sendSystemMessage(msg);
            }
        }
        setChanged();
    }

    private boolean hasAllSamples(ResearchNodes.Node node) {
        List<ResearchNodes.Sample> samples = node.samples();
        for (int i = 0; i < samples.size(); i++) {
            if (getDelivered(node.id(), i) < samples.get(i).count()) return false;
        }
        return tank.getFluidAmount() >= node.juiceMb();
    }

    /** Desmontou ou quebrou: devolve ao mundo as amostras guardadas (nada some). */
    @Override
    public void dropContents() {
        if (level == null) return;
        for (Map.Entry<String, int[]> e : delivered.entrySet()) {
            ResearchNodes.Node node = ResearchNodes.byId(e.getKey());
            if (node == null) continue;
            for (int i = 0; i < e.getValue().length && i < node.samples().size(); i++) {
                int left = e.getValue()[i];
                ItemStack proto = node.samples().get(i).asStack();
                int max = Math.max(1, proto.getMaxStackSize());
                while (left > 0) {
                    int n = Math.min(left, max);
                    Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
                            proto.copyWithCount(n));
                    left -= n;
                }
            }
        }
        delivered.clear();
        setChanged();
    }

    @Override
    public Component getDisplayName() {
        return getBlockState().getBlock().getName();
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new ResearchBenchMenu(containerId, inventory, this);
    }

    // ---------------------------------------------------------------- salvar

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Tank", tank.writeToNBT(registries, new CompoundTag()));
        ListTag q = new ListTag();
        for (String id : queue) q.add(StringTag.valueOf(id));
        tag.put("Queue", q);
        CompoundTag got = new CompoundTag();
        delivered.forEach((id, counts) -> got.putIntArray(id, counts));
        tag.put("Delivered", got);
        ListTag solved = new ListTag();
        for (String id : puzzlesSolved) solved.add(StringTag.valueOf(id));
        tag.put("PuzzlesSolved", solved);
        tag.putInt("Progress", progress);
        tag.putString("ProgressFor", progressFor);
        if (puzzle != null) {
            CompoundTag p = puzzle.save();
            p.putString("For", puzzleFor);
            tag.put("Puzzle", p);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Tank")) tank.readFromNBT(registries, tag.getCompound("Tank"));
        queue.clear();
        for (Tag t : tag.getList("Queue", Tag.TAG_STRING)) queue.add(t.getAsString());
        delivered.clear();
        CompoundTag got = tag.getCompound("Delivered");
        for (String id : got.getAllKeys()) delivered.put(id, got.getIntArray(id));
        puzzlesSolved.clear();
        for (Tag t : tag.getList("PuzzlesSolved", Tag.TAG_STRING)) puzzlesSolved.add(t.getAsString());
        progress = tag.getInt("Progress");
        progressFor = tag.getString("ProgressFor");
        puzzle = null;
        puzzleFor = "";
        if (tag.contains("Puzzle")) {
            CompoundTag p = tag.getCompound("Puzzle");
            puzzle = CircuitPuzzle.load(p);
            puzzleFor = puzzle != null ? p.getString("For") : "";
        }
        // Bancada de antes da fila: o projeto escolhido vira a fila e as amostras dos espaços viram contadores.
        if (tag.contains("Selected") && !tag.contains("Queue")) {
            ResearchNodes.Node old = ResearchNodes.byIndex(tag.getInt("Selected"));
            if (old != null) {
                queue.add(old.id());
                if (tag.contains("Samples")) {
                    var handler = new net.neoforged.neoforge.items.ItemStackHandler(4);
                    handler.deserializeNBT(registries, tag.getCompound("Samples"));
                    int[] counts = new int[old.samples().size()];
                    for (int s = 0; s < handler.getSlots(); s++) {
                        ItemStack stack = handler.getStackInSlot(s);
                        for (int i = 0; i < counts.length; i++) {
                            if (!stack.isEmpty() && stack.is(old.samples().get(i).item())) {
                                counts[i] += stack.getCount();
                                break;
                            }
                        }
                    }
                    delivered.put(old.id(), counts);
                }
            }
        }
    }

    /** Golems entregam só as amostras que faltam para o 1º da fila; cada espaço é uma amostra. */
    private class SamplePortHandler implements IItemHandler {
        @Override
        public int getSlots() {
            ResearchNodes.Node node = getSelectedNode();
            return node == null ? 0 : Math.min(MAX_SAMPLES, node.samples().size());
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            // Os contadores não são pilhas: o golem pergunta quanto cabe tentando pôr (simulado).
            return ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            ResearchNodes.Node node = getSelectedNode();
            if (stack.isEmpty() || node == null || slot < 0 || slot >= node.samples().size()) return stack;
            ResearchNodes.Sample sample = node.samples().get(slot);
            if (!stack.is(sample.item())) return stack;
            int room = sample.count() - getDelivered(node.id(), slot);
            if (room <= 0) return stack;
            int take = Math.min(room, stack.getCount());
            if (!simulate) {
                int[] got = delivered.computeIfAbsent(node.id(), k -> new int[node.samples().size()]);
                if (got.length < node.samples().size()) {
                    got = java.util.Arrays.copyOf(got, node.samples().size());
                    delivered.put(node.id(), got);
                }
                got[slot] += take;
                setChanged();
            }
            return stack.copyWithCount(stack.getCount() - take);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            ResearchNodes.Node node = getSelectedNode();
            return node == null || slot >= node.samples().size() ? 0 : node.samples().get(slot).count();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            ResearchNodes.Node node = getSelectedNode();
            return node != null && slot >= 0 && slot < node.samples().size() && stack.is(node.samples().get(slot).item());
        }
    }

    /** Tempo do projeto, com o ajuste da interface de desenvolvedor. */
    public static int workTicks(ResearchNodes.Node node) {
        return Math.max(1, Math.round(node.workTicks() * com.golemmancy.dev.DevValues.getFloat("research.work", 1.0F)));
    }
}
