package com.golemmancy.entity.ai;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import javax.annotation.Nullable;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.logistics.PointFilter;
import com.golemmancy.registry.ModBlocks;
import com.golemmancy.registry.ModFluids;
import com.golemmancy.registry.ModItems;
import com.golemmancy.structure.GolemPortBlock;
import com.golemmancy.structure.StationControllerBlock;
import com.golemmancy.structure.StructurePartBlock;
import com.golemmancy.structure.energy.RotationPortBlock;
import com.golemmancy.world.BlockProcessingRecipes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * IA unificada e leve para as 5 peças de interação com blocos no mundo (§3.2, §4.1, §5.2, §7):
 * <ul>
 *   <li><b>Colocador de Blocos:</b> busca blocos no ponto de coleta e posiciona na área marcada.</li>
 *   <li><b>Quebrador de Blocos:</b> quebra blocos na área (protegendo estruturas e piso) e leva ao ponto de entrega.</li>
 *   <li><b>Regador:</b> acelera plantações na área com Farinha de Osso, Suco (3×3) ou estímulo leve de água.</li>
 *   <li><b>Martelo de Golem:</b> transforma blocos no lugar (Pedra → Pedregulho → Cascalho → Areia → Argila...).</li>
 *   <li><b>Peneira de Golem:</b> peneira blocos soltos (Cascalho, Areia, Terra, Areia das Almas, Argila) em itens sorteados.</li>
 * </ul>
 * Otimizada para centenas de golems: scan espaçado com atraso inicial sorteado, reserva de blocos e
 * cooldown de 30 s para alvos inalcançáveis (D105).
 */
public class WorldBlockWorkGoal extends Goal {
    private static final int IDLE_SCAN_INTERVAL = 40;
    private static final int MAX_TRAVEL_STEPS = 200;
    private static final int MIN_REPATH_INTERVAL = 10;
    private static final long RESERVE_TICKS = 160L;
    private static final long UNREACHABLE_TICKS = 600L;
    private static final int JUICE_WATERING_MB = 50;
    private static final int FISHING_DURATION_TICKS = 60;
    private static final int FISHING_BATCH_DELIVER = 4;

    private record Reservation(UUID golemId, long untilTick) {}
    private static final Map<BlockPos, Reservation> RESERVATIONS = new HashMap<>();
    private static long lastCleanupTick;

    private final BaseGolem golem;
    private final double speed;

    private int scanCooldown;
    private int repathCooldown;
    private int travelSteps;
    private int pauseSteps;
    private int fishingTicks;
    private boolean nothingToDo;
    private boolean returningItems;
    private boolean fetchingSupplies;
    /**
     * Hora de entregar: a carga encheu, o próximo produto não cabe ou não sobrou trabalho na área.
     * Decidido uma vez e mantido até a carga esvaziar, para não reler a área inteira a cada passo
     * enquanto o golem anda até a entrega (AGENTS.md §6).
     */
    private boolean deliverFirst;

    @Nullable private BlockPos targetBlock;
    @Nullable private BlockPos pathTarget;
    private final Map<BlockPos, Long> unreachable = new HashMap<>();

