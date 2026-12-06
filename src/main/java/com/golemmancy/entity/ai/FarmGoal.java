package com.golemmancy.entity.ai;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.BaseGolem;
import com.golemmancy.logistics.PointFilter;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BambooStalkBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CactusBlock;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.StemBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * Plantação: com o <b>Plantador</b> nos braços e uma <b>área</b> marcada pela Batuta, o golem
 * <ul>
 *   <li><b>colhe</b> o que está maduro e <b>replanta</b> na hora, com a semente que a própria colheita deu;</li>
 *   <li><b>planta</b> nos lugares vazios (ara a terra se preciso), lembrando o que havia em cada lugar.
 *       Sem sementes na carga, busca no ponto de <b>coleta</b> (azul); o filtro dele escolhe a semente;</li>
 *   <li>leva a colheita para o ponto de <b>entrega</b> (laranja) quando a carga enche ou o serviço acaba.</li>
 * </ul>
 *
 * <p>Regras de colheita: trigo, cenoura, batata e beterraba maduros (replanta); cana, cacto e bambu (deixa a
 * base); melancia e abóbora (deixa o caule); arbusto de frutas (deixa o arbusto); fungo do Nether e cacau
 * maduros (replanta). Lugares que ele não alcança são pulados até a próxima olhada na área.
 *
 * <p><b>Desempenho:</b> a área (no máximo 15 × 15 × 4 blocos) é lida inteira só de tempos em tempos
 * ({@link #SCAN_INTERVAL}), espalhado entre os golems; entre uma leitura e outra ele trabalha na lista que
 * guardou, conferindo cada lugar só ao chegar. O objetivo roda a cada 2 ticks.
 */
public class FarmGoal extends Goal {
    /** Sementes extras que o golem aceita plantar (para outros mods e o KubeJS): golemmancy:plantable. */
    public static final TagKey<Item> PLANTABLE = TagKey.create(Registries.ITEM, Golemmancy.id("plantable"));

    /** Passos (de 2 ticks) entre uma leitura da área e outra, quando não há serviço (40 passos ≈ 4 s). */
    private static final int SCAN_INTERVAL = 40;
    /** Tempo máximo tentando chegar a um lugar antes de desistir dele (100 passos ≈ 10 s). */
    private static final int MAX_TRAVEL_STEPS = 100;
    private static final int MIN_REPATH_INTERVAL = 10;
    /** Pausa depois de cada ação (colher, plantar...), para o trabalho ter ritmo (4 passos ≈ 0,4 s). */
    private static final int ACTION_PAUSE = 4;
    /** Só colhe com pelo menos este espaço livre na carga (uma colheita dá alguns itens). */
    private static final int HARVEST_ROOM = 3;

    private enum Task { HARVEST, PLANT, FETCH, DELIVER }

    private final BaseGolem golem;
    private final double speed;

    private final List<BlockPos> harvest = new ArrayList<>();
    private final List<BlockPos> empty = new ArrayList<>();
    /** Lugares que ele não conseguiu alcançar (pulados até a próxima leitura). */
    private final Set<BlockPos> unreachable = new HashSet<>();
    private int scanCooldown;
    private int pause;
    private int travelSteps;
    private int repathCooldown;
    /** O ponto de coleta não tinha nenhuma semente útil (não volta lá até a próxima leitura). */
    private boolean noSeedsAtPickup;
    /** A entrega estava cheia (espera até a próxima leitura). */
    private boolean dropoffFull;
    /** A próxima colheita não cabe na carga: entrega antes de colher de novo. */
    private boolean loadFull;
    /**
     * Algo mudou (leitura da área, ação feita) e vale escolher o próximo serviço. Sem isso, um golem
     * sem serviço não pensa: só espera a próxima leitura (é o caso mais comum, a plantação crescendo).
     */
    private boolean rethink;

    @Nullable private Task task;
    @Nullable private BlockPos target;
    @Nullable private BlockPos pathTarget;

    public FarmGoal(BaseGolem golem, double speed) {
        this.golem = golem;
        this.speed = speed;
        this.scanCooldown = golem.getRandom().nextInt(SCAN_INTERVAL);
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return golem.isFarmer();
    }

    @Override
    public boolean canContinueToUse() {
        return golem.isFarmer();
    }

    @Override
    public void stop() {
        golem.getNavigation().stop();
        task = null;
        target = null;
        pathTarget = null;
        harvest.clear();
        empty.clear();
    }

    @Override
    public void tick() {
        if (golem.consumeOrdersChanged()) {
            scanCooldown = 0;
            task = null;
            golem.getNavigation().stop();
        }
        if (pause > 0) {
            pause--;
            return;
        }
        BoundingBox area = golem.getWorkArea();
        if (area == null) return;
        if (task == null) {
            if (--scanCooldown <= 0) {
                scanCooldown = SCAN_INTERVAL;
                scan(area);
                rethink = true;
            }
            if (!rethink) return;
            rethink = false;
            chooseTask();
            if (task == null) return;
        }
        if (target == null) {
            task = null;
            rethink = true;
            return;
        }
        if (golem.isNear(target)) {
            golem.getNavigation().stop();
            pathTarget = null;
            golem.getLookControl().setLookAt(Vec3.atCenterOf(target));
            act(area);
            return;
        }
        if (++travelSteps > MAX_TRAVEL_STEPS) {
            // Não chega lá (outro curral, um muro...): pula esse lugar e segue com o resto.
            giveUpTarget();
            return;
        }
        if (repathCooldown > 0) repathCooldown--;
        if ((!target.equals(pathTarget) || golem.getNavigation().isDone()) && repathCooldown == 0) {
            repathCooldown = MIN_REPATH_INTERVAL;
            pathTarget = target;
            if (task == Task.HARVEST || task == Task.PLANT) {
                BlockPos stand = standingSpot(target);
                if (stand == null) {
                    giveUpTarget();
                    return;
                }
                // Até o lugar exato (não "perto dele"): de lá o braço alcança a planta.
                golem.getNavigation().moveToBlock(stand, speed, 0);
            } else {
                golem.getNavigation().moveToBlock(target, speed);
            }
        }
    }

    // ---------------------------------------------------------------- o que fazer agora

    private void chooseTask() {
        task = null;
        target = null;
        travelSteps = 0;
        // 1. Colher, se couber na carga.
        if (golem.getLoadRoom() >= HARVEST_ROOM && !loadFull) {
            BlockPos next = nearest(harvest);
            if (next != null) {
                start(Task.HARVEST, next);
                return;
            }
        }
        // 2. Plantar, com sementes da carga.
        if (!empty.isEmpty() && hasAnySeed()) {
            BlockPos next = nearestPlantable();
            if (next != null) {
                start(Task.PLANT, next);
                return;
            }
        }
        // 3. Levar a colheita (carga cheia, ou nada mais a fazer com ela).
        BlockPos dropoff = golem.getDropoffPos();
        boolean loadHasHarvest = golem.getLoad().stream().anyMatch(stack -> !isSeedFor(stack, empty));
        if (dropoff != null && !dropoffFull && golem.getLoadCount() > 0
                && (golem.getLoadRoom() < HARVEST_ROOM || loadFull || loadHasHarvest)) {
            start(Task.DELIVER, dropoff);
            return;
        }
        // 4. Buscar sementes para os lugares vazios.
        BlockPos pickup = golem.getPickupPos();
        if (pickup != null && !empty.isEmpty() && !noSeedsAtPickup && golem.getLoadRoom() > 0) {
            // Confere de longe antes de ir (como no transporte): não anda até um baú sem sementes.
            if (seedsAt(pickup)) start(Task.FETCH, pickup);
            else noSeedsAtPickup = true;
        }
    }

    private void start(Task newTask, BlockPos pos) {
        task = newTask;
        target = pos;
        travelSteps = 0;
    }

    private void giveUpTarget() {
        if (target != null && (task == Task.HARVEST || task == Task.PLANT)) {
            unreachable.add(target);
            harvest.remove(target);
            empty.remove(target);
        }
        golem.getNavigation().stop();
        task = null;
        target = null;
        pathTarget = null;
        pause = ACTION_PAUSE;
        rethink = true;
    }

    private void act(BoundingBox area) {
        Task current = task;
        BlockPos pos = target;
        task = null;
        target = null;
        rethink = true;
        if (current == null || pos == null) return;
        pause = ACTION_PAUSE;
        switch (current) {
            case HARVEST -> {
                if (harvestAt(pos)) {
                    harvest.remove(pos);
                    golem.swing(InteractionHand.MAIN_HAND);
                }
            }
            case PLANT -> {
                empty.remove(pos);
                if (plantAt(pos)) golem.swing(InteractionHand.MAIN_HAND);
            }
            case DELIVER -> deliver(pos);
            case FETCH -> fetch(pos);
        }
    }

    // ---------------------------------------------------------------- leitura da área

    /** Lê a área inteira: o que está maduro e onde dá para plantar. */
    private void scan(BoundingBox area) {
        harvest.clear();
        empty.clear();
        unreachable.clear();
        noSeedsAtPickup = false;
        dropoffFull = false;
        loadFull = false;
        var level = golem.level();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = area.minX(); x <= area.maxX(); x++) {
            for (int z = area.minZ(); z <= area.maxZ(); z++) {
                for (int y = area.minY(); y <= area.maxY(); y++) {
                    pos.set(x, y, z);
                    if (!level.isLoaded(pos)) continue;
                    BlockState state = level.getBlockState(pos);
                    if (isHarvestable(state, pos)) {
                        harvest.add(pos.immutable());
                    } else if (state.isAir() && isSoil(level.getBlockState(pos.below()))) {
                        empty.add(pos.immutable());
                    }
                }
            }
        }
    }

    /** Pode receber uma planta (arada, arável ou areia das almas). */
    private static boolean isSoil(BlockState ground) {
        return ground.is(Blocks.FARMLAND) || isTillable(ground) || ground.is(Blocks.SOUL_SAND);
    }

    /** Terra que o Plantador ara antes de plantar. */
    private static boolean isTillable(BlockState ground) {
        return ground.is(Blocks.DIRT) || ground.is(Blocks.GRASS_BLOCK);
    }

    private boolean isHarvestable(BlockState state, BlockPos pos) {
        Block block = state.getBlock();
        if (block instanceof CropBlock crop) return crop.isMaxAge(state);
        if (block instanceof NetherWartBlock) return state.getValue(NetherWartBlock.AGE) >= 3;
        if (block instanceof CocoaBlock) return state.getValue(CocoaBlock.AGE) >= 2;
        if (block instanceof SweetBerryBushBlock) return state.getValue(SweetBerryBushBlock.AGE) >= 2;
        if (state.is(Blocks.MELON) || state.is(Blocks.PUMPKIN)) return true;
        if (isTallPlant(block)) {
            // A base (o bloco de baixo da planta) com algo crescido em cima.
            var level = golem.level();
            return !level.getBlockState(pos.below()).is(block) && level.getBlockState(pos.above()).is(block);
        }
        return false;
    }

    private static boolean isTallPlant(Block block) {
        return block instanceof SugarCaneBlock || block instanceof CactusBlock || block instanceof BambooStalkBlock;
    }

    // ---------------------------------------------------------------- colher

    /**
     * Colhe e (quando for o caso) replanta. Falso se não colheu: não havia nada, ou a colheita não cabe
     * na carga (aí ele entrega primeiro e volta depois).
     */
    private boolean harvestAt(BlockPos pos) {
        ServerLevel level = (ServerLevel) golem.level();
        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();
        if (!isHarvestable(state, pos)) {
            harvest.remove(pos);
            return false;
        }
        // Primeiro vê o que a colheita dá, sem mexer no mundo.
        List<ItemStack> drops = new ArrayList<>();
        List<BlockPos> stalk = new ArrayList<>();
        if (isTallPlant(block)) {
            // De cima para baixo, para os blocos de cima não caírem como item.
            BlockPos top = pos.above();
            while (level.getBlockState(top.above()).is(block)) top = top.above();
            for (BlockPos p = top; p.getY() > pos.getY(); p = p.below()) {
                stalk.add(p);
                drops.addAll(Block.getDrops(level.getBlockState(p), level, p, null, golem, ItemStack.EMPTY));
            }
        } else if (block instanceof SweetBerryBushBlock) {
            int age = state.getValue(SweetBerryBushBlock.AGE);
            drops.add(new ItemStack(Items.SWEET_BERRIES, 1 + level.random.nextInt(2) + (age == 3 ? 1 : 0)));
        } else {
            drops.addAll(Block.getDrops(state, level, pos, null, golem, ItemStack.EMPTY));
        }
        BlockState replanted = replantState(state);
        Item seed = block.asItem();
        boolean seedInDrops = replanted != null && takeOne(drops, seed);
        int total = 0;
        for (ItemStack drop : drops) total += drop.getCount();
        if (total > golem.getLoadRoom() && golem.getLoadCount() > 0) {
            loadFull = true;
            return false;
        }

        // Agora colhe.
        if (!stalk.isEmpty()) {
            for (BlockPos p : stalk) level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
            level.levelEvent(2001, stalk.get(stalk.size() - 1), Block.getId(state));
        } else if (block instanceof SweetBerryBushBlock) {
            level.setBlock(pos, state.setValue(SweetBerryBushBlock.AGE, 1), Block.UPDATE_CLIENTS);
            level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 1.0F);
        } else {
            if (replanted != null && (seedInDrops || !golem.takeFromLoad(s -> s.is(seed), 1).isEmpty())) {
                level.setBlock(pos, replanted, Block.UPDATE_ALL);
                golem.rememberPlanted(pos, seed);
            } else {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                if (replanted != null) {
                    // Sem semente para replantar agora: lembra o que era e planta depois.
                    golem.rememberPlanted(pos, seed);
                    if (isSoil(level.getBlockState(pos.below()))) empty.add(pos.immutable());
                }
            }
            level.levelEvent(2001, pos, Block.getId(state)); // partículas e som de quebrar
        }
        for (ItemStack drop : drops) {
            ItemStack rest = golem.addToLoad(drop);
            // Não coube (só quando a colheita sozinha é maior que a carga): cai no chão ao lado do golem.
            if (!rest.isEmpty()) golem.spawnAtLocation(rest);
        }
        return true;
    }

    /** A planta de volta ao começo (nulo = não se replanta: melancia, abóbora...). */
    @Nullable
    private static BlockState replantState(BlockState state) {
        Block block = state.getBlock();
        if (block instanceof CropBlock crop) return crop.getStateForAge(0);
        if (block instanceof NetherWartBlock) return state.setValue(NetherWartBlock.AGE, 0);
        if (block instanceof CocoaBlock) return state.setValue(CocoaBlock.AGE, 0);
        return null;
    }

    private static boolean takeOne(List<ItemStack> drops, Item item) {
        if (item == Items.AIR) return false;
        for (ItemStack drop : drops) {
            if (drop.is(item) && !drop.isEmpty()) {
                drop.shrink(1);
                return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- plantar

    /** É uma semente que o golem sabe plantar? */
    public static boolean isSeed(ItemStack stack) {
        if (!(stack.getItem() instanceof BlockItem item)) return false;
        Block block = item.getBlock();
        return block instanceof CropBlock || block instanceof StemBlock || block instanceof NetherWartBlock
                || stack.is(PLANTABLE) || stack.is(ItemTags.VILLAGER_PLANTABLE_SEEDS);
    }

    /** A semente serve para algum desses lugares vazios? */
    private boolean isSeedFor(ItemStack stack, List<BlockPos> spots) {
        if (!isSeed(stack)) return false;
        for (BlockPos spot : spots) {
            if (canPlant(stack, spot)) return true;
        }
        return false;
    }

    private boolean hasAnySeed() {
        for (ItemStack stack : golem.getLoad()) {
            if (isSeed(stack)) return true;
        }
        return false;
    }

    /** O lugar vazio mais perto em que alguma semente da carga pode ir. */
    @Nullable
    private BlockPos nearestPlantable() {
        List<ItemStack> load = golem.getLoad();
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos spot : empty) {
            if (unreachable.contains(spot)) continue;
            double distance = golem.distanceToSqr(Vec3.atCenterOf(spot));
            if (distance >= bestDistance) continue;
            for (ItemStack stack : load) {
                if (canPlant(stack, spot)) {
                    best = spot;
                    bestDistance = distance;
                    break;
                }
            }
        }
        return best;
    }

    /** A semente pode ir neste lugar (contando que a terra seja arada antes)? */
    private boolean canPlant(ItemStack stack, BlockPos spot) {
        if (!isSeed(stack) || !(stack.getItem() instanceof BlockItem item)) return false;
        Block block = item.getBlock();
        BlockState ground = golem.level().getBlockState(spot.below());
        if (isTillable(ground)) return block instanceof CropBlock || block instanceof StemBlock || stack.is(PLANTABLE);
        return block.defaultBlockState().canSurvive(golem.level(), spot);
    }

    /** Planta no lugar (ara antes, se for terra). Prefere o que havia ali antes. */
    private boolean plantAt(BlockPos spot) {
        ServerLevel level = (ServerLevel) golem.level();
        if (!level.getBlockState(spot).isAir()) return false;
        Item remembered = golem.getPlanted(spot);
        ItemStack seed = ItemStack.EMPTY;
        if (remembered != null) seed = golem.takeFromLoad(s -> s.is(remembered) && canPlant(s, spot), 1);
        if (seed.isEmpty()) seed = golem.takeFromLoad(s -> canPlant(s, spot), 1);
        if (seed.isEmpty() || !(seed.getItem() instanceof BlockItem item)) return false;
        BlockPos below = spot.below();
        if (isTillable(level.getBlockState(below))) {
            level.setBlock(below, Blocks.FARMLAND.defaultBlockState(), Block.UPDATE_ALL);
            level.playSound(null, below, SoundEvents.HOE_TILL, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        BlockState planted = item.getBlock().defaultBlockState();
        if (!planted.canSurvive(level, spot)) {
            golem.addToLoad(seed); // não pegou: a semente volta
            return false;
        }
        level.setBlock(spot, planted, Block.UPDATE_ALL);
        level.playSound(null, spot, SoundEvents.CROP_PLANTED, SoundSource.BLOCKS, 1.0F, 1.0F);
        golem.rememberPlanted(spot, seed.getItem());
        return true;
    }

    // ---------------------------------------------------------------- baús

    /** Leva a carga para a entrega (as sementes que ainda servem ficam). */
    private void deliver(BlockPos pos) {
        IItemHandler inventory = inventoryAt(pos);
        if (inventory == null) {
            dropoffFull = true;
            return;
        }
        List<ItemStack> kept = new ArrayList<>();
        boolean moved = false;
        for (ItemStack stack : golem.getLoad()) {
            if (isSeedFor(stack, empty)) {
                kept.add(stack);
                continue;
            }
            ItemStack rest = ItemHandlerHelper.insertItemStacked(inventory, stack, false);
            if (rest.getCount() != stack.getCount()) moved = true;
            if (!rest.isEmpty()) kept.add(rest);
        }
        golem.setLoad(kept);
        if (moved) {
            loadFull = false;
            golem.swing(InteractionHand.MAIN_HAND);
            golem.level().playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.3F, 1.0F);
        } else {
            dropoffFull = true; // cheio = parar e esperar (até a próxima leitura da área)
        }
    }

    /** Busca sementes no ponto de coleta: primeiro as que estavam plantadas nos lugares vazios. */
    private void fetch(BlockPos pos) {
        IItemHandler inventory = inventoryAt(pos);
        if (inventory == null) {
            noSeedsAtPickup = true;
            return;
        }
        PointFilter filter = golem.getFilter(false);
        int size = golem.getFilterSize();
        int wanted = Math.min(golem.getLoadRoom(), empty.size());
        Set<Item> remembered = new HashSet<>();
        for (BlockPos spot : empty) {
            Item item = golem.getPlanted(spot);
            if (item != null) remembered.add(item);
        }
        boolean took = false;
        for (int pass = 0; pass < 2 && wanted > 0; pass++) {
            for (int slot = 0; slot < inventory.getSlots() && wanted > 0; slot++) {
                ItemStack available = inventory.getStackInSlot(slot);
                if (available.isEmpty() || !filter.matches(available, size)) continue;
                if (pass == 0 ? !remembered.contains(available.getItem()) : !isSeedFor(available, empty)) continue;
                ItemStack taken = inventory.extractItem(slot, Math.min(wanted, filter.perTripLimit()), false);
                if (taken.isEmpty()) continue;
                ItemStack rest = golem.addToLoad(taken);
                if (!rest.isEmpty()) inventory.insertItem(slot, rest, false);
                wanted -= taken.getCount() - rest.getCount();
                took = true;
            }
        }
        if (took) {
            golem.swing(InteractionHand.MAIN_HAND);
            golem.level().playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.3F, 1.0F);
        } else {
            noSeedsAtPickup = true;
        }
    }

    // ---------------------------------------------------------------- ajuda

    /**
     * Onde ficar de pé para mexer na planta: ao lado dela, na mesma altura ou um bloco abaixo (uma cana
     * em cima da areia, por exemplo), o lugar mais perto do golem. Sem lugar ao lado, em cima da própria
     * planta (dá para pisar numa plantação). Nulo = não há onde ficar.
     */
    @Nullable
    private BlockPos standingSpot(BlockPos plant) {
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int dy = 0; dy >= -1; dy--) {
            for (var direction : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                BlockPos spot = plant.relative(direction).above(dy);
                if (!canStand(spot)) continue;
                double distance = golem.distanceToSqr(Vec3.atBottomCenterOf(spot));
                if (distance < bestDistance) {
                    best = spot;
                    bestDistance = distance;
                }
            }
        }
        if (best == null && canStand(plant)) return plant;
        return best;
    }

    /** Dá para ficar de pé aqui? (Passagem livre de dois blocos, sem água, com chão firme embaixo.) */
    private boolean canStand(BlockPos pos) {
        var level = golem.level();
        BlockState feet = level.getBlockState(pos);
        if (!feet.getCollisionShape(level, pos).isEmpty() || !feet.getFluidState().isEmpty()) return false;
        BlockState head = level.getBlockState(pos.above());
        if (!head.getCollisionShape(level, pos.above()).isEmpty()) return false;
        BlockPos below = pos.below();
        return !level.getBlockState(below).getCollisionShape(level, below).isEmpty();
    }

    /** O ponto de coleta tem alguma semente (que passa no filtro) para os lugares vazios? */
    private boolean seedsAt(BlockPos pos) {
        IItemHandler inventory = inventoryAt(pos);
        if (inventory == null) return false;
        PointFilter filter = golem.getFilter(false);
        int size = golem.getFilterSize();
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack available = inventory.getStackInSlot(slot);
            if (!available.isEmpty() && filter.matches(available, size) && isSeedFor(available, empty)) return true;
        }
        return false;
    }

    @Nullable
    private BlockPos nearest(List<BlockPos> positions) {
        BlockPos best = null;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : positions) {
            if (unreachable.contains(pos)) continue;
            double distance = golem.distanceToSqr(Vec3.atCenterOf(pos));
            if (distance < bestDistance) {
                best = pos;
                bestDistance = distance;
            }
        }
        return best;
    }

    @Nullable
    private IItemHandler inventoryAt(BlockPos pos) {
        if (!golem.level().isLoaded(pos)) return null;
        return golem.level().getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
    }
}
