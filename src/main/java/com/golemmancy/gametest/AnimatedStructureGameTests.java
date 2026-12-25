package com.golemmancy.gametest;

import com.golemmancy.Golemmancy;
import com.golemmancy.registry.ModBlocks;
import com.golemmancy.structure.AnimatedModel;
import com.golemmancy.structure.MultiblockDefinition;
import com.golemmancy.structure.MultiblockDefinitions;
import com.golemmancy.structure.StationControllerBlock;
import com.golemmancy.structure.furnace.GreatFurnaceBlockEntity;
import com.golemmancy.structure.upgrade.CrankUpgradeBlockEntity;
import com.golemmancy.storage.ShelfBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Testes da integração GeckoLib nas estruturas multibloco ({@code animated_model}).
 */
@GameTestHolder(Golemmancy.MODID)
@PrefixGameTestTemplate(false)
public class AnimatedStructureGameTests {
    private static final String EMPTY = "empty_7x4x7";

    @GameTest(template = EMPTY)
    public static void greatFurnaceLoadsAndSyncsAnimatedModel(GameTestHelper helper) {
        MultiblockDefinition def = MultiblockDefinitions.forController(ModBlocks.GREAT_FURNACE.get());
        helper.assertTrue(def != null && def.animatedModel() != null,
                "Fornão deveria carregar animated_model do JSON");
        AnimatedModel expected = def.animatedModel();
        helper.assertTrue(expected.model().equals(ResourceLocation.fromNamespaceAndPath(Golemmancy.MODID, "great_furnace")),
                "ID do modelo animado inesperado: " + expected.model());
        helper.assertTrue(expected.scale() == 1.0F && expected.maxDistance() == 48,
                "Escala/distância inesperadas: " + expected);

        // Constrói o Fornão 3x3x3
        for (int x = 0; x < 7; x++) {
            for (int z = 0; z < 7; z++) helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        }
        for (int x = 2; x <= 4; x++) {
            for (int y = 1; y <= 3; y++) {
                for (int z = 3; z <= 5; z++) {
                    if (x == 3 && y == 2 && z == 4) continue;
                    helper.setBlock(new BlockPos(x, y, z), Blocks.BRICKS);
                }
            }
        }
        helper.setBlock(new BlockPos(2, 2, 4), ModBlocks.GOLEM_PORT.get());
        helper.setBlock(new BlockPos(4, 2, 4), ModBlocks.GOLEM_PORT.get());
        helper.setBlock(new BlockPos(3, 2, 5), ModBlocks.UPGRADE_PORT.get());
        BlockPos ctrlPos = new BlockPos(3, 2, 3);
        helper.setBlock(ctrlPos, ModBlocks.GREAT_FURNACE.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));

        GreatFurnaceBlockEntity furnace = helper.getBlockEntity(ctrlPos);
        helper.assertTrue(furnace.getAnimatedModel() == null, "Antes de montar, animatedModel deve ser nulo");

        furnace.tryForm();
        helper.assertTrue(furnace.isFormed(), "Fornão não montou");
        helper.assertTrue(expected.equals(furnace.getAnimatedModel()), "animatedModel não preenchido ao montar");

        // Sincronização cliente (updateTag) e round-trip NBT
        CompoundTag updateTag = furnace.getUpdateTag(helper.getLevel().registryAccess());
        helper.assertTrue(updateTag.contains("AnimatedModel"), "getUpdateTag deveria incluir AnimatedModel");
        AnimatedModel loaded = AnimatedModel.load(updateTag.getCompound("AnimatedModel"));
        helper.assertTrue(expected.equals(loaded), "AnimatedModel após NBT não confere: " + loaded);