    public WorldBlockWorkGoal(BaseGolem golem, double speed) {
        this.golem = golem;
        this.speed = speed;
        this.scanCooldown = golem.getRandom().nextInt(IDLE_SCAN_INTERVAL);
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!golem.isWorldBlockWorker()) return false;
        if (golem.consumeOrdersChanged()) {
            scanCooldown = 0;
            unreachable.clear();
        }
        // Se já carrega resultados para entregar (Quebrador, Peneira, Pá ou Vara de Pesca), age imediatamente.
        if ((golem.isBlockBreaker() || golem.isSieveWorker() || golem.isShovelWorker() || golem.isFisher())
                && golem.getLoadCount() > 0 && golem.getDropoffPos() != null) {
            return true;
        }
        if (--scanCooldown > 0) return false;
        scanCooldown = IDLE_SCAN_INTERVAL;
        return planNextAction();
    }

    @Override
    public boolean canContinueToUse() {
        return golem.isWorldBlockWorker() && !nothingToDo && travelSteps < MAX_TRAVEL_STEPS;
    }

    @Override
    public void start() {
        travelSteps = 0;
        repathCooldown = 0;
        pauseSteps = 0;
        fishingTicks = 0;
        nothingToDo = false;
        pathTarget = null;
        if (targetBlock != null) reserve(targetBlock);
    }

    @Override
    public void stop() {
        golem.getNavigation().stop();
        if (travelSteps >= MAX_TRAVEL_STEPS && targetBlock != null) {
            unreachable.put(targetBlock.immutable(), golem.level().getGameTime() + UNREACHABLE_TICKS);
            release(targetBlock);
        } else if (targetBlock != null) {
            release(targetBlock);
        }
        targetBlock = null;
        pathTarget = null;
        returningItems = false;
        fetchingSupplies = false;
        deliverFirst = false;
    }

    @Override
    public void tick() {
        if (pauseSteps > 0) {
            pauseSteps--;
            return;
        }
        if (golem.isBlockPlacer()) {
            tickPlacer();
        } else if (golem.isBlockBreaker()) {
            tickBreaker();
        } else if (golem.isWateringCan()) {
            tickWatering();
        } else if (golem.isHammerWorker()) {
            tickHammer();
        } else if (golem.isSieveWorker()) {
            tickSieve();
        } else if (golem.isShovelWorker()) {
            tickShovel();
        } else if (golem.isFisher()) {
            tickFisher();
        } else {
            nothingToDo = true;
        }
    }

    // ---------------------------------------------------------------- planejamento inicial

    private boolean planNextAction() {
        returningItems = false;
        fetchingSupplies = false;
        targetBlock = null;

        if (golem.isBlockPlacer()) {
            BlockPos spot = findPlaceSpot();
            if (spot != null) {
                if (hasPlaceableCarried()) {
                    targetBlock = spot;
                    return true;
                }
                if (golem.getPickupPos() != null && sourceHasPlaceable(golem.getPickupPos())) {
                    fetchingSupplies = true;
                    targetBlock = spot;
                    return true;
                }
            }
            if (golem.getLoadCount() > 0 && golem.getPickupPos() != null) {
                returningItems = true;
                return true;
            }
            return false;
        }

        if (golem.isBlockBreaker()) {
            if (golem.getDropoffPos() == null) return false;
            if (golem.getLoadCount() > 0) return true;
            targetBlock = findBreakableBlock();
            return targetBlock != null;
        }

        if (golem.isWateringCan()) {
            BlockPos crop = findBonemealableBlock();
            if (crop == null) return false;
            targetBlock = crop;
            if (!hasWateringSupply() && golem.getPickupPos() != null && sourceHasWateringSupply(golem.getPickupPos())) {
                fetchingSupplies = true;
            }
            return true;
        }

        if (golem.isHammerWorker()) {
            targetBlock = findHammerBlock();
            return targetBlock != null;
        }

        if (golem.isSieveWorker()) {
            if (golem.getDropoffPos() == null) return false;
            if (golem.getLoadCount() > 0) return true;
            targetBlock = findSieveBlock();
            return targetBlock != null;
        }

        if (golem.isShovelWorker()) {
            if (golem.getDropoffPos() == null) return false;
            if (golem.getLoadCount() > 0) return true;
            targetBlock = findShovelBlock();
            return targetBlock != null;
        }

        if (golem.isFisher()) {
            if (golem.getDropoffPos() == null) return false;
            if (golem.getLoadCount() >= FISHING_BATCH_DELIVER || golem.getLoadRoom() <= 0) return true;
            if (!fishingOutputAllowed()) return golem.getLoadCount() > 0;
            targetBlock = findWaterForFishing();
            return targetBlock != null || golem.getLoadCount() > 0;
        }
        return false;
    }

    // ---------------------------------------------------------------- 1. Colocador de Blocos

    private void tickPlacer() {
        BlockPos pickup = golem.getPickupPos();
        if (returningItems) {
            if (pickup == null || golem.getLoadCount() == 0) {
                nothingToDo = true;
                return;
            }
            if (moveNear(pickup)) {
                depositAllTo(pickup);
                nothingToDo = true;
            }
            return;
        }

        if (fetchingSupplies || !hasPlaceableCarried()) {
            if (pickup == null) {
                nothingToDo = true;
                return;
            }
            if (moveNear(pickup)) {
                boolean got = pullPlaceablesFrom(pickup);
                fetchingSupplies = false;
                if (!got) {
                    nothingToDo = true;
                } else {
                    pauseSteps = 4;
                }
            }
            return;
        }

        if (targetBlock == null || !isValidPlaceSpot(targetBlock)) {
            release(targetBlock);
            targetBlock = findPlaceSpot();
            if (targetBlock == null) {
                if (golem.getLoadCount() > 0 && pickup != null) {
                    returningItems = true;
                } else {
                    nothingToDo = true;
                }
                return;
            }
            reserve(targetBlock);
        }

        if (moveNear(targetBlock)) {
            placeCarriedAt(targetBlock);
            release(targetBlock);
            targetBlock = null;
            pauseSteps = 8;
        }
    }

    private boolean hasPlaceableCarried() {
        for (ItemStack s : golem.getLoad()) {
            if (!s.isEmpty() && s.getItem() instanceof BlockItem) return true;
        }
        return false;
    }

    private boolean hasFilterList(PointFilter filter) {
        int slots = golem.getFilterSize();
        for (int i = 0; i < slots; i++) {
            if (!filter.getItem(i).isEmpty()) return true;
        }
        return false;
    }

    private boolean filterMatches(PointFilter filter, ItemStack stack) {
        return filter.matches(stack, golem.getFilterSize());
    }

    private boolean sourceHasPlaceable(BlockPos pos) {
        IItemHandler handler = golem.level().getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
        if (handler == null) return false;
        PointFilter filter = golem.getFilter(false);
        for (int i = 0; i < handler.getSlots(); i++) {
            ItemStack s = handler.getStackInSlot(i);
            if (!s.isEmpty() && s.getItem() instanceof BlockItem && filterMatches(filter, s)) return true;
        }
        return false;
    }

    private boolean pullPlaceablesFrom(BlockPos pos) {
        IItemHandler handler = golem.level().getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
        if (handler == null) return false;
        PointFilter filter = golem.getFilter(false);
        int free = golem.getLoadRoom();
        boolean tookAny = false;
        for (int i = 0; i < handler.getSlots() && free > 0; i++) {
            ItemStack s = handler.getStackInSlot(i);
            if (s.isEmpty() || !(s.getItem() instanceof BlockItem) || !filterMatches(filter, s)) continue;
            int want = Math.min(free, s.getCount());
            ItemStack pulled = handler.extractItem(i, want, false);
            if (!pulled.isEmpty()) {
                golem.addToLoad(pulled);
                free = golem.getLoadRoom();
                tookAny = true;
            }
        }
        if (tookAny) golem.swing(InteractionHand.MAIN_HAND);
        return tookAny;
    }

    private void placeCarriedAt(BlockPos pos) {
        if (!isValidPlaceSpot(pos)) return;
        ItemStack chosen = chooseCarriedBlockFor(pos);
        if (chosen.isEmpty() || !(chosen.getItem() instanceof BlockItem bi)) return;
        BlockState state = bi.getBlock().defaultBlockState();
        if (!state.canSurvive(golem.level(), pos)) {
            // Muda na pedra, tocha no ar...: cairia como item no primeiro vizinho que mudasse. Pula o lugar.
            unreachable.put(pos.immutable(), golem.level().getGameTime() + UNREACHABLE_TICKS);
            return;
        }
        if (golem.level().setBlockAndUpdate(pos, state)) {
            golem.takeFromLoad(st -> ItemStack.isSameItemSameComponents(st, chosen), 1);
            SoundType sound = state.getSoundType(golem.level(), pos, golem);
            golem.level().playSound(null, pos, sound.getPlaceSound(), SoundSource.BLOCKS, 0.8F, 1.0F);
            golem.swing(InteractionHand.MAIN_HAND);
            golem.drainWind(2);
        }
    }

    /**
     * Escolhe qual bloco colocar em {@code pos}:
     * no Colocador Avançado com posições marcadas (Waypoints), casa o índice da posição com o slot
     * correspondente do filtro de coleta; com vários blocos carregados, alterna entre eles.
     */
    private ItemStack chooseCarriedBlockFor(BlockPos pos) {
        if (golem.isAdvancedBlockPlacer()) {
            List<BlockPos> waypoints = golem.getWaypoints();
            int wpIdx = waypoints.indexOf(pos);
            if (wpIdx >= 0) {
                PointFilter filter = golem.getFilter(false);
                ItemStack wanted = wpIdx < golem.getFilterSize() ? filter.getItem(wpIdx) : ItemStack.EMPTY;
                if (!wanted.isEmpty()) {
                    for (ItemStack s : golem.getLoad()) {
                        if (!s.isEmpty() && s.getItem() instanceof BlockItem && ItemStack.isSameItem(s, wanted)) {
                            return s;
                        }
                    }
                    return ItemStack.EMPTY;
                }
            }
            List<ItemStack> blockStacks = new java.util.ArrayList<>();
            for (ItemStack s : golem.getLoad()) {
                if (!s.isEmpty() && s.getItem() instanceof BlockItem) blockStacks.add(s);
            }
            if (blockStacks.size() > 1) {
                return blockStacks.get(Math.floorMod(pos.getX() + pos.getZ(), blockStacks.size()));
            }
        }
        for (ItemStack s : golem.getLoad()) {
            if (!s.isEmpty() && s.getItem() instanceof BlockItem) return s;
        }
        return ItemStack.EMPTY;
    }

    @Nullable
    private BlockPos findPlaceSpot() {
        // Colocador Avançado com posições escolhidas via Batuta modo Caminho (Waypoints — §3.4 / §7.3).
        if (golem.isAdvancedBlockPlacer()) {
            List<BlockPos> waypoints = golem.getWaypoints();
            if (!waypoints.isEmpty()) {
                for (BlockPos wp : waypoints) {
                    if (isUnreachable(wp) || isReservedByOther(wp) || !isValidPlaceSpot(wp)) continue;
                    return wp;
                }
                return null;
            }
        }
        BoundingBox area = golem.getWorkArea();
        BlockPos center = golem.getAreaCenter();
        if (area == null || center == null) return null;
        boolean saplingGrid = golem.isAdvancedBlockPlacer() && carriesOrSourceHasSapling();
        int minY = center.getY();
        int maxY = saplingGrid ? center.getY() : Math.min(area.maxY(), center.getY() + 1);
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (int y = minY; y <= maxY; y++) {
            for (int x = area.minX(); x <= area.maxX(); x++) {
                for (int z = area.minZ(); z <= area.maxZ(); z++) {
                    if (saplingGrid && (Math.floorMod(x - center.getX(), 3) != 0 || Math.floorMod(z - center.getZ(), 3) != 0)) {
                        continue;
                    }
                    BlockPos p = new BlockPos(x, y, z);
                    if (isUnreachable(p) || isReservedByOther(p) || !isValidPlaceSpot(p)) continue;
                    double d = golem.distanceToSqr(x + 0.5, y + 0.5, z + 0.5);
                    if (d < bestDist) {
                        bestDist = d;
                        best = p;
                    }
                }
            }
        }
        return best;
    }

    private boolean carriesOrSourceHasSapling() {
        for (ItemStack s : golem.getLoad()) {
            if (s.is(ItemTags.SAPLINGS)) return true;
        }
        BlockPos pickup = golem.getPickupPos();
        if (pickup == null) return false;
        IItemHandler handler = golem.level().getCapability(Capabilities.ItemHandler.BLOCK, pickup, null);
        if (handler == null) return false;
        for (int i = 0; i < handler.getSlots(); i++) {
            if (handler.getStackInSlot(i).is(ItemTags.SAPLINGS)) return true;
        }
        return false;
    }

    private boolean isValidPlaceSpot(BlockPos pos) {
        Level level = golem.level();
        if (!level.getBlockState(pos).canBeReplaced()) return false;
        if (level.getBlockState(pos.below()).isAir() || !level.getFluidState(pos.below()).isEmpty()) return false;
        return !golem.blockPosition().equals(pos);
    }

    // ---------------------------------------------------------------- 2. Quebrador de Blocos

    private void tickBreaker() {
        BlockPos dropoff = golem.getDropoffPos();
        if (dropoff == null) {
            nothingToDo = true;
            return;
        }
        if (shouldDeliver(() -> findBreakableBlock() == null)) {
            if (moveNear(dropoff)) {
                int moved = depositAllTo(dropoff);
                if (moved == 0 && golem.getLoadCount() > 0) {
                    // Destino cheio: para e espera.
                    nothingToDo = true;
                } else {
                    pauseSteps = 4;
                }
            }
            return;
        }

        if (targetBlock == null || !isBreakableBlock(targetBlock)) {
            release(targetBlock);
            targetBlock = findBreakableBlock();
            if (targetBlock == null) {
                if (golem.getLoadCount() == 0) nothingToDo = true;
                return;
            }
            reserve(targetBlock);
        }

        if (moveNear(targetBlock)) {
            breakBlockAt(targetBlock);
            release(targetBlock);
            targetBlock = null;
            pauseSteps = 10;
        }
    }

    private void breakBlockAt(BlockPos pos) {
        if (!(golem.level() instanceof ServerLevel serverLevel)) return;
        BlockState state = serverLevel.getBlockState(pos);
        if (!isBreakableBlock(pos)) return;
        List<ItemStack> drops = Block.getDrops(state, serverLevel, pos, serverLevel.getBlockEntity(pos),
                golem, new ItemStack(Items.IRON_PICKAXE));
        if (!roomFor(drops)) return;
        serverLevel.destroyBlock(pos, false, golem);
        for (ItemStack drop : drops) golem.stowInLoad(drop);
        golem.swing(InteractionHand.MAIN_HAND);
        golem.drainWind(3);
    }

    @Nullable
    private BlockPos findBreakableBlock() {
        BoundingBox area = golem.getWorkArea();
        BlockPos center = golem.getAreaCenter();
        if (area == null || center == null) return null;
        int minY = center.getY();
        int maxY = area.maxY();
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (int y = maxY; y >= minY; y--) {
            for (int x = area.minX(); x <= area.maxX(); x++) {
                for (int z = area.minZ(); z <= area.maxZ(); z++) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (isUnreachable(p) || isReservedByOther(p) || !isBreakableBlock(p)) continue;
                    double d = golem.distanceToSqr(x + 0.5, y + 0.5, z + 0.5);
                    if (d < bestDist) {
                        bestDist = d;
                        best = p;
                    }
                }
            }
        }
        return best;
    }

    private boolean isBreakableBlock(BlockPos pos) {
        Level level = golem.level();
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || !state.getFluidState().isEmpty()) return false;
        if (state.getDestroySpeed(level, pos) < 0.0F) return false;
        Block b = state.getBlock();
        if (b instanceof StationControllerBlock || b instanceof StructurePartBlock
                || b instanceof GolemPortBlock || b instanceof RotationPortBlock
                || b == ModBlocks.UPGRADE_PORT.get()) {
            return false;
        }
        if (golem.hasPickupPos(pos) || golem.hasDropoffPos(pos)) return false;
        // Baús, barris, fornalhas e outros inventários ficam de pé: quebrá-los espalharia o conteúdo no chão.
        if (level.getBlockEntity(pos) != null && level.getCapability(Capabilities.ItemHandler.BLOCK, pos, null) != null) {
            return false;
        }

        PointFilter filter = golem.getFilter(true);
        if (hasFilterList(filter)) {
            return filterMatches(filter, new ItemStack(b));
        }
        // Sem filtro: protege o chão da fábrica, quebrando blocos acima do centro ou o próprio centro exato.
        BlockPos center = golem.getAreaCenter();
        if (center == null) return false;
        return pos.getY() > center.getY() || pos.equals(center);
    }

    // ---------------------------------------------------------------- 3. Regador

    private void tickWatering() {
        BlockPos pickup = golem.getPickupPos();
        if (fetchingSupplies && pickup != null) {
            if (moveNear(pickup)) {
                pullWateringSupplyFrom(pickup);
                fetchingSupplies = false;
                pauseSteps = 4;
            }
            return;
        }

        if (targetBlock == null || !isValidBonemealable(targetBlock)) {
            release(targetBlock);
            targetBlock = findBonemealableBlock();
            if (targetBlock == null) {
                nothingToDo = true;
                return;
            }
            reserve(targetBlock);
        }

        if (moveNear(targetBlock)) {
            applyWateringAt(targetBlock);
            release(targetBlock);
            targetBlock = null;
            pauseSteps = 20;
        }
    }

    private int juiceWateringCost() {
        return golem.hasInternalTank() ? JUICE_WATERING_MB / 2 : JUICE_WATERING_MB;
    }

    private boolean hasWateringSupply() {
        int cost = juiceWateringCost();
        FluidStack fluid = golem.getCarriedFluid();
        if (!fluid.isEmpty() && fluid.getFluid().isSame(ModFluids.JUICE.get()) && fluid.getAmount() >= cost) {
            return true;
        }
        for (ItemStack s : golem.getLoad()) {
            if (s.is(Items.BONE_MEAL) || s.is(ModItems.JUICE_BUCKET.get())) return true;
        }
        return false;
    }

    private boolean sourceHasWateringSupply(BlockPos pos) {
        IFluidHandler fh = golem.level().getCapability(Capabilities.FluidHandler.BLOCK, pos, null);
        if (fh != null) {
            FluidStack sim = fh.drain(new FluidStack(ModFluids.JUICE.get(), JUICE_WATERING_MB), IFluidHandler.FluidAction.SIMULATE);
            if (sim.getAmount() >= JUICE_WATERING_MB) return true;
        }
        IItemHandler ih = golem.level().getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
        if (ih != null) {
            for (int i = 0; i < ih.getSlots(); i++) {
                ItemStack s = ih.getStackInSlot(i);
                if (s.is(Items.BONE_MEAL) || s.is(ModItems.JUICE_BUCKET.get())) return true;
            }
        }
        return false;
    }

    private void pullWateringSupplyFrom(BlockPos pos) {
        IFluidHandler fh = golem.level().getCapability(Capabilities.FluidHandler.BLOCK, pos, null);
        if (fh != null) {
            int space = golem.getFluidCapacity() - golem.getCarriedFluid().getAmount();
            if (space >= JUICE_WATERING_MB) {
                FluidStack drained = fh.drain(new FluidStack(ModFluids.JUICE.get(), space), IFluidHandler.FluidAction.EXECUTE);
                if (!drained.isEmpty()) {
                    int total = golem.getCarriedFluid().getAmount() + drained.getAmount();
                    golem.setCarriedFluid(new FluidStack(ModFluids.JUICE.get(), total));
                    golem.swing(InteractionHand.MAIN_HAND);
                    return;
                }
            }
        }
        IItemHandler ih = golem.level().getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
        if (ih == null) return;
        for (int i = 0; i < ih.getSlots(); i++) {
            ItemStack s = ih.getStackInSlot(i);
            if (s.is(ModItems.JUICE_BUCKET.get()) && golem.getFluidCapacity() - golem.getCarriedFluid().getAmount() >= 1000) {
                ItemStack pulled = ih.extractItem(i, 1, false);
                if (!pulled.isEmpty()) {
                    int total = golem.getCarriedFluid().getAmount() + 1000;
                    golem.setCarriedFluid(new FluidStack(ModFluids.JUICE.get(), total));
                    ItemHandlerHelper.insertItemStacked(ih, new ItemStack(Items.BUCKET), false);
                    golem.swing(InteractionHand.MAIN_HAND);
                    return;
                }
            }
            if (s.is(Items.BONE_MEAL) && golem.getLoadRoom() > 0) {
                ItemStack pulled = ih.extractItem(i, Math.min(golem.getLoadRoom(), s.getCount()), false);
                if (!pulled.isEmpty()) {
                    golem.addToLoad(pulled);
                    golem.swing(InteractionHand.MAIN_HAND);
                    return;
                }
            }
        }
    }

    private void applyWateringAt(BlockPos center) {
        if (!(golem.level() instanceof ServerLevel serverLevel)) return;
        FluidStack fluid = golem.getCarriedFluid();
        int cost = juiceWateringCost();
        if (!fluid.isEmpty() && fluid.getFluid().isSame(ModFluids.JUICE.get()) && fluid.getAmount() >= cost) {
            // Suco: acelera uma área 3×3 inteira com apenas 50 mB (ou 25 mB com Tanque Interno no coração!).
            golem.setCarriedFluid(fluid.getAmount() > cost
                    ? new FluidStack(ModFluids.JUICE.get(), fluid.getAmount() - cost)
                    : FluidStack.EMPTY);
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    BlockPos p = center.offset(dx, 0, dz);
                    BlockState st = serverLevel.getBlockState(p);
                    if (st.getBlock() instanceof BonemealableBlock b && b.isValidBonemealTarget(serverLevel, p, st)) {
                        b.performBonemeal(serverLevel, serverLevel.random, p, st);
                    }
                }
            }
            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    center.getX() + 0.5, center.getY() + 0.6, center.getZ() + 0.5, 14, 1.0, 0.3, 1.0, 0.02);
            serverLevel.playSound(null, center, SoundEvents.BONE_MEAL_USE, SoundSource.BLOCKS, 0.8F, 1.2F);
            golem.swing(InteractionHand.MAIN_HAND);
            golem.drainWind(2);
            return;
        }

        if (!golem.takeFromLoad(s -> s.is(Items.BONE_MEAL), 1).isEmpty()) {
            BlockState st = serverLevel.getBlockState(center);
            if (st.getBlock() instanceof BonemealableBlock b && b.isValidBonemealTarget(serverLevel, center, st)) {
                b.performBonemeal(serverLevel, serverLevel.random, center, st);
            }
            serverLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER,
                    center.getX() + 0.5, center.getY() + 0.5, center.getZ() + 0.5, 8, 0.35, 0.3, 0.35, 0.02);
            serverLevel.playSound(null, center, SoundEvents.BONE_MEAL_USE, SoundSource.BLOCKS, 0.7F, 1.0F);
            golem.swing(InteractionHand.MAIN_HAND);
            golem.drainWind(2);
            return;
        }

        // Sem suprimentos: estímulo leve com água (30% de chance).
        BlockState st = serverLevel.getBlockState(center);
        if (st.getBlock() instanceof BonemealableBlock b && b.isValidBonemealTarget(serverLevel, center, st)
                && serverLevel.random.nextFloat() < 0.30F) {
            b.performBonemeal(serverLevel, serverLevel.random, center, st);
        }
        serverLevel.sendParticles(ParticleTypes.SPLASH,
                center.getX() + 0.5, center.getY() + 0.6, center.getZ() + 0.5, 8, 0.3, 0.2, 0.3, 0.04);
        golem.swing(InteractionHand.MAIN_HAND);
        golem.drainWind(1);
    }

    @Nullable
    private BlockPos findBonemealableBlock() {
        BoundingBox area = golem.getWorkArea();
        if (area == null) return null;
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (int y = area.minY(); y <= area.maxY(); y++) {
            for (int x = area.minX(); x <= area.maxX(); x++) {
                for (int z = area.minZ(); z <= area.maxZ(); z++) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (isUnreachable(p) || isReservedByOther(p) || !isValidBonemealable(p)) continue;
                    double d = golem.distanceToSqr(x + 0.5, y + 0.5, z + 0.5);
                    if (d < bestDist) {
                        bestDist = d;
                        best = p;
                    }
                }
            }
        }
        return best;
    }

    private boolean isValidBonemealable(BlockPos pos) {
        BlockState st = golem.level().getBlockState(pos);
        return st.getBlock() instanceof BonemealableBlock b
                && b.isValidBonemealTarget(golem.level(), pos, st);
    }

    // ---------------------------------------------------------------- 4. Martelo de Golem

    private void tickHammer() {
        if (targetBlock == null || !isValidHammerBlock(targetBlock)) {
            release(targetBlock);
            targetBlock = findHammerBlock();
            if (targetBlock == null) {
                nothingToDo = true;
                return;
            }
            reserve(targetBlock);
        }

        if (moveNear(targetBlock)) {
            hammerBlockAt(targetBlock);
            release(targetBlock);
            targetBlock = null;
            pauseSteps = 12;
        }
    }

    private void hammerBlockAt(BlockPos pos) {
        if (!(golem.level() instanceof ServerLevel serverLevel)) return;
        BlockState cur = serverLevel.getBlockState(pos);
        Block next = BlockProcessingRecipes.hammerResult(cur.getBlock());
        if (next == null) return;
        serverLevel.setBlockAndUpdate(pos, next.defaultBlockState());
        serverLevel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, cur),
                pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 10, 0.3, 0.3, 0.3, 0.05);
        serverLevel.playSound(null, pos, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 0.8F, 0.85F);
        golem.swing(InteractionHand.MAIN_HAND);
        golem.drainWind(2);
    }

    @Nullable
    private BlockPos findHammerBlock() {
        BoundingBox area = golem.getWorkArea();
        BlockPos center = golem.getAreaCenter();
        if (area == null || center == null) return null;
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (int y = center.getY(); y <= area.maxY(); y++) {
            for (int x = area.minX(); x <= area.maxX(); x++) {
                for (int z = area.minZ(); z <= area.maxZ(); z++) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (isUnreachable(p) || isReservedByOther(p) || !isValidHammerBlock(p)) continue;
                    double d = golem.distanceToSqr(x + 0.5, y + 0.5, z + 0.5);
                    if (d < bestDist) {
                        bestDist = d;
                        best = p;
                    }
                }
            }
        }
        return best;
    }

    private boolean isValidHammerBlock(BlockPos pos) {
        Block block = golem.level().getBlockState(pos).getBlock();
        if (!BlockProcessingRecipes.canHammer(block)) return false;
        // Se o jogador colocou um filtro no ponto de entrega, o Martelo para quando o bloco já atingiu o estágio desejado.
        PointFilter stopFilter = golem.getFilter(true);
        if (hasFilterList(stopFilter) && filterMatches(stopFilter, new ItemStack(block))) {
            return false;
        }
        return true;
    }

    // ---------------------------------------------------------------- 5. Peneira de Golem

    private void tickSieve() {
        BlockPos dropoff = golem.getDropoffPos();
        if (dropoff == null) {
            nothingToDo = true;
            return;
        }
        if (shouldDeliver(() -> findSieveBlock() == null)) {
            if (moveNear(dropoff)) {
                int moved = depositAllTo(dropoff);
                if (moved == 0 && golem.getLoadCount() > 0) {
                    nothingToDo = true;
                } else {
                    pauseSteps = 4;
                }
            }
            return;
        }

        if (targetBlock == null || !isValidSieveBlock(targetBlock)) {
            release(targetBlock);
            targetBlock = findSieveBlock();
            if (targetBlock == null) {
                if (golem.getLoadCount() == 0) nothingToDo = true;
                return;
            }
            reserve(targetBlock);
        }

        if (moveNear(targetBlock)) {
            sieveBlockAt(targetBlock);
            release(targetBlock);
            targetBlock = null;
            pauseSteps = 14;
        }
    }

    private void sieveBlockAt(BlockPos pos) {
        if (!(golem.level() instanceof ServerLevel serverLevel)) return;
        BlockState cur = serverLevel.getBlockState(pos);
        if (!BlockProcessingRecipes.canSieve(cur.getBlock())) return;
        if (!sieveOutputAllowed(cur.getBlock())) return;
        // Tudo o que sai vai junto para a entrega, mesmo o que o filtro não pediu: nada some (D116).
        List<ItemStack> drops = BlockProcessingRecipes.rollSieve(cur.getBlock(), golem.getRandom());
        if (!roomFor(drops)) return;
        serverLevel.removeBlock(pos, false);
        for (ItemStack d : drops) golem.stowInLoad(d);
        serverLevel.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, cur),
                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 10, 0.3, 0.25, 0.3, 0.04);
        serverLevel.playSound(null, pos, SoundEvents.SAND_BREAK, SoundSource.BLOCKS, 0.7F, 1.2F);
        golem.swing(InteractionHand.MAIN_HAND);
        golem.drainWind(2);
    }

    @Nullable
    private BlockPos findSieveBlock() {
        BoundingBox area = golem.getWorkArea();
        BlockPos center = golem.getAreaCenter();
        if (area == null || center == null) return null;
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (int y = center.getY(); y <= area.maxY(); y++) {
            for (int x = area.minX(); x <= area.maxX(); x++) {
                for (int z = area.minZ(); z <= area.maxZ(); z++) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (isUnreachable(p) || isReservedByOther(p) || !isValidSieveBlock(p)) continue;
                    double d = golem.distanceToSqr(x + 0.5, y + 0.5, z + 0.5);
                    if (d < bestDist) {
                        bestDist = d;
                        best = p;
                    }
                }
            }
        }
        return best;
    }

    private boolean isValidSieveBlock(BlockPos pos) {
        Block block = golem.level().getBlockState(pos).getBlock();
        return BlockProcessingRecipes.canSieve(block) && sieveOutputAllowed(block);
    }

    /**
     * O filtro de entrega aceita algum produto que este bloco pode dar? Se não aceita nenhum, o golem
     * não peneira o bloco (D116). Sem lista no filtro, tudo passa.
     */
    private boolean sieveOutputAllowed(Block block) {
        PointFilter filter = golem.getFilter(true);
        if (!hasFilterList(filter)) return true;
        List<BlockProcessingRecipes.SieveDrop> outputs = BlockProcessingRecipes.allSieve().get(block);
        if (outputs == null) return false;
        for (BlockProcessingRecipes.SieveDrop drop : outputs) {
            if (filterMatches(filter, new ItemStack(drop.item()))) return true;
        }
        return false;
    }

    // ---------------------------------------------------------------- 6. Pá de Golem (Terra, Areia, Cascalho, Argila...)

    private void tickShovel() {
        BlockPos dropoff = golem.getDropoffPos();
        if (dropoff == null) {
            nothingToDo = true;
            return;
        }
        if (shouldDeliver(() -> findShovelBlock() == null)) {
            if (moveNear(dropoff)) {
                int moved = depositAllTo(dropoff);
                if (moved == 0 && golem.getLoadCount() > 0) nothingToDo = true;
                else pauseSteps = 4;
            }
            return;
        }

        if (targetBlock == null || !isShovelableBlock(targetBlock)) {
            release(targetBlock);
            targetBlock = findShovelBlock();
            if (targetBlock == null) {
                if (golem.getLoadCount() == 0) nothingToDo = true;
                return;
            }
            reserve(targetBlock);
        }

        if (moveNear(targetBlock)) {
            digBlockAt(targetBlock);
            release(targetBlock);
            targetBlock = null;
            pauseSteps = 8;
        }
    }

    private void digBlockAt(BlockPos pos) {
        if (!(golem.level() instanceof ServerLevel serverLevel)) return;
        BlockState state = serverLevel.getBlockState(pos);
        if (!isShovelableBlock(pos)) return;
        List<ItemStack> drops = Block.getDrops(state, serverLevel, pos, serverLevel.getBlockEntity(pos),
                golem, new ItemStack(Items.IRON_SHOVEL));
        if (!roomFor(drops)) return;
        serverLevel.destroyBlock(pos, false, golem);
        for (ItemStack drop : drops) golem.stowInLoad(drop);
        golem.swing(InteractionHand.MAIN_HAND);
        golem.drainWind(2);
    }

    @Nullable
    private BlockPos findShovelBlock() {
        BoundingBox area = golem.getWorkArea();
        if (area == null) return null;
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (int y = area.maxY(); y >= area.minY(); y--) {
            for (int x = area.minX(); x <= area.maxX(); x++) {
                for (int z = area.minZ(); z <= area.maxZ(); z++) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (isUnreachable(p) || isReservedByOther(p) || !isShovelableBlock(p)) continue;
                    double d = golem.distanceToSqr(x + 0.5, y + 0.5, z + 0.5);
                    if (d < bestDist) {
                        bestDist = d;
                        best = p;
                    }
                }
            }
        }
        return best;
    }

    private boolean isShovelableBlock(BlockPos pos) {
        Level level = golem.level();
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || !state.is(BlockTags.MINEABLE_WITH_SHOVEL)) return false;
        if (state.getDestroySpeed(level, pos) < 0.0F) return false;
        Block b = state.getBlock();
        if (b instanceof StationControllerBlock || b instanceof StructurePartBlock
                || b instanceof GolemPortBlock || b instanceof RotationPortBlock
                || b == ModBlocks.UPGRADE_PORT.get()) {
            return false;
        }
        if (golem.hasPickupPos(pos) || golem.hasDropoffPos(pos)) return false;
        // Não cava o bloco diretamente sob os próprios pés para não se prender num buraco.
        if (pos.equals(golem.blockPosition().below())) return false;

        PointFilter filter = golem.getFilter(true);
        if (hasFilterList(filter)) {
            if (filterMatches(filter, new ItemStack(b))) return true;
            if (b == Blocks.CLAY && filterMatches(filter, new ItemStack(Items.CLAY_BALL))) return true;
            if (b == Blocks.SNOW_BLOCK && filterMatches(filter, new ItemStack(Items.SNOWBALL))) return true;
            return false;
        }
        return true;
    }

    // ---------------------------------------------------------------- 7. Vara de Pesca (Pesca na Área com Água)

    private void tickFisher() {
        BlockPos dropoff = golem.getDropoffPos();
        if (dropoff == null) {
            nothingToDo = true;
            return;
        }
        // O filtro de entrega não aceita nada que a pesca dá: não pesca (D116). Entrega o que já tem.
        boolean fishingAllowed = fishingOutputAllowed();
        if (!fishingAllowed && golem.getLoadCount() == 0) {
            nothingToDo = true;
            return;
        }
        if (!fishingAllowed || golem.getLoadCount() >= FISHING_BATCH_DELIVER
                || shouldDeliver(() -> findWaterForFishing() == null)) {
            if (moveNear(dropoff)) {
                int moved = depositAllTo(dropoff);
                if (moved == 0 && golem.getLoadCount() > 0) nothingToDo = true;
                else pauseSteps = 4;
            }
            return;
        }

        if (targetBlock == null || !isFishingWater(targetBlock)) {
            targetBlock = findWaterForFishing();
            fishingTicks = 0;
            if (targetBlock == null) {
                if (golem.getLoadCount() == 0) nothingToDo = true;
                return;
            }
        }

        if (moveNear(targetBlock)) {
            fishingTicks++;
            if (golem.level() instanceof ServerLevel server) {
                if (fishingTicks % 15 == 0) {
                    server.sendParticles(ParticleTypes.SPLASH,
                            targetBlock.getX() + 0.5, targetBlock.getY() + 1.0, targetBlock.getZ() + 0.5,
                            4, 0.25, 0.1, 0.25, 0.04);
                }
                if (fishingTicks >= FISHING_DURATION_TICKS) {
                    fishingTicks = 0;
                    // O que vier vai junto para a entrega, mesmo fora do filtro: nada some (D116).
                    golem.stowInLoad(rollFishingCatch());
                    server.sendParticles(ParticleTypes.BUBBLE_POP,
                            targetBlock.getX() + 0.5, targetBlock.getY() + 1.0, targetBlock.getZ() + 0.5,
                            6, 0.2, 0.15, 0.2, 0.03);
                    server.playSound(null, targetBlock, SoundEvents.FISHING_BOBBER_SPLASH, SoundSource.NEUTRAL, 0.6F, 1.1F);
                    golem.swing(InteractionHand.MAIN_HAND);
                    golem.drainWind(4);
                    pauseSteps = 6;
                }
            }
        }
    }

    @Nullable
    private BlockPos findWaterForFishing() {
        BoundingBox area = golem.getWorkArea();
        if (area == null) return null;
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (int y = area.minY(); y <= area.maxY(); y++) {
            for (int x = area.minX(); x <= area.maxX(); x++) {
                for (int z = area.minZ(); z <= area.maxZ(); z++) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (isUnreachable(p) || !isFishingWater(p)) continue;
                    double d = golem.distanceToSqr(x + 0.5, y + 0.5, z + 0.5);
                    if (d < bestDist) {
                        bestDist = d;
                        best = p;
                    }
                }
            }
        }
        return best;
    }

    private boolean isFishingWater(BlockPos pos) {
        return golem.level().getFluidState(pos).is(Fluids.WATER)
                && golem.level().getBlockState(pos.above()).isAir();
    }

    /** Tudo o que a pesca pode dar (os mesmos itens de {@link #rollFishingCatch}). */
    private static final List<net.minecraft.world.item.Item> FISHING_CATCHES = List.of(
            Items.COD, Items.SALMON, Items.PUFFERFISH, Items.TROPICAL_FISH, Items.INK_SAC, Items.LEATHER,
            Items.STRING, Items.NAUTILUS_SHELL, Items.NAME_TAG, Items.SADDLE);

    private boolean fishingAllowed = true;
    private long fishingAllowedCheckedAt = -1000L;

    /** O filtro de entrega aceita algo da pesca? Conferido a cada 2 s (o filtro quase nunca muda). */
    private boolean fishingOutputAllowed() {
        long now = golem.level().getGameTime();
        if (now - fishingAllowedCheckedAt < 40) return fishingAllowed;
        fishingAllowedCheckedAt = now;
        PointFilter filter = golem.getFilter(true);
        fishingAllowed = !hasFilterList(filter);
        if (!fishingAllowed) {
            for (net.minecraft.world.item.Item item : FISHING_CATCHES) {
                if (filterMatches(filter, new ItemStack(item))) {
                    fishingAllowed = true;
                    break;
                }
            }
        }
        return fishingAllowed;
    }

    private ItemStack rollFishingCatch() {
        int roll = golem.getRandom().nextInt(100);
        if (roll < 42) return new ItemStack(Items.COD);
        if (roll < 64) return new ItemStack(Items.SALMON);
        if (roll < 74) return new ItemStack(Items.PUFFERFISH);
        if (roll < 78) return new ItemStack(Items.TROPICAL_FISH);
        if (roll < 84) return new ItemStack(Items.INK_SAC);
        if (roll < 88) return new ItemStack(Items.LEATHER);
        if (roll < 92) return new ItemStack(Items.STRING);
        if (roll < 96) return new ItemStack(Items.NAUTILUS_SHELL);
        if (roll < 98) return new ItemStack(Items.NAME_TAG);
        return new ItemStack(Items.SADDLE);
    }

    // ---------------------------------------------------------------- navegação, depósito e reservas

    private boolean moveNear(BlockPos target) {
        if (golem.isNear(target)) {
            golem.getNavigation().stop();
            pathTarget = null;
            travelSteps = 0;
            golem.getLookControl().setLookAt(Vec3.atCenterOf(target));
            return true;
        }
        travelSteps++;
        if (repathCooldown > 0) repathCooldown--;
        boolean needsPath = !target.equals(pathTarget) || golem.getNavigation().isDone();
        if (needsPath && repathCooldown == 0) {
            repathCooldown = MIN_REPATH_INTERVAL;
            pathTarget = target;
            golem.getNavigation().moveToBlock(target, speed);
        }
        return false;
    }

    private int depositAllTo(BlockPos chestPos) {
        IItemHandler handler = golem.level().getCapability(Capabilities.ItemHandler.BLOCK, chestPos, null);
        if (handler == null) return 0;
        int totalMoved = 0;
        for (ItemStack s : List.copyOf(golem.getLoad())) {
            if (s.isEmpty()) continue;
            int before = s.getCount();
            ItemStack rem = ItemHandlerHelper.insertItemStacked(handler, s.copy(), false);
            int inserted = before - rem.getCount();
            if (inserted > 0) {
                golem.takeFromLoad(st -> ItemStack.isSameItemSameComponents(st, s), inserted);
                totalMoved += inserted;
            }
        }
        if (totalMoved > 0) golem.swing(InteractionHand.MAIN_HAND);
        if (golem.getLoadCount() == 0) deliverFirst = false;
        return totalMoved;
    }

    /**
     * Já é hora de ir entregar? Sim com a carga cheia, depois que um produto não coube, ou quando não
     * sobrou trabalho na área ({@code areaDone} só é consultado uma vez: a resposta vale até esvaziar).
     */
    private boolean shouldDeliver(java.util.function.BooleanSupplier areaDone) {
        if (golem.getLoadCount() <= 0) {
            deliverFirst = false;
            return false;
        }
        if (deliverFirst || golem.getLoadRoom() <= 0) return true;
        if (targetBlock == null && areaDone.getAsBoolean()) deliverFirst = true;
        return deliverFirst;
    }

    /**
     * O produto cabe na carga? Se não couber e o golem já leva algo, ele entrega antes e o bloco fica
     * intacto (cheio = parar e esperar). Com a carga vazia, o produto vai inteiro mesmo que passe um
     * pouco da capacidade: assim nada cai no chão e nenhum bloco fica para sempre sem ser trabalhado.
     */
    private boolean roomFor(List<ItemStack> drops) {
        int total = 0;
        for (ItemStack drop : drops) total += drop.getCount();
        if (total <= golem.getLoadRoom() || golem.getLoadCount() == 0) return true;
        deliverFirst = true;
        return false;
    }

    /** Esquece as reservas de blocos (o servidor fechou: a próxima partida pode ser outro mundo). */
    public static void clearReservations() {
        RESERVATIONS.clear();
        lastCleanupTick = 0L;
    }

    private boolean isUnreachable(BlockPos pos) {
        Long until = unreachable.get(pos);
        if (until == null) return false;
        if (golem.level().getGameTime() >= until) {
            unreachable.remove(pos);
            return false;
        }
        return true;
    }

    private void reserve(BlockPos pos) {
        long now = golem.level().getGameTime();
        if (now - lastCleanupTick > 200L) {
            lastCleanupTick = now;
            RESERVATIONS.entrySet().removeIf(e -> e.getValue().untilTick() <= now);
        }
        RESERVATIONS.put(pos.immutable(), new Reservation(golem.getUUID(), now + RESERVE_TICKS));
    }

    private void release(@Nullable BlockPos pos) {
        if (pos == null) return;
        Reservation r = RESERVATIONS.get(pos);
        if (r != null && r.golemId().equals(golem.getUUID())) {
            RESERVATIONS.remove(pos);
        }
    }

    private boolean isReservedByOther(BlockPos pos) {
        Reservation r = RESERVATIONS.get(pos);
        if (r == null) return false;
        if (r.untilTick() <= golem.level().getGameTime()) {
            RESERVATIONS.remove(pos);
            return false;
        }
        return !r.golemId().equals(golem.getUUID());
    }
}
