package de.nicominecith.phone;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.*;
import java.util.ArrayDeque;
import java.util.Arrays;
import javax.imageio.ImageIO;

/** Zeichenfläche und Werkzeuge der Paint-App, ohne Minecraft-Abhängigkeit. */
final class PaintCanvas {
    enum Tool { PEN, ERASER, FILL }
    static final int COLS = 48, ROWS = 40, CELL = 3, WHITE = 0xFFFFFFFF;
    static final int[] COLORS = {
        0xFF202024, 0xFFFFFFFF, 0xFF8E8E93, 0xFFE44848, 0xFFF28C38, 0xFFF2C14E,
        0xFF39A96B, 0xFF4CC9F0, 0xFF4387E8, 0xFF8B5CF6, 0xFFF472B6, 0xFF8B5A2B};

    final int[] pixels = new int[COLS * ROWS];
    int color = COLORS[0], size = 1;
    Tool tool = Tool.PEN;
    private final ArrayDeque<int[]> history = new ArrayDeque<>();
    private int lastCol, lastRow;

    PaintCanvas() { Arrays.fill(pixels, WHITE); }

    private void remember() {
        history.push(pixels.clone());
        if (history.size() > 30) history.removeLast();
    }

    /** Beginn eines Strichs (ein Schritt für "Zurück"). */
    void press(int col, int row) {
        remember();
        if (tool == Tool.FILL) { fill(col, row); return; }
        lastCol = col;
        lastRow = row;
        stamp(col, row);
    }

    /** Verbindet mit dem letzten Punkt, damit schnelle Mausbewegungen keine Lücken lassen. */
    void drag(int col, int row) {
        if (tool == Tool.FILL) return;
        int steps = Math.max(Math.abs(col - lastCol), Math.abs(row - lastRow));
        for (int i = 1; i <= steps; i++)
            stamp(lastCol + Math.round((col - lastCol) * i / (float) steps),
                  lastRow + Math.round((row - lastRow) * i / (float) steps));
        lastCol = col;
        lastRow = row;
    }

    private void stamp(int col, int row) {
        int paint = tool == Tool.ERASER ? WHITE : color;
        for (int r = row - (size - 1) / 2; r <= row + size / 2; r++)
            for (int c = col - (size - 1) / 2; c <= col + size / 2; c++)
                if (c >= 0 && c < COLS && r >= 0 && r < ROWS) pixels[r * COLS + c] = paint;
    }

    private void fill(int col, int row) {
        if (col < 0 || col >= COLS || row < 0 || row >= ROWS) return;
        int old = pixels[row * COLS + col];
        if (old == color) return;
        var todo = new ArrayDeque<Integer>();
        todo.push(row * COLS + col);
        while (!todo.isEmpty()) {
            int i = todo.pop();
            if (pixels[i] != old) continue;
            pixels[i] = color;
            if (i % COLS > 0) todo.push(i - 1);
            if (i % COLS < COLS - 1) todo.push(i + 1);
            if (i >= COLS) todo.push(i - COLS);
            if (i < COLS * (ROWS - 1)) todo.push(i + COLS);
        }
    }

    void clear() { remember(); Arrays.fill(pixels, WHITE); }

    void undo() {
        if (!history.isEmpty()) System.arraycopy(history.pop(), 0, pixels, 0, pixels.length);
    }

    void load(Path file) {
        if (!Files.exists(file)) return;
        try {
            BufferedImage img = ImageIO.read(file.toFile());
            if (img != null && img.getWidth() == COLS && img.getHeight() == ROWS)
                img.getRGB(0, 0, COLS, ROWS, pixels, 0, COLS);
        } catch (IOException e) { System.err.println("[nicophone] " + e); }
    }

    /** Speichert als PNG, jedes Feld wird scale x scale Pixel groß. */
    void write(Path file, int scale) throws IOException {
        var img = new BufferedImage(COLS * scale, ROWS * scale, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < img.getHeight(); y++)
            for (int x = 0; x < img.getWidth(); x++)
                img.setRGB(x, y, pixels[y / scale * COLS + x / scale]);
        Files.createDirectories(file.getParent());
        ImageIO.write(img, "png", file.toFile());
    }
}
