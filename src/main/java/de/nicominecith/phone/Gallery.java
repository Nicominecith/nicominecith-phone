package de.nicominecith.phone;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import javax.imageio.ImageIO;

/** Vorschau der eigenen Minecraft-Screenshots, neueste zuerst. */
final class Gallery {
    private static final int W = 72, H = 40;
    private List<Path> files = List.of();
    private final int[] pixels = new int[W * H];
    private int index;
    private boolean ok;

    Gallery(Path dir) {
        try (var list = Files.list(dir)) {
            files = list.filter(p -> p.toString().endsWith(".png")).sorted(java.util.Comparator.reverseOrder()).toList();
        } catch (IOException e) { files = List.of(); }
        load();
    }

    private void load() {
        ok = false;
        if (files.isEmpty()) return;
        try {
            BufferedImage img = ImageIO.read(files.get(index).toFile());
            if (img == null) return;
            for (int i = 0; i < pixels.length; i++)
                pixels[i] = 0xFF000000 | img.getRGB(i % W * img.getWidth() / W, i / W * img.getHeight() / H);
            ok = true;
        } catch (IOException e) { System.err.println("[nicophone] " + e); }
    }

    private void move(int step) { index = Math.floorMod(index + step, files.size()); load(); }

    void draw(Ui u) {
        if (files.isEmpty()) { u.text("Noch keine Screenshots", 76, 80, 0xFFFFFFFF); return; }
        if (ok) for (int i = 0; i < pixels.length; i++) u.rect(4 + i % W * 2, 40 + i / W * 2, 2, 2, pixels[i]);
        else u.text("Bild nicht lesbar", 76, 76, 0xFFFFAAAA);
        u.text((index + 1) + " / " + files.size(), 76, 130, 0xFFBBBBBB);
        u.button("<", 20, 150, 40, 20, 0xFF3A3A40, () -> move(-1));
        u.button(">", 92, 150, 40, 20, 0xFF3A3A40, () -> move(1));
    }
}