        // Desmonta e confere limpeza
        furnace.unform(null);
        helper.assertTrue(!furnace.isFormed() && furnace.getAnimatedModel() == null,
                "Ao desmontar, animatedModel deve voltar a nulo");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void crankUpgradeLoadsAnimatedModel(GameTestHelper helper) {
        MultiblockDefinition def = MultiblockDefinitions.forController(ModBlocks.CRANK_UPGRADE.get());
        helper.assertTrue(def != null && !def.hasFormedModel() && def.animatedModel() != null,
                "Manivela deveria ter formed_model=false e animated_model ativo");
        helper.assertTrue(def.animatedModel().model()
                        .equals(ResourceLocation.fromNamespaceAndPath(Golemmancy.MODID, "crank_upgrade")),
                "Modelo da Manivela inesperado: " + def.animatedModel().model());

        // Constrói Manivela 2x2x2
        for (int x = 2; x <= 3; x++) {
            for (int z = 2; z <= 3; z++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.COBBLESTONE);
                helper.setBlock(new BlockPos(x, 2, z), Blocks.OAK_PLANKS);
            }
        }
        BlockPos ctrlPos = new BlockPos(2, 2, 2);
        helper.setBlock(ctrlPos, ModBlocks.CRANK_UPGRADE.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));

        CrankUpgradeBlockEntity crank = helper.getBlockEntity(ctrlPos);
        crank.tryForm();
        helper.assertTrue(crank.isFormed(), "Manivela não montou");
        helper.assertTrue(def.animatedModel().equals(crank.getAnimatedModel()),
                "Manivela não ativou animatedModel");
        helper.assertTrue(!helper.getBlockState(ctrlPos).getValue(StationControllerBlock.HIDDEN),
                "Manivela sem formed_model não deve ficar HIDDEN");

        crank.unform(null);
        helper.assertTrue(crank.getAnimatedModel() == null, "Manivela desmontada deve limpar animatedModel");
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void structureWithoutAnimatedModelStillWorks(GameTestHelper helper) {
        MultiblockDefinition def = MultiblockDefinitions.forController(ModBlocks.SHELF.get());
        helper.assertTrue(def != null && def.animatedModel() == null,
                "Prateleiras não devem ter animated_model");

        // Constrói Prateleiras (parede 3x3 de estantes, porto embaixo, controlador no meio)
        for (int x = 2; x <= 4; x++) {
            for (int y = 1; y <= 3; y++) {
                helper.setBlock(new BlockPos(x, y, 3), Blocks.BOOKSHELF);
            }
        }
        helper.setBlock(new BlockPos(3, 1, 3), ModBlocks.GOLEM_PORT.get());
        BlockPos ctrlPos = new BlockPos(3, 2, 3);
        helper.setBlock(ctrlPos, ModBlocks.SHELF.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));

        ShelfBlockEntity shelf = helper.getBlockEntity(ctrlPos);
        shelf.tryForm();
        helper.assertTrue(shelf.isFormed(), "Prateleiras não montaram");
        helper.assertTrue(shelf.getAnimatedModel() == null, "Prateleiras devem manter animatedModel nulo");
        CompoundTag updateTag = shelf.getUpdateTag(helper.getLevel().registryAccess());
        helper.assertTrue(!updateTag.contains("AnimatedModel"), "Estrutura sem animação não deve enviar AnimatedModel");
        shelf.unform(null);
        helper.succeed();
    }

    @GameTest(template = EMPTY)
    public static void waveOneAnimatedStructuresLoadAndCacheBounds(GameTestHelper helper) {
        net.minecraft.world.level.block.Block[] animatedControllers = {
                ModBlocks.POWER_GENERATOR.get(),
                ModBlocks.CHARGING_STATION.get(),
                ModBlocks.JUICE_PUMP.get(),
                ModBlocks.WATER_PUMP.get(),
                ModBlocks.LAVA_PUMP.get(),
                ModBlocks.JUICER.get(),
                ModBlocks.DECANTER.get(),
                ModBlocks.GOLEM_ASSEMBLER.get(),
                ModBlocks.BASIC_MINER.get(),
                ModBlocks.WOOD_PROCESSOR.get()
        };
        for (net.minecraft.world.level.block.Block block : animatedControllers) {
            MultiblockDefinition def = MultiblockDefinitions.forController(block);
            helper.assertTrue(def != null, "Definição ausente para " + block);
            helper.assertTrue(def.hasFormedModel(), "Faltou formed_model em " + def.id());
            helper.assertTrue(def.animatedModel() != null, "Faltou animated_model em " + def.id());
        }

        // Confere cache de AABB e cache temporal de oclusão no Fornão montado.
        for (int x = 2; x <= 4; x++) {
            for (int y = 1; y <= 3; y++) {
                for (int z = 3; z <= 5; z++) {
                    if (x == 3 && y == 2 && z == 4) continue;
                    helper.setBlock(new BlockPos(x, y, z), Blocks.BRICKS);
                }
            }
        }
        helper.setBlock(new BlockPos(2, 2, 4), ModBlocks.GOLEM_PORT.get());
        helper.setBlock(new BlockPos(4, 2, 4), ModBlocks.GOLEM_PORT.get());
        helper.setBlock(new BlockPos(3, 2, 5), ModBlocks.UPGRADE_PORT.get());
        BlockPos ctrlPos = new BlockPos(3, 2, 3);
        helper.setBlock(ctrlPos, ModBlocks.GREAT_FURNACE.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        GreatFurnaceBlockEntity furnace = helper.getBlockEntity(ctrlPos);
        furnace.tryForm();
        helper.assertTrue(furnace.isFormed(), "Fornão não montou");

        net.minecraft.world.phys.AABB box1 = furnace.getCachedAnimatedRenderBox();
        net.minecraft.world.phys.AABB box2 = furnace.getCachedAnimatedRenderBox();
        helper.assertTrue(box1 == box2, "getCachedAnimatedRenderBox deve devolver a mesma instância em cache");
        helper.assertTrue(box1.getXsize() >= 3.0 && box1.getZsize() >= 3.0, "Caixa de frustum culling pequena demais: " + box1);

        int[] calls = {0};
        boolean first = furnace.checkOrUpdateOccluded(100L, 20.0, 5.0, 20.0, () -> { calls[0]++; return true; });
        boolean second = furnace.checkOrUpdateOccluded(101L, 20.1, 5.0, 20.0, () -> { calls[0]++; return false; });
        boolean moved = furnace.checkOrUpdateOccluded(101L, 25.0, 5.0, 20.0, () -> { calls[0]++; return false; });
        helper.assertTrue(first && second, "Resultado de oclusão deveria ficar em cache sem mover a câmera");
        helper.assertTrue(!moved && calls[0] == 2, "Mover a câmera > 1,5 bloco deve recalcular a oclusão (calls=" + calls[0] + ")");

        furnace.unform(null);
        helper.succeed();
    }
}
