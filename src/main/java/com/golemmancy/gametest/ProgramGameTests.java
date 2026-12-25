package com.golemmancy.gametest;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.ClayGolem;
import com.golemmancy.entity.StrawGolem;
import com.golemmancy.entity.WoodGolem;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.logistics.GolemConfig;
import com.golemmancy.program.GolemProgram;
import com.golemmancy.registry.ModEntities;
import com.golemmancy.registry.ModItems;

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
 * Testes da Etapa 23: Programação Avançada (§4.7 — Armário de Peças, Modo Simples e Modo Runas).
 */
@GameTestHolder(Golemmancy.MODID)
@PrefixGameTestTemplate(false)
public class ProgramGameTests {
    private static final String EMPTY = "empty_7x4x7";

    private static void stoneFloor(GameTestHelper helper) {
        for (int x = 0; x < 7; x++) {
            for (int z = 0; z < 7; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                for (int y = 1; y <= 3; y++) helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
            }
        }
    }

    /**
     * Ciclo completo do PLANO §4.7: pega Pá no Armário → escava Argila na Área → devolve Pá → equipa Machado!
     */
    @GameTest(template = EMPTY, timeoutTicks = 340)
    public static void programSwapsPartsAtWardrobeAndWorks(GameTestHelper helper) {
        stoneFloor(helper);
        BlockPos wardrobePos = new BlockPos(1, 1, 2);
        BlockPos dropoffPos = new BlockPos(1, 1, 4);
        BlockPos clayPos = new BlockPos(4, 1, 3);
        helper.setBlock(wardrobePos, Blocks.CHEST);
        helper.setBlock(dropoffPos, Blocks.CHEST);
        helper.setBlock(clayPos, Blocks.CLAY);

        ChestBlockEntity wardrobe = helper.getBlockEntity(wardrobePos);
        wardrobe.setItem(0, new ItemStack(ModItems.GOLEM_SHOVEL.get()));
        wardrobe.setItem(1, new ItemStack(ModItems.GOLEM_AXE.get()));

        WoodGolem golem = helper.spawn(ModEntities.WOOD_GOLEM.get(), new BlockPos(2, 1, 3));
        golem.setPart(PartSlot.HEAD_INDEX, new ItemStack(ModItems.ADVANCED_BRAIN.get()));
        golem.setArea(helper.absolutePos(clayPos), 2);
        golem.setDropoffPos(helper.absolutePos(dropoffPos));

        GolemProgram program = new GolemProgram();
        program.setWardrobePos(helper.absolutePos(wardrobePos));
        program.setUiMode(GolemProgram.UiMode.SIMPLE);
        program.steps().add(new GolemProgram.Step(GolemProgram.StepAction.EQUIP_ARM, GolemProgram.RuneCondition.ALWAYS,
                new ItemStack(ModItems.GOLEM_SHOVEL.get()), 5));
        program.steps().add(new GolemProgram.Step(GolemProgram.StepAction.WORK_AREA, GolemProgram.RuneCondition.ALWAYS,
                ItemStack.EMPTY, 5));
        program.steps().add(new GolemProgram.Step(GolemProgram.StepAction.STORE_ARM, GolemProgram.RuneCondition.ALWAYS,
                ItemStack.EMPTY, 5));
        program.steps().add(new GolemProgram.Step(GolemProgram.StepAction.EQUIP_ARM, GolemProgram.RuneCondition.ALWAYS,
                new ItemStack(ModItems.GOLEM_AXE.get()), 5));
        program.steps().add(new GolemProgram.Step(GolemProgram.StepAction.WAIT, GolemProgram.RuneCondition.ALWAYS,
                ItemStack.EMPTY, 60));
        program.setEnabled(true);
        golem.setProgram(program);

        helper.succeedWhen(() -> {
            helper.assertTrue(helper.getBlockState(clayPos).isAir(), "Golem programado devia ter escavado a Argila");
            helper.assertTrue(golem.getPart(PartSlot.ARMS_INDEX).is(ModItems.GOLEM_AXE.get()),
                    "Golem devia ter trocado a Pá pelo Machado no Armário (atual=" + golem.getPart(PartSlot.ARMS_INDEX) + ")");
            boolean shovelBack = false;
            for (int i = 0; i < wardrobe.getContainerSize(); i++) {
                if (wardrobe.getItem(i).is(ModItems.GOLEM_SHOVEL.get())) {
                    shovelBack = true;
                    break;
                }
            }
            helper.assertTrue(shovelBack, "A Pá devia ter sido devolvida ao Armário de Peças");
            Golemmancy.LOGGER.info("[teste] Programação Avançada (Armário → Pá → Escavar → Devolver → Machado) OK");
        });
    }

