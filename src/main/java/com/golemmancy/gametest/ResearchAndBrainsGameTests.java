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
        op.setPart(com.golemmancy.entity.part.PartSlot.ARMS_INDEX, new net.minecraft.world.item.ItemStack(com.golemmancy.registry.ModItems.NIMBLE_HANDS.get()));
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
        op.setPart(com.golemmancy.entity.part.PartSlot.ARMS_INDEX, new net.minecraft.world.item.ItemStack(com.golemmancy.registry.ModItems.NIMBLE_HANDS.get()));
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

    /** Bancada montada: controlador virado ao norte + Estante ao lado, construída pelo jogador criativo. */
    private static ResearchBenchBlockEntity formedBench(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, ModBlocks.RESEARCH_BENCH.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        ResearchBenchBlockEntity bench = helper.getBlockEntity(pos);
        bench.autoBuild(makeCreativePlayer(helper));
        bench.tryForm();
        helper.assertTrue(bench.isFormed(), "Bancada de Pesquisa não montou com a Estante");
        return bench;
    }

    /** Entrega pelo porto (como o golem de Transporte faz) todas as amostras do 1º da fila. */
    private static void deliverAllSamples(GameTestHelper helper, ResearchBenchBlockEntity bench) {
        ResearchNodes.Node node = bench.getSelectedNode();
        helper.assertTrue(node != null, "fila vazia");
        var port = bench.getPortItemHandler();
        for (int i = 0; i < node.samples().size(); i++) {
            ItemStack proto = node.samples().get(i).asStack();
            int left = node.samples().get(i).count();
            while (left > 0) {
                int n = Math.min(left, Math.max(1, proto.getMaxStackSize()));
                ItemStack rest = port.insertItem(i, proto.copyWithCount(n), false);
                helper.assertTrue(rest.isEmpty(), "porto recusou a amostra " + i);
                left -= n;
            }
            helper.assertTrue(!port.insertItem(i, proto.copyWithCount(1), true).isEmpty(), "aceitou amostra além do pedido");
        }
    }

    /**
     * Bancada de Pesquisa (estrutura 2×1): amostras só pelo porto (o menu não tem espaços), e a barra só anda com
     * um golem pesquisador ao lado. Sem golem fica parada; com o Golem de Madeira com Pena e Tinteiro, termina.
     */
    @GameTest(template = MEDIUM, timeoutTicks = 600)
    public static void researchBenchAutoResearchByWoodGolem(GameTestHelper helper) {
        resetArena(helper);
        ResearchBenchBlockEntity bench = formedBench(helper, new BlockPos(5, 1, 5));
        ResearchSavedData saved0 = ResearchSavedData.get(helper.getLevel());
        boolean hadFirst = saved0.isCompleted("harvest_basics");
        saved0.complete(helper.getLevel().getServer(), "harvest_basics");
        bench.selectNodeById("forestry_mastery");
        helper.assertTrue(bench.getPortItemHandler().insertItem(0, new ItemStack(Items.DIRT, 4), true).getCount() == 4,
                "aceitou item que não é amostra");
        deliverAllSamples(helper, bench);
        var menu = new com.golemmancy.research.ResearchBenchMenu(0, makeCreativePlayer(helper).getInventory(), bench);
        helper.assertTrue(menu.slots.isEmpty(), "o jogador ainda tem espaços para pôr amostras");

        helper.assertTrue(ResearchNodes.all().size() == 36 && ResearchNodes.branches().size() == 6,
                "esperava 36 pesquisas em 6 ramos, achou " + ResearchNodes.all().size());

        helper.runAtTickTime(60, () -> {
            helper.assertTrue(bench.getData().get(ResearchBenchBlockEntity.DATA_STATE) == ResearchBenchBlockEntity.STATE_READY,
                    "sem golem devia esperar o pesquisador, estado " + bench.getData().get(ResearchBenchBlockEntity.DATA_STATE));
            helper.assertTrue(bench.getData().get(ResearchBenchBlockEntity.DATA_PROGRESS) == 0, "a barra andou sem golem");
            WoodGolem researcher = helper.spawn(ModEntities.WOOD_GOLEM.get(), new BlockPos(5, 1, 4));
            researcher.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.QUILL_AND_INK.get()));
        });
        helper.runAfterDelay(61, () -> helper.succeedWhen(() -> {
            ResearchSavedData saved = ResearchSavedData.get(helper.getLevel());
            helper.assertTrue(saved.isCompleted("forestry_mastery"),
                    "Golem de Madeira com Pena e Tinteiro ainda não concluiu forestry_mastery");
            helper.assertTrue(bench.getQueue().isEmpty(), "projeto feito continuou na fila");
            helper.assertTrue(ResearchSavedData.getBonuses(helper.getLevel()).stationSpeedBonus() >= 0.05F,
                    "Bônus passivo de velocidade de estação não foi ativado");
            var simBonuses = ResearchSavedData.Bonuses.compute(java.util.Set.of("route_basics", "iron_forge", "quarry_basics", "fluid_dynamics"));
            helper.assertTrue(simBonuses.carryBonus() == 2 && simBonuses.combatDamageBonus() > 0.07F
                    && simBonuses.miningSpeedBonus() > 0.07F && simBonuses.fluidSpeedBonus() > 0.07F,
                    "Cálculo de bônus por ramo incorreto: " + simBonuses);
            saved.uncompleteForTest(helper.getLevel().getServer(), "forestry_mastery");
            if (!hadFirst) saved.uncompleteForTest(helper.getLevel().getServer(), "harvest_basics");
            Golemmancy.LOGGER.info("[teste] Bancada montada: amostras só por golem e barra só com pesquisador OK");
        }));
    }

    /** Bancada sem a Estante não é estrutura: não pesquisa nem com tudo pronto. */
    @GameTest(template = MEDIUM, timeoutTicks = 120)
    public static void researchBenchNeedsBookshelf(GameTestHelper helper) {
        resetArena(helper);
        BlockPos pos = new BlockPos(5, 1, 5);
        helper.setBlock(pos, ModBlocks.RESEARCH_BENCH.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        ResearchBenchBlockEntity bench = helper.getBlockEntity(pos);
        bench.tryForm();
        helper.assertTrue(!bench.isFormed(), "montou sem a Estante de livros");
        helper.assertTrue(bench.getDefinition() != null, "Bancada sem forma nos dados");
        helper.succeed();
    }

    /**
     * Fila de pesquisas: pôr um projeto travado põe antes o que falta (na ordem); clicar de novo tira; passar
     * de 5 é recusado; quando o 1º fica pronto a Bancada passa sozinha para o próximo.
     */
    @GameTest(template = MEDIUM, timeoutTicks = 100, batch = "research_queue")
    public static void researchQueueAddsMissingAndAdvances(GameTestHelper helper) {
        resetArena(helper);
        var server = helper.getLevel().getServer();
        ResearchSavedData saved = ResearchSavedData.get(helper.getLevel());
        java.util.Set<String> before = new java.util.HashSet<>(saved.getCompleted());
        for (String id : java.util.List.of("harvest_basics", "forestry_mastery", "botanical_growth", "agro_apex", "route_basics", "smart_networks")) {
            saved.uncompleteForTest(server, id);
        }
        ResearchBenchBlockEntity bench = formedBench(helper, new BlockPos(5, 1, 5));
        try {
            helper.assertTrue(bench.toggleQueue(ResearchNodes.indexOf("agro_apex")), "não pôs agro_apex na fila");
            helper.assertTrue(bench.getQueue().equals(java.util.List.of("harvest_basics", "forestry_mastery", "botanical_growth", "agro_apex")),
                    "fila errada: " + bench.getQueue());
            helper.assertTrue(bench.toggleQueue(ResearchNodes.indexOf("route_basics")) && bench.getQueue().size() == 5,
                    "não pôs o 5º projeto: " + bench.getQueue());
            helper.assertTrue(!bench.toggleQueue(ResearchNodes.indexOf("smart_networks")), "aceitou mais do que cabe na fila");
            helper.assertTrue(bench.toggleQueue(ResearchNodes.indexOf("botanical_growth")), "não tirou da fila");
            helper.assertTrue(!bench.getQueue().contains("botanical_growth"), "botanical_growth continuou na fila");
        } catch (RuntimeException e) {
            restore(saved, server, before);
            throw e;
        }
        saved.complete(server, "harvest_basics");
        helper.runAtTickTime(20, () -> {
            try {
                helper.assertTrue(!bench.getQueue().contains("harvest_basics"), "projeto pronto não saiu da fila");
                helper.assertTrue("forestry_mastery".equals(bench.getSelectedNode().id()), "não passou para o próximo");
                helper.succeed();
            } finally {
                restore(saved, server, before);
            }
        });
    }

    private static void restore(ResearchSavedData saved, net.minecraft.server.MinecraftServer server, java.util.Set<String> before) {
        for (ResearchNodes.Node n : ResearchNodes.all()) {
            if (before.contains(n.id())) saved.complete(server, n.id());
            else saved.uncompleteForTest(server, n.id());
        }
    }

    /** {@code /golemmancy dev research all} conclui tudo e {@code reset} apaga; o estado do mundo volta no fim. */
    @GameTest(template = MEDIUM, timeoutTicks = 40, batch = "research_dev")
    public static void devCommandUnlocksAllResearch(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        ResearchSavedData saved = ResearchSavedData.get(helper.getLevel());
        java.util.Set<String> before = new java.util.HashSet<>(saved.getCompleted());
        try {
            var src = server.createCommandSourceStack().withPermission(4).withSuppressedOutput()
                    .withLevel(helper.getLevel());
            server.getCommands().performPrefixedCommand(src, "golemmancy dev research all");
            helper.assertTrue(saved.getCompleted().size() == ResearchNodes.all().size(),
                    "research all concluiu " + saved.getCompleted().size() + " de " + ResearchNodes.all().size());
            server.getCommands().performPrefixedCommand(src, "golemmancy dev research reset");
            helper.assertTrue(saved.getCompleted().isEmpty(), "research reset deixou " + saved.getCompleted());
            helper.succeed();
        } finally {
            restore(saved, server, before);
        }
    }

    /**
     * Pesquisas com suco pedem mB no tanque da Bancada: com as amostras e sem suco o golem não termina; com
     * o suco entregue pelo tanque (como o golem com Tanque de Líquido faz) termina e o suco é gasto.
     * Lote próprio: mexe na pesquisa do mundo (bônus de líquidos) e desfaz no fim.
     */
    @GameTest(template = MEDIUM, timeoutTicks = 800, batch = "research_juice")
    public static void researchBenchNeedsJuiceInTank(GameTestHelper helper) {
        resetArena(helper);
        var server = helper.getLevel().getServer();
        ResearchSavedData saved = ResearchSavedData.get(helper.getLevel());
        boolean hadPrereq = saved.isCompleted("fluid_dynamics");
        saved.complete(server, "fluid_dynamics");

        BlockPos benchPos = new BlockPos(5, 1, 5);
        ResearchBenchBlockEntity bench = formedBench(helper, benchPos);
        bench.selectNodeById("juice_alchemy");
        int juice = bench.getSelectedNode() == null ? 0 : bench.getSelectedNode().juiceMb();
        helper.assertTrue(juice == 2000, "Alquimia do Suco devia pedir 2.000 mB, pede " + juice);
        deliverAllSamples(helper, bench);

        var fluids = helper.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.FluidHandler.BLOCK,
                helper.absolutePos(benchPos), null);
        helper.assertTrue(fluids != null, "Bancada sem tanque para os golems");
        helper.assertTrue(fluids.fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE) == 0,
                "tanque aceitou água");

        com.golemmancy.entity.CopperGolem researcher = helper.spawn(ModEntities.COPPER_GOLEM.get(), new BlockPos(5, 1, 4));
        researcher.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.QUILL_AND_INK.get()));

        helper.runAtTickTime(80, () -> {
            helper.assertFalse(saved.isCompleted("juice_alchemy"), "pesquisou sem o suco");
            helper.assertTrue(fluids.fill(new FluidStack(ModFluids.JUICE.get(), juice), IFluidHandler.FluidAction.EXECUTE) == juice,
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
     * D102 (destrave): o 1º projeto do ramo só começa depois que o jogador liga o circuito. Antes disso o golem
     * não pesquisa; ligado o circuito, a pesquisa NÃO fecha sozinha: é o golem quem anda a barra até o fim.
     */
    @GameTest(template = MEDIUM, timeoutTicks = 600, batch = "research_minigame")
    public static void firstProjectNeedsCircuitMinigame(GameTestHelper helper) {
        resetArena(helper);
        ResearchBenchBlockEntity bench = formedBench(helper, new BlockPos(5, 1, 5));
        ResearchSavedData saved = ResearchSavedData.get(helper.getLevel());
        var server = helper.getLevel().getServer();
        boolean had = saved.isCompleted("harvest_basics");
        saved.uncompleteForTest(server, "harvest_basics");
        helper.assertTrue(ResearchNodes.byId("harvest_basics").minigame(), "harvest_basics sem minigame nos dados");
        helper.assertTrue(!ResearchNodes.byId("forestry_mastery").minigame(), "forestry_mastery não devia ter minigame");
        bench.selectNodeById("harvest_basics");
        deliverAllSamples(helper, bench);
        WoodGolem researcher = helper.spawn(ModEntities.WOOD_GOLEM.get(), new BlockPos(5, 1, 4));
        researcher.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.QUILL_AND_INK.get()));
        helper.runAtTickTime(100, () -> {
            try {
                helper.assertTrue(!saved.isCompleted("harvest_basics"), "o golem pesquisou antes do circuito");
                helper.assertTrue(bench.getData().get(ResearchBenchBlockEntity.DATA_STATE) == ResearchBenchBlockEntity.STATE_PUZZLE,
                        "estado da Bancada: " + bench.getData().get(ResearchBenchBlockEntity.DATA_STATE));
                helper.assertTrue(bench.getData().get(ResearchBenchBlockEntity.DATA_PROGRESS) == 0, "a barra andou antes do circuito");
                var puzzle = bench.getPuzzle();
                helper.assertTrue(puzzle != null && !puzzle.isSolved(), "painel não gerado ou já resolvido");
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
                helper.assertTrue(bench.isPuzzleSolved("harvest_basics"), "circuito ligado não destravou");
                helper.assertTrue(!saved.isCompleted("harvest_basics"), "o circuito fechou a pesquisa sem o golem");
            } catch (RuntimeException e) {
                if (!had) saved.uncompleteForTest(server, "harvest_basics");
                throw e;
            }
        });
        helper.runAfterDelay(101, () -> helper.succeedWhen(() -> {
            helper.assertTrue(saved.isCompleted("harvest_basics"), "o golem não terminou depois do circuito");
            if (!had) saved.uncompleteForTest(server, "harvest_basics");
        }));
    }
}
