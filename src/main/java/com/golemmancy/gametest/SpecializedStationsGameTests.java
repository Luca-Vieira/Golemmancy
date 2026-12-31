package com.golemmancy.gametest;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.CopperGolem;
import com.golemmancy.entity.IronGolem;
import com.golemmancy.entity.StrawGolem;
import com.golemmancy.entity.WoodGolem;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.registry.ModBlocks;
import com.golemmancy.registry.ModEntities;
import com.golemmancy.registry.ModItems;
import com.golemmancy.structure.StationControllerBlock;
import com.golemmancy.structure.aquatic.AquaticFarmBlockEntity;
import com.golemmancy.structure.electrifier.ElectrifierBlockEntity;
import com.golemmancy.structure.mobtrap.MobTrapBlockEntity;
import com.golemmancy.structure.wood.WoodProcessorBlockEntity;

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
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Testes da Etapa 15: Peças de Pernas (Rodas, Pistões, Boia) e 4 Estações Especializadas
 * (Processador de Madeira, Farm Aquática, Mobtrap e Eletrificador).
 */
@GameTestHolder(Golemmancy.MODID)
@PrefixGameTestTemplate(false)
public class SpecializedStationsGameTests {
    private static final String MEDIUM = "empty_11x12x11";

    private static void resetArena(GameTestHelper helper) {
        for (int x = 0; x < 11; x++) {
            for (int z = 0; z < 11; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                for (int y = 1; y <= 7; y++) helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
            }
        }
    }

    private static Player creative(GameTestHelper helper) {
        Player p = helper.makeMockPlayer(GameType.CREATIVE);
        p.getAbilities().instabuild = true;
        p.getAbilities().mayBuild = true;
        return p;
    }

    /** Rodas (+40% vel.), Pistões (step >= 2,0) e Boia (flutua na água); Palha não tem pernas. */
    @GameTest(template = MEDIUM)
    public static void legPartsChangeGolemMobility(GameTestHelper helper) {
        resetArena(helper);
        StrawGolem straw = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(2, 1, 2));
        helper.assertFalse(straw.canEquip(PartSlot.LEGS_INDEX, new ItemStack(ModItems.WHEEL_LEGS.get())),
                "Palha não tem encaixe de pernas");

        WoodGolem wood = helper.spawn(ModEntities.WOOD_GOLEM.get(), new BlockPos(5, 1, 5));
        double baseSpeed = wood.getAttributeValue(Attributes.MOVEMENT_SPEED);

        wood.setPart(PartSlot.LEGS_INDEX, new ItemStack(ModItems.WHEEL_LEGS.get()));
        wood.hasWheelLegs(); // força recálculo imediato
        double wheelSpeed = wood.getAttributeValue(Attributes.MOVEMENT_SPEED);
        helper.assertTrue(wheelSpeed > baseSpeed * 1.35, "Rodas deviam dar +40% velocidade (base=" + baseSpeed + ", rodas=" + wheelSpeed + ")");

        wood.setPart(PartSlot.LEGS_INDEX, new ItemStack(ModItems.PISTON_LEGS.get()));
        wood.hasPistonLegs();
        double step = wood.getAttributeValue(Attributes.STEP_HEIGHT);
        helper.assertTrue(step >= 2.0, "Pistões deviam subir 2 blocos (step=" + step + ")");

        wood.setPart(PartSlot.LEGS_INDEX, new ItemStack(ModItems.FLOAT_LEGS.get()));
        helper.assertTrue(wood.canStandOnFluid(Fluids.WATER.defaultFluidState()), "Boia devia permitir andar na água");

