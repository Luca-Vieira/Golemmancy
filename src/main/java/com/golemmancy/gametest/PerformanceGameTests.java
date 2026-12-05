package com.golemmancy.gametest;

import java.util.ArrayList;
import java.util.List;

import com.golemmancy.Golemmancy;
import com.golemmancy.debug.GolemTickTimer;
import com.golemmancy.entity.StrawGolem;
import com.golemmancy.registry.ModEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Teste de carga: mede quanto tempo o servidor gasta por tick com muitos golems trabalhando.
 * Cada lote roda sozinho, então "com golems" menos "sem golems" é o custo dos golems.
 * O resultado aparece no log como "[desempenho]".
 */
@GameTestHolder(Golemmancy.MODID)
@PrefixGameTestTemplate(false)
public class PerformanceGameTests {
    private static final String AREA = "empty_32x4x32";
    private static final int GOLEMS = 150;
    private static final int CHESTS_PER_SIDE = 16;
    /** Espera tudo entrar em movimento antes de começar a cronometrar. */
    private static final int WARMUP = 200;
    /** Cronometra o tick dos golems de WARMUP até MEASURE_AT (400 ticks = 20 s de jogo). */
    private static final int MEASURE_AT = 600;

    @GameTest(template = AREA, batch = "perf_1_baseline", timeoutTicks = MEASURE_AT + 50)
    public static void perfBaselineWithoutGolems(GameTestHelper helper) {
        Scene scene = buildScene(helper);
        helper.runAtTickTime(WARMUP, GolemTickTimer::start);
        helper.runAtTickTime(MEASURE_AT, () -> report(helper, "sem golems", scene, 0));
    }

    @GameTest(template = AREA, batch = "perf_2_golems", timeoutTicks = MEASURE_AT + 50)
    public static void perfWith150WorkingGolems(GameTestHelper helper) {
        Scene scene = buildScene(helper);
        for (int i = 0; i < GOLEMS; i++) {
            BlockPos spawn = new BlockPos(2 + (i % 28), 1, 4 + (i / 28) * 4);
            StrawGolem golem = helper.spawn(ModEntities.STRAW_GOLEM.get(), spawn);
            golem.setPickupPos(helper.absolutePos(scene.pickups.get(i % CHESTS_PER_SIDE)));
            golem.setDropoffPos(helper.absolutePos(scene.dropoffs.get((i * 7) % CHESTS_PER_SIDE)));
        }
        helper.runAtTickTime(WARMUP, GolemTickTimer::start);
        helper.runAtTickTime(MEASURE_AT, () -> report(helper, GOLEMS + " golems trabalhando", scene, GOLEMS));
    }

    /** Golems sem rota: passeiam e olham em volta. É o caso mais comum numa base grande. */
    @GameTest(template = AREA, batch = "perf_3_idle", timeoutTicks = MEASURE_AT + 50)
    public static void perfWith150IdleGolems(GameTestHelper helper) {
        Scene scene = buildScene(helper);
        for (int i = 0; i < GOLEMS; i++) {
            helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(2 + (i % 28), 1, 4 + (i / 28) * 4));
        }
        helper.runAtTickTime(WARMUP, GolemTickTimer::start);
        helper.runAtTickTime(MEASURE_AT, () -> report(helper, GOLEMS + " golems parados", scene, GOLEMS));
    }

    /** Chão de pedra, uma fileira de baús de coleta cheios (z = 0) e uma de entrega vazios (z = 31). */
    private static Scene buildScene(GameTestHelper helper) {
        for (int x = 0; x < 32; x++) {
            for (int z = 0; z < 32; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            }
        }
        Scene scene = new Scene();
        for (int i = 0; i < CHESTS_PER_SIDE; i++) {
            BlockPos pickup = new BlockPos(i * 2, 1, 0);
            BlockPos dropoff = new BlockPos(i * 2, 1, 31);
            helper.setBlock(pickup, Blocks.CHEST);
            helper.setBlock(dropoff, Blocks.CHEST);
            ChestBlockEntity chest = helper.getBlockEntity(pickup);
            for (int slot = 0; slot < chest.getContainerSize(); slot++) {
                chest.setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
            }
            scene.pickups.add(pickup);
            scene.dropoffs.add(dropoff);
        }
        return scene;
    }

    private static void report(GameTestHelper helper, String label, Scene scene, int golems) {
        double mspt = helper.getLevel().getServer().getAverageTickTimeNanos() / 1_000_000.0;
        int delivered = 0;
        for (BlockPos pos : scene.dropoffs) {
            ChestBlockEntity chest = helper.getBlockEntity(pos);
            delivered += chest.countItem(Items.COBBLESTONE);
        }
        double micros = GolemTickTimer.stopAndGetMicrosPerGolemTick();
        Golemmancy.LOGGER.info("[desempenho] {}: {} µs por golem por tick ({} ms por tick para todos); servidor {} ms por tick; {} itens entregues",
                label, String.format("%.2f", micros), String.format("%.3f", micros * golems / 1000.0),
                String.format("%.3f", mspt), delivered);
        if (label.contains("trabalhando") && delivered == 0) {
            helper.fail("os golems não entregaram nada");
        }
        helper.succeed();
    }

    private static final class Scene {
        final List<BlockPos> pickups = new ArrayList<>();
        final List<BlockPos> dropoffs = new ArrayList<>();
    }
}
