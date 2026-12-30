package de.nicominecith.phone;

/** Zeichenfläche 152x220, ohne Minecraft-Abhängigkeit. */
interface Ui {
    void rect(int x, int y, int w, int h, int color);
    void text(String s, int cx, int y, int color);
    void button(String label, int x, int y, int w, int h, int color, Runnable action);
}
