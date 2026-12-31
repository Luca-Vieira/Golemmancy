package com.golemmancy.registry;

import com.golemmancy.Golemmancy;
import com.golemmancy.structure.assembler.GolemAssemblyRecipe;
import com.golemmancy.structure.miner.MiningRecipe;
import com.golemmancy.structure.table.AdvancedCraftingRecipe;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Tipos e leitores de receitas próprias do Golemmancy (definidas em JSON, aceitam datapacks e KubeJS). */
public final class ModRecipes {
    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, Golemmancy.MODID);

    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, Golemmancy.MODID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<GolemAssemblyRecipe>> GOLEM_ASSEMBLY =
            RECIPE_TYPES.register("golem_assembly", () -> RecipeType.simple(Golemmancy.id("golem_assembly")));

    public static final DeferredHolder<RecipeSerializer<?>, GolemAssemblyRecipe.Serializer> GOLEM_ASSEMBLY_SERIALIZER =
            RECIPE_SERIALIZERS.register("golem_assembly", GolemAssemblyRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<AdvancedCraftingRecipe>> ADVANCED_CRAFTING =
            RECIPE_TYPES.register("advanced_crafting", () -> RecipeType.simple(Golemmancy.id("advanced_crafting")));

    public static final DeferredHolder<RecipeSerializer<?>, AdvancedCraftingRecipe.Serializer> ADVANCED_CRAFTING_SERIALIZER =
            RECIPE_SERIALIZERS.register("advanced_crafting", AdvancedCraftingRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<MiningRecipe>> MINING =
            RECIPE_TYPES.register("mining", () -> RecipeType.simple(Golemmancy.id("mining")));

    public static final DeferredHolder<RecipeSerializer<?>, MiningRecipe.Serializer> MINING_SERIALIZER =
            RECIPE_SERIALIZERS.register("mining", MiningRecipe.Serializer::new);

    /** Processos das estruturas (Suqueira, Decantador, Eletrificador...), um tipo de receita por estrutura. */
    public static final java.util.Map<com.golemmancy.structure.MachineRecipe.Kind,
            DeferredHolder<RecipeType<?>, RecipeType<com.golemmancy.structure.MachineRecipe>>> MACHINE_TYPES =
            new java.util.EnumMap<>(com.golemmancy.structure.MachineRecipe.Kind.class);
    public static final java.util.Map<com.golemmancy.structure.MachineRecipe.Kind,
            DeferredHolder<RecipeSerializer<?>, com.golemmancy.structure.MachineRecipe.Serializer>> MACHINE_SERIALIZERS =
            new java.util.EnumMap<>(com.golemmancy.structure.MachineRecipe.Kind.class);

    static {
        for (var kind : com.golemmancy.structure.MachineRecipe.Kind.values()) {
            MACHINE_TYPES.put(kind, RECIPE_TYPES.register(kind.id, () -> RecipeType.simple(Golemmancy.id(kind.id))));
            MACHINE_SERIALIZERS.put(kind, RECIPE_SERIALIZERS.register(kind.id,
                    () -> new com.golemmancy.structure.MachineRecipe.Serializer(kind)));
        }
    }

    private ModRecipes() {}
}
