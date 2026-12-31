package com.golemmancy.structure;

import net.minecraft.network.chat.Component;

/** O que a estrutura está fazendo agora (aparece na tela dela). */
public enum StationStatus {
    WORKING(0x2E7D32),
    NOT_FORMED(0xAA2222),
    NO_OPERATOR(0xAA2222),
    WRONG_PART(0xAA2222),
    NO_RECIPE(0x8A6D00),
    NO_INPUT(0x404040),
    NO_FUEL(0x8A6D00),
    OUTPUT_FULL(0x8A6D00),
    OPERATOR_WOUND_DOWN(0xAA2222),
    NO_ROTATION(0x8A6D00),
    READY(0x2E7D32),
    BUFFER_RUNNING(0x8A6D00),
    WRONG_CHUNK(0xAA2222),
    CHUNK_LIMIT(0xAA2222),
    SHARED_CRANK(0xAA2222),
    MISSING_UPGRADE(0xAA2222),
    NO_FLUID(0x8A6D00),
    NO_ENERGY(0x8A6D00),
    ARENA_BLOCKED(0xAA2222),
    ARENA_FULL(0x8A6D00),
    FIGHT_ACTIVE(0x9C27B0),
    COMPLETED(0xB8860B),
    /** A receita escolhida pede uma pesquisa ainda não feita (fica no fim: o número de cada estado é salvo). */
    NEEDS_RESEARCH(0x9C27B0);

    private final int color;

    StationStatus(int color) {
        this.color = color;
    }

    public int color() {
        return color;
    }

    public Component label() {
        return Component.translatable("golemmancy.station.status." + name().toLowerCase(java.util.Locale.ROOT));
    }

    public static StationStatus byId(int id) {
        StationStatus[] values = values();
        return id >= 0 && id < values.length ? values[id] : NOT_FORMED;
    }
}
