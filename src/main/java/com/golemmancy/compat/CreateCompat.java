package com.golemmancy.compat;

import com.golemmancy.structure.energy.RotationPortBlock;
import com.golemmancy.structure.energy.RotationPortBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

/**
 * Ponte com o Create, sem nenhuma classe do Create aqui: este arquivo pode ser carregado com ou sem ele.
 * Com o Create instalado, o Porto de Rotação vira uma peça cinética do Create (eixo encostado gira junto);
 * sem ele, continua o bloco comum. O mesmo nome de bloco serve aos dois, então mundos abrem dos dois jeitos.
 */
public final class CreateCompat {
    public static final String MODID = "create";

    private CreateCompat() {}

    public static boolean isLoaded() {
        return ModList.get().isLoaded(MODID);
    }

    public static Block rotationPort(BlockBehaviour.Properties properties) {
        return isLoaded() ? com.golemmancy.compat.create.CreateRotationPorts.block(properties) : new RotationPortBlock(properties);
    }

    public static BlockEntity newRotationPort(BlockPos pos, BlockState state) {
        return isLoaded() ? com.golemmancy.compat.create.CreateRotationPorts.blockEntity(pos, state)
                : new RotationPortBlockEntity(pos, state);
    }

    /** Testes que só fazem sentido com o Create (rodam com {@code runGameTestServer -Pcreate}). */
    public static void registerGameTests(RegisterGameTestsEvent event) {
        if (isLoaded()) com.golemmancy.compat.create.CreateRotationPorts.registerGameTests(event);
    }
}
