package com.golemmancy.gametest;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.CopperGolem;
import com.golemmancy.entity.StrawGolem;
import com.golemmancy.registry.ModBlocks;
import com.golemmancy.registry.ModEntities;
import com.golemmancy.registry.ModFluids;
import com.golemmancy.registry.ModItems;
import com.golemmancy.structure.StationControllerBlock;
import com.golemmancy.structure.decanter.DecanterBlockEntity;
import com.golemmancy.structure.juicer.JuicerBlockEntity;
import com.golemmancy.structure.transport.DistantTransportBlockEntity;
import com.golemmancy.structure.transport.DistantTransportSavedData;
import com.golemmancy.structure.upgrade.StructureUpgradeBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Testes da Etapa 16: Suqueira, Decantador e Estação de Transporte Distante (balões + correio global).
 */
@GameTestHolder(Golemmancy.MODID)
@PrefixGameTestTemplate(false)
public class FinalStationsGameTests {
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

    /** Suqueira transforma 4 Algas em 1.000 mB de Água drenável pelo Porto de Golem; trigo e cana não viram mais suco. */
    @GameTest(template = MEDIUM, timeoutTicks = 200)
    public static void juicerProducesWaterFromKelp(GameTestHelper helper) {
        resetArena(helper);
        Player creative = makeCreativePlayer(helper);

        BlockPos ctrl = new BlockPos(5, 2, 3);
        helper.setBlock(ctrl, ModBlocks.JUICER.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        JuicerBlockEntity juicer = helper.getBlockEntity(ctrl);
        juicer.autoBuild(creative);
        juicer.tryForm();
        helper.assertTrue(juicer.isFormed(), "Suqueira não montou");

        CopperGolem op = helper.spawn(ModEntities.COPPER_GOLEM.get(), new BlockPos(5, 1, 2));
        op.setPart(com.golemmancy.entity.part.PartSlot.ARMS_INDEX, new net.minecraft.world.item.ItemStack(com.golemmancy.registry.ModItems.WRENCH.get()));
        juicer.replaceOperator(op);

        IItemHandler portItems = juicer.getPortItemHandler();
        helper.assertTrue(portItems != null, "Suqueira devia expor inventário nos portos");
        portItems.insertItem(JuicerBlockEntity.SLOT_A, new ItemStack(Items.KELP, 8), false);

        helper.succeedWhen(() -> {
            FluidStack tank = juicer.getOutputTank().getFluid();
            helper.assertTrue(!tank.isEmpty() && tank.getFluid().isSame(net.minecraft.world.level.material.Fluids.WATER) && tank.getAmount() >= 1000,
                    "Suqueira devia produzir >= 1000 mB de Água, tem " + tank.getAmount());
            IFluidHandler portFluid = juicer.getPortFluidHandler();
            helper.assertTrue(portFluid != null, "Suqueira devia expor tanque drenável nos portos");
            FluidStack drained = portFluid.drain(250, IFluidHandler.FluidAction.SIMULATE);
            helper.assertTrue(drained.getAmount() == 250 && drained.getFluid().isSame(net.minecraft.world.level.material.Fluids.WATER),
                    "Porto de fluido devia drenar 250 mB de Água");
            Golemmancy.LOGGER.info("[teste] Suqueira produziu {} mB de Água e drena via porto OK", tank.getAmount());
        });
    }

    /** Decantador consome Água do Upgrade de Líquidos + 4 Terras e produz 8 Bolas de Argila. */
    @GameTest(template = MEDIUM, timeoutTicks = 200)
    public static void decanterCombinesFluidAndItems(GameTestHelper helper) {
        resetArena(helper);
        Player creative = makeCreativePlayer(helper);

        BlockPos ctrl = new BlockPos(5, 2, 3);
        helper.setBlock(ctrl, ModBlocks.DECANTER.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        DecanterBlockEntity decanter = helper.getBlockEntity(ctrl);
        decanter.autoBuild(creative);
        decanter.tryForm();
        helper.assertTrue(decanter.isFormed(), "Decantador não montou");

        // Encosta Upgrade de Líquidos no Porto de Upgrade traseiro (4, 2, 5) -> coloca em (4, 2, 6).
        BlockPos fluidUpPos = new BlockPos(4, 2, 6);
        helper.setBlock(fluidUpPos, ModBlocks.FLUID_UPGRADE.get());
        StructureUpgradeBlockEntity fluidUp = helper.getBlockEntity(fluidUpPos);
        fluidUp.getFluidTank().fill(new FluidStack(Fluids.WATER, 1000), IFluidHandler.FluidAction.EXECUTE);
        decanter.invalidateUpgrades();

        CopperGolem op = helper.spawn(ModEntities.COPPER_GOLEM.get(), new BlockPos(5, 1, 2));
        op.setPart(com.golemmancy.entity.part.PartSlot.ARMS_INDEX, new net.minecraft.world.item.ItemStack(com.golemmancy.registry.ModItems.WRENCH.get()));
        decanter.replaceOperator(op);

        IItemHandler port = decanter.getPortItemHandler();
        helper.assertTrue(port != null, "Decantador devia expor inventário nos portos");
        port.insertItem(DecanterBlockEntity.SLOT_A, new ItemStack(Items.DIRT, 8), false);

        helper.succeedWhen(() -> {
            ItemStack out = decanter.getItems().getStackInSlot(DecanterBlockEntity.OUTPUT_SLOT);
            helper.assertTrue(out.is(Items.CLAY_BALL) && out.getCount() >= 8,
                    "Decantador devia produzir >= 8 Bolas de Argila, tem " + out);
            helper.assertTrue(fluidUp.getFluidTank().getFluidAmount() <= 750,
                    "Upgrade de Líquidos devia ter consumido 250 mB de Água, sobrou " + fluidUp.getFluidTank().getFluidAmount());
            Golemmancy.LOGGER.info("[teste] Decantador produziu {} e consumiu Água do upgrade OK", out);
        });
    }

    /** Transporte Distante envia carga com balões de Golem de Lã via correio global até outra estação receptora. */
    @GameTest(template = MEDIUM, timeoutTicks = 240)
    public static void distantTransportSendsViaBalloonsAndMail(GameTestHelper helper) {
        resetArena(helper);
        Player creative = makeCreativePlayer(helper);

        // Estação 1 (Envio): controlador em (2, 2, 2) -> ocupa x=0..4, y=1..4, z=2..6.
        BlockPos sendPos = new BlockPos(2, 2, 2);
        helper.setBlock(sendPos, ModBlocks.DISTANT_TRANSPORT.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        DistantTransportBlockEntity sender = helper.getBlockEntity(sendPos);
        sender.autoBuild(creative);
        sender.tryForm();
        helper.assertTrue(sender.isFormed(), "Estação de Envio não montou");

        // Estação 2 (Recebimento): controlador em (8, 2, 2) -> ocupa x=6..10, y=1..4, z=2..6.
        BlockPos recvPos = new BlockPos(8, 2, 2);
        helper.setBlock(recvPos, ModBlocks.DISTANT_TRANSPORT.get().defaultBlockState()
                .setValue(StationControllerBlock.FACING, Direction.NORTH));
        DistantTransportBlockEntity receiver = helper.getBlockEntity(recvPos);
        receiver.autoBuild(creative);
        receiver.tryForm();
        helper.assertTrue(receiver.isFormed(), "Estação de Recebimento não montou");

        String sendAddr = "Mina_GT16";
        String recvAddr = "Base_GT16";
        receiver.setReceiveMode(true);
        receiver.setNames(recvAddr, "");
        sender.setReceiveMode(false);
        sender.setNames(sendAddr, recvAddr);

        // Confirma registro no SavedData global.
        DistantTransportSavedData saved = DistantTransportSavedData.get(helper.getLevel());
        helper.assertTrue(saved.getStation(recvAddr) != null && saved.getStation(sendAddr) != null,
                "Ambas as estações deviam estar registradas no correio global");

        // Operador na estação de Envio + 2 balões de Golem de Lã (= 32 itens por viagem) + 32 Lingotes de Ferro.
        StrawGolem op = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(2, 1, 1));
        sender.replaceOperator(op);
        sender.getItems().setStackInSlot(DistantTransportBlockEntity.BALLOON_SLOT,
                new ItemStack(ModItems.ASSEMBLED_WOOL_GOLEM.get(), 2));
        IItemHandler sendPort = sender.getPortItemHandler();
        helper.assertTrue(sendPort != null, "Porto da estação de Envio nulo");
        sendPort.insertItem(0, new ItemStack(Items.IRON_INGOT, 32), false);

        helper.succeedWhen(() -> {
            IItemHandler recvPort = receiver.getPortItemHandler();
            helper.assertTrue(recvPort != null, "Porto da estação de Recebimento nulo");
            int received = 0;
            for (int i = 0; i < recvPort.getSlots(); i++) {
                ItemStack s = recvPort.getStackInSlot(i);
                if (s.is(Items.IRON_INGOT)) received += s.getCount();
            }
            helper.assertTrue(received == 32, "Esperava 32 Lingotes de Ferro na estação receptora, achou " + received);
            Golemmancy.LOGGER.info("[teste] Transporte Distante enviou e recebeu {} Lingotes via balões e correio global OK", received);
        });
    }
}
