package de.nicominecith.phone;

import java.util.Set;

/** App-Logos aus textures/icon. */
final class Icons {
    private static final Set<String> NAMES = Set.of("Tools", "SMP", "Würfel", "Münzwurf", "Spielzeit", "Ping", "WhatsApp", "Musik", "YouTube", "Maps", "Galerie", "Wecker", "Banking", "Shoppingliste", "Store", "Telefon", "Nachrichten", "Notizen", "Rechner", "Uhr", "Kalender", "Wetter", "Kompass", "Twitch", "Wallpaper", "Einstellungen", "Paint", "Kamera", "Text", "Tetris", "Nether", "Wegpunkte", "Werkzeug", "Block Runner", "Snake", "TicTacToe", "Memory", "2048", "Minensucher", "Creeper-Klick", "Lichter aus", "Zahlenraten", "Reaktion", "Taschenlampe", "Stacks", "Schere Stein Papier");

    static void draw(Ui u, String name, int x, int y, int px) {
        int size = px * 8 + 8;
        if (!NAMES.contains(name)) {
            u.round(x, y, size, size, 0xFF000000 | (name.hashCode() & 0x7F7F7F) + 0x303030);
            u.text(name.substring(0, 2), x + size / 2, y + size / 2 - 4, 0xFFFFFFFF);
            return;
        }
        String slug = name.toLowerCase(java.util.Locale.ROOT).replace("ü", "ue").replace("ö", "oe").replace("ä", "ae").replace(' ', '_');
        u.image("icon/" + slug, x, y, size, size);
    }
}
