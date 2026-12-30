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

    static boolean allowed(Store store) {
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
        u.round(73, 95, 7, 7, 0xFFFFFFFF);
        u.rect(75, 97, 3, 3, 0xFF2D6CDF);
        float yaw = mc.player.getYRot() * (float) Math.PI / 180;
        u.rect(75 - Math.round((float) Math.sin(yaw) * 6), 97 + Math.round((float) Math.cos(yaw) * 6), 3, 3, 0xFF2D6CDF);
        u.text("N", 76, 20, 0xFFFFFFFF);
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
