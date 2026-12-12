package com.golemmancy.structure.fluid;

import com.golemmancy.structure.StationControllerBlock;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidUtil;

/** Controlador das Bombas de Líquidos (Água, Suco e Lava). */
public class FluidPumpBlock extends StationControllerBlock {
    public enum Kind {
        WATER("water"),
        JUICE("juice"),
        LAVA("lava");

        private final String id;

        Kind(String id) {
            this.id = id;
        }

        public String id() {
            return id;
        }

        public static Kind byId(String id) {
            for (Kind k : values()) {
                if (k.id.equals(id)) return k;
            }
            return WATER;
        }
    }

    public static final MapCodec<FluidPumpBlock> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    propertiesCodec(),
                    Codec.STRING.xmap(Kind::byId, Kind::id).fieldOf("kind").forGetter(FluidPumpBlock::getKind)
            ).apply(instance, FluidPumpBlock::new));

    private final Kind kind;

    public FluidPumpBlock(Properties properties, Kind kind) {
        super(properties);
        this.kind = kind;
    }

    public Kind getKind() {
        return kind;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new FluidPumpBlockEntity(pos, state);
    }

    /** Clique com balde vazio retira 1 balde de líquido direto da bomba montada. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getCapability(Capabilities.FluidHandler.ITEM) != null
                && level.getBlockEntity(pos) instanceof FluidPumpBlockEntity pump && pump.isFormed()) {
            if (!level.isClientSide && FluidUtil.interactWithFluidHandler(player, hand, pump.getPortFluidHandler())) {
                return ItemInteractionResult.CONSUME;
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
}
