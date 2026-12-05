package com.golemmancy.gametest;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.StrawGolem;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.menu.GolemPartsMenu;
import com.golemmancy.registry.ModEntities;
import com.golemmancy.registry.ModItems;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Testes das peças: cada peça faz o que promete, e as peças sobrevivem a salvar e carregar o mundo. */
@GameTestHolder(Golemmancy.MODID)
@PrefixGameTestTemplate(false)
public class PartsGameTests {
    private static final String EMPTY = "empty_7x4x7";

    private static void floor(GameTestHelper helper) {
        for (int x = 0; x < 7; x++) {
            for (int z = 0; z < 7; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            }
        }
    }

    /** Golem de palha nasce com o chapéu (cérebro) e consegue trabalhar. */
    @GameTest(template = EMPTY)
    public static void strawGolemSpawnsWithHat(GameTestHelper helper) {
        floor(helper);
        StrawGolem golem = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(3, 1, 3));
        helper.assertTrue(golem.getPart(PartSlot.HEAD_INDEX).is(ModItems.STRAW_HAT.get()), "o golem nasceu sem chapéu");
        helper.assertTrue(golem.hasBrain(), "o chapéu deveria contar como cérebro");
        helper.assertTrue(!golem.isSlotAvailable(PartSlot.LEGS_INDEX), "golem de palha não tem pernas");
        helper.assertTrue(golem.isSlotAvailable(PartSlot.FIRST_CORE_INDEX), "golem de palha tem 1 coração");
        helper.assertTrue(!golem.isSlotAvailable(PartSlot.FIRST_CORE_INDEX + 1), "golem de palha só tem 1 coração");
        helper.assertTrue(!golem.canEquip(PartSlot.HEAD_INDEX, new ItemStack(ModItems.BASKET.get())),
                "o cesto não pode ir na cabeça");
        helper.succeed();
    }

    /** Com o cesto, o golem leva 16 itens de uma vez (8 do corpo + 8 do cesto). */
    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void basketDoublesCarryCapacity(GameTestHelper helper) {
        floor(helper);
        BlockPos pickup = new BlockPos(1, 1, 1);
        BlockPos dropoff = new BlockPos(5, 1, 5);
        helper.setBlock(pickup, Blocks.CHEST);
        helper.setBlock(dropoff, Blocks.CHEST);
        ChestBlockEntity source = helper.getBlockEntity(pickup);
        source.setItem(0, new ItemStack(Items.WHEAT, 16));

        StrawGolem golem = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(3, 1, 3));
        golem.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.BASKET.get()));
        helper.assertTrue(golem.getCarryCapacity() == 16, "capacidade com cesto: " + golem.getCarryCapacity());
        golem.setPickupPos(helper.absolutePos(pickup));
        golem.setDropoffPos(helper.absolutePos(dropoff));

        // Pegou tudo numa viagem só.
        helper.succeedWhen(() -> {
            helper.assertTrue(golem.getCarried().getCount() == 16, "carregando " + golem.getCarried().getCount());
            helper.assertTrue(source.isEmpty(), "sobrou trigo no baú de coleta");
        });
    }

    /** Sem cérebro o golem fica parado, mesmo com ordens. */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void brainlessGolemStaysStill(GameTestHelper helper) {
        floor(helper);
        BlockPos pickup = new BlockPos(1, 1, 1);
        BlockPos dropoff = new BlockPos(5, 1, 5);
        helper.setBlock(pickup, Blocks.CHEST);
        helper.setBlock(dropoff, Blocks.CHEST);
        ChestBlockEntity source = helper.getBlockEntity(pickup);
        source.setItem(0, new ItemStack(Items.WHEAT, 8));

        StrawGolem golem = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(3, 1, 3));
        golem.setPart(PartSlot.HEAD_INDEX, ItemStack.EMPTY);
        golem.setPickupPos(helper.absolutePos(pickup));
        golem.setDropoffPos(helper.absolutePos(dropoff));

        helper.runAfterDelay(150, () -> {
            helper.assertTrue(!golem.hasBrain(), "o golem deveria estar sem cérebro");
            helper.assertTrue(source.countItem(Items.WHEAT) == 8, "um golem sem cérebro mexeu no baú");
            helper.assertTrue(!golem.isCarrying(), "um golem sem cérebro pegou itens");
            helper.succeed();
        });
    }

    /** A placa de armadura dá 4 de armadura, e tirar a placa tira a armadura. */
    @GameTest(template = EMPTY)
    public static void armorPlateAddsArmor(GameTestHelper helper) {
        floor(helper);
        StrawGolem golem = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(3, 1, 3));
        golem.setPart(PartSlot.FIRST_CORE_INDEX, new ItemStack(ModItems.ARMOR_PLATE.get()));
        helper.runAfterDelay(2, () -> {
            helper.assertTrue(golem.getArmorValue() == 4, "armadura com placa: " + golem.getArmorValue());
            golem.setPart(PartSlot.FIRST_CORE_INDEX, ItemStack.EMPTY);
            helper.runAfterDelay(2, () -> {
                helper.assertTrue(golem.getArmorValue() == 0, "armadura sem placa: " + golem.getArmorValue());
                helper.succeed();
            });
        });
    }

    /** As peças são salvas com o golem; um golem salvo sem cérebro continua sem cérebro. */
    @GameTest(template = EMPTY)
    public static void partsSurviveSaveAndLoad(GameTestHelper helper) {
        floor(helper);
        StrawGolem golem = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(3, 1, 3));
        golem.setPart(PartSlot.HEAD_INDEX, ItemStack.EMPTY);
        golem.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.BASKET.get()));
        golem.setPart(PartSlot.FIRST_CORE_INDEX, new ItemStack(ModItems.ARMOR_PLATE.get()));

        CompoundTag saved = new CompoundTag();
        golem.saveWithoutId(saved);
        StrawGolem loaded = ModEntities.STRAW_GOLEM.get().create(helper.getLevel());
        helper.assertTrue(loaded != null, "não criou o golem");
        loaded.load(saved);

        helper.assertTrue(loaded.getPart(PartSlot.HEAD_INDEX).isEmpty(), "o chapéu voltou sozinho depois de carregar");
        helper.assertTrue(loaded.getPart(PartSlot.ARMS_INDEX).is(ModItems.BASKET.get()), "perdeu o cesto");
        helper.assertTrue(loaded.getPart(PartSlot.FIRST_CORE_INDEX).is(ModItems.ARMOR_PLATE.get()), "perdeu a placa");
        helper.assertTrue(loaded.getCarryCapacity() == 16, "capacidade depois de carregar: " + loaded.getCarryCapacity());
        loaded.discard();
        helper.succeed();
    }

    /**
     * Entrega cheia: o golem fica parado segurando a carga. O jogador abre a tela de peças e retira a carga,
     * sem precisar quebrar o golem. Não dá para colocar itens de volta nesse encaixe.
     */
    @GameTest(template = EMPTY, timeoutTicks = 300)
    public static void cargoCanBeTakenFromScreen(GameTestHelper helper) {
        floor(helper);
        BlockPos pickup = new BlockPos(1, 1, 1);
        BlockPos dropoff = new BlockPos(5, 1, 5);
        helper.setBlock(pickup, Blocks.CHEST);
        helper.setBlock(dropoff, Blocks.CHEST);
        ChestBlockEntity source = helper.getBlockEntity(pickup);
        ChestBlockEntity target = helper.getBlockEntity(dropoff);
        source.setItem(0, new ItemStack(Items.WHEAT, 8));
        for (int i = 0; i < target.getContainerSize(); i++) target.setItem(i, new ItemStack(Items.STONE, 64));

        StrawGolem golem = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(3, 1, 3));
        golem.setPickupPos(helper.absolutePos(pickup));
        golem.setDropoffPos(helper.absolutePos(dropoff));
        // Ele já estava com o trigo quando a entrega encheu (com a entrega cheia, ele nem pegaria).
        source.setItem(0, ItemStack.EMPTY);
        golem.setCarried(new ItemStack(Items.WHEAT, 8));

        // Espera o golem ficar preso na entrega cheia.
        helper.runAfterDelay(150, () -> {
            helper.assertTrue(golem.getCarried().is(Items.WHEAT) && golem.getCarried().getCount() == 8,
                    "o golem deveria estar segurando 8 trigos, está com " + golem.getCarried());

            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            GolemPartsMenu menu = new GolemPartsMenu(0, player.getInventory(), golem);
            int cargoSlot = -1;
            for (Slot slot : menu.slots) {
                if (slot instanceof GolemPartsMenu.CarriedSlot) cargoSlot = slot.index;
            }
            helper.assertTrue(cargoSlot >= 0, "a tela não tem o encaixe de carga");

            // Pega com o mouse e tenta devolver: não pode colocar de volta.
            menu.clicked(cargoSlot, 0, ClickType.PICKUP, player);
            helper.assertTrue(menu.getCarried().getCount() == 8, "o mouse deveria segurar 8 trigos");
            helper.assertTrue(!golem.isCarrying(), "o golem ainda está com a carga");
            menu.clicked(cargoSlot, 0, ClickType.PICKUP, player);
            helper.assertTrue(!golem.isCarrying(), "deu para colocar itens de volta na carga");

            // Shift + clique também funciona.
            menu.setCarried(ItemStack.EMPTY);
            golem.setCarried(new ItemStack(Items.WHEAT, 5));
            menu.quickMoveStack(player, cargoSlot);
            helper.assertTrue(!golem.isCarrying(), "shift + clique não retirou a carga");
            helper.assertTrue(player.getInventory().countItem(Items.WHEAT) == 5,
                    "o jogador tem " + player.getInventory().countItem(Items.WHEAT) + " trigos, esperado 5");
            helper.succeed();
        });
    }
}
