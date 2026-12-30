package de.nicominecith.phone;

import java.util.*;

/** Zehn kleine Spiele. */
final class Games {
    static final String[] NAMES = {"Block Runner", "Snake", "TicTacToe", "Memory", "2048", "Minensucher",
        "Creeper-Klick", "Lichter aus", "Zahlenraten", "Reaktion", "Tetris"};
    private static final int[][] TETRIS_SHAPES = {
        {0,0, 1,0, 2,0, 3,0}, {0,0, 1,0, 0,1, 1,1}, {1,0, 0,1, 1,1, 2,1},
        {0,0, 0,1, 1,1, 2,1}, {2,0, 0,1, 1,1, 2,1}, {1,0, 2,0, 0,1, 1,1}, {0,0, 1,0, 1,1, 2,1}
    };
    final Random r = new Random();
    int id, score, t, px, dir, food, guess, lo, hi, first, second, pieceX, pieceY, piece, pieceRotation;
    boolean over;
    int next = -1, lines;
    boolean moved;
    int moveDir = 1;
    int[] c = new int[200];
    boolean[] open = new boolean[25];
    final List<int[]> objs = new ArrayList<>();
    final Deque<Integer> snake = new ArrayDeque<>();

    Games(int id) { this.id = id; reset(); }

    void reset() {
        score = t = lines = 0; next = -1; over = false; first = second = -1; px = 1; dir = 1; lo = 1; hi = 100; guess = 50; moveDir = 1;
        Arrays.fill(c, 0); Arrays.fill(open, false); objs.clear(); snake.clear();
        if (id == 1) { snake.add(55); food = 22; }
        if (id == 3) {
            List<Integer> l = new ArrayList<>();
            for (int i = 0; i < 16; i++) l.add(i / 2);
            Collections.shuffle(l);
            for (int i = 0; i < 16; i++) c[i] = l.get(i);
        }
        if (id == 4) { spawn(); spawn(); }
        if (id == 5) for (int n = 0; n < 4; ) { int i = r.nextInt(25); if (c[i] == 0) { c[i] = 1; n++; } }
        if (id == 6) food = r.nextInt(9);
        if (id == 7) for (int i = 0; i < 12; i++) toggle(r.nextInt(25));
        if (id == 8) food = 1 + r.nextInt(100);
        if (id == 9) food = 40 + r.nextInt(60);
        if (id == 10) newPiece();
    }

    void tick() {
        if (over) return;
        t++;
        if (id == 0) {
            if (t % 14 == 0) objs.add(new int[]{r.nextInt(3), 0});
            for (int[] o : objs) {
                o[1] += 4 + score / 10;
                if (o[0] == px && o[1] > 120 && o[1] < 160) over = true;
            }
            if (objs.removeIf(o -> o[1] > 165)) score++;
        }
        if (id == 1 && t % Math.max(2, 5 - score / 5) == 0) {
            moveDir = dir;
            int h = snake.peekFirst(), x = h % 10 + new int[]{0, 1, 0, -1}[dir], y = h / 10 + new int[]{-1, 0, 1, 0}[dir];
            int n = y * 10 + x;
            if (x < 0 || x > 9 || y < 0 || y > 9 || snake.contains(n)) { over = true; return; }
            snake.addFirst(n);
            if (n == food) { score++; do food = r.nextInt(100); while (snake.contains(food)); }
            else snake.removeLast();
        }
        if (id == 3 && second >= 0 && t > guess) { open[first] = open[second] = false; first = second = -1; }
        if (id == 6 && t % 18 == 0) food = r.nextInt(9);
        if (id == 6 && t > 600) over = true;
        if (id == 10 && t % Math.max(3, 15 - lines / 5) == 0 && !over) {
            if (blocked(pieceX, pieceY + 1, pieceRotation)) lockPiece();
            else pieceY++;
        }
    }

