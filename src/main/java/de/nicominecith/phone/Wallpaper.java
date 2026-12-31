package de.nicominecith.phone;

import java.awt.image.BufferedImage;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/** Zeichnet Farbverläufe oder eigene Bilder (PNG/JPG) ohne Textur-API. */
final class Wallpaper {
    private static final int[][] COLORS = {
        {0x1E3C72, 0x2A5298}, {0x42275A, 0x734B6D}, {0x134E5E, 0x71B280}, {0x232526, 0x414345}};
    private static final int W = 38, H = 62;
    private static String loaded = "";
    private static int[] pixels;

    static void draw(Ui u, Store store, int left, int top, int width, int height) {
        if (Phone.lowGraphics(store)) { u.rect(left, top, width, height, 0xFF1C2233); return; }
        String name = store.get("wallpaper").isEmpty() ? "mc1" : store.get("wallpaper");
        if (name.matches("mc[1-4]")) { u.image("wallpaper/" + name, left, top, width, height); return; }
        if (!name.equals(loaded)) load(store.walls, name);
        if (pixels != null) {
            for (int row = 0; row < H; row++)
                for (int col = 0, end; col < W; col = end) {
                    int color = pixels[row * W + col];
                    for (end = col + 1; end < W && pixels[row * W + end] == color; end++) { }
                    int x0 = col * width / W, y0 = row * height / H;
                    u.rect(left + x0, top + y0, end * width / W - x0, (row + 1) * height / H - y0, color);
                }
            return;
        }
        int[] c = COLORS[name.matches("[0-3]") ? Integer.parseInt(name) : 0];
        for (int row = 0; row < height; row++) {
            int color = 0xFF000000;
            for (int shift = 0; shift <= 16; shift += 8) {
                int a = c[0] >> shift & 255, b = c[1] >> shift & 255;
                color |= a + (b - a) * row / height << shift;
            }
            u.rect(left, top + row, width, 1, color);
        }
    }

    private static void load(Path dir, String name) {
        loaded = name;
        pixels = null;
        if (name.length() < 2) return;
        try {
            BufferedImage img = ImageIO.read(dir.resolve(name).toFile());
            if (img == null) return;
            // Mittig zuschneiden und etwas abdunkeln, damit Text lesbar bleibt
            int cw = Math.max(1, Math.min(img.getWidth(), img.getHeight() * W / H));
            int ch = Math.max(1, Math.min(img.getHeight(), img.getWidth() * H / W));
            int[] out = new int[W * H];
            for (int i = 0; i < out.length; i++) {
                int rgb = img.getRGB((img.getWidth() - cw) / 2 + i % W * cw / W, (img.getHeight() - ch) / 2 + i / W * ch / H);
                out[i] = 0xFF000000 | (rgb >> 1 & 0x7F7F7F) + (rgb >> 2 & 0x3F3F3F) & 0xFFF0F0F0;
            }
            pixels = out;
        } catch (Exception e) {
            System.err.println("[nicophone] Wallpaper nicht lesbar: " + e);
        }
    }
}
