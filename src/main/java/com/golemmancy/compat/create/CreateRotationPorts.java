package com.golemmancy.compat.create;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

/**
 * Só chamado com o Create instalado. As assinaturas usam tipos do Minecraft para que quem chama
 * ({@link com.golemmancy.compat.CreateCompat}) não precise carregar classes do Create.
 */
public final class CreateRotationPorts {
    private CreateRotationPorts() {}

    public static Block block(BlockBehaviour.Properties properties) {
        return new CreateRotationPortBlock(properties);
    }

    public static BlockEntity blockEntity(BlockPos pos, BlockState state) {
        return new CreateRotationPortBlockEntity(pos, state);
    }

    public static void registerGameTests(RegisterGameTestsEvent event) {
        event.register(CreateGameTests.class);
    }
}
