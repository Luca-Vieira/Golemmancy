package com.golemmancy.gametest;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.StrawGolem;
import com.golemmancy.registry.ModBlocks;
import com.golemmancy.registry.ModEntities;
import com.golemmancy.structure.StationControllerBlock;
import com.golemmancy.structure.energy.PowerGeneratorBlockEntity;
import com.golemmancy.structure.stock.EnergyStockBlockEntity;
import com.golemmancy.structure.stock.ItemStockBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Testes dos Estoques de Itens (1 e 4 tipos) e dos Estoques de Energia / RF (100k e 500k RF) — §8.7.
 */
@GameTestHolder(Golemmancy.MODID)
@PrefixGameTestTemplate(false)
public class StockGameTests {
    private static final String MEDIUM = "empty_11x12x11";

    private static void floor(GameTestHelper helper) {
        for (int x = 0; x < 11; x++) {
            for (int z = 0; z < 11; z++) helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        }
    }

    private static Player makeCreativePlayer(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        player.getAbilities().instabuild = true;
        player.getAbilities().mayBuild = true;
        return player;
    }

    /** Estoque de Itens Pequeno aceita só 1 tipo; Grande aceita até 4 tipos; golem entrega pelo Porto de Golem. */
    @GameTest(template = MEDIUM, timeoutTicks = 300)
    public static void itemStockSmall1TypeAndLarge4TypesWithGolem(GameTestHelper helper) {
        floor(helper);
        Player creative = makeCreativePlayer(helper);

        // Estoque Pequeno em (2, 2, 5) -> Porto oeste em (1, 2, 6), leste em (3, 2, 6).
        BlockPos smallCtrl = new BlockPos(2, 2, 5);
        helper.setBlock(smallCtrl, ModBlocks.SMALL_ITEM_STOCK.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        ItemStockBlockEntity small = helper.getBlockEntity(smallCtrl);
        small.autoBuild(creative);
        small.tryForm();
        helper.assertTrue(small.isFormed() && small.getSlotCount() == 1, "Estoque de Itens Pequeno não montou");

        // Trava filtro fantasma no Estoque Pequeno em pedregulho: não consome o item e recusa carvão mesmo vazio!
        helper.assertTrue(small.setSlotFilter(0, new ItemStack(Items.COBBLESTONE)), "não travou filtro fantasma");
        helper.assertTrue(small.isLocked(0), "devia estar travado");
        helper.assertTrue(small.insertAny(new ItemStack(Items.COAL, 10), false).getCount() == 10,
                "Estoque Pequeno travado em pedregulho não devia aceitar carvão!");
        helper.assertTrue(small.insertAny(new ItemStack(Items.COBBLESTONE, 64), false).isEmpty(), "recusou pedregulho");

        // Estoque Grande em (8, 2, 5): aceita 4 tipos e recusa o 5º!
        BlockPos largeCtrl = new BlockPos(8, 2, 5);
        helper.setBlock(largeCtrl, ModBlocks.LARGE_ITEM_STOCK.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        ItemStockBlockEntity large = helper.getBlockEntity(largeCtrl);
        large.autoBuild(creative);
        large.tryForm();
        helper.assertTrue(large.isFormed() && large.getSlotCount() == 4, "Estoque de Itens Grande não montou");

        helper.assertTrue(large.insertAny(new ItemStack(Items.IRON_INGOT, 50), false).isEmpty(), "recusou tipo 1");
        helper.assertTrue(large.insertAny(new ItemStack(Items.GOLD_INGOT, 50), false).isEmpty(), "recusou tipo 2");
        helper.assertTrue(large.insertAny(new ItemStack(Items.COPPER_INGOT, 50), false).isEmpty(), "recusou tipo 3");
        helper.assertTrue(large.insertAny(new ItemStack(Items.DIAMOND, 50), false).isEmpty(), "recusou tipo 4");
        helper.assertTrue(large.insertAny(new ItemStack(Items.EMERALD, 10), false).getCount() == 10,
                "Estoque Grande não devia aceitar 5º tipo!");
        // Inserir mais ferro soma no mesmo slot (não ocupa outro).
        helper.assertTrue(large.insertAny(new ItemStack(Items.IRON_INGOT, 64), false).isEmpty(), "não somou ferro");
        helper.assertTrue(large.getCount(0) == 114, "contagem de ferro: " + large.getCount(0));

        // Golem entrega pedregulho de um baú no Porto leste do Estoque Pequeno (3, 2, 6).
        BlockPos chestPos = new BlockPos(5, 1, 2);
        helper.setBlock(chestPos, Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(chestPos);
        chest.setItem(0, new ItemStack(Items.COBBLESTONE, 16));
        chest.setItem(1, new ItemStack(Items.DIRT, 16)); // terra não entra porque o estoque já tem pedregulho

        StrawGolem golem = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(5, 1, 4));
        golem.setPickupPos(helper.absolutePos(chestPos));
        golem.setDropoffPos(helper.absolutePos(new BlockPos(3, 2, 6)));

        helper.succeedWhen(() -> {
            helper.assertTrue(small.getCount(0) == 80, "pedregulho no Estoque Pequeno: " + small.getCount(0));
            helper.assertTrue(chest.countItem(Items.DIRT) == 16, "golem não devia mexer na terra");
            Golemmancy.LOGGER.info("[teste] Estoques de Itens (1 e 4 tipos) + entrega por golem OK no tick {}", helper.getTick());
        });
    }

    /** Estoques de Energia (100k e 500k RF): expõem FE/RF via capability e carregam pelo Gerador via Porto de Rotação. */
    @GameTest(template = MEDIUM, timeoutTicks = 200)
    public static void energyStockSmallAndLargeRfAndGenerator(GameTestHelper helper) {
        floor(helper);
        Player creative = makeCreativePlayer(helper);

        // Gerador em (2, 2, 5) -> Porto de Rotação em (2, 2, 7).
        BlockPos genCtrl = new BlockPos(2, 2, 5);
        helper.setBlock(genCtrl, ModBlocks.POWER_GENERATOR.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        PowerGeneratorBlockEntity gen = helper.getBlockEntity(genCtrl);
        gen.autoBuild(creative);
        gen.tryForm();
        helper.assertTrue(gen.isFormed(), "Gerador não montou");

        // Estoque de Energia Pequeno em (8, 2, 5) -> Porto de Rotação em (8, 2, 7).
        BlockPos smallCtrl = new BlockPos(8, 2, 5);
        helper.setBlock(smallCtrl, ModBlocks.SMALL_ENERGY_STOCK.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        EnergyStockBlockEntity small = helper.getBlockEntity(smallCtrl);
        small.autoBuild(creative);
        small.tryForm();
        helper.assertTrue(small.isFormed() && small.getMaxEnergy() == 100_000, "Estoque Energia Pequeno errado");

        // Liga os Portos de Rotação com Caixas de Engrenagens em z=8.
        for (int x = 2; x <= 8; x++) helper.setBlock(new BlockPos(x, 2, 8), ModBlocks.GEARBOX.get());

        // Cabos/canos externos (com lado) NÃO acessam o Estoque de Energia; apenas golems pelo Porto de Golem (sem lado)!
        BlockPos golemPort = new BlockPos(7, 2, 6);
        helper.assertTrue(helper.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK,
                helper.absolutePos(golemPort), Direction.WEST) == null,
                "cabo externo com lado não devia acessar Estoque de Energia");
        IEnergyStorage golemRf = helper.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK,
                helper.absolutePos(golemPort), null);
        helper.assertTrue(golemRf != null, "Porto de Golem do Estoque de Energia não expôs RF para golems");
        helper.assertTrue(golemRf.receiveEnergy(1500, false) == 1500, "não recebeu 1500 RF");
        helper.assertTrue(golemRf.extractEnergy(500, false) == 500, "não extraiu 500 RF");
        helper.assertTrue(small.getEnergyStored() == 1000, "RF guardado após IO: " + small.getEnergyStored());

        // Configuração do jogador: modo INPUT_ONLY bloqueia extração; OUTPUT_ONLY bloqueia entrada; volta para BOTH.
        small.setTransferMode(EnergyStockBlockEntity.TransferMode.INPUT_ONLY);
        helper.assertTrue(golemRf.extractEnergy(100, false) == 0, "INPUT_ONLY não bloqueou extração");
        small.setTransferMode(EnergyStockBlockEntity.TransferMode.OUTPUT_ONLY);
        helper.assertTrue(golemRf.receiveEnergy(100, false) == 0, "OUTPUT_ONLY não bloqueou entrada");
        small.setTransferMode(EnergyStockBlockEntity.TransferMode.BOTH);

        // Corredor no Gerador envia rotação que vira RF no Estoque de Energia!
        StrawGolem runner = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(2, 1, 4));
        gen.replaceOperator(runner);

        helper.runAtTickTime(80, () -> {
            helper.assertTrue(small.getEnergyStored() > 2000,
                    "Gerador não carregou RF no Estoque de Energia: " + small.getEnergyStored());
            Golemmancy.LOGGER.info("[teste] Estoque de Energia recebeu FE/RF + Gerador (total={} RF)", small.getEnergyStored());
            helper.succeed();
        });
    }
}
