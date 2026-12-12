package com.golemmancy.structure.miner;

import com.golemmancy.registry.ModRecipes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * Entrada de minério das Mineradoras ({@code "type": "golemmancy:mining"}), definida por dados JSON.
 * Modpacks, datapacks e KubeJS podem adicionar, remover ou rebalancear qualquer minério e peso (D40),
 * e todas as entradas aparecem automaticamente na aba Mineradoras do JEI com a chance percentual real.
 */
public record MiningRecipe(Tier tier, ItemStack result, int weight) implements Recipe<RecipeInput> {
    public enum Tier {
        BASIC("basic", 1),
        MEDIUM("medium", 2),
        ADVANCED("advanced", 3),
        NETHER("nether", 3);

        private final String id;
        private final int requiredPickaxe;

        Tier(String id, int requiredPickaxe) {
            this.id = id;
            this.requiredPickaxe = requiredPickaxe;
        }

        public String id() {
            return id;
        }

        public int requiredPickaxe() {
            return requiredPickaxe;
        }

        public static Tier byId(String id) {
            for (Tier t : values()) {
                if (t.id.equals(id)) return t;
            }
            return BASIC;
        }
    }

    public MiningRecipe(Tier tier, ItemStack result, int weight) {
        this.tier = tier;
        this.result = result.copy();
        this.weight = Math.max(1, weight);
    }

    @Override
    public boolean matches(RecipeInput input, Level level) {
        return false;
    }

    @Override
    public ItemStack assemble(RecipeInput input, HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return false;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.MINING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.MINING.get();
    }

    public static final class Serializer implements RecipeSerializer<MiningRecipe> {
        public static final MapCodec<MiningRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Codec.STRING.xmap(Tier::byId, Tier::id).fieldOf("tier").forGetter(MiningRecipe::tier),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(MiningRecipe::result),
                Codec.INT.optionalFieldOf("weight", 10).forGetter(MiningRecipe::weight)
        ).apply(instance, MiningRecipe::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, MiningRecipe> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8.map(Tier::byId, Tier::id), MiningRecipe::tier,
                ItemStack.STREAM_CODEC, MiningRecipe::result,
                ByteBufCodecs.VAR_INT, MiningRecipe::weight,
                MiningRecipe::new);

        @Override
        public MapCodec<MiningRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, MiningRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
