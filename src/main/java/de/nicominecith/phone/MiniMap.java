package de.nicominecith.phone;

import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;

/** Karte im Handy. Auf Servern gesperrt, außer selbst freigeschaltet. */
final class MiniMap {
    /** Diese Server bleiben immer gesperrt. */
    private static final List<String> NEVER = List.of("hugosmp.net", "hugo-smp.net", "windsmp.net", "windsmp.eu", "windsmp.minecra.fr");
    private static final int W = 70, H = 80;
    private final int[] pixels = new int[W * H];
    private long updated;
    int zoom = 1;

    private static long checked;
    private static boolean cached;

    /** Nur jede Sekunde prüfen statt in jedem Bild die Datei zu lesen. */
    static boolean allowed(Store store) {
        if (System.currentTimeMillis() - checked > 1000) {
            cached = check(store);
            checked = System.currentTimeMillis();
        }
        return cached;
    }

    private static boolean check(Store store) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.hasSingleplayerServer()) return true;
        var server = mc.getCurrentServer();
        if (server == null) return false;
        String host = server.ip.toLowerCase(Locale.ROOT).trim().replaceFirst(":\\d+$", "").replaceFirst("\\.$", "");
        if (NEVER.stream().anyMatch(d -> host.equals(d) || host.endsWith("." + d))) return false;
        try {
            return Files.readAllLines(store.dir.resolve("maps_erlaubt.txt")).stream()
                .anyMatch(line -> line.trim().equalsIgnoreCase(host));
        } catch (IOException e) { return false; }
    }

    void draw(Ui u) {
        var mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (System.currentTimeMillis() - updated > 500) update();
        for (int row = 0; row < H; row++)
            for (int col = 0, end; col < W; col = end) {
                int color = pixels[row * W + col];
                for (end = col + 1; end < W && pixels[row * W + end] == color; end++) { }
                u.rect(6 + col * 2, 18 + row * 2, (end - col) * 2, 2, color);
            }
        float yaw = mc.player.getYRot() * (float) Math.PI / 180;
        float fx = -(float) Math.sin(yaw), fz = (float) Math.cos(yaw);
        u.round(70, 92, 13, 13, 0x552D6CDF);
        for (int k = 0; k <= 7; k++) {
            int half = (7 - k) / 2;
            for (int side = -half; side <= half; side++)
                u.rect(75 + Math.round(fx * (k - 2) - fz * side), 97 + Math.round(fz * (k - 2) + fx * side), 2, 2, 0xFF1A73E8);
        }
        u.round(6, 18, 140, 14, 0xEEFFFFFF);
        String[] dirs = {"Süden", "Westen", "Norden", "Osten"};
        u.text("Blick: " + dirs[Math.floorMod(Math.round(mc.player.getYRot() / 90f), 4)] + "  (N oben)", 76, 21, 0xFF303040);
        if (target != null) {
            int dx = target[0] - mc.player.getBlockX(), dz = target[1] - mc.player.getBlockZ();
            int px = Math.max(8, Math.min(140, 76 + dx / zoom * 2)), py = Math.max(36, Math.min(166, 98 + dz / zoom * 2));
            u.round(px - 3, py - 8, 7, 7, 0xFFEA4335);
            u.rect(px, py - 2, 1, 4, 0xFFEA4335);
            u.round(36, 164, 80, 12, 0xEE000000);
            u.text("Ziel: " + (int) Math.hypot(dx, dz) + " m", 76, 166, 0xFFFFFFFF);
        }
    }

    /** Gespeichertes Ziel als {x, z}. */
    private int[] target;

    void load(Store store) {
        String[] parts = store.get("map.target").split(",");
        try { target = new int[]{Integer.parseInt(parts[0]), Integer.parseInt(parts[1])}; }
        catch (RuntimeException e) { target = null; }
    }

    private void update() {
        updated = System.currentTimeMillis();
        var mc = Minecraft.getInstance();
        var level = mc.player.level();
        var pos = new BlockPos.MutableBlockPos();
        for (int col = 0; col < W; col++) {
            int north = 0;
            for (int row = -1; row < H; row++) {
                int bx = mc.player.getBlockX() + (col - W / 2) * zoom;
                int bz = mc.player.getBlockZ() + (row - H / 2) * zoom;
                int top = level.getHeight(Heightmap.Types.WORLD_SURFACE, bx, bz) - 1;
                pos.set(bx, top, bz);
                int rgb = level.getBlockState(pos).getMapColor(level, pos).col;
                if (row >= 0) {
                    int light = top > north ? 100 : top < north ? 72 : 86;
                    pixels[row * W + col] = rgb == 0 ? 0xFF20232D : 0xFF000000
                        | (rgb >> 16 & 255) * light / 100 << 16 | (rgb >> 8 & 255) * light / 100 << 8 | (rgb & 255) * light / 100;
                }
                north = top;
            }
        }
    }
}