    /** 0 oben, 1 rechts, 2 unten, 3 links */
    void move(int d) {
        if (id == 0 && d == 3) px = Math.max(0, px - 1);
        if (id == 0 && d == 1) px = Math.min(2, px + 1);
        if (id == 1 && (d + 2) % 4 != moveDir) dir = d;
        if (id == 4) slide(d);
        if (id == 10) {
            if (over) return;
            if (d == 1 && !blocked(pieceX + 1, pieceY, pieceRotation)) { pieceX++; moved = true; }
            if (d == 3 && !blocked(pieceX - 1, pieceY, pieceRotation)) { pieceX--; moved = true; }
            if (d == 0) for (int kick : new int[]{0, -1, 1, -2, 2}) // auch direkt an der Wand drehen
                if (!blocked(pieceX + kick, pieceY, (pieceRotation + 1) % 4)) { pieceX += kick; pieceRotation = (pieceRotation + 1) % 4; moved = true; break; }
            if (d == 2 && !blocked(pieceX, pieceY + 1, pieceRotation)) { pieceY++; score++; t = 1; }
        }
    }

    void drop() {
        if (id != 10 || over) return;
        while (!blocked(pieceX, pieceY + 1, pieceRotation)) pieceY++;
        lockPiece(); moved = true;
    }

    private int[] pieceCell(int n, int rotation) {
        int x = TETRIS_SHAPES[piece][n * 2], y = TETRIS_SHAPES[piece][n * 2 + 1];
        for (int i = 0; i < rotation; i++) { int next = 3 - y; y = x; x = next; }
        return new int[]{pieceX + x, pieceY + y};
    }

    private boolean blocked(int x, int y, int rotation) {
        for (int i = 0; i < 4; i++) {
            int[] p = pieceCell(i, rotation);
            int bx = p[0] - pieceX + x, by = p[1] - pieceY + y;
            if (bx < 0 || bx >= 10 || by >= 20 || (by >= 0 && c[by * 10 + bx] != 0)) return true;
        }
        return false;
    }

    private void newPiece() {
        piece = next < 0 ? r.nextInt(TETRIS_SHAPES.length) : next; next = r.nextInt(TETRIS_SHAPES.length); pieceX = 3; pieceY = 0; pieceRotation = 0;
        if (blocked(pieceX, pieceY, pieceRotation)) over = true;
    }

    private void lockPiece() {
        for (int i = 0; i < 4; i++) {
            int[] p = pieceCell(i, pieceRotation);
            if (p[1] >= 0 && p[1] < 20 && p[0] >= 0 && p[0] < 10) c[p[1] * 10 + p[0]] = piece + 1;
        }
        for (int row = 19; row >= 0; row--) {
            boolean full = true;
            for (int col = 0; col < 10; col++) if (c[row * 10 + col] == 0) { full = false; break; }
            if (full) {
                for (int y = row; y > 0; y--) System.arraycopy(c, (y - 1) * 10, c, y * 10, 10);
                Arrays.fill(c, 0, 10, 0); score += 100; lines++; row++;
            }
        }
        newPiece();
    }

    private void spawn() {
        List<Integer> free = new ArrayList<>();
        for (int i = 0; i < 16; i++) if (c[i] == 0) free.add(i);
        if (!free.isEmpty()) c[bestMove(free)] = 2;
    }

    private void slide(int d) {
        boolean changed = false;
        for (int a = 0; a < 4; a++) {
            int[] idx = new int[4], in = new int[4], out = new int[4];
            for (int b = 0; b < 4; b++) {
                int p = d == 0 || d == 3 ? b : 3 - b;
                idx[b] = d % 2 == 0 ? p * 4 + a : a * 4 + p;
                in[b] = c[idx[b]];
            }
            int n = 0; boolean merged = false;
            for (int v : in) {
                if (v == 0) continue;
                if (n > 0 && out[n - 1] == v && !merged) { out[n - 1] *= 2; score += v * 2; merged = true; }
                else { out[n++] = v; merged = false; }
            }
            for (int b = 0; b < 4; b++) { changed |= c[idx[b]] != out[b]; c[idx[b]] = out[b]; }
        }
        if (changed) spawn();
        over = stuck();
    }

    /** 2048: kein freies Feld und kein Zusammenschieben mehr möglich. */
    private boolean stuck() {
        for (int i = 0; i < 16; i++)
            if (c[i] == 0 || (i % 4 < 3 && c[i] == c[i + 1]) || (i < 12 && c[i] == c[i + 4])) return false;
        return true;
    }

