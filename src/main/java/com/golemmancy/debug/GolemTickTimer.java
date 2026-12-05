package com.golemmancy.debug;

/**
 * Cronômetro do tick dos golems, usado pelo teste de carga.
 * Desligado por padrão: quando desligado, custa só uma checagem de booleano por tick.
 */
public final class GolemTickTimer {
    private static boolean enabled;
    private static long totalNanos;
    private static long ticks;

    private GolemTickTimer() {}

    public static boolean isEnabled() {
        return enabled;
    }

    /** Liga o cronômetro e zera a contagem. */
    public static void start() {
        enabled = true;
        totalNanos = 0;
        ticks = 0;
    }

    /** Desliga e devolve o tempo médio, em microssegundos, de um tick de um golem. */
    public static double stopAndGetMicrosPerGolemTick() {
        enabled = false;
        return ticks == 0 ? 0 : totalNanos / 1000.0 / ticks;
    }

    public static void record(long nanos) {
        totalNanos += nanos;
        ticks++;
    }
}
