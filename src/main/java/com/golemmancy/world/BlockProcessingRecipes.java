package com.golemmancy.world;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Receitas de processamento de blocos no mundo (§5.2):
 * <ul>
 *   <li><b>Martelo de Golem:</b> transforma um bloco no lugar (ex.: Pedra → Pedregulho → Cascalho → Areia → Argila).</li>
 *   <li><b>Peneira de Golem:</b> consome o bloco e extrai itens sorteados (ex.: Cascalho → Sílex, Ferro, Ouro, Diamante).</li>
 * </ul>
 * lookup O(1) por bloco, pronto para futura extensão por datapacks/KubeJS.
 */
public final class BlockProcessingRecipes {
    public record SieveDrop(Item item, int min, int max, float chance) {}

    private static final Map<Block, Block> HAMMER = new LinkedHashMap<>();
    private static final Map<Block, List<SieveDrop>> SIEVE = new LinkedHashMap<>();

    static {
        // Martelo: cadeia de trituração no mundo.
        HAMMER.put(Blocks.STONE, Blocks.COBBLESTONE);
        HAMMER.put(Blocks.COBBLESTONE, Blocks.GRAVEL);
        HAMMER.put(Blocks.GRAVEL, Blocks.SAND);
        HAMMER.put(Blocks.SAND, Blocks.CLAY);
        HAMMER.put(Blocks.DEEPSLATE, Blocks.COBBLED_DEEPSLATE);
        HAMMER.put(Blocks.COBBLED_DEEPSLATE, Blocks.GRAVEL);
        HAMMER.put(Blocks.SANDSTONE, Blocks.SAND);
        HAMMER.put(Blocks.RED_SANDSTONE, Blocks.RED_SAND);
        HAMMER.put(Blocks.NETHERRACK, Blocks.SOUL_SAND);
        HAMMER.put(Blocks.BLACKSTONE, Blocks.BASALT);
        HAMMER.put(Blocks.END_STONE, Blocks.SAND);

        // Peneira: extração de recursos de blocos soltos.
        SIEVE.put(Blocks.GRAVEL, List.of(
                new SieveDrop(Items.FLINT, 1, 1, 0.75F),
                new SieveDrop(Items.IRON_NUGGET, 1, 3, 0.50F),
                new SieveDrop(Items.COAL, 1, 1, 0.30F),
                new SieveDrop(Items.GOLD_NUGGET, 1, 2, 0.20F),
                new SieveDrop(Items.DIAMOND, 1, 1, 0.04F)
        ));
        SIEVE.put(Blocks.SAND, List.of(
                new SieveDrop(Items.RAW_COPPER, 1, 1, 0.35F),
                new SieveDrop(Items.REDSTONE, 1, 2, 0.35F),
                new SieveDrop(Items.LAPIS_LAZULI, 1, 2, 0.25F),
                new SieveDrop(Items.CLAY_BALL, 1, 2, 0.30F),
                new SieveDrop(Items.EMERALD, 1, 1, 0.03F)
        ));
        SIEVE.put(Blocks.RED_SAND, List.of(
                new SieveDrop(Items.REDSTONE, 1, 3, 0.50F),
                new SieveDrop(Items.GOLD_NUGGET, 1, 3, 0.35F),
                new SieveDrop(Items.RAW_COPPER, 1, 1, 0.30F)
        ));
        SIEVE.put(Blocks.DIRT, List.of(
                new SieveDrop(Items.WHEAT_SEEDS, 1, 2, 0.55F),
                new SieveDrop(Items.BONE_MEAL, 1, 1, 0.35F),
                new SieveDrop(Items.OAK_SAPLING, 1, 1, 0.20F),
                new SieveDrop(Items.COBBLESTONE, 1, 1, 0.35F)
        ));
        SIEVE.put(Blocks.SOUL_SAND, List.of(
                new SieveDrop(Items.QUARTZ, 1, 2, 0.55F),
                new SieveDrop(Items.GLOWSTONE_DUST, 1, 2, 0.40F),
                new SieveDrop(Items.GOLD_NUGGET, 1, 3, 0.30F),
                new SieveDrop(Items.NETHER_WART, 1, 1, 0.20F)
        ));
        SIEVE.put(Blocks.CLAY, List.of(
                new SieveDrop(Items.CLAY_BALL, 2, 4, 1.00F),
                new SieveDrop(Items.LAPIS_LAZULI, 1, 1, 0.25F),
                new SieveDrop(Items.QUARTZ, 1, 1, 0.15F)
        ));
    }

    private BlockProcessingRecipes() {}

    @Nullable
    public static Block hammerResult(Block input) {
        return HAMMER.get(input);
    }

    public static boolean canHammer(Block input) {
        return HAMMER.containsKey(input);
    }

    public static boolean canSieve(Block input) {
        return SIEVE.containsKey(input);
    }

    public static Map<Block, Block> allHammer() {
        return Collections.unmodifiableMap(HAMMER);
    }

    public static Map<Block, List<SieveDrop>> allSieve() {
        return Collections.unmodifiableMap(SIEVE);
    }

    /** Sorteia os drops de peneirar um bloco (garante ao menos o primeiro item da lista se todos falharem). */
    public static List<ItemStack> rollSieve(Block input, RandomSource random) {
        List<SieveDrop> drops = SIEVE.get(input);
        if (drops == null || drops.isEmpty()) return List.of();
        java.util.ArrayList<ItemStack> out = new java.util.ArrayList<>();
        for (SieveDrop d : drops) {
            if (random.nextFloat() < d.chance()) {
                int count = d.min() == d.max() ? d.min() : d.min() + random.nextInt(d.max() - d.min() + 1);
                out.add(new ItemStack(d.item(), count));
            }
        }
        if (out.isEmpty()) {
            SieveDrop fallback = drops.getFirst();
            out.add(new ItemStack(fallback.item(), fallback.min()));
        }
        return out;
    }
}
