package com.golemmancy.gametest;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.ClayGolem;
import com.golemmancy.entity.StrawGolem;
import com.golemmancy.entity.WoodGolem;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.registry.ModBlocks;
import com.golemmancy.registry.ModEntities;
import com.golemmancy.registry.ModFluids;
import com.golemmancy.registry.ModItems;
import com.golemmancy.research.ResearchBenchBlockEntity;
import com.golemmancy.research.ResearchNodes;
import com.golemmancy.research.ResearchSavedData;
import com.golemmancy.structure.StationControllerBlock;
import com.golemmancy.structure.brain.BrainCultivatorBlockEntity;
import com.golemmancy.structure.upgrade.StructureUpgradeBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Testes da Etapa 11: Cérebros Simples e Avançados (limites por material e raio de área 15×15),
 * Cultivador de Cérebros (com Suco, RF e bônus +50% ao lado da Bancada de Pesquisa) e Bancada
 * de Pesquisa (manual e automática por golem com Pena e Tinteiro).
 */
@GameTestHolder(Golemmancy.MODID)
@PrefixGameTestTemplate(false)
public class ResearchAndBrainsGameTests {
    private static final String MEDIUM = "empty_11x12x11";

    private static void resetArena(GameTestHelper helper) {
        for (int x = 0; x < 11; x++) {
            for (int z = 0; z < 11; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                for (int y = 1; y <= 7; y++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
                }
            }
        }
    }

    private static Player makeCreativePlayer(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        player.getAbilities().instabuild = true;
        player.getAbilities().mayBuild = true;
        return player;
    }

    /** Cérebro Simples (N1) aumenta raio para 7 (15×15); Palha recusa Cérebro Avançado (N2), Madeira aceita. */
    @GameTest(template = MEDIUM)
    public static void brainTiersAndAreaRadius(GameTestHelper helper) {
        resetArena(helper);
        StrawGolem straw = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(3, 1, 3));
        WoodGolem wood = helper.spawn(ModEntities.WOOD_GOLEM.get(), new BlockPos(6, 1, 3));

        helper.assertTrue(straw.getMaxAreaRadius() == 4, "Chapéu de palha devia ter raio 4");
        helper.assertTrue(straw.canEquip(PartSlot.HEAD_INDEX, new ItemStack(ModItems.SIMPLE_BRAIN.get())),
                "Palha devia aceitar Cérebro Simples (N1)");
        helper.assertFalse(straw.canEquip(PartSlot.HEAD_INDEX, new ItemStack(ModItems.ADVANCED_BRAIN.get())),
                "Palha devia recusar Cérebro Avançado (N2)");

        straw.setPart(PartSlot.HEAD_INDEX, new ItemStack(ModItems.SIMPLE_BRAIN.get()));
        helper.assertTrue(straw.getBrainTier() == 1 && straw.getMaxAreaRadius() == 7,
                "Cérebro Simples devia subir raio para 7 (15×15), deu " + straw.getMaxAreaRadius());

        helper.assertTrue(wood.canEquip(PartSlot.HEAD_INDEX, new ItemStack(ModItems.ADVANCED_BRAIN.get())),
                "Madeira devia aceitar Cérebro Avançado (N2)");
        wood.setPart(PartSlot.HEAD_INDEX, new ItemStack(ModItems.ADVANCED_BRAIN.get()));
        helper.assertTrue(wood.getBrainTier() == 2 && wood.getMaxAreaRadius() == 7,
                "Madeira com Cérebro Avançado devia ter tier 2 e raio 7");

