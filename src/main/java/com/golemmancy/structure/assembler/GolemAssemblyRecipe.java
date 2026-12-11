package com.golemmancy.structure.assembler;

import java.util.List;
import java.util.Optional;

import com.golemmancy.item.AssembledGolemItem;
import com.golemmancy.registry.ModRecipes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

/**
 * Receita da Montadora de Golems ({@code "type": "golemmancy:golem_assembly"}).
 * Definida por dados em {@code data/<mod>/recipe/...json}, permitindo que modpacks, datapacks e
 * o KubeJS adicionem, troquem ou removam receitas livremente — todas aparecem automaticamente na
 * tela da Montadora e no JEI.
 */
public record GolemAssemblyRecipe(List<SizedIngredient> ingredients, ItemStack result, int ticks,
                                  boolean allowVigor) implements Recipe<RecipeInput> {
    public GolemAssemblyRecipe(List<SizedIngredient> ingredients, ItemStack result, int ticks, Optional<Boolean> allowVigor) {
        this(List.copyOf(ingredients), result, Math.max(1, ticks),
                allowVigor.orElse(result.getItem() instanceof AssembledGolemItem));
    }

    @Override
    public boolean matches(RecipeInput input, Level level) {
        if (ingredients.isEmpty()) return false;
        for (SizedIngredient req : ingredients) {
            int found = 0;
            for (int i = 0; i < input.size(); i++) {
                ItemStack stack = input.getItem(i);
                if (!stack.isEmpty() && req.ingredient().test(stack)) found += stack.getCount();
            }
            if (found < req.count()) return false;
        }
        return true;
    }

    @Override
    public ItemStack assemble(RecipeInput input, HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= ingredients.size();
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> list = NonNullList.create();
        for (SizedIngredient sized : ingredients) list.add(sized.ingredient());
        return list;
    }

    @Override
    public boolean isSpecial() {
        // Não entra no livro de receitas da bancada comum.
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.GOLEM_ASSEMBLY_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.GOLEM_ASSEMBLY.get();
    }

    public static final class Serializer implements RecipeSerializer<GolemAssemblyRecipe> {
        public static final MapCodec<GolemAssemblyRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                SizedIngredient.FLAT_CODEC.listOf(1, GolemAssemblerBlockEntity.INPUT_COUNT)
                        .fieldOf("ingredients").forGetter(GolemAssemblyRecipe::ingredients),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(GolemAssemblyRecipe::result),
                Codec.INT.optionalFieldOf("ticks", 100).forGetter(GolemAssemblyRecipe::ticks),
                Codec.BOOL.optionalFieldOf("allow_vigor").forGetter(r -> Optional.of(r.allowVigor()))
        ).apply(instance, GolemAssemblyRecipe::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, GolemAssemblyRecipe> STREAM_CODEC = StreamCodec.composite(
                SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()), GolemAssemblyRecipe::ingredients,
                ItemStack.STREAM_CODEC, GolemAssemblyRecipe::result,
                ByteBufCodecs.VAR_INT, GolemAssemblyRecipe::ticks,
                ByteBufCodecs.BOOL, GolemAssemblyRecipe::allowVigor,
                GolemAssemblyRecipe::new);

        @Override
        public MapCodec<GolemAssemblyRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, GolemAssemblyRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
