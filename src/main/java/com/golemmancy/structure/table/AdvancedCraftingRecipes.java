package com.golemmancy.structure.table;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import javax.annotation.Nullable;

import com.golemmancy.registry.ModRecipes;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;

/** Consulta as receitas avançadas de líquido e energia da Mesa Avançada direto do {@code RecipeManager}. */
public final class AdvancedCraftingRecipes {
    private static final Comparator<RecipeHolder<AdvancedCraftingRecipe>> ORDER =
            Comparator.comparing(h -> h.id().toString());

    private AdvancedCraftingRecipes() {}

    public static List<RecipeHolder<AdvancedCraftingRecipe>> all(@Nullable Level level) {
        if (level == null) return List.of();
        List<RecipeHolder<AdvancedCraftingRecipe>> list = new ArrayList<>(
                level.getRecipeManager().getAllRecipesFor(ModRecipes.ADVANCED_CRAFTING.get()));
        list.sort(ORDER);
        return list;
    }

    @Nullable
    public static RecipeHolder<AdvancedCraftingRecipe> byIndex(@Nullable Level level, int index) {
        List<RecipeHolder<AdvancedCraftingRecipe>> list = all(level);
        return index >= 0 && index < list.size() ? list.get(index) : null;
    }

    public static int indexOf(@Nullable Level level, @Nullable ResourceLocation id) {
        if (id == null) return -1;
        List<RecipeHolder<AdvancedCraftingRecipe>> list = all(level);
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id().equals(id)) return i;
        }
        return -1;
    }

    @Nullable
    public static ResourceLocation resolveId(@Nullable Level level, @Nullable String raw) {
        if (raw == null || raw.isEmpty() || level == null) return null;
        ResourceLocation parsed = ResourceLocation.tryParse(raw);
        List<RecipeHolder<AdvancedCraftingRecipe>> list = all(level);
        if (parsed != null) {
            for (var holder : list) {
                if (holder.id().equals(parsed)) return holder.id();
            }
        }
        String suffix = "/" + raw;
        for (var holder : list) {
            if (holder.id().getPath().equals(raw) || holder.id().getPath().endsWith(suffix)) {
                return holder.id();
            }
        }
        return parsed;
    }
}
