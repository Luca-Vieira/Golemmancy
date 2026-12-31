package com.golemmancy.research;

import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.registry.ModBlockEntities;
import com.golemmancy.registry.ModItems;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Bancada de Pesquisa (§11.1): consome amostras de itens para concluir projetos da árvore de pesquisa.
 *
 * <ul>
 *   <li><b>Modo manual (começo de jogo):</b> o jogador clica no botão "Pesquisar" na tela para avançar +20% por clique.</li>
 *   <li><b>Modo automático por golem:</b> se um golem do material do ramo (Madeira, Argila, Cobre ou Ferro)
 *       com cérebro e <b>Pena e Tinteiro</b> estiver perto (até 3 blocos), a pesquisa avança sozinha.</li>
 *   <li><b>Bônus ao Cultivador de Cérebros:</b> ter uma Bancada de Pesquisa a até 4 blocos de um Cultivador
 *       acelera o cultivo em +50%!</li>
 * </ul>
 */
public class ResearchBenchBlockEntity extends BlockEntity implements MenuProvider {
    public static final int SAMPLE_SLOTS = 4;
    private static final int RESEARCHER_SCAN_INTERVAL = 20;

    public static final int DATA_NODE = 0;
    public static final int DATA_PROGRESS = 1;
    public static final int DATA_TOTAL = 2;
    public static final int DATA_STATE = 3;
    public static final int DATA_JUICE = 4;
    /** Minigame (D102): 4 números com as casas do painel e 1 com entrada/saída. */
    public static final int DATA_PUZZLE_ROW0 = 5;
    public static final int DATA_PUZZLE_META = 9;
    public static final int DATA_COUNT = 10;
    /** Tanque de suco da Bancada (as pesquisas pedem até 1.000 mB). */
    public static final int TANK_CAPACITY = 4000;

    public static final int STATE_SELECT = 0;
    public static final int STATE_LOCKED = 1;
    public static final int STATE_DONE = 2;
    public static final int STATE_NEED_SAMPLES = 3;
    public static final int STATE_READY = 4;
    public static final int STATE_GOLEM_WORKING = 5;
    /** Projeto com minigame: o jogador precisa ligar o circuito (os golems não pesquisam este). */
    public static final int STATE_PUZZLE = 6;

    private final ItemStackHandler samples = new ItemStackHandler(SAMPLE_SLOTS) {
        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };
    private final IItemHandler portHandler = new SamplePortHandler();
    private final net.neoforged.neoforge.fluids.capability.templates.FluidTank tank =
            new net.neoforged.neoforge.fluids.capability.templates.FluidTank(TANK_CAPACITY,
                    fs -> fs.getFluid().isSame(com.golemmancy.registry.ModFluids.JUICE.get())) {
                @Override
                protected void onContentsChanged() {
                    setChanged();
                }
            };
    /** O que os golems com tanque e os baldes enxergam: só entra suco, nada sai (cheio = recusa). */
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

