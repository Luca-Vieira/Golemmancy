package com.golemmancy.gametest;

import java.util.HashMap;
import java.util.Map;

import com.golemmancy.Golemmancy;
import com.golemmancy.data.SyncedJsonData;
import com.golemmancy.item.GolemAwakening;
import com.golemmancy.progress.ProgressMilestones;
import com.golemmancy.registry.ModBlocks;
import com.golemmancy.registry.ModDataMaps;
import com.golemmancy.registry.ModEntities;
import com.golemmancy.registry.ModItems;
import com.golemmancy.registry.ModTags;
import com.golemmancy.research.ResearchLocks;
import com.golemmancy.research.ResearchNodes;
import com.golemmancy.research.ResearchSavedData;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Regras que saíram do código para arquivos de dados (regra do autor de 31/12/2026): os arquivos do mod carregam e
 * dão os mesmos números de antes.
 */
@GameTestHolder(Golemmancy.MODID)
@PrefixGameTestTemplate(false)
public class DataDrivenGameTests {
    private static final String SMALL = "empty_7x4x7";

    /**
     * D38, D40 e a Suqueira nos dados: cada família de estrutura pede a sua peça no operador, a Suqueira tem
     * 9 receitas (nenhuma faz Suco) e o diamante ficou raro na Mineradora Avançada.
     */
    @GameTest(template = SMALL)
    public static void operatorPartsJuicerAndMiningData(GameTestHelper helper) {
        java.util.Map<net.minecraft.world.level.block.Block, net.minecraft.world.item.Item> parts = java.util.Map.of(
                com.golemmancy.registry.ModBlocks.WATER_PUMP.get(), com.golemmancy.registry.ModItems.WRENCH.get(),
                com.golemmancy.registry.ModBlocks.JUICER.get(), com.golemmancy.registry.ModItems.WRENCH.get(),
                com.golemmancy.registry.ModBlocks.ELECTRIFIER.get(), com.golemmancy.registry.ModItems.WRENCH.get(),
                com.golemmancy.registry.ModBlocks.WOOD_PROCESSOR.get(), com.golemmancy.registry.ModItems.GOLEM_AXE.get(),
                com.golemmancy.registry.ModBlocks.BRAIN_CULTIVATOR.get(), com.golemmancy.registry.ModItems.NIMBLE_HANDS.get());
        parts.forEach((block, part) -> {
            var def = com.golemmancy.structure.MultiblockDefinitions.forController(block);
            helper.assertTrue(def != null && def.operatorPart() == part, block + " pede " + (def == null ? null : def.operatorPart()));
        });
        var level = helper.getLevel();
        var juicing = com.golemmancy.structure.MachineRecipes.of(level, com.golemmancy.structure.MachineRecipe.Kind.JUICING);
        helper.assertTrue(juicing.size() == 9, "Suqueira com " + juicing.size() + " receitas");
        for (var r : juicing) {
            helper.assertTrue(!r.fluidResult().getFluid().isSame(com.golemmancy.registry.ModFluids.JUICE.get()), "Suqueira ainda faz Suco");
        }
        int total = 0, diamond = 0;
        for (var r : com.golemmancy.structure.miner.MiningRecipes.forTier(level, com.golemmancy.structure.miner.MiningRecipe.Tier.ADVANCED)) {
            total += r.weight();
            if (r.result().is(net.minecraft.world.item.Items.DIAMOND)) diamond += r.weight();
        }
        helper.assertTrue(total > 0 && diamond * 100 / total <= 8, "diamante em " + (total == 0 ? 0 : diamond * 100 / total) + "%");
        helper.succeed();
    }

    @GameTest(template = SMALL)
    public static void partStatsComeFromData(GameTestHelper helper) {
        helper.assertTrue(ModItems.BASKET.get().getStats().carryBonus() == 8, "Cesto sem +8 de carga");
        helper.assertTrue(ModItems.SIMPLE_BRAIN.get().getStats().brainTier() == 1, "Cérebro Simples sem nível 1");
        helper.assertTrue(ModItems.ADVANCED_BRAIN.get().getStats().brainTier() == 2, "Cérebro Avançado sem nível 2");
        helper.assertTrue(ModItems.ARMOR_PLATE.get().getStats().armor() == 4, "Placa sem armadura 4");
        helper.assertTrue(ModItems.COPPER_BATTERY.get().getStats().windBonus() == 6000, "Bateria sem +6000 de corda");
        helper.assertTrue(!ModItems.PLANTER.get().isBrain(), "Plantador virou cérebro");
        helper.succeed();
    }

