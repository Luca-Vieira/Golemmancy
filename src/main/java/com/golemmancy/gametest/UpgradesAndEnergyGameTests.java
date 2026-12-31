package com.golemmancy.gametest;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.ClayGolem;
import com.golemmancy.entity.StrawGolem;
import com.golemmancy.entity.WoolGolem;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.registry.ModBlocks;
import com.golemmancy.registry.ModDataComponents;
import com.golemmancy.registry.ModEntities;
import com.golemmancy.registry.ModFluids;
import com.golemmancy.registry.ModItems;
import com.golemmancy.structure.StationControllerBlock;
import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.assembler.GolemAssemblerBlockEntity;
import com.golemmancy.structure.energy.PowerGeneratorBlockEntity;
import com.golemmancy.structure.furnace.GreatFurnaceBlockEntity;
import com.golemmancy.structure.table.AdvancedTableBlockEntity;
import com.golemmancy.structure.upgrade.CrankUpgradeBlockEntity;
import com.golemmancy.structure.upgrade.StructureUpgradeBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Testes da Etapa 9B: upgrades ativos (Manivela 2×2, Combustão, Líquidos, Energia, compartilhamento 50%),
 * buff Supervigoroso de Suco na Montadora, receitas de líquido/RF na Mesa Avançada, Bateria de Cobre
 * e transporte aéreo de RF pelo Golem de Lã.
 */
@GameTestHolder(Golemmancy.MODID)
@PrefixGameTestTemplate(false)
public class UpgradesAndEnergyGameTests {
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

    /** Manivela 2×2 acelera o Fornão em +50% quando toca 1 estrutura e trava (SHARED_CRANK) se tocar 2. */
    @GameTest(template = MEDIUM, timeoutTicks = 200)
    public static void crankSpeedsUpFurnaceAndRejectsShared(GameTestHelper helper) {
        resetArena(helper);
        Player creative = makeCreativePlayer(helper);

        // Fornão virado para o NORTE: controlador em (3,2,2), Porto de Upgrade em (3,2,4).
        BlockPos furnacePos = new BlockPos(3, 2, 2);
        helper.setBlock(furnacePos, ModBlocks.GREAT_FURNACE.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        GreatFurnaceBlockEntity furnace = helper.getBlockEntity(furnacePos);
        furnace.autoBuild(creative);
        furnace.tryForm();
        helper.assertTrue(furnace.isFormed(), "Fornão não montou");

        // Manivela 2×2 entre z=5..6 virada para LESTE: controlador em (4,2,5), ocupa x=3..4, z=5..6,
        // encostando no Porto de Upgrade (3,2,4) e deixando a frente (5,1,5) livre para o operador!
        BlockPos crankPos = new BlockPos(4, 2, 5);
        helper.setBlock(crankPos, ModBlocks.CRANK_UPGRADE.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.EAST));
        CrankUpgradeBlockEntity crank = helper.getBlockEntity(crankPos);
        crank.autoBuild(creative);
        crank.tryForm();
        helper.assertTrue(crank.isFormed(), "Manivela não montou");

        // Operador da Manivela: Golem de Palha na frente livre dela em (5,1,5).
        StrawGolem crankOp = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(5, 1, 5));
        crank.replaceOperator(crankOp);