        Golemmancy.LOGGER.info("[teste] Peças de Pernas (Rodas +40%, Pistões 2 blocos, Boia na água) OK");
        helper.succeed();
    }

    /** Processador de Madeira gera 6 tábuas por tronco (+30% vel. com Golem de Madeira). */
    @GameTest(template = MEDIUM, timeoutTicks = 160)
    public static void woodProcessorYieldsSixPlanksPerLog(GameTestHelper helper) {
        resetArena(helper);
        BlockPos pos = new BlockPos(5, 2, 5);
        helper.setBlock(pos, ModBlocks.WOOD_PROCESSOR.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        WoodProcessorBlockEntity wp = helper.getBlockEntity(pos);
        wp.autoBuild(creative(helper));
        wp.tryForm();
        helper.assertTrue(wp.isFormed(), "Processador de Madeira não montou");

        WoodGolem op = helper.spawn(ModEntities.WOOD_GOLEM.get(), new BlockPos(5, 1, 4));
        op.setPart(com.golemmancy.entity.part.PartSlot.ARMS_INDEX, new net.minecraft.world.item.ItemStack(com.golemmancy.registry.ModItems.GOLEM_AXE.get()));
        wp.replaceOperator(op);
        wp.setMode(WoodProcessorBlockEntity.MODE_PLANKS);
        wp.getItems().setStackInSlot(WoodProcessorBlockEntity.INPUT_SLOT, new ItemStack(Items.OAK_LOG, 2));

        helper.succeedWhen(() -> {
            ItemStack out = wp.getItems().getStackInSlot(WoodProcessorBlockEntity.OUTPUT_MAIN);
            if (!out.is(Items.OAK_PLANKS) || out.getCount() < 12) {
                helper.fail("esperava 12 tábuas de 2 troncos (tem " + out + ")");
            }
            Golemmancy.LOGGER.info("[teste] Processador de Madeira (2 troncos -> 12 tábuas) OK");
        });
    }

    /** Farm Aquática produz drops marinhos continuamente. */
    @GameTest(template = MEDIUM, timeoutTicks = 180)
    public static void aquaticFarmProducesSeaResources(GameTestHelper helper) {
        resetArena(helper);
        BlockPos pos = new BlockPos(5, 2, 5);
        helper.setBlock(pos, ModBlocks.AQUATIC_FARM.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        AquaticFarmBlockEntity farm = helper.getBlockEntity(pos);
        farm.autoBuild(creative(helper));
        farm.tryForm();
        helper.assertTrue(farm.isFormed(), "Farm Aquática não montou");

        CopperGolem op = helper.spawn(ModEntities.COPPER_GOLEM.get(), new BlockPos(5, 1, 4));
        farm.replaceOperator(op);

        helper.succeedWhen(() -> {
            int total = 0;
            for (int i = 0; i < AquaticFarmBlockEntity.OUTPUT_SLOTS; i++) {
                total += farm.getOutputs().getStackInSlot(i).getCount();
            }
            if (total <= 0) helper.fail("Farm Aquática ainda não produziu recursos marinhos");
            Golemmancy.LOGGER.info("[teste] Farm Aquática produziu {} recursos marinhos OK", total);
        });
    }

    /** Mobtrap exige golem lutador e gera drops sem spawnar mobs; Eletrificador gera Lingote Eletrificado. */
    @GameTest(template = MEDIUM, timeoutTicks = 180)
    public static void mobTrapAndElectrifierWork(GameTestHelper helper) {
        resetArena(helper);
        // 1. Mobtrap em (3, 2, 6)
        BlockPos mtPos = new BlockPos(3, 2, 6);
        helper.setBlock(mtPos, ModBlocks.MOB_TRAP.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        MobTrapBlockEntity mt = helper.getBlockEntity(mtPos);
        mt.autoBuild(creative(helper));
        mt.tryForm();
        helper.assertTrue(mt.isFormed(), "Mobtrap não montou");

        StrawGolem unarmed = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(1, 1, 1));
        helper.assertFalse(mt.canOperate(unarmed), "Mobtrap não pode aceitar golem sem arma");
        unarmed.discard();

        IronGolem fighter = helper.spawn(ModEntities.IRON_GOLEM.get(), new BlockPos(3, 1, 5));
        fighter.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.GOLEM_SWORD.get()));
        mt.replaceOperator(fighter);

        // 2. Eletrificador em (8, 2, 3)
        BlockPos elPos = new BlockPos(8, 2, 3);
        helper.setBlock(elPos, ModBlocks.ELECTRIFIER.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        ElectrifierBlockEntity el = helper.getBlockEntity(elPos);
        el.autoBuild(creative(helper));
        el.tryForm();
        helper.assertTrue(el.isFormed(), "Eletrificador não montou");

        CopperGolem copper = helper.spawn(ModEntities.COPPER_GOLEM.get(), new BlockPos(8, 1, 2));
        copper.setPart(com.golemmancy.entity.part.PartSlot.ARMS_INDEX, new net.minecraft.world.item.ItemStack(com.golemmancy.registry.ModItems.WRENCH.get()));
        el.replaceOperator(copper);
        el.addCharge(8000);
        el.getItems().setStackInSlot(ElectrifierBlockEntity.INPUT_SLOT, new ItemStack(Items.IRON_INGOT, 1));

        helper.succeedWhen(() -> {
            int mtLoot = 0;
            for (int i = 0; i < MobTrapBlockEntity.OUTPUT_SLOTS; i++) {
                mtLoot += mt.getOutputs().getStackInSlot(i).getCount();
            }
            ItemStack electrified = el.getItems().getStackInSlot(ElectrifierBlockEntity.OUTPUT_SLOT);
            if (mtLoot <= 0) helper.fail("Mobtrap ainda não gerou drops");
            if (!electrified.is(ModItems.ELECTRIFIED_INGOT.get())) {
                helper.fail("Eletrificador ainda não gerou Lingote Eletrificado (carga=" + el.getStoredCharge() + ")");
            }
            Golemmancy.LOGGER.info("[teste] Mobtrap ({} drops) + Eletrificador (Lingote Eletrificado) OK", mtLoot);
        });
    }
}
