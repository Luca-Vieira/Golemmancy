package com.golemmancy.gametest;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.BaseGolem;
import com.golemmancy.entity.StrawGolem;
import com.golemmancy.entity.WoodGolem;
import com.golemmancy.entity.WoolGolem;
import com.golemmancy.registry.ModBlocks;
import com.golemmancy.registry.ModEntities;
import com.golemmancy.registry.ModItems;
import com.golemmancy.structure.StationControllerBlock;
import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.energy.ChargingStationBlockEntity;
import com.golemmancy.structure.energy.PowerGeneratorBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Testes da Etapa 7: corda dos golems, dar corda à mão, Gerador de Energia, Caixas de Engrenagens,
 * Estação de Carregamento e conserto com ingredientes (D101, D108, D110).
 */
@GameTestHolder(Golemmancy.MODID)
@PrefixGameTestTemplate(false)
public class EnergyGameTests {
    private static final String SMALL = "empty_7x4x7";
    private static final String MEDIUM = "empty_11x12x11";

    /** Chão de pedra num molde de tamanho {@code size} × {@code size}. */
    public static void floor(GameTestHelper helper, int size) {
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        }
    }

    /** Constrói e monta um Gerador de Energia com frente para o norte; controlador em {@code ctrl} (camada y=2). */
    public static PowerGeneratorBlockEntity buildGenerator(GameTestHelper helper, BlockPos ctrl) {
        int cx = ctrl.getX();
        int cy = ctrl.getY();
        int cz = ctrl.getZ();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = 0; dz <= 2; dz++) {
                helper.setBlock(new BlockPos(cx + dx, cy - 1, cz + dz), Blocks.COBBLESTONE);
                if (dx == 0 && dz == 1) continue; // vão de 2 blocos da roda
                helper.setBlock(new BlockPos(cx + dx, cy + 1, cz + dz), Blocks.OAK_PLANKS);
                helper.setBlock(new BlockPos(cx + dx, cy, cz + dz), Blocks.OAK_PLANKS);
            }
        }
        helper.setBlock(new BlockPos(cx - 1, cy, cz + 1), ModBlocks.UPGRADE_PORT.get());
        helper.setBlock(new BlockPos(cx, cy, cz + 2), ModBlocks.ROTATION_PORT.get());
        helper.setBlock(ctrl, ModBlocks.POWER_GENERATOR.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        PowerGeneratorBlockEntity gen = helper.getBlockEntity(ctrl);
        gen.tryForm();
        helper.assertTrue(gen.isFormed(), "Gerador de Energia não montou");
        helper.assertTrue(gen.getRotationPorts().size() == 1, "Gerador devia ter 1 Porto de Rotação");
        helper.assertTrue(gen.getUpgradePorts().size() == 1, "Gerador devia ter 1 Porto de Upgrade");
        return gen;
    }

    /** Constrói e monta uma Estação de Carregamento (1 vaga) com frente para o norte; controlador em {@code ctrl}. */
    public static ChargingStationBlockEntity buildCharger(GameTestHelper helper, BlockPos ctrl) {
        int cx = ctrl.getX();
        int cy = ctrl.getY();
        int cz = ctrl.getZ();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = 0; dz <= 2; dz++) {
                helper.setBlock(new BlockPos(cx + dx, cy - 1, cz + dz), Blocks.STONE_BRICKS);
                if (dx == 0 && dz == 1) continue; // baia aberta
                helper.setBlock(new BlockPos(cx + dx, cy, cz + dz), Blocks.OAK_PLANKS);
            }
        }
        helper.setBlock(new BlockPos(cx - 1, cy, cz + 1), ModBlocks.GOLEM_PORT.get());
        helper.setBlock(new BlockPos(cx + 1, cy, cz + 1), ModBlocks.UPGRADE_PORT.get());
        helper.setBlock(new BlockPos(cx, cy, cz + 2), ModBlocks.ROTATION_PORT.get());
        helper.setBlock(ctrl, ModBlocks.CHARGING_STATION.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        ChargingStationBlockEntity charger = helper.getBlockEntity(ctrl);
        charger.tryForm();
        helper.assertTrue(charger.isFormed(), "Estação de Carregamento não montou");
        helper.assertTrue(charger.getRotationPorts().size() == 1, "Carregador 1 devia ter 1 Porto de Rotação");
        helper.assertTrue(charger.getUpgradePorts().size() == 1, "Carregador 1 devia ter 1 Porto de Upgrade");
        return charger;
    }

    /** Constrói e monta uma Estação de Carregamento Dupla (2 vagas, 5×2×3) com frente para o norte. */
    private static ChargingStationBlockEntity buildCharger2(GameTestHelper helper, BlockPos ctrl) {
        int cx = ctrl.getX();
        int cy = ctrl.getY();
        int cz = ctrl.getZ();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = 0; dz <= 2; dz++) {
                helper.setBlock(new BlockPos(cx + dx, cy - 1, cz + dz), Blocks.STONE_BRICKS);
                if (dz == 1 && dx >= -1 && dx <= 1) continue; // baia aberta
                helper.setBlock(new BlockPos(cx + dx, cy, cz + dz), Blocks.OAK_PLANKS);
            }
        }
        helper.setBlock(new BlockPos(cx - 2, cy, cz + 1), ModBlocks.GOLEM_PORT.get());
        helper.setBlock(new BlockPos(cx + 2, cy, cz + 1), ModBlocks.GOLEM_PORT.get());
        helper.setBlock(new BlockPos(cx, cy, cz + 2), ModBlocks.ROTATION_PORT.get());
        helper.setBlock(new BlockPos(cx + 1, cy, cz + 2), ModBlocks.UPGRADE_PORT.get());
        helper.setBlock(ctrl, ModBlocks.CHARGING_STATION_2.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        ChargingStationBlockEntity charger = helper.getBlockEntity(ctrl);
        charger.tryForm();
        helper.assertTrue(charger.isFormed(), "Estação de Carregamento Dupla não montou");
        return charger;
    }

    /** Constrói e monta uma Estação de Carregamento Quádrupla (4 vagas, 5×2×5) com frente para o norte. */
    private static ChargingStationBlockEntity buildCharger4(GameTestHelper helper, BlockPos ctrl) {
        int cx = ctrl.getX();
        int cy = ctrl.getY();
        int cz = ctrl.getZ();
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = 0; dz <= 4; dz++) {
                helper.setBlock(new BlockPos(cx + dx, cy - 1, cz + dz), Blocks.STONE_BRICKS);
                if (dz >= 1 && dz <= 3 && dx >= -1 && dx <= 1) continue; // interior aberto
                helper.setBlock(new BlockPos(cx + dx, cy, cz + dz), Blocks.OAK_PLANKS);
            }
        }
        helper.setBlock(new BlockPos(cx - 2, cy, cz + 1), ModBlocks.GOLEM_PORT.get());
        helper.setBlock(new BlockPos(cx + 2, cy, cz + 1), ModBlocks.GOLEM_PORT.get());
        helper.setBlock(new BlockPos(cx - 2, cy, cz + 3), ModBlocks.UPGRADE_PORT.get());
        helper.setBlock(new BlockPos(cx + 2, cy, cz + 3), ModBlocks.UPGRADE_PORT.get());
        helper.setBlock(new BlockPos(cx - 1, cy, cz + 4), ModBlocks.ROTATION_PORT.get());
        helper.setBlock(new BlockPos(cx + 1, cy, cz + 4), ModBlocks.ROTATION_PORT.get());
        helper.setBlock(ctrl, ModBlocks.CHARGING_STATION_4.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        ChargingStationBlockEntity charger = helper.getBlockEntity(ctrl);
        charger.tryForm();
        helper.assertTrue(charger.isFormed(), "Estação de Carregamento Quádrupla não montou");
        return charger;
    }

    /** Golem andando gasta corda; golem parado não gasta nada. */
    @GameTest(template = SMALL, timeoutTicks = 200)
    public static void walkingDrainsWindAndIdleDoesNot(GameTestHelper helper) {
        floor(helper, 7);
        BlockPos from = new BlockPos(1, 1, 1);
        BlockPos to = new BlockPos(5, 1, 5);
        helper.setBlock(from, Blocks.CHEST);
        helper.setBlock(to, Blocks.CHEST);
        ChestBlockEntity src = helper.getBlockEntity(from);
        src.setItem(0, new ItemStack(Items.COBBLESTONE, 64));

        StrawGolem walker = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(1, 1, 3));
        walker.setPickupPos(helper.absolutePos(from));
        walker.setDropoffPos(helper.absolutePos(to));

        StrawGolem idle = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(5, 1, 1));
        int initial = walker.getMaxWind();

        helper.runAtTickTime(120, () -> {
            helper.assertTrue(walker.getWind() < initial, "golem andando não gastou corda: " + walker.getWind());
            helper.assertTrue(idle.getWind() == initial, "golem parado gastou corda: " + idle.getWind());
            Golemmancy.LOGGER.info("[teste] gasto de corda: andando={} parado={}", walker.getWind(), idle.getWind());
            helper.succeed();
        });
    }

    /** Sem corda o golem desliga parado sem perder a carga; dar corda com a mão vazia religa (D110). */
    @GameTest(template = SMALL, timeoutTicks = 400)
    public static void woundDownStopsAndHandWindRevives(GameTestHelper helper) {
        floor(helper, 7);
        BlockPos from = new BlockPos(1, 1, 3);
        BlockPos to = new BlockPos(5, 1, 3);
        helper.setBlock(from, Blocks.CHEST);
        helper.setBlock(to, Blocks.CHEST);
        ChestBlockEntity src = helper.getBlockEntity(from);
        ChestBlockEntity dst = helper.getBlockEntity(to);
        src.setItem(0, new ItemStack(Items.WHEAT, 8));

        StrawGolem golem = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(3, 1, 3));
        golem.setPickupPos(helper.absolutePos(from));
        golem.setDropoffPos(helper.absolutePos(to));
        golem.setCarried(new ItemStack(Items.APPLE, 2));
        golem.setWind(0);

        helper.runAtTickTime(80, () -> {
            helper.assertTrue(golem.isWoundDown(), "golem não continuou sem corda");
            helper.assertTrue(dst.countItem(Items.APPLE) == 0, "entregou mesmo desligado");
            helper.assertTrue(golem.getCarried().getCount() == 2, "perdeu a carga ao desligar");

            // Jogador clica com a mão vazia (em pé) para dar corda.
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            golem.interact(player, InteractionHand.MAIN_HAND);
            helper.assertFalse(golem.isWoundDown(), "dar corda à mão não religou o golem");
            helper.assertTrue(golem.getWind() == BaseGolem.MANUAL_WIND_AMOUNT, "corda após 1 clique: " + golem.getWind());
        });

        helper.succeedWhen(() -> {
            helper.assertTrue(dst.countItem(Items.APPLE) == 2, "não retomou a entrega depois de religar");
            Golemmancy.LOGGER.info("[teste] golem desligado religou à mão e entregou no tick {}", helper.getTick());
        });
    }

    /** Clicar com a Batuta também dá corda quando o golem não está em 100%. */
    @GameTest(template = SMALL)
    public static void batonWindsGolemOnClick(GameTestHelper helper) {
        floor(helper, 7);
        StrawGolem golem = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(3, 1, 3));
        golem.setWind(1000);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.COMMAND_BATON.get()));
        golem.interact(player, InteractionHand.MAIN_HAND);
        helper.assertTrue(golem.getWind() == 1000 + BaseGolem.MANUAL_WIND_AMOUNT,
                "Batuta não deu corda: " + golem.getWind());
        helper.succeed();
    }

    /** Gerador → Porto de Rotação → Caixas de Engrenagens → Porto de Rotação → Carregador; quebrar engrenagem corta. */
    @GameTest(template = MEDIUM, timeoutTicks = 300)
    public static void generatorTransmitsRotationThroughGearboxes(GameTestHelper helper) {
        floor(helper, 11);
        PowerGeneratorBlockEntity gen = buildGenerator(helper, new BlockPos(2, 2, 5));
        ChargingStationBlockEntity charger = buildCharger(helper, new BlockPos(8, 2, 5));

        // Engrenagens ligando o Porto de Rotação do Gerador (2,2,7) ao do Carregador (8,2,7) pela traseira (z=8).
        for (int x = 2; x <= 8; x++) {
            helper.setBlock(new BlockPos(x, 2, 8), ModBlocks.GEARBOX.get());
        }

        StrawGolem runner = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(2, 1, 4));
        gen.replaceOperator(runner);

        helper.runAtTickTime(80, () -> {
            helper.assertTrue(gen.getConnectedChargerCount() == 1, "carregadores ligados: " + gen.getConnectedChargerCount());
            helper.assertTrue(charger.getRotation() > 200, "estação não recebeu rotação pelas engrenagens: " + charger.getRotation());
            // Quebra a engrenagem do meio: a rede precisa se atualizar e desconectar.
            helper.setBlock(new BlockPos(5, 2, 8), Blocks.AIR);
            int before = charger.getRotation();
            helper.runAfterDelay(30, () -> {
                helper.assertTrue(gen.getConnectedChargerCount() == 0, "não desconectou após quebrar engrenagem");
                helper.assertTrue(charger.getRotation() == before, "recebeu rotação sem engrenagem");
                Golemmancy.LOGGER.info("[teste] engrenagens transmitiram {} de rotação e desconectaram ao quebrar", before);
                helper.succeed();
            });
        });
    }

    /** Engrenagem encostada na casca NÃO transmite; só funciona conectada nos Portos de Rotação. */
    @GameTest(template = MEDIUM, timeoutTicks = 260)
    public static void gearboxOnlyConnectsViaRotationPort(GameTestHelper helper) {
        floor(helper, 11);
        PowerGeneratorBlockEntity gen = buildGenerator(helper, new BlockPos(2, 2, 5));
        ChargingStationBlockEntity charger = buildCharger(helper, new BlockPos(8, 2, 5));

        // Engrenagens ligando apenas a casca lateral (x=4..6, y=1, z=6), sem tocar nenhum Porto de Rotação.
        helper.setBlock(new BlockPos(4, 1, 6), ModBlocks.GEARBOX.get());
        helper.setBlock(new BlockPos(5, 1, 6), ModBlocks.GEARBOX.get());
        helper.setBlock(new BlockPos(6, 1, 6), ModBlocks.GEARBOX.get());

        StrawGolem runner = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(2, 1, 4));
        gen.replaceOperator(runner);

        helper.runAtTickTime(50, () -> {
            helper.assertTrue(gen.getConnectedChargerCount() == 0,
                    "engrenagem na casca não devia conectar carregadores: " + gen.getConnectedChargerCount());
            helper.assertTrue(charger.getRotation() == 0,
                    "carregador não devia receber rotação pela casca: " + charger.getRotation());

            // Agora liga pelos Portos de Rotação na traseira (z=8).
            for (int x = 2; x <= 8; x++) {
                helper.setBlock(new BlockPos(x, 2, 8), ModBlocks.GEARBOX.get());
            }
            helper.runAfterDelay(40, () -> {
                helper.assertTrue(gen.getConnectedChargerCount() == 1,
                        "não conectou pelos Portos de Rotação: " + gen.getConnectedChargerCount());
                helper.assertTrue(charger.getRotation() > 0,
                        "não recebeu rotação pelo Porto de Rotação: " + charger.getRotation());
                Golemmancy.LOGGER.info("[teste] rotação bloqueada na casca e transmitida pelos Portos de Rotação ({})",
                        charger.getRotation());
                helper.succeed();
            });
        });
    }

    /** Golem de palha gera mais rotação que o de madeira (D108); golem de lã não pode correr na roda. */
    @GameTest(template = MEDIUM, timeoutTicks = 200)
    public static void strawProducesMoreThanWoodAndWoolRejected(GameTestHelper helper) {
        floor(helper, 11);
        PowerGeneratorBlockEntity genA = buildGenerator(helper, new BlockPos(2, 2, 5));
        PowerGeneratorBlockEntity genB = buildGenerator(helper, new BlockPos(8, 2, 5));

        StrawGolem straw = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(2, 1, 4));
        WoodGolem wood = helper.spawn(ModEntities.WOOD_GOLEM.get(), new BlockPos(8, 1, 4));
        WoolGolem wool = helper.spawn(ModEntities.WOOL_GOLEM.get(), new BlockPos(5, 2, 2));

        helper.assertTrue(genA.canOperate(straw), "palha devia poder correr no gerador");
        helper.assertTrue(genB.canOperate(wood), "madeira devia poder correr no gerador");
        helper.assertFalse(genA.canOperate(wool), "golem de lã não devia poder correr no gerador");

        genA.replaceOperator(straw);
        genB.replaceOperator(wood);

        helper.runAtTickTime(80, () -> {
            helper.assertTrue(genA.getBuffer() > genB.getBuffer(),
                    "palha (" + genA.getBuffer() + ") devia gerar mais que madeira (" + genB.getBuffer() + ")");
            helper.assertTrue(straw.isRunningWheel(), "animação de corrida não ligou");
            Golemmancy.LOGGER.info("[teste] produção no gerador: palha={} madeira={}", genA.getBuffer(), genB.getBuffer());
            helper.succeed();
        });
    }

    /** O corredor pula para dentro da roda do Gerador, corre lá e pula de volta para fora ao largar o posto. */
    @GameTest(template = MEDIUM, timeoutTicks = 260)
    public static void generatorRunnerHopsIntoWheel(GameTestHelper helper) {
        floor(helper, 11);
        BlockPos ctrl = new BlockPos(5, 2, 5);
        PowerGeneratorBlockEntity gen = buildGenerator(helper, ctrl);
        StrawGolem straw = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(5, 1, 2));
        gen.replaceOperator(straw);
        BlockPos dock = helper.absolutePos(ctrl.south());

        helper.runAtTickTime(100, () -> {
            helper.assertTrue(straw.isDocked(), "corredor não pulou para dentro da roda: pos=" + straw.position()
                    + " posto=" + gen.getOperatorSpot() + " vaga=" + dock + " livre=" + straw.canDockAt(dock)
                    + " naVaga=" + straw.isInDock() + " estacao=" + straw.getStationPos());
            helper.assertTrue(straw.blockPosition().equals(dock), "corredor fora da roda: " + straw.blockPosition() + " ≠ " + dock);
            helper.assertTrue(straw.isRunningWheel() && gen.getBuffer() > 0, "roda não girou: " + gen.getBuffer());
            straw.setStationPos(null);
        });
        helper.runAtTickTime(160, () -> {
            helper.assertFalse(straw.isInDock(), "corredor não saiu da roda");
            helper.assertTrue(straw.getZ() < helper.absolutePos(ctrl).getZ(), "corredor não voltou para a frente: z=" + straw.getZ());
            Golemmancy.LOGGER.info("[teste] corredor pulou para a roda do Gerador e saiu ao largar o posto");
            helper.succeed();
        });
    }

    /** Com um bloco no vão da roda, o corredor não entra (sufocaria) e corre na frente, como antes. */
    @GameTest(template = MEDIUM, timeoutTicks = 200)
    public static void generatorRunnerStaysOutIfWheelBlocked(GameTestHelper helper) {
        floor(helper, 11);
        BlockPos ctrl = new BlockPos(5, 2, 5);
        PowerGeneratorBlockEntity gen = buildGenerator(helper, ctrl);
        helper.setBlock(ctrl.south().above(), Blocks.OAK_PLANKS);
        StrawGolem straw = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(5, 1, 2));
        gen.replaceOperator(straw);
        helper.runAtTickTime(120, () -> {
            helper.assertFalse(straw.isInDock(), "entrou na roda bloqueada");
            helper.assertTrue(gen.getBuffer() > 0, "não correu do lado de fora");
            helper.succeed();
        });
    }

    /** O golem pula para a vaga de dentro do Carregador, enche a corda e pula de volta para fora. */
    @GameTest(template = MEDIUM, timeoutTicks = 500)
    public static void golemRechargesInsideCharger(GameTestHelper helper) {
        floor(helper, 11);
        BlockPos ctrl = new BlockPos(5, 2, 6);
        ChargingStationBlockEntity charger = buildCharger(helper, ctrl);
        charger.receiveRotation(ChargingStationBlockEntity.MAX_ROTATION);
        StrawGolem golem = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(5, 1, 2));
        golem.setWind(1500);
        BlockPos dock = helper.absolutePos(ctrl.south());
        boolean[] wasInside = {false};
        helper.onEachTick(() -> {
            if (golem.isDocked() && golem.blockPosition().equals(dock)) wasInside[0] = true;
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(wasInside[0], "não pulou para dentro do Carregador");
            helper.assertTrue(golem.getWind() >= golem.getMaxWind(), "não encheu: " + golem.getWind());
            helper.assertFalse(golem.isInDock(), "não saiu do Carregador");
            Golemmancy.LOGGER.info("[teste] golem recarregou dentro do Carregador e saiu (tick {})", helper.getTick());
        });
    }

    /** No Carregador de 2 vagas, dois golems ficam lado a lado lá dentro, cada um na sua vaga. */
    @GameTest(template = MEDIUM, timeoutTicks = 400)
    public static void twoGolemsDockInDoubleCharger(GameTestHelper helper) {
        floor(helper, 11);
        ChargingStationBlockEntity charger = buildCharger2(helper, new BlockPos(5, 2, 6));
        charger.receiveRotation(ChargingStationBlockEntity.MAX_ROTATION);
        StrawGolem a = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(4, 1, 2));
        StrawGolem b = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(6, 1, 2));
        a.setWind(300);
        b.setWind(300);
        helper.succeedWhen(() -> {
            helper.assertTrue(a.isDocked() && b.isDocked(), "os dois não entraram");
            helper.assertFalse(a.blockPosition().equals(b.blockPosition()), "os dois na mesma vaga");
            Golemmancy.LOGGER.info("[teste] 2 golems dentro do Carregador Duplo: {} e {}", a.blockPosition(), b.blockPosition());
        });
    }

    /** Golem com corda baixa vai sozinho à Estação de Carregamento, enche 100% e retoma o transporte. */
    @GameTest(template = MEDIUM, timeoutTicks = 600)
    public static void golemAutoRechargesAndResumesTransport(GameTestHelper helper) {
        floor(helper, 11);
        ChargingStationBlockEntity charger = buildCharger(helper, new BlockPos(5, 2, 7));
        charger.receiveRotation(ChargingStationBlockEntity.MAX_ROTATION);

        BlockPos from = new BlockPos(1, 1, 2);
        BlockPos to = new BlockPos(9, 1, 2);
        helper.setBlock(from, Blocks.CHEST);
        helper.setBlock(to, Blocks.CHEST);
        ChestBlockEntity src = helper.getBlockEntity(from);
        ChestBlockEntity dst = helper.getBlockEntity(to);
        src.setItem(0, new ItemStack(Items.COBBLESTONE, 4));

        StrawGolem golem = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(5, 1, 3));
        golem.setPickupPos(helper.absolutePos(from));
        golem.setDropoffPos(helper.absolutePos(to));
        golem.setWind(1500); // 12,5% — abaixo dos 20%, deve ir recarregar primeiro.

        helper.succeedWhen(() -> {
            helper.assertTrue(golem.getWind() > 10000, "não recarregou: corda=" + golem.getWind());
            helper.assertTrue(dst.countItem(Items.COBBLESTONE) == 4, "não retomou entrega: " + dst.countItem(Items.COBBLESTONE));
            Golemmancy.LOGGER.info("[teste] golem recarregou e entregou tudo no tick {} (corda={})", helper.getTick(), golem.getWind());
        });
    }

    /** Golem de lã com corda baixa voa até a Estação de Carregamento e recarrega até 100%. */
    @GameTest(template = MEDIUM, timeoutTicks = 400)
    public static void woolGolemFliesToChargerAndRecharges(GameTestHelper helper) {
        floor(helper, 11);
        ChargingStationBlockEntity charger = buildCharger(helper, new BlockPos(5, 2, 7));
        charger.receiveRotation(ChargingStationBlockEntity.MAX_ROTATION);

        WoolGolem wool = helper.spawn(ModEntities.WOOL_GOLEM.get(), new BlockPos(2, 3, 2));
        wool.setWind(1000);

        helper.succeedWhen(() -> {
            helper.assertTrue(wool.getWind() == wool.getMaxWind(), "golem de lã não encheu a corda: " + wool.getWind());
            Golemmancy.LOGGER.info("[teste] golem de lã voou e recarregou no tick {}", helper.getTick());
        });
    }

    /** Corredor do Gerador com corda baixa sai, recarrega na Estação (mantida pela reserva) e volta a correr. */
    @GameTest(template = MEDIUM, timeoutTicks = 600)
    public static void generatorRunnerRechargesAndReturns(GameTestHelper helper) {
        floor(helper, 11);
        PowerGeneratorBlockEntity gen = buildGenerator(helper, new BlockPos(3, 2, 6));
        ChargingStationBlockEntity charger = buildCharger(helper, new BlockPos(7, 2, 6));
        for (int x = 3; x <= 7; x++) {
            helper.setBlock(new BlockPos(x, 2, 9), ModBlocks.GEARBOX.get());
        }

        StrawGolem runner = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(3, 1, 5));
        gen.replaceOperator(runner);
        // Dá um pequeno avanço na reserva e deixa o corredor quase na hora de recarregar.
        runner.setWind(2300); // < 20%
        charger.receiveRotation(1500);

        helper.succeedWhen(() -> {
            helper.assertTrue(runner.getWind() > 11000, "corredor não recarregou: " + runner.getWind());
            helper.assertTrue(gen.getStatus() == StationStatus.WORKING && runner.isRunningWheel(),
                    "corredor não voltou para o gerador (status=" + gen.getStatus() + ")");
            Golemmancy.LOGGER.info("[teste] corredor recarregou e voltou para a roda no tick {}", helper.getTick());
        });
    }

    /** Esquema dos upgrades: o Upgrade de Energia acelera a recarga do Carregador em +50% gastando RF. */
    @GameTest(template = MEDIUM, timeoutTicks = 100)
    public static void energyUpgradeSpeedsUpCharger(GameTestHelper helper) {
        floor(helper, 11);
        ChargingStationBlockEntity plain = buildCharger(helper, new BlockPos(2, 2, 5));
        ChargingStationBlockEntity boosted = buildCharger(helper, new BlockPos(8, 2, 5));
        plain.receiveRotation(ChargingStationBlockEntity.MAX_ROTATION);
        boosted.receiveRotation(ChargingStationBlockEntity.MAX_ROTATION);
        // Upgrade de Energia cheio encostado no Porto de Upgrade do segundo carregador (lado leste).
        BlockPos upgPos = new BlockPos(10, 2, 6);
        helper.setBlock(upgPos, ModBlocks.ENERGY_UPGRADE.get());
        var upg = (com.golemmancy.structure.upgrade.StructureUpgradeBlockEntity) helper.getBlockEntity(upgPos);
        upg.getEnergyStorage().receiveEnergy(10000, false);
        boosted.invalidateUpgrades();

        StrawGolem a = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(2, 1, 3));
        StrawGolem b = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(8, 1, 3));
        a.setWind(1000);
        b.setWind(1000);
        plain.serviceGolem(a);
        boosted.serviceGolem(b);
        int gainA = a.getWind() - 1000;
        int gainB = b.getWind() - 1000;
        helper.assertTrue(gainA == ChargingStationBlockEntity.CHARGE_RATE_ROTATION * ChargingStationBlockEntity.WIND_PER_ROTATION,
                "recarga normal inesperada: " + gainA);
        helper.assertTrue(gainB == Math.round(gainA * 1.5F), "Upgrade de Energia não deu +50%: " + gainB + " vs " + gainA);
        helper.assertTrue(upg.getEnergyStored() < 10000, "Upgrade de Energia não gastou RF");
        Golemmancy.LOGGER.info("[teste] carregador: {} de corda por tick sem upgrade, {} com Energia", gainA, gainB);
        helper.succeed();
    }

    /** Toda estrutura com Porto de Upgrade aparece no esquema de upgrades (o jogador vê o que cada um faz nela). */
    @GameTest(template = MEDIUM)
    public static void everyUpgradeStructureIsInSchema(GameTestHelper helper) {
        java.util.List<String> missing = new java.util.ArrayList<>();
        for (var def : com.golemmancy.structure.MultiblockDefinitions.all()) {
            boolean hasUpgradePort = def.entries().stream()
                    .anyMatch(e -> e.role() == com.golemmancy.structure.MultiblockDefinition.Role.UPGRADE_PORT);
            if (!hasUpgradePort) continue;
            String path = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(def.controller()).getPath();
            if (com.golemmancy.structure.upgrade.UpgradeSchema.forMenu(
                    com.golemmancy.structure.upgrade.UpgradeSchema.menuForController(path)).isEmpty()) {
                missing.add(path);
            }
        }
        helper.assertTrue(missing.isEmpty(), "estruturas com Porto de Upgrade fora do esquema: " + missing);
        helper.succeed();
    }

    /**
     * Corda de ponta a ponta, sem nenhuma rotação guardada no começo: o corredor gira a roda, a rotação passa
     * pelas engrenagens até o carregador vazio e um golem quase sem corda recarrega só com essa rotação.
     */
    @GameTest(template = MEDIUM, timeoutTicks = 800)
    public static void generatorAloneRechargesGolemThroughGearboxes(GameTestHelper helper) {
        floor(helper, 11);
        PowerGeneratorBlockEntity gen = buildGenerator(helper, new BlockPos(2, 2, 5));
        ChargingStationBlockEntity charger = buildCharger(helper, new BlockPos(8, 2, 5));
        for (int x = 2; x <= 8; x++) {
            helper.setBlock(new BlockPos(x, 2, 8), ModBlocks.GEARBOX.get());
        }
        helper.assertTrue(charger.getRotation() == 0, "carregador devia começar vazio");

        StrawGolem runner = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(2, 1, 4));
        gen.replaceOperator(runner);
        WoodGolem tired = helper.spawn(ModEntities.WOOD_GOLEM.get(), new BlockPos(8, 1, 3));
        tired.setWind(1000);

        helper.succeedWhen(() -> {
            helper.assertTrue(tired.getWind() > 10000, "golem não recarregou só com a rotação do gerador: " + tired.getWind()
                    + " (carregador=" + charger.getRotation() + ", gerador=" + gen.getBuffer() + ")");
            helper.assertTrue(helper.getBlockState(new BlockPos(5, 2, 8)).getValue(com.golemmancy.structure.energy.GearboxBlock.SPINNING),
                    "a caixa de engrenagens do caminho devia estar girando");
            Golemmancy.LOGGER.info("[teste] corda de ponta a ponta: golem recarregado no tick {} só com o gerador",
                    helper.getTick());
        });
    }

    /** Caixa de Engrenagens gira enquanto recebe aviso de rotação e para sozinha pouco depois do último aviso. */
    @GameTest(template = MEDIUM, timeoutTicks = 200)
    public static void gearboxStopsSpinningWithoutRotation(GameTestHelper helper) {
        floor(helper, 11);
        BlockPos box = new BlockPos(5, 2, 5);
        helper.setBlock(box, ModBlocks.GEARBOX.get());
        var gearboxSpinning = com.golemmancy.structure.energy.GearboxBlock.SPINNING;
        helper.assertFalse(helper.getBlockState(box).getValue(gearboxSpinning), "caixa nova devia estar parada");
        com.golemmancy.structure.energy.GearboxBlock.keepSpinning(helper.getLevel(), helper.absolutePos(box));
        helper.assertTrue(helper.getBlockState(box).getValue(gearboxSpinning), "caixa devia girar com o aviso");
        helper.runAtTickTime(com.golemmancy.structure.energy.GearboxBlock.SPIN_HOLD_TICKS / 2, () ->
                helper.assertTrue(helper.getBlockState(box).getValue(gearboxSpinning), "caixa parou cedo demais"));
        helper.runAtTickTime(com.golemmancy.structure.energy.GearboxBlock.SPIN_HOLD_TICKS + 10, () -> {
            helper.assertFalse(helper.getBlockState(box).getValue(gearboxSpinning), "caixa devia parar sem rotação");
            helper.succeed();
        });
    }

    /** Golem ferido vai à Estação de Carregamento e se conserta consumindo ingrediente do próprio material (D101). */
    @GameTest(template = MEDIUM, timeoutTicks = 400)
    public static void hurtGolemsRepairWithOwnMaterial(GameTestHelper helper) {
        floor(helper, 11);
        ChargingStationBlockEntity charger = buildCharger(helper, new BlockPos(5, 2, 6));
        // Abastece pelo porto de golem: trigo (palha) e tábuas (madeira). Diamante não conserta nenhum golem.
        IItemHandler port = charger.getPortItemHandler();
        helper.assertTrue(port.insertItem(0, new ItemStack(Items.DIAMOND, 4), false).getCount() == 4,
                "porto aceitou diamante como ingrediente de conserto");
        helper.assertTrue(port.insertItem(0, new ItemStack(Items.WHEAT, 2), false).isEmpty(), "porto recusou trigo");
        helper.assertTrue(port.insertItem(1, new ItemStack(Items.OAK_PLANKS, 2), false).isEmpty(), "porto recusou tábuas");

        StrawGolem straw = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(4, 1, 4));
        straw.setHealth(4.0F); // metade de 8 → precisa de 1 trigo (+4)
        WoodGolem wood = helper.spawn(ModEntities.WOOD_GOLEM.get(), new BlockPos(6, 1, 4));
        wood.setHealth(12.0F); // abaixo de 75% de 20 → precisa de 2 tábuas (+10)

        helper.succeedWhen(() -> {
            helper.assertTrue(straw.getHealth() == straw.getMaxHealth(), "palha não curou: " + straw.getHealth());
            helper.assertTrue(wood.getHealth() == wood.getMaxHealth(), "madeira não curou: " + wood.getHealth());
            helper.assertTrue(charger.getItems().getStackInSlot(0).getCount() == 1, "trigo sobrando errado");
            helper.assertTrue(charger.getItems().getStackInSlot(1).isEmpty(), "tábuas deviam ter sido usadas");
            Golemmancy.LOGGER.info("[teste] palha e madeira se consertaram com seus materiais no tick {}", helper.getTick());
        });
    }

    /** Corda e estação atribuída sobrevivem a gravar e carregar do NBT. */
    @GameTest(template = SMALL)
    public static void windAndChargerSavedInNbt(GameTestHelper helper) {
        floor(helper, 7);
        StrawGolem original = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(2, 1, 2));
        BlockPos chargerPos = helper.absolutePos(new BlockPos(5, 2, 5));
        original.setWind(4321);
        original.setChargerPos(chargerPos);

        CompoundTag tag = new CompoundTag();
        original.addAdditionalSaveData(tag);

        StrawGolem loaded = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(4, 1, 2));
        loaded.readAdditionalSaveData(tag);

        helper.assertTrue(loaded.getWind() == 4321, "corda carregada: " + loaded.getWind());
        helper.assertTrue(chargerPos.equals(loaded.getChargerPos()), "carregador carregado: " + loaded.getChargerPos());
        helper.succeed();
    }

    /** Carregador de 1 vaga bloqueia 2º golem simultâneo; Carregador Duplo (5×2×3) recarrega 2 ao mesmo tempo. */
    @GameTest(template = MEDIUM, timeoutTicks = 450)
    public static void singleAndDoubleChargingStationCapacities(GameTestHelper helper) {
        floor(helper, 11);
        ChargingStationBlockEntity single = buildCharger(helper, new BlockPos(2, 2, 7));
        ChargingStationBlockEntity dbl = buildCharger2(helper, new BlockPos(7, 2, 7));

        helper.assertTrue(single.getCapacity() == 1 && single.getMaxRotation() == 2400, "capacidade 1 errada");
        helper.assertTrue(dbl.getCapacity() == 2 && dbl.getMaxRotation() == 4800, "capacidade 2 errada");
        helper.assertTrue(dbl.getRotationPorts().size() == 1 && dbl.getUpgradePorts().size() == 1,
                "portos do Carregador Duplo errados");

        dbl.receiveRotation(dbl.getMaxRotation());

        StrawGolem a = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(6, 1, 4));
        StrawGolem b = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(8, 1, 4));
        // Confere limite de 1 vaga no carregador simples.
        helper.assertTrue(single.claimSlot(a), "carregador 1 devia aceitar o 1º golem");
        helper.assertFalse(single.canAccept(b), "carregador 1 não devia aceitar 2º golem simultâneo");
        single.releaseSlot(a);
        helper.assertTrue(single.canAccept(b), "carregador 1 devia aceitar 2º golem após liberar vaga");

        // Ambos vão ao Carregador Duplo ao mesmo tempo, em vagas diferentes.
        a.setChargerPos(dbl.getBlockPos());
        b.setChargerPos(dbl.getBlockPos());
        a.setWind(1500);
        b.setWind(1500);

        helper.succeedWhen(() -> {
            helper.assertTrue(a.getWind() == a.getMaxWind() && b.getWind() == b.getMaxWind(),
                    "os 2 golems não encheram no Carregador Duplo: a=" + a.getWind() + " b=" + b.getWind());
            Golemmancy.LOGGER.info("[teste] Carregador Duplo recarregou 2 golems no tick {}", helper.getTick());
        });
    }

    /** Carregador Quádruplo (5×2×5) monta com 2 Portos de Rotação + 2 de Upgrade e recarrega 4 golems juntos. */
    @GameTest(template = MEDIUM, timeoutTicks = 500)
    public static void quadChargingStationRechargesFourGolems(GameTestHelper helper) {
        floor(helper, 11);
        ChargingStationBlockEntity quad = buildCharger4(helper, new BlockPos(5, 2, 5));

        helper.assertTrue(quad.getCapacity() == 4, "capacidade: " + quad.getCapacity());
        helper.assertTrue(quad.getMaxRotation() == 9600, "rotação máx.: " + quad.getMaxRotation());
        helper.assertTrue(quad.getRotationPorts().size() == 2, "portos de rotação: " + quad.getRotationPorts().size());
        helper.assertTrue(quad.getUpgradePorts().size() == 2, "portos de upgrade: " + quad.getUpgradePorts().size());

        quad.receiveRotation(quad.getMaxRotation());

        StrawGolem[] golems = new StrawGolem[4];
        int[] xs = {3, 4, 6, 7};
        for (int i = 0; i < 4; i++) {
            golems[i] = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(xs[i], 1, 2));
            golems[i].setChargerPos(quad.getBlockPos());
            golems[i].setWind(1500);
        }

        // Confere que o Carregador Quádruplo consegue reservar as 4 vagas distintas.
        for (StrawGolem g : golems) {
            helper.assertTrue(quad.claimSlot(g), "não reservou vaga no Carregador Quádruplo");
        }
        helper.assertTrue(quad.getActiveGolemCount() == 4, "vagas ativas: " + quad.getActiveGolemCount());
        helper.assertFalse(quad.getChargingSpotFor(golems[0]).equals(quad.getChargingSpotFor(golems[1])),
                "vagas 0 e 1 não deviam ser no mesmo bloco");
        for (StrawGolem g : golems) quad.releaseSlot(g);

        helper.succeedWhen(() -> {
            for (int i = 0; i < 4; i++) {
                helper.assertTrue(golems[i].getWind() == golems[i].getMaxWind(),
                        "golem " + i + " não recarregou: " + golems[i].getWind());
            }
            Golemmancy.LOGGER.info("[teste] Carregador Quádruplo recarregou 4 golems no tick {}", helper.getTick());
        });
    }

    /** D112: RF/FE de cabos entra pelo Porto de Rotação do Carregador e vira rotação, só depois da pesquisa. */
    @GameTest(template = MEDIUM, batch = "energy_rf", timeoutTicks = 200)
    public static void chargerAcceptsRfAfterResearch(GameTestHelper helper) {
        floor(helper, 11);
        ChargingStationBlockEntity charger = buildCharger(helper, new BlockPos(8, 2, 5));
        var server = helper.getLevel().getServer();
        var research = com.golemmancy.research.ResearchSavedData.get(helper.getLevel());
        String id = com.golemmancy.research.ResearchLocks.forFeature("charger_rf");
        helper.assertTrue("industrial_automation".equals(id), "pesquisa do RF: " + id);
        var rule = helper.getLevel().getGameRules().getRule(com.golemmancy.research.ResearchLocks.RULE);
        boolean ruleBefore = rule.get();
        boolean had = research.isCompleted(id);
        research.uncompleteForTest(server, id);
        rule.set(true, server);
        helper.runAfterDelay(5, () -> {
          try {
            var cap = helper.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.EnergyStorage.BLOCK,
                    helper.absolutePos(new BlockPos(8, 2, 7)), net.minecraft.core.Direction.SOUTH);
            helper.assertTrue(cap != null, "Porto de Rotação do Carregador sem entrada de energia");
            helper.assertTrue(cap.receiveEnergy(200, false) == 0, "aceitou RF sem a pesquisa");
            research.complete(server, id);
            int before = charger.getRotation();
            int took = cap.receiveEnergy(210, false);
            int per = com.golemmancy.structure.energy.ChargingStationBlockEntity.RF_PER_ROTATION;
            if (!had) research.uncompleteForTest(server, id);
            helper.assertTrue(took == 210, "RF aceito: " + took);
            helper.assertTrue(charger.getRotation() - before == 210 / per,
                    "rotação ganha: " + (charger.getRotation() - before));
            helper.assertTrue(cap.extractEnergy(100, false) == 0, "deixou tirar RF");
            helper.succeed();
          } finally {
            rule.set(ruleBefore, server);
            if (had) research.complete(server, id);
          }
        });
    }
}
