package de.nicominecith.phone;

import java.util.Set;

/** App-Logos aus textures/icon. */
final class Icons {
    private static final Set<String> NAMES = Set.of("Würfel", "Münzwurf", "Spielzeit", "Ping", "WhatsApp", "Musik", "YouTube", "Maps", "Galerie", "Wecker", "Banking", "Shoppingliste", "Store", "Telefon", "Nachrichten", "Notizen", "Rechner", "Uhr", "Kalender", "Wetter", "Kompass", "Twitch", "Wallpaper", "Einstellungen", "Paint", "Kamera", "Text", "Tetris", "Nether", "Wegpunkte", "Werkzeug", "Block Runner", "Snake", "TicTacToe", "Memory", "2048", "Minensucher", "Creeper-Klick", "Lichter aus", "Zahlenraten", "Reaktion", "Taschenlampe", "Stacks", "Schere Stein Papier");

    static void draw(Ui u, String name, int x, int y, int px) {
        int size = px * 8 + 8;
        if (!NAMES.contains(name)) { u.round(x, y, size, size, 0xFF55555F); return; }
        String slug = name.toLowerCase(java.util.Locale.ROOT).replace("ü", "ue").replace("ö", "oe").replace("ä", "ae").replace(' ', '_');
        u.image("icon/" + slug, x, y, size, size);
    }
}
