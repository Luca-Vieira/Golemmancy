package com.golemmancy.gametest;

import java.util.List;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.StrawGolem;
import com.golemmancy.entity.WoolGolem;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.registry.ModBlocks;
import com.golemmancy.registry.ModEntities;
import com.golemmancy.registry.ModItems;
import com.golemmancy.structure.ControllerPlacement;
import com.golemmancy.structure.MultiblockDefinition;
import com.golemmancy.structure.StationControllerBlock;
import com.golemmancy.structure.StationControllerBlockEntity;
import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.miner.MinerBlockEntity;
import com.golemmancy.structure.station.GenericStationBlock;
import com.golemmancy.structure.station.GenericStationBlockEntity;
import com.golemmancy.structure.upgrade.CrankUpgradeBlockEntity;
import com.golemmancy.structure.upgrade.NetherUpgradeBlockEntity;
import com.golemmancy.structure.upgrade.StructureUpgradeBlock;
import com.golemmancy.world.SpecialChunks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredBlock;

/**
 * Testes das 24 estruturas multibloco restantes (§8.3, §8.7 e §9.1) e dos 3 upgrades em bloco único (D103).
 */
@GameTestHolder(Golemmancy.MODID)
@PrefixGameTestTemplate(false)
public class StructuresGameTests {
    private static final String MEDIUM = "empty_11x12x11";

