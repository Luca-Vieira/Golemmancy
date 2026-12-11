package com.golemmancy.gametest;

import java.util.HashSet;
import java.util.Set;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.StrawGolem;
import com.golemmancy.entity.WoodGolem;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.registry.ModEntities;
import com.golemmancy.registry.ModItems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Lenhador: o golem de madeira com o Machado derrubando árvores; e mudas com o Plantador. */
@GameTestHolder(Golemmancy.MODID)
@PrefixGameTestTemplate(false)
public class LumberGameTests {
    private static final String TALL = "empty_11x12x11";
    private static final String EMPTY = "empty_7x4x7";
    private static final BlockPos BASE = new BlockPos(5, 1, 5);

    /** Grama no chão (y = 0) de 11 × 11. */
    private static void grass(GameTestHelper helper) {
        for (int x = 0; x < 11; x++) {
            for (int z = 0; z < 11; z++) helper.setBlock(new BlockPos(x, 0, z), Blocks.GRASS_BLOCK);
        }
    }

    /** Folha natural (não colocada pelo jogador), com a distância certa até o tronco. */
    private static void leaf(GameTestHelper helper, BlockPos pos, int distance) {
        if (!helper.getBlockState(pos).isAir()) return;
        helper.setBlock(pos, Blocks.OAK_LEAVES.defaultBlockState()
                .setValue(LeavesBlock.PERSISTENT, false)
                .setValue(LeavesBlock.DISTANCE, Math.max(1, Math.min(7, distance))));
    }

