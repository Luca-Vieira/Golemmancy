package com.golemmancy.gametest;

import java.util.EnumSet;
import java.util.List;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.CopperGolem;
import com.golemmancy.entity.StrawGolem;
import com.golemmancy.entity.part.PartSlot;
import com.golemmancy.registry.ModBlocks;
import com.golemmancy.registry.ModEntities;
import com.golemmancy.registry.ModFluids;
import com.golemmancy.registry.ModItems;
import com.golemmancy.structure.StationControllerBlock;
import com.golemmancy.structure.StationStatus;
import com.golemmancy.structure.energy.ChargingStationBlockEntity;
import com.golemmancy.structure.fluid.FluidPumpBlockEntity;
import com.golemmancy.structure.fluid.FluidStockBlockEntity;
import com.golemmancy.world.SpecialChunks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Testes da Etapa 9A: Golem de Cobre, Chunks Especiais + Detector, fluido Suco, Chave Inglesa,
 * Tanque de Líquido, Bombas de Líquidos e Estoques de Líquidos.
 */
@GameTestHolder(Golemmancy.MODID)
@PrefixGameTestTemplate(false)
public class FluidAndCopperGameTests {
    private static final String SMALL = "empty_7x4x7";
    private static final String MEDIUM = "empty_11x12x11";