    private int selectedIndex = 0;
    private int progress;
    /** Painel do minigame do projeto escolhido (nulo = projeto sem minigame ou ainda não gerado). */
    @Nullable
    private CircuitPuzzle puzzle;
    /** Projeto para o qual o painel foi gerado. */
    private String puzzleFor = "";
    private int uiState = STATE_SELECT;
    private int scanCooldown;
    private boolean hasResearcherNearby;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            ResearchNodes.Node node = getSelectedNode();
            return switch (index) {
                case DATA_NODE -> selectedIndex;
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

    public ItemStackHandler getSamples() {
        return samples;
    }

    public net.neoforged.neoforge.fluids.capability.IFluidHandler getFluidHandler() {
        return fillOnly;
    }

    public int getJuice() {
        return tank.getFluidAmount();
    }

    public IItemHandler getPortItemHandler() {
        return portHandler;
    }

    public ContainerData getData() {
        return data;
    }

    @Nullable
    public ResearchNodes.Node getSelectedNode() {
        return ResearchNodes.byIndex(selectedIndex);
    }

    public void selectNode(int index) {
        int size = ResearchNodes.all().size();
        if (size == 0) return;
        this.selectedIndex = Math.floorMod(index, size);
        this.progress = 0;
        this.puzzle = null;
        this.puzzleFor = "";
        setChanged();
    }

    public void selectNodeById(String id) {
        int idx = ResearchNodes.indexOf(id);
        if (idx >= 0) selectNode(idx);
    }

    public void cycleNode(int delta) {
        selectNode(selectedIndex + delta);
    }

    /** Pesquisa manual (botão na tela): avança +10% por clique se as amostras estiverem presentes. */
    public boolean manualResearchStep(Player player) {
        if (!(level instanceof ServerLevel serverLevel)) return false;
        ResearchNodes.Node node = getSelectedNode();
        if (node == null) return false;
        ResearchSavedData saved = ResearchSavedData.get(serverLevel);
        if (saved.isCompleted(node.id()) || !node.isUnlockedBy(saved.getCompleted())) return false;
        if (!hasAllSamples(node)) return false;
        // Projeto com minigame: o botão só abre o painel (na tela); a pesquisa fecha ao ligar o circuito.
        if (node.minigame()) return false;

        int step = Math.max(10, workTicks(node) / 10);
        progress += step;
        serverLevel.playSound(null, worldPosition, SoundEvents.BOOK_PAGE_TURN, SoundSource.BLOCKS, 0.7F, 1.1F);
        if (progress >= workTicks(node)) {
            finishResearch(serverLevel, saved, node, player);
        }
        setChanged();
        return true;
    }

    /** Um clique numa casa do painel (gira 90°). Liga o circuito com as amostras prontas = pesquisa feita. */
    public boolean rotatePuzzleTile(Player player, int cell) {
        if (!(level instanceof ServerLevel serverLevel) || puzzle == null) return false;
        ResearchNodes.Node node = getSelectedNode();
        if (node == null || !node.minigame() || !node.id().equals(puzzleFor)) return false;
        ResearchSavedData saved = ResearchSavedData.get(serverLevel);
        if (saved.isCompleted(node.id()) || !node.isUnlockedBy(saved.getCompleted())) return false;
        puzzle.rotate(cell);
        serverLevel.playSound(null, worldPosition, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.3F, 1.6F);
        if (puzzle.isSolved() && hasAllSamples(node)) {
            finishResearch(serverLevel, saved, node, player);
        }
        setChanged();
        return true;
    }

    @Nullable
    public CircuitPuzzle getPuzzle() {
        return puzzle;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, ResearchBenchBlockEntity bench) {
        if (!(level instanceof ServerLevel serverLevel)) return;
        ResearchNodes.Node node = bench.getSelectedNode();
        if (node == null) {
            bench.uiState = STATE_SELECT;
            return;
        }
        ResearchSavedData saved = ResearchSavedData.get(serverLevel);
        Set<String> completed = saved.getCompleted();
        if (completed.contains(node.id())) {
            bench.uiState = STATE_DONE;
            bench.progress = workTicks(node);
            return;
        }
        if (!node.isUnlockedBy(completed)) {
            bench.uiState = STATE_LOCKED;
            bench.progress = 0;
            return;
        }
        if (node.minigame() && (bench.puzzle == null || !node.id().equals(bench.puzzleFor))) {
            bench.puzzle = CircuitPuzzle.generate(serverLevel.random);
            bench.puzzleFor = node.id();
            bench.setChanged();
        }
        if (!bench.hasAllSamples(node)) {
            bench.uiState = STATE_NEED_SAMPLES;
            return;
        }
        if (node.minigame()) {
            // O 1º projeto do ramo é do jogador: os golems só pesquisam sozinhos depois dele (D102).
            bench.uiState = STATE_PUZZLE;
            return;
        }

        if (--bench.scanCooldown <= 0) {
            bench.scanCooldown = RESEARCHER_SCAN_INTERVAL;
            bench.hasResearcherNearby = bench.findResearcher(serverLevel, node.branch()) != null;
        }

        if (!bench.hasResearcherNearby) {
            bench.uiState = STATE_READY;
            return;
        }

        bench.uiState = STATE_GOLEM_WORKING;
        bench.progress++;
        if (bench.progress >= workTicks(node)) {
            bench.finishResearch(serverLevel, saved, node, null);
        }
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

    private void finishResearch(ServerLevel serverLevel, ResearchSavedData saved, ResearchNodes.Node node,
                                @Nullable Player trigger) {
        consumeAllSamples(node);
        progress = workTicks(node);
        saved.complete(serverLevel.getServer(), node.id());
        serverLevel.playSound(null, worldPosition, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.8F, 1.2F);
        Component msg = Component.translatable("golemmancy.message.research_completed", node.title())
                .withStyle(ChatFormatting.GREEN);
        if (trigger != null) {
            trigger.sendSystemMessage(msg);
        } else {
            for (Player p : serverLevel.players()) {
                if (p.distanceToSqr(worldPosition.getX(), worldPosition.getY(), worldPosition.getZ()) < 64 * 64) {
                    p.sendSystemMessage(msg);
                }
            }
        }
        setChanged();
    }

    private boolean hasAllSamples(ResearchNodes.Node node) {
        for (ResearchNodes.Sample sample : node.samples()) {
            int count = 0;
            for (int i = 0; i < SAMPLE_SLOTS; i++) {
                ItemStack s = samples.getStackInSlot(i);
                if (!s.isEmpty() && s.is(sample.item())) count += s.getCount();
            }
            if (count < sample.count()) return false;
        }
        return tank.getFluidAmount() >= node.juiceMb();
    }

    private void consumeAllSamples(ResearchNodes.Node node) {
        if (node.juiceMb() > 0) tank.drain(node.juiceMb(), net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction.EXECUTE);
        for (ResearchNodes.Sample sample : node.samples()) {
            int remaining = sample.count();
            for (int i = 0; i < SAMPLE_SLOTS && remaining > 0; i++) {
                ItemStack s = samples.getStackInSlot(i);
                if (s.isEmpty() || !s.is(sample.item())) continue;
                int take = Math.min(remaining, s.getCount());
                samples.extractItem(i, take, false);
                remaining -= take;
            }
        }
    }

    public void dropContents() {
        if (level == null) return;
        for (int i = 0; i < SAMPLE_SLOTS; i++) {
            ItemStack s = samples.getStackInSlot(i);
            if (!s.isEmpty()) {
                Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), s);
                samples.setStackInSlot(i, ItemStack.EMPTY);
            }
        }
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

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Samples", samples.serializeNBT(registries));
        tag.put("Tank", tank.writeToNBT(registries, new CompoundTag()));
        tag.putInt("Selected", selectedIndex);
        tag.putInt("Progress", progress);
        if (puzzle != null) {
            CompoundTag p = puzzle.save();
            p.putString("For", puzzleFor);
            tag.put("Puzzle", p);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Samples")) samples.deserializeNBT(registries, tag.getCompound("Samples"));
        if (tag.contains("Tank")) tank.readFromNBT(registries, tag.getCompound("Tank"));
        selectedIndex = Math.clamp(tag.getInt("Selected"), 0, Math.max(0, ResearchNodes.all().size() - 1));
        progress = tag.getInt("Progress");
        puzzle = null;
        puzzleFor = "";
        if (tag.contains("Puzzle")) {
            CompoundTag p = tag.getCompound("Puzzle");
            puzzle = CircuitPuzzle.load(p);
            puzzleFor = puzzle != null ? p.getString("For") : "";
        }
    }

    /** Golems entregam apenas as amostras pedidas pelo projeto selecionado. */
    private class SamplePortHandler implements IItemHandler {
        @Override
        public int getSlots() {
            return SAMPLE_SLOTS;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return samples.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return isItemValid(slot, stack) ? samples.insertItem(slot, stack, simulate) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            return samples.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            ResearchNodes.Node node = getSelectedNode();
            if (node == null || slot < 0 || slot >= node.samples().size()) return false;
            return stack.is(node.samples().get(slot).item());
        }
    }

    /** Tempo do projeto, com o ajuste da interface de desenvolvedor. */
    private static int workTicks(ResearchNodes.Node node) {
        return Math.max(1, Math.round(node.workTicks() * com.golemmancy.dev.DevValues.getFloat("research.work", 1.0F)));
    }
}
