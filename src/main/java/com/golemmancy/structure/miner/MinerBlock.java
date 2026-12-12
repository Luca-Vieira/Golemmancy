package com.golemmancy.structure.miner;

import com.golemmancy.structure.StationControllerBlock;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Controlador das 3 Mineradoras (Inicial, Média e Avançada — §8.1 / §8.3). */
public class MinerBlock extends StationControllerBlock {
    public enum Tier {
        BASIC("basic", 1, 80, MiningRecipe.Tier.BASIC),
        MEDIUM("medium", 2, 100, MiningRecipe.Tier.MEDIUM),
        ADVANCED("advanced", 3, 120, MiningRecipe.Tier.ADVANCED);

        private final String id;
        private final int requiredPickaxeTier;
        private final int baseTicks;
        private final MiningRecipe.Tier recipeTier;

        Tier(String id, int requiredPickaxeTier, int baseTicks, MiningRecipe.Tier recipeTier) {
            this.id = id;
            this.requiredPickaxeTier = requiredPickaxeTier;
            this.baseTicks = baseTicks;
            this.recipeTier = recipeTier;
        }

        public String id() {
            return id;
        }

        public int requiredPickaxeTier() {
            return requiredPickaxeTier;
        }

        public int baseTicks() {
            return baseTicks;
        }

        public MiningRecipe.Tier recipeTier() {
            return recipeTier;
        }

        public static Tier byId(String id) {
            for (Tier t : values()) {
                if (t.id.equals(id)) return t;
            }
            return BASIC;
        }
    }

    public static final MapCodec<MinerBlock> CODEC = RecordCodecBuilder.mapCodec(instance ->
            instance.group(
                    propertiesCodec(),
                    Codec.STRING.xmap(Tier::byId, Tier::id).fieldOf("tier").forGetter(MinerBlock::getTier)
            ).apply(instance, MinerBlock::new));

    private final Tier tier;

    public MinerBlock(Properties properties, Tier tier) {
        super(properties);
        this.tier = tier;
    }

    public Tier getTier() {
        return tier;
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MinerBlockEntity(pos, state);
    }
}
