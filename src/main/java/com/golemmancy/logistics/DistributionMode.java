package com.golemmancy.logistics;

import net.minecraft.network.chat.Component;

/**
 * Como o golem escolhe qual ponto de coleta ou de entrega usar quando tem vários marcados (§4.2).
 */
public enum DistributionMode {
    /** Alterna entre os pontos a cada viagem (padrão). */
    ROUND_ROBIN,
    /** Sempre tenta o primeiro ponto da lista; só passa para o próximo quando o anterior estiver vazio ou cheio. */
    PRIORITY,
    /** Escolhe o ponto válido mais próximo do golem. */
    NEAREST,
    /** Escolhe o ponto válido mais distante do golem. */
    FARTHEST,
    /** Sorteia entre os pontos válidos. */
    RANDOM,
    /** Divide as entregas por porcentagem configurada (ex.: 70/30, 80/20, 50/30/20 — §4.2). */
    PERCENTAGE;

    public Component label() {
        return Component.translatable("golemmancy.distribution." + name().toLowerCase());
    }

    public DistributionMode next() {
        DistributionMode[] all = values();
        return all[(ordinal() + 1) % all.length];
    }

    public static DistributionMode byId(int id) {
        DistributionMode[] all = values();
        return id >= 0 && id < all.length ? all[id] : ROUND_ROBIN;
    }

    public static DistributionMode byName(String name) {
        for (DistributionMode mode : values()) {
            if (mode.name().equalsIgnoreCase(name)) return mode;
        }
        return ROUND_ROBIN;
    }
}
