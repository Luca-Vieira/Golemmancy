package com.golemmancy.gametest;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.StrawGolem;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.registry.ModBlocks;
import com.golemmancy.registry.ModEntities;
import com.golemmancy.registry.ModItems;
import com.golemmancy.structure.ControllerPlacement;
import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.GolemPortBlockEntity;
import com.golemmancy.structure.StructurePartBlock;
import com.golemmancy.structure.StructurePartBlockEntity;
import com.golemmancy.structure.furnace.GreatFurnaceBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

import com.golemmancy.structure.StationControllerBlock;

/**
 * Testes das estruturas: montar, desmontar, operador e o Fornão trabalhando com golems.
 *
 * <p>O Fornão provisório é um cubo 3×3×3 de tijolos (x 2–4, y 1–3, z 3–5), com o controlador na frente
 * (lado norte), no meio, e um porto em cada lado (oeste e leste), também no meio.
 */
@GameTestHolder(Golemmancy.MODID)
@PrefixGameTestTemplate(false)
public class StationGameTests {
    private static final String EMPTY = "empty_7x4x7";

    private static final BlockPos CONTROLLER = new BlockPos(3, 2, 3);
    private static final BlockPos PORT_WEST = new BlockPos(2, 2, 4);
    private static final BlockPos PORT_EAST = new BlockPos(4, 2, 4);
    private static final BlockPos OPERATOR_SPOT = new BlockPos(3, 1, 2);

