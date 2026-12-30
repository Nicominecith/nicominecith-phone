package de.nicominecith.phone;

/** Zeichenfläche 152x220, ohne Minecraft-Abhängigkeit. */
interface Ui {
    void rect(int x, int y, int w, int h, int color);
    void text(String s, int cx, int y, int color);
    /** Rechteck mit runden Ecken, ohne Überlappung (wichtig bei Transparenz). */
    default void round(int x, int y, int w, int h, int color) {
        if (w < 6 || h < 6) { rect(x, y, w, h, color); return; }
        rect(x + 2, y, w - 4, 1, color);
        rect(x + 1, y + 1, w - 2, 1, color);
        rect(x, y + 2, w, h - 4, color);
        rect(x + 1, y + h - 2, w - 2, 1, color);
        rect(x + 2, y + h - 1, w - 4, 1, color);
    }
    /** Bild aus assets/nicophone/textures, ohne Endung. */
    default void image(String name, int x, int y, int w, int h) { }
    void button(String label, int x, int y, int w, int h, int color, Runnable action);
}
