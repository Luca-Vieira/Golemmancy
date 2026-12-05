package com.golemmancy.structure.furnace;

import com.golemmancy.structure.StationControllerBlock;
import com.mojang.serialization.MapCodec;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Controlador do Fornão. */
public class GreatFurnaceBlock extends StationControllerBlock {
    public static final MapCodec<GreatFurnaceBlock> CODEC = simpleCodec(GreatFurnaceBlock::new);

    public GreatFurnaceBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new GreatFurnaceBlockEntity(pos, state);
    }

    /** Fumaça e estalos de fogo enquanto trabalha (só no cliente, como a fornalha comum). */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) return;
        double x = pos.getX() + 0.5;
        double y = pos.getY();
        double z = pos.getZ() + 0.5;
        if (random.nextDouble() < 0.1) {
            level.playLocalSound(x, y, z, SoundEvents.BLASTFURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 1.0F, 1.0F, false);
        }
        var facing = state.getValue(FACING);
        double offset = random.nextDouble() * 0.6 - 0.3;
        double px = x + facing.getStepX() * 0.52 + (facing.getAxis() == net.minecraft.core.Direction.Axis.Z ? offset : 0);
        double pz = z + facing.getStepZ() * 0.52 + (facing.getAxis() == net.minecraft.core.Direction.Axis.X ? offset : 0);
        level.addParticle(ParticleTypes.SMOKE, px, y + random.nextDouble() * 9.0 / 16.0, pz, 0, 0, 0);
        level.addParticle(ParticleTypes.FLAME, px, y + random.nextDouble() * 6.0 / 16.0, pz, 0, 0, 0);
    }
}
