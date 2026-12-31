package com.golemmancy.world;

import com.golemmancy.structure.MachineRecipe;
import com.golemmancy.structure.MachineRecipes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Receitas de processamento de blocos no mundo (§5.2), lidas dos arquivos de dados:
 * <ul>
 *   <li><b>Martelo de Golem</b> ({@code recipe/hammering/}): o bloco do ingrediente vira o bloco do resultado
 *   (ex.: Pedra → Pedregulho → Cascalho → Areia → Argila).</li>
 *   <li><b>Peneira de Golem</b> ({@code recipe/sieving/}): cada receita é um item que o bloco pode dar, entre
 *   {@code min} e a quantidade do resultado, com {@code chance}.</li>
 * </ul>
 * O que cada bloco dá fica guardado até as receitas mudarem (o golem pergunta isso ao varrer a área).
 */
public final class BlockProcessingRecipes {
    private BlockProcessingRecipes() {}

    /** Lista de receitas de um lado (servidor ou cliente) e o que já foi achado para cada bloco. */
    private static final class Lookup<T> {
        List<MachineRecipe> source = List.of();
        final Map<Block, T> byBlock = new HashMap<>();
    }

    private static final Lookup<Block> HAMMER_SERVER = new Lookup<>();
    private static final Lookup<Block> HAMMER_CLIENT = new Lookup<>();
    private static final Lookup<List<MachineRecipe>> SIEVE_SERVER = new Lookup<>();
    private static final Lookup<List<MachineRecipe>> SIEVE_CLIENT = new Lookup<>();

    private static boolean accepts(MachineRecipe r, Block block) {
        var ing = r.ingredient(0);
        return ing != null && ing.ingredient().test(new ItemStack(block));
    }

    /** O bloco em que o Martelo transforma {@code input}, ou {@code null}. */
    @Nullable
    public static Block hammerResult(@Nullable Level level, Block input) {
        if (level == null) return null;
        List<MachineRecipe> list = MachineRecipes.of(level, MachineRecipe.Kind.HAMMERING);
        Lookup<Block> l = level.isClientSide() ? HAMMER_CLIENT : HAMMER_SERVER;
        synchronized (l) {
            if (l.source != list) {
                l.source = list;
                l.byBlock.clear();
            }
            Block found = l.byBlock.computeIfAbsent(input, b -> {
                for (MachineRecipe r : list) {
                    if (!accepts(r, b)) continue;
                    Block out = Block.byItem(r.result().getItem());
                    if (out != Blocks.AIR) return out;
                }
                return Blocks.AIR;
            });
            return found == Blocks.AIR ? null : found;
        }
    }

    public static boolean canHammer(@Nullable Level level, Block input) {
        return hammerResult(level, input) != null;
    }

    /** O que a Peneira pode tirar de {@code input} (vazio se o bloco não é peneirável). */
    public static List<MachineRecipe> sieveDrops(@Nullable Level level, Block input) {
        if (level == null) return List.of();
        List<MachineRecipe> list = MachineRecipes.of(level, MachineRecipe.Kind.SIEVING);
        Lookup<List<MachineRecipe>> l = level.isClientSide() ? SIEVE_CLIENT : SIEVE_SERVER;
        synchronized (l) {
            if (l.source != list) {
                l.source = list;
                l.byBlock.clear();
            }
            return l.byBlock.computeIfAbsent(input, b -> {
                List<MachineRecipe> out = new ArrayList<>();
                for (MachineRecipe r : list) if (accepts(r, b) && !r.result().isEmpty()) out.add(r);
                return List.copyOf(out);
            });
        }
    }

    public static boolean canSieve(@Nullable Level level, Block input) {
        return !sieveDrops(level, input).isEmpty();
    }

    /** Sorteia o que sai ao peneirar um bloco (se tudo falhar, sai o primeiro item da lista na quantidade mínima). */
    public static List<ItemStack> rollSieve(@Nullable Level level, Block input, RandomSource random) {
        List<MachineRecipe> drops = sieveDrops(level, input);
        if (drops.isEmpty()) return List.of();
        List<ItemStack> out = new ArrayList<>();
        for (MachineRecipe d : drops) {
            if (random.nextFloat() < d.chance()) {
                int min = d.minCount();
                int max = d.maxCount();
                out.add(d.result().copyWithCount(min >= max ? max : min + random.nextInt(max - min + 1)));
            }
        }
        if (out.isEmpty()) {
            MachineRecipe first = drops.getFirst();
            out.add(first.result().copyWithCount(first.minCount()));
        }
        return out;
    }
}
