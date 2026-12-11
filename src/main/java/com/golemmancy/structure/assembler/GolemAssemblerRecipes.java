package com.golemmancy.structure.assembler;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import javax.annotation.Nullable;

import com.golemmancy.item.AssembledGolemItem;
import com.golemmancy.registry.ModRecipes;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;

/**
 * Consulta as receitas da Montadora direto do {@link net.minecraft.world.item.crafting.RecipeManager},
 * aceitando automaticamente qualquer receita customizada de datapack, modpack ou KubeJS.
 */
public final class GolemAssemblerRecipes {
    private static final Comparator<RecipeHolder<GolemAssemblyRecipe>> ORDER = Comparator
            .<RecipeHolder<GolemAssemblyRecipe>>comparingInt(h -> h.value().result().getItem() instanceof AssembledGolemItem ? 0 : 1)
            .thenComparing(h -> h.id().toString());

    private GolemAssemblerRecipes() {}

    /** Todas as receitas carregadas, em ordem determinística (golems primeiro, depois peças/customizadas). */
    public static List<RecipeHolder<GolemAssemblyRecipe>> all(@Nullable Level level) {
        if (level == null) return List.of();
        List<RecipeHolder<GolemAssemblyRecipe>> list = new ArrayList<>(
                level.getRecipeManager().getAllRecipesFor(ModRecipes.GOLEM_ASSEMBLY.get()));
        list.sort(ORDER);
        return list;
    }

    @Nullable
    public static RecipeHolder<GolemAssemblyRecipe> byIndex(@Nullable Level level, int index) {
        List<RecipeHolder<GolemAssemblyRecipe>> list = all(level);
        return index >= 0 && index < list.size() ? list.get(index) : null;
    }

    public static int indexOf(@Nullable Level level, @Nullable ResourceLocation id) {
        if (id == null) return -1;
        List<RecipeHolder<GolemAssemblyRecipe>> list = all(level);
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).id().equals(id)) return i;
        }
        return -1;
    }

    /** Aceita ID completo (ex. "meu_mod:custom") ou nome curto (ex. "straw_golem" → "golemmancy:assembler/straw_golem"). */
    @Nullable
    public static ResourceLocation resolveId(@Nullable Level level, @Nullable String raw) {
        if (raw == null || raw.isEmpty() || level == null) return null;
        ResourceLocation parsed = ResourceLocation.tryParse(raw);
        List<RecipeHolder<GolemAssemblyRecipe>> list = all(level);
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
