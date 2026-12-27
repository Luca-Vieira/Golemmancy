package com.golemmancy.gametest;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.IronGolem;
import com.golemmancy.entity.ClayGolem;
import com.golemmancy.entity.StoneGolem;
import com.golemmancy.entity.StrawGolem;
import com.golemmancy.entity.WoodGolem;
import com.golemmancy.entity.WoolGolem;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.logistics.PointFilter;
import com.golemmancy.registry.ModEntities;
import com.golemmancy.registry.ModItems;
import com.golemmancy.research.ResearchSavedData;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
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
    private static PointFilter only(Item item) {
        PointFilter filter = new PointFilter();
        filter.setItem(0, new ItemStack(item));
        return filter;
    }

    private static int chestTotal(ChestBlockEntity chest) {
        int total = 0;
        for (int i = 0; i < chest.getContainerSize(); i++) total += chest.getItem(i).getCount();
        return total;
    }

    /** D115: a peça de trabalho só encaixa no golem que sabe usá-la. */
    @GameTest(template = ARENA, timeoutTicks = 20)
    public static void workPartsOnlyFitGolemsThatUseThem(GameTestHelper helper) {
        floor(helper, 7, 4);
        WoodGolem wood = helper.spawn(ModEntities.WOOD_GOLEM.get(), new BlockPos(1, 1, 1));
        StoneGolem stone = helper.spawn(ModEntities.STONE_GOLEM.get(), new BlockPos(3, 1, 1));
        ClayGolem clay = helper.spawn(ModEntities.CLAY_GOLEM.get(), new BlockPos(5, 1, 1));
        StrawGolem straw = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(1, 1, 5));
        WoolGolem wool = helper.spawn(ModEntities.WOOL_GOLEM.get(), new BlockPos(5, 2, 5));
        int arms = PartSlot.ARMS_INDEX;
        ItemStack axe = new ItemStack(ModItems.GOLEM_AXE.get());
        ItemStack hands = new ItemStack(ModItems.NIMBLE_HANDS.get());
        ItemStack quill = new ItemStack(ModItems.QUILL_AND_INK.get());

        helper.assertTrue(wood.canEquip(arms, axe), "o golem de madeira devia aceitar o Machado");
        helper.assertFalse(stone.canEquip(arms, axe), "o golem de pedra não corta árvores: não devia aceitar o Machado");
        helper.assertTrue(clay.canEquip(arms, hands), "o golem de argila devia aceitar as Mãos Hábeis");
        helper.assertFalse(wood.canEquip(arms, hands), "o golem de madeira não opera a Montadora: não devia aceitar as Mãos Hábeis");
        helper.assertFalse(straw.canEquip(arms, quill), "o golem de palha não pesquisa: não devia aceitar a Pena e Tinteiro");
        helper.assertTrue(wool.canEquip(arms, quill), "o golem de lã pesquisa Logística: devia aceitar a Pena e Tinteiro");
        helper.assertTrue(wool.canEquip(arms, new ItemStack(ModItems.BASKET.get())), "o golem de lã devia aceitar o Cesto");
        helper.assertFalse(wool.canEquip(arms, new ItemStack(ModItems.GOLEM_SHEARS.get())), "o golem de lã não tosquia: não devia aceitar a Tesoura");
        helper.assertTrue(stone.canEquip(arms, new ItemStack(ModItems.PLANTER.get())), "o Plantador devia servir no golem de pedra");
        Golemmancy.LOGGER.info("[teste] Peças de trabalho só encaixam em quem sabe usar OK");
        helper.succeed();
    }

    /** D116: com o filtro de entrega só aceitando lã azul, a ovelha vermelha não é tosquiada. */
    @GameTest(template = ARENA, timeoutTicks = 260)
    public static void shearerSkipsSheepWhoseWoolIsRefused(GameTestHelper helper) {
        for (int x = 0; x < 7; x++) {
            for (int z = 0; z < 7; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                boolean border = x == 0 || x == 6 || z == 0 || z == 6;
                helper.setBlock(new BlockPos(x, 1, z), border ? Blocks.OAK_FENCE : Blocks.AIR);
            }
        }
        BlockPos dropoff = new BlockPos(1, 1, 3);
        helper.setBlock(dropoff, Blocks.CHEST);
        Sheep blue = helper.spawn(EntityType.SHEEP, new BlockPos(4, 1, 2));
        blue.setColor(DyeColor.BLUE);
        Sheep red = helper.spawn(EntityType.SHEEP, new BlockPos(4, 1, 4));
        red.setColor(DyeColor.RED);

        StrawGolem shearer = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(2, 1, 3));
        shearer.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.GOLEM_SHEARS.get()));
        shearer.setDropoffPos(helper.absolutePos(dropoff));
        shearer.setArea(helper.absolutePos(new BlockPos(3, 1, 3)), 3);
        shearer.setFilter(true, only(Items.BLUE_WOOL));

        helper.runAtTickTime(240, () -> {
            helper.assertTrue(blue.isSheared(), "a ovelha azul devia ter sido tosquiada");
            helper.assertFalse(red.isSheared(), "a ovelha vermelha não devia ser tosquiada (o filtro recusa lã vermelha)");
            ChestBlockEntity chest = helper.getBlockEntity(dropoff);
            helper.assertTrue(chest.countItem(Items.BLUE_WOOL) >= 1, "a lã azul devia estar no baú");
            helper.assertTrue(countGroundItems(helper, 7, 4) == 0, "não devia haver itens no chão");
            Golemmancy.LOGGER.info("[teste] Tesoura pula a ovelha de lã recusada pelo filtro OK");
            helper.succeed();
        });
    }

    /** D116: o filtro só aceita Redstone. A Areia (pode dar Redstone) é peneirada; o Cascalho (nunca dá) fica. */
    @GameTest(template = ARENA, timeoutTicks = 260)
    public static void sieveSkipsBlocksWithRefusedOutputs(GameTestHelper helper) {
        floor(helper, 7, 4);
        BlockPos dropoff = new BlockPos(1, 1, 3);
        helper.setBlock(dropoff, Blocks.CHEST);
        BlockPos gravel = new BlockPos(5, 1, 2);
        BlockPos sand = new BlockPos(5, 1, 4);
        helper.setBlock(gravel, Blocks.GRAVEL);
        helper.setBlock(sand, Blocks.SAND);

        StrawGolem sieve = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(3, 1, 3));
        sieve.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.GOLEM_SIEVE.get()));
        sieve.setDropoffPos(helper.absolutePos(dropoff));
        sieve.setArea(helper.absolutePos(new BlockPos(5, 1, 3)), 1);
        sieve.setFilter(true, only(Items.REDSTONE));

        helper.runAtTickTime(240, () -> {
            helper.assertBlockNotPresent(Blocks.SAND, sand);
            helper.assertBlockPresent(Blocks.GRAVEL, gravel);
            helper.assertTrue(countGroundItems(helper, 7, 4) == 0, "não devia haver itens no chão");
            Golemmancy.LOGGER.info("[teste] Peneira pula o bloco cujo produto o filtro recusa OK");
            helper.succeed();
        });
    }

    /** D116: com o filtro só aceitando Terra, o golem não pesca nada. */
    @GameTest(template = ARENA, timeoutTicks = 260)
    public static void fisherDoesNotFishWhenFilterRefusesCatches(GameTestHelper helper) {
        floor(helper, 7, 4);
        helper.setBlock(new BlockPos(4, 0, 3), Blocks.WATER);
        BlockPos dropoff = new BlockPos(1, 1, 3);
        helper.setBlock(dropoff, Blocks.CHEST);
        StrawGolem golem = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(3, 1, 3));
        golem.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.FISHING_ROD_PART.get()));
        golem.setArea(helper.absolutePos(new BlockPos(4, 1, 3)), 2);
        golem.setDropoffPos(helper.absolutePos(dropoff));
        golem.setFilter(true, only(Items.DIRT));

        helper.runAtTickTime(240, () -> {
            ChestBlockEntity chest = helper.getBlockEntity(dropoff);
            helper.assertTrue(golem.getLoadCount() == 0 && chestTotal(chest) == 0,
                    "o golem não devia pescar (carga " + golem.getLoadCount() + ", baú " + chestTotal(chest) + ")");
            Golemmancy.LOGGER.info("[teste] Vara de Pesca não pesca o que o filtro recusa OK");
            helper.succeed();
        });
    }

    /** D116: com o filtro só aceitando Pena, o Cutelo não abate vacas (vaca nunca dá pena). */
    @GameTest(template = ARENA, timeoutTicks = 320)
    public static void butcherSkipsAnimalsWhoseDropsAreRefused(GameTestHelper helper) {
        for (int x = 0; x < 7; x++) {
            for (int z = 0; z < 7; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                boolean border = x == 0 || x == 6 || z == 0 || z == 6;
                helper.setBlock(new BlockPos(x, 1, z), border ? Blocks.OAK_FENCE : Blocks.AIR);
            }
        }
        BlockPos dropoff = new BlockPos(1, 1, 1);
        helper.setBlock(dropoff, Blocks.CHEST);
        for (int i = 0; i < 6; i++) helper.spawn(EntityType.COW, new BlockPos(3 + (i % 3), 1, 3 + (i / 3)));

        WoodGolem butcher = helper.spawn(ModEntities.WOOD_GOLEM.get(), new BlockPos(2, 1, 3));
        butcher.setPart(PartSlot.HEAD_INDEX, new ItemStack(ModItems.SIMPLE_BRAIN.get()));
        butcher.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.GOLEM_CLEAVER.get()));
        butcher.setDropoffPos(helper.absolutePos(dropoff));
        butcher.setArea(helper.absolutePos(new BlockPos(3, 1, 3)), 3);
        butcher.setFilter(true, only(Items.FEATHER));

        helper.runAtTickTime(300, () -> {
            long alive = helper.getEntities(EntityType.COW).stream().filter(Cow::isAlive).count();
            helper.assertTrue(alive == 6, "nenhuma vaca devia ser abatida, vivas: " + alive);
            Golemmancy.LOGGER.info("[teste] Cutelo não abate animal cujo produto o filtro recusa OK");
            helper.succeed();
        });
    }
}