    /** Valida Modo Runas (condições), exigência de Cérebro Avançado e Copiar/Colar com GolemConfig. */
    @GameTest(template = EMPTY, timeoutTicks = 40)
    public static void runeConditionsBrainRequirementAndCopyPaste(GameTestHelper helper) {
        stoneFloor(helper);
        BlockPos pickupPos = new BlockPos(1, 1, 2);
        BlockPos wardrobePos = new BlockPos(1, 1, 4);
        helper.setBlock(pickupPos, Blocks.CHEST);
        helper.setBlock(wardrobePos, Blocks.CHEST);
        ((ChestBlockEntity) helper.getBlockEntity(pickupPos)).setItem(0, new ItemStack(Items.WHEAT, 8));
        ((ChestBlockEntity) helper.getBlockEntity(wardrobePos)).setItem(0, new ItemStack(ModItems.PLANTER.get()));

        ClayGolem clay = helper.spawn(ModEntities.CLAY_GOLEM.get(), new BlockPos(3, 1, 3));
        clay.setPickupPos(helper.absolutePos(pickupPos));

        GolemProgram program = new GolemProgram();
        program.setUiMode(GolemProgram.UiMode.RUNES);
        program.setWardrobePos(helper.absolutePos(wardrobePos));
        program.setEnabled(true);
        GolemProgram.Step sPickup = new GolemProgram.Step(GolemProgram.StepAction.TRANSPORT,
                GolemProgram.RuneCondition.IF_PICKUP_HAS_ITEMS, ItemStack.EMPTY, 10);
        GolemProgram.Step sWardrobe = new GolemProgram.Step(GolemProgram.StepAction.EQUIP_ARM,
                GolemProgram.RuneCondition.IF_WARDROBE_HAS_PART, new ItemStack(ModItems.PLANTER.get()), 10);
        GolemProgram.Step sLowWind = new GolemProgram.Step(GolemProgram.StepAction.WAIT,
                GolemProgram.RuneCondition.IF_LOW_WIND, ItemStack.EMPTY, 5);
        program.steps().add(sPickup);
        program.steps().add(sWardrobe);
        program.steps().add(sLowWind);
        clay.setProgram(program);

        // Sem Cérebro Avançado (só Chapéu), programa não ativa.
        helper.assertFalse(clay.hasActiveProgram(), "Sem Cérebro Avançado, hasActiveProgram deve ser falso");

        // Com Cérebro Avançado, ativa e avalia runas corretamente.
        clay.setPart(PartSlot.HEAD_INDEX, new ItemStack(ModItems.ADVANCED_BRAIN.get()));
        helper.assertTrue(clay.hasActiveProgram(), "Com Cérebro Avançado, hasActiveProgram deve ser verdadeiro");
        helper.assertTrue(program.evaluateCondition(clay, sPickup), "IF_PICKUP_HAS_ITEMS devia ser verdadeiro");
        helper.assertTrue(program.evaluateCondition(clay, sWardrobe), "IF_WARDROBE_HAS_PART devia ser verdadeiro");
        helper.assertFalse(program.evaluateCondition(clay, sLowWind), "IF_LOW_WIND devia ser falso com corda cheia");
        clay.setWind(2000);
        helper.assertTrue(program.evaluateCondition(clay, sLowWind), "IF_LOW_WIND devia ser verdadeiro com corda < 40%");

        // Copiar/Colar: outro golem com Cérebro Avançado recebe o programa; Palha (sem N2) pula com aviso parcial.
        WoodGolem wood = helper.spawn(ModEntities.WOOD_GOLEM.get(), new BlockPos(4, 1, 3));
        wood.setPart(PartSlot.HEAD_INDEX, new ItemStack(ModItems.ADVANCED_BRAIN.get()));
        var fullCopy = GolemConfig.apply(GolemConfig.capture(clay), wood);
        helper.assertFalse(fullCopy.partial(), "Cópia para golem com Cérebro Avançado devia ser completa");
        helper.assertTrue(wood.hasActiveProgram() && wood.getProgram().steps().size() == 3,
                "Programa devia ter sido copiado com 3 runas");

        StrawGolem straw = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(5, 1, 3));
        var partialCopy = GolemConfig.apply(GolemConfig.capture(clay), straw);
        helper.assertTrue(partialCopy.partial() && !straw.hasActiveProgram(),
                "Cópia para Palha devia avisar e ignorar o programa");