        // Operador do Fornão com Luvas de Forno.
        StrawGolem furnaceOp = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(3, 1, 1));
        furnaceOp.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.OVEN_GLOVES.get()));
        furnace.replaceOperator(furnaceOp);
        furnace.designateFrom(new ItemStack(Items.RAW_IRON));
        furnace.getItems().setStackInSlot(GreatFurnaceBlockEntity.INPUT_START, new ItemStack(Items.RAW_IRON, 2));
        furnace.getItems().setStackInSlot(GreatFurnaceBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL, 4));

        // Em ~67 ticks (100 / 1.5) o primeiro ferro já fica pronto — bem antes dos 100 ticks normais.
        helper.runAtTickTime(50, () -> {
            furnace.invalidateUpgrades();
            helper.assertTrue(crank.getStatus() == StationStatus.WORKING, "Manivela devia estar WORKING: " + crank.getStatus());
            helper.assertTrue(furnace.getUpgradeSpeedMultiplier() > 1.4F,
                    "Fornão devia receber bônus 1,5× da Manivela: " + furnace.getUpgradeSpeedMultiplier());

            // Agora coloca uma segunda estrutura (Fornão virado para o SUL) tocando a Manivela em z=7:
            // controlador em (3,2,9) virado para o SUL tem Porto de Upgrade em (3,2,7), encostando em (3,2,6) da Manivela!
            BlockPos secondFurnacePos = new BlockPos(3, 2, 9);
            helper.setBlock(secondFurnacePos, ModBlocks.GREAT_FURNACE.get().defaultBlockState()
                    .setValue(StationControllerBlock.FACING, Direction.SOUTH));
            GreatFurnaceBlockEntity second = helper.getBlockEntity(secondFurnacePos);
            second.autoBuild(creative);
            second.tryForm();
            helper.assertTrue(second.isFormed(), "Segundo Fornão não montou");
        });

        helper.runAtTickTime(120, () -> {
            furnace.invalidateUpgrades();
            helper.assertTrue(crank.getStatus() == StationStatus.SHARED_CRANK,
                    "Manivela tocando 2 estruturas devia avisar SHARED_CRANK, foi: " + crank.getStatus());
            helper.assertTrue(furnace.getUpgradeSpeedMultiplier() == 1.0F,
                    "Manivela compartilhada não pode dar bônus: " + furnace.getUpgradeSpeedMultiplier());
            Golemmancy.LOGGER.info("[teste] Manivela 2×2 (+50% e bloqueio de compartilhamento) OK");
            helper.succeed();
        });
    }

    /** Fornão puxa combustível de Upgrade de Combustão, Líquidos (Lava) e Energia (RF) — e 50% de eficiência quando dividido. */
    @GameTest(template = MEDIUM, timeoutTicks = 200)
    public static void furnaceUsesAllThreeUpgradesAndSharedEfficiency(GameTestHelper helper) {
        resetArena(helper);
        Player creative = makeCreativePlayer(helper);

        // Fornão 1 em (3,2,2) virado NORTE -> Porto de Upgrade em (3,2,4).
        BlockPos f1Pos = new BlockPos(3, 2, 2);
        helper.setBlock(f1Pos, ModBlocks.GREAT_FURNACE.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        GreatFurnaceBlockEntity f1 = helper.getBlockEntity(f1Pos);
        f1.autoBuild(creative);
        f1.tryForm();
        helper.assertTrue(f1.isFormed(), "Fornão 1 não montou");

        // Upgrade em (3,2,5) encostado no Porto de Upgrade (3,2,4).
        BlockPos upgPos = new BlockPos(3, 2, 5);

        // 1) Combustão: carvão rende 1600 ticks a 100%.
        helper.setBlock(upgPos, ModBlocks.COMBUSTION_UPGRADE.get());
        StructureUpgradeBlockEntity comb = helper.getBlockEntity(upgPos);
        comb.getFuelItems().setStackInSlot(0, new ItemStack(Items.COAL, 1));
        f1.invalidateUpgrades();
        int coalBurn = f1.consumeUpgradeCombustionFuel();
        helper.assertTrue(coalBurn == 1600, "Carvão a 100% devia dar 1600 ticks, deu " + coalBurn);

        // 2) Líquidos: 100 mB de Lava rende 1600 ticks a 100%.
        helper.setBlock(upgPos, ModBlocks.FLUID_UPGRADE.get());
        StructureUpgradeBlockEntity fluidUpg = helper.getBlockEntity(upgPos);
        fluidUpg.getFluidTank().fill(new FluidStack(Fluids.LAVA, 200), IFluidHandler.FluidAction.EXECUTE);
        f1.invalidateUpgrades();
        int lavaBurn = f1.consumeUpgradeFurnaceFluid();
        helper.assertTrue(lavaBurn == 1600 && fluidUpg.getFluidTank().getFluidAmount() == 100,
                "Lava a 100% devia dar 1600 ticks e gastar 100 mB, deu " + lavaBurn);

        // 3) Energia: 400 RF a 100% funciona; ao encostar um 2º Fornão (eficiência 50%), exige 800 RF!
        helper.setBlock(upgPos, ModBlocks.ENERGY_UPGRADE.get());
        StructureUpgradeBlockEntity energyUpg = helper.getBlockEntity(upgPos);
        energyUpg.getEnergyStorage().receiveEnergy(1000, false);
        f1.invalidateUpgrades();
        helper.assertTrue(f1.consumeUpgradeEnergy(StructureUpgradeBlockEntity.FURNACE_RF_PER_STEP),
                "400 RF a 100% devia consumir");
        helper.assertTrue(energyUpg.getEnergyStored() == 600,
                "Deviam sobrar 600 RF, sobrou " + energyUpg.getEnergyStored());

        // Monta 2º Fornão virado para o SUL com Porto de Upgrade em (3,2,6) -> divide o upgrade em (3,2,5)!
        BlockPos f2Pos = new BlockPos(3, 2, 8);
        helper.setBlock(f2Pos, ModBlocks.GREAT_FURNACE.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.SOUTH));
        GreatFurnaceBlockEntity f2 = helper.getBlockEntity(f2Pos);
        f2.autoBuild(creative);
        f2.tryForm();
        helper.assertTrue(f2.isFormed(), "Fornão 2 não montou");
        helper.assertTrue(energyUpg.getAttachedStationCount() == 2 && energyUpg.getEfficiency() == 0.5F,
                "Upgrade dividido devia ter 2 estruturas e eficiência 0,5");

        // Com apenas 600 RF restantes e eficiência 50% (custo 800 RF), não pode conseguir consumir!
        helper.assertFalse(f1.consumeUpgradeEnergy(StructureUpgradeBlockEntity.FURNACE_RF_PER_STEP),
                "600 RF não deviam bastar para 400 RF a 50% de eficiência (precisa 800 RF)");
        energyUpg.getEnergyStorage().receiveEnergy(200, false); // total 800 RF
        helper.assertTrue(f1.consumeUpgradeEnergy(StructureUpgradeBlockEntity.FURNACE_RF_PER_STEP),
                "800 RF deviam bastar para 400 RF a 50% de eficiência");
        helper.assertTrue(energyUpg.getEnergyStored() == 0, "Devia consumir todos os 800 RF");

        Golemmancy.LOGGER.info("[teste] Fornão com upgrades Combustão/Líquidos/Energia e divisão 50% OK");
        helper.succeed();
    }

    /** Montadora + Upgrade de Líquidos com 1.000 mB de Suco produz golem ★ Supervigoroso (+50% corda, +40% vida, +15% vel.). */
    @GameTest(template = MEDIUM, timeoutTicks = 220)
    public static void assemblerJuiceUpgradeProducesSupervigorousGolem(GameTestHelper helper) {
        resetArena(helper);
        Player creative = makeCreativePlayer(helper);

        // Montadora virada para o NORTE: controlador em (4,2,2).
        BlockPos asmPos = new BlockPos(4, 2, 2);
        helper.setBlock(asmPos, ModBlocks.GOLEM_ASSEMBLER.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        GolemAssemblerBlockEntity assembler = helper.getBlockEntity(asmPos);
        assembler.autoBuild(creative);
        assembler.tryForm();
        helper.assertTrue(assembler.isFormed() && !assembler.getUpgradePorts().isEmpty(),
                "Montadora não montou com Portos de Upgrade");

        // Coloca Upgrade de Líquidos encostado no primeiro Porto de Upgrade da Montadora (em cima ou atrás livre).
        BlockPos upgPortAbs = assembler.getUpgradePorts().getFirst();
        BlockPos fluidUpgAbs = null;
        for (Direction d : Direction.values()) {
            BlockPos cand = upgPortAbs.relative(d);
            if (helper.getLevel().getBlockState(cand).isAir()) {
                fluidUpgAbs = cand;
                break;
            }
        }
        helper.assertTrue(fluidUpgAbs != null, "sem espaço livre ao lado do Porto de Upgrade da Montadora");
        helper.getLevel().setBlock(fluidUpgAbs, ModBlocks.FLUID_UPGRADE.get().defaultBlockState(), 3);
        StructureUpgradeBlockEntity fluidUpg = (StructureUpgradeBlockEntity) helper.getLevel().getBlockEntity(fluidUpgAbs);
        fluidUpg.getFluidTank().fill(new FluidStack(ModFluids.JUICE.get(), 1000), IFluidHandler.FluidAction.EXECUTE);
        assembler.invalidateUpgrades();

        // Operador: Golem de Argila com Mãos Hábeis.
        ClayGolem clay = helper.spawn(ModEntities.CLAY_GOLEM.get(), new BlockPos(4, 1, 1));
        clay.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.NIMBLE_HANDS.get()));
        assembler.replaceOperator(clay);

        // Receita do Golem de Palha (1 fardo de feno + 2 trigos).
        assembler.selectRecipeById("straw_golem");
        assembler.getItems().setStackInSlot(0, new ItemStack(Items.HAY_BLOCK, 1));
        assembler.getItems().setStackInSlot(1, new ItemStack(Items.WHEAT, 2));

        helper.succeedWhen(() -> {
            ItemStack out = assembler.getItems().getStackInSlot(GolemAssemblerBlockEntity.OUTPUT_START);
            helper.assertTrue(out.is(ModItems.ASSEMBLED_STRAW_GOLEM.get()), "ainda não montou o Golem de Palha");
            int boost = out.getOrDefault(ModDataComponents.GOLEM_BOOST.get(), 0);
            helper.assertTrue(boost == 2, "esperava GOLEM_BOOST = 2 (Supervigoroso), veio " + boost);
            helper.assertTrue(fluidUpg.getFluidTank().getFluidAmount() == 0,
                    "Suco não foi consumido: sobrou " + fluidUpg.getFluidTank().getFluidAmount());

            // Confere os atributos aplicados num golem com tier 2.
            StrawGolem normal = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(8, 1, 1));
            StrawGolem superG = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(9, 1, 1));
            superG.setBoostTier(2);
            helper.assertTrue(superG.getMaxWind() == normal.getMaxWind() * 3 / 2,
                    "Supervigoroso devia ter +50% corda máxima: " + superG.getMaxWind());
            helper.assertTrue(superG.getMaxHealth() > normal.getMaxHealth() * 1.35F,
                    "Supervigoroso devia ter +40% vida máxima: " + superG.getMaxHealth());
            helper.assertTrue(superG.getAttributeValue(Attributes.MOVEMENT_SPEED)
                            > normal.getAttributeValue(Attributes.MOVEMENT_SPEED) * 1.12,
                    "Supervigoroso devia ter +15% velocidade");
            Golemmancy.LOGGER.info("[teste] Montadora + Suco -> Supervigoroso (corda={}, vida={}) OK",
                    superG.getMaxWind(), superG.getMaxHealth());
        });
    }

    /**
     * Receitas melhores da Mesa Avançada pedem pesquisa: sem o Celeiro, "2 Cestos" fica em "Precisa de pesquisa";
     * com a pesquisa, sai. Confere também que toda pesquisa de receita tem receita e toda receita aponta para
     * uma pesquisa que existe. Lote próprio: liga a regra das travas só aqui.
     */
    @GameTest(template = MEDIUM, timeoutTicks = 300, batch = "research_recipes")
    public static void advancedTableRecipeNeedsResearch(GameTestHelper helper) {
        resetArena(helper);
        var server = helper.getLevel().getServer();
        var rule = helper.getLevel().getGameRules().getRule(com.golemmancy.research.ResearchLocks.RULE);
        var research = com.golemmancy.research.ResearchSavedData.get(helper.getLevel());
        boolean had = research.isCompleted("seed_vault");
        research.uncompleteForTest(server, "seed_vault");
        rule.set(true, server);

        var all = com.golemmancy.structure.table.AdvancedCraftingRecipes.all(helper.getLevel());
        for (var holder : all) {
            String r = holder.value().research();
            helper.assertTrue(r.isEmpty() || com.golemmancy.research.ResearchNodes.byId(r) != null,
                    "receita " + holder.id() + " pede pesquisa que não existe: " + r);
        }
        for (var node : com.golemmancy.research.ResearchNodes.all()) {
            if (node.givesBonus()) continue;
            helper.assertTrue(all.stream().anyMatch(h -> h.value().research().equals(node.id())),
                    "pesquisa de receita sem receita: " + node.id());
        }

        Player creative = makeCreativePlayer(helper);
        BlockPos tablePos = new BlockPos(3, 2, 3);
        helper.setBlock(tablePos, ModBlocks.ADVANCED_TABLE.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        AdvancedTableBlockEntity table = helper.getBlockEntity(tablePos);
        table.autoBuild(creative);
        table.tryForm();
        helper.assertTrue(table.isFormed(), "Mesa Avançada não montou");
        ClayGolem clay = helper.spawn(ModEntities.CLAY_GOLEM.get(), new BlockPos(3, 1, 2));
        clay.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.LEATHER_GLOVES.get()));
        table.replaceOperator(clay);
        table.selectAdvancedRecipeById("bulk_basket");
        helper.assertTrue(table.getSelectedAdvancedRecipe() != null, "receita bulk_basket não carregou");
        table.getItems().setStackInSlot(0, new ItemStack(Items.STICK, 8));
        table.getItems().setStackInSlot(1, new ItemStack(Items.STRING, 1));

        helper.runAtTickTime(30, () -> {
            helper.assertTrue(table.getStatus() == StationStatus.NEEDS_RESEARCH,
                    "sem o Celeiro devia acusar NEEDS_RESEARCH, acusou " + table.getStatus());
            research.complete(server, "seed_vault");
        });
        helper.runAfterDelay(31, () -> helper.succeedWhen(() -> {
            ItemStack out = table.getItems().getStackInSlot(AdvancedTableBlockEntity.OUTPUT_START);
            helper.assertTrue(out.is(ModItems.BASKET.get()) && out.getCount() == 2,
                    "não fez 2 Cestos com a pesquisa (status " + table.getStatus() + ")");
            if (!had) research.uncompleteForTest(server, "seed_vault");
            rule.set(false, server);
            Golemmancy.LOGGER.info("[teste] Mesa Avançada: receita travada por pesquisa e liberada OK");
        }));
    }

    /** Mesa Avançada fabrica Bateria de Cobre usando Upgrade de Líquidos (Suco) + Upgrade de Energia (RF). */
    @GameTest(template = MEDIUM, timeoutTicks = 200)
    public static void advancedTableCraftsCopperBatteryWithUpgrades(GameTestHelper helper) {
        resetArena(helper);
        Player creative = makeCreativePlayer(helper);

        // Mesa Avançada: controlador em (3,2,3) virado NORTE -> 3 Portos de Upgrade em (2..4, 2, 5).
        BlockPos tablePos = new BlockPos(3, 2, 3);
        helper.setBlock(tablePos, ModBlocks.ADVANCED_TABLE.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        AdvancedTableBlockEntity table = helper.getBlockEntity(tablePos);
        table.autoBuild(creative);
        table.tryForm();
        helper.assertTrue(table.isFormed() && table.getUpgradePorts().size() == 3, "Mesa Avançada não montou");

        // Operador com Luvas de Couro.
        ClayGolem clay = helper.spawn(ModEntities.CLAY_GOLEM.get(), new BlockPos(3, 1, 2));
        clay.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.LEATHER_GLOVES.get()));
        table.replaceOperator(clay);

        // Seleciona receita avançada copper_battery (4 cobre + 2 redstone + 500 mB Suco + 2000 RF).
        table.selectAdvancedRecipeById("copper_battery");
        helper.assertTrue(table.getSelectedAdvancedRecipe() != null, "receita copper_battery não carregou");
        table.getItems().setStackInSlot(0, new ItemStack(Items.COPPER_INGOT, 4));
        table.getItems().setStackInSlot(1, new ItemStack(Items.REDSTONE, 2));

        // Sem upgrades acoplados, ao rodar 25 ticks deve avisar MISSING_UPGRADE.
        helper.runAtTickTime(25, () -> {
            helper.assertTrue(table.getStatus() == StationStatus.MISSING_UPGRADE,
                    "sem upgrades devia acusar MISSING_UPGRADE, acusou " + table.getStatus());

            // Encosta Upgrade de Líquidos em (2,2,6) com 500 mB de Suco e Upgrade de Energia em (4,2,6) com 2000 RF.
            helper.setBlock(new BlockPos(2, 2, 6), ModBlocks.FLUID_UPGRADE.get());
            StructureUpgradeBlockEntity fluidUpg = helper.getBlockEntity(new BlockPos(2, 2, 6));
            fluidUpg.getFluidTank().fill(new FluidStack(ModFluids.JUICE.get(), 500), IFluidHandler.FluidAction.EXECUTE);

            helper.setBlock(new BlockPos(4, 2, 6), ModBlocks.ENERGY_UPGRADE.get());
            StructureUpgradeBlockEntity energyUpg = helper.getBlockEntity(new BlockPos(4, 2, 6));
            energyUpg.getEnergyStorage().receiveEnergy(2000, false);
            table.invalidateUpgrades();
        });

        helper.succeedWhen(() -> {
            ItemStack out = table.getItems().getStackInSlot(AdvancedTableBlockEntity.OUTPUT_START);
            helper.assertTrue(out.is(ModItems.COPPER_BATTERY.get()), "ainda não produziu Bateria de Cobre");
            StructureUpgradeBlockEntity fluidUpg = helper.getBlockEntity(new BlockPos(2, 2, 6));
            StructureUpgradeBlockEntity energyUpg = helper.getBlockEntity(new BlockPos(4, 2, 6));
            helper.assertTrue(fluidUpg.getFluidTank().getFluidAmount() == 0, "Suco não foi consumido");
            helper.assertTrue(energyUpg.getEnergyStored() == 0, "RF não foi consumido");

            // Testa equipar a Bateria de Cobre no Coração de um Palha e de um Golem de Lã.
            StrawGolem straw = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(8, 1, 2));
            straw.setPart(PartSlot.FIRST_CORE_INDEX, new ItemStack(ModItems.COPPER_BATTERY.get()));
            helper.assertTrue(straw.getMaxWind() == 18_000, "Bateria devia subir corda do Palha para 18.000, deu " + straw.getMaxWind());

            WoolGolem wool = helper.spawn(ModEntities.WOOL_GOLEM.get(), new BlockPos(9, 3, 2));
            helper.assertTrue(wool.getEnergyCapacity() == WoolGolem.BASE_ENERGY_CAPACITY, "Lã base = 4000 RF");
            wool.setPart(PartSlot.FIRST_CORE_INDEX, new ItemStack(ModItems.COPPER_BATTERY.get()));
            helper.assertTrue(wool.getEnergyCapacity() == WoolGolem.BASE_ENERGY_CAPACITY + WoolGolem.BATTERY_ENERGY_BONUS,
                    "Lã com Bateria de Cobre devia carregar 12.000 RF");

            Golemmancy.LOGGER.info("[teste] Mesa Avançada (Líquido + RF) -> Bateria de Cobre OK");
        });
    }

    /** Circuito completo: Gerador carrega Upgrade de Energia → Golem de Lã voa e entrega RF no Upgrade de destino. */
    @GameTest(template = MEDIUM, timeoutTicks = 240)
    public static void generatorAndWoolGolemTransportRf(GameTestHelper helper) {
        resetArena(helper);
        Player creative = makeCreativePlayer(helper);

        // Gerador de Energia montado em (2,2,2) virado NORTE.
        BlockPos genPos = new BlockPos(2, 2, 2);
        helper.setBlock(genPos, ModBlocks.POWER_GENERATOR.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        PowerGeneratorBlockEntity gen = helper.getBlockEntity(genPos);
        gen.autoBuild(creative);
        gen.tryForm();
        helper.assertTrue(gen.isFormed() && !gen.getUpgradePorts().isEmpty(), "Gerador não montou com Porto de Upgrade");

        // Encosta Upgrade de Energia (origem) no Porto de Upgrade do Gerador.
        BlockPos genUpgPortAbs = gen.getUpgradePorts().getFirst();
        BlockPos srcAbs = null;
        for (Direction d : Direction.values()) {
            BlockPos cand = genUpgPortAbs.relative(d);
            if (helper.getLevel().getBlockState(cand).isAir()) {
                srcAbs = cand;
                break;
            }
        }
        helper.assertTrue(srcAbs != null, "sem espaço livre ao lado do Porto de Upgrade do Gerador");
        helper.getLevel().setBlock(srcAbs, ModBlocks.ENERGY_UPGRADE.get().defaultBlockState(), 3);
        gen.invalidateUpgrades();

        // Confirma que acesso com lado (cabos) é bloqueado e acesso sem lado (golems) funciona.
        helper.assertTrue(helper.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, srcAbs, Direction.UP) == null,
                "Upgrade de Energia não pode expor RF para cabos laterais");
        helper.assertTrue(helper.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, srcAbs, null) != null,
                "Upgrade de Energia deve expor RF para golems (side == null)");

        // Golem de Palha corre no Gerador.
        StrawGolem runner = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(2, 1, 1));
        gen.replaceOperator(runner);

        // Upgrade de Energia (destino) em (8,2,7).
        BlockPos dstRel = new BlockPos(8, 2, 7);
        helper.setBlock(dstRel, ModBlocks.ENERGY_UPGRADE.get());
        BlockPos dstAbs = helper.absolutePos(dstRel);

        // Golem de Lã em rota de RF: srcAbs -> dstAbs.
        WoolGolem wool = helper.spawn(ModEntities.WOOL_GOLEM.get(), new BlockPos(6, 3, 5));
        wool.setPickupPos(srcAbs);
        wool.setDropoffPos(dstAbs);

        helper.succeedWhen(() -> {
            StructureUpgradeBlockEntity dst = helper.getBlockEntity(dstRel);
            helper.assertTrue(dst.getEnergyStored() >= 500,
                    "Golem de Lã ainda não entregou RF suficiente no destino: " + dst.getEnergyStored());
            Golemmancy.LOGGER.info("[teste] Gerador -> Upgrade Energia -> Golem de Lã -> Destino ({} RF entregues) OK",
                    dst.getEnergyStored());
        });
    }
}
