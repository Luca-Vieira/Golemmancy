package com.golemmancy.gametest;

import java.util.EnumSet;
import java.util.Set;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.IronGolem;
import com.golemmancy.entity.StoneGolem;
import com.golemmancy.entity.StrawGolem;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.item.AwakeningCoreItem;
import com.golemmancy.registry.ModBlocks;
import com.golemmancy.registry.ModEntities;
import com.golemmancy.registry.ModFluids;
import com.golemmancy.registry.ModItems;
import com.golemmancy.structure.StationControllerBlock;
import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.assembler.GolemAssemblerBlockEntity;
import com.golemmancy.structure.miner.MinerBlockEntity;
import com.golemmancy.structure.upgrade.NetherUpgradeBlockEntity;
import com.golemmancy.structure.upgrade.StructureUpgradeBlockEntity;
import com.golemmancy.world.SpecialChunks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Testes da Etapa 10: Golems de Pedra e Ferro (despertar, atributos, 3 corações, Montadora),
 * Picaretas em 3 níveis, Mineradoras Inicial/Média/Avançada (chunk, limite 4/chunk, upgrades)
 * e Upgrade do Nether (2×2×2).
 */
@GameTestHolder(Golemmancy.MODID)
@PrefixGameTestTemplate(false)
public class MiningAndGolemsGameTests {
    private static final String MEDIUM = "empty_11x12x11";

    private static final Set<Item> NETHER_DROPS = Set.of(
            Items.QUARTZ, Items.GOLD_NUGGET, Items.GLOWSTONE_DUST,
            Items.MAGMA_CREAM, Items.NETHERRACK, Items.ANCIENT_DEBRIS
    );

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

    /** Golems de Pedra e Ferro: despertar por Coração, atributos, fogo, 3 corações e operação da Montadora. */
    @GameTest(template = MEDIUM)
    public static void stoneAndIronGolemsAttributesAndAssembler(GameTestHelper helper) {
        resetArena(helper);

        // Despertar mapeado em AwakeningCoreItem.
        helper.setBlock(new BlockPos(2, 1, 2), Blocks.STONE);
        helper.setBlock(new BlockPos(4, 1, 2), Blocks.IRON_BLOCK);
        helper.assertTrue(AwakeningCoreItem.advancedGolemFor(helper.getLevel(), helper.absolutePos(new BlockPos(2, 1, 2)))
                == ModEntities.STONE_GOLEM.get(), "Pedra devia despertar StoneGolem");
        helper.assertTrue(AwakeningCoreItem.advancedGolemFor(helper.getLevel(), helper.absolutePos(new BlockPos(4, 1, 2)))
                == ModEntities.IRON_GOLEM.get(), "Bloco de Ferro devia despertar IronGolem");

        StoneGolem stone = helper.spawn(ModEntities.STONE_GOLEM.get(), new BlockPos(3, 1, 5));
        helper.assertTrue(stone.fireImmune(), "Golem de Pedra devia ser imune ao fogo");
        helper.assertTrue(stone.getMaxHealth() == 30.0F, "Pedra devia ter 30 de vida");
        helper.assertTrue(stone.getArmorValue() == 4, "Pedra devia ter 4 de armadura");
        helper.assertTrue(stone.getMinerSpeedMultiplier() > 1.25F, "Pedra devia ter bônus de Mineradora");
        helper.assertTrue(stone.getRepairAmount(new ItemStack(Items.STONE_BRICKS)) >= 10.0F, "Pedra conserta com tijolo de pedra");

        IronGolem iron = helper.spawn(ModEntities.IRON_GOLEM.get(), new BlockPos(6, 1, 5));
        helper.assertTrue(iron.getMaxHealth() == 40.0F, "Ferro devia ter 40 de vida");
        helper.assertTrue(iron.getArmorValue() == 6, "Ferro devia ter 6 de armadura");
        helper.assertTrue(iron.getCoreSlotCount() == 3, "Ferro devia ter 3 encaixes de coração");
        helper.assertTrue(iron.getStationSpeedMultiplier() == 1.5F, "Ferro devia ter 1,5× em estruturas");
        helper.assertTrue(iron.getRepairAmount(new ItemStack(Items.IRON_BLOCK)) >= 30.0F, "Ferro conserta com bloco de ferro");

        // Confirma que os 3 encaixes de coração funcionam (ex.: 2 Baterias + 1 Placa de Armadura).
        iron.setPart(PartSlot.FIRST_CORE_INDEX, new ItemStack(ModItems.COPPER_BATTERY.get()));
        iron.setPart(PartSlot.FIRST_CORE_INDEX + 1, new ItemStack(ModItems.COPPER_BATTERY.get()));
        iron.setPart(PartSlot.FIRST_CORE_INDEX + 2, new ItemStack(ModItems.ARMOR_PLATE.get()));
        helper.assertTrue(iron.getMaxWind() == 30_000, "Ferro com 2 Baterias devia ter 30.000 de corda: " + iron.getMaxWind());
        helper.assertTrue(iron.getArmorValue() == 10, "Ferro (6) + Placa (4) = 10 armadura: " + iron.getArmorValue());

        // Montadora de Golems aceita Golem de Ferro (e recusa Pedra).
        helper.setBlock(new BlockPos(8, 2, 8), ModBlocks.GOLEM_ASSEMBLER.get());
        GolemAssemblerBlockEntity asm = helper.getBlockEntity(new BlockPos(8, 2, 8));
        helper.assertTrue(asm.canOperate(iron), "Montadora devia aceitar Golem de Ferro");
        helper.assertFalse(asm.canOperate(stone), "Montadora não devia aceitar Golem de Pedra");

        Golemmancy.LOGGER.info("[teste] Golems de Pedra e Ferro (despertar, 3 corações, atributos, Montadora) OK");
        helper.succeed();
    }

