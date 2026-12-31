package com.golemmancy.research;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.List;

/**
 * Minigame da pesquisa (D102, 31/12/2026): um painel 4×4 de canos. O jogador gira as peças (um clique = 90°)
 * até ligar a entrada (à esquerda) à saída (à direita). Só os projetos marcados com {@code "minigame"} nos
 * dados pedem o minigame — por padrão, o 1º de cada ramo. Tudo roda no servidor; a tela só desenha e manda
 * os cliques.
 * <p>
 * Peças: 1 = reto, 2 = curva. Lados: 0 norte, 1 leste, 2 sul, 3 oeste.
 */
public final class CircuitPuzzle {
    public static final int SIZE = 4;
    public static final int CELLS = SIZE * SIZE;
    public static final int STRAIGHT = 1;
    public static final int CORNER = 2;
    private static final int[] DX = {0, 1, 0, -1};
    private static final int[] DY = {-1, 0, 1, 0};

    private final int[] type = new int[CELLS];
    private final int[] rot = new int[CELLS];
    private final int[] solution = new int[CELLS];
    private int entryRow;
    private int exitRow;

    /** Um painel novo, embaralhado, que tem sempre ao menos uma solução. */
    public static CircuitPuzzle generate(RandomSource random) {
        CircuitPuzzle p = new CircuitPuzzle();
        p.entryRow = random.nextInt(SIZE);
        p.exitRow = random.nextInt(SIZE);
        List<Integer> path = new ArrayList<>();
        boolean[] seen = new boolean[CELLS];
        if (!walk(random, 0, p.entryRow, p.exitRow, seen, path)) {
            // Sempre há caminho num painel vazio; isto só protege contra um erro de lógica.
            path.clear();
            for (int x = 0; x < SIZE; x++) path.add(x + p.entryRow * SIZE);
            p.exitRow = p.entryRow;
        }
        for (int i = 0; i < CELLS; i++) {
            p.type[i] = random.nextBoolean() ? STRAIGHT : CORNER;
            p.solution[i] = -1;
        }
        for (int k = 0; k < path.size(); k++) {
            int cell = path.get(k);
            int in = k == 0 ? 3 : sideTowards(cell, path.get(k - 1));
            int out = k == path.size() - 1 ? 1 : sideTowards(cell, path.get(k + 1));
            boolean straight = (in + 2) % 4 == out;
            p.type[cell] = straight ? STRAIGHT : CORNER;
            for (int r = 0; r < 4; r++) {
                int open = openings(p.type[cell], r);
                if ((open & (1 << in)) != 0 && (open & (1 << out)) != 0) {
                    p.solution[cell] = r;
                    break;
                }
            }
        }
        for (int i = 0; i < CELLS; i++) p.rot[i] = random.nextInt(4);
        if (p.isSolved()) p.rot[path.getFirst()] = (p.rot[path.getFirst()] + 1) % 4;
        return p;
    }

    /** Caminho sem repetir casa, de (x, y) até sair pela direita na linha {@code exitRow}. */
    private static boolean walk(RandomSource random, int x, int y, int exitRow, boolean[] seen, List<Integer> path) {
        int cell = x + y * SIZE;
        seen[cell] = true;
        path.add(cell);
        if (x == SIZE - 1 && y == exitRow) return true;
        int[] order = {0, 1, 2, 3};
        for (int i = 3; i > 0; i--) {
            int j = random.nextInt(i + 1);
            int t = order[i];
            order[i] = order[j];
            order[j] = t;
        }
        for (int d : order) {
            int nx = x + DX[d];
            int ny = y + DY[d];
            if (nx < 0 || ny < 0 || nx >= SIZE || ny >= SIZE || seen[nx + ny * SIZE]) continue;
            if (walk(random, nx, ny, exitRow, seen, path)) return true;
        }
        path.removeLast();
        return false;
    }

    private static int sideTowards(int from, int to) {
        int dx = to % SIZE - from % SIZE;
        int dy = to / SIZE - from / SIZE;
        for (int d = 0; d < 4; d++) if (DX[d] == dx && DY[d] == dy) return d;
        return 0;
    }

    /** Lados abertos (bits) de uma peça girada. */
    public static int openings(int type, int rot) {
        int base = type == STRAIGHT ? (1 << 1) | (1 << 3) : type == CORNER ? (1 << 0) | (1 << 1) : 0;
        int r = Math.floorMod(rot, 4);
        return ((base << r) | (base >>> (4 - r))) & 0xF;
    }

    public void rotate(int cell) {
        if (cell >= 0 && cell < CELLS) rot[cell] = (rot[cell] + 1) % 4;
    }

