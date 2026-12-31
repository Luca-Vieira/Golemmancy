package com.golemmancy.entity;

import java.util.Locale;

/**
 * Conjunto genérico de animações de trabalho dos golems (D104, 31/12/2026). Cada estrutura escolhe uma no
 * arquivo da forma ({@code "operator_animation": "hammer"}); o operador faz esse movimento enquanto a
 * estrutura trabalha. Só o desenho muda: nenhuma regra do jogo depende da animação.
 */
public enum GolemWorkAnimation {
    /** Parado (sem animação de trabalho). */
    NONE,
    /** Bater parado: os braços sobem e descem um de cada vez, como quem martela. */
    HAMMER,
    /** Mexer as mãos: os braços ficam à frente, mexendo rápido (mexer numa mesa, alimentar uma máquina). */
    HANDS,
    /** Girar: o golem gira no lugar, com os braços abertos (girar uma manivela, uma válvula). */
    SPIN,
    /** Andar e pular: marcha no lugar com pulinhos (pisar, empurrar, cuidar de um habitat). */
    HOP;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Lê o nome do arquivo de dados; nome desconhecido dá erro (o arquivo é recusado com o motivo). */
    public static GolemWorkAnimation byId(String id) {
        for (GolemWorkAnimation a : values()) {
            if (a.id().equals(id)) return a;
        }
        throw new IllegalArgumentException("animação desconhecida: " + id + " (use none, hammer, hands, spin ou hop)");
    }

    public static GolemWorkAnimation byOrdinal(int i) {
        GolemWorkAnimation[] all = values();
        return i >= 0 && i < all.length ? all[i] : NONE;
    }
}
