package com.golemmancy.structure;

import com.golemmancy.registry.ModRecipes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

import javax.annotation.Nullable;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Lista dos processos de cada estrutura, em ordem fixa (pelo nome do arquivo), guardada em cache.
 *
 * <p>As estruturas consultam a lista a cada tick de trabalho; a cache só é refeita quando o jogo recarrega as
 * receitas (o gerenciador de receitas é trocado por outro), então a consulta custa uma comparação.
 */
public final class MachineRecipes {
    private MachineRecipes() {}

    private static final class Cache {
        WeakReference<RecipeManager> manager = new WeakReference<>(null);
        final Map<MachineRecipe.Kind, List<MachineRecipe>> lists = new EnumMap<>(MachineRecipe.Kind.class);
    }

    // Servidor e cliente têm gerenciadores diferentes (no jogo com um jogador, os dois rodam juntos).
    private static final Cache SERVER = new Cache();
    private static final Cache CLIENT = new Cache();

    /** Esquece a lista do cliente (receitas novas vieram do servidor no mesmo gerenciador). */
    public static void invalidateClient() {
        synchronized (CLIENT) {
            CLIENT.manager = new WeakReference<>(null);
            CLIENT.lists.clear();
        }
    }

    /** Processos de um tipo, na ordem dos arquivos. Vazio se o mundo ainda não tem receitas. */
    public static List<MachineRecipe> of(@Nullable Level level, MachineRecipe.Kind kind) {
        if (level == null) return List.of();
        RecipeManager manager = level.getRecipeManager();
        Cache cache = level.isClientSide() ? CLIENT : SERVER;
        synchronized (cache) {
            if (cache.manager.get() != manager) {
                cache.manager = new WeakReference<>(manager);
                cache.lists.clear();
            }
            return cache.lists.computeIfAbsent(kind, k -> {
                List<RecipeHolder<MachineRecipe>> holders = new ArrayList<>(
                        manager.getAllRecipesFor(ModRecipes.MACHINE_TYPES.get(k).get()));
                holders.sort(Comparator.comparing(h -> h.id().toString()));
                List<MachineRecipe> out = new ArrayList<>(holders.size());
                for (RecipeHolder<MachineRecipe> h : holders) out.add(h.value());
                return List.copyOf(out);
            });
        }
    }

    /** Processo de número {@code index} (dá a volta na lista), ou {@code null} se não há nenhum. */
    @Nullable
    public static MachineRecipe at(@Nullable Level level, MachineRecipe.Kind kind, int index) {
        List<MachineRecipe> list = of(level, kind);
        return list.isEmpty() ? null : list.get(Math.floorMod(index, list.size()));
    }

    public static int count(@Nullable Level level, MachineRecipe.Kind kind) {
        return of(level, kind).size();
    }

    /** Sorteia um item da lista pelos pesos; a quantidade fica entre o mínimo e o máximo de cada um. */
    public static ItemStack roll(List<MachineRecipe> table, net.minecraft.util.RandomSource random) {
        int total = 0;
        for (MachineRecipe r : table) if (!r.result().isEmpty()) total += r.weight();
        if (total <= 0) return ItemStack.EMPTY;
        int roll = random.nextInt(total);
        for (MachineRecipe r : table) {
            if (r.result().isEmpty()) continue;
            roll -= r.weight();
            if (roll < 0) {
                int qty = r.minCount() + random.nextInt(r.maxCount() - r.minCount() + 1);
                return r.result().copyWithCount(qty);
            }
        }
        return ItemStack.EMPTY;
    }

    /** Nome curto do processo para listas e botões: o que sai (item ou líquido). */
    public static net.minecraft.network.chat.Component label(@Nullable MachineRecipe r) {
        if (r == null) return net.minecraft.network.chat.Component.literal("—");
        if (!r.result().isEmpty()) {
            var name = r.result().getHoverName();
            return r.result().getCount() > 1
                    ? net.minecraft.network.chat.Component.literal(r.result().getCount() + "× ").append(name) : name;
        }
        if (!r.fluidResult().isEmpty()) {
            return net.minecraft.network.chat.Component.empty().append(r.fluidResult().getHoverName())
                    .append(" (" + r.fluidResult().getAmount() + " mB)");
        }
        return net.minecraft.network.chat.Component.literal("?");
    }

    /** O que o processo pede: itens com quantidade e o líquido. */
    public static net.minecraft.network.chat.Component requirement(@Nullable MachineRecipe r) {
        var out = net.minecraft.network.chat.Component.empty();
        if (r == null) return out;
        boolean first = true;
        for (SizedIngredient ing : r.ingredients()) {
            if (!first) out.append(" + ");
            out.append(ing.count() + "× ").append(display(ing).getHoverName());
            first = false;
        }
        if (!r.fluid().isEmpty()) {
            if (!first) out.append(" + ");
            out.append(r.fluid().getAmount() + " mB ").append(r.fluid().getHoverName());
        }
        return out;
    }

    /** Primeiro item de um ingrediente, para desenhar (vazio se não houver). */
    public static ItemStack display(@Nullable SizedIngredient ing) {
        if (ing == null) return ItemStack.EMPTY;
        ItemStack[] items = ing.getItems();
        return items.length == 0 ? ItemStack.EMPTY : items[0];
    }
}
