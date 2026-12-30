package de.nicominecith.phone;

import java.util.Map;

/** Eigene 8x8-Pixel-Logos: Hintergrundfarbe und Muster (eine Zeile = zwei Hex-Zeichen). */
final class Icons {
    private record Icon(int color, String bits) {}

    private static Icon i(int color, String bits) { return new Icon(0xFF000000 | color, bits); }

    private static final Map<String, Icon> ALL = Map.ofEntries(
        Map.entry("Store", i(0x2D6CDF, "18247EFFDBFFFF7E")),
        Map.entry("Telefon", i(0x34A853, "60F0F060606C1E0E")),
        Map.entry("Nachrichten", i(0x30B0C7, "007EFFFFFF7E6040")),
        Map.entry("Notizen", i(0xD9A400, "7E7E427E427E727E")),
        Map.entry("Rechner", i(0x555560, "7E427E00DB00DBDB")),
        Map.entry("Uhr", i(0x202028, "3C4291919D81423C")),
        Map.entry("Kalender", i(0xD64541, "66FF81ADADB581FF")),
        Map.entry("Wetter", i(0x3A8DDE, "060F366F81FF7E00")),
        Map.entry("Kompass", i(0x8E5B3A, "3C428995A991423C")),
        Map.entry("Twitch", i(0x7D4CDB, "FF81A5A5810E1810")),
        Map.entry("Wallpaper", i(0x2E8B57, "FF81859DA1D3FFFF")),
        Map.entry("Einstellungen", i(0x70707A, "185A3CE7E73C5A18")),
        Map.entry("Nether", i(0x8B1E1E, "7E5A424242425A7E")),
        Map.entry("Wegpunkte", i(0xE0662F, "3C7E66667E3C1818")),
        Map.entry("Werkzeug", i(0x4A6FA5, "788CC6450B101020")),
        Map.entry("Block Runner", i(0xB5651D, "181800FEB8285C86")),
        Map.entry("Snake", i(0x1E6B30, "00F8087840780600")),
        Map.entry("TicTacToe", i(0x6A3D9A, "A55A5AA518242418")),
        Map.entry("Memory", i(0xC2457A, "E7A5E700E7A5E700")),
        Map.entry("2048", i(0xB8860B, "EEAAEE0077550077")),
        Map.entry("Minensucher", i(0x3F4A55, "040818FFBDFF7E3C")),
        Map.entry("Creeper-Klick", i(0x3FA34D, "00666618183C3C24")),
        Map.entry("Lichter aus", i(0x2B2B55, "3C7E7E7E3C183C18")),
        Map.entry("Zahlenraten", i(0x007C89, "3C660C1818001818")),
        Map.entry("Reaktion", i(0xC0392B, "0E1C38FE1C387060")));

    static void draw(Ui u, String name, int x, int y, int px) {
        Icon icon = ALL.getOrDefault(name, i(0x555560, "7E4242424242427E"));
        int size = px * 8 + 8;
        u.rect(x + 1, y, size - 2, size, icon.color);
        u.rect(x, y + 1, size, size - 2, icon.color);
        u.rect(x + 1, y + 1, size - 2, 2, 0x55FFFFFF);
        u.rect(x + 1, y + size - 3, size - 2, 2, 0x55000000);
        for (int row = 0; row < 8; row++) {
            int line = Integer.parseInt(icon.bits.substring(row * 2, row * 2 + 2), 16);
            for (int col = 0; col < 8; col++)
                if ((line & 128 >> col) != 0) u.rect(x + 4 + col * px, y + 4 + row * px, px, px, 0xFFFFFFFF);
        }
        // Keep every icon recognizable even with resource packs or tiny GUI scales
        // that make the 8x8 pixel mark hard to see.
        String mark = switch (name) {
            case "Store" -> "$";
            case "Telefon" -> "P";
            case "Nachrichten" -> "M";
            case "Notizen" -> "N";
            case "Rechner" -> "=";
            case "Uhr" -> "U";
            case "Kalender" -> "K";
            case "Wetter" -> "W";
            case "Kompass" -> "+";
            case "Twitch" -> "T";
            case "Wallpaper" -> "W";
            case "Einstellungen" -> "E";
            case "Nether" -> "N";
            case "Wegpunkte" -> "W";
            case "Werkzeug" -> "X";
            default -> name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(java.util.Locale.ROOT);
        };
        u.text(mark, x + size / 2, y + size / 2 - 5, 0xFFFFFFFF);
    }
}
