package com.golemmancy.gametest;

import java.util.ArrayList;
import java.util.List;

import com.golemmancy.Golemmancy;
import com.golemmancy.debug.GolemTickTimer;
import com.golemmancy.entity.StrawGolem;
import com.golemmancy.entity.WoodGolem;
import com.golemmancy.entity.WoolGolem;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.program.GolemProgram;
import com.golemmancy.registry.ModBlocks;
import com.golemmancy.registry.ModEntities;
import com.golemmancy.registry.ModItems;
import com.golemmancy.storage.ConnectorBlockEntity;
import com.golemmancy.storage.StorageInterfaceBlockEntity;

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

    /** Golems de lã parados no ar esperando serviço (o caso mais comum de uma rede de armazenamento). */
    @GameTest(template = AREA, batch = "perf_4_wool_idle", timeoutTicks = MEASURE_AT + 50)
    public static void perfWith150IdleWoolGolems(GameTestHelper helper) {
        Scene scene = buildScene(helper);
        StorageInterfaceBlockEntity network = buildNetwork(helper, scene);
        for (int i = 0; i < GOLEMS; i++) {
            WoolGolem golem = helper.spawn(ModEntities.WOOL_GOLEM.get(), new BlockPos(2 + (i % 28), 2, 4 + (i / 28) * 4));
            golem.setNetworkPos(network.getBlockPos());
        }
        helper.runAtTickTime(WARMUP, GolemTickTimer::start);
        helper.runAtTickTime(MEASURE_AT, () -> report(helper, GOLEMS + " golems de lã parados", scene, GOLEMS));
    }

    /** Golems de lã guardando sem parar: a entrada da interface é reabastecida a cada 10 ticks. */
    @GameTest(template = AREA, batch = "perf_5_wool_working", timeoutTicks = MEASURE_AT + 50)
    public static void perfWith60WorkingWoolGolems(GameTestHelper helper) {
        Scene scene = buildScene(helper);
        StorageInterfaceBlockEntity network = buildNetwork(helper, scene);
        int golems = 60;
        for (int i = 0; i < golems; i++) {
            WoolGolem golem = helper.spawn(ModEntities.WOOL_GOLEM.get(), new BlockPos(2 + (i % 28), 2, 4 + (i / 28) * 4));
            golem.setNetworkPos(network.getBlockPos());
        }
        helper.onEachTick(() -> {
            if (helper.getTick() % 10 != 0) return;
            for (int slot = 0; slot < StorageInterfaceBlockEntity.BUFFER_SLOTS; slot++) {
                network.getInput().insertItem(slot, new ItemStack(Items.COBBLESTONE, 64), false);
            }
        });
        helper.runAtTickTime(WARMUP, GolemTickTimer::start);
        helper.runAtTickTime(MEASURE_AT, () -> {
            var phases = new java.util.EnumMap<WoolGolem.Phase, Integer>(WoolGolem.Phase.class);
            for (WoolGolem golem : helper.getLevel().getEntitiesOfClass(WoolGolem.class, new net.minecraft.world.phys.AABB(helper.absolutePos(BlockPos.ZERO)).inflate(64))) {
                phases.merge(golem.getPhase(), 1, Integer::sum);
            }
            Golemmancy.LOGGER.info("[desempenho] fases dos golems de lã: {}; inventários na rede: {}", phases, network.points().size());
            report(helper, golems + " golems de lã trabalhando", scene, golems);
        });
    }

    /**
     * Golems de palha cuidando de plantações que ainda estão crescendo (o caso mais comum: quase todo o
     * tempo eles só olham a área de vez em quando). Cada golem tem uma área de 9 × 9.
     */
    @GameTest(template = AREA, batch = "perf_6_farm_idle", timeoutTicks = MEASURE_AT + 50)
    public static void perfWith150FarmGolems(GameTestHelper helper) {
        for (int x = 0; x < 32; x++) {
            for (int z = 0; z < 32; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                helper.setBlock(new BlockPos(x, 1, z), Blocks.FARMLAND);
                helper.setBlock(new BlockPos(x, 2, z), Blocks.WHEAT);
            }
        }
        for (int i = 0; i < GOLEMS; i++) {
            StrawGolem golem = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(2 + (i % 28), 2, 2 + (i / 28) * 5));
            golem.setPart(com.golemmancy.entity.part.PartSlot.ARMS_INDEX, new ItemStack(com.golemmancy.registry.ModItems.PLANTER.get()));
            int ax = (i % 3) * 10;
            int az = ((i / 3) % 3) * 10;
            golem.setArea(helper.absolutePos(new BlockPos(ax + 4, 1, az + 4)), 4);
        }
        helper.runAtTickTime(WARMUP, GolemTickTimer::start);
        helper.runAtTickTime(MEASURE_AT, () -> report(helper, GOLEMS + " golems plantadores esperando a colheita", new Scene(), GOLEMS));
    }

    /** Lenhadores numa área sem árvores (só grama e pilares de tronco, que são construções). */
    @GameTest(template = AREA, batch = "perf_7_lumber_idle", timeoutTicks = MEASURE_AT + 50)
    public static void perfWith150IdleLumberjacks(GameTestHelper helper) {
        for (int x = 0; x < 32; x++) {
            for (int z = 0; z < 32; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.GRASS_BLOCK);
                if (x % 4 == 0 && z % 4 == 0) {
                    helper.setBlock(new BlockPos(x, 1, z), Blocks.OAK_LOG);
                    helper.setBlock(new BlockPos(x, 2, z), Blocks.OAK_LOG);
                }
            }
        }
        for (int i = 0; i < GOLEMS; i++) {
            var golem = helper.spawn(ModEntities.WOOD_GOLEM.get(), new BlockPos(1 + (i % 28), 1, 1 + (i / 28) * 5 + 2));
            golem.setPart(com.golemmancy.entity.part.PartSlot.ARMS_INDEX, new ItemStack(com.golemmancy.registry.ModItems.GOLEM_AXE.get()));
            int ax = (i % 3) * 10;
            int az = ((i / 3) % 3) * 10;
            golem.setArea(helper.absolutePos(new BlockPos(ax + 4, 1, az + 4)), 4);
        }
        helper.runAtTickTime(WARMUP, GolemTickTimer::start);
        helper.runAtTickTime(MEASURE_AT, () -> report(helper, GOLEMS + " golems lenhadores sem árvores", new Scene(), GOLEMS));
    }

    /** Golems desligados (sem corda): ficam inertes e quase não custam nada ao servidor. */
    @GameTest(template = AREA, batch = "perf_8_wound_down", timeoutTicks = MEASURE_AT + 50)
    public static void perfWith150WoundDownGolems(GameTestHelper helper) {
        Scene scene = buildScene(helper);
        for (int i = 0; i < GOLEMS; i++) {
            StrawGolem golem = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(2 + (i % 28), 1, 4 + (i / 28) * 4));
            golem.setPickupPos(helper.absolutePos(scene.pickups.get(i % CHESTS_PER_SIDE)));
            golem.setDropoffPos(helper.absolutePos(scene.dropoffs.get((i * 7) % CHESTS_PER_SIDE)));
            golem.setWind(0);
        }
        helper.runAtTickTime(WARMUP, GolemTickTimer::start);
        helper.runAtTickTime(MEASURE_AT, () -> report(helper, GOLEMS + " golems sem corda", new Scene(), GOLEMS));
    }

    /** Carregadores de campo vigiando áreas sem colegas precisando de corda (o caso comum). */
    @GameTest(template = AREA, batch = "perf_9_field_charger", timeoutTicks = MEASURE_AT + 50)
    public static void perfWith150IdleFieldChargers(GameTestHelper helper) {
        for (int x = 0; x < 32; x++) {
            for (int z = 0; z < 32; z++) helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        }
        for (int i = 0; i < GOLEMS; i++) {
            StrawGolem golem = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(2 + (i % 28), 1, 2 + (i / 28) * 5));
            golem.setPart(com.golemmancy.entity.part.PartSlot.ARMS_INDEX,
                    new ItemStack(com.golemmancy.registry.ModItems.FIELD_CHARGER.get()));
            int ax = (i % 3) * 10;
            int az = ((i / 3) % 3) * 10;
            golem.setArea(helper.absolutePos(new BlockPos(ax + 4, 1, az + 4)), 4);
        }
        helper.runAtTickTime(WARMUP, GolemTickTimer::start);
        helper.runAtTickTime(MEASURE_AT, () -> report(helper, GOLEMS + " carregadores de campo vigiando", new Scene(), GOLEMS));
    }

    /** 150 Golems de Cobre com Tanque de Líquido esperando fluido (custo do TransportFluidsGoal ocioso). */
    @GameTest(template = AREA, batch = "perf_fluid_carriers", timeoutTicks = MEASURE_AT + 40)
    public static void fluidCarriersIdle(GameTestHelper helper) {
        Scene scene = buildScene(helper);
        for (int i = 0; i < GOLEMS; i++) {
            int x = 1 + (i % 15) * 2;
            int z = 4 + (i / 15) * 2;
            var golem = helper.spawn(ModEntities.COPPER_GOLEM.get(), new BlockPos(x, 1, z));
            golem.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.FLUID_TANK_PART.get()));
            golem.setPickupPos(helper.absolutePos(scene.pickups.get(i % CHESTS_PER_SIDE)));
            golem.setDropoffPos(helper.absolutePos(scene.dropoffs.get(i % CHESTS_PER_SIDE)));
        }
        helper.runAtTickTime(WARMUP, GolemTickTimer::start);
        helper.runAtTickTime(MEASURE_AT, () -> report(helper, GOLEMS + " golems de cobre (tanque) ociosos", new Scene(), GOLEMS));
    }

    /** 150 golems de lã em rota de transporte de RF ociosos (origem vazia — mede custo de espera). */
    @GameTest(template = AREA, batch = "perf_wool_energy", timeoutTicks = MEASURE_AT + 40)
    public static void woolEnergyCarriersIdlePerformance(GameTestHelper helper) {
        BlockPos pickup = new BlockPos(4, 1, 4);
        BlockPos dropoff = new BlockPos(26, 1, 26);
        for (int x = 0; x < 32; x++) {
            for (int z = 0; z < 32; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            }
        }
        helper.setBlock(pickup, ModBlocks.ENERGY_UPGRADE.get());
        helper.setBlock(dropoff, ModBlocks.ENERGY_UPGRADE.get());
        for (int i = 0; i < GOLEMS; i++) {
            int x = 2 + (i % 15) * 2;
            int z = 4 + (i / 15) * 2;
            var golem = helper.spawn(ModEntities.WOOL_GOLEM.get(), new BlockPos(x, 4, z));
            golem.setPickupPos(helper.absolutePos(pickup));
            golem.setDropoffPos(helper.absolutePos(dropoff));
        }
        helper.runAtTickTime(WARMUP, GolemTickTimer::start);
        helper.runAtTickTime(MEASURE_AT, () -> report(helper, GOLEMS + " golems de lã (RF) ociosos", new Scene(), GOLEMS));
    }

    /** 150 golems coletores de chão vigiando áreas vazias (mede custo do CollectGroundItemsGoal ocioso). */
    @GameTest(template = AREA, batch = "perf_10_collectors", timeoutTicks = MEASURE_AT + 40)
    public static void perfWith150IdleGroundCollectors(GameTestHelper helper) {
        for (int x = 0; x < 32; x++) {
            for (int z = 0; z < 32; z++) helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        }
        BlockPos dropoff = new BlockPos(1, 1, 1);
        helper.setBlock(dropoff, Blocks.CHEST);
        BlockPos absDrop = helper.absolutePos(dropoff);
        for (int i = 0; i < GOLEMS; i++) {
            StrawGolem golem = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(2 + (i % 28), 1, 2 + (i / 28) * 5));
            golem.setPart(PartSlot.FIRST_CORE_INDEX, new ItemStack(ModItems.VACUUM_CORE.get()));
            int ax = (i % 3) * 10;
            int az = ((i / 3) % 3) * 10;
            golem.setArea(helper.absolutePos(new BlockPos(ax + 4, 1, az + 4)), 4);
            golem.setDropoffPos(absDrop);
        }
        helper.runAtTickTime(WARMUP, GolemTickTimer::start);
        helper.runAtTickTime(MEASURE_AT, () -> report(helper, GOLEMS + " coletores de chão ociosos", new Scene(), GOLEMS));
    }

    /** 150 golems lutadores patrulhando áreas sem inimigos (mede custo do GolemCombatGoal ocioso). */
    @GameTest(template = AREA, batch = "perf_11_fighters", timeoutTicks = MEASURE_AT + 40)
    public static void perfWith150IdleFighters(GameTestHelper helper) {
        for (int x = 0; x < 32; x++) {
            for (int z = 0; z < 32; z++) helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        }
        for (int i = 0; i < GOLEMS; i++) {
            StrawGolem golem = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(2 + (i % 28), 1, 2 + (i / 28) * 5));
            golem.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.GOLEM_SWORD.get()));
            int ax = (i % 3) * 10;
            int az = ((i / 3) % 3) * 10;
            golem.setArea(helper.absolutePos(new BlockPos(ax + 4, 1, az + 4)), 4);
        }
        helper.runAtTickTime(WARMUP, GolemTickTimer::start);
        helper.runAtTickTime(MEASURE_AT, () -> report(helper, GOLEMS + " golems lutadores ociosos", new Scene(), GOLEMS));
    }

    /** 150 golems trabalhadores de blocos (Martelo/Peneira/Regador/Colocador/Quebrador) em áreas vazias. */
    @GameTest(template = AREA, batch = "perf_12_world_workers", timeoutTicks = MEASURE_AT + 40)
    public static void perfWith150IdleWorldBlockWorkers(GameTestHelper helper) {
        for (int x = 0; x < 32; x++) {
            for (int z = 0; z < 32; z++) helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        }
        var parts = java.util.List.of(
                ModItems.BLOCK_PLACER.get(),
                ModItems.BLOCK_BREAKER.get(),
                ModItems.WATERING_CAN.get(),
                ModItems.GOLEM_HAMMER.get(),
                ModItems.GOLEM_SIEVE.get()
        );
        for (int i = 0; i < GOLEMS; i++) {
            StrawGolem golem = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(2 + (i % 28), 1, 2 + (i / 28) * 5));
            golem.setPart(PartSlot.ARMS_INDEX, new ItemStack(parts.get(i % parts.size())));
            int ax = (i % 3) * 10;
            int az = ((i / 3) % 3) * 10;
            golem.setArea(helper.absolutePos(new BlockPos(ax + 4, 1, az + 4)), 4);
        }
        helper.runAtTickTime(WARMUP, GolemTickTimer::start);
        helper.runAtTickTime(MEASURE_AT, () -> report(helper, GOLEMS + " trabalhadores de blocos ociosos", new Scene(), GOLEMS));
    }

    /** 150 golems pecuaristas (Tesoura/Balde/Ração/Cutelo) vigiando currais vazios. */
    @GameTest(template = AREA, batch = "perf_13_ranchers", timeoutTicks = MEASURE_AT + 40)
    public static void perfWith150IdleRanchers(GameTestHelper helper) {
        for (int x = 0; x < 32; x++) {
            for (int z = 0; z < 32; z++) helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        }
        var parts = java.util.List.of(
                ModItems.GOLEM_SHEARS.get(),
                ModItems.WOODEN_BUCKET_PART.get(),
                ModItems.FEED_BASKET.get(),
                ModItems.GOLEM_CLEAVER.get()
        );
        for (int i = 0; i < GOLEMS; i++) {
            StrawGolem golem = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(2 + (i % 28), 1, 2 + (i / 28) * 5));
            golem.setPart(PartSlot.HEAD_INDEX, new ItemStack(ModItems.SIMPLE_BRAIN.get()));
            golem.setPart(PartSlot.ARMS_INDEX, new ItemStack(parts.get(i % parts.size())));
            int ax = (i % 3) * 10;
            int az = ((i / 3) % 3) * 10;
            golem.setArea(helper.absolutePos(new BlockPos(ax + 4, 1, az + 4)), 4);
        }
        helper.runAtTickTime(WARMUP, GolemTickTimer::start);
        helper.runAtTickTime(MEASURE_AT, () -> report(helper, GOLEMS + " pecuaristas ociosos", new Scene(), GOLEMS));
    }

    /** 150 golems com Cata-Insetos vigiando áreas sem Bloco de Açúcar. */
    @GameTest(template = AREA, batch = "perf_14_habitats", timeoutTicks = MEASURE_AT + 40)
    public static void perfWith150IdleButterflyCatchers(GameTestHelper helper) {
        for (int x = 0; x < 32; x++) {
            for (int z = 0; z < 32; z++) helper.setBlock(new BlockPos(x, 0, z), Blocks.GRASS_BLOCK);
        }
        BlockPos dropoff = new BlockPos(1, 1, 1);
        helper.setBlock(dropoff, Blocks.CHEST);
        BlockPos absDrop = helper.absolutePos(dropoff);
        for (int i = 0; i < GOLEMS; i++) {
            StrawGolem golem = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(2 + (i % 28), 1, 2 + (i / 28) * 5));
            golem.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.BUG_NET.get()));
            int ax = (i % 3) * 10;
            int az = ((i / 3) % 3) * 10;
            golem.setArea(helper.absolutePos(new BlockPos(ax + 4, 1, az + 4)), 4);
            golem.setDropoffPos(absDrop);
        }
        helper.runAtTickTime(WARMUP, GolemTickTimer::start);
        helper.runAtTickTime(MEASURE_AT, () -> report(helper, GOLEMS + " caçadores de borboletas ociosos", new Scene(), GOLEMS));
    }

    /** 150 golems de madeira com Cérebro Avançado e Programa (Modo Runas) aguardando condição falsa. */
    @GameTest(template = AREA, batch = "perf_15_programmed", timeoutTicks = MEASURE_AT + 40)
    public static void perfWith150IdleProgrammedGolems(GameTestHelper helper) {
        for (int x = 0; x < 32; x++) {
            for (int z = 0; z < 32; z++) helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        }
        BlockPos wardrobe = new BlockPos(1, 1, 1);
        helper.setBlock(wardrobe, Blocks.CHEST);
        BlockPos absWardrobe = helper.absolutePos(wardrobe);
        for (int i = 0; i < GOLEMS; i++) {
            WoodGolem golem = helper.spawn(ModEntities.WOOD_GOLEM.get(), new BlockPos(2 + (i % 28), 1, 2 + (i / 28) * 5));
            golem.setPart(PartSlot.HEAD_INDEX, new ItemStack(ModItems.ADVANCED_BRAIN.get()));
            GolemProgram prog = new GolemProgram();
            prog.setUiMode(GolemProgram.UiMode.RUNES);
            prog.setWardrobePos(absWardrobe);
            prog.steps().add(new GolemProgram.Step(GolemProgram.StepAction.WAIT, GolemProgram.RuneCondition.IF_LOW_WIND,
                    ItemStack.EMPTY, 10));
            prog.setEnabled(true);
            golem.setProgram(prog);
        }
        helper.runAtTickTime(WARMUP, GolemTickTimer::start);
        helper.runAtTickTime(MEASURE_AT, () -> report(helper, GOLEMS + " golems programados ociosos", new Scene(), GOLEMS));
    }

    /** Interface no meio do chão, com um conector encostado em cada baú de entrega. */
    private static StorageInterfaceBlockEntity buildNetwork(GameTestHelper helper, Scene scene) {
        BlockPos center = new BlockPos(16, 1, 16);
        helper.setBlock(center, ModBlocks.STORAGE_INTERFACE.get());
        StorageInterfaceBlockEntity network = helper.getBlockEntity(center);
        network.setCruiseY(helper.absolutePos(center).getY() + 4);
        for (BlockPos dropoff : scene.dropoffs) {
            BlockPos connectorPos = dropoff.north();
            // Virado para o norte: grudado no baú ao sul.
            helper.setBlock(connectorPos, ModBlocks.CONNECTOR.get().defaultBlockState()
                    .setValue(com.golemmancy.storage.ConnectorBlock.FACING, net.minecraft.core.Direction.NORTH));
            ConnectorBlockEntity connector = helper.getBlockEntity(connectorPos);
            connector.linkToNearest(null);
        }
        return network;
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
