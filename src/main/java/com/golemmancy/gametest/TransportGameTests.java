package com.golemmancy.gametest;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.StrawGolem;
import com.golemmancy.registry.ModEntities;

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
 * Testes automáticos: o jogo monta a cena sozinho e confere se o golem faz o trabalho.
 * Rodar com: .\gradlew.bat runGameTestServer
 */
@GameTestHolder(Golemmancy.MODID)
@PrefixGameTestTemplate(false)
public class TransportGameTests {
    /** Área vazia de 7×4×7 em data/golemmancy/structure (o prefixo "golemmancy:" é posto automaticamente). */
    private static final String EMPTY = "empty_7x4x7";

    /** 12 trigos num baú; o golem de palha leva 8 por viagem, então precisa de 2 viagens. */
    @GameTest(template = EMPTY, timeoutTicks = 600)
    public static void strawGolemMovesItemsBetweenChests(GameTestHelper helper) {
        for (int x = 0; x < 7; x++) {
            for (int z = 0; z < 7; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            }
        }
        BlockPos pickup = new BlockPos(1, 1, 1);
        BlockPos dropoff = new BlockPos(5, 1, 5);
        helper.setBlock(pickup, Blocks.CHEST);
        helper.setBlock(dropoff, Blocks.CHEST);
        ChestBlockEntity source = helper.getBlockEntity(pickup);
        ChestBlockEntity target = helper.getBlockEntity(dropoff);
        source.setItem(0, new ItemStack(Items.WHEAT, 12));

        StrawGolem golem = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(3, 1, 3));
        golem.setPickupPos(helper.absolutePos(pickup));
        golem.setDropoffPos(helper.absolutePos(dropoff));

        helper.succeedWhen(() -> {
            helper.assertTrue(source.isEmpty(), "o baú de coleta ainda tem itens");
            helper.assertTrue(target.countItem(Items.WHEAT) == 12,
                    "o baú de entrega tem " + target.countItem(Items.WHEAT) + " trigos, esperado 12");
            helper.assertTrue(!golem.isCarrying(), "o golem ainda está carregando algo");
            Golemmancy.LOGGER.info("[teste] transporte concluído no tick {}", helper.getTick());
        });
    }
}
