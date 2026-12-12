package com.golemmancy.structure.miner;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import javax.annotation.Nullable;

import com.golemmancy.registry.ModRecipes;

import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;

/** Consulta e sorteia drops das Mineradoras direto do {@code RecipeManager} (aceita datapacks e KubeJS). */
public final class MiningRecipes {
    private static final Comparator<RecipeHolder<MiningRecipe>> ORDER = Comparator
            .<RecipeHolder<MiningRecipe>>comparingInt(h -> h.value().tier().ordinal())
            .thenComparing(Comparator.comparingInt((RecipeHolder<MiningRecipe> h) -> h.value().weight()).reversed())
            .thenComparing(h -> h.id().toString());

    private MiningRecipes() {}

    public static List<RecipeHolder<MiningRecipe>> all(@Nullable Level level) {
        if (level == null) return List.of();
        List<RecipeHolder<MiningRecipe>> list = new ArrayList<>(
                level.getRecipeManager().getAllRecipesFor(ModRecipes.MINING.get()));
        list.sort(ORDER);
        return list;
    }

    public static List<MiningRecipe> forTier(@Nullable Level level, MiningRecipe.Tier tier) {
        if (level == null) return List.of();
        List<MiningRecipe> list = new ArrayList<>();
        for (var holder : all(level)) {
            if (holder.value().tier() == tier) list.add(holder.value());
        }
        return list;
    }

    public static int totalWeight(List<MiningRecipe> entries) {
        int total = 0;
        for (MiningRecipe entry : entries) total += entry.weight();
        return total;
    }

    public static ItemStack roll(Level level, MiningRecipe.Tier tier, RandomSource random) {
        List<MiningRecipe> entries = forTier(level, tier);
        int total = totalWeight(entries);
        if (total <= 0) return ItemStack.EMPTY;
        int pick = random.nextInt(total);
        int sum = 0;
        for (MiningRecipe entry : entries) {
            sum += entry.weight();
            if (pick < sum) return entry.result().copy();
        }
        return entries.getFirst().result().copy();
    }
}
