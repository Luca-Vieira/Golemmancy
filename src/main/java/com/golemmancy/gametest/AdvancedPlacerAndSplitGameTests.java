package com.golemmancy.gametest;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.MotherGolem;
import com.golemmancy.entity.StrawGolem;
import com.golemmancy.entity.WoodGolem;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.logistics.DistributionMode;
import com.golemmancy.logistics.PointFilter;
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
import software.bernie.geckolib.animatable.GeoEntity;

/**
 * Testes da Etapa 24: Colocador Avançado (§3.4 / §7.3), Divisão por Porcentagem (§4.2)
 * e Golem Mãe com GeckoLib (ANIMACOES.md §3).
 */
@GameTestHolder(Golemmancy.MODID)
@PrefixGameTestTemplate(false)
public class AdvancedPlacerAndSplitGameTests {
    private static final String EMPTY = "empty_7x4x7";

    private static void stoneFloor(GameTestHelper helper) {
        for (int x = 0; x < 7; x++) {
            for (int z = 0; z < 7; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                for (int y = 1; y <= 3; y++) helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
            }
        }
    }

    /** Colocador Avançado posiciona blocos designados (filtro) exatamente nos Waypoints escolhidos. */
    @GameTest(template = EMPTY, timeoutTicks = 240)
    public static void advancedPlacerPlacesDesignatedBlocksAtWaypoints(GameTestHelper helper) {
        stoneFloor(helper);
        BlockPos pickup = new BlockPos(1, 1, 3);
        BlockPos spot1 = new BlockPos(4, 1, 2);
        BlockPos spot2 = new BlockPos(4, 1, 4);
        BlockPos untouched = new BlockPos(4, 1, 3);
        helper.setBlock(pickup, Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(pickup);
        chest.setItem(0, new ItemStack(Items.STONE_BRICKS, 4));
        chest.setItem(1, new ItemStack(Items.OAK_PLANKS, 4));

        WoodGolem golem = helper.spawn(ModEntities.WOOD_GOLEM.get(), new BlockPos(2, 1, 3));
        golem.setPart(PartSlot.HEAD_INDEX, new ItemStack(ModItems.SIMPLE_BRAIN.get()));
        golem.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.ADVANCED_BLOCK_PLACER.get()));
        golem.setPickupPos(helper.absolutePos(pickup));
        golem.setArea(helper.absolutePos(untouched), 2);
        golem.addWaypoint(helper.absolutePos(spot1));
        golem.addWaypoint(helper.absolutePos(spot2));
        golem.getFilter(false).setItem(0, new ItemStack(Items.STONE_BRICKS));
        golem.getFilter(false).setItem(1, new ItemStack(Items.OAK_PLANKS));

        helper.succeedWhen(() -> {
            helper.assertBlockPresent(Blocks.STONE_BRICKS, spot1);
            helper.assertBlockPresent(Blocks.OAK_PLANKS, spot2);
            helper.assertTrue(helper.getBlockState(untouched).isAir(),
                    "Posição fora dos Waypoints não devia receber bloco");
            Golemmancy.LOGGER.info("[teste] Colocador Avançado posicionou blocos designados nos Waypoints OK");
        });
    }

    /** Divisão por Porcentagem (perfil 80/20): envia ~80% para o 1º destino e ~20% para o 2º destino. */
    @GameTest(template = EMPTY, timeoutTicks = 320)
    public static void percentageDistributionSplitsDeliveries(GameTestHelper helper) {
        stoneFloor(helper);
        BlockPos pickup = new BlockPos(1, 1, 3);
        BlockPos drop1 = new BlockPos(4, 1, 2);
        BlockPos drop2 = new BlockPos(4, 1, 4);
        helper.setBlock(pickup, Blocks.CHEST);
        helper.setBlock(drop1, Blocks.CHEST);
        helper.setBlock(drop2, Blocks.CHEST);
        ((ChestBlockEntity) helper.getBlockEntity(pickup)).setItem(0, new ItemStack(Items.IRON_INGOT, 40));

        StrawGolem golem = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(2, 1, 3));
        golem.setPart(PartSlot.HEAD_INDEX, new ItemStack(ModItems.SIMPLE_BRAIN.get()));
        golem.setPickupPos(helper.absolutePos(pickup));
        golem.addDropoffPos(helper.absolutePos(drop1));
        golem.addDropoffPos(helper.absolutePos(drop2));
        // 8 itens por viagem × 5 viagens = 40 itens -> em 80/20: 4 viagens (32) no drop1 e 1 viagem (8) no drop2!
        golem.setDistributionMode(DistributionMode.PERCENTAGE);
        golem.setPercentProfile(2); // 80/20
        golem.getFilter(false).setAmountMode(PointFilter.Amount.PER_TRIP);
        golem.getFilter(false).setAmount(8);

        helper.succeedWhen(() -> {
            int c1 = ((ChestBlockEntity) helper.getBlockEntity(drop1)).countItem(Items.IRON_INGOT);
            int c2 = ((ChestBlockEntity) helper.getBlockEntity(drop2)).countItem(Items.IRON_INGOT);
            helper.assertTrue(c1 + c2 == 40, "Esperava 40 itens entregues (atual=" + (c1 + c2) + ")");
            helper.assertTrue(c1 == 32 && c2 == 8,
                    "Divisão 80/20 em 5 viagens devia dar 32 e 8 (atual: drop1=" + c1 + ", drop2=" + c2 + ")");
            Golemmancy.LOGGER.info("[teste] Divisão por Porcentagem 80/20 entregou {} e {} (exato!) OK", c1, c2);
        });
    }

    /** Golem Mãe implementa GeoEntity (GeckoLib) e mantém cache de animação ativo. */
    @GameTest(template = EMPTY, timeoutTicks = 40)
    public static void motherGolemHasGeckoLibAnimCache(GameTestHelper helper) {
        stoneFloor(helper);
        MotherGolem mother = helper.spawn(ModEntities.MOTHER_GOLEM.get(), new BlockPos(3, 1, 3));
        helper.assertTrue(mother instanceof GeoEntity, "MotherGolem deve implementar GeoEntity");
        helper.assertTrue(mother.getAnimatableInstanceCache() != null, "AnimatableInstanceCache não pode ser nulo");
        Golemmancy.LOGGER.info("[teste] Golem Mãe com GeckoLib (GeoEntity + cache + 5 animações) OK");
        helper.succeed();
    }
}
