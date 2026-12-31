package de.nicominecith.phone;

import net.minecraft.client.Minecraft;

/** Der eine verbundene Chat. Alle Bildschirme lesen ihn von hier. */
final class TwitchSession {
    private static volatile TwitchChat chat;
    private static volatile String wanted = "";
    private TwitchSession() {}
    static TwitchChat chat() { return chat; }
    static void setChat(TwitchChat value) {
        if (chat != null && chat != value) chat.close();
        chat = value;
        if (value == null) wanted = "";
    }

    /** Verbindet mit Anmeldung, sonst zum Mitlesen. Bleibt nie ohne Antwort hängen. */
    static void connect(Store store, String channel) {
        String name = channel.trim().toLowerCase(java.util.Locale.ROOT).replace("#", "");
        if (!name.matches("[a-z0-9_]{1,25}")) return;
        TwitchChat old = chat;
        if (old != null && old.channel().equals(name) && !old.failed()) return;
        wanted = name;
        // Läuft noch eine Anmeldung, wird sofort anonym verbunden
        if (!TwitchOAuth.loggedIn(store) || TwitchOAuth.working()) { start(name, "", ""); return; }
        TwitchOAuth.withValidToken(store, (user, token) ->
            Minecraft.getInstance().execute(() -> start(name, user, token)));
    }

    private static void start(String name, String user, String token) {
        if (!wanted.equals(name)) return;
        TwitchChat next = new TwitchChat();
        next.connect(name, user, token);
        setChat(next);
        if (!token.isBlank()) TwitchEmotes.load(name, token);
    }
}
