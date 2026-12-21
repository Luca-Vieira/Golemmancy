package com.golemmancy.gametest;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.ClayGolem;
import com.golemmancy.entity.CopperGolem;
import com.golemmancy.entity.StoneGolem;
import com.golemmancy.entity.StrawGolem;
import com.golemmancy.entity.WoodGolem;
import com.golemmancy.entity.WoolGolem;
import com.golemmancy.entity.part.PartSlot;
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
 * Testes da Etapa 21: Pá de Golem, Balde de Ferro (Lava), Vara de Pesca e 4 peças de Coração
 * (Tanque Interno, Núcleo de Eficiência, Bateria Avançada e Motor a Combustão).
 */
@GameTestHolder(Golemmancy.MODID)
@PrefixGameTestTemplate(false)
public class ExtraPartsGameTests {
    private static final String EMPTY = "empty_7x4x7";

    private static void stoneFloor(GameTestHelper helper) {
        for (int x = 0; x < 7; x++) {
            for (int z = 0; z < 7; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                for (int y = 1; y <= 3; y++) helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
            }
        }
    }

    /** Pá de Golem escava Argila na Área e entrega Bolas de Argila no baú de destino. */
    @GameTest(template = EMPTY, timeoutTicks = 220)
    public static void shovelDigsClayAndDelivers(GameTestHelper helper) {
        stoneFloor(helper);
        BlockPos clayPos = new BlockPos(4, 1, 3);
        BlockPos dropoff = new BlockPos(1, 1, 3);
        helper.setBlock(clayPos, Blocks.CLAY);
        helper.setBlock(dropoff, Blocks.CHEST);

        WoodGolem golem = helper.spawn(ModEntities.WOOD_GOLEM.get(), new BlockPos(3, 1, 3));
        golem.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.GOLEM_SHOVEL.get()));
        golem.setArea(helper.absolutePos(clayPos), 2);
        golem.setDropoffPos(helper.absolutePos(dropoff));

        helper.succeedWhen(() -> {
            helper.assertTrue(helper.getBlockState(clayPos).isAir(), "Argila ainda não foi escavada");
            ChestBlockEntity chest = helper.getBlockEntity(dropoff);
            int balls = 0;
            for (int i = 0; i < chest.getContainerSize(); i++) {
                ItemStack s = chest.getItem(i);
                if (s.is(Items.CLAY_BALL)) balls += s.getCount();
            }
            helper.assertTrue(balls >= 4, "Pá devia entregar 4 Bolas de Argila (atual=" + balls + ")");
            Golemmancy.LOGGER.info("[teste] Pá de Golem escavou Argila e entregou {} Bolas de Argila OK", balls);
        });
    }

    /** Balde de Ferro busca balde vazio, coleta fonte de Lava e entrega Balde de Lava no baú. */
    @GameTest(template = EMPTY, timeoutTicks = 240)
    public static void ironBucketCollectsLavaAndDelivers(GameTestHelper helper) {
        stoneFloor(helper);
        // Cerca a lava no piso (y=0) para nunca escorrer.
        BlockPos lavaPos = new BlockPos(5, 0, 3);
        helper.setBlock(lavaPos, Blocks.LAVA);
        BlockPos pickup = new BlockPos(1, 1, 2);
        BlockPos dropoff = new BlockPos(1, 1, 4);
        helper.setBlock(pickup, Blocks.CHEST);
        helper.setBlock(dropoff, Blocks.CHEST);
        ((ChestBlockEntity) helper.getBlockEntity(pickup)).setItem(0, new ItemStack(Items.BUCKET, 2));

        StoneGolem golem = helper.spawn(ModEntities.STONE_GOLEM.get(), new BlockPos(3, 1, 3));
        golem.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.IRON_BUCKET_PART.get()));
        golem.setPickupPos(helper.absolutePos(pickup));
        golem.setDropoffPos(helper.absolutePos(dropoff));
        golem.setArea(helper.absolutePos(new BlockPos(5, 1, 3)), 2);

        helper.succeedWhen(() -> {
            ChestBlockEntity chest = helper.getBlockEntity(dropoff);
            int lavaBuckets = 0;
            for (int i = 0; i < chest.getContainerSize(); i++) {
                ItemStack s = chest.getItem(i);
                if (s.is(Items.LAVA_BUCKET)) lavaBuckets += s.getCount();
            }
            helper.assertTrue(lavaBuckets >= 1, "Balde de Ferro devia entregar 1 Balde de Lava");
            helper.assertTrue(helper.getBlockState(lavaPos).isAir(), "Fonte de Lava devia ser consumida");
            Golemmancy.LOGGER.info("[teste] Balde de Ferro coletou e entregou {} Balde(s) de Lava OK", lavaBuckets);
        });
    }

    /** Vara de Pesca pesca itens da água na Área marcada. */
    @GameTest(template = EMPTY, timeoutTicks = 240)
    public static void fishingRodCatchesFromWater(GameTestHelper helper) {
        stoneFloor(helper);
        // Poça de água cercada no chão (y=0) para não espalhar.
        BlockPos waterPos = new BlockPos(4, 0, 3);
        helper.setBlock(waterPos, Blocks.WATER);
        BlockPos dropoff = new BlockPos(1, 1, 3);
        helper.setBlock(dropoff, Blocks.CHEST);

        StrawGolem golem = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(3, 1, 3));
        golem.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.FISHING_ROD_PART.get()));
        golem.setArea(helper.absolutePos(new BlockPos(4, 1, 3)), 2);
        golem.setDropoffPos(helper.absolutePos(dropoff));

        helper.succeedWhen(() -> {
            int carried = golem.getLoadCount();
            ChestBlockEntity chest = helper.getBlockEntity(dropoff);
            int inChest = 0;
            for (int i = 0; i < chest.getContainerSize(); i++) {
                inChest += chest.getItem(i).getCount();
            }
            helper.assertTrue(carried + inChest >= 1,
                    "Vara de Pesca devia pescar pelo menos 1 item (carga=" + carried + ", bau=" + inChest + ")");
            Golemmancy.LOGGER.info("[teste] Vara de Pesca pescou {} item(ns) na água OK", carried + inChest);
        });
    }

    /** Valida as 4 novas peças de Coração: Tanque Interno, Eficiência, Bateria Avançada e Motor a Combustão. */
    @GameTest(template = EMPTY, timeoutTicks = 120)
    public static void heartCoresApplyBonusesAndCombustionRecharges(GameTestHelper helper) {
        stoneFloor(helper);

        // 1. Tanque Interno (+4.000 mB em Cobre -> 12.000 mB)
        CopperGolem copper = helper.spawn(ModEntities.COPPER_GOLEM.get(), new BlockPos(2, 1, 2));
        helper.assertTrue(copper.getFluidCapacity() == 8000, "Cobre base devia ter 8000 mB");
        copper.setPart(PartSlot.FIRST_CORE_INDEX, new ItemStack(ModItems.INTERNAL_TANK.get()));
        helper.assertTrue(copper.hasInternalTank() && copper.getFluidCapacity() == 12000,
                "Tanque Interno devia elevar Cobre para 12000 mB (atual=" + copper.getFluidCapacity() + ")");

        // 2. Núcleo de Eficiência (-40% gasto de corda e +20% velocidade em estruturas)
        ClayGolem clay = helper.spawn(ModEntities.CLAY_GOLEM.get(), new BlockPos(3, 1, 2));
        clay.setPart(PartSlot.FIRST_CORE_INDEX, new ItemStack(ModItems.EFFICIENCY_CORE.get()));
        helper.assertTrue(Math.abs(clay.getStationSpeedMultiplier() - 1.50F) < 0.01F,
                "Argila + Eficiência devia ter 1,50× velocidade (atual=" + clay.getStationSpeedMultiplier() + ")");
        int windBefore = clay.getWind();
        clay.drainWind(100);
        int drained = windBefore - clay.getWind();
        helper.assertTrue(drained == 60, "Núcleo de Eficiência devia reduzir gasto de 100 para 60 (gastou=" + drained + ")");

        // 3. Bateria Avançada (+18.000 corda máx. e +24.000 RF no Golem de Lã)
        WoolGolem wool = helper.spawn(ModEntities.WOOL_GOLEM.get(), new BlockPos(4, 2, 2));
        wool.setPart(PartSlot.FIRST_CORE_INDEX, new ItemStack(ModItems.ADVANCED_BATTERY.get()));
        helper.assertTrue(wool.getMaxWind() == 30000, "Bateria Avançada devia dar 30000 corda (atual=" + wool.getMaxWind() + ")");
        helper.assertTrue(wool.getEnergyCapacity() == 28000,
                "Golem de Lã + Bateria Avançada devia levar 28000 RF (atual=" + wool.getEnergyCapacity() + ")");

        // 4. Motor a Combustão (queima Carvão da carga quando corda < 50% e restaura +4.800 corda)
        StrawGolem engineGolem = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(5, 1, 2));
        engineGolem.setPart(PartSlot.FIRST_CORE_INDEX, new ItemStack(ModItems.COMBUSTION_ENGINE.get()));
        engineGolem.setWind(2000);
        engineGolem.addToLoad(new ItemStack(Items.COAL, 1));

        helper.succeedWhen(() -> {
            helper.assertTrue(engineGolem.getWind() >= 6000 && engineGolem.getLoadCount() == 0,
                    "Motor a Combustão devia queimar Carvão e subir corda (corda=" + engineGolem.getWind()
                            + ", carga=" + engineGolem.getLoadCount() + ")");
            Golemmancy.LOGGER.info("[teste] 4 Corações (Tanque 12k, Eficiência -40%/+20%, Bateria 28k RF, Motor a Combustão) OK");
        });
    }
}