    private static void resetArena(GameTestHelper helper) {
        for (int x = 0; x < 11; x++) {
            for (int z = 0; z < 11; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
                for (int y = 1; y <= 7; y++) {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.AIR);
                }
            }
        }
    }

    private static Player makeCreativePlayer(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        player.getAbilities().instabuild = true;
        player.getAbilities().mayBuild = true;
        return player;
    }

    /** Todas as 24 estruturas genéricas possuem definição válida, constroem com autoBuild, montam e desmontam. */
    @GameTest(template = MEDIUM)
    public static void all24GenericMultiblocksAutoBuildAndForm(GameTestHelper helper) {
        Player creative = makeCreativePlayer(helper);
        int tested = 0;

        for (DeferredBlock<GenericStationBlock> holder : ModBlocks.GENERIC_STATIONS) {
            resetArena(helper);
            GenericStationBlock block = holder.get();
            List<MultiblockDefinition.Entry> shape = ControllerPlacement.shapeFor(helper.getLevel(), block);
            helper.assertTrue(shape != null && !shape.isEmpty(), "sem definição multibloco para " + holder.getId());

            BlockPos relCtrl = new BlockPos(5, 1 + ControllerPlacement.layersBelow(shape), 3);

            helper.setBlock(relCtrl, block.defaultBlockState().setValue(StationControllerBlock.FACING, Direction.NORTH));
            GenericStationBlockEntity station = helper.getBlockEntity(relCtrl);
            var buildMsg = station.autoBuild(creative);
            var formMsg = station.tryForm();
            helper.assertTrue(station.isFormed(), "não montou via autoBuild: " + holder.getId()
                    + " (build=" + (buildMsg == null ? "null" : buildMsg.getString())
                    + ", form=" + formMsg.getString() + ", relCtrl=" + relCtrl + ")");

            // Desmonta e confirma que limpou sem erro.
            station.unform(null);
            helper.assertFalse(station.isFormed(), "não desmontou: " + holder.getId());
            tested++;
        }

        helper.assertTrue(tested == ModBlocks.GENERIC_STATIONS.size() && tested == 10,
                "esperava 10 estruturas genéricas, testou " + tested);
        Golemmancy.LOGGER.info("[teste] todas as {} estruturas multibloco genéricas montaram e desmontaram OK", tested);
        helper.succeed();
    }

    /** Upgrades de bloco único e multibloco 2×2 detectam os Portos de Upgrade (inclusive compartilhamento entre 2 estruturas). */
    @GameTest(template = MEDIUM)
    public static void upgradesAttachToUpgradePortsSingleAndShared(GameTestHelper helper) {
        resetArena(helper);
        Player creative = makeCreativePlayer(helper);

        // Monta uma Mesa Avançada virada para o norte: controlador em (3,2,3), 3 Portos de Upgrade em (2..4, 2, 5).
        BlockPos tableCtrl = new BlockPos(3, 2, 3);
        helper.setBlock(tableCtrl, ModBlocks.ADVANCED_TABLE.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        StationControllerBlockEntity table = helper.getBlockEntity(tableCtrl);
        table.autoBuild(creative);
        table.tryForm();
        helper.assertTrue(table.isFormed() && table.getUpgradePorts().size() == 3, "Mesa Avançada não montou com 3 upgrades");

        // Monta um Fornão virado para o sul atrás da Mesa Avançada, deixando o Porto de Upgrade dele em (3,2,7):
        // entre (3,2,5) e (3,2,7) fica (3,2,6) tocando os dois Portos de Upgrade!
        BlockPos furnaceCtrl = new BlockPos(3, 2, 9);
        helper.setBlock(furnaceCtrl, ModBlocks.GREAT_FURNACE.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.SOUTH));
        StationControllerBlockEntity furnace = helper.getBlockEntity(furnaceCtrl);
        furnace.autoBuild(creative);
        furnace.tryForm();
        helper.assertTrue(furnace.isFormed() && furnace.getUpgradePorts().size() == 1, "Fornão não montou com 1 upgrade");

        // 1. Upgrade solto no canto -> 0 estruturas ligadas.
        BlockPos loose = new BlockPos(9, 2, 9);
        helper.setBlock(loose, ModBlocks.COMBUSTION_UPGRADE.get());
        helper.assertTrue(StructureUpgradeBlock.findAttachedStations(helper.getLevel(), helper.absolutePos(loose)).isEmpty(),
                "upgrade solto não devia detectar nenhuma estrutura");

        // 2. Upgrade de Energia encostado em (2,2,6), tocando apenas o Porto de Upgrade (2,2,5) da Mesa Avançada.
        BlockPos energyPos = new BlockPos(2, 2, 6);
        helper.setBlock(energyPos, ModBlocks.ENERGY_UPGRADE.get());
        List<StationControllerBlockEntity> one = StructureUpgradeBlock.findAttachedStations(
                helper.getLevel(), helper.absolutePos(energyPos));
        helper.assertTrue(one.size() == 1 && one.getFirst() == table,
                "Upgrade de Energia devia ligar só na Mesa Avançada: " + one.size());

        // 3. Upgrade de Líquidos em (3,2,6), entre o Porto de Upgrade da Mesa (3,2,5) e do Fornão (3,2,7) -> 2 estruturas!
        BlockPos sharedPos = new BlockPos(3, 2, 6);
        helper.setBlock(sharedPos, ModBlocks.FLUID_UPGRADE.get());
        List<StationControllerBlockEntity> two = StructureUpgradeBlock.findAttachedStations(
                helper.getLevel(), helper.absolutePos(sharedPos));
        helper.assertTrue(two.size() == 2, "upgrade compartilhado devia detectar 2 estruturas, achou " + two.size());

        // 4. Upgrade de Manivela (2×2×2) encostado na face leste do Porto de Upgrade (4,2,5) da Mesa Avançada:
        // controlador em (5,2,5) virado para o NORTE ocupa x=5..6, z=5..6 (espaço totalmente livre).
        BlockPos crankCtrl = new BlockPos(5, 2, 5);
        helper.setBlock(crankCtrl, ModBlocks.CRANK_UPGRADE.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        CrankUpgradeBlockEntity crank = helper.getBlockEntity(crankCtrl);
        crank.autoBuild(creative);
        var crankMsg = crank.tryForm();
        helper.assertTrue(crank.isFormed(), "Upgrade de Manivela 2×2 não montou: " + crankMsg.getString());
        helper.assertTrue(crank.getAttachedCount() == 1,
                "Manivela devia detectar a Mesa Avançada pelo Porto de Upgrade: " + crank.getAttachedCount());

        // Confere que a Manivela aceita golem terrestre e recusa golem de lã.
        StrawGolem straw = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(8, 1, 2));
        WoolGolem wool = helper.spawn(ModEntities.WOOL_GOLEM.get(), new BlockPos(9, 2, 2));
        helper.assertTrue(crank.canOperate(straw), "Manivela devia aceitar Golem de Palha");
        helper.assertFalse(crank.canOperate(wool), "Manivela não devia aceitar Golem de Lã");

        Golemmancy.LOGGER.info("[teste] upgrades acoplados OK (1 estrutura, 2 compartilhadas e Manivela 2×2)");
        helper.succeed();
    }

    /** Estações com operador (Bomba de Suco) vs sem operador (Estoque de Itens) + Upgrade do Nether na Mineradora Avançada. */
    @GameTest(template = MEDIUM, timeoutTicks = 120)
    public static void operatorRulesAndNetherUpgradeOnAdvancedMiner(GameTestHelper helper) {
        resetArena(helper);
        Player creative = makeCreativePlayer(helper);

        // Mineradora Avançada (5×4×5) com controlador em (5,2,2) virado para o norte:
        // Portos de Upgrade nas laterais (3,2,5), (7,2,5) e traseira (5,2,6).
        BlockPos minerCtrl = new BlockPos(5, 2, 2);
        helper.setBlock(minerCtrl, ModBlocks.ADVANCED_MINER.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        MinerBlockEntity miner = helper.getBlockEntity(minerCtrl);
        miner.autoBuild(creative);
        miner.tryForm();
        helper.assertTrue(miner.isFormed(), "Mineradora Avançada não montou");
        helper.assertTrue(miner.getUpgradePorts().size() == 3, "Mineradora Avançada devia ter 3 Portos de Upgrade");

        // Encosta o Upgrade do Nether (2×2×2) no Porto de Upgrade traseiro (5,2,6).
        BlockPos netherCtrl = new BlockPos(5, 2, 7);
        helper.setBlock(netherCtrl, ModBlocks.NETHER_UPGRADE.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        NetherUpgradeBlockEntity nether = helper.getBlockEntity(netherCtrl);
        nether.autoBuild(creative);
        nether.tryForm();
        helper.assertTrue(nether.isFormed(), "Upgrade do Nether 2×2 não montou");
        helper.assertTrue(nether.getAttachedStationCount() == 1,
                "Upgrade do Nether devia detectar a Mineradora Avançada: " + nether.getAttachedStationCount());
        miner.invalidateUpgrades();
        helper.assertTrue(miner.isNetherMode(), "Mineradora Avançada devia entrar em modo Nether");

        // Atribui operador com Picareta de Diamante e marca a chunk como Rica em Minérios.
        ChunkPos chunk = new ChunkPos(helper.absolutePos(minerCtrl));
        SpecialChunks.setTestOverride(chunk, java.util.EnumSet.of(SpecialChunks.Resource.ORE_RICH));
        StrawGolem op = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(5, 1, 1));
        op.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.DIAMOND_PICKAXE_PART.get()));
        miner.replaceOperator(op);

        helper.runAtTickTime(50, () -> {
            SpecialChunks.clearTestOverride(chunk);
            helper.assertTrue(miner.getStatus() == StationStatus.WORKING,
                    "Mineradora Avançada com operador e picareta devia estar WORKING: " + miner.getStatus());
            helper.assertTrue(nether.getStatus() == StationStatus.READY,
                    "Upgrade do Nether (sem operador) devia estar READY: " + nether.getStatus());
            Golemmancy.LOGGER.info("[teste] Mineradora Avançada + Upgrade do Nether 2×2 OK");
            helper.succeed();
        });
    }
}
