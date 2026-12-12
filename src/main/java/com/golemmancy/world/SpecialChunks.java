package com.golemmancy.world;

import java.util.EnumSet;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

/**
 * Chunks especiais (§8.1): propriedade escondida e eterna, sorteada de forma determinística pela
 * semente do mundo + coordenada da chunk (zero armazenamento em disco, zero custo por tick).
 *
 * <p>Uma mesma chunk pode ter mais de um tipo ao mesmo tempo. Frequência inicial: ~1 em 4 chunks
 * para cada recurso (Suco, Lava, Rica em Minérios).
 */
public final class SpecialChunks {
    public enum Resource {
        JUICE(0x4A3C9F17B5D2E101L, 4),
        LAVA(0x7B21E89A13F4C207L, 4),
        ORE_RICH(0x1F8C42D96E3B7513L, 4);

        final long salt;
        final int oneIn;

        Resource(long salt, int oneIn) {
            this.salt = salt;
            this.oneIn = oneIn;
        }
    }

    /** Substituições opcionais usadas apenas por testes automatizados para controlar o cenário da chunk. */
    private static final Map<Long, EnumSet<Resource>> TEST_OVERRIDES = new ConcurrentHashMap<>();

    private SpecialChunks() {}

    public static boolean has(ServerLevel level, BlockPos pos, Resource resource) {
        return has(level, new ChunkPos(pos), resource);
    }

    public static boolean has(ServerLevel level, ChunkPos chunk, Resource resource) {
        EnumSet<Resource> override = TEST_OVERRIDES.get(chunk.toLong());
        if (override != null) return override.contains(resource);
        long h = mix(level.getSeed() ^ resource.salt, chunk.x, chunk.z);
        return Math.floorMod(h, resource.oneIn) == 0;
    }

    public static EnumSet<Resource> resourcesAt(ServerLevel level, ChunkPos chunk) {
        EnumSet<Resource> set = EnumSet.noneOf(Resource.class);
        for (Resource r : Resource.values()) {
            if (has(level, chunk, r)) set.add(r);
        }
        return set;
    }

    /** Uso exclusivo de testes automatizados. */
    public static void setTestOverride(ChunkPos chunk, EnumSet<Resource> resources) {
        TEST_OVERRIDES.put(chunk.toLong(), EnumSet.copyOf(resources));
    }

    /** Limpa a substituição de teste da chunk. */
    public static void clearTestOverride(ChunkPos chunk) {
        TEST_OVERRIDES.remove(chunk.toLong());
    }

    private static long mix(long seed, int x, int z) {
        long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xBF58476D1CE4E5B9L);
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return h ^ (h >>> 31);
    }
}
