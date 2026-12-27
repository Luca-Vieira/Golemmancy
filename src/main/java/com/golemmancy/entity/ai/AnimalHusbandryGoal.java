package com.golemmancy.entity.ai;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.UUID;

import javax.annotation.Nullable;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.BaseGolem;
import com.golemmancy.logistics.PointFilter;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * IA unificada e otimizada para as 4 peças de pecuária automatizada (§3.2 e §6):
 * <ul>
 *   <li><b>Tesoura de Golem:</b> tosquia ovelhas prontas na Área e entrega lã no ponto de entrega.</li>
 *   <li><b>Balde de Madeira:</b> busca baldes vazios no ponto de coleta, ordenha vacas/coguvacas
 *       (ou coleta água) e entrega Baldes de Leite / Água no ponto de entrega.</li>
 *   <li><b>Cesto de Ração:</b> busca comida no ponto de coleta e reproduz animais respeitando o teto
 *       populacional da espécie (padrão 12, ou o valor "Manter X" do filtro).</li>
 *   <li><b>Cutelo de Golem (exige Cérebro Simples):</b> abate apenas o excedente de animais adultos
 *       da etiqueta {@code golemmancy:farm_animals}, nunca matando filhotes, animais nomeados nem
 *       as matrizes mínimas (padrão 4 adultos, ou o valor "Manter X" do filtro de entrega).</li>
 * </ul>
 */
public class AnimalHusbandryGoal extends Goal {
    /** Etiqueta de dados com os animais de fazenda elegíveis para abate controlado (§6). */
    public static final TagKey<EntityType<?>> FARM_ANIMALS =
            TagKey.create(Registries.ENTITY_TYPE, Golemmancy.id("farm_animals"));

    public static final int DEFAULT_BREED_CAP = 12;
    public static final int DEFAULT_MIN_KEEP = 4;

    private static final int IDLE_SCAN_INTERVAL = 40;
    private static final int MAX_TRAVEL_STEPS = 200;
    private static final int MIN_REPATH_INTERVAL = 10;
    private static final long RESERVE_TICKS = 160L;
    private static final long UNREACHABLE_TICKS = 600L;
    private static final long MILK_COOLDOWN_TICKS = 600L;

    private record Reservation(UUID golemId, long untilTick) {}
    private static final Map<UUID, Reservation> ANIMAL_RESERVATIONS = new HashMap<>();
    private static final Map<UUID, Long> MILKED_UNTIL = new HashMap<>();
    private static long lastCleanupTick;

    private final BaseGolem golem;
    private final double speed;

    private int scanCooldown;
    private int repathCooldown;
    private int travelSteps;
    private int pauseSteps;
    private boolean nothingToDo;
    private boolean fetchingSupplies;
    /**
     * Já decidiu ir entregar (carga cheia ou nada mais a fazer na área). Mantido até a entrega acabar,
     * para não procurar animais e fontes a cada passo enquanto anda até o baú (AGENTS.md §6).
     */
    private boolean deliverFirst;

    @Nullable private Animal targetAnimal;
    @Nullable private BlockPos targetWater;
    @Nullable private BlockPos targetLava;
    @Nullable private BlockPos pathTarget;
    private final Map<UUID, Long> unreachableAnimals = new HashMap<>();

