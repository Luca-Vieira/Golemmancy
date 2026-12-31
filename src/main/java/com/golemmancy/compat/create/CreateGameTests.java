package com.golemmancy.compat.create;

import com.golemmancy.Golemmancy;
import com.golemmancy.entity.StrawGolem;
import com.golemmancy.gametest.EnergyGameTests;
import com.golemmancy.registry.ModEntities;
import com.golemmancy.structure.energy.ChargingStationBlockEntity;
import com.golemmancy.structure.energy.PowerGeneratorBlockEntity;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * Ligação com o Create. Só registrados com o Create instalado ({@code runGameTestServer -Pcreate}), por isso
 * sem {@code @GameTestHolder}: a busca automática carregaria esta classe mesmo sem o Create.
 */
@PrefixGameTestTemplate(false)
public class CreateGameTests {
    private static final String MEDIUM = "empty_11x12x11";

    private static void shaft(GameTestHelper helper, BlockPos pos, Direction.Axis axis) {
        helper.setBlock(pos, AllBlocks.SHAFT.getDefaultState().setValue(RotatedPillarKineticBlock.AXIS, axis));
    }

    /** Motor criativo → eixo → Porto de Rotação do Carregador: o Carregador enche de rotação. */
    @GameTest(templateNamespace = Golemmancy.MODID, template = MEDIUM, timeoutTicks = 200, batch = "create")
    public static void createShaftFeedsCharger(GameTestHelper helper) {
        EnergyGameTests.floor(helper, 11);
        ChargingStationBlockEntity charger = EnergyGameTests.buildCharger(helper, new BlockPos(5, 2, 3));
        shaft(helper, new BlockPos(5, 2, 6), Direction.Axis.Z);
        helper.setBlock(new BlockPos(5, 2, 7), AllBlocks.CREATIVE_MOTOR.getDefaultState()
                .setValue(DirectionalKineticBlock.FACING, Direction.NORTH));
        helper.succeedWhen(() -> {
            helper.assertTrue(charger.getRotation() > 20, "o eixo do Create não encheu o carregador: " + charger.getRotation());
            Golemmancy.LOGGER.info("[teste] Create -> Carregador: {} de rotação no tick {}", charger.getRotation(), helper.getTick());
        });
    }

    /** Golem na roda do Gerador → eixos e caixa do Create → Carregador, sem nenhuma Caixa de Engrenagens do mod. */
    @GameTest(templateNamespace = Golemmancy.MODID, template = MEDIUM, timeoutTicks = 400, batch = "create")
    public static void generatorDrivesCreateNetwork(GameTestHelper helper) {
        EnergyGameTests.floor(helper, 11);
        PowerGeneratorBlockEntity gen = EnergyGameTests.buildGenerator(helper, new BlockPos(2, 2, 3));
        ChargingStationBlockEntity charger = EnergyGameTests.buildCharger(helper, new BlockPos(8, 2, 3));
        shaft(helper, new BlockPos(2, 2, 6), Direction.Axis.Z);
        helper.setBlock(new BlockPos(2, 2, 7), AllBlocks.GEARBOX.getDefaultState());
        for (int x = 3; x <= 7; x++) shaft(helper, new BlockPos(x, 2, 7), Direction.Axis.X);
        helper.setBlock(new BlockPos(8, 2, 7), AllBlocks.GEARBOX.getDefaultState());
        shaft(helper, new BlockPos(8, 2, 6), Direction.Axis.Z);

        StrawGolem runner = helper.spawn(ModEntities.STRAW_GOLEM.get(), new BlockPos(2, 1, 2));
        gen.replaceOperator(runner);
        helper.succeedWhen(() -> {
            KineticBlockEntity mid = helper.getBlockEntity(new BlockPos(5, 2, 7));
            helper.assertTrue(mid.getSpeed() != 0F, "o eixo do Create não girou com o Gerador");
            helper.assertTrue(charger.getRotation() > 20, "o carregador não recebeu a rotação pelo Create: " + charger.getRotation());
            Golemmancy.LOGGER.info("[teste] Gerador -> Create -> Carregador: eixo a {} RPM, carregador {} no tick {}",
                    mid.getSpeed(), charger.getRotation(), helper.getTick());
        });
    }
}