    private static WoodGolem lumberjack(GameTestHelper helper, BlockPos spawn, BlockPos dropoff) {
        WoodGolem golem = helper.spawn(ModEntities.WOOD_GOLEM.get(), spawn);
        golem.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.GOLEM_AXE.get()));
        golem.setArea(helper.absolutePos(BASE), 3);
        golem.setDropoffPos(helper.absolutePos(dropoff));
        return golem;
    }

    /** Nada de tronco nem folha sobrando na estrutura. */
    private static void assertTreeGone(GameTestHelper helper) {
        for (int x = 0; x < 11; x++) {
            for (int y = 1; y < 12; y++) {
                for (int z = 0; z < 11; z++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    var state = helper.getBlockState(pos);
                    helper.assertTrue(!state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES), "sobrou " + state + " em " + pos);
                }
            }
        }
    }

    /** Um carvalho comum (5 troncos, copa de folhas): cai inteiro e vai para o baú numa viagem só. */
    @GameTest(template = TALL, timeoutTicks = 1200)
    public static void lumberjackFellsWholeTree(GameTestHelper helper) {
        grass(helper);
        for (int y = 1; y <= 5; y++) helper.setBlock(BASE.atY(y), Blocks.OAK_LOG);
        for (int y = 4; y <= 6; y++) {
            int r = y == 6 ? 1 : 2;
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (r == 2 && Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
                    int distance = Math.abs(dx) + Math.abs(dz) + (y == 6 ? 1 : 0);
                    leaf(helper, BASE.offset(dx, y - 1, dz), distance);
                }
            }
        }
        BlockPos dropoff = new BlockPos(9, 1, 9);
        helper.setBlock(dropoff, Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(dropoff);
        WoodGolem golem = lumberjack(helper, new BlockPos(1, 1, 1), dropoff);
        boolean[] piled = {false};
        helper.onEachTick(() -> piled[0] |= golem.getTreePilePos() != null);

        helper.succeedWhen(() -> {
            assertTreeGone(helper);
            helper.assertTrue(chest.countItem(Items.OAK_LOG) == 5, "o baú tem " + chest.countItem(Items.OAK_LOG) + " troncos, esperado 5");
            helper.assertTrue(golem.getTreeBagCount() == 0 && !golem.isCarrying(), "o golem ainda carrega coisas");
            helper.assertTrue(!piled[0], "uma árvore pequena não devia precisar de mais de uma viagem");
            Golemmancy.LOGGER.info("[teste] árvore derrubada e entregue no tick {}", helper.getTick());
        });
    }

    /** Uma árvore enorme (73 troncos): o que não cabe fica no toco e o golem volta para buscar. */
    @GameTest(template = TALL, timeoutTicks = 2400)
    public static void lumberjackComesBackForTheRest(GameTestHelper helper) {
        grass(helper);
        for (int y = 1; y <= 3; y++) helper.setBlock(BASE.atY(y), Blocks.OAK_LOG);
        for (int x = 2; x <= 8; x++) {
            for (int z = 3; z <= 7; z++) {
                helper.setBlock(new BlockPos(x, 4, z), Blocks.OAK_LOG);
                helper.setBlock(new BlockPos(x, 5, z), Blocks.OAK_LOG);
                leaf(helper, new BlockPos(x, 6, z), 1);
            }
        }
        BlockPos dropoff = new BlockPos(9, 1, 9);
        helper.setBlock(dropoff, Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(dropoff);
        WoodGolem golem = lumberjack(helper, new BlockPos(1, 1, 1), dropoff);
        boolean[] piled = {false};
        helper.onEachTick(() -> piled[0] |= golem.getTreePilePos() != null);

        helper.succeedWhen(() -> {
            assertTreeGone(helper);
            helper.assertTrue(piled[0], "devia ter sobrado parte da árvore no toco");
            helper.assertTrue(golem.getTreePilePos() == null, "ainda há " + golem.getTreePileCount() + " itens no toco");
            helper.assertTrue(chest.countItem(Items.OAK_LOG) == 73, "o baú tem " + chest.countItem(Items.OAK_LOG) + " troncos, esperado 73");
            helper.assertTrue(golem.getTreeBagCount() == 0, "o golem ainda carrega coisas");
            Golemmancy.LOGGER.info("[teste] árvore grande entregue no tick {}", helper.getTick());
        });
    }

    /** Pilar de troncos sem folhas (uma construção): o golem não derruba. */
    @GameTest(template = TALL, timeoutTicks = 200)
    public static void lumberjackLeavesBuildingsAlone(GameTestHelper helper) {
        grass(helper);
        for (int y = 1; y <= 4; y++) helper.setBlock(BASE.atY(y), Blocks.OAK_LOG);
        // Folhas colocadas pelo jogador também não contam.
        helper.setBlock(BASE.atY(5), Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
        BlockPos dropoff = new BlockPos(9, 1, 9);
        helper.setBlock(dropoff, Blocks.CHEST);
        lumberjack(helper, new BlockPos(1, 1, 1), dropoff);
        helper.runAtTickTime(150, () -> {
            for (int y = 1; y <= 4; y++) helper.assertBlockPresent(Blocks.OAK_LOG, BASE.atY(y));
            helper.succeed();
        });
    }

    /** Mudas do baú de coleta: o Plantador planta na grama, sem arar. */
    @GameTest(template = EMPTY, timeoutTicks = 1200)
    public static void planterPlantsSaplingsOnGrass(GameTestHelper helper) {
        for (int x = 0; x < 7; x++) {
            for (int z = 0; z < 7; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                if (x >= 1 && x <= 3 && z >= 1 && z <= 3) helper.setBlock(new BlockPos(x, 1, z), Blocks.GRASS_BLOCK);
            }
        }
        BlockPos pickup = new BlockPos(5, 1, 1);
        helper.setBlock(pickup, Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(pickup);
        chest.setItem(0, new ItemStack(Items.OAK_SAPLING, 16));
        StrawGolem golem = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(5, 1, 3));
        golem.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.PLANTER.get()));
        golem.setArea(helper.absolutePos(new BlockPos(2, 1, 2)), 1);
        golem.setPickupPos(helper.absolutePos(pickup));

        helper.succeedWhen(() -> {
            Set<String> missing = new HashSet<>();
            for (int x = 1; x <= 3; x++) {
                for (int z = 1; z <= 3; z++) {
                    var state = helper.getBlockState(new BlockPos(x, 2, z));
                    // Uma muda pode até virar árvore durante o teste.
                    if (!state.is(Blocks.OAK_SAPLING) && !state.is(Blocks.OAK_LOG)) missing.add(x + "," + z);
                    helper.assertBlockPresent(Blocks.GRASS_BLOCK, new BlockPos(x, 1, z));
                }
            }
            helper.assertTrue(missing.isEmpty(), "sem muda em " + missing);
        });
    }

    /** Chapéu de palha em dois troncos desperta um golem de madeira. */
    @GameTest(template = EMPTY)
    public static void strawHatOnLogsMakesWoodGolem(GameTestHelper helper) {
        for (int x = 0; x < 7; x++) {
            for (int z = 0; z < 7; z++) helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        }
        helper.setBlock(new BlockPos(3, 1, 3), Blocks.OAK_LOG);
        helper.setBlock(new BlockPos(3, 2, 3), Blocks.BIRCH_LOG);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack core = new ItemStack(ModItems.AWAKENING_CORE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, core);
        BlockPos top = helper.absolutePos(new BlockPos(3, 2, 3));
        core.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(top), Direction.UP, top, false)));
        helper.assertEntityPresent(ModEntities.WOOD_GOLEM.get());
        helper.assertTrue(core.isEmpty(), "Coração de Despertar não foi consumido");
        helper.assertBlockPresent(Blocks.AIR, new BlockPos(3, 2, 3));
        helper.assertBlockPresent(Blocks.AIR, new BlockPos(3, 1, 3));
        helper.succeed();
    }
}