        Golemmancy.LOGGER.info("[teste] Modo Runas (condições + Cérebro Avançado + Copiar/Colar) OK");
        helper.succeed();
    }

    /** Valida novas ações e condições lógicas: acionar alavanca no Waypoint, trocar distribuição, redstone e saúde/carga. */
    @GameTest(template = EMPTY, timeoutTicks = 180)
    public static void expandedActionsInteractWaypointAndLogicConditions(GameTestHelper helper) {
        stoneFloor(helper);
        BlockPos leverPos = new BlockPos(4, 1, 3);
        helper.setBlock(leverPos, Blocks.LEVER.defaultBlockState()
                .setValue(net.minecraft.world.level.block.LeverBlock.FACE,
                        net.minecraft.world.level.block.state.properties.AttachFace.FLOOR)
                .setValue(net.minecraft.world.level.block.LeverBlock.POWERED, false));

        WoodGolem golem = helper.spawn(ModEntities.WOOD_GOLEM.get(), new BlockPos(2, 1, 3));
        golem.setPart(PartSlot.HEAD_INDEX, new ItemStack(ModItems.ADVANCED_BRAIN.get()));
        golem.addWaypoint(helper.absolutePos(leverPos));

        // Valida novas condições lógicas diretamente.
        GolemProgram check = new GolemProgram();
        check.setUiMode(GolemProgram.UiMode.RUNES);
        var sEmpty = new GolemProgram.Step(GolemProgram.StepAction.WAIT, GolemProgram.RuneCondition.IF_INVENTORY_EMPTY, ItemStack.EMPTY, 5);
        var sCarry = new GolemProgram.Step(GolemProgram.StepAction.WAIT, GolemProgram.RuneCondition.IF_CARRYING_ITEMS, ItemStack.EMPTY, 5);
        var sHighWind = new GolemProgram.Step(GolemProgram.StepAction.WAIT, GolemProgram.RuneCondition.IF_HIGH_WIND, ItemStack.EMPTY, 5);
        var sLowHp = new GolemProgram.Step(GolemProgram.StepAction.WAIT, GolemProgram.RuneCondition.IF_LOW_HEALTH, ItemStack.EMPTY, 5);
        var sRedstone = new GolemProgram.Step(GolemProgram.StepAction.WAIT, GolemProgram.RuneCondition.IF_REDSTONE_AT_WAYPOINT, ItemStack.EMPTY, 5, 0);

        helper.assertTrue(check.evaluateCondition(golem, sEmpty), "IF_INVENTORY_EMPTY devia ser verdadeiro");
        helper.assertFalse(check.evaluateCondition(golem, sCarry), "IF_CARRYING_ITEMS devia ser falso");
        helper.assertTrue(check.evaluateCondition(golem, sHighWind), "IF_HIGH_WIND devia ser verdadeiro");
        helper.assertFalse(check.evaluateCondition(golem, sLowHp), "IF_LOW_HEALTH devia ser falso");
        helper.assertFalse(check.evaluateCondition(golem, sRedstone), "IF_REDSTONE_AT_WAYPOINT devia ser falso com alavanca desligada");

        // Monta programa: 1) trocar distribuição para PRIORITY; 2) ir ao Waypoint #1 e puxar a alavanca; 3) esperar.
        GolemProgram program = new GolemProgram();
        program.setUiMode(GolemProgram.UiMode.RUNES);
        program.setEnabled(true);
        program.steps().add(new GolemProgram.Step(GolemProgram.StepAction.SELECT_DISTRIBUTION,
                GolemProgram.RuneCondition.ALWAYS, ItemStack.EMPTY, 5,
                com.golemmancy.logistics.DistributionMode.PRIORITY.ordinal()));
        program.steps().add(new GolemProgram.Step(GolemProgram.StepAction.INTERACT_WAYPOINT,
                GolemProgram.RuneCondition.ALWAYS, ItemStack.EMPTY, 5, 0));
        program.steps().add(new GolemProgram.Step(GolemProgram.StepAction.WAIT,
                GolemProgram.RuneCondition.ALWAYS, ItemStack.EMPTY, 30));

        // Round-trip NBT preservando targetIndex
        GolemProgram reloaded = GolemProgram.load(program.save(helper.getLevel().registryAccess()),
                helper.getLevel().registryAccess());
        helper.assertTrue(reloaded.steps().get(0).targetIndex() == com.golemmancy.logistics.DistributionMode.PRIORITY.ordinal(),
                "targetIndex não preservado no NBT");
        golem.setProgram(reloaded);

        helper.succeedWhen(() -> {
            helper.assertTrue(golem.getDistributionMode() == com.golemmancy.logistics.DistributionMode.PRIORITY,
                    "SELECT_DISTRIBUTION devia mudar para PRIORITY");
            boolean powered = helper.getBlockState(leverPos)
                    .getValue(net.minecraft.world.level.block.LeverBlock.POWERED);
            helper.assertTrue(powered, "INTERACT_WAYPOINT devia ter puxado a alavanca no Waypoint #1");
            Golemmancy.LOGGER.info("[teste] Programação Expandida (SELECT_DISTRIBUTION + INTERACT_WAYPOINT + 16 condições) OK");
        });
    }
}