    @GameTest(template = SMALL)
    public static void golemSpeedsComeFromData(GameTestHelper helper) {
        helper.assertTrue(ModDataMaps.golemSpeed(ModEntities.CLAY_GOLEM.get()).station() == 1.25F, "argila sem ×1,25");
        helper.assertTrue(ModDataMaps.golemSpeed(ModEntities.COPPER_GOLEM.get()).fluidStation() == 1.25F, "cobre sem ×1,25 em líquidos");
        helper.assertTrue(ModDataMaps.golemSpeed(ModEntities.STONE_GOLEM.get()).miner() == 1.3F, "pedra sem ×1,3 na mineração");
        var iron = ModDataMaps.golemSpeed(ModEntities.IRON_GOLEM.get());
        helper.assertTrue(iron.station() == 1.5F && iron.miner() == 1.25F && iron.combat() == 1.25F, "números do ferro errados");
        helper.assertTrue(ModDataMaps.golemSpeed(ModEntities.STRAW_GOLEM.get()).station() == 1F, "palha deveria ser ×1");
        helper.assertTrue(ModDataMaps.stationSpeed(ModEntities.COPPER_GOLEM.get(), ModBlocks.ELECTRIFIER.get()) == 1.25F, "cobre no Eletrificador");
        helper.assertTrue(ModDataMaps.stationSpeed(ModEntities.WOOD_GOLEM.get(), ModBlocks.WOOD_PROCESSOR.get()) == 1.3F, "madeira no Processador");
        helper.assertTrue(ModDataMaps.stationSpeed(ModEntities.IRON_GOLEM.get(), ModBlocks.MOB_TRAP.get()) == 1.25F, "ferro na Armadilha");
        helper.assertTrue(ModDataMaps.stationSpeed(ModEntities.STRAW_GOLEM.get(), ModBlocks.ELECTRIFIER.get()) == 1F, "palha no Eletrificador");
        helper.assertTrue(ModEntities.CLAY_GOLEM.get().is(ModTags.operates("golem_assembler"))
                && !ModEntities.STRAW_GOLEM.get().is(ModTags.operates("golem_assembler")), "operadores da Montadora");
        helper.succeed();
    }

    @GameTest(template = SMALL)
    public static void awakeningComesFromTags(GameTestHelper helper) {
        var hat = ModItems.STRAW_HAT.get();
        var core = ModItems.AWAKENING_CORE.get();
        helper.assertTrue(GolemAwakening.golemFor(hat, Blocks.HAY_BLOCK.defaultBlockState()) == ModEntities.STRAW_GOLEM.get(), "feno + chapéu");
        helper.assertTrue(GolemAwakening.golemFor(core, Blocks.HAY_BLOCK.defaultBlockState()) == null, "feno + coração");
        helper.assertTrue(GolemAwakening.golemFor(core, Blocks.BIRCH_LOG.defaultBlockState()) == ModEntities.WOOD_GOLEM.get(), "tronco");
        helper.assertTrue(GolemAwakening.golemFor(core, Blocks.RED_WOOL.defaultBlockState()) == ModEntities.WOOL_GOLEM.get(), "lã");
        helper.assertTrue(GolemAwakening.golemFor(core, Blocks.CUT_COPPER.defaultBlockState()) == ModEntities.COPPER_GOLEM.get(), "cobre");
        helper.assertTrue(GolemAwakening.golemFor(core, Blocks.DEEPSLATE.defaultBlockState()) == ModEntities.STONE_GOLEM.get(), "ardósia");
        helper.assertTrue(GolemAwakening.golemFor(core, Blocks.IRON_BLOCK.defaultBlockState()) == ModEntities.IRON_GOLEM.get(), "ferro");
        helper.assertTrue(GolemAwakening.golemFor(core, Blocks.DIRT.defaultBlockState()) == null, "terra não desperta");
        helper.succeed();
    }

    @GameTest(template = SMALL)
    public static void researchComesFromData(GameTestHelper helper) {
        helper.assertTrue(ResearchNodes.all().size() == 36, "projetos: " + ResearchNodes.all().size());
        helper.assertTrue(ResearchNodes.branches().size() == 6, "ramos: " + ResearchNodes.branches().size());
        helper.assertTrue(ResearchNodes.indexOf("harvest_basics") == 0 && ResearchNodes.indexOf("reactive_plating") == 35,
                "ordem dos projetos mudou (a Bancada guarda o número)");
        helper.assertTrue("fluids".equals(ResearchNodes.byId("juice_alchemy").branch().id()), "ramo do suco");
        helper.assertTrue(ResearchNodes.byId("juice_alchemy").juiceMb() == 2000, "suco pedido");
        helper.assertTrue(ResearchNodes.byId("forestry_mastery").samples().size() == 4, "amostras");
        helper.assertTrue(!ResearchNodes.byId("seed_vault").givesBonus(), "projeto de receita com bônus");
        var b = ResearchSavedData.Bonuses.compute(java.util.Set.of("harvest_basics", "workshop_foundations", "route_basics"));
        helper.assertTrue(Math.abs(b.stationSpeedBonus() - 0.11F) < 1e-4 && b.carryBonus() == 2, "bônus somados: " + b);
        helper.assertTrue("fluid_dynamics".equals(ResearchLocks.forStructure(ModBlocks.JUICER.get())), "trava da Suqueira");
        helper.assertTrue("workshop_foundations".equals(ResearchLocks.forGolem(ModEntities.COPPER_GOLEM.get())), "trava do cobre");
        helper.assertTrue("fluid_dynamics".equals(ResearchLocks.forTrigger("structure:fluid_pump")), "trava das bombas");
        helper.assertTrue(ResearchLocks.forStructure(ModBlocks.GREAT_FURNACE.get()) == null, "Fornão não tem trava");
        helper.succeed();
    }

