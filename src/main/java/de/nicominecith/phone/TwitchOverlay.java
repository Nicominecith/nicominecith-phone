package de.nicominecith.phone;

import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/** Camera-following Twitch chat panel with hologram and compact HUD layouts. */
final class TwitchOverlay {
    private static Store store;
    private static volatile TwitchChat chat;
    private static volatile boolean editing;
    private static volatile boolean phoneVisible;

    private TwitchOverlay() {}

    static void register(Store settings) {
        store = settings;
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("nicophone", "twitch_panel"), TwitchOverlay::render);
    }

    static TwitchChat chat() { return chat; }
    static void setPhoneVisible(boolean value) { phoneVisible = value; }
    static void setChat(TwitchChat value) { chat = value; }
    static void setEditing(boolean value) { editing = value; }

    static String mode() {
        String value = store == null ? "" : store.get("twitch.display");
        return value.isBlank() ? "hologram" : value;
    }

    static String modeLabel() {
        return switch (mode()) {
            case "overlay" -> "Overlay";
            case "off" -> "Aus";
            default -> "Hologramm";
        };
    }

    static void setMode(String value) {
        if (store != null) store.set("twitch.display", value);
    }

    private static String key(String mode, String axis) { return "twitch." + mode + "." + axis; }
    static int scale(String mode) { return clamp(parse(key(mode, "scale"), 100), 75, 150); }
    static int opacity(String mode) { return clamp(parse(key(mode, "opacity"), 82), 20, 100); }
    static double position(String mode, String axis) {
        double fallback = mode.equals("hologram") ? (axis.equals("x") ? 0.56 : 0.48) : (axis.equals("x") ? 0.77 : 0.02);
        try { return Math.max(0, Math.min(1, Double.parseDouble(store.get(key(mode, axis))))); }
        catch (RuntimeException e) { return fallback; }
    }
    static void setPosition(String mode, double x, double y) {
        if (store == null) return;
        store.set(key(mode, "x"), String.valueOf(Math.max(0, Math.min(1, x))));
        store.set(key(mode, "y"), String.valueOf(Math.max(0, Math.min(1, y))));
    }
    static void adjustScale(String mode, int delta) { if (store != null) store.set(key(mode, "scale"), String.valueOf(clamp(scale(mode) + delta, 75, 150))); }
    static void adjustOpacity(String mode, int delta) { if (store != null) store.set(key(mode, "opacity"), String.valueOf(clamp(opacity(mode) + delta, 20, 100))); }
    static void cycleScale(String mode) { if (store != null) store.set(key(mode, "scale"), String.valueOf(scale(mode) >= 150 ? 75 : scale(mode) + 10)); }
    static void cycleOpacity(String mode) { if (store != null) store.set(key(mode, "opacity"), String.valueOf(opacity(mode) >= 100 ? 20 : opacity(mode) + 10)); }
    static int panelWidth(String mode) { return (int) ((mode.equals("hologram") ? 184 : 210) * scale(mode) / 100.0); }
    static int panelHeight(String mode) { return (int) (82 * scale(mode) / 100.0); }
    private static int parse(String value, int fallback) { try { return Integer.parseInt(value); } catch (NumberFormatException e) { return fallback; } }
    private static int clamp(int value, int min, int max) { return Math.max(min, Math.min(max, value)); }

    static void cycleMode() {
        String next = switch (mode()) {
            case "hologram" -> "overlay";
            case "overlay" -> "off";
            default -> "hologram";
        };
        if (store != null) store.set("twitch.display", next);
    }

    private static void render(net.minecraft.client.gui.GuiGraphicsExtractor graphics) {
        Minecraft mc = Minecraft.getInstance();
        TwitchChat active = chat;
        if (store == null || active == null || editing || phoneVisible || mc.player == null
            || mc.gui.hud.isHidden() || mode().equals("off")) return;

        int width = mc.getWindow().getGuiScaledWidth();
        int height = mc.getWindow().getGuiScaledHeight();
        boolean hologram = mode().equals("hologram");
        int panelWidth = panelWidth(mode());
        int panelHeight = panelHeight(mode());
        int left = (int) ((width - panelWidth) * position(mode(), "x"));
        int top = (int) ((height - panelHeight) * position(mode(), "y"));
        drawCard(graphics, left, top, mode(), false);
    }

    static void drawCard(net.minecraft.client.gui.GuiGraphicsExtractor graphics, int left, int top, String layout, boolean preview) {
        Minecraft mc = Minecraft.getInstance();
        boolean hologram = layout.equals("hologram");
        int scale = scale(layout);
        int panelWidth = panelWidth(layout), panelHeight = panelHeight(layout);
        int alpha = opacity(layout) * 255 / 100;
        int bodyAlpha = alpha * (hologram ? 78 : 72) / 100;
        int edgeAlpha = alpha * 58 / 100;
        graphics.fill(left - 2, top - 2, left + panelWidth + 2, top + panelHeight + 2, edgeAlpha << 24 | 0x65CFFF);
        graphics.fill(left, top, left + panelWidth, top + panelHeight, bodyAlpha << 24 | (hologram ? 0x222838 : 0x14151B));
        int headerHeight = Math.max(14, 16 * scale / 100);
        graphics.fill(left, top, left + panelWidth, top + headerHeight, alpha << 24 | 0x59328A);
        String channel = store.get("twitch.channel");
        graphics.text(mc.font, (hologram ? "◈ Hologramm  " : "Twitch Overlay  ") + (channel.isBlank() ? "Chat" : "#" + channel), left + 6, top + 3, 0xFFFFFFFF);
        TwitchChat active = chat;
        List<String> lines = active == null ? List.of("Vorschau: Twitch-Chat", "Hier erscheinen die Nachrichten.", "Position durch Ziehen ändern.") : active.lines();
        int visible = Math.min(6, lines.size());
        for (int i = 0; i < visible; i++) {
            String line = lines.get(lines.size() - visible + i);
            String clipped = mc.font.plainSubstrByWidth(line, panelWidth - 12);
            graphics.text(mc.font, clipped, left + 6, top + headerHeight + 4 + i * 10 * scale / 100,
                active == null ? 0xFFF0F0F0 : active.colorForLine(line));
        }
    }
}