    /** Constrói o Fornão provisório (sem montar). */
    private static void buildFurnace(GameTestHelper helper) {
        for (int x = 0; x < 7; x++) {
            for (int z = 0; z < 7; z++) helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        }
        for (int x = 2; x <= 4; x++) {
            for (int y = 1; y <= 3; y++) {
                for (int z = 3; z <= 5; z++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (pos.equals(new BlockPos(3, 2, 4))) continue; // miolo: "tanto faz"
                    helper.setBlock(pos, Blocks.BRICKS);
                }
            }
        }
        helper.setBlock(PORT_WEST, ModBlocks.GOLEM_PORT.get());
        helper.setBlock(PORT_EAST, ModBlocks.GOLEM_PORT.get());
        helper.setBlock(new BlockPos(3, 2, 5), ModBlocks.UPGRADE_PORT.get());
        BlockState controller = ModBlocks.GREAT_FURNACE.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH);
        helper.setBlock(CONTROLLER, controller);
    }

    private static GreatFurnaceBlockEntity formFurnace(GameTestHelper helper) {
        buildFurnace(helper);
        GreatFurnaceBlockEntity furnace = helper.getBlockEntity(CONTROLLER);
        furnace.tryForm();
        helper.assertTrue(furnace.isFormed(), "o Fornão não montou");
        helper.assertTrue(furnace.getUpgradePorts().size() == 1,
                "Fornão devia registrar 1 Porto de Upgrade: " + furnace.getUpgradePorts().size());
        return furnace;
    }

    private static StrawGolem spawnOperator(GameTestHelper helper, GreatFurnaceBlockEntity furnace, boolean withGloves) {
        StrawGolem golem = helper.spawn(ModEntities.STRAW_GOLEM.get(), OPERATOR_SPOT);
        if (withGloves) golem.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.OVEN_GLOVES.get()));
        furnace.setOperator(golem.getUUID());
        golem.setStationPos(furnace.getBlockPos());
        return golem;
    }

    private static int countOutputs(GreatFurnaceBlockEntity furnace) {
        int total = 0;
        for (int i = 0; i < GreatFurnaceBlockEntity.OUTPUT_COUNT; i++) {
            ItemStack stack = furnace.getItems().getStackInSlot(GreatFurnaceBlockEntity.OUTPUT_START + i);
            if (stack.is(Items.IRON_INGOT)) total += stack.getCount();
        }
        return total;
    }

    /** Monta, confere que a casca virou peça, quebra uma peça e confere que o resto voltou a ser tijolo. */
    @GameTest(template = EMPTY)
    public static void furnaceFormsAndUnforms(GameTestHelper helper) {
        GreatFurnaceBlockEntity furnace = formFurnace(helper);
        BlockPos casing = new BlockPos(2, 1, 3);
        helper.assertBlockPresent(ModBlocks.STRUCTURE_PART.get(), casing);
        StructurePartBlockEntity part = helper.getBlockEntity(casing);
        helper.assertTrue(part.getOriginal().is(Blocks.BRICKS), "a peça não lembra que era tijolo");
        helper.assertBlockPresent(ModBlocks.GOLEM_PORT.get(), PORT_WEST);

        helper.destroyBlock(casing);
        helper.assertFalse(furnace.isFormed(), "o Fornão continuou montado depois de quebrar uma peça");
        helper.assertBlockPresent(Blocks.BRICKS, new BlockPos(4, 3, 5));
        helper.assertBlockPresent(Blocks.BRICKS, new BlockPos(4, 1, 3));
        helper.assertBlockPresent(Blocks.AIR, casing);
        helper.succeed();
    }

    /**
     * Com modelo montado, o porto de golem some (o modelo o desenha; antes os dois piscavam um sobre o outro),
     * mas continua ligado e clicável. Ao desmontar, ele volta a aparecer.
     */
    @GameTest(template = EMPTY)
    public static void formedModelHidesGolemPorts(GameTestHelper helper) {
        GreatFurnaceBlockEntity furnace = formFurnace(helper);
        BlockState port = helper.getBlockState(PORT_WEST);
        helper.assertTrue(port.is(ModBlocks.GOLEM_PORT.get()), "o porto deixou de ser porto");
        helper.assertTrue(port.getValue(StructurePartBlock.HIDDEN), "o porto ficou à vista sob o modelo montado");
        GolemPortBlockEntity portEntity = helper.getBlockEntity(PORT_WEST);
        helper.assertTrue(furnace.getBlockPos().equals(portEntity.getControllerPos()), "o porto escondido não ficou ligado");

        furnace.unform(null);
        helper.assertFalse(helper.getBlockState(PORT_WEST).getValue(StructurePartBlock.HIDDEN),
                "o porto continuou escondido depois de desmontar");
        helper.succeed();
    }

    /** Forma incompleta: não monta, e nada vira peça. */
    @GameTest(template = EMPTY)
    public static void incompleteFurnaceDoesNotForm(GameTestHelper helper) {
        buildFurnace(helper);
        helper.setBlock(new BlockPos(4, 3, 5), Blocks.STONE);
        GreatFurnaceBlockEntity furnace = helper.getBlockEntity(CONTROLLER);
        furnace.tryForm();
        helper.assertFalse(furnace.isFormed(), "montou com um bloco errado");
        helper.assertBlockPresent(Blocks.BRICKS, new BlockPos(2, 1, 3));
        helper.succeed();
    }

    /** Montada virada para o leste (rotação diferente da escrita no arquivo). */
    @GameTest(template = EMPTY)
    public static void furnaceFormsRotated(GameTestHelper helper) {
        for (int x = 0; x < 7; x++) {
            for (int z = 0; z < 7; z++) helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        }
        // Mesmo cubo, mas o controlador no lado leste (x=4) e os portos no norte e no sul.
        for (int x = 2; x <= 4; x++) {
            for (int y = 1; y <= 3; y++) {
                for (int z = 2; z <= 4; z++) {
                    if (x == 3 && y == 2 && z == 3) continue;
                    helper.setBlock(new BlockPos(x, y, z), Blocks.BRICKS);
                }
            }
        }
        helper.setBlock(new BlockPos(3, 2, 2), ModBlocks.GOLEM_PORT.get());
        helper.setBlock(new BlockPos(3, 2, 4), ModBlocks.GOLEM_PORT.get());
        helper.setBlock(new BlockPos(2, 2, 3), ModBlocks.UPGRADE_PORT.get());
        BlockPos controllerPos = new BlockPos(4, 2, 3);
        helper.setBlock(controllerPos, ModBlocks.GREAT_FURNACE.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        GreatFurnaceBlockEntity furnace = helper.getBlockEntity(controllerPos);
        furnace.tryForm();
        helper.assertTrue(furnace.isFormed(), "não montou virado para o leste");
        helper.assertBlockProperty(controllerPos, StationControllerBlock.FACING, Direction.EAST);
        helper.succeed();
    }

    /** Operador com luvas: o Fornão cozinha. */
    @GameTest(template = EMPTY, timeoutTicks = 600)
    public static void furnaceSmeltsWithOperator(GameTestHelper helper) {
        GreatFurnaceBlockEntity furnace = formFurnace(helper);
        spawnOperator(helper, furnace, true);
        furnace.designateFrom(new ItemStack(Items.RAW_IRON));
        IItemHandler port = furnace.getPortItemHandler();
        for (int i = 0; i < port.getSlots(); i++) port.insertItem(i, new ItemStack(Items.RAW_IRON, 3), false);
        for (int i = 0; i < port.getSlots(); i++) port.insertItem(i, new ItemStack(Items.COAL, 1), false);

        helper.succeedWhen(() -> {
            helper.assertTrue(countOutputs(furnace) == 3, "lingotes prontos: " + countOutputs(furnace));
            Golemmancy.LOGGER.info("[teste] Fornão cozinhou 3 lingotes no tick {}", helper.getTick());
        });
    }

    /** D104: enquanto o Fornão trabalha, o operador faz a animação pedida nos dados (mexer as mãos). */
    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void operatorPlaysDataDrivenWorkAnimation(GameTestHelper helper) {
        GreatFurnaceBlockEntity furnace = formFurnace(helper);
        helper.assertTrue(furnace.getDefinition().operatorAnimation() == com.golemmancy.entity.GolemWorkAnimation.HANDS,
                "animação do Fornão nos dados: " + furnace.getDefinition().operatorAnimation());
        boolean rejected = false;
        try {
            com.golemmancy.entity.GolemWorkAnimation.byId("dançar");
        } catch (IllegalArgumentException e) {
            rejected = true;
        }
        helper.assertTrue(rejected, "animação desconhecida foi aceita");
        StrawGolem golem = spawnOperator(helper, furnace, true);
        helper.assertTrue(golem.getWorkAnimation() == com.golemmancy.entity.GolemWorkAnimation.NONE, "animando antes de trabalhar");
        furnace.designateFrom(new ItemStack(Items.RAW_IRON));
        IItemHandler port = furnace.getPortItemHandler();
        for (int i = 0; i < port.getSlots(); i++) port.insertItem(i, new ItemStack(Items.RAW_IRON, 3), false);
        for (int i = 0; i < port.getSlots(); i++) port.insertItem(i, new ItemStack(Items.COAL, 1), false);
        helper.succeedWhen(() -> helper.assertTrue(
                golem.getWorkAnimation() == com.golemmancy.entity.GolemWorkAnimation.HANDS,
                "operador não mexe as mãos: " + golem.getWorkAnimation()));
    }

    /** Operador sem luvas: o Fornão avisa e não trabalha. */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void operatorWithoutGlovesDoesNotWork(GameTestHelper helper) {
        GreatFurnaceBlockEntity furnace = formFurnace(helper);
        spawnOperator(helper, furnace, false);
        furnace.designateFrom(new ItemStack(Items.RAW_IRON));
        furnace.getItems().setStackInSlot(0, new ItemStack(Items.RAW_IRON, 3));
        furnace.getItems().setStackInSlot(GreatFurnaceBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL, 1));
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(furnace.getStatus() == StationStatus.WRONG_PART, "estado: " + furnace.getStatus());
            helper.assertTrue(countOutputs(furnace) == 0, "cozinhou sem as luvas");
            helper.succeed();
        });
    }

    /** Sem receita designada (e sem crafting livre), não cozinha nada. */
    @GameTest(template = EMPTY, timeoutTicks = 260)
    public static void furnaceNeedsARecipe(GameTestHelper helper) {
        GreatFurnaceBlockEntity furnace = formFurnace(helper);
        spawnOperator(helper, furnace, true);
        helper.assertTrue(furnace.getPortItemHandler().insertItem(0, new ItemStack(Items.RAW_IRON, 3), false).getCount() == 3,
                "o porto aceitou ingrediente sem receita designada");
        furnace.getItems().setStackInSlot(0, new ItemStack(Items.RAW_IRON, 3));
        furnace.getItems().setStackInSlot(GreatFurnaceBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL, 1));
        helper.runAfterDelay(80, () -> {
            helper.assertTrue(furnace.getStatus() == StationStatus.NO_RECIPE, "estado: " + furnace.getStatus());
            furnace.toggleFreeCrafting();
            // Crafting livre é ~25% mais lento que o designado (125 ticks em vez de 100 — D97).
            helper.runAfterDelay(150, () -> {
                helper.assertTrue(countOutputs(furnace) >= 1, "crafting livre não cozinhou");
                helper.succeed();
            });
        });
    }

    /**
     * Linha completa: um golem leva minério e carvão do baú até o porto oeste, o operador cozinha,
     * e outro golem retira os lingotes pelo porto leste e guarda noutro baú.
     */
    @GameTest(template = EMPTY, timeoutTicks = 1600)
    public static void golemsRunAFurnaceLine(GameTestHelper helper) {
        GreatFurnaceBlockEntity furnace = formFurnace(helper);
        spawnOperator(helper, furnace, true);
        furnace.designateFrom(new ItemStack(Items.RAW_IRON));

        BlockPos source = new BlockPos(0, 1, 1);
        BlockPos target = new BlockPos(6, 1, 1);
        helper.setBlock(source, Blocks.CHEST);
        helper.setBlock(target, Blocks.CHEST);
        ChestBlockEntity sourceChest = helper.getBlockEntity(source);
        ChestBlockEntity targetChest = helper.getBlockEntity(target);
        sourceChest.setItem(0, new ItemStack(Items.RAW_IRON, 3));
        sourceChest.setItem(1, new ItemStack(Items.COAL, 1));
        // Pedra não vai ao forno: o golem não deve nem pegar (o Fornão faz ferro).
        sourceChest.setItem(2, new ItemStack(Items.COBBLESTONE, 5));

        StrawGolem supplier = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(1, 1, 2));
        supplier.setPickupPos(helper.absolutePos(source));
        supplier.setDropoffPos(helper.absolutePos(PORT_WEST));
        StrawGolem collector = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(5, 1, 2));
        collector.setPickupPos(helper.absolutePos(PORT_EAST));
        collector.setDropoffPos(helper.absolutePos(target));

        helper.succeedWhen(() -> {
            int ingots = targetChest.countItem(Items.IRON_INGOT);
            helper.assertTrue(ingots == 3, "lingotes no baú final: " + ingots + " (Fornão: " + furnace.getStatus() + ")");
            helper.assertTrue(sourceChest.countItem(Items.COBBLESTONE) == 5, "o golem levou pedra para o Fornão");
            helper.assertFalse(supplier.isCarrying(), "o fornecedor ficou segurando algo");
            Golemmancy.LOGGER.info("[teste] linha do Fornão concluída no tick {}", helper.getTick());
        });
    }

    /** Só o chão e o controlador: com Shift+clique, o jogador constrói tudo com os blocos do inventário. */
    private static GreatFurnaceBlockEntity placeLoneController(GameTestHelper helper) {
        for (int x = 0; x < 7; x++) {
            for (int z = 0; z < 7; z++) helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        }
        helper.setBlock(CONTROLLER, ModBlocks.GREAT_FURNACE.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        return helper.getBlockEntity(CONTROLLER);
    }

    @GameTest(template = EMPTY)
    public static void autoBuildWithInventory(GameTestHelper helper) {
        GreatFurnaceBlockEntity furnace = placeLoneController(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getInventory().add(new ItemStack(Items.BRICKS, 30));
        player.getInventory().add(new ItemStack(ModItems.GOLEM_PORT.get(), 2));
        player.getInventory().add(new ItemStack(ModItems.UPGRADE_PORT.get(), 1));
        furnace.autoBuild(player);
        furnace.tryForm();
        helper.assertTrue(furnace.isFormed(), "não montou depois de construir sozinho");
        helper.assertTrue(player.getInventory().countItem(Items.BRICKS) == 30 - 22,
                "tijolos gastos errado: sobraram " + player.getInventory().countItem(Items.BRICKS));
        helper.assertTrue(player.getInventory().countItem(ModItems.GOLEM_PORT.get()) == 0, "não usou os portos");
        helper.assertTrue(player.getInventory().countItem(ModItems.UPGRADE_PORT.get()) == 0, "não usou o porto de upgrade");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void autoBuildReportsWhatIsMissing(GameTestHelper helper) {
        GreatFurnaceBlockEntity furnace = placeLoneController(helper);
        helper.setBlock(new BlockPos(2, 1, 3), Blocks.DIRT); // no caminho
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.getInventory().add(new ItemStack(Items.BRICKS, 10));
        furnace.autoBuild(player);
        furnace.tryForm();
        helper.assertFalse(furnace.isFormed(), "montou sem ter os blocos");
        helper.assertTrue(player.getInventory().countItem(Items.BRICKS) == 0, "não usou os tijolos que tinha");
        helper.assertBlockPresent(Blocks.DIRT, new BlockPos(2, 1, 3)); // não mexe no que está no caminho
        var definition = furnace.getDefinition();
        var problems = definition.mismatches(helper.getLevel(), helper.absolutePos(CONTROLLER),
                net.minecraft.world.level.block.Rotation.NONE);
        long obstructed = problems.stream().filter(m -> m.obstructed()).count();
        helper.assertTrue(obstructed == 1, "blocos no caminho: " + obstructed);
        helper.assertTrue(problems.size() == 1 + (22 - 1 - 10) + 2 + 1, "problemas: " + problems.size());
        helper.succeed();
    }

    /**
     * A base fica no chão: no chão vazio, o controlador do Fornão (que fica na camada do meio) sobe 1 bloco.
     * Com a estrutura já construída em volta do buraco, ele fica onde foi clicado.
     */
    @GameTest(template = EMPTY)
    public static void controllerRisesSoBaseSitsOnGround(GameTestHelper helper) {
        for (int x = 0; x < 7; x++) {
            for (int z = 0; z < 7; z++) helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        }
        var shape = ControllerPlacement.shapeFor(helper.getLevel(), ModBlocks.GREAT_FURNACE.get());
        helper.assertTrue(shape != null, "sem forma do Fornão");
        BlockPos ground = helper.absolutePos(new BlockPos(3, 1, 3));
        helper.assertTrue(ControllerPlacement.controllerPos(helper.getLevel(), ground, shape).equals(ground.above()),
                "no chão vazio, o controlador devia subir 1 bloco");

        buildFurnace(helper);
        helper.setBlock(CONTROLLER, Blocks.AIR);
        BlockPos hole = helper.absolutePos(CONTROLLER);
        helper.assertTrue(ControllerPlacement.controllerPos(helper.getLevel(), hole, shape).equals(hole),
                "com a estrutura pronta em volta, o controlador devia ficar no buraco");
        helper.succeed();
    }

    /** Uma estrutura tem um operador só: atribuir outro golem dispensa o primeiro. */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void onlyOneOperatorPerStation(GameTestHelper helper) {
        GreatFurnaceBlockEntity furnace = formFurnace(helper);
        StrawGolem first = helper.spawn(ModEntities.STRAW_GOLEM.get(), OPERATOR_SPOT);
        StrawGolem second = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(1, 1, 1));
        furnace.replaceOperator(first);
        furnace.replaceOperator(second);
        helper.assertTrue(furnace.isOperator(second), "o segundo golem não virou operador");
        helper.assertTrue(first.getStationPos() == null, "o primeiro golem continuou preso ao posto");
        helper.assertTrue(furnace.getBlockPos().equals(second.getStationPos()), "o segundo golem não foi para o posto");
        helper.succeed();
    }

    /** Golem que acha que é operador, mas a estrutura tem outro: larga o posto sozinho. */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void staleOperatorLeavesPost(GameTestHelper helper) {
        GreatFurnaceBlockEntity furnace = formFurnace(helper);
        StrawGolem stale = helper.spawn(ModEntities.STRAW_GOLEM.get(), OPERATOR_SPOT);
        stale.setStationPos(furnace.getBlockPos()); // a estrutura não sabe dele
        helper.succeedWhen(() -> helper.assertTrue(stale.getStationPos() == null, "não largou o posto"));
    }

    /** Clicar em qualquer bloco da estrutura montada (casca ou porto) abre a tela; desmontada, não. */
    @GameTest(template = EMPTY)
    public static void anyMemberOpensTheScreen(GameTestHelper helper) {
        GreatFurnaceBlockEntity furnace = formFurnace(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (BlockPos member : new BlockPos[] {new BlockPos(4, 3, 5), PORT_EAST}) {
            BlockPos pos = helper.absolutePos(member);
            var result = helper.getLevel().getBlockState(pos).useWithoutItem(helper.getLevel(), player,
                    new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos), Direction.UP, pos, false));
            helper.assertTrue(result == net.minecraft.world.InteractionResult.CONSUME, "clique em " + member + " não abriu a tela: " + result);
        }
        furnace.unform(null);
        BlockPos port = helper.absolutePos(PORT_EAST);
        var result = helper.getLevel().getBlockState(port).useWithoutItem(helper.getLevel(), player,
                new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(port), Direction.UP, port, false));
        helper.assertTrue(result == net.minecraft.world.InteractionResult.PASS, "porto solto abriu a tela");
        helper.succeed();
    }
}
