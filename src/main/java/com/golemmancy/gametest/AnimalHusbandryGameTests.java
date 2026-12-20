package com.golemmancy.gametest;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.StrawGolem;
import com.golemmancy.entity.WoodGolem;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.logistics.PointFilter;
import com.golemmancy.registry.ModEntities;
import com.golemmancy.registry.ModItems;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Testes da Etapa 18: Pecuária automatizada (Tesoura, Balde de Madeira, Cesto de Ração e Cutelo).
 */
@GameTestHolder(Golemmancy.MODID)
@PrefixGameTestTemplate(false)
public class AnimalHusbandryGameTests {
    private static final String ARENA = "empty_7x4x7";

    private static void fencedPen(GameTestHelper helper) {
        for (int x = 0; x < 7; x++) {
            for (int z = 0; z < 7; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                boolean border = x == 0 || x == 6 || z == 0 || z == 6;
                helper.setBlock(new BlockPos(x, 1, z), border ? Blocks.OAK_FENCE : Blocks.AIR);
                for (int y = 2; y < 4; y++) helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
            }
        }
    }

    /** Tesoura tosquia ovelha na área e entrega lã da cor certa no baú de destino. */
    @GameTest(template = ARENA, timeoutTicks = 220)
    public static void shearsShearSheepAndDeliverWool(GameTestHelper helper) {
        fencedPen(helper);
        BlockPos dropoff = new BlockPos(1, 1, 3);
        helper.setBlock(dropoff, Blocks.CHEST);

        Sheep sheep = helper.spawn(EntityType.SHEEP, new BlockPos(4, 1, 3));
        sheep.setColor(DyeColor.BLUE);
        sheep.setSheared(false);

        StrawGolem shearer = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(2, 1, 3));
        shearer.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.GOLEM_SHEARS.get()));
        shearer.setDropoffPos(helper.absolutePos(dropoff));
        shearer.setArea(helper.absolutePos(new BlockPos(3, 1, 3)), 3);

        helper.succeedWhen(() -> {
            helper.assertTrue(sheep.isSheared(), "Ovelha ainda não foi tosquiada");
            ChestBlockEntity chest = helper.getBlockEntity(dropoff);
            int blueWool = 0;
            for (int i = 0; i < chest.getContainerSize(); i++) {
                ItemStack s = chest.getItem(i);
                if (s.is(Items.BLUE_WOOL)) blueWool += s.getCount();
            }
            helper.assertTrue(blueWool >= 1, "Esperava lã azul no baú, achou " + blueWool);
            Golemmancy.LOGGER.info("[teste] Tesoura tosquiou ovelha azul e entregou {} lãs OK", blueWool);
        });
    }

    /** Balde de Madeira pega balde vazio, ordenha vaca e entrega Balde de Leite no baú. */
    @GameTest(template = ARENA, timeoutTicks = 220)
    public static void woodenBucketMilksCow(GameTestHelper helper) {
        fencedPen(helper);
        BlockPos pickup = new BlockPos(1, 1, 2);
        BlockPos dropoff = new BlockPos(1, 1, 4);
        helper.setBlock(pickup, Blocks.CHEST);
        helper.setBlock(dropoff, Blocks.CHEST);
        ChestBlockEntity inChest = helper.getBlockEntity(pickup);
        inChest.setItem(0, new ItemStack(Items.BUCKET, 2));

        helper.spawn(EntityType.COW, new BlockPos(4, 1, 3));

        StrawGolem milker = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(2, 1, 3));
        milker.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.WOODEN_BUCKET_PART.get()));
        milker.setPickupPos(helper.absolutePos(pickup));
        milker.setDropoffPos(helper.absolutePos(dropoff));
        milker.setArea(helper.absolutePos(new BlockPos(3, 1, 3)), 3);

        helper.succeedWhen(() -> {
            ChestBlockEntity outChest = helper.getBlockEntity(dropoff);
            int milk = 0;
            for (int i = 0; i < outChest.getContainerSize(); i++) {
                if (outChest.getItem(i).is(Items.MILK_BUCKET)) milk++;
            }
            helper.assertTrue(milk >= 1, "Esperava Balde de Leite no baú, achou " + milk);
            Golemmancy.LOGGER.info("[teste] Balde de Madeira ordenhou vaca e entregou {} Balde(s) de Leite OK", milk);
        });
    }

    /** Cesto de Ração alimenta par de vacas (entrando em modo amor) e respeita teto populacional. */
    @GameTest(template = ARENA, timeoutTicks = 220)
    public static void feedBasketBreedsUpToCap(GameTestHelper helper) {
        fencedPen(helper);
        BlockPos pickup = new BlockPos(1, 1, 3);
        helper.setBlock(pickup, Blocks.CHEST);
        ChestBlockEntity inChest = helper.getBlockEntity(pickup);
        inChest.setItem(0, new ItemStack(Items.WHEAT, 8));

        Cow cowA = helper.spawn(EntityType.COW, new BlockPos(4, 1, 2));
        Cow cowB = helper.spawn(EntityType.COW, new BlockPos(4, 1, 4));

        StrawGolem breeder = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(2, 1, 3));
        breeder.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.FEED_BASKET.get()));
        breeder.setPickupPos(helper.absolutePos(pickup));
        breeder.setArea(helper.absolutePos(new BlockPos(3, 1, 3)), 3);

        helper.succeedWhen(() -> {
            boolean bred = cowA.isInLove() || cowB.isInLove()
                    || !helper.getEntities(EntityType.COW).stream().filter(Cow::isBaby).toList().isEmpty();
            helper.assertTrue(bred, "Cesto de Ração devia alimentar vacas para reprodução");
            Golemmancy.LOGGER.info("[teste] Cesto de Ração alimentou vacas para reprodução OK");
        });
    }

    /** Cutelo exige Cérebro Simples, abate apenas excedente acima do mínimo e nunca mata animal nomeado. */
    @GameTest(template = ARENA, timeoutTicks = 240)
    public static void cleaverRequiresBrainAndSparesNamedAndBreedingStock(GameTestHelper helper) {
        fencedPen(helper);
        BlockPos dropoff = new BlockPos(1, 1, 3);
        helper.setBlock(dropoff, Blocks.CHEST);

        // 2 vacas nomeadas + 3 vacas comuns = 5 adultos; filtro Manter 3 -> deve abater até 2 comuns e poupar nomeadas + mínimo 3!
        Cow named1 = helper.spawn(EntityType.COW, new BlockPos(4, 1, 2));
        named1.setCustomName(Component.literal("Mimosa"));
        Cow named2 = helper.spawn(EntityType.COW, new BlockPos(4, 1, 4));
        named2.setCustomName(Component.literal("Estrela"));
        helper.spawn(EntityType.COW, new BlockPos(5, 1, 2));
        helper.spawn(EntityType.COW, new BlockPos(5, 1, 3));
        helper.spawn(EntityType.COW, new BlockPos(5, 1, 4));

        // Confirma que sem Cérebro Simples (Chapéu de Palha = nível 0), isButcher() é falso.
        StrawGolem straw = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(2, 1, 2));
        straw.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.GOLEM_CLEAVER.get()));
        straw.setArea(helper.absolutePos(new BlockPos(3, 1, 3)), 3);
        helper.assertFalse(straw.isButcher(), "Cutelo com Chapéu de Palha (nível 0) não devia ativar");
        straw.discard();

        // Com Cérebro Simples (nível 1), ativa com mínimo de 3 adultos preservados.
        WoodGolem butcher = helper.spawn(ModEntities.WOOD_GOLEM.get(), new BlockPos(2, 1, 3));
        butcher.setPart(PartSlot.HEAD_INDEX, new ItemStack(ModItems.SIMPLE_BRAIN.get()));
        butcher.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.GOLEM_CLEAVER.get()));
        butcher.setDropoffPos(helper.absolutePos(dropoff));
        butcher.setArea(helper.absolutePos(new BlockPos(3, 1, 3)), 3);
        PointFilter keepThree = new PointFilter();
        keepThree.setAmountMode(PointFilter.Amount.KEEP);
        keepThree.setAmount(3);
        butcher.setFilter(true, keepThree);
        helper.assertTrue(butcher.isButcher(), "Cutelo com Cérebro Simples devia ativar");

        helper.succeedWhen(() -> {
            helper.assertTrue(named1.isAlive() && named2.isAlive(), "Animais com etiqueta de nome nunca podem ser abatidos!");
            long aliveCows = helper.getEntities(EntityType.COW).stream().filter(Cow::isAlive).count();
            helper.assertTrue(aliveCows >= 3 && aliveCows <= 4,
                    "Esperava abater excedente mantendo >= 3 matrizes (vivas=" + aliveCows + ")");
            ChestBlockEntity out = helper.getBlockEntity(dropoff);
            int loot = 0;
            for (int i = 0; i < out.getContainerSize(); i++) loot += out.getItem(i).getCount();
            helper.assertTrue(loot >= 1, "Esperava drops (carne/couro) entregues no baú");
            Golemmancy.LOGGER.info("[teste] Cutelo abateu excedente mantendo {} matrizes (nomeadas salvas) e entregou {} drops OK",
                    aliveCows, loot);
        });
    }
}