    public AnimalHusbandryGoal(BaseGolem golem, double speed) {
        this.golem = golem;
        this.speed = speed;
        this.scanCooldown = golem.getRandom().nextInt(IDLE_SCAN_INTERVAL);
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!golem.isRancher()) return false;
        if (golem.consumeOrdersChanged()) {
            scanCooldown = 0;
            unreachableAnimals.clear();
        }
        // Se já carrega produto para entregar (lã, balde cheio ou carne), vai entregar imediatamente.
        if (hasDeliverableProduct() && golem.getDropoffPos() != null) {
            return true;
        }
        if (--scanCooldown > 0) return false;
        scanCooldown = IDLE_SCAN_INTERVAL;
        return planNextAction();
    }

    @Override
    public boolean canContinueToUse() {
        return golem.isRancher() && !nothingToDo && travelSteps < MAX_TRAVEL_STEPS;
    }

    @Override
    public void start() {
        travelSteps = 0;
        repathCooldown = 0;
        pauseSteps = 0;
        nothingToDo = false;
        pathTarget = null;
        if (targetAnimal != null) reserve(targetAnimal.getUUID());
    }

    @Override
    public void stop() {
        golem.getNavigation().stop();
        if (travelSteps >= MAX_TRAVEL_STEPS && targetAnimal != null) {
            unreachableAnimals.put(targetAnimal.getUUID(), golem.level().getGameTime() + UNREACHABLE_TICKS);
        }
        if (targetAnimal != null) release(targetAnimal.getUUID());
        targetAnimal = null;
        targetWater = null;
        targetLava = null;
        pathTarget = null;
        fetchingSupplies = false;
        deliverFirst = false;
    }

    @Override
    public void tick() {
        if (pauseSteps > 0) {
            pauseSteps--;
            return;
        }
        if (golem.isShearer()) {
            tickShearer();
        } else if (golem.isMilker()) {
            tickMilker();
        } else if (golem.isBreeder()) {
            tickBreeder();
        } else if (golem.isButcher()) {
            tickButcher();
        } else {
            nothingToDo = true;
        }
    }

    // ---------------------------------------------------------------- planejamento inicial

    private boolean planNextAction() {
        fetchingSupplies = false;
        targetAnimal = null;
        targetWater = null;
        targetLava = null;

        if (golem.isShearer()) {
            if (golem.getDropoffPos() == null) return false;
            if (golem.getLoadCount() > 0) return true;
            targetAnimal = findShearableSheep();
            return targetAnimal != null;
        }

        if (golem.isMilker()) {
            if (golem.getDropoffPos() == null) return false;
            if (hasDeliverableProduct()) return true;
            if (!hasEmptyBucket() && (golem.getPickupPos() == null || !sourceHasItem(golem.getPickupPos(), Items.BUCKET))) {
                return false;
            }
            if (golem.isIronBucketWorker()) {
                targetLava = findLavaSourceInArea();
            }
            if (targetLava == null) {
                targetAnimal = findMilkableCow();
            }
            if (targetLava == null && targetAnimal == null) {
                targetWater = findWaterSourceInArea();
            }
            if (targetLava == null && targetAnimal == null && targetWater == null) return false;
            if (!hasEmptyBucket()) fetchingSupplies = true;
            return true;
        }

        if (golem.isBreeder()) {
            if (golem.getPickupPos() == null && golem.getLoadCount() == 0) return false;
            targetAnimal = findBreedableAnimal();
            if (targetAnimal == null) return false;
            if (!carriesFoodFor(targetAnimal)) {
                if (golem.getPickupPos() != null && sourceHasFoodFor(golem.getPickupPos(), targetAnimal)) {
                    fetchingSupplies = true;
                    return true;
                }
                targetAnimal = null;
                return false;
            }
            return true;
        }

        if (golem.isButcher()) {
            if (golem.getDropoffPos() == null) return false;
            if (golem.getLoadCount() > 0) return true;
            targetAnimal = findButcherTarget();
            return targetAnimal != null;
        }

        return false;
    }

    private boolean hasDeliverableProduct() {
        if (golem.isShearer() || golem.isButcher()) {
            return golem.getLoadCount() > 0;
        }
        if (golem.isMilker()) {
            for (ItemStack s : golem.getLoad()) {
                if (s.is(Items.MILK_BUCKET) || s.is(Items.WATER_BUCKET) || s.is(Items.LAVA_BUCKET)) return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- 1. Tesoura de Golem

    private void tickShearer() {
        BlockPos dropoff = golem.getDropoffPos();
        if (dropoff == null) {
            nothingToDo = true;
            return;
        }
        if (shouldDeliver(golem.getLoadCount() > 0, () -> targetAnimal == null && findShearableSheep() == null)) {
            if (moveNearBlock(dropoff)) {
                int moved = depositAllTo(dropoff, false);
                if (moved == 0 && golem.getLoadCount() > 0) nothingToDo = true;
                else pauseSteps = 4;
            }
            return;
        }

        if (!(targetAnimal instanceof Sheep sheep) || !sheep.isAlive() || !sheep.readyForShearing()) {
            if (targetAnimal != null) release(targetAnimal.getUUID());
            targetAnimal = findShearableSheep();
            if (targetAnimal == null) {
                if (golem.getLoadCount() == 0) nothingToDo = true;
                return;
            }
            reserve(targetAnimal.getUUID());
        }

        if (moveNearEntity(targetAnimal)) {
            Sheep s = (Sheep) targetAnimal;
            // Só tosquia se o filtro de entrega aceitar a lã desta cor (D116): nada some.
            if (s.readyForShearing() && woolAllowed(s)) {
                s.setSheared(true);
                int count = 1 + golem.getRandom().nextInt(3);
                golem.stowInLoad(new ItemStack(woolForColor(s.getColor()), count)); // já saiu da ovelha: fica com ele mesmo passando um pouco da carga
                golem.level().playSound(null, s.blockPosition(), SoundEvents.SHEEP_SHEAR, SoundSource.NEUTRAL, 0.9F, 1.0F);
                golem.swing(InteractionHand.MAIN_HAND);
                golem.drainWind(2);
            }
            release(targetAnimal.getUUID());
            targetAnimal = null;
            pauseSteps = 12;
        }
    }

    @Nullable
    private Sheep findShearableSheep() {
        AABB box = areaBox();
        if (box == null) return null;
        Sheep best = null;
        double bestDist = Double.MAX_VALUE;
        for (Sheep s : golem.level().getEntitiesOfClass(Sheep.class, box)) {
            if (!s.isAlive() || !s.readyForShearing() || !woolAllowed(s)) continue;
            if (isUnreachable(s.getUUID()) || isReservedByOther(s.getUUID())) continue;
            double d = golem.distanceToSqr(s);
            if (d < bestDist) {
                bestDist = d;
                best = s;
            }
        }
        return best;
    }

    private static Item woolForColor(DyeColor color) {
        return switch (color) {
            case ORANGE -> Items.ORANGE_WOOL;
            case MAGENTA -> Items.MAGENTA_WOOL;
            case LIGHT_BLUE -> Items.LIGHT_BLUE_WOOL;
            case YELLOW -> Items.YELLOW_WOOL;
            case LIME -> Items.LIME_WOOL;
            case PINK -> Items.PINK_WOOL;
            case GRAY -> Items.GRAY_WOOL;
            case LIGHT_GRAY -> Items.LIGHT_GRAY_WOOL;
            case CYAN -> Items.CYAN_WOOL;
            case PURPLE -> Items.PURPLE_WOOL;
            case BLUE -> Items.BLUE_WOOL;
            case BROWN -> Items.BROWN_WOOL;
            case GREEN -> Items.GREEN_WOOL;
            case RED -> Items.RED_WOOL;
            case BLACK -> Items.BLACK_WOOL;
            default -> Items.WHITE_WOOL;
        };
    }

    // ---------------------------------------------------------------- 2. Balde de Madeira (Leite e Água)

    private void tickMilker() {
        BlockPos dropoff = golem.getDropoffPos();
        if (dropoff == null) {
            nothingToDo = true;
            return;
        }

        if (shouldDeliver(hasDeliverableProduct(), () -> !hasEmptyBucket()
                || (targetLava == null && targetAnimal == null && targetWater == null
                && (!golem.isIronBucketWorker() || findLavaSourceInArea() == null)
                && findMilkableCow() == null && findWaterSourceInArea() == null))) {
            if (moveNearBlock(dropoff)) {
                int moved = depositAllTo(dropoff, true);
                if (moved == 0 && hasDeliverableProduct()) nothingToDo = true;
                else pauseSteps = 4;
            }
            return;
        }

        if (fetchingSupplies || !hasEmptyBucket()) {
            BlockPos pickup = golem.getPickupPos();
            if (pickup == null) {
                nothingToDo = true;
                return;
            }
            if (moveNearBlock(pickup)) {
                boolean got = pullItemFrom(pickup, Items.BUCKET, Math.min(4, golem.getLoadRoom()));
                fetchingSupplies = false;
                if (!got) nothingToDo = true;
                else pauseSteps = 4;
            }
            return;
        }

        // Prioridade 0 (apenas Balde de Ferro): coletar fontes de Lava na área.
        if (golem.isIronBucketWorker()) {
            if (targetLava == null || !isLavaSource(targetLava)) {
                targetLava = findLavaSourceInArea();
            }
            if (targetLava != null) {
                if (moveNearBlock(targetLava)) {
                    if (!golem.takeFromLoad(s -> s.is(Items.BUCKET), 1).isEmpty()) {
                        golem.level().setBlockAndUpdate(targetLava, Blocks.AIR.defaultBlockState());
                        golem.addToLoad(new ItemStack(Items.LAVA_BUCKET));
                        golem.level().playSound(null, targetLava, SoundEvents.BUCKET_FILL_LAVA, SoundSource.BLOCKS, 0.8F, 1.0F);
                        golem.swing(InteractionHand.MAIN_HAND);
                        golem.drainWind(2);
                    }
                    targetLava = null;
                    pauseSteps = 12;
                }
                return;
            }
        }

        // Prioridade 1: ordenhar vacas/coguvacas.
        if (targetAnimal != null) {
            if (!(targetAnimal instanceof Cow cow) || !cow.isAlive() || cow.isBaby() || isMilkedRecently(cow.getUUID())) {
                release(targetAnimal.getUUID());
                targetAnimal = findMilkableCow();
                if (targetAnimal != null) reserve(targetAnimal.getUUID());
            }
        } else if (targetWater == null) {
            targetAnimal = findMilkableCow();
            if (targetAnimal != null) reserve(targetAnimal.getUUID());
        }

        if (targetAnimal != null) {
            if (moveNearEntity(targetAnimal)) {
                if (!golem.takeFromLoad(s -> s.is(Items.BUCKET), 1).isEmpty()) {
                    golem.addToLoad(new ItemStack(Items.MILK_BUCKET));
                    MILKED_UNTIL.put(targetAnimal.getUUID(), golem.level().getGameTime() + MILK_COOLDOWN_TICKS);
                    golem.level().playSound(null, targetAnimal.blockPosition(), SoundEvents.COW_MILK, SoundSource.NEUTRAL, 0.9F, 1.0F);
                    golem.swing(InteractionHand.MAIN_HAND);
                    golem.drainWind(2);
                }
                release(targetAnimal.getUUID());
                targetAnimal = null;
                pauseSteps = 12;
            }
            return;
        }

        // Prioridade 2: coletar água na área com baldes vazios.
        if (targetWater == null || !isWaterSource(targetWater)) {
            targetWater = findWaterSourceInArea();
        }
        if (targetWater != null) {
            if (moveNearBlock(targetWater)) {
                if (!golem.takeFromLoad(s -> s.is(Items.BUCKET), 1).isEmpty()) {
                    golem.addToLoad(new ItemStack(Items.WATER_BUCKET));
                    golem.level().playSound(null, targetWater, SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 0.8F, 1.0F);
                    golem.swing(InteractionHand.MAIN_HAND);
                    golem.drainWind(2);
                }
                targetWater = null;
                pauseSteps = 12;
            }
            return;
        }

        nothingToDo = true;
    }

    private boolean hasEmptyBucket() {
        for (ItemStack s : golem.getLoad()) {
            if (s.is(Items.BUCKET)) return true;
        }
        return false;
    }

    private boolean isMilkedRecently(UUID id) {
        Long until = MILKED_UNTIL.get(id);
        if (until == null) return false;
        if (golem.level().getGameTime() >= until) {
            MILKED_UNTIL.remove(id);
            return false;
        }
        return true;
    }

    @Nullable
    private Cow findMilkableCow() {
        AABB box = areaBox();
        if (box == null) return null;
        Cow best = null;
        double bestDist = Double.MAX_VALUE;
        for (Cow cow : golem.level().getEntitiesOfClass(Cow.class, box)) {
            if (!cow.isAlive() || cow.isBaby()) continue;
            if (isMilkedRecently(cow.getUUID()) || isUnreachable(cow.getUUID()) || isReservedByOther(cow.getUUID())) continue;
            double d = golem.distanceToSqr(cow);
            if (d < bestDist) {
                bestDist = d;
                best = cow;
            }
        }
        return best;
    }

    @Nullable
    private BlockPos findWaterSourceInArea() {
        BoundingBox area = golem.getWorkArea();
        if (area == null) return null;
        for (int y = area.minY(); y <= area.maxY(); y++) {
            for (int x = area.minX(); x <= area.maxX(); x++) {
                for (int z = area.minZ(); z <= area.maxZ(); z++) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (isWaterSource(p)) return p;
                }
            }
        }
        return null;
    }

    private boolean isWaterSource(BlockPos pos) {
        var fs = golem.level().getFluidState(pos);
        return fs.is(Fluids.WATER) && fs.isSource() && golem.level().getBlockState(pos).is(Blocks.WATER);
    }

    @Nullable
    private BlockPos findLavaSourceInArea() {
        BoundingBox area = golem.getWorkArea();
        if (area == null) return null;
        BlockPos best = null;
        double bestDist = Double.MAX_VALUE;
        for (int y = area.minY(); y <= area.maxY(); y++) {
            for (int x = area.minX(); x <= area.maxX(); x++) {
                for (int z = area.minZ(); z <= area.maxZ(); z++) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (!isLavaSource(p)) continue;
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

    private boolean isLavaSource(BlockPos pos) {
        var fs = golem.level().getFluidState(pos);
        return fs.is(Fluids.LAVA) && fs.isSource() && golem.level().getBlockState(pos).is(Blocks.LAVA);
    }

    // ---------------------------------------------------------------- 3. Cesto de Ração (Reprodução com teto)

    private void tickBreeder() {
        if (fetchingSupplies) {
            BlockPos pickup = golem.getPickupPos();
            if (pickup == null || targetAnimal == null || !targetAnimal.isAlive()) {
                nothingToDo = true;
                return;
            }
            if (moveNearBlock(pickup)) {
                boolean got = pullFoodFor(pickup, targetAnimal);
                fetchingSupplies = false;
                if (!got) nothingToDo = true;
                else pauseSteps = 4;
            }
            return;
        }

        if (targetAnimal == null || !isReadyToBreed(targetAnimal)) {
            if (targetAnimal != null) release(targetAnimal.getUUID());
            targetAnimal = findBreedableAnimal();
            if (targetAnimal == null) {
                nothingToDo = true;
                return;
            }
            reserve(targetAnimal.getUUID());
            if (!carriesFoodFor(targetAnimal)) {
                if (golem.getPickupPos() != null && sourceHasFoodFor(golem.getPickupPos(), targetAnimal)) {
                    fetchingSupplies = true;
                    return;
                }
                release(targetAnimal.getUUID());
                targetAnimal = null;
                nothingToDo = true;
                return;
            }
        }

        if (moveNearEntity(targetAnimal)) {
            if (isReadyToBreed(targetAnimal)) {
                Animal a = targetAnimal;
                ItemStack used = golem.takeFromLoad(a::isFood, 1);
                if (!used.isEmpty()) {
                    a.setInLove(null);
                    if (golem.level() instanceof ServerLevel server) {
                        server.sendParticles(ParticleTypes.HEART,
                                a.getX(), a.getY() + a.getBbHeight() + 0.2, a.getZ(), 5, 0.3, 0.2, 0.3, 0.02);
                    }
                    golem.level().playSound(null, a.blockPosition(), SoundEvents.GENERIC_EAT, SoundSource.NEUTRAL, 0.7F, 1.1F);
                    golem.swing(InteractionHand.MAIN_HAND);
                    golem.drainWind(2);
                }
            }
            release(targetAnimal.getUUID());
            targetAnimal = null;
            pauseSteps = 14;
        }
    }

    private int getBreedCap() {
        PointFilter pickupFilter = golem.getFilter(false);
        if (pickupFilter.amountMode() == PointFilter.Amount.KEEP) {
            return Math.max(2, pickupFilter.amount());
        }
        PointFilter dropFilter = golem.getFilter(true);
        if (dropFilter.amountMode() == PointFilter.Amount.KEEP) {
            return Math.max(2, dropFilter.amount());
        }
        return DEFAULT_BREED_CAP;
    }

    private boolean isReadyToBreed(Animal animal) {
        return animal.isAlive() && !animal.isBaby() && animal.getAge() == 0 && animal.canFallInLove();
    }

    @Nullable
    private Animal findBreedableAnimal() {
        AABB box = areaBox();
        if (box == null) return null;
        List<Animal> all = golem.level().getEntitiesOfClass(Animal.class, box, Animal::isAlive);
        if (all.isEmpty()) return null;

        int cap = getBreedCap();
        Map<EntityType<?>, Integer> counts = new HashMap<>();
        for (Animal a : all) {
            counts.merge(a.getType(), 1, Integer::sum);
        }

        Animal best = null;
        double bestDist = Double.MAX_VALUE;
        for (Animal a : all) {
            if (!isReadyToBreed(a)) continue;
            if (counts.getOrDefault(a.getType(), 0) >= cap) continue;
            if (isUnreachable(a.getUUID()) || isReservedByOther(a.getUUID())) continue;
            if (!carriesFoodFor(a) && (golem.getPickupPos() == null || !sourceHasFoodFor(golem.getPickupPos(), a))) {
                continue;
            }
            double d = golem.distanceToSqr(a);
            if (d < bestDist) {
                bestDist = d;
                best = a;
            }
        }
        return best;
    }

    private boolean carriesFoodFor(Animal animal) {
        for (ItemStack s : golem.getLoad()) {
            if (!s.isEmpty() && animal.isFood(s)) return true;
        }
        return false;
    }

    private boolean sourceHasFoodFor(BlockPos pos, Animal animal) {
        IItemHandler handler = golem.level().getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
        if (handler == null) return false;
        for (int i = 0; i < handler.getSlots(); i++) {
            ItemStack s = handler.getStackInSlot(i);
            if (!s.isEmpty() && animal.isFood(s) && filterAllows(false, s)) return true;
        }
        return false;
    }

    private boolean pullFoodFor(BlockPos pos, Animal animal) {
        IItemHandler handler = golem.level().getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
        if (handler == null) return false;
        int want = Math.min(8, golem.getLoadRoom());
        if (want <= 0) return false;
        for (int i = 0; i < handler.getSlots(); i++) {
            ItemStack s = handler.getStackInSlot(i);
            if (s.isEmpty() || !animal.isFood(s) || !filterAllows(false, s)) continue;
            ItemStack pulled = handler.extractItem(i, Math.min(want, s.getCount()), false);
            if (!pulled.isEmpty()) {
                golem.addToLoad(pulled);
                golem.swing(InteractionHand.MAIN_HAND);
                return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- 4. Cutelo de Golem (Abate controlado)

    private void tickButcher() {
        BlockPos dropoff = golem.getDropoffPos();
        if (dropoff == null) {
            nothingToDo = true;
            return;
        }
        if (shouldDeliver(golem.getLoadCount() > 0, () -> targetAnimal == null && findButcherTarget() == null)) {
            if (moveNearBlock(dropoff)) {
                int moved = depositAllTo(dropoff, false);
                if (moved == 0 && golem.getLoadCount() > 0) nothingToDo = true;
                else pauseSteps = 4;
            }
            return;
        }

        if (targetAnimal == null || !isEligibleForButcher(targetAnimal)) {
            if (targetAnimal != null) release(targetAnimal.getUUID());
            targetAnimal = findButcherTarget();
            if (targetAnimal == null) {
                if (golem.getLoadCount() == 0) nothingToDo = true;
                return;
            }
            reserve(targetAnimal.getUUID());
        }

        if (moveNearEntity(targetAnimal)) {
            Animal victim = targetAnimal;
            if (isEligibleForButcher(victim) && hasSurplusOf(victim.getType()) && butcherProductAllowed(victim)) {
                Vec3 dropCenter = victim.position();
                victim.hurt(golem.damageSources().mobAttack(golem), 100.0F);
                golem.swing(InteractionHand.MAIN_HAND);
                golem.drainWind(4);
                collectNearbyDrops(dropCenter);
            }
            release(victim.getUUID());
            targetAnimal = null;
            pauseSteps = 16;
        }
    }

    private int getMinKeepAdults() {
        PointFilter dropFilter = golem.getFilter(true);
        if (dropFilter.amountMode() == PointFilter.Amount.KEEP) {
            return Math.max(2, dropFilter.amount());
        }
        return DEFAULT_MIN_KEEP;
    }

    private boolean isEligibleForButcher(Animal animal) {
        return animal.isAlive()
                && !animal.isBaby()
                && !animal.hasCustomName()
                && animal.getType().is(FARM_ANIMALS);
    }

    private boolean hasSurplusOf(EntityType<?> type) {
        AABB box = areaBox();
        if (box == null) return false;
        int minKeep = getMinKeepAdults();
        int adults = 0;
        for (Animal a : golem.level().getEntitiesOfClass(Animal.class, box)) {
            if (a.getType() == type && a.isAlive() && !a.isBaby()) {
                adults++;
            }
        }
        return adults > minKeep;
    }

    @Nullable
    private Animal findButcherTarget() {
        AABB box = areaBox();
        if (box == null) return null;
        List<Animal> all = golem.level().getEntitiesOfClass(Animal.class, box, Animal::isAlive);
        if (all.isEmpty()) return null;

        int minKeep = getMinKeepAdults();
        Map<EntityType<?>, Integer> adultCounts = new HashMap<>();
        for (Animal a : all) {
            if (!a.isBaby() && a.getType().is(FARM_ANIMALS)) {
                adultCounts.merge(a.getType(), 1, Integer::sum);
            }
        }

        Animal best = null;
        double bestDist = Double.MAX_VALUE;
        for (Animal a : all) {
            if (!isEligibleForButcher(a)) continue;
            if (adultCounts.getOrDefault(a.getType(), 0) <= minKeep) continue;
            if (!butcherProductAllowed(a)) continue;
            if (isUnreachable(a.getUUID()) || isReservedByOther(a.getUUID())) continue;
            double d = golem.distanceToSqr(a);
            if (d < bestDist) {
                bestDist = d;
                best = a;
            }
        }
        return best;
    }

    private void collectNearbyDrops(Vec3 center) {
        AABB pickupBox = AABB.ofSize(center, 5.0, 3.0, 5.0);
        for (ItemEntity itemEntity : golem.level().getEntitiesOfClass(ItemEntity.class, pickupBox)) {
            if (!itemEntity.isAlive()) continue;
            ItemStack stack = itemEntity.getItem();
            if (stack.isEmpty()) continue;
            // Tudo o que o animal deixou vai junto (mesmo passando um pouco da carga e mesmo o que o filtro
            // não pediu): nada fica no chão (D116).
            golem.stowInLoad(stack);
            itemEntity.discard();
        }
    }

    // ---------------------------------------------------------------- utilitários de navegação, inventário e reservas

    @Nullable
    private AABB areaBox() {
        BoundingBox bb = golem.getWorkArea();
        if (bb == null) return null;
        return new AABB(bb.minX(), bb.minY(), bb.minZ(), bb.maxX() + 1, bb.maxY() + 2, bb.maxZ() + 1);
    }

    private boolean woolAllowed(Sheep sheep) {
        return filterAllows(true, new ItemStack(woolForColor(sheep.getColor())));
    }

    /**
     * O que cada animal pode deixar, por tabela de saque: algumas amostras da tabela, guardadas na primeira
     * vez (a ovelha de cada cor tem a sua). Limpo ao fechar o servidor, porque os dados podem mudar.
     */
    private static final Map<ResourceKey<LootTable>, Set<Item>> BUTCHER_PRODUCTS = new ConcurrentHashMap<>();
    private static final int LOOT_SAMPLES = 8;

    /** O filtro de entrega aceita algum produto deste animal? Se não aceita nenhum, não abate (D116). */
    private boolean butcherProductAllowed(Animal animal) {
        PointFilter filter = golem.getFilter(true);
        if (!hasFilterList(filter)) return true;
        if (!(golem.level() instanceof ServerLevel server)) return false;
        ResourceKey<LootTable> key = animal.getLootTable();
        Set<Item> products = BUTCHER_PRODUCTS.computeIfAbsent(key, k -> sampleLoot(server, animal, k));
        for (Item item : products) {
            if (filter.matches(new ItemStack(item), golem.getFilterSize())) return true;
        }
        return false;
    }

    private Set<Item> sampleLoot(ServerLevel server, Animal animal, ResourceKey<LootTable> key) {
        LootTable table = server.getServer().reloadableRegistries().getLootTable(key);
        LootParams params = new LootParams.Builder(server)
                .withParameter(LootContextParams.THIS_ENTITY, animal)
                .withParameter(LootContextParams.ORIGIN, animal.position())
                .withParameter(LootContextParams.DAMAGE_SOURCE, golem.damageSources().mobAttack(golem))
                .withOptionalParameter(LootContextParams.ATTACKING_ENTITY, golem)
                .withOptionalParameter(LootContextParams.DIRECT_ATTACKING_ENTITY, golem)
                .create(LootContextParamSets.ENTITY);
        Set<Item> items = new java.util.HashSet<>();
        for (int i = 0; i < LOOT_SAMPLES; i++) {
            for (ItemStack stack : table.getRandomItems(params)) {
                if (!stack.isEmpty()) items.add(stack.getItem());
            }
        }
        return Set.copyOf(items);
    }

    private boolean hasFilterList(PointFilter filter) {
        int slots = golem.getFilterSize();
        for (int i = 0; i < slots; i++) {
            if (!filter.getItem(i).isEmpty()) return true;
        }
        return false;
    }

    private boolean filterAllows(boolean dropoff, ItemStack stack) {
        return golem.getFilter(dropoff).matches(stack, golem.getFilterSize());
    }

    private boolean sourceHasItem(BlockPos pos, Item item) {
        IItemHandler handler = golem.level().getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
        if (handler == null) return false;
        for (int i = 0; i < handler.getSlots(); i++) {
            if (handler.getStackInSlot(i).is(item)) return true;
        }
        return false;
    }

    private boolean pullItemFrom(BlockPos pos, Item item, int max) {
        if (max <= 0) return false;
        IItemHandler handler = golem.level().getCapability(Capabilities.ItemHandler.BLOCK, pos, null);
        if (handler == null) return false;
        for (int i = 0; i < handler.getSlots(); i++) {
            ItemStack s = handler.getStackInSlot(i);
            if (!s.is(item)) continue;
            ItemStack pulled = handler.extractItem(i, Math.min(max, s.getCount()), false);
            if (!pulled.isEmpty()) {
                golem.addToLoad(pulled);
                golem.swing(InteractionHand.MAIN_HAND);
                return true;
            }
        }
        return false;
    }

    private int depositAllTo(BlockPos chestPos, boolean filledBucketsOnly) {
        IItemHandler handler = golem.level().getCapability(Capabilities.ItemHandler.BLOCK, chestPos, null);
        if (handler == null) return 0;
        int totalMoved = 0;
        for (ItemStack s : List.copyOf(golem.getLoad())) {
            if (s.isEmpty()) continue;
            if (filledBucketsOnly && !s.is(Items.MILK_BUCKET) && !s.is(Items.WATER_BUCKET) && !s.is(Items.LAVA_BUCKET)) continue;
            int before = s.getCount();
            ItemStack rem = ItemHandlerHelper.insertItemStacked(handler, s.copy(), false);
            int inserted = before - rem.getCount();
            if (inserted > 0) {
                golem.takeFromLoad(st -> ItemStack.isSameItemSameComponents(st, s), inserted);
                totalMoved += inserted;
            }
        }
        if (totalMoved > 0) golem.swing(InteractionHand.MAIN_HAND);
        return totalMoved;
    }

    /**
     * Já é hora de entregar? Sim com a carga cheia ou quando não sobrou trabalho ({@code workDone} é
     * consultado uma vez só; a decisão vale até o produto acabar).
     */
    private boolean shouldDeliver(boolean hasProduct, java.util.function.BooleanSupplier workDone) {
        if (!hasProduct) {
            deliverFirst = false;
            return false;
        }
        if (deliverFirst || golem.getLoadRoom() <= 0) return true;
        if (workDone.getAsBoolean()) deliverFirst = true;
        return deliverFirst;
    }

    /** Esquece reservas e ordenhas (o servidor fechou: a próxima partida pode ser outro mundo). */
    public static void clearReservations() {
        ANIMAL_RESERVATIONS.clear();
        MILKED_UNTIL.clear();
        BUTCHER_PRODUCTS.clear();
        lastCleanupTick = 0L;
    }

    private boolean moveNearBlock(BlockPos target) {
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

    private boolean moveNearEntity(Animal target) {
        double reach = 2.4 + target.getBbWidth() * 0.5;
        if (golem.distanceToSqr(target) <= reach * reach) {
            golem.getNavigation().stop();
            pathTarget = null;
            travelSteps = 0;
            golem.getLookControl().setLookAt(target, 30.0F, 30.0F);
            return true;
        }
        travelSteps++;
        if (repathCooldown > 0) repathCooldown--;
        if (repathCooldown == 0) {
            repathCooldown = MIN_REPATH_INTERVAL;
            golem.getNavigation().moveTo(target, speed);
        }
        return false;
    }

    private boolean isUnreachable(UUID id) {
        Long until = unreachableAnimals.get(id);
        if (until == null) return false;
        if (golem.level().getGameTime() >= until) {
            unreachableAnimals.remove(id);
            return false;
        }
        return true;
    }

    private void reserve(UUID id) {
        long now = golem.level().getGameTime();
        if (now - lastCleanupTick > 200L) {
            lastCleanupTick = now;
            ANIMAL_RESERVATIONS.entrySet().removeIf(e -> e.getValue().untilTick() <= now);
            MILKED_UNTIL.entrySet().removeIf(e -> e.getValue() <= now);
        }
        ANIMAL_RESERVATIONS.put(id, new Reservation(golem.getUUID(), now + RESERVE_TICKS));
    }

    private void release(UUID id) {
        Reservation r = ANIMAL_RESERVATIONS.get(id);
        if (r != null && r.golemId().equals(golem.getUUID())) {
            ANIMAL_RESERVATIONS.remove(id);
        }
    }

    private boolean isReservedByOther(UUID id) {
        Reservation r = ANIMAL_RESERVATIONS.get(id);
        if (r == null) return false;
        if (r.untilTick() <= golem.level().getGameTime()) {
            ANIMAL_RESERVATIONS.remove(id);
            return false;
        }
        return !r.golemId().equals(golem.getUUID());
    }
}
