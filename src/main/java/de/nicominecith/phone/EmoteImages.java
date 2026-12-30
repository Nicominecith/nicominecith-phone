package de.nicominecith.phone;

import java.awt.image.BufferedImage;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import javax.imageio.ImageIO;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Lädt Emote-Bilder (PNG, bei animierten das erste GIF-Bild) und zeichnet sie klein. */
final class EmoteImages {
    static final int H = 14;
    record Picture(int width, int[] pixels) {}
    private static final Picture NONE = new Picture(0, new int[0]);
    private static final Map<String, Picture> CACHE = new ConcurrentHashMap<>();
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8))
        .followRedirects(HttpClient.Redirect.NORMAL).build();
    private EmoteImages() {}

    /** null, solange das Bild lädt oder nicht lesbar ist. */
    static Picture get(TwitchEmotes.Emote emote) {
        Picture p = CACHE.get(emote.imageUrl());
        if (p == null) {
            CACHE.put(emote.imageUrl(), NONE);
            CompletableFuture.runAsync(() -> load(emote.imageUrl()));
            return null;
        }
        return p == NONE ? null : p;
    }

    private static void load(String url) {
        String[] tries = url.contains("7tv") ? new String[]{url + "/2x.png", url + "/2x.gif"} : new String[]{url};
        for (String address : tries) {
            try {
                HttpRequest request = HttpRequest.newBuilder(URI.create(address)).timeout(Duration.ofSeconds(15)).GET().build();
                HttpResponse<java.io.InputStream> response = HTTP.send(request, HttpResponse.BodyHandlers.ofInputStream());
                try (var in = response.body()) {
                    if (response.statusCode() != 200) continue;
                    BufferedImage img = ImageIO.read(in);
                    if (img == null) continue;
                    int w = Math.max(1, Math.min(H * 3, img.getWidth() * H / img.getHeight()));
                    int[] out = new int[w * H];
                    for (int i = 0; i < out.length; i++)
                        out[i] = img.getRGB(i % w * img.getWidth() / w, i / w * img.getHeight() / H);
                    CACHE.put(url, new Picture(w, out));
                    return;
                }
            } catch (Exception e) {
                System.err.println("[nicophone] Emote: " + e);
            }
        }
    }

    static void draw(GuiGraphicsExtractor g, Picture p, int x, int y) {
        for (int row = 0; row < H; row += 2)
            for (int col = 0, end; col < p.width(); col = end) {
                int color = p.pixels()[row * p.width() + col];
                for (end = col + 2; end < p.width() && p.pixels()[row * p.width() + end] == color; end += 2) { }
                if ((color >>> 24) > 100) g.fill(x + col, y + row, x + Math.min(end, p.width()), y + row + 2, color | 0xFF000000);
            }
    }
}
