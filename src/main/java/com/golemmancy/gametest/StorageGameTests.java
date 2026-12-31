package com.golemmancy.gametest;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.WoolGolem;
import com.golemmancy.item.BatonMode;
import com.golemmancy.registry.ModBlocks;
import com.golemmancy.registry.ModDataComponents;
import com.golemmancy.registry.ModEntities;
import com.golemmancy.registry.ModItems;
import com.golemmancy.storage.ConnectorBlock;
import com.golemmancy.storage.ConnectorBlockEntity;
import com.golemmancy.storage.ItemKey;
import com.golemmancy.storage.QueueEntry;
import com.golemmancy.storage.ShelfBlockEntity;
import com.golemmancy.storage.StorageInterfaceBlockEntity;
import com.golemmancy.storage.StorageInterfaceBlockEntity.Job;
import com.golemmancy.storage.StorageInterfaceBlockEntity.Kind;
import com.golemmancy.storage.StorageInterfaceMenu;
import com.golemmancy.storage.StorageUtil;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Testes do armazenamento (etapa 3): Prateleiras, conectores, interface e golem de lã.
 */
@GameTestHolder(Golemmancy.MODID)
@PrefixGameTestTemplate(false)
public class StorageGameTests {
    private static final String EMPTY = "empty_7x4x7";
    private static final BlockPos INTERFACE = new BlockPos(1, 1, 1);

    private static void floor(GameTestHelper helper) {
        for (int x = 0; x < 7; x++) {
            for (int z = 0; z < 7; z++) helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        }
    }

    private static StorageInterfaceBlockEntity placeInterface(GameTestHelper helper) {
        helper.setBlock(INTERFACE, ModBlocks.STORAGE_INTERFACE.get());
        StorageInterfaceBlockEntity network = helper.getBlockEntity(INTERFACE);
        network.setCruiseY(helper.absolutePos(INTERFACE).getY() + 3);
        return network;
    }

    /**
     * Coloca um conector e liga na interface mais perto (como ao colocar com a mão).
     * {@code facing}: para onde a frente aponta (ele fica grudado no bloco do lado oposto).
     */
    private static ConnectorBlockEntity placeConnector(GameTestHelper helper, BlockPos pos, Direction facing) {
        helper.setBlock(pos, ModBlocks.CONNECTOR.get().defaultBlockState().setValue(ConnectorBlock.FACING, facing));
        ConnectorBlockEntity connector = helper.getBlockEntity(pos);
        connector.linkToNearest(null);
        return connector;
    }

    private static WoolGolem spawnWoolGolem(GameTestHelper helper, StorageInterfaceBlockEntity network) {
        WoolGolem golem = helper.spawn(ModEntities.WOOL_GOLEM.get(), new BlockPos(3, 2, 3));
        golem.setNetworkPos(network.getBlockPos());
        return golem;
    }

    // ---------------------------------------------------------------- Prateleiras

    /** Parede 3x3 de estantes com o controlador no meio e o porto embaixo. */
    private static ShelfBlockEntity buildShelf(GameTestHelper helper) {
        floor(helper);
        for (int x = 2; x <= 4; x++) {
            for (int y = 1; y <= 3; y++) helper.setBlock(new BlockPos(x, y, 3), Blocks.BOOKSHELF);
        }
        helper.setBlock(new BlockPos(3, 1, 3), ModBlocks.GOLEM_PORT.get());
        helper.setBlock(new BlockPos(3, 2, 3), ModBlocks.SHELF.get());
        return helper.getBlockEntity(new BlockPos(3, 2, 3));
    }

