package com.golemmancy.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/**
 * Os modos da Batuta de Comando. Troca com <b>Shift + rodinha do mouse</b>.
 * Um modo por tarefa evita confusão (ex.: clicar num baú para abrir o filtro e acabar mudando a rota).
 */
public enum BatonMode {
    /** Marca os pontos: clique = coleta, Shift + clique = entrega. Num controlador, atribui o operador. */
    ROUTE(ChatFormatting.AQUA),
    /** Clicar num ponto do golem (coleta ou entrega) abre o filtro daquele ponto. */
    FILTER(ChatFormatting.LIGHT_PURPLE),
    /**
     * Altura de cruzeiro: com um golem de lã selecionado, clicar num bloco faz a rede dele voar
     * naquela altura (em cima do bloco clicado).
     */
    ALTITUDE(ChatFormatting.YELLOW),
    /**
     * Área de trabalho: o bloco clicado vira o centro (raio máximo pelo cérebro); clicar de novo no mesmo
     * centro diminui o raio. Shift + clique tira a área do golem.
     */
    AREA(ChatFormatting.GREEN),
    /**
     * Copiar e colar configurações (§4.6): Shift + clique num golem copia as ordens dele;
     * clique normal em outro golem cola as ordens, respeitando o limite do cérebro do destino.
     */
    COPY(ChatFormatting.GOLD),
    /**
     * Pontos de caminho (§4.4): clique num bloco adiciona/remove um ponto intermediário (até 8)
     * por onde o golem passa no trajeto; Shift + clique limpa os pontos de caminho.
     */
    WAYPOINT(ChatFormatting.DARK_AQUA),
    /**
     * Programação avançada (§4.7 — Cérebro Avançado): clique num baú marca o Armário de Peças;
     * clique no golem abre a tela de Programação (Modo Simples ou Runas).
     */
    PROGRAM(ChatFormatting.DARK_PURPLE);

    private final ChatFormatting color;

    BatonMode(ChatFormatting color) {
        this.color = color;
    }

    public Component label() {
        return Component.translatable("item.golemmancy.command_baton.mode." + name().toLowerCase()).withStyle(color);
    }

    public BatonMode cycle(int direction) {
        BatonMode[] all = values();
        return all[Math.floorMod(ordinal() + direction, all.length)];
    }

    public static BatonMode byId(int id) {
        BatonMode[] all = values();
        return id >= 0 && id < all.length ? all[id] : ROUTE;
    }
}
