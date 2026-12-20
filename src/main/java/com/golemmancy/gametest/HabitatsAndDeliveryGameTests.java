package com.golemmancy.gametest;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.StrawGolem;
import com.golemmancy.entity.WoolGolem;
import com.golemmancy.entity.ai.ButterflyHabitatGoal;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.registry.ModBlocks;
import com.golemmancy.registry.ModEntities;
import com.golemmancy.registry.ModItems;
import com.golemmancy.storage.ConnectorBlock;
import com.golemmancy.storage.ConnectorBlockEntity;
import com.golemmancy.storage.DeliveryInterfaceBlockEntity;
import com.golemmancy.storage.StorageInterfaceBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Testes da Etapa 19: Habitat de Borboletas (Bloco de Açúcar + flores + Cata-Insetos) e Interface de Entrega.
 */
@GameTestHolder(Golemmancy.MODID)
@PrefixGameTestTemplate(false)
public class HabitatsAndDeliveryGameTests {
    private static final String MEDIUM = "empty_11x12x11";

    private static void grassFloor(GameTestHelper helper) {
        for (int x = 0; x < 11; x++) {
            for (int z = 0; z < 11; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.GRASS_BLOCK);
                for (int y = 1; y <= 6; y++) helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
            }
        }
    }

    /** Habitat de Borboletas: Bloco de Açúcar + 4 dentes-de-leão gera Borboleta Dourada; 2º bloco na chunk viola limite. */
    @GameTest(template = MEDIUM, timeoutTicks = 280)
    public static void butterflyHabitatCatchesByFlowerAndRespectsChunkLimit(GameTestHelper helper) {
        grassFloor(helper);
        BlockPos sugar = new BlockPos(5, 1, 5);
        BlockPos dropoff = new BlockPos(2, 1, 5);
        helper.setBlock(sugar, ModBlocks.SUGAR_BLOCK.get());
        helper.setBlock(dropoff, Blocks.CHEST);

        // 4 flores amarelas -> Borboleta Dourada.
        helper.setBlock(sugar.offset(1, 0, 0), Blocks.DANDELION);
        helper.setBlock(sugar.offset(-1, 0, 0), Blocks.DANDELION);
        helper.setBlock(sugar.offset(0, 0, 1), Blocks.DANDELION);
        helper.setBlock(sugar.offset(0, 0, -1), Blocks.DANDELION);

        // Valida limite de 1 Bloco de Açúcar por chunk (acima garante a mesma coluna/chunk sempre).
        BlockPos absSugar = helper.absolutePos(sugar);
        helper.assertTrue(ButterflyHabitatGoal.countSugarBlocksInChunk(helper.getLevel(), absSugar) == 1,
                "Devia contar exatamente 1 Bloco de Açúcar na chunk");
        helper.setBlock(sugar.above(), ModBlocks.SUGAR_BLOCK.get());
        helper.assertTrue(ButterflyHabitatGoal.countSugarBlocksInChunk(helper.getLevel(), absSugar) > 1,
                "2 Blocos de Açúcar na mesma chunk deviam exceder o limite");
        helper.setBlock(sugar.above(), Blocks.AIR);

        StrawGolem catcher = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(4, 1, 5));
        catcher.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.BUG_NET.get()));
        catcher.setArea(absSugar, 4);
        catcher.setDropoffPos(helper.absolutePos(dropoff));

        helper.succeedWhen(() -> {
            int carried = 0;
            for (ItemStack s : catcher.getLoad()) {
                if (s.is(ModItems.GOLDEN_BUTTERFLY.get())) carried += s.getCount();
            }
            ChestBlockEntity chest = helper.getBlockEntity(dropoff);
            int inChest = 0;
            for (int i = 0; i < chest.getContainerSize(); i++) {
                ItemStack s = chest.getItem(i);
                if (s.is(ModItems.GOLDEN_BUTTERFLY.get())) inChest += s.getCount();
            }
            helper.assertTrue(carried + inChest >= 1,
                    "Cata-Insetos devia capturar Borboleta Dourada (carga=" + carried + ", bau=" + inChest + ")");
            Golemmancy.LOGGER.info("[teste] Habitat de Borboletas capturou {} Borboleta(s) Dourada(s) OK", carried + inChest);
        });
    }

    /** Interface de Entrega liga-se à rede, golems de lã guardam sua Entrada e abastecem seus Pedidos na Saída. */
    @GameTest(template = MEDIUM, timeoutTicks = 300)
    public static void deliveryInterfaceStoresAndRefillsViaWoolGolem(GameTestHelper helper) {
        grassFloor(helper);
        BlockPos ifacePos = new BlockPos(5, 1, 5);
        BlockPos chestPos = new BlockPos(2, 1, 5);
        BlockPos connPos = new BlockPos(3, 1, 5);
        BlockPos delivPos = new BlockPos(8, 1, 5);

        helper.setBlock(ifacePos, ModBlocks.STORAGE_INTERFACE.get());
        StorageInterfaceBlockEntity network = helper.getBlockEntity(ifacePos);
        network.setCruiseY(helper.absolutePos(ifacePos).getY() + 3);

        helper.setBlock(chestPos, Blocks.CHEST);
        ChestBlockEntity storageChest = helper.getBlockEntity(chestPos);
        storageChest.setItem(0, new ItemStack(Items.OAK_PLANKS, 32));

        // Conector em (3,1,5) virado para EAST gruda no baú em WEST (2,1,5).
        helper.setBlock(connPos, ModBlocks.CONNECTOR.get().defaultBlockState().setValue(ConnectorBlock.FACING, Direction.EAST));
        ConnectorBlockEntity conn = helper.getBlockEntity(connPos);
        conn.linkToNearest(null);

        helper.setBlock(delivPos, ModBlocks.DELIVERY_INTERFACE.get());
        DeliveryInterfaceBlockEntity delivery = helper.getBlockEntity(delivPos);
        delivery.linkToNearest(null);
        helper.assertTrue(delivery.getInterface() == network, "Interface de Entrega devia se ligar à Interface principal");

        // Coloca 8 Lingotes de Ferro na Entrada (para ir ao baú) e pede Tábuas de Carvalho na Saída (meta 16).
        delivery.getInput().setStackInSlot(0, new ItemStack(Items.IRON_INGOT, 8));
        delivery.setRequestGhost(0, new ItemStack(Items.OAK_PLANKS));

        WoolGolem wool = helper.spawn(ModEntities.WOOL_GOLEM.get(), new BlockPos(5, 3, 5));
        wool.setNetworkPos(helper.absolutePos(ifacePos));

        helper.succeedWhen(() -> {
            int ironInStorage = 0;
            for (int i = 0; i < storageChest.getContainerSize(); i++) {
                ItemStack s = storageChest.getItem(i);
                if (s.is(Items.IRON_INGOT)) ironInStorage += s.getCount();
            }
            int planksDelivered = 0;
            for (int i = 0; i < delivery.getOutput().getSlots(); i++) {
                ItemStack s = delivery.getOutput().getStackInSlot(i);
                if (s.is(Items.OAK_PLANKS)) planksDelivered += s.getCount();
            }
            helper.assertTrue(ironInStorage == 8 && planksDelivered >= 16,
                    "Esperava 8 Ferros guardados no baú (" + ironInStorage + ") e >=16 Tábuas na Saída da Entrega (" + planksDelivered + ")");
            Golemmancy.LOGGER.info("[teste] Interface de Entrega: {} Ferros guardados e {} Tábuas entregues por Golem de Lã OK",
                    ironInStorage, planksDelivered);
        });
    }
}