    private static void floor(GameTestHelper helper, int size) {
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
        }
    }

    private static Player makeCreativePlayer(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.CREATIVE);
        player.getAbilities().instabuild = true;
        player.getAbilities().mayBuild = true;
        return player;
    }

    /** Coração de Despertar sobre 2 blocos de cobre desperta o Golem de Cobre; atributos, conserto e NBT de fluido funcionam. */
    @GameTest(template = SMALL, timeoutTicks = 250)
    public static void copperGolemAwakeningStatsRepairAndFluidNbt(GameTestHelper helper) {
        floor(helper, 7);
        BlockPos bottom = new BlockPos(3, 1, 3);
        BlockPos top = new BlockPos(3, 2, 3);
        helper.setBlock(bottom, Blocks.COPPER_BLOCK);
        helper.setBlock(top, Blocks.COPPER_BLOCK);

        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack core = new ItemStack(ModItems.AWAKENING_CORE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, core);
        BlockPos absTop = helper.absolutePos(top);
        core.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(absTop), Direction.UP, absTop, false)));

        List<CopperGolem> woken = helper.getLevel().getEntitiesOfClass(CopperGolem.class,
                new AABB(helper.absolutePos(bottom)).inflate(1.5));
        helper.assertTrue(woken.size() == 1, "Golem de Cobre não despertou");
        helper.assertTrue(core.isEmpty(), "Coração de Despertar não foi consumido");

        CopperGolem copper = woken.getFirst();
        helper.assertTrue(copper.getMaxHealth() == 18.0F, "vida máx.: " + copper.getMaxHealth());
        helper.assertTrue(copper.getMaxWind() == 15000, "corda máx.: " + copper.getMaxWind());
        helper.assertTrue(copper.getFluidCapacity() == 8000, "tanque máx.: " + copper.getFluidCapacity());
        helper.assertTrue(copper.getRepairAmount(new ItemStack(Items.COPPER_INGOT)) == 6.0F, "conserto cobre errado");
        helper.assertTrue(ChargingStationBlockEntity.isRepairIngredient(new ItemStack(Items.COPPER_INGOT)),
                "Estação de Carregamento não aceitou lingote de cobre");

        // Fluido carregado sobrevive a gravar e carregar do NBT.
        copper.setCarriedFluid(new FluidStack(ModFluids.JUICE.get(), 3500));
        CompoundTag tag = new CompoundTag();
        copper.addAdditionalSaveData(tag);
        CopperGolem copy = helper.spawn(ModEntities.COPPER_GOLEM.get(), new BlockPos(1, 1, 1));
        copy.readAdditionalSaveData(tag);
        helper.assertTrue(copy.getCarriedFluid().is(ModFluids.JUICE.get()) && copy.getCarriedFluid().getAmount() == 3500,
                "fluido no NBT: " + copy.getCarriedFluid());

        Golemmancy.LOGGER.info("[teste] Golem de Cobre despertado + NBT de fluido OK");
        helper.succeed();
    }

    /** Bomba de Suco exige chunk com Suco, Chave Inglesa e respeita o limite de 1 por chunk; Cobre produz mais rápido. */
    @GameTest(template = MEDIUM, timeoutTicks = 250)
    public static void juicePumpChunkRulesWrenchAndCopperBonus(GameTestHelper helper) {
        floor(helper, 11);
        Player creative = makeCreativePlayer(helper);

        BlockPos ctrlA = new BlockPos(3, 2, 3);
        ChunkPos chunk = new ChunkPos(helper.absolutePos(ctrlA));
        // Começa com a chunk SEM Suco para conferir o bloqueio.
        SpecialChunks.setTestOverride(chunk, EnumSet.noneOf(SpecialChunks.Resource.class));

        helper.setBlock(ctrlA, ModBlocks.JUICE_PUMP.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        FluidPumpBlockEntity pump = helper.getBlockEntity(ctrlA);
        pump.autoBuild(creative);
        pump.tryForm();
        helper.assertTrue(pump.isFormed(), "Bomba de Suco não montou");

        CopperGolem op = helper.spawn(ModEntities.COPPER_GOLEM.get(), new BlockPos(3, 1, 2));
        pump.replaceOperator(op);

        // Tick 25: sem Chave Inglesa -> WRONG_PART.
        helper.runAtTickTime(25, () -> {
            helper.assertTrue(pump.getStatus() == StationStatus.WRONG_PART,
                    "sem Chave Inglesa devia ser WRONG_PART: " + pump.getStatus());
            op.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.WRENCH.get()));
        });

        // Tick 70: com Chave Inglesa, mas chunk sem Suco -> WRONG_CHUNK e tanque vazio.
        helper.runAtTickTime(70, () -> {
            helper.assertTrue(pump.getStatus() == StationStatus.WRONG_CHUNK,
                    "sem Suco na chunk devia ser WRONG_CHUNK: " + pump.getStatus());
            helper.assertTrue(pump.getTank().isEmpty(), "gerou Suco em chunk sem Suco!");
            // Agora libera Suco nesta chunk!
            SpecialChunks.setTestOverride(chunk, EnumSet.of(SpecialChunks.Resource.JUICE));
        });

        // Tick 160: já deve ter produzido Suco (Cobre gera 250 mB/s).
        helper.runAtTickTime(160, () -> {
            helper.assertTrue(pump.getStatus() == StationStatus.WORKING, "status com Suco: " + pump.getStatus());
            helper.assertTrue(pump.getTank().getFluid().is(ModFluids.JUICE.get()), "fluido errado");
            helper.assertTrue(pump.getTank().getFluidAmount() >= 500,
                    "pouco Suco gerado: " + pump.getTank().getFluidAmount());

            // Testa o limite de 1 Bomba de Suco por chunk: monta uma segunda na MESMA chunk.
            BlockPos ctrlB = new BlockPos(7, 2, 3);
            if (new ChunkPos(helper.absolutePos(ctrlB)).equals(chunk)) {
                helper.setBlock(ctrlB, ModBlocks.JUICE_PUMP.get().defaultBlockState()
                        .setValue(StationControllerBlock.FACING, Direction.NORTH));
                FluidPumpBlockEntity pumpB = helper.getBlockEntity(ctrlB);
                pumpB.autoBuild(creative);
                pumpB.tryForm();
                StrawGolem opB = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(7, 1, 2));
                opB.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.WRENCH.get()));
                pumpB.replaceOperator(opB);
                helper.runAfterDelay(50, () -> {
                    helper.assertTrue(pumpB.getStatus() == StationStatus.CHUNK_LIMIT,
                            "2ª Bomba de Suco na mesma chunk devia acusar CHUNK_LIMIT: " + pumpB.getStatus());
                    SpecialChunks.clearTestOverride(chunk);
                    Golemmancy.LOGGER.info("[teste] Bomba de Suco respeitou Chave Inglesa, chunk e limite 1/chunk ({} mB)",
                            pump.getTank().getFluidAmount());
                    helper.succeed();
                });
            } else {
                SpecialChunks.clearTestOverride(chunk);
                Golemmancy.LOGGER.info("[teste] Bomba de Suco gerou {} mB de Suco (Cobre + Chave Inglesa)",
                        pump.getTank().getFluidAmount());
                helper.succeed();
            }
        });
    }

    /** Bomba d'Água funciona em qualquer chunk; Bomba de Lava exige chunk com Lava. */
    @GameTest(template = MEDIUM, timeoutTicks = 140)
    public static void waterPumpWorksAnywhereAndLavaRequiresLavaChunk(GameTestHelper helper) {
        floor(helper, 11);
        Player creative = makeCreativePlayer(helper);

        BlockPos waterCtrl = new BlockPos(2, 2, 4);
        BlockPos lavaCtrl = new BlockPos(8, 2, 4);
        ChunkPos waterChunk = new ChunkPos(helper.absolutePos(waterCtrl));
        ChunkPos lavaChunk = new ChunkPos(helper.absolutePos(lavaCtrl));
        SpecialChunks.setTestOverride(waterChunk, EnumSet.noneOf(SpecialChunks.Resource.class));
        SpecialChunks.setTestOverride(lavaChunk, EnumSet.of(SpecialChunks.Resource.LAVA));

        helper.setBlock(waterCtrl, ModBlocks.WATER_PUMP.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        FluidPumpBlockEntity waterPump = helper.getBlockEntity(waterCtrl);
        waterPump.autoBuild(creative);
        waterPump.tryForm();
        StrawGolem opW = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(2, 1, 3));
        opW.setPart(com.golemmancy.entity.part.PartSlot.ARMS_INDEX, new net.minecraft.world.item.ItemStack(com.golemmancy.registry.ModItems.WRENCH.get()));
        waterPump.replaceOperator(opW);

        helper.setBlock(lavaCtrl, ModBlocks.LAVA_PUMP.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        FluidPumpBlockEntity lavaPump = helper.getBlockEntity(lavaCtrl);
        lavaPump.autoBuild(creative);
        lavaPump.tryForm();
        CopperGolem opL = helper.spawn(ModEntities.COPPER_GOLEM.get(), new BlockPos(8, 1, 3));
        opL.setPart(com.golemmancy.entity.part.PartSlot.ARMS_INDEX, new net.minecraft.world.item.ItemStack(com.golemmancy.registry.ModItems.WRENCH.get()));
        lavaPump.replaceOperator(opL);

        helper.runAtTickTime(80, () -> {
            SpecialChunks.clearTestOverride(waterChunk);
            SpecialChunks.clearTestOverride(lavaChunk);
            helper.assertTrue(waterPump.getTank().getFluid().is(Fluids.WATER) && waterPump.getTank().getFluidAmount() >= 500,
                    "Bomba d'Água não gerou água: " + waterPump.getTank().getFluidAmount());
            helper.assertTrue(lavaPump.getTank().getFluid().is(Fluids.LAVA) && lavaPump.getTank().getFluidAmount() >= 250,
                    "Bomba de Lava não gerou lava: " + lavaPump.getTank().getFluidAmount());
            Golemmancy.LOGGER.info("[teste] Bombas d'Água ({} mB) e Lava ({} mB) OK",
                    waterPump.getTank().getFluidAmount(), lavaPump.getTank().getFluidAmount());
            helper.succeed();
        });
    }

    /** Linha completa de líquidos: Golem de Cobre com Tanque de Líquido leva Suco da Bomba para o Estoque de Líquidos Grande. */
    @GameTest(template = MEDIUM, timeoutTicks = 400)
    public static void fluidCarrierGolemTransfersJuiceToFluidStock(GameTestHelper helper) {
        floor(helper, 11);
        Player creative = makeCreativePlayer(helper);

        // Bomba de Suco em (2, 2, 5) -> Porto de Golem fica em (1, 2, 6).
        BlockPos pumpCtrl = new BlockPos(2, 2, 5);
        BlockPos pumpPort = new BlockPos(1, 2, 6);
        ChunkPos chunk = new ChunkPos(helper.absolutePos(pumpCtrl));
        SpecialChunks.setTestOverride(chunk, EnumSet.of(SpecialChunks.Resource.JUICE));

        helper.setBlock(pumpCtrl, ModBlocks.JUICE_PUMP.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        FluidPumpBlockEntity pump = helper.getBlockEntity(pumpCtrl);
        pump.autoBuild(creative);
        pump.tryForm();
        // Pré-abastece o tanque da bomba com 3.000 mB de Suco (e testa também extração real).
        pump.getTank().fill(new FluidStack(ModFluids.JUICE.get(), 3000), IFluidHandler.FluidAction.EXECUTE);

        // Estoque de Líquidos Grande em (8, 2, 5) -> Porto de Golem oeste fica em (7, 2, 6).
        BlockPos stockCtrl = new BlockPos(8, 2, 5);
        BlockPos stockPort = new BlockPos(7, 2, 6);
        helper.setBlock(stockCtrl, ModBlocks.LARGE_FLUID_STOCK.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        FluidStockBlockEntity stock = helper.getBlockEntity(stockCtrl);
        stock.autoBuild(creative);
        stock.tryForm();
        helper.assertTrue(stock.isFormed() && stock.getTankCount() == 4, "Estoque de Líquidos Grande não montou");

        // Coloca 1.000 mB de Água no tanque 0 do Estoque para provar que o Suco vai para o tanque 1 sem misturar!
        stock.getPortFluidHandler().fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE);

        // Golem de Cobre com Tanque de Líquido leva do Porto da Bomba para o Porto do Estoque.
        CopperGolem carrier = helper.spawn(ModEntities.COPPER_GOLEM.get(), new BlockPos(4, 1, 3));
        carrier.setPart(PartSlot.ARMS_INDEX, new ItemStack(ModItems.FLUID_TANK_PART.get()));
        carrier.setPickupPos(helper.absolutePos(pumpPort));
        carrier.setDropoffPos(helper.absolutePos(stockPort));

        helper.succeedWhen(() -> {
            FluidStack tank0 = stock.getTank(0).getFluid();
            FluidStack tank1 = stock.getTank(1).getFluid();
            helper.assertTrue(tank0.is(Fluids.WATER) && tank0.getAmount() == 1000, "Água do tanque 0 foi mexida");
            helper.assertTrue(tank1.is(ModFluids.JUICE.get()) && tank1.getAmount() == 3000,
                    "Suco no Estoque: " + tank1.getAmount());
            helper.assertFalse(carrier.isCarryingFluid(), "golem ainda ficou com fluido");
            SpecialChunks.clearTestOverride(chunk);
            Golemmancy.LOGGER.info("[teste] Golem de Cobre (Tanque) levou 3000 mB de Suco para o Estoque Grande no tick {}",
                    helper.getTick());
        });
    }
}