    /** Gewinnt oder blockt, sonst Mitte, sonst zufällig. */
    private int bestMove(List<Integer> free) {
        for (int who : new int[]{2, 1})
            for (int i : free) { c[i] = who; boolean win = line(who); c[i] = 0; if (win) return i; }
        return free.contains(4) ? 4 : free.get(r.nextInt(free.size()));
    }

    private void toggle(int i) {
        for (int j = 0; j < 25; j++)
            if (Math.abs(j / 5 - i / 5) + Math.abs(j % 5 - i % 5) <= 1) c[j] ^= 1;
    }

    private boolean line(int p) {
        int[][] l = {{0,1,2},{3,4,5},{6,7,8},{0,3,6},{1,4,7},{2,5,8},{0,4,8},{2,4,6}};
        for (int[] a : l) if (c[a[0]] == p && c[a[1]] == p && c[a[2]] == p) return true;
        return false;
    }

    private void tap(int i) {
        if (over) return;
        if (id == 2 && c[i] == 0) {
            c[i] = 1;
            List<Integer> free = new ArrayList<>();
            for (int j = 0; j < 9; j++) if (c[j] == 0) free.add(j);
            if (line(1)) { over = true; score = 1; }
            else if (free.isEmpty()) over = true;
            else { c[free.get(r.nextInt(free.size()))] = 2; over = line(2); }
        }
        if (id == 3 && !open[i] && second < 0) {
            open[i] = true;
            if (first < 0) first = i;
            else if (c[first] == c[i]) { score++; first = -1; over = score == 8; }
            else { second = i; guess = t + 20; }
        }
        if (id == 5) {
            if (c[i] == 1) over = true;
            else if (!open[i]) { open[i] = true; over = ++score == 21; }
        }
        if (id == 6 && i == food) { score++; food = r.nextInt(9); }
        if (id == 7) { toggle(i); score++; over = Arrays.stream(c).allMatch(v -> v == 0); }
    }

    private void grid(Ui u, int n) {
        int s = 140 / n;
        for (int i = 0; i < n * n; i++) {
            int k = i;
            String label = "";
            int color = 0xFF3A3A40;
            if (id == 2) label = c[i] == 1 ? "X" : c[i] == 2 ? "O" : "";
            if (id == 3) label = open[i] ? String.valueOf("ABCDEFGH".charAt(c[i])) : "?";
            if (id == 5 && (open[i] || over)) {
                int near = 0;
                for (int j = 0; j < 25; j++) if (Math.abs(j / 5 - i / 5) <= 1 && Math.abs(j % 5 - i % 5) <= 1) near += c[j];
                label = c[i] == 1 ? "TNT" : String.valueOf(near);
                color = c[i] == 1 ? 0xFFB03030 : 0xFF6B6B72;
            }
            if (id == 6 && i == food) { label = ":|"; color = 0xFF3FA34D; }
            if (id == 7 && c[i] == 1) color = 0xFFF2C14E;
            u.button(label, 6 + i % n * s, 30 + i / n * s, s - 2, s - 2, color, () -> tap(k));
        }
    }