    public boolean isSolved() {
        boolean[] ok = new boolean[1];
        trace(ok);
        return ok[0];
    }

    /** Casas ligadas à entrada, em ordem (para a tela acender o caminho). */
    public List<Integer> connectedCells() {
        List<Integer> out = new ArrayList<>();
        int x = 0;
        int y = entryRow;
        int in = 3;
        for (int step = 0; step <= CELLS; step++) {
            int cell = x + y * SIZE;
            int open = openings(type[cell], rot[cell]);
            if ((open & (1 << in)) == 0 || out.contains(cell)) break;
            out.add(cell);
            int exit = open & ~(1 << in);
            int d = Integer.numberOfTrailingZeros(exit);
            x += DX[d];
            y += DY[d];
            if (x < 0 || y < 0 || x >= SIZE || y >= SIZE) break;
            in = (d + 2) % 4;
        }
        return out;
    }

    private int trace(boolean[] solved) {
        solved[0] = false;
        int x = 0;
        int y = entryRow;
        int in = 3;
        int length = 0;
        for (int step = 0; step <= CELLS; step++) {
            int cell = x + y * SIZE;
            int open = openings(type[cell], rot[cell]);
            if ((open & (1 << in)) == 0) return length;
            length++;
            int exit = open & ~(1 << in);
            int d = Integer.numberOfTrailingZeros(exit);
            int nx = x + DX[d];
            int ny = y + DY[d];
            if (nx < 0 || ny < 0 || nx >= SIZE || ny >= SIZE) {
                solved[0] = d == 1 && y == exitRow && x == SIZE - 1;
                return length;
            }
            x = nx;
            y = ny;
            in = (d + 2) % 4;
        }
        return length;
    }

    /**
     * Só para os testes: gira as casas do caminho até a solução, menos um clique na primeira. Devolve essa casa:
     * o teste dá o último clique pela Bancada, como o jogador.
     */
    public int solveForTestButOne() {
        int last = -1;
        for (int i = 0; i < CELLS; i++) {
            if (solution[i] < 0) continue;
            rot[i] = solution[i];
            if (last < 0) last = i;
        }
        if (last >= 0) rot[last] = Math.floorMod(solution[last] - 1, 4);
        return last;
    }

    public int entryRow() {
        return entryRow;
    }

    public int exitRow() {
        return exitRow;
    }

    // ---- envio para a tela: 4 casas por número (4 bits cada: tipo + giro × 4), e entrada/saída

    public int packRow(int row) {
        int v = 0;
        for (int i = 0; i < 4; i++) {
            int cell = row * 4 + i;
            v |= ((type[cell] & 3) | ((rot[cell] & 3) << 2)) << (i * 4);
        }
        return v;
    }

    public int packMeta() {
        return 1 | (entryRow << 1) | (exitRow << 3);
    }

    /** Monta um painel com o que a tela recebeu (sem a solução). */
    public static CircuitPuzzle unpack(int[] rows, int meta) {
        CircuitPuzzle p = new CircuitPuzzle();
        p.entryRow = (meta >> 1) & 3;
        p.exitRow = (meta >> 3) & 3;
        for (int row = 0; row < SIZE; row++) {
            int v = rows[row] & 0xFFFF;
            for (int i = 0; i < 4; i++) {
                int bits = (v >> (i * 4)) & 0xF;
                p.type[row * 4 + i] = bits & 3;
                p.rot[row * 4 + i] = (bits >> 2) & 3;
            }
        }
        return p;
    }

    public int type(int cell) {
        return type[cell];
    }

    public int rot(int cell) {
        return rot[cell];
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putIntArray("Type", type);
        tag.putIntArray("Rot", rot);
        tag.putIntArray("Solution", solution);
        tag.putInt("Entry", entryRow);
        tag.putInt("Exit", exitRow);
        return tag;
    }

    public static CircuitPuzzle load(CompoundTag tag) {
        CircuitPuzzle p = new CircuitPuzzle();
        int[] t = tag.getIntArray("Type");
        int[] r = tag.getIntArray("Rot");
        int[] s = tag.getIntArray("Solution");
        if (t.length != CELLS || r.length != CELLS || s.length != CELLS) return null;
        System.arraycopy(t, 0, p.type, 0, CELLS);
        System.arraycopy(r, 0, p.rot, 0, CELLS);
        System.arraycopy(s, 0, p.solution, 0, CELLS);
        p.entryRow = Math.clamp(tag.getInt("Entry"), 0, SIZE - 1);
        p.exitRow = Math.clamp(tag.getInt("Exit"), 0, SIZE - 1);
        return p;
    }
}