    /** As prateleiras montam, guardam pelo porto (só "sem lado") e não perdem nada ao desmontar. */
    @GameTest(template = EMPTY)
    public static void shelfFormsAndStores(GameTestHelper helper) {
        ShelfBlockEntity shelf = buildShelf(helper);
        shelf.tryForm();
        helper.assertTrue(shelf.isFormed(), "as prateleiras não montaram");
        helper.assertFalse(shelf.needsOperator(), "prateleiras não deveriam precisar de operador");

        BlockPos port = helper.absolutePos(new BlockPos(3, 1, 3));
        IItemHandler handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, port, null);
        helper.assertTrue(handler != null, "o porto das prateleiras não é um inventário");
        helper.assertTrue(helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, port, Direction.UP) == null,
                "funis conseguem mexer nas prateleiras");
        helper.assertTrue(handler.getSlots() == ShelfBlockEntity.SLOTS, "tamanho errado: " + handler.getSlots());
        StorageUtil.insert(handler, new ItemStack(Items.DIRT, 64), false);
        StorageUtil.insert(handler, new ItemStack(Items.DIRT, 36), false);
        helper.assertTrue(StorageUtil.count(shelf.getItems(), ItemKey.of(new ItemStack(Items.DIRT))) == 100, "não guardou 100 terras");

        helper.destroyBlock(new BlockPos(2, 3, 3));
        helper.assertFalse(shelf.isFormed(), "continuou montada sem uma estante");
        helper.assertTrue(shelf.getStorage() == null, "desmontada, ainda aceita itens");
        helper.assertTrue(StorageUtil.count(shelf.getItems(), ItemKey.of(new ItemStack(Items.DIRT))) == 100,
                "perdeu itens ao desmontar");
        helper.succeed();
    }

    // ---------------------------------------------------------------- rede

    /** Conector entra na rede da interface; interface nova adota conectores soltos; quebrar desliga. */
    @GameTest(template = EMPTY)
    public static void connectorsJoinTheNetwork(GameTestHelper helper) {
        floor(helper);
        // Conector solto (colocado antes de existir uma interface).
        helper.setBlock(new BlockPos(5, 1, 1), ModBlocks.CONNECTOR.get());
        ConnectorBlockEntity loose = helper.getBlockEntity(new BlockPos(5, 1, 1));

        StorageInterfaceBlockEntity network = placeInterface(helper);
        network.adoptConnectors();
        helper.assertTrue(network.getBlockPos().equals(loose.getInterfacePos()), "a interface não adotou o conector solto");
        ConnectorBlockEntity second = placeConnector(helper, new BlockPos(5, 1, 5), Direction.UP);
        helper.assertTrue(network.getConnectors().size() == 2, "conectores na rede: " + network.getConnectors().size());
        helper.assertBlockProperty(new BlockPos(5, 1, 5), com.golemmancy.storage.ConnectorBlock.LINKED, true);

        helper.destroyBlock(new BlockPos(5, 1, 5));
        helper.assertTrue(network.getConnectors().size() == 1, "o conector quebrado continuou na rede");
        helper.destroyBlock(INTERFACE);
        // (Pode ter entrado na rede de outro teste rodando ao lado; só não pode continuar na quebrada.)
        helper.assertFalse(helper.absolutePos(INTERFACE).equals(loose.getInterfacePos()),
                "o conector ficou ligado a uma interface quebrada");
        helper.succeed();
    }

    /** Um baú encostado em dois conectores, e as duas metades de um baú grande, contam uma vez só. */
    @GameTest(template = EMPTY)
    public static void networkCountsEachInventoryOnce(GameTestHelper helper) {
        floor(helper);
        StorageInterfaceBlockEntity network = placeInterface(helper);
        placeConnector(helper, new BlockPos(2, 1, 2), Direction.WEST);
        placeConnector(helper, new BlockPos(4, 1, 2), Direction.EAST);
        placeConnector(helper, new BlockPos(3, 1, 5), Direction.SOUTH);
        placeConnector(helper, new BlockPos(2, 1, 5), Direction.SOUTH);
        helper.setBlock(new BlockPos(3, 1, 2), Blocks.CHEST);
        ChestBlockEntity single = helper.getBlockEntity(new BlockPos(3, 1, 2));
        single.setItem(0, new ItemStack(Items.DIRT, 10));
        // Baú grande: metade esquerda em (2,1,4), direita em (3,1,4), virado para o norte.
        var chest = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH);
        helper.setBlock(new BlockPos(2, 1, 4), chest.setValue(ChestBlock.TYPE, ChestType.LEFT));
        helper.setBlock(new BlockPos(3, 1, 4), chest.setValue(ChestBlock.TYPE, ChestType.RIGHT));
        ChestBlockEntity half = helper.getBlockEntity(new BlockPos(2, 1, 4));
        half.setItem(0, new ItemStack(Items.STONE, 5));

        var contents = network.contents();
        long dirt = contents.getOrDefault(ItemKey.of(new ItemStack(Items.DIRT)), 0L);
        long stone = contents.getOrDefault(ItemKey.of(new ItemStack(Items.STONE)), 0L);
        helper.assertTrue(dirt == 10, "terra contada: " + dirt);
        helper.assertTrue(stone == 5, "pedra contada: " + stone);
        helper.succeed();
    }

    /** O conector só liga o bloco em que está grudado, não os outros vizinhos. */
    @GameTest(template = EMPTY)
    public static void connectorOnlyReadsAttachedBlock(GameTestHelper helper) {
        floor(helper);
        StorageInterfaceBlockEntity network = placeInterface(helper);
        helper.setBlock(new BlockPos(3, 1, 2), Blocks.CHEST);
        helper.setBlock(new BlockPos(3, 1, 4), Blocks.CHEST);
        helper.setBlock(new BlockPos(4, 1, 3), Blocks.CHEST);
        ChestBlockEntity attached = helper.getBlockEntity(new BlockPos(3, 1, 2));
        ChestBlockEntity front = helper.getBlockEntity(new BlockPos(3, 1, 4));
        ChestBlockEntity side = helper.getBlockEntity(new BlockPos(4, 1, 3));
        attached.setItem(0, new ItemStack(Items.DIRT, 3));
        front.setItem(0, new ItemStack(Items.DIRT, 50));
        side.setItem(0, new ItemStack(Items.DIRT, 50));
        // Virado para o sul: grudado no baú do norte.
        placeConnector(helper, new BlockPos(3, 1, 3), Direction.SOUTH);
        long dirt = network.contents().getOrDefault(ItemKey.of(new ItemStack(Items.DIRT)), 0L);
        helper.assertTrue(dirt == 3, "terra contada: " + dirt + " (devia ser só a do baú grudado)");
        helper.succeed();
    }

    /** Um conector grudado em qualquer bloco das prateleiras (não só no porto) liga elas à rede. */
    @GameTest(template = EMPTY)
    public static void connectorOnShelfCasing(GameTestHelper helper) {
        ShelfBlockEntity shelf = buildShelf(helper);
        shelf.tryForm();
        helper.assertTrue(shelf.isFormed(), "as prateleiras não montaram");
        StorageUtil.insert(shelf.getStorage(), new ItemStack(Items.BRICK, 42), false);
        StorageInterfaceBlockEntity network = placeInterface(helper);
        // Grudado na estante de cima à esquerda, pela frente (norte).
        placeConnector(helper, new BlockPos(2, 3, 2), Direction.NORTH);
        long bricks = network.contents().getOrDefault(ItemKey.of(new ItemStack(Items.BRICK)), 0L);
        helper.assertTrue(bricks == 42, "tijolos na rede: " + bricks);
        helper.succeed();
    }

    /** Prioridade maior ganha (mesmo de quem já tem o item); o filtro "permitir" barra o que não está na lista. */
    @GameTest(template = EMPTY)
    public static void connectorPriorityAndFilter(GameTestHelper helper) {
        floor(helper);
        StorageInterfaceBlockEntity network = placeInterface(helper);
        ConnectorBlockEntity filtered = placeConnector(helper, new BlockPos(5, 1, 5), Direction.SOUTH);
        helper.setBlock(new BlockPos(5, 1, 4), Blocks.CHEST);
        placeConnector(helper, new BlockPos(3, 1, 5), Direction.SOUTH);
        helper.setBlock(new BlockPos(3, 1, 4), Blocks.CHEST);
        ChestBlockEntity general = helper.getBlockEntity(new BlockPos(3, 1, 4));
        general.setItem(0, new ItemStack(Items.COBBLESTONE, 1));
        filtered.getFilter().setPriority(5);
        filtered.getFilter().add(new ItemStack(Items.COBBLESTONE));

        var stone = network.findDepositTarget(new ItemStack(Items.COBBLESTONE, 10), java.util.Set.of());
        helper.assertTrue(stone != null && stone.inventory().equals(helper.absolutePos(new BlockPos(5, 1, 4))),
                "pedregulho devia ir para o conector de prioridade 5: " + stone);
        var dirt = network.findDepositTarget(new ItemStack(Items.DIRT, 10), java.util.Set.of());
        helper.assertTrue(dirt != null && dirt.inventory().equals(helper.absolutePos(new BlockPos(3, 1, 4))),
                "terra não devia passar pelo filtro: " + dirt);
        filtered.getFilter().setDeny(true);
        stone = network.findDepositTarget(new ItemStack(Items.COBBLESTONE, 10), java.util.Set.of());
        helper.assertTrue(stone != null && stone.inventory().equals(helper.absolutePos(new BlockPos(3, 1, 4))),
                "bloqueado, o pedregulho ainda foi para lá: " + stone);
        helper.succeed();
    }

    /** Baú encostado na interface: ela mesma atende o pedido e guarda a entrada, sem golem. */
    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void interfaceUsesAdjacentInventory(GameTestHelper helper) {
        floor(helper);
        StorageInterfaceBlockEntity network = placeInterface(helper);
        helper.setBlock(new BlockPos(2, 1, 1), Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(new BlockPos(2, 1, 1));
        chest.setItem(0, new ItemStack(Items.IRON_INGOT, 20));
        helper.assertTrue(network.availableDirect(ItemKey.of(new ItemStack(Items.IRON_INGOT))) == 20,
                "o baú encostado não conta como direto");
        helper.assertTrue(network.request(new ItemStack(Items.IRON_INGOT), 10) == 10, "não pediu");
        network.getInput().insertItem(0, new ItemStack(Items.COBBLESTONE, 5), false);
        helper.succeedWhen(() -> {
            int out = StorageUtil.count(network.getOutput(), ItemKey.of(new ItemStack(Items.IRON_INGOT)));
            helper.assertTrue(out == 10, "ferro na saída: " + out);
            helper.assertTrue(chest.countItem(Items.COBBLESTONE) == 5, "pedregulho no baú: " + chest.countItem(Items.COBBLESTONE));
            helper.assertTrue(network.getInput().getStackInSlot(0).isEmpty(), "sobrou na entrada");
        });
    }

    // ---------------------------------------------------------------- golem de lã

    /** Dois golems não pegam o mesmo serviço: cada um fica com uma parte (reservas). */
    @GameTest(template = EMPTY)
    public static void golemsSplitTheWork(GameTestHelper helper) {
        floor(helper);
        StorageInterfaceBlockEntity network = placeInterface(helper);
        placeConnector(helper, new BlockPos(5, 1, 5), Direction.SOUTH);
        helper.setBlock(new BlockPos(5, 1, 4), Blocks.CHEST);
        placeConnector(helper, new BlockPos(1, 1, 5), Direction.SOUTH);
        helper.setBlock(new BlockPos(1, 1, 4), Blocks.CHEST);
        ChestBlockEntity east = helper.getBlockEntity(new BlockPos(5, 1, 4));
        ChestBlockEntity west = helper.getBlockEntity(new BlockPos(1, 1, 4));
        east.setItem(0, new ItemStack(Items.IRON_INGOT, 10));
        west.setItem(0, new ItemStack(Items.IRON_INGOT, 10));
        network.getInput().insertItem(0, new ItemStack(Items.COBBLESTONE, 30), false);
        helper.assertTrue(network.request(new ItemStack(Items.IRON_INGOT), 20) == 20, "não pediu 20");

        WoolGolem[] golems = new WoolGolem[5];
        for (int i = 0; i < golems.length; i++) {
            golems[i] = spawnWoolGolem(helper, network);
            golems[i].setNoAi(true); // os serviços são pegos à mão, aqui
        }
        Vec3 from = Vec3.atCenterOf(helper.absolutePos(new BlockPos(3, 2, 3)));
        Job a = network.claimJob(golems[0].getUUID(), 16, from);
        Job b = network.claimJob(golems[1].getUUID(), 16, from);
        helper.assertTrue(a != null && b != null && a.kind() == Kind.FETCH && b.kind() == Kind.FETCH, "não pegaram os pedidos");
        helper.assertFalse(a.inventory().equals(b.inventory()), "os dois foram no mesmo baú");
        helper.assertTrue(a.item().getCount() == 10 && b.item().getCount() == 10,
                "partes: " + a.item().getCount() + " e " + b.item().getCount());

        Job c = network.claimJob(golems[2].getUUID(), 16, from);
        Job d = network.claimJob(golems[3].getUUID(), 16, from);
        helper.assertTrue(c != null && d != null && c.kind() == Kind.DEPOSIT && d.kind() == Kind.DEPOSIT, "não pegaram a entrada");
        helper.assertTrue(c.item().getCount() + d.item().getCount() == 30,
                "guardar: " + c.item().getCount() + " + " + d.item().getCount());
        helper.assertTrue(network.claimJob(golems[4].getUUID(), 16, from) == null, "o quinto achou serviço repetido");

        QueueEntry fetch = network.queue().stream().filter(e -> e.kind() == QueueEntry.FETCH).findFirst().orElse(null);
        helper.assertTrue(fetch != null && fetch.waiting() == 0 && fetch.moving() == 20 && fetch.golems() == 2,
                "fila: " + fetch);

        // Um golem some: a reserva dele é liberada.
        golems[0].discard();
        network.finishJob(golems[1].getUUID());
        Job again = network.claimJob(golems[4].getUUID(), 16, from);
        helper.assertTrue(again == null || again.kind() == Kind.DEPOSIT, "pedido voltou sem ninguém devolver: " + again);
        helper.succeed();
    }

    /** Grade inteira de uma vez (cursor fantasma / "+" do JEI): desenha, abre a aba e, com pedido, entra na fila. */
    @GameTest(template = EMPTY)
    public static void patternFromJeiOrdersCraft(GameTestHelper helper) {
        floor(helper);
        StorageInterfaceBlockEntity network = placeInterface(helper);
        placeConnector(helper, new BlockPos(5, 1, 5), Direction.SOUTH);
        helper.setBlock(new BlockPos(5, 1, 4), Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(new BlockPos(5, 1, 4));
        chest.setItem(0, new ItemStack(Items.OAK_PLANKS, 8));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        StorageInterfaceMenu menu = new StorageInterfaceMenu(0, player.getInventory(), network);
        ItemStack plank = new ItemStack(Items.OAK_PLANKS, 5); // a quantidade não importa: a grade guarda 1
        menu.applyPattern(player, java.util.List.of(plank, plank, ItemStack.EMPTY, plank, plank, ItemStack.EMPTY,
                ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY), 3);
        helper.assertTrue(menu.getTab() == StorageInterfaceMenu.TAB_CRAFTING, "não abriu a aba de crafting");
        helper.assertTrue(network.getPattern().getStackInSlot(0).getCount() == 1, "a grade guardou mais de 1");
        helper.assertTrue(network.getPatternResult().getStackInSlot(0).is(Items.CRAFTING_TABLE), "a receita não foi reconhecida");
        // 8 tábuas dão para 2 mesas, não 3.
        helper.assertTrue(network.queue().stream().anyMatch(e -> e.kind() == QueueEntry.CRAFT && e.waiting() == 2),
                "fila: " + network.queue());
        helper.succeed();
    }

    /** Crafting com os ingredientes num baú encostado: a interface busca sozinha e o aviso não fala em golem. */
    @GameTest(template = EMPTY)
    public static void craftFromAdjacentInventoryNeedsNoGolem(GameTestHelper helper) {
        floor(helper);
        StorageInterfaceBlockEntity network = placeInterface(helper);
        helper.setBlock(new BlockPos(2, 1, 1), Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(new BlockPos(2, 1, 1));
        chest.setItem(0, new ItemStack(Items.OAK_LOG, 2));
        network.getPattern().setStackInSlot(4, new ItemStack(Items.OAK_LOG));
        String key = messageKey(network.orderCraft(2));
        helper.assertTrue(key.equals("golemmancy.message.craft_ordered_direct"), "aviso errado: " + key);
        helper.succeedWhen(() -> {
            int planks = StorageUtil.count(network.getOutput(), ItemKey.of(new ItemStack(Items.OAK_PLANKS)));
            helper.assertTrue(planks == 8, "tábuas na saída: " + planks);
        });
    }

    /**
     * Receita com etiqueta (qualquer tábua): o desenho pede carvalho, mas a rede só tem 3 de carvalho e 5 de
     * bétula. A interface aceita as duas misturadas e crafta o baú.
     */
    @GameTest(template = EMPTY)
    public static void craftAcceptsAnyPlankFromTag(GameTestHelper helper) {
        floor(helper);
        StorageInterfaceBlockEntity network = placeInterface(helper);
        helper.setBlock(new BlockPos(2, 1, 1), Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(new BlockPos(2, 1, 1));
        chest.setItem(0, new ItemStack(Items.OAK_PLANKS, 3));
        chest.setItem(1, new ItemStack(Items.BIRCH_PLANKS, 5));
        for (int i = 0; i < 9; i++) {
            if (i != 4) network.getPattern().setStackInSlot(i, new ItemStack(Items.OAK_PLANKS));
        }
        helper.assertTrue(network.getPatternResult().getStackInSlot(0).is(Items.CHEST), "a receita do baú não foi reconhecida");
        String key = messageKey(network.orderCraft(1));
        helper.assertTrue(key.equals("golemmancy.message.craft_ordered_direct"), "recusou tábuas misturadas: " + key);
        helper.succeedWhen(() -> {
            int chests = StorageUtil.count(network.getOutput(), ItemKey.of(new ItemStack(Items.CHEST)));
            helper.assertTrue(chests == 1, "baús na saída: " + chests);
            helper.assertTrue(chest.isEmpty(), "sobrou tábua no baú da rede");
        });
    }

    private static String messageKey(net.minecraft.network.chat.Component message) {
        return message.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t ? t.getKey() : "";
    }

    /** Crafting: a grade só tem o desenho; os golems buscam os ingredientes e a interface crafta na saída. */
    @GameTest(template = EMPTY, timeoutTicks = 800)
    public static void interfaceCraftsWithFetchedIngredients(GameTestHelper helper) {
        floor(helper);
        StorageInterfaceBlockEntity network = placeInterface(helper);
        placeConnector(helper, new BlockPos(5, 1, 5), Direction.SOUTH);
        helper.setBlock(new BlockPos(5, 1, 4), Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(new BlockPos(5, 1, 4));
        chest.setItem(0, new ItemStack(Items.OAK_LOG, 2));
        network.getPattern().setStackInSlot(4, new ItemStack(Items.OAK_LOG));
        helper.assertTrue(network.getPatternResult().getStackInSlot(0).is(Items.OAK_PLANKS), "a receita não foi reconhecida");
        helper.assertTrue(messageKey(network.orderCraft(5)).equals("golemmancy.message.craft_ordered"), // só há troncos para 2
                "o aviso deveria dizer que os golems vão buscar");
        helper.assertTrue(network.queue().stream().anyMatch(e -> e.kind() == QueueEntry.CRAFT && e.waiting() == 2),
                "o crafting não entrou na fila: " + network.queue());
        helper.assertTrue(network.getPattern().getStackInSlot(4).getCount() == 1, "a grade gastou itens");
        spawnWoolGolem(helper, network);
        helper.succeedWhen(() -> {
            int planks = StorageUtil.count(network.getOutput(), ItemKey.of(new ItemStack(Items.OAK_PLANKS)));
            helper.assertTrue(planks == 8, "tábuas na saída: " + planks);
            helper.assertTrue(chest.countItem(Items.OAK_LOG) == 0, "sobrou tronco no baú");
            helper.assertTrue(network.queue().isEmpty(), "a fila não esvaziou: " + network.queue());
        });
    }

    /** Pedido: o golem de lã busca no conector e deixa na saída da interface. */
    @GameTest(template = EMPTY, timeoutTicks = 600)
    public static void woolGolemFetchesRequest(GameTestHelper helper) {
        floor(helper);
        StorageInterfaceBlockEntity network = placeInterface(helper);
        placeConnector(helper, new BlockPos(5, 1, 5), Direction.SOUTH);
        helper.setBlock(new BlockPos(5, 1, 4), Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(new BlockPos(5, 1, 4));
        chest.setItem(0, new ItemStack(Items.IRON_INGOT, 20));
        spawnWoolGolem(helper, network);

        int asked = network.request(new ItemStack(Items.IRON_INGOT), 10);
        helper.assertTrue(asked == 10, "pediu " + asked);
        helper.assertTrue(network.request(new ItemStack(Items.IRON_INGOT), 64) == 10, "deixou pedir mais do que existe");
        helper.succeedWhen(() -> {
            int out = StorageUtil.count(network.getOutput(), ItemKey.of(new ItemStack(Items.IRON_INGOT)));
            helper.assertTrue(out == 20, "ferro na saída: " + out);
            helper.assertTrue(chest.countItem(Items.IRON_INGOT) == 0, "ficou ferro no baú");
        });
    }

    /** Entrada: vai para o baú que já tem aquele item, mesmo que outro venha antes na rede (D60). */
    @GameTest(template = EMPTY, timeoutTicks = 600)
    public static void woolGolemStoresWhereTheItemAlreadyIs(GameTestHelper helper) {
        floor(helper);
        StorageInterfaceBlockEntity network = placeInterface(helper);
        placeConnector(helper, new BlockPos(1, 1, 5), Direction.SOUTH);
        helper.setBlock(new BlockPos(1, 1, 4), Blocks.CHEST);
        placeConnector(helper, new BlockPos(5, 1, 5), Direction.SOUTH);
        helper.setBlock(new BlockPos(5, 1, 4), Blocks.CHEST);
        ChestBlockEntity first = helper.getBlockEntity(new BlockPos(1, 1, 4));
        ChestBlockEntity withItem = helper.getBlockEntity(new BlockPos(5, 1, 4));
        withItem.setItem(0, new ItemStack(Items.COBBLESTONE, 1));
        network.getInput().insertItem(0, new ItemStack(Items.COBBLESTONE, 10), false);
        spawnWoolGolem(helper, network);

        helper.succeedWhen(() -> {
            helper.assertTrue(withItem.countItem(Items.COBBLESTONE) == 11, "pedregulho no baú certo: " + withItem.countItem(Items.COBBLESTONE));
            helper.assertTrue(first.isEmpty(), "guardou no baú errado");
            helper.assertTrue(network.getInput().getStackInSlot(0).isEmpty(), "sobrou na entrada");
        });
    }

    /** Rede cheia: o golem não fica indo e voltando; os itens esperam na entrada. */
    @GameTest(template = EMPTY, timeoutTicks = 400)
    public static void woolGolemWaitsWhenNetworkIsFull(GameTestHelper helper) {
        floor(helper);
        StorageInterfaceBlockEntity network = placeInterface(helper);
        placeConnector(helper, new BlockPos(5, 1, 5), Direction.SOUTH);
        helper.setBlock(new BlockPos(5, 1, 4), Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(new BlockPos(5, 1, 4));
        for (int i = 0; i < chest.getContainerSize(); i++) chest.setItem(i, new ItemStack(Items.DIRT, 64));
        network.getInput().insertItem(0, new ItemStack(Items.COBBLESTONE, 10), false);
        WoolGolem golem = spawnWoolGolem(helper, network);
        helper.runAfterDelay(200, () -> {
            helper.assertTrue(golem.getPhase() == WoolGolem.Phase.IDLE, "fase: " + golem.getPhase());
            helper.assertFalse(golem.isCarrying(), "está carregando");
            helper.assertTrue(network.getInput().getStackInSlot(0).getCount() == 10, "a entrada mudou");
            helper.succeed();
        });
    }

    /** Não cai e não é atacado: só o jogador fere o golem de lã. */
    @GameTest(template = EMPTY)
    public static void woolGolemOnlyHurtByPlayers(GameTestHelper helper) {
        floor(helper);
        WoolGolem golem = helper.spawn(ModEntities.WOOL_GOLEM.get(), new BlockPos(3, 3, 3));
        float health = golem.getHealth();
        helper.assertFalse(golem.hurt(helper.getLevel().damageSources().generic(), 4.0F), "levou dano comum");
        helper.assertFalse(golem.hurt(helper.getLevel().damageSources().fall(), 4.0F), "levou dano de queda");
        helper.assertTrue(golem.getHealth() == health, "perdeu vida");
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(golem.hurt(helper.getLevel().damageSources().playerAttack(player), 1.0F), "o jogador não conseguiu ferir");
        double y = golem.getY();
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(golem.getY() >= y - 0.01, "caiu: " + (y - golem.getY()));
            helper.succeed();
        });
    }

    /** Coração de Despertar em dois blocos de lã desperta um golem de lã (e é consumido). */
    @GameTest(template = EMPTY)
    public static void strawHatOnWoolMakesWoolGolem(GameTestHelper helper) {
        floor(helper);
        helper.setBlock(new BlockPos(3, 1, 3), Blocks.WHITE_WOOL);
        helper.setBlock(new BlockPos(3, 2, 3), Blocks.RED_WOOL);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack core = new ItemStack(ModItems.AWAKENING_CORE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, core);
        BlockPos top = helper.absolutePos(new BlockPos(3, 2, 3));
        core.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(top), Direction.UP, top, false)));
        helper.assertEntityPresent(ModEntities.WOOL_GOLEM.get());
        helper.assertTrue(core.isEmpty(), "Coração de Despertar não foi consumido");
        helper.assertBlockPresent(Blocks.AIR, new BlockPos(3, 2, 3));
        helper.succeed();
    }

    /** Batuta: modo rota + interface = entra na rede; modo altura = altura de cruzeiro da rede. */
    @GameTest(template = EMPTY)
    public static void batonSetsNetworkAndAltitude(GameTestHelper helper) {
        floor(helper);
        StorageInterfaceBlockEntity network = placeInterface(helper);
        WoolGolem golem = helper.spawn(ModEntities.WOOL_GOLEM.get(), new BlockPos(3, 2, 3));
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack baton = new ItemStack(ModItems.COMMAND_BATON.get());
        baton.set(ModDataComponents.SELECTED_GOLEM.get(), golem.getUUID());
        player.setItemInHand(InteractionHand.MAIN_HAND, baton);

        BlockPos interfacePos = network.getBlockPos();
        baton.getItem().onItemUseFirst(baton, new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(interfacePos), Direction.UP, interfacePos, false)));
        helper.assertTrue(interfacePos.equals(golem.getNetworkPos()), "o golem não entrou na rede");

        baton.set(ModDataComponents.BATON_MODE.get(), BatonMode.ALTITUDE.ordinal());
        BlockPos ground = helper.absolutePos(new BlockPos(5, 0, 5));
        baton.getItem().onItemUseFirst(baton, new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(ground), Direction.UP, ground, false)));
        helper.assertTrue(network.getCruiseY() == ground.getY() + 1, "altura de cruzeiro: " + network.getCruiseY());
        helper.succeed();
    }
}