    void draw(Ui u) {
        u.text(NAMES[id] + "  " + score, 76, 2, 0xFFFFFFFF);
        if (id == 0) {
            for (int[] o : objs) u.rect(12 + o[0] * 46, 20 + o[1], 36, 18, 0xFFB5651D);
            u.rect(18 + px * 46, 156, 24, 24, 0xFF2AA7A0);
        }
        if (id == 1) {
            u.rect(6, 30, 140, 140, 0xFF202024);
            for (int p : snake) u.rect(6 + p % 10 * 14, 30 + p / 10 * 14, 13, 13, 0xFF55CC55);
            u.rect(6 + food % 10 * 14, 30 + food / 10 * 14, 13, 13, 0xFFE04040);
        }
        if (id == 4) for (int i = 0; i < 16; i++) {
            u.rect(6 + i % 4 * 35, 30 + i / 4 * 35, 33, 33, c[i] == 0 ? 0xFF3A3A40 : 0xFFB8860B);
            if (c[i] > 0) u.text(String.valueOf(c[i]), 22 + i % 4 * 35, 42 + i / 4 * 35, 0xFFFFFFFF);
        }
        if (id == 2 || id == 6) grid(u, 3);
        if (id == 3) grid(u, 4);
        if (id == 5 || id == 7) grid(u, 5);
        if (id == 8) {
            u.text("Zahl 1-100: " + guess, 76, 60, 0xFFFFFFFF);
            if (score > 0) u.text(over ? "Richtig!" : "Zwischen " + lo + " und " + hi, 76, 80, 0xFFF2C14E);
            int[] steps = {-10, -1, 1, 10};
            for (int i = 0; i < 4; i++) { int s = steps[i]; u.button((s > 0 ? "+" : "") + s, 6 + i * 36, 100, 33, 22, 0xFF3A3A40,
                () -> guess = Math.max(1, Math.min(100, guess + s))); }
            u.button("Raten", 40, 130, 72, 22, 0xFF2D6CDF, () -> {
                if (over) return;
                score++;
                if (guess == food) over = true; else if (guess < food) lo = guess + 1; else hi = guess - 1;
            });
        }
        if (id == 9) u.button(over ? (score < 0 ? "Zu früh!" : score * 50 + " ms") : t < food ? "Warten..." : "JETZT!",
            16, 50, 120, 90, t < food ? 0xFFB03030 : 0xFF3FA34D, () -> {
                if (!over) { score = t < food ? -1 : t - food; over = true; }
            });
        if (id == 10) {
            int cell = 7, left = 41, top = 27;
            u.rect(left - 2, top - 2, 74, 144, 0xFF101018);
            for (int row = 0; row < 20; row++) for (int col = 0; col < 10; col++) {
                int value = c[row * 10 + col];
                u.rect(left + col * cell, top + row * cell, cell - 1, cell - 1, value == 0 ? 0xFF292930 : tetrisColor(value));
            }
            if (!over) for (int i = 0; i < 4; i++) {
                int[] p = pieceCell(i, pieceRotation);
                if (p[1] >= 0) u.rect(left + p[0] * cell, top + p[1] * cell, cell - 1, cell - 1, tetrisColor(piece + 1));
            }
            u.button("←", 7, 176, 27, 18, 0xFF3A3A40, () -> move(3));
            u.button("↻", 37, 176, 27, 18, 0xFF3A3A40, () -> move(0));
            u.button("↓", 67, 176, 27, 18, 0xFF3A3A40, () -> move(2));
            u.button("⤓", 127, 176, 20, 18, 0xFF2D6CDF, this::drop);
            u.text("Next", 133, 30, 0xFFAAAAAA);
            for (int i = 0; i < 4 && next >= 0; i++)
                u.rect(122 + TETRIS_SHAPES[next][i * 2] * 6, 42 + TETRIS_SHAPES[next][i * 2 + 1] * 6, 5, 5, tetrisColor(next + 1));
            u.text("Lvl " + (1 + lines / 5), 20, 30, 0xFFFFD60A);
            u.button("→", 97, 176, 27, 18, 0xFF3A3A40, () -> move(1));
        }
        if (id < 2 || id == 4) {
            u.button("<", 20, 182, 26, 16, 0xFF55555C, () -> move(3));
            u.button("^", 49, 182, 26, 16, 0xFF55555C, () -> move(0));
            u.button("v", 78, 182, 26, 16, 0xFF55555C, () -> move(2));
            u.button(">", 107, 182, 26, 16, 0xFF55555C, () -> move(1));
        }
        u.button(over ? "Nochmal" : "Neustart", 40, 201, 72, 16, 0xFF2D6CDF, this::reset);
    }

    private int tetrisColor(int value) {
        return switch (value) {
            case 1 -> 0xFF42C9D8; case 2 -> 0xFFE6D84A; case 3 -> 0xFFB05BE0;
            case 4 -> 0xFF5BCC66; case 5 -> 0xFF4F74DF; case 6 -> 0xFFDE8846; default -> 0xFFE04A5A;
        };
    }
}
