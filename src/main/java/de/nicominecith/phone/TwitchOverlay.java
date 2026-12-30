package de.nicominecith.phone;

import java.util.List;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/** Camera-following Twitch chat panel with hologram and compact HUD layouts. */
final class TwitchOverlay {
    private static Store store;
    private static volatile TwitchChat chat;

    private TwitchOverlay() {}

    static void register(Store settings) {
        store = settings;
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("nicophone", "twitch_panel"),
            (graphics, deltaTracker) -> render(graphics));
    }

    static TwitchChat chat() { return chat; }
    static void setChat(TwitchChat value) { chat = value; }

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
        if (store == null || active == null || mc.player == null || mc.gui.hud.isHidden() || mode().equals("off")) return;

        int width = mc.getWindow().getGuiScaledWidth();
        int height = mc.getWindow().getGuiScaledHeight();
        boolean hologram = mode().equals("hologram");
        int panelWidth = hologram ? 184 : 210;
        int panelHeight = 82;
        int left = hologram ? width / 2 + 52 : width - panelWidth - 10;
        int top = hologram ? height / 2 - 18 : 12;
        int background = hologram ? 0xC9222838 : 0xB814151B;
        graphics.fill(left - 2, top - 2, left + panelWidth + 2, top + panelHeight + 2, 0x8865CFFF);
        graphics.fill(left, top, left + panelWidth, top + panelHeight, background);
        graphics.fill(left, top, left + panelWidth, top + 16, 0xFF59328A);
        String channel = store.get("twitch.channel");
        graphics.text(mc.font, (hologram ? "◈ Hologramm  " : "Twitch Overlay  ") + (channel.isBlank() ? "Chat" : "#" + channel), left + 6, top + 4, 0xFFFFFFFF);
        List<String> lines = active.lines();
        int visible = Math.min(6, lines.size());
        for (int i = 0; i < visible; i++) {
            String line = lines.get(lines.size() - visible + i);
            String clipped = mc.font.plainSubstrByWidth(line, panelWidth - 12);
            graphics.text(mc.font, clipped, left + 6, top + 20 + i * 10, 0xFFF0F0F0);
        }
        if (lines.isEmpty()) graphics.text(mc.font, "Warte auf Chatnachrichten ...", left + 6, top + 24, 0xFFCCCCCC);
    }
}
