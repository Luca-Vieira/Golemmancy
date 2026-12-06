package com.golemmancy.gametest;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.StrawGolem;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.registry.ModEntities;
import com.golemmancy.registry.ModItems;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Plantação: o golem de palha com o Plantador numa área marcada. */
@GameTestHolder(Golemmancy.MODID)
@PrefixGameTestTemplate(false)
public class FarmGameTests {
    private static final String EMPTY = "empty_7x4x7";

    /** Chão de pedra e um quadrado 3×3 (de 1,1 a 3,3) com água no meio e {@code ground} em volta. */
    private static void buildPlot(GameTestHelper helper, BlockState ground) {
        for (int x = 0; x < 7; x++) {
            for (int z = 0; z < 7; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                if (x >= 1 && x <= 3 && z >= 1 && z <= 3) helper.setBlock(new BlockPos(x, 1, z), ground);
            }
        }
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.WATER);
    }

    private static StrawGolem farmer(GameTestHelper helper, BlockPos spawn) {
        StrawGolem golem = helper.spawn(ModEntities.STRAW_GOLEM.get(), spawn);
        golem.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.PLANTER.get()));
        golem.setArea(helper.absolutePos(new BlockPos(1, 1, 1)), helper.absolutePos(new BlockPos(3, 1, 3)));
        return golem;
    }

    /** 8 trigos maduros: o golem colhe, replanta com a própria semente e leva o trigo ao baú. */
    @GameTest(template = EMPTY, timeoutTicks = 1200)
    public static void planterHarvestsAndReplants(GameTestHelper helper) {
        buildPlot(helper, Blocks.FARMLAND.defaultBlockState());
        CropBlock wheat = (CropBlock) Blocks.WHEAT;
        for (int x = 1; x <= 3; x++) {
            for (int z = 1; z <= 3; z++) {
                if (x != 2 || z != 2) helper.setBlock(new BlockPos(x, 2, z), wheat.getStateForAge(wheat.getMaxAge()));
            }
        }
        BlockPos dropoff = new BlockPos(5, 1, 5);
        helper.setBlock(dropoff, Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(dropoff);
        StrawGolem golem = farmer(helper, new BlockPos(5, 1, 2));
        golem.setDropoffPos(helper.absolutePos(dropoff));

        helper.succeedWhen(() -> {
            for (int x = 1; x <= 3; x++) {
                for (int z = 1; z <= 3; z++) {
                    if (x == 2 && z == 2) continue;
                    BlockState state = helper.getBlockState(new BlockPos(x, 2, z));
                    helper.assertTrue(state.is(Blocks.WHEAT) && !wheat.isMaxAge(state), "trigo não replantado em " + x + "," + z);
                    helper.assertBlockPresent(Blocks.FARMLAND, new BlockPos(x, 1, z));
                }
            }
            helper.assertTrue(chest.countItem(Items.WHEAT) == 8, "o baú tem " + chest.countItem(Items.WHEAT) + " trigos, esperado 8");
            helper.assertTrue(!golem.isCarrying(), "o golem ainda carrega " + golem.getLoad());
            Golemmancy.LOGGER.info("[teste] colheita concluída no tick {}", helper.getTick());
        });
    }

    /** Terra sem nada: o golem busca cenouras no baú de coleta, ara e planta. */
    @GameTest(template = EMPTY, timeoutTicks = 1200)
    public static void planterTillsAndPlantsFromPickup(GameTestHelper helper) {
        buildPlot(helper, Blocks.DIRT.defaultBlockState());
        BlockPos pickup = new BlockPos(5, 1, 1);
        helper.setBlock(pickup, Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(pickup);
        chest.setItem(0, new ItemStack(Items.COBBLESTONE, 5)); // não é semente: fica no baú
        chest.setItem(1, new ItemStack(Items.CARROT, 16));
        StrawGolem golem = farmer(helper, new BlockPos(5, 1, 3));
        golem.setPickupPos(helper.absolutePos(pickup));

        helper.succeedWhen(() -> {
            for (int x = 1; x <= 3; x++) {
                for (int z = 1; z <= 3; z++) {
                    if (x == 2 && z == 2) continue;
                    helper.assertBlockPresent(Blocks.CARROTS, new BlockPos(x, 2, z));
                    helper.assertBlockPresent(Blocks.FARMLAND, new BlockPos(x, 1, z));
                }
            }
            helper.assertTrue(chest.countItem(Items.CARROT) == 8, "o baú tem " + chest.countItem(Items.CARROT) + " cenouras, esperado 8");
            helper.assertTrue(chest.countItem(Items.COBBLESTONE) == 5, "o golem pegou pedregulho");
        });
    }

    /** Cana: corta o que cresceu e deixa a base. */
    @GameTest(template = EMPTY, timeoutTicks = 800)
    public static void planterCutsSugarCaneKeepingBase(GameTestHelper helper) {
        for (int x = 0; x < 7; x++) {
            for (int z = 0; z < 7; z++) helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        }
        // A água fica num cercadinho de pedra (solta, ela se espalharia pelo chão).
        helper.setBlock(new BlockPos(1, 1, 3), Blocks.STONE);
        helper.setBlock(new BlockPos(3, 1, 3), Blocks.STONE);
        helper.setBlock(new BlockPos(2, 1, 4), Blocks.STONE);
        helper.setBlock(new BlockPos(2, 1, 3), Blocks.WATER);
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.SAND);
        helper.setBlock(new BlockPos(2, 2, 2), Blocks.SUGAR_CANE);
        helper.setBlock(new BlockPos(2, 3, 2), Blocks.SUGAR_CANE);
        BlockPos dropoff = new BlockPos(5, 1, 5);
        helper.setBlock(dropoff, Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(dropoff);
        StrawGolem golem = farmer(helper, new BlockPos(5, 1, 2));
        golem.setDropoffPos(helper.absolutePos(dropoff));

        helper.succeedWhen(() -> {
            helper.assertBlockPresent(Blocks.SUGAR_CANE, new BlockPos(2, 2, 2));
            helper.assertBlockNotPresent(Blocks.SUGAR_CANE, new BlockPos(2, 3, 2));
            helper.assertTrue(chest.countItem(Items.SUGAR_CANE) == 1, "o baú tem " + chest.countItem(Items.SUGAR_CANE) + " canas, esperado 1");
        });
    }

    /** Sem o Plantador o golem não mexe na área (e o chapéu de palha limita a área a 9 × 9). */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void areaNeedsPlanter(GameTestHelper helper) {
        buildPlot(helper, Blocks.FARMLAND.defaultBlockState());
        CropBlock wheat = (CropBlock) Blocks.WHEAT;
        helper.setBlock(new BlockPos(1, 2, 1), wheat.getStateForAge(wheat.getMaxAge()));
        StrawGolem golem = farmer(helper, new BlockPos(5, 1, 2));
        golem.setPart(PartSlot.ARMS_INDEX, ItemStack.EMPTY);
        helper.assertTrue(golem.getMaxAreaSize() == 9, "o chapéu de palha deveria aguentar 9 × 9");
        helper.runAtTickTime(150, () -> {
            helper.assertTrue(wheat.isMaxAge(helper.getBlockState(new BlockPos(1, 2, 1))), "colheu sem o Plantador");
            helper.succeed();
        });
    }
}
