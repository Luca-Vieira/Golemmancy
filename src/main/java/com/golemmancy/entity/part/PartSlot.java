package com.golemmancy.entity.part;

import net.minecraft.network.chat.Component;

/**
 * Os encaixes de um golem. Cada material de golem diz quais encaixes tem (e quantos corações).
 *
 * <p>Os encaixes ficam guardados numa lista de {@link #TOTAL} posições:
 * 0 = cabeça, 1 = braços, 2 = pernas, 3 a 5 = corações.
 */
public enum PartSlot {
    /** Cabeça: onde vai o cérebro (chapéu de palha, cérebros simples e avançados). Sem cérebro, o golem fica parado. */
    HEAD,
    /** Braços: um par igual. Muda o que o golem consegue pegar e carregar. */
    ARMS,
    /** Pernas: velocidade e terreno. */
    LEGS,
    /** Coração: armadura, energia e outras melhorias do corpo. A quantidade varia por material. */
    CORE;

    /** Quantos corações um golem pode ter no máximo (o golem de ferro, no futuro). */
    public static final int MAX_CORES = 3;
    /** Total de posições na lista de peças. */
    public static final int TOTAL = 3 + MAX_CORES;

    public static final int HEAD_INDEX = 0;
    public static final int ARMS_INDEX = 1;
    public static final int LEGS_INDEX = 2;
    public static final int FIRST_CORE_INDEX = 3;

    /** Qual encaixe ocupa a posição {@code index} da lista. */
    public static PartSlot ofIndex(int index) {
        return switch (index) {
            case HEAD_INDEX -> HEAD;
            case ARMS_INDEX -> ARMS;
            case LEGS_INDEX -> LEGS;
            default -> CORE;
        };
    }

    public Component displayName() {
        return Component.translatable("golemmancy.part_slot." + name().toLowerCase(java.util.Locale.ROOT));
    }
}
