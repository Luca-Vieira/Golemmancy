package com.golemmancy.entity.ai;

import java.util.EnumSet;
import java.util.List;

import javax.annotation.Nullable;

import org.joml.Vector3f;

import com.golemmancy.entity.BaseGolem;
import com.golemmancy.registry.ModBlocks;
import com.golemmancy.registry.ModItems;
import com.golemmancy.world.SugarBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/**
 * Habitat de Borboletas (§5.1): golem equipado com {@code Cata-Insetos} trabalha numa Área contendo
 * 1 Bloco de Açúcar cercado por pelo menos 4 flores em terreno plano (máx. 1 Bloco de Açúcar por chunk).
 *
 * <ul>
 *   <li>Sem entidades reais de borboleta: exibe apenas partículas coloridas e o golem passeia/pula.</li>
 *   <li>As flores em volta definem o tipo de borboleta capturada (Dourada, Celeste, Rubi ou Esmeralda).</li>
 *   <li>A cada 3 borboletas consome 1 carga do Bloco de Açúcar (24 borboletas por bloco) até ele sumir.</li>
 *   <li>Se uma condição falhar (flores quebradas ou >1 bloco na chunk), para e espera.</li>
 * </ul>
 */
public class ButterflyHabitatGoal extends Goal {
    public static final int MIN_FLOWERS = 4;
    public static final int CAPTURE_INTERVAL_TICKS = 60;
    private static final int IDLE_SCAN_INTERVAL = 40;
    private static final int MIN_REPATH_INTERVAL = 12;

    private final BaseGolem golem;
    private final double speed;

    private int scanCooldown;
    private int repathCooldown;
    private int captureTicks;
    private int wanderTicks;
    private int capturesSinceCharge;
    private boolean nothingToDo;
    @Nullable private Item butterfly;
    @Nullable private BlockPos butterflyPos;
    private int butterflyCheckedAt;
    @Nullable private BlockPos sugarPos;
    @Nullable private BlockPos wanderTarget;

