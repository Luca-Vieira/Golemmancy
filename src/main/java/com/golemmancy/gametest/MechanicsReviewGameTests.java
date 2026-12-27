package com.golemmancy.gametest;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.IronGolem;
import com.golemmancy.entity.StrawGolem;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.registry.ModEntities;
import com.golemmancy.registry.ModItems;
import com.golemmancy.research.ResearchSavedData;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Testes da revisão de mecânicas: regras "cheio = parar e esperar", carga salva sem travar,
 * blocos que o golem não deve quebrar ou colocar e bônus de pesquisa por mundo.
 */
@GameTestHolder(Golemmancy.MODID)
@PrefixGameTestTemplate(false)
public class MechanicsReviewGameTests {
    private static final String ARENA = "empty_7x4x7";
    private static final String TALL = "empty_11x12x11";

    private static void floor(GameTestHelper helper, int size, int height) {
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                for (int y = 1; y < height; y++) helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
            }
        }
    }

    private static int countGroundItems(GameTestHelper helper, int size, int height) {
        AABB box = new AABB(helper.absolutePos(BlockPos.ZERO)).expandTowards(size, height, size).inflate(2);
        int count = 0;
        for (ItemEntity item : helper.getLevel().getEntitiesOfClass(ItemEntity.class, box)) count += item.getItem().getCount();
        return count;
    }

    /**
     * A carga guarda pilhas normais: 120 Pedregulhos viram pilhas de até 64 e baldes de leite não se juntam.
     * Antes, tudo ia para uma pilha só, e uma pilha de mais de 99 travava o jogo ao salvar o golem.
     */
    @GameTest(template = ARENA, timeoutTicks = 40)
    public static void loadKeepsNormalStacksAndSaves(GameTestHelper helper) {
        floor(helper, 7, 4);
        IronGolem golem = helper.spawn(ModEntities.IRON_GOLEM.get(), new BlockPos(3, 1, 3));
        golem.stowInLoad(new ItemStack(Items.COBBLESTONE, 120));
        golem.stowInLoad(new ItemStack(Items.MILK_BUCKET));
        golem.stowInLoad(new ItemStack(Items.MILK_BUCKET));

        int cobble = 0;
        int buckets = 0;
        for (ItemStack stack : golem.getLoad()) {
            helper.assertTrue(stack.getCount() <= stack.getMaxStackSize(),
                    "pilha maior que o normal na carga: " + stack);
            if (stack.is(Items.COBBLESTONE)) cobble += stack.getCount();
            if (stack.is(Items.MILK_BUCKET)) buckets++;
        }
        helper.assertTrue(cobble == 120, "a carga devia ter 120 Pedregulhos, tem " + cobble);
        helper.assertTrue(buckets == 2, "os 2 baldes de leite deviam ficar separados, achou " + buckets + " pilha(s)");

        // Salvar e carregar de novo (o que o jogo faz ao fechar o mundo e ao embalar com a Varinha).
        CompoundTag tag = golem.saveWithoutId(new CompoundTag());
        IronGolem copy = helper.spawn(ModEntities.IRON_GOLEM.get(), new BlockPos(1, 1, 1));
        copy.load(tag);
        helper.assertTrue(copy.getLoadCount() == 122, "depois de carregar, a carga devia ter 122 itens, tem " + copy.getLoadCount());

        // addToLoad continua respeitando a capacidade.
        StrawGolem straw = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(5, 1, 5));
        ItemStack rest = straw.addToLoad(new ItemStack(Items.COBBLESTONE, 20));
        helper.assertTrue(straw.getLoadCount() == straw.getCarryCapacity() && rest.getCount() == 20 - straw.getCarryCapacity(),
                "addToLoad devia pôr só o que cabe: carga " + straw.getLoadCount() + ", sobra " + rest.getCount());
        Golemmancy.LOGGER.info("[teste] Carga em pilhas normais, salva e carregada OK");
        helper.succeed();
    }

    /**
     * Bambu de 10 blocos num golem de palha (carga 8): ele corta só o que cabe, de cima para baixo,
     * entrega e volta para o resto. Nada cai no chão e a base fica.
     */
    @GameTest(template = TALL, timeoutTicks = 1600)
    public static void tallBambooIsCutInTripsWithoutGroundItems(GameTestHelper helper) {
        floor(helper, 11, 12);
        BlockPos base = new BlockPos(5, 1, 5);
        helper.setBlock(base.below(), Blocks.DIRT);
        for (int y = 0; y <= 10; y++) helper.setBlock(base.above(y), Blocks.BAMBOO);
        BlockPos dropoff = new BlockPos(1, 1, 1);
        helper.setBlock(dropoff, Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(dropoff);

        StrawGolem golem = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(2, 1, 5));
        golem.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.PLANTER.get()));
        golem.setArea(helper.absolutePos(base), 1);
        golem.setDropoffPos(helper.absolutePos(dropoff));

        helper.onEachTick(() -> {
            int ground = countGroundItems(helper, 11, 12);
            if (ground > 0) helper.fail("o golem derrubou " + ground + " item(ns) no chão");
        });
        helper.succeedWhen(() -> {
            helper.assertBlockPresent(Blocks.BAMBOO, base);
            helper.assertBlockNotPresent(Blocks.BAMBOO, base.above());
            int bamboo = chest.countItem(Items.BAMBOO);
            helper.assertTrue(bamboo == 10, "o baú tem " + bamboo + " bambus, esperado 10");
            Golemmancy.LOGGER.info("[teste] Bambu alto cortado em viagens, sem itens no chão OK");
        });
    }

    /** O Quebrador de Blocos não quebra baús da área (o conteúdo iria para o chão), mas quebra o resto. */
    @GameTest(template = ARENA, timeoutTicks = 300)
    public static void breakerLeavesChestsStanding(GameTestHelper helper) {
        floor(helper, 7, 4);
        BlockPos dropoff = new BlockPos(1, 1, 1);
        helper.setBlock(dropoff, Blocks.CHEST);
        ChestBlockEntity out = helper.getBlockEntity(dropoff);

        BlockPos center = new BlockPos(4, 1, 4);
        BlockPos storage = center.east();
        helper.setBlock(storage, Blocks.CHEST);
        ChestBlockEntity stored = helper.getBlockEntity(storage);
        stored.setItem(0, new ItemStack(Items.DIAMOND, 5));
        helper.setBlock(center, Blocks.COBBLESTONE);

        StrawGolem breaker = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(2, 1, 3));
        breaker.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.BLOCK_BREAKER.get()));
        breaker.setDropoffPos(helper.absolutePos(dropoff));
        breaker.setArea(helper.absolutePos(center), 1);

        helper.succeedWhen(() -> {
            helper.assertBlockNotPresent(Blocks.COBBLESTONE, center);
            helper.assertTrue(out.countItem(Items.COBBLESTONE) >= 1, "o Pedregulho devia ter chegado ao baú de entrega");
            helper.assertBlockPresent(Blocks.CHEST, storage);
            ChestBlockEntity still = helper.getBlockEntity(storage);
            helper.assertTrue(still.countItem(Items.DIAMOND) == 5, "o baú da área devia continuar com 5 diamantes");
            helper.assertTrue(countGroundItems(helper, 7, 4) == 0, "não devia haver itens no chão");
            Golemmancy.LOGGER.info("[teste] Quebrador deixa o baú de pé e quebra o resto OK");
        });
    }

    /** O Colocador de Blocos não põe uma muda em cima de pedra (ela quebraria e cairia como item). */
    @GameTest(template = ARENA, timeoutTicks = 260)
    public static void placerSkipsBlocksThatCannotSurvive(GameTestHelper helper) {
        floor(helper, 7, 4);
        BlockPos pickup = new BlockPos(1, 1, 3);
        helper.setBlock(pickup, Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(pickup);
        chest.setItem(0, new ItemStack(Items.OAK_SAPLING, 4));

        BlockPos target = new BlockPos(5, 1, 3);
        StrawGolem placer = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(3, 1, 3));
        placer.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.BLOCK_PLACER.get()));
        placer.setPickupPos(helper.absolutePos(pickup));
        placer.setArea(helper.absolutePos(target), 1);

        helper.runAtTickTime(240, () -> {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    helper.assertBlockNotPresent(Blocks.OAK_SAPLING, target.offset(dx, 0, dz));
                }
            }
            int saplings = chest.countItem(Items.OAK_SAPLING) + placer.getLoad().stream()
                    .filter(s -> s.is(Items.OAK_SAPLING)).mapToInt(ItemStack::getCount).sum();
            helper.assertTrue(saplings == 4, "as 4 mudas deviam estar no baú ou com o golem, achou " + saplings);
            helper.assertTrue(countGroundItems(helper, 7, 4) == 0, "não devia haver itens no chão");
            Golemmancy.LOGGER.info("[teste] Colocador não põe muda em pedra OK");
            helper.succeed();
        });
    }

    /** Os bônus de pesquisa pertencem ao mundo: ao fechar o servidor zeram, ao abrir voltam os do mundo salvo. */
    @GameTest(template = ARENA, timeoutTicks = 20)
    public static void researchBonusesFollowTheWorld(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        ResearchSavedData saved = ResearchSavedData.get(server.overworld());
        var expected = ResearchSavedData.Bonuses.compute(saved.getCompleted());

        ResearchSavedData.onServerStopped();
        helper.assertTrue(ResearchSavedData.getBonuses(helper.getLevel()).equals(ResearchSavedData.Bonuses.NONE),
                "depois de fechar o servidor, os bônus deviam zerar");
        ResearchSavedData.onServerStarted(server);
        helper.assertTrue(ResearchSavedData.getBonuses(helper.getLevel()).equals(expected),
                "ao abrir o servidor, os bônus deviam voltar aos do mundo salvo");
        Golemmancy.LOGGER.info("[teste] Bônus de pesquisa por mundo OK");
        helper.succeed();
    }
}