    /** Mineradora Inicial: recusa chunk sem minérios e sem picareta; em chunk ORE_RICH com Golem de Pedra gera minérios. */
    @GameTest(template = MEDIUM, timeoutTicks = 200)
    public static void basicMinerRespectsChunkPickaxeAndProducesOre(GameTestHelper helper) {
        resetArena(helper);
        Player creative = makeCreativePlayer(helper);

        BlockPos minerPos = new BlockPos(4, 2, 4);
        helper.setBlock(minerPos, ModBlocks.BASIC_MINER.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        MinerBlockEntity miner = helper.getBlockEntity(minerPos);
        miner.autoBuild(creative);
        miner.tryForm();
        helper.assertTrue(miner.isFormed(), "Mineradora Inicial não montou");

        ChunkPos chunk = new ChunkPos(helper.absolutePos(minerPos));
        // Começa com chunk SEM minérios e golem SEM picareta.
        SpecialChunks.setTestOverride(chunk, EnumSet.noneOf(SpecialChunks.Resource.class));

        StoneGolem op = helper.spawn(ModEntities.STONE_GOLEM.get(), new BlockPos(4, 1, 3));
        miner.replaceOperator(op);

        helper.runAtTickTime(25, () -> {
            helper.assertTrue(miner.getStatus() == StationStatus.WRONG_PART,
                    "Sem picareta devia avisar WRONG_PART, avisou: " + miner.getStatus());
            // Equipa Picareta de Pedra — agora o operador está válido, mas a chunk ainda não tem minérios!
            op.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.STONE_PICKAXE_PART.get()));
        });

        helper.runAtTickTime(65, () -> {
            helper.assertTrue(miner.getStatus() == StationStatus.WRONG_CHUNK,
                    "Chunk sem minérios devia avisar WRONG_CHUNK, avisou: " + miner.getStatus());
            // Libera chunk Rica em Minérios!
            SpecialChunks.setTestOverride(chunk, EnumSet.of(SpecialChunks.Resource.ORE_RICH));
        });

