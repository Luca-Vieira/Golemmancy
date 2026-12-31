package com.golemmancy.structure.table;

import java.util.List;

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
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Receita especial da Mesa Avançada ({@code "type": "golemmancy:advanced_crafting"}) desbloqueada por
 * <b>Upgrade de Líquidos</b> e/ou <b>Upgrade de Energia</b>.
 *
 * <p>Definida por dados em {@code data/<mod>/recipe/...json}, aceitando datapacks, modpacks e KubeJS;
 * aparece automaticamente na tela da Mesa Avançada e na aba dedicada do JEI.
 */
public record AdvancedCraftingRecipe(List<SizedIngredient> ingredients, FluidStack fluid, int energy,
                                     ItemStack result, int ticks, String research) implements Recipe<RecipeInput> {
    public static final int MAX_INGREDIENTS = 4;

    /**
     * {@code research}: projeto da Bancada que libera a receita ({@code ""} = livre). A Mesa recusa a receita
     * enquanto a pesquisa não estiver feita (respeita a regra {@code golemmancyResearchLocks}).
     */
    public AdvancedCraftingRecipe(List<SizedIngredient> ingredients, FluidStack fluid, int energy,
                                  ItemStack result, int ticks, String research) {
        this.ingredients = List.copyOf(ingredients);
        this.fluid = fluid == null ? FluidStack.EMPTY : fluid.copy();
        this.energy = Math.max(0, energy);
        this.result = result.copy();
        this.ticks = Math.max(1, ticks);
        this.research = research == null ? "" : research;
    }

    public boolean requiresResearch() {
        return !research.isEmpty();
    }

    public boolean requiresFluid() {
        return !fluid.isEmpty() && fluid.getAmount() > 0;
    }

    public boolean requiresEnergy() {
        return energy > 0;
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
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.ADVANCED_CRAFTING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.ADVANCED_CRAFTING.get();
    }

    public static final class Serializer implements RecipeSerializer<AdvancedCraftingRecipe> {
        public static final MapCodec<AdvancedCraftingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                SizedIngredient.FLAT_CODEC.listOf(1, MAX_INGREDIENTS)
                        .fieldOf("ingredients").forGetter(AdvancedCraftingRecipe::ingredients),
                FluidStack.OPTIONAL_CODEC.optionalFieldOf("fluid", FluidStack.EMPTY)
                        .forGetter(AdvancedCraftingRecipe::fluid),
                Codec.INT.optionalFieldOf("energy", 0)
                        .forGetter(AdvancedCraftingRecipe::energy),
                ItemStack.STRICT_CODEC.fieldOf("result")
                        .forGetter(AdvancedCraftingRecipe::result),
                Codec.INT.optionalFieldOf("ticks", 60)
                        .forGetter(AdvancedCraftingRecipe::ticks),
                Codec.STRING.optionalFieldOf("research", "")
                        .forGetter(AdvancedCraftingRecipe::research)
        ).apply(instance, AdvancedCraftingRecipe::new));

        public static final StreamCodec<RegistryFriendlyByteBuf, AdvancedCraftingRecipe> STREAM_CODEC = StreamCodec.composite(
                SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()), AdvancedCraftingRecipe::ingredients,
                FluidStack.OPTIONAL_STREAM_CODEC, AdvancedCraftingRecipe::fluid,
                ByteBufCodecs.VAR_INT, AdvancedCraftingRecipe::energy,
                ItemStack.STREAM_CODEC, AdvancedCraftingRecipe::result,
                ByteBufCodecs.VAR_INT, AdvancedCraftingRecipe::ticks,
                ByteBufCodecs.STRING_UTF8, AdvancedCraftingRecipe::research,
                AdvancedCraftingRecipe::new);

        @Override
        public MapCodec<AdvancedCraftingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, AdvancedCraftingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