        Golemmancy.LOGGER.info("[teste] Cérebros Simples (N1) e Avançado (N2) + raio 15×15 OK");
        helper.succeed();
    }

    /** Cultivador de Cérebros ao lado da Bancada de Pesquisa (+50%) produz Cérebro Simples e Avançado. */
    @GameTest(template = MEDIUM, timeoutTicks = 240)
    public static void brainCultivatorWithResearchBenchBonus(GameTestHelper helper) {
        resetArena(helper);
        Player creative = makeCreativePlayer(helper);

        // Cultivador de Cérebros em (4,2,3) virado NORTE.
        BlockPos cultPos = new BlockPos(4, 2, 3);
        helper.setBlock(cultPos, ModBlocks.BRAIN_CULTIVATOR.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        BrainCultivatorBlockEntity cult = helper.getBlockEntity(cultPos);
        cult.autoBuild(creative);
        cult.tryForm();
        helper.assertTrue(cult.isFormed() && cult.getUpgradePorts().size() >= 2, "Cultivador não montou com 2 upgrades");

        // Coloca Bancada de Pesquisa ao lado para ativar o bônus +50%!
        helper.setBlock(new BlockPos(1, 1, 3), ModBlocks.RESEARCH_BENCH.get());

        // Encosta Upgrade de Líquidos (Suco) e Upgrade de Energia (RF) nos 2 Portos de Upgrade.
        var ports = cult.getUpgradePorts();
        BlockPos fluidPos = findAirNeighbor(helper, ports.get(0));
        BlockPos energyPos = findAirNeighbor(helper, ports.get(1));
        helper.assertTrue(fluidPos != null && energyPos != null, "sem espaço para upgrades do Cultivador");

        helper.getLevel().setBlock(fluidPos, ModBlocks.FLUID_UPGRADE.get().defaultBlockState(), 3);
        StructureUpgradeBlockEntity fluidUpg = (StructureUpgradeBlockEntity) helper.getLevel().getBlockEntity(fluidPos);
        fluidUpg.getFluidTank().fill(new FluidStack(ModFluids.JUICE.get(), 2000), IFluidHandler.FluidAction.EXECUTE);

        helper.getLevel().setBlock(energyPos, ModBlocks.ENERGY_UPGRADE.get().defaultBlockState(), 3);
        StructureUpgradeBlockEntity energyUpg = (StructureUpgradeBlockEntity) helper.getLevel().getBlockEntity(energyPos);
        energyUpg.getEnergyStorage().receiveEnergy(2000, false);
        energyUpg.getEnergyStorage().receiveEnergy(2000, false);
        cult.invalidateUpgrades();

        ClayGolem op = helper.spawn(ModEntities.CLAY_GOLEM.get(), new BlockPos(4, 1, 2));
        cult.replaceOperator(op);

        // Primeiro: cultiva 1 Cérebro Simples.
        cult.setMode(BrainCultivatorBlockEntity.MODE_SIMPLE);
        cult.getItems().setStackInSlot(0, new ItemStack(Items.PAPER, 4));
        cult.getItems().setStackInSlot(1, new ItemStack(Items.REDSTONE, 4));
        cult.getItems().setStackInSlot(2, new ItemStack(Items.GOLD_INGOT, 2));

        helper.runAtTickTime(100, () -> {
            helper.assertTrue(cult.isNearResearchBench(), "Cultivador devia detectar Bancada de Pesquisa ao lado");
            ItemStack simple = cult.getItems().getStackInSlot(BrainCultivatorBlockEntity.OUTPUT_SLOT);
            helper.assertTrue(simple.is(ModItems.SIMPLE_BRAIN.get()), "Cultivador ainda não produziu Cérebro Simples");

            // Agora muda para Cérebro Avançado usando o Cérebro Simples recém-cultivado!
            cult.getItems().setStackInSlot(BrainCultivatorBlockEntity.OUTPUT_SLOT, ItemStack.EMPTY);
            cult.setMode(BrainCultivatorBlockEntity.MODE_ADVANCED);
            cult.getItems().setStackInSlot(0, simple);
            cult.getItems().setStackInSlot(1, new ItemStack(Items.DIAMOND, 2));
            cult.getItems().setStackInSlot(2, new ItemStack(Items.GLOWSTONE_DUST, 4));
        });

        helper.succeedWhen(() -> {
            ItemStack adv = cult.getItems().getStackInSlot(BrainCultivatorBlockEntity.OUTPUT_SLOT);
            helper.assertTrue(adv.is(ModItems.ADVANCED_BRAIN.get()), "Cultivador ainda não produziu Cérebro Avançado");
            helper.assertTrue(fluidUpg.getFluidTank().getFluidAmount() == 500,
                    "Deviam sobrar 500 mB de Suco (2000 - 500 - 1000): " + fluidUpg.getFluidTank().getFluidAmount());
            helper.assertTrue(energyUpg.getEnergyStored() == 2000,
                    "Deviam sobrar 2000 RF (4000 - 2000): " + energyUpg.getEnergyStored());
            Golemmancy.LOGGER.info("[teste] Cultivador de Cérebros (+50% Bancada) produziu Simples e Avançado OK");
        });
    }

    /**
     * Cultivador sem Upgrade de Líquidos: o suco entra pelo tanque próprio (balde entregue no porto vira suco e o
     * balde vazio sai; o porto aceita suco direto como o golem com Tanque de Líquido faz) e o cérebro sai.
     */
    @GameTest(template = MEDIUM, timeoutTicks = 300)
    public static void brainCultivatorOwnTankTakesBucketsAndJuice(GameTestHelper helper) {
        resetArena(helper);
        Player creative = makeCreativePlayer(helper);
        BlockPos cultPos = new BlockPos(4, 2, 3);
        helper.setBlock(cultPos, ModBlocks.BRAIN_CULTIVATOR.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        BrainCultivatorBlockEntity cult = helper.getBlockEntity(cultPos);
        cult.autoBuild(creative);
        cult.tryForm();
        helper.assertTrue(cult.isFormed(), "Cultivador não montou");

        // Porto de golem: balde de suco no espaço do balde; o porto recusa suco no espaço de ingredientes.
        var port = cult.getPortItemHandler();
        helper.assertTrue(port.insertItem(0, new ItemStack(ModItems.JUICE_BUCKET.get()), true).getCount() == 1,
                "porto aceitou balde no espaço de papel");
        helper.assertTrue(port.insertItem(BrainCultivatorBlockEntity.BUCKET_IN_SLOT,
                new ItemStack(ModItems.JUICE_BUCKET.get()), false).isEmpty(), "porto recusou o balde de suco");
        // Golem com tanque: o porto enche o tanque, mas não deixa tirar nada.
        var fluids = cult.getPortFluidHandler();
        helper.assertTrue(fluids.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE) == 0,
                "tanque aceitou água");
        helper.assertTrue(fluids.fill(new FluidStack(ModFluids.JUICE.get(), 300), IFluidHandler.FluidAction.EXECUTE) == 300,
                "tanque recusou suco");
        helper.assertTrue(fluids.drain(100, IFluidHandler.FluidAction.EXECUTE).isEmpty(), "deu para tirar suco do tanque");

        ClayGolem op = helper.spawn(ModEntities.CLAY_GOLEM.get(), new BlockPos(4, 1, 2));
        cult.replaceOperator(op);
        cult.setMode(BrainCultivatorBlockEntity.MODE_SIMPLE);
        cult.getItems().setStackInSlot(0, new ItemStack(Items.PAPER, 4));
        cult.getItems().setStackInSlot(1, new ItemStack(Items.REDSTONE, 4));
        cult.getItems().setStackInSlot(2, new ItemStack(Items.GOLD_INGOT, 2));

        helper.succeedWhen(() -> {
            helper.assertTrue(cult.getItems().getStackInSlot(BrainCultivatorBlockEntity.OUTPUT_SLOT).is(ModItems.SIMPLE_BRAIN.get()),
                    "não cultivou com o tanque próprio (status " + cult.getStatus() + ", suco " + cult.getTank().getFluidAmount() + ")");
            helper.assertTrue(cult.getItems().getStackInSlot(BrainCultivatorBlockEntity.BUCKET_OUT_SLOT).is(Items.BUCKET),
                    "balde vazio não saiu");
            helper.assertTrue(cult.getTank().getFluidAmount() == 800, "devia sobrar 800 mB (300 + 1000 - 500): "
                    + cult.getTank().getFluidAmount());
            helper.assertTrue(port.extractItem(BrainCultivatorBlockEntity.BUCKET_OUT_SLOT, 1, true).is(Items.BUCKET),
                    "golem não consegue tirar o balde vazio pelo porto");
            Golemmancy.LOGGER.info("[teste] Cultivador com tanque próprio: balde e suco pelo porto, cérebro no tick {}", helper.getTick());
        });
    }

    /** Bancada de Pesquisa: Golem de Madeira com Pena e Tinteiro pesquisa automaticamente e aplica bônus na fábrica. */
    @GameTest(template = MEDIUM, timeoutTicks = 240)
    public static void researchBenchAutoResearchByWoodGolem(GameTestHelper helper) {
        resetArena(helper);

        BlockPos benchPos = new BlockPos(5, 1, 5);
        helper.setBlock(benchPos, ModBlocks.RESEARCH_BENCH.get());
        ResearchBenchBlockEntity bench = helper.getBlockEntity(benchPos);
        // O 1º projeto do ramo (harvest_basics) é do jogador (minigame, D102); o golem pesquisa o 2º.
        ResearchSavedData saved0 = ResearchSavedData.get(helper.getLevel());
        boolean hadFirst = saved0.isCompleted("harvest_basics");
        saved0.complete(helper.getLevel().getServer(), "harvest_basics");
        bench.selectNodeById("forestry_mastery");
        bench.getSamples().setStackInSlot(0, new ItemStack(Items.OAK_LOG, 64));
        bench.getSamples().setStackInSlot(1, new ItemStack(Items.OAK_SAPLING, 16));
        bench.getSamples().setStackInSlot(2, new ItemStack(Items.APPLE, 16));
        bench.getSamples().setStackInSlot(3, new ItemStack(ModItems.GOLEM_AXE.get()));

        // Confirma árvore expandida: 24 tecnologias em 6 ramos.
        helper.assertTrue(ResearchNodes.all().size() == 36 && ResearchNodes.branches().size() == 6,
                "esperava 36 pesquisas em 6 ramos, achou " + ResearchNodes.all().size());

        // Golem de Madeira (ramo Plantações) com Pena e Tinteiro ao lado da Bancada.
        WoodGolem researcher = helper.spawn(ModEntities.WOOD_GOLEM.get(), new BlockPos(5, 1, 4));
        researcher.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.QUILL_AND_INK.get()));

        helper.succeedWhen(() -> {
            ResearchSavedData saved = ResearchSavedData.get(helper.getLevel());
            helper.assertTrue(saved.isCompleted("forestry_mastery"),
                    "Golem de Madeira com Pena e Tinteiro ainda não concluiu forestry_mastery");
            // Confirma bônus passivos reais (Plantações dá +5% estação; Logística daria +2 carga).
            helper.assertTrue(ResearchSavedData.getBonuses(helper.getLevel()).stationSpeedBonus() >= 0.05F,
                    "Bônus passivo de velocidade de estação não foi ativado");
            var simBonuses = ResearchSavedData.Bonuses.compute(java.util.Set.of("route_basics", "iron_forge", "quarry_basics", "fluid_dynamics"));
            helper.assertTrue(simBonuses.carryBonus() == 2 && simBonuses.combatDamageBonus() > 0.07F
                    && simBonuses.miningSpeedBonus() > 0.07F && simBonuses.fluidSpeedBonus() > 0.07F,
                    "Cálculo de bônus por ramo incorreto: " + simBonuses);
            // Restaura o estado global de pesquisa para não afetar outros testes no mesmo servidor.
            saved.uncompleteForTest(helper.getLevel().getServer(), "forestry_mastery");
            if (!hadFirst) saved.uncompleteForTest(helper.getLevel().getServer(), "harvest_basics");
            Golemmancy.LOGGER.info("[teste] Bancada de Pesquisa (24 projetos / 6 ramos + bônus passivos) concluída por Golem de Madeira OK");
        });
    }

    /**
     * Pesquisas com suco pedem mB no tanque da Bancada: com as amostras e sem suco o golem não termina; com
     * 1.000 mB entregues pelo tanque (como o golem com Tanque de Líquido faz) termina e o suco é gasto.
     * Lote próprio: mexe na pesquisa do mundo (bônus de líquidos) e desfaz no fim.
     */
    @GameTest(template = MEDIUM, timeoutTicks = 400, batch = "research_juice")
    public static void researchBenchNeedsJuiceInTank(GameTestHelper helper) {
        resetArena(helper);
        var server = helper.getLevel().getServer();
        ResearchSavedData saved = ResearchSavedData.get(helper.getLevel());
        boolean hadPrereq = saved.isCompleted("fluid_dynamics");
        saved.complete(server, "fluid_dynamics");

        BlockPos benchPos = new BlockPos(5, 1, 5);
        helper.setBlock(benchPos, ModBlocks.RESEARCH_BENCH.get());
        ResearchBenchBlockEntity bench = helper.getBlockEntity(benchPos);
        bench.selectNodeById("juice_alchemy");
        helper.assertTrue(bench.getSelectedNode() != null && bench.getSelectedNode().juiceMb() == 1000,
                "Alquimia do Suco devia pedir 1.000 mB");
        bench.getSamples().setStackInSlot(0, new ItemStack(Items.COPPER_INGOT, 24));
        bench.getSamples().setStackInSlot(1, new ItemStack(Items.REDSTONE, 32));
        bench.getSamples().setStackInSlot(2, new ItemStack(Items.SUGAR, 16));

        var fluids = helper.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,
                helper.absolutePos(benchPos), null);
        helper.assertTrue(fluids != null, "Bancada sem tanque para os golems");
        helper.assertTrue(fluids.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE) == 0,
                "tanque aceitou água");

        com.golemmancy.entity.CopperGolem researcher = helper.spawn(ModEntities.COPPER_GOLEM.get(), new BlockPos(5, 1, 4));
        researcher.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.QUILL_AND_INK.get()));

        helper.runAtTickTime(80, () -> {
            helper.assertFalse(saved.isCompleted("juice_alchemy"), "pesquisou sem o suco");
            helper.assertTrue(fluids.fill(new FluidStack(ModFluids.JUICE.get(), 1000), IFluidHandler.FluidAction.EXECUTE) == 1000,
                    "tanque recusou o suco");
            helper.assertTrue(fluids.drain(100, IFluidHandler.FluidAction.EXECUTE).isEmpty(), "deu para tirar suco da Bancada");
        });
        helper.runAfterDelay(81, () -> helper.succeedWhen(() -> {
            helper.assertTrue(saved.isCompleted("juice_alchemy"), "não terminou com o suco (tanque " + bench.getJuice() + ")");
            helper.assertTrue(bench.getJuice() == 0, "o suco não foi gasto: " + bench.getJuice());
            saved.uncompleteForTest(server, "juice_alchemy");
            if (!hadPrereq) saved.uncompleteForTest(server, "fluid_dynamics");
            Golemmancy.LOGGER.info("[teste] Bancada: pesquisa com suco em mB (tanque) OK");
        }));
    }

    private static BlockPos findAirNeighbor(GameTestHelper helper, BlockPos portAbs) {
        for (Direction d : Direction.values()) {
            BlockPos cand = portAbs.relative(d);
            if (helper.getLevel().getBlockState(cand).isAir()) return cand;
        }
        return null;
    }

    /**
     * D102: o 1º projeto do ramo pede o minigame. Com as amostras e um golem pesquisador ao lado, a Bancada
     * espera o circuito (o golem não pesquisa); ligado o circuito pelo clique, a pesquisa fecha.
     */
    @GameTest(template = MEDIUM, timeoutTicks = 200, batch = "research_minigame")
    public static void firstProjectNeedsCircuitMinigame(GameTestHelper helper) {
        resetArena(helper);
        BlockPos benchPos = new BlockPos(5, 1, 5);
        helper.setBlock(benchPos, ModBlocks.RESEARCH_BENCH.get());
        ResearchBenchBlockEntity bench = helper.getBlockEntity(benchPos);
        ResearchSavedData saved = ResearchSavedData.get(helper.getLevel());
        var server = helper.getLevel().getServer();
        boolean had = saved.isCompleted("harvest_basics");
        saved.uncompleteForTest(server, "harvest_basics");
        helper.assertTrue(ResearchNodes.byId("harvest_basics").minigame(), "harvest_basics sem minigame nos dados");
        helper.assertTrue(!ResearchNodes.byId("forestry_mastery").minigame(), "forestry_mastery não devia ter minigame");
        bench.selectNodeById("harvest_basics");
        bench.getSamples().setStackInSlot(0, new ItemStack(Items.WHEAT, 32));
        bench.getSamples().setStackInSlot(1, new ItemStack(Items.OAK_LOG, 32));
        bench.getSamples().setStackInSlot(2, new ItemStack(Items.WHEAT_SEEDS, 16));
        WoodGolem researcher = helper.spawn(ModEntities.WOOD_GOLEM.get(), new BlockPos(5, 1, 4));
        researcher.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.QUILL_AND_INK.get()));
        helper.runAfterDelay(150, () -> {
            try {
                helper.assertTrue(!saved.isCompleted("harvest_basics"), "o golem pesquisou o projeto do minigame");
                helper.assertTrue(bench.getData().get(ResearchBenchBlockEntity.DATA_STATE) == ResearchBenchBlockEntity.STATE_PUZZLE,
                        "estado da Bancada: " + bench.getData().get(ResearchBenchBlockEntity.DATA_STATE));
                helper.assertTrue(!bench.manualResearchStep(null), "o botão Pesquisar avançou um projeto com minigame");
                var puzzle = bench.getPuzzle();
                helper.assertTrue(puzzle != null && !puzzle.isSolved(), "painel não gerado ou já resolvido");
                // A tela recebe o mesmo painel que o servidor tem.
                int[] rows = new int[4];
                for (int i = 0; i < 4; i++) rows[i] = (short) bench.getData().get(ResearchBenchBlockEntity.DATA_PUZZLE_ROW0 + i);
                var copy = com.golemmancy.research.CircuitPuzzle.unpack(rows,
                        (short) bench.getData().get(ResearchBenchBlockEntity.DATA_PUZZLE_META));
                for (int c = 0; c < 16; c++) {
                    helper.assertTrue(copy.type(c) == puzzle.type(c) && copy.rot(c) == puzzle.rot(c), "casa " + c + " chegou diferente");
                }
                int lastClick = puzzle.solveForTestButOne();
                helper.assertTrue(!puzzle.isSolved(), "resolvido antes do último clique");
                bench.rotatePuzzleTile(null, lastClick);
                helper.assertTrue(saved.isCompleted("harvest_basics"), "circuito ligado mas a pesquisa não fechou");
                helper.succeed();
            } finally {
                if (!had) saved.uncompleteForTest(server, "harvest_basics");
            }
        });
    }
}