    @GameTest(template = SMALL)
    public static void progressAndSyncComeFromData(GameTestHelper helper) {
        helper.assertTrue(ProgressMilestones.all().size() == 33, "objetivos: " + ProgressMilestones.all().size());
        helper.assertTrue(ProgressMilestones.ERAS == 7, "eras: " + ProgressMilestones.ERAS);
        helper.assertTrue(ProgressMilestones.byTrigger("structure:charging_station_4").size() == 1, "Carregador de 4 vagas");
        helper.assertTrue(ProgressMilestones.byTrigger("structure:lava_pump").size() == 1, "Bomba de lava");
        Map<String, Integer> sent = new HashMap<>();
        for (var p : SyncedJsonData.payloads()) sent.put(p.folder(), p.jsons().size());
        helper.assertTrue(sent.getOrDefault(ResearchNodes.NODE_FOLDER, 0) == 36
                && sent.getOrDefault(ResearchNodes.BRANCH_FOLDER, 0) == 6
                && sent.getOrDefault(ProgressMilestones.FOLDER, 0) == 33, "o que vai ao cliente: " + sent);
        helper.succeed();
    }

    /** D93: Óleo de Semente sai do Decantador (suco + sementes) e queima o dobro do carvão. */
    @GameTest(template = SMALL)
    public static void seedOilIsMadeAndBurns(GameTestHelper helper) {
        var oil = new net.minecraft.world.item.ItemStack(ModItems.SEED_OIL.get());
        helper.assertTrue(oil.getBurnTime(net.minecraft.world.item.crafting.RecipeType.SMELTING) == 3200,
                "tempo de queima: " + oil.getBurnTime(net.minecraft.world.item.crafting.RecipeType.SMELTING));
        boolean found = false;
        for (var r : com.golemmancy.structure.MachineRecipes.of(helper.getLevel(), com.golemmancy.structure.MachineRecipe.Kind.DECANTING)) {
            if (r.result().is(ModItems.SEED_OIL.get())
                    && r.ingredient(0).ingredient().test(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.WHEAT_SEEDS))) {
                found = true;
            }
        }
        helper.assertTrue(found, "Decantador sem a receita do Óleo de Semente");
        helper.succeed();
    }

    /** D99: peça de trabalho dá inventário interno de 64; o Cesto continua dando +8. */
    @GameTest(template = SMALL)
    public static void workPartsHaveInternalInventory(GameTestHelper helper) {
        helper.assertTrue(ModItems.PLANTER.get().getStats().inventory() == 64, "Plantador sem inventário interno");
        helper.assertTrue(ModItems.GOLEM_SHOVEL.get().getStats().inventory() == 64, "Pá sem inventário interno");
        helper.assertTrue(ModItems.BASKET.get().getStats().inventory() == 0, "Cesto ganhou inventário");
        var golem = helper.spawn(ModEntities.STRAW_GOLEM.get(), 3, 1, 3);
        int before = golem.getCarryCapacity();
        golem.setPart(com.golemmancy.entity.part.PartSlot.ARMS_INDEX, new net.minecraft.world.item.ItemStack(ModItems.PLANTER.get()));
        helper.assertTrue(golem.getCarryCapacity() == before + 64, "carga " + before + " → " + golem.getCarryCapacity());
        helper.succeed();
    }

    /** D91: cada jogador tem uma Mãe acordada por vez; quando ela some, ele pode acordar outra. */
    @GameTest(template = SMALL)
    public static void oneMotherPerPlayer(GameTestHelper helper) {
        var owners = com.golemmancy.structure.mother.MotherOwners.get(helper.getLevel());
        java.util.UUID player = java.util.UUID.randomUUID();
        java.util.UUID other = java.util.UUID.randomUUID();
        var mother = ModEntities.MOTHER_GOLEM.get().create(helper.getLevel());
        mother.setOwner(player);
        owners.set(player, mother.getUUID());
        helper.assertTrue(mother.getUUID().equals(owners.motherOf(player)), "Mãe do jogador não registrada");
        helper.assertTrue(owners.motherOf(other) == null, "outro jogador apareceu com Mãe");
        mother.discard();
        helper.assertTrue(owners.motherOf(player) == null, "Mãe sumiu mas o jogador continua preso a ela");
        helper.succeed();
    }
}
