package com.golemmancy.gametest;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.StrawGolem;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.logistics.PointFilter;
import com.golemmancy.registry.ModEntities;
import com.golemmancy.registry.ModFluids;
import com.golemmancy.registry.ModItems;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Testes da Etapa 17: Colocador de Blocos, Quebrador de Blocos, Regador, Martelo e Peneira.
 */
@GameTestHolder(Golemmancy.MODID)
@PrefixGameTestTemplate(false)
public class WorldBlockWorkGameTests {
    private static final String ARENA = "empty_7x4x7";

    private static void floor(GameTestHelper helper) {
        for (int x = 0; x < 7; x++) {
            for (int z = 0; z < 7; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                for (int y = 1; y < 4; y++) helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
            }
        }
    }

    /** Colocador busca Pedregulho do baú e posiciona na área marcada. */
    @GameTest(template = ARENA, timeoutTicks = 200)
    public static void blockPlacerPlacesFromChest(GameTestHelper helper) {
        floor(helper);
        BlockPos pickup = new BlockPos(1, 1, 3);
        helper.setBlock(pickup, Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(pickup);
        chest.setItem(0, new ItemStack(Items.COBBLESTONE, 4));

        BlockPos target = new BlockPos(5, 1, 3);
        StrawGolem placer = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(3, 1, 3));
        placer.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.BLOCK_PLACER.get()));
        placer.setPickupPos(helper.absolutePos(pickup));
        placer.setArea(helper.absolutePos(target), 1);

        helper.succeedWhen(() -> {
            int placed = 0;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (helper.getBlockState(target.offset(dx, 0, dz)).is(Blocks.COBBLESTONE)) placed++;
                }
            }
            helper.assertTrue(placed >= 1, "Colocador devia ter colocado pelo menos 1 Pedregulho");
            Golemmancy.LOGGER.info("[teste] Colocador de Blocos posicionou {} Pedregulho(s) OK", placed);
        });
    }

    /** Quebrador quebra bloco alvo na área e entrega no baú de destino. */
    @GameTest(template = ARENA, timeoutTicks = 200)
    public static void blockBreakerBreaksAndDelivers(GameTestHelper helper) {
        floor(helper);
        BlockPos dropoff = new BlockPos(1, 1, 3);
        helper.setBlock(dropoff, Blocks.CHEST);

        BlockPos target = new BlockPos(5, 1, 3);
        helper.setBlock(target, Blocks.COBBLESTONE);

        StrawGolem breaker = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(3, 1, 3));
        breaker.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.BLOCK_BREAKER.get()));
        breaker.setDropoffPos(helper.absolutePos(dropoff));
        breaker.setArea(helper.absolutePos(target), 1);

        helper.succeedWhen(() -> {
            helper.assertBlockNotPresent(Blocks.COBBLESTONE, target);
            ChestBlockEntity chest = helper.getBlockEntity(dropoff);
            int cobble = 0;
            for (int i = 0; i < chest.getContainerSize(); i++) {
                ItemStack s = chest.getItem(i);
                if (s.is(Items.COBBLESTONE)) cobble += s.getCount();
            }
            helper.assertTrue(cobble >= 1, "Quebrador devia ter entregue Pedregulho no baú, achou " + cobble);
            Golemmancy.LOGGER.info("[teste] Quebrador de Blocos quebrou e entregou {} Pedregulho OK", cobble);
        });
    }

    /** Martelo tritura Pedregulho → Cascalho → Areia e respeita filtro de parada em Areia. */
    @GameTest(template = ARENA, timeoutTicks = 220)
    public static void hammerCrushesChainAndStopsAtFilter(GameTestHelper helper) {
        floor(helper);
        BlockPos target = new BlockPos(4, 1, 3);
        helper.setBlock(target, Blocks.COBBLESTONE);

        StrawGolem hammer = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(2, 1, 3));
        hammer.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.GOLEM_HAMMER.get()));
        hammer.setArea(helper.absolutePos(target), 1);
        PointFilter stopAtSand = new PointFilter();
        stopAtSand.setItem(0, new ItemStack(Items.SAND));
        hammer.setFilter(true, stopAtSand);

        helper.succeedWhen(() -> {
            helper.assertBlockPresent(Blocks.SAND, target);
            Golemmancy.LOGGER.info("[teste] Martelo triturou Pedregulho → Cascalho → Areia e parou no filtro OK");
        });
    }

    /** Peneira consome Cascalho na área e entrega os recursos sorteados no baú de entrega. */
    @GameTest(template = ARENA, timeoutTicks = 220)
    public static void sieveExtractsResourcesFromGravel(GameTestHelper helper) {
        floor(helper);
        BlockPos dropoff = new BlockPos(1, 1, 3);
        helper.setBlock(dropoff, Blocks.CHEST);

        BlockPos target = new BlockPos(5, 1, 3);
        helper.setBlock(target, Blocks.GRAVEL);

        StrawGolem sieve = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(3, 1, 3));
        sieve.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.GOLEM_SIEVE.get()));
        sieve.setDropoffPos(helper.absolutePos(dropoff));
        sieve.setArea(helper.absolutePos(target), 1);

        helper.succeedWhen(() -> {
            helper.assertBlockNotPresent(Blocks.GRAVEL, target);
            ChestBlockEntity chest = helper.getBlockEntity(dropoff);
            int total = 0;
            for (int i = 0; i < chest.getContainerSize(); i++) {
                total += chest.getItem(i).getCount();
            }
            helper.assertTrue(total >= 1, "Peneira devia ter entregue recursos no baú, achou " + total);
            Golemmancy.LOGGER.info("[teste] Peneira consumiu Cascalho e entregou {} item(ns) no baú OK", total);
        });
    }

    /** Regador com Suco acelera plantação 3×3 e consome 50 mB de Suco. */
    @GameTest(template = ARENA, timeoutTicks = 180)
    public static void wateringCanAcceleratesCropsWithJuice(GameTestHelper helper) {
        floor(helper);
        // Bloco de água cercado para hidratar a terra arada.
        helper.setBlock(new BlockPos(3, 0, 3), Blocks.WATER);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) continue;
                helper.setBlock(new BlockPos(3 + dx, 0, 3 + dz), Blocks.FARMLAND);
                helper.setBlock(new BlockPos(3 + dx, 1, 3 + dz), Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 0));
            }
        }

        StrawGolem waterer = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(1, 1, 3));
        waterer.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.WATERING_CAN.get()));
        waterer.setCarriedFluid(new FluidStack(ModFluids.JUICE.get(), 500));
        waterer.setArea(helper.absolutePos(new BlockPos(3, 1, 3)), 2);

        helper.succeedWhen(() -> {
            int grown = 0;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if (dx == 0 && dz == 0) continue;
                    var st = helper.getBlockState(new BlockPos(3 + dx, 1, 3 + dz));
                    if (st.is(Blocks.WHEAT) && st.getValue(CropBlock.AGE) > 0) grown++;
                }
            }
            helper.assertTrue(grown >= 2 && waterer.getCarriedFluid().getAmount() <= 450,
                    "Regador com Suco devia crescer múltiplas plantas e gastar 50 mB (grown=" + grown
                            + ", juice=" + waterer.getCarriedFluid().getAmount() + ")");
            Golemmancy.LOGGER.info("[teste] Regador com Suco acelerou {} plantas 3×3 e consumiu Suco OK", grown);
        });
    }
}
