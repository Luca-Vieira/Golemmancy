package com.golemmancy.structure;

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
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.List;

/**
 * Processo de uma estrutura definido por dados JSON (antes era fixo no código): Suqueira, Decantador,
 * Eletrificador, Cultivador de Cérebros, Processador de Madeira, Farm Aquática e Mobtrap.
 *
 * <p>Todos usam o mesmo formato; cada estrutura lê só os campos que fazem sentido para ela:
 * <ul>
 *   <li>{@code ingredients}: itens com quantidade (até 3);</li>
 *   <li>{@code fluid}: líquido gasto; {@code fluid_result}: líquido produzido (Suqueira);</li>
 *   <li>{@code result}: item produzido; nas fazendas, a quantidade é o máximo e {@code min} o mínimo;</li>
 *   <li>{@code bonus} + {@code bonus_chance}: item extra (Processador de Madeira);</li>
 *   <li>{@code energy} (RF), {@code ticks}, {@code weight} (peso no sorteio), {@code mode} (modo da estrutura);</li>
 *   <li>{@code chance}: chance de 0 a 1 de sair o resultado (Peneira).</li>
 * </ul>
 * A ordem das receitas na tela da estrutura segue o nome do arquivo (por isso os arquivos do mod começam com número).
 */
public record MachineRecipe(Kind kind, List<SizedIngredient> ingredients, FluidStack fluid, ItemStack result,
                            FluidStack fluidResult, ItemStack bonus, float bonusChance, int energy, int ticks,
                            int weight, int min, String mode, float chance) implements Recipe<RecipeInput> {

    /** As estruturas que leem processos de dados. */
    public enum Kind {
        JUICING("juicing"),
        DECANTING("decanting"),
        ELECTRIFYING("electrifying"),
        BRAIN_CULTIVATION("brain_cultivation"),
        WOOD_PROCESSING("wood_processing"),
        AQUATIC_CATCH("aquatic_catch"),
        TRAP_LOOT("trap_loot"),
        /** Martelo de Golem: bloco do mundo (ingrediente) vira outro bloco (resultado). */
        HAMMERING("hammering"),
        /** Peneira de Golem: cada receita é um item que o bloco peneirado pode dar, com {@code chance}. */
        SIEVING("sieving"),
        /** Pesca do golem com Vara: sorteio por {@code weight}. */
        GOLEM_FISHING("golem_fishing"),
        /** Estágios da Montadora da Golem Mãe, na ordem dos arquivos: 2 itens + líquido ou RF. */
        MOTHER_STAGE("mother_stage"),
        /** Habitat de borboletas: a borboleta (resultado) que as flores do ingrediente atraem. */
        BUTTERFLY_HABITAT("butterfly_habitat");

        public final String id;

        Kind(String id) {
            this.id = id;
        }
    }

    public MachineRecipe {
        ingredients = List.copyOf(ingredients);
        fluid = fluid.copy();
        result = result.copy();
        fluidResult = fluidResult.copy();
        bonus = bonus.copy();
        weight = Math.max(1, weight);
        min = Math.max(0, min);
        chance = Math.clamp(chance, 0F, 1F);
    }

    /** Ingrediente {@code i}, ou {@code null} se a receita tem menos entradas. */
    public SizedIngredient ingredient(int i) {
        return i < ingredients.size() ? ingredients.get(i) : null;
    }

    /** Quantidade sorteada nas fazendas: entre {@code min} e a quantidade do resultado. */
    public int maxCount() {
        return Math.max(1, result.getCount());
    }

    public int minCount() {
        return Math.min(Math.max(1, min), maxCount());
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
        return ModRecipes.MACHINE_SERIALIZERS.get(kind).get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.MACHINE_TYPES.get(kind).get();
    }

    public static final class Serializer implements RecipeSerializer<MachineRecipe> {
        private final MapCodec<MachineRecipe> codec;
        private final StreamCodec<RegistryFriendlyByteBuf, MachineRecipe> streamCodec;

        public Serializer(Kind kind) {
            this.codec = RecordCodecBuilder.mapCodec(instance -> instance.group(
                    SizedIngredient.FLAT_CODEC.listOf(0, 3).optionalFieldOf("ingredients", List.of())
                            .forGetter(MachineRecipe::ingredients),
                    FluidStack.OPTIONAL_CODEC.optionalFieldOf("fluid", FluidStack.EMPTY).forGetter(MachineRecipe::fluid),
                    ItemStack.OPTIONAL_CODEC.optionalFieldOf("result", ItemStack.EMPTY).forGetter(MachineRecipe::result),
                    FluidStack.OPTIONAL_CODEC.optionalFieldOf("fluid_result", FluidStack.EMPTY)
                            .forGetter(MachineRecipe::fluidResult),
                    ItemStack.OPTIONAL_CODEC.optionalFieldOf("bonus", ItemStack.EMPTY).forGetter(MachineRecipe::bonus),
                    Codec.FLOAT.optionalFieldOf("bonus_chance", 1.0F).forGetter(MachineRecipe::bonusChance),
                    Codec.INT.optionalFieldOf("energy", 0).forGetter(MachineRecipe::energy),
                    Codec.INT.optionalFieldOf("ticks", 0).forGetter(MachineRecipe::ticks),
                    Codec.INT.optionalFieldOf("weight", 1).forGetter(MachineRecipe::weight),
                    Codec.INT.optionalFieldOf("min", 1).forGetter(MachineRecipe::min),
                    Codec.STRING.optionalFieldOf("mode", "").forGetter(MachineRecipe::mode),
                    Codec.FLOAT.optionalFieldOf("chance", 1.0F).forGetter(MachineRecipe::chance)
            ).apply(instance, (ing, fl, res, flr, bon, ch, en, ti, we, mi, mo, c) ->
                    new MachineRecipe(kind, ing, fl, res, flr, bon, ch, en, ti, we, mi, mo, c)));
            this.streamCodec = StreamCodec.of((buf, r) -> {
                SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()).encode(buf, r.ingredients());
                FluidStack.OPTIONAL_STREAM_CODEC.encode(buf, r.fluid());
                ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, r.result());
                FluidStack.OPTIONAL_STREAM_CODEC.encode(buf, r.fluidResult());
                ItemStack.OPTIONAL_STREAM_CODEC.encode(buf, r.bonus());
                buf.writeFloat(r.bonusChance());
                buf.writeVarInt(r.energy());
                buf.writeVarInt(r.ticks());
                buf.writeVarInt(r.weight());
                buf.writeVarInt(r.min());
                buf.writeUtf(r.mode());
                buf.writeFloat(r.chance());
            }, buf -> new MachineRecipe(kind,
                    SizedIngredient.STREAM_CODEC.apply(ByteBufCodecs.list()).decode(buf),
                    FluidStack.OPTIONAL_STREAM_CODEC.decode(buf),
                    ItemStack.OPTIONAL_STREAM_CODEC.decode(buf),
                    FluidStack.OPTIONAL_STREAM_CODEC.decode(buf),
                    ItemStack.OPTIONAL_STREAM_CODEC.decode(buf),
                    buf.readFloat(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readUtf(),
                    buf.readFloat()));
        }

        @Override
        public MapCodec<MachineRecipe> codec() {
            return codec;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, MachineRecipe> streamCodec() {
            return streamCodec;
        }
    }
}