    public ButterflyHabitatGoal(BaseGolem golem, double speed) {
        this.golem = golem;
        this.speed = speed;
        this.scanCooldown = golem.getRandom().nextInt(IDLE_SCAN_INTERVAL);
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!golem.isBugCatcher() || golem.getDropoffPos() == null) return false;
        if (golem.consumeOrdersChanged()) scanCooldown = 0;
        if (golem.getLoadCount() > 0) return true;
        if (--scanCooldown > 0) return false;
        scanCooldown = IDLE_SCAN_INTERVAL;
        sugarPos = findValidSugarBlock();
        return sugarPos != null;
    }

    @Override
    public boolean canContinueToUse() {
        return golem.isBugCatcher() && golem.getDropoffPos() != null && !nothingToDo;
    }

    @Override
    public void start() {
        nothingToDo = false;
        repathCooldown = 0;
        captureTicks = 0;
        wanderTicks = 0;
        wanderTarget = null;
    }

    @Override
    public void stop() {
        golem.getNavigation().stop();
        sugarPos = null;
        wanderTarget = null;
    }

    @Override
    public void tick() {
        BlockPos dropoff = golem.getDropoffPos();
        if (dropoff == null) {
            nothingToDo = true;
            return;
        }

        // Entrega no ponto de entrega quando carrega >= 4 borboletas, encheu, ou o habitat ficou inválido.
        if (golem.getLoadRoom() <= 0 || golem.getLoadCount() >= 4
                || (golem.getLoadCount() > 0 && (sugarPos == null || !isHabitatValid(sugarPos)))) {
            if (moveNear(dropoff)) {
                int moved = depositAllTo(dropoff);
                if (moved == 0 && golem.getLoadCount() > 0) nothingToDo = true;
            }
            return;
        }

        if (sugarPos == null || !isHabitatValid(sugarPos)) {
            sugarPos = findValidSugarBlock();
            if (sugarPos == null) {
                if (golem.getLoadCount() == 0) nothingToDo = true;
                return;
            }
        }

        // Passeia alegremente e dá pulinhos ao redor do Bloco de Açúcar enquanto captura borboletas!
        if (--wanderTicks <= 0 || wanderTarget == null) {
            wanderTicks = 30 + golem.getRandom().nextInt(25);
            int dx = golem.getRandom().nextInt(5) - 2;
            int dz = golem.getRandom().nextInt(5) - 2;
            wanderTarget = sugarPos.offset(dx, 0, dz);
        }
        if (repathCooldown > 0) repathCooldown--;
        if (repathCooldown == 0 && !golem.isNear(wanderTarget)) {
            repathCooldown = MIN_REPATH_INTERVAL;
            golem.getNavigation().moveToBlock(wanderTarget, speed);
        }

        if (golem.onGround() && golem.getRandom().nextInt(18) == 0) {
            golem.getJumpControl().jump();
            golem.swing(InteractionHand.MAIN_HAND);
        }

        // As flores quase nunca mudam: a borboleta do habitat é refeita a cada 2 s, não a cada passo.
        if (butterfly == null || golem.tickCount - butterflyCheckedAt >= 40 || !sugarPos.equals(butterflyPos)) {
            butterfly = chooseButterflyFor(sugarPos);
            butterflyCheckedAt = golem.tickCount;
            butterflyPos = sugarPos;
            if (butterfly == null) {
                nothingToDo = true;
                return;
            }
        }
        if ((golem.tickCount % 6) == 0 && golem.level() instanceof ServerLevel server) {
            Vector3f color = particleColorFor(butterfly);
            server.sendParticles(new DustParticleOptions(color, 1.1F),
                    sugarPos.getX() + 0.5 + (golem.getRandom().nextDouble() - 0.5) * 3.0,
                    sugarPos.getY() + 0.8 + golem.getRandom().nextDouble() * 1.2,
                    sugarPos.getZ() + 0.5 + (golem.getRandom().nextDouble() - 0.5) * 3.0,
                    2, 0.2, 0.2, 0.2, 0.01);
        }

        if (++captureTicks >= CAPTURE_INTERVAL_TICKS) {
            captureTicks = 0;
            ItemStack caught = new ItemStack(butterfly, 1);
            if (golem.getFilter(true).matches(caught, golem.getFilterSize())) {
                golem.addToLoad(caught);
            }
            golem.swing(InteractionHand.MAIN_HAND);
            golem.level().playSound(null, golem.blockPosition(), SoundEvents.BEE_LOOP, SoundSource.NEUTRAL, 0.35F, 1.6F);
            golem.drainWind(3);
            if (++capturesSinceCharge >= 3) {
                capturesSinceCharge = 0;
                SugarBlock.consumeCharge(golem.level(), sugarPos);
            }
        }
    }

    @Nullable
    private BlockPos findValidSugarBlock() {
        BoundingBox area = golem.getWorkArea();
        if (area == null) return null;
        for (int y = area.minY(); y <= area.maxY(); y++) {
            for (int x = area.minX(); x <= area.maxX(); x++) {
                for (int z = area.minZ(); z <= area.maxZ(); z++) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (golem.level().getBlockState(p).is(ModBlocks.SUGAR_BLOCK.get()) && isHabitatValid(p)) {
                        return p;
                    }
                }
            }
        }
        return null;
    }

    /** Valida as 3 regras do Habitat (§5.1): bloco existe, 4+ flores em volta e no máximo 1 Bloco de Açúcar na chunk. */
    public boolean isHabitatValid(BlockPos sugar) {
        Level level = golem.level();
        if (!level.getBlockState(sugar).is(ModBlocks.SUGAR_BLOCK.get())) return false;
        if (countFlowersAround(level, sugar) < MIN_FLOWERS) return false;
        return countSugarBlocksInChunk(level, sugar) <= 1;
    }

    public static int countFlowersAround(Level level, BlockPos center) {
        int flowers = 0;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                for (int dy = -1; dy <= 1; dy++) {
                    if (level.getBlockState(center.offset(dx, dy, dz)).is(BlockTags.FLOWERS)) {
                        flowers++;
                    }
                }
            }
        }
        return flowers;
    }

    public static int countSugarBlocksInChunk(Level level, BlockPos center) {
        ChunkPos cp = new ChunkPos(center);
        int minX = cp.getMinBlockX();
        int minZ = cp.getMinBlockZ();
        int minY = Math.max(level.getMinBuildHeight(), center.getY() - 4);
        int maxY = Math.min(level.getMaxBuildHeight() - 1, center.getY() + 4);
        int found = 0;
        for (int y = minY; y <= maxY; y++) {
            for (int x = minX; x < minX + 16; x++) {
                for (int z = minZ; z < minZ + 16; z++) {
                    if (level.getBlockState(new BlockPos(x, y, z)).is(ModBlocks.SUGAR_BLOCK.get())) {
                        found++;
                        if (found > 1) return found;
                    }
                }
            }
        }
        return found;
    }

    /**
     * Escolhe a borboleta pelas flores ao redor do Bloco de Açúcar ({@code recipe/butterfly_habitat/}): cada
     * flor conta para a primeira receita cujo ingrediente a aceita; ganha a receita com mais flores (empate: a
     * que vem antes). Sem nenhuma flor contada, vale a última receita. {@code null} se não há receitas.
     */
    @Nullable
    public Item chooseButterflyFor(BlockPos center) {
        Level level = golem.level();
        java.util.List<com.golemmancy.structure.MachineRecipe> table = com.golemmancy.structure.MachineRecipes.of(level,
                com.golemmancy.structure.MachineRecipe.Kind.BUTTERFLY_HABITAT);
        if (table.isEmpty()) return null;
        int[] counts = new int[table.size()];
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                for (int dy = -1; dy <= 1; dy++) {
                    net.minecraft.world.level.block.state.BlockState st = level.getBlockState(center.offset(dx, dy, dz));
                    if (st.isAir()) continue;
                    ItemStack asItem = new ItemStack(st.getBlock());
                    if (asItem.isEmpty()) continue;
                    for (int i = 0; i < table.size(); i++) {
                        var ing = table.get(i).ingredient(0);
                        if (ing != null && ing.ingredient().test(asItem)) {
                            counts[i]++;
                            break;
                        }
                    }
                }
            }
        }
        int best = table.size() - 1;
        int bestCount = 0;
        for (int i = 0; i < counts.length; i++) {
            if (counts[i] > bestCount) {
                bestCount = counts[i];
                best = i;
            }
        }
        ItemStack result = table.get(best).result();
        return result.isEmpty() ? null : result.getItem();
    }

    private static Vector3f particleColorFor(Item butterfly) {
        if (butterfly == ModItems.GOLDEN_BUTTERFLY.get()) return new Vector3f(1.0F, 0.85F, 0.15F);
        if (butterfly == ModItems.AZURE_BUTTERFLY.get()) return new Vector3f(0.25F, 0.65F, 1.0F);
        if (butterfly == ModItems.CRIMSON_BUTTERFLY.get()) return new Vector3f(0.95F, 0.20F, 0.30F);
        return new Vector3f(0.25F, 0.90F, 0.45F);
    }

    private boolean moveNear(BlockPos target) {
        if (golem.isNear(target)) {
            golem.getNavigation().stop();
            golem.getLookControl().setLookAt(Vec3.atCenterOf(target));
            return true;
        }
        if (repathCooldown > 0) repathCooldown--;
        if (repathCooldown == 0) {
            repathCooldown = MIN_REPATH_INTERVAL;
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
                var item = s.getItem();
                golem.takeFromLoad(st -> st.is(item), inserted);
                totalMoved += inserted;
            }
        }
        if (totalMoved > 0) golem.swing(InteractionHand.MAIN_HAND);
        return totalMoved;
    }
}
