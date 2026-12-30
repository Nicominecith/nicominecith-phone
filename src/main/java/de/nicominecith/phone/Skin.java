package de.nicominecith.phone;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** Gehäuse und Uhrzeit nach den Einstellungen. */
final class Skin {
    static final String[] CASES = {"Stein", "Holz", "Gold", "Diamant", "Obsidian"};
    private static final int[][] COLORS = {
        {0xFF6E6E73, 0xFF5A5A60}, {0xFFA0713F, 0xFF855C33}, {0xFFE8B923, 0xFFC99A12},
        {0xFF4FD6D0, 0xFF36B5B0}, {0xFF2A2138, 0xFF18121F}};

    static int index(Store s) { return s.get("case").matches("[0-4]") ? Integer.parseInt(s.get("case")) : 0; }

    static void frame(Ui u, Store s, int x, int y, int w, int h) {
        int[] c = COLORS[index(s)];
        u.round(x + w, y + 46, 4, 28, c[1]);
        u.round(x - 4, y + 36, 4, 16, c[1]);
        u.round(x - 3, y - 3, w + 6, h + 6, c[1]);
        u.round(x - 1, y - 1, w + 2, h + 2, c[0]);
        u.round(x + 3, y + 3, w - 6, h - 6, 0xFF0B0B10);
    }

    static String time(Store s) {
        return LocalTime.now().format(DateTimeFormatter.ofPattern(s.get("clock12").equals("true") ? "h:mm a" : "HH:mm", Locale.US));
    }
}