        helper.succeedWhen(() -> {
            int totalItems = 0;
            for (int i = 0; i < MinerBlockEntity.OUTPUT_COUNT; i++) {
                totalItems += miner.getOutputs().getStackInSlot(i).getCount();
            }
            helper.assertTrue(totalItems > 0, "Mineradora Inicial ainda não produziu minérios");
            SpecialChunks.clearTestOverride(chunk);
            Golemmancy.LOGGER.info("[teste] Mineradora Inicial respeitou picareta/chunk e produziu {} itens OK", totalItems);
        });
    }

    /** Mineradora Média recusa Picareta de Pedra, aceita Ferro e dobra produção com Upgrade de Líquidos (Suco). */
    @GameTest(template = MEDIUM, timeoutTicks = 200)
    public static void mediumMinerPickaxeTierAndJuiceDoubleOutput(GameTestHelper helper) {
        resetArena(helper);
        Player creative = makeCreativePlayer(helper);

        BlockPos minerPos = new BlockPos(4, 2, 4);
        helper.setBlock(minerPos, ModBlocks.MEDIUM_MINER.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        MinerBlockEntity miner = helper.getBlockEntity(minerPos);
        miner.autoBuild(creative);
        miner.tryForm();
        helper.assertTrue(miner.isFormed() && !miner.getUpgradePorts().isEmpty(), "Mineradora Média não montou");

        ChunkPos chunk = new ChunkPos(helper.absolutePos(minerPos));
        SpecialChunks.setTestOverride(chunk, EnumSet.of(SpecialChunks.Resource.ORE_RICH));

        // Encosta Upgrade de Líquidos com Suco no primeiro Porto de Upgrade livre.
        BlockPos upgAbs = null;
        for (BlockPos port : miner.getUpgradePorts()) {
            for (Direction d : Direction.values()) {
                BlockPos cand = port.relative(d);
                if (helper.getLevel().getBlockState(cand).isAir()) {
                    upgAbs = cand;
                    break;
                }
            }
            if (upgAbs != null) break;
        }
        helper.assertTrue(upgAbs != null, "sem espaço para Upgrade de Líquidos");
        helper.getLevel().setBlock(upgAbs, ModBlocks.FLUID_UPGRADE.get().defaultBlockState(), 3);
        StructureUpgradeBlockEntity fluidUpg = (StructureUpgradeBlockEntity) helper.getLevel().getBlockEntity(upgAbs);
        fluidUpg.getFluidTank().fill(new FluidStack(ModFluids.JUICE.get(), 1000), IFluidHandler.FluidAction.EXECUTE);
        miner.invalidateUpgrades();

        StoneGolem stone = helper.spawn(ModEntities.STONE_GOLEM.get(), new BlockPos(4, 1, 3));
        stone.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.STONE_PICKAXE_PART.get()));
        helper.assertFalse(miner.canOperate(stone), "Mineradora Média deve recusar Picareta de Pedra");

        stone.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.IRON_PICKAXE_PART.get()));
        helper.assertTrue(miner.canOperate(stone), "Mineradora Média deve aceitar Picareta de Ferro");
        miner.replaceOperator(stone);

        helper.succeedWhen(() -> {
            int totalItems = 0;
            for (int i = 0; i < MinerBlockEntity.OUTPUT_COUNT; i++) {
                totalItems += miner.getOutputs().getStackInSlot(i).getCount();
            }
            helper.assertTrue(totalItems >= 2, "Mineradora Média com Suco ainda não gerou drop dobrado");
            helper.assertTrue(fluidUpg.getFluidTank().getFluidAmount() <= 900,
                    "Suco devia ter sido consumido (100 mB): sobrou " + fluidUpg.getFluidTank().getFluidAmount());
            SpecialChunks.clearTestOverride(chunk);
            Golemmancy.LOGGER.info("[teste] Mineradora Média + Suco (2× drops = {}, Suco restante = {} mB) OK",
                    totalItems, fluidUpg.getFluidTank().getFluidAmount());
        });
    }

    /** Mineradora Avançada + Upgrade do Nether (2×2×2) extrai exclusivamente recursos do Nether. */
    @GameTest(template = MEDIUM, timeoutTicks = 220)
    public static void advancedMinerWithNetherUpgradeProducesNetherLoot(GameTestHelper helper) {
        resetArena(helper);
        Player creative = makeCreativePlayer(helper);

        // Mineradora Avançada (5×4×5) em (5,2,2) virada NORTE -> Porto de Upgrade traseiro em (5,2,6).
        BlockPos minerPos = new BlockPos(5, 2, 2);
        helper.setBlock(minerPos, ModBlocks.ADVANCED_MINER.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        MinerBlockEntity miner = helper.getBlockEntity(minerPos);
        miner.autoBuild(creative);
        miner.tryForm();
        helper.assertTrue(miner.isFormed(), "Mineradora Avançada não montou");

        // Encosta Upgrade do Nether (2×2×2) em (5,2,7).
        BlockPos netherPos = new BlockPos(5, 2, 7);
        helper.setBlock(netherPos, ModBlocks.NETHER_UPGRADE.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        NetherUpgradeBlockEntity nether = helper.getBlockEntity(netherPos);
        nether.autoBuild(creative);
        nether.tryForm();
        helper.assertTrue(nether.isFormed(), "Upgrade do Nether não montou");
        miner.invalidateUpgrades();
        helper.assertTrue(miner.isNetherMode(), "Mineradora Avançada devia estar em modo Nether");

        ChunkPos chunk = new ChunkPos(helper.absolutePos(minerPos));
        SpecialChunks.setTestOverride(chunk, EnumSet.of(SpecialChunks.Resource.ORE_RICH));

        // Recusa Picareta de Ferro; aceita Diamante.
        StrawGolem test = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(1, 1, 1));
        test.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.IRON_PICKAXE_PART.get()));
        helper.assertFalse(miner.canOperate(test), "Avançada deve recusar Picareta de Ferro");

        StoneGolem op = helper.spawn(ModEntities.STONE_GOLEM.get(), new BlockPos(5, 1, 1));
        op.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.DIAMOND_PICKAXE_PART.get()));
        miner.replaceOperator(op);

        helper.succeedWhen(() -> {
            ItemStack first = miner.getOutputs().getStackInSlot(0);
            helper.assertFalse(first.isEmpty(), "Mineradora Avançada (Nether) ainda não produziu item");
            helper.assertTrue(NETHER_DROPS.contains(first.getItem()),
                    "Esperava recurso do Nether, veio: " + first.getItem());
            SpecialChunks.clearTestOverride(chunk);
            Golemmancy.LOGGER.info("[teste] Mineradora Avançada + Upgrade do Nether extraiu {}× {} OK",
                    first.getCount(), first.getHoverName().getString());
        });
    }
}
