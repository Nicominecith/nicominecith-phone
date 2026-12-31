package de.nicominecith.phone;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Gemeinsames Handy-Gerüst für Nachrichten und Twitch-Follows. */
abstract class PanelScreen extends Screen {
    static final int W = 172, ROW = 26;
    private record Hit(int x, int y, int w, int h, Runnable action) {}
    private final List<Hit> hits = new ArrayList<>();
    protected final Store store;
    protected final Screen parent;
    protected int x, y, h, scroll, maxScroll;

    PanelScreen(Store store, Screen parent, String title) {
        super(Component.literal(title));
        this.store = store;
        this.parent = parent;
    }

    protected void layout() {
        h = Math.min(264, height - 10);
        x = Controls.place(width, W, Controls.offset(store, "phone.dx"));
        y = Controls.place(height, h, Controls.offset(store, "phone.dy"));
    }

    protected static void card(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.fill(x + 2, y, x + w - 2, y + h, color);
        g.fill(x + 1, y + 1, x + 2, y + h - 1, color);
        g.fill(x + w - 2, y + 1, x + w - 1, y + h - 1, color);
        g.fill(x, y + 2, x + 1, y + h - 2, color);
        g.fill(x + w - 1, y + 2, x + w, y + h - 2, color);
    }

    protected void frame(GuiGraphicsExtractor g, String title, int accent) {
        hits.clear();
        card(g, x - 4, y - 5, W + 8, h + 10, 0xFF3A3A44);
        card(g, x - 2, y - 3, W + 4, h + 6, 0xFF050507);
        g.fill(x, y, x + W, y + h, 0xFF12131A);
        g.fill(x, y, x + W, y + 30, accent);
        g.fill(x, y + 30, x + W, y + 31, 0x60FFFFFF);
        g.text(font, Skin.time(store), x + 6, y + 4, 0xCCFFFFFF);
        g.centeredText(font, title, x + W / 2, y + 17, 0xFFFFFFFF);
    }

    protected void hit(int hx, int hy, int w, int hh, Runnable action) { hits.add(new Hit(hx, hy, w, hh, action)); }

    protected void pill(GuiGraphicsExtractor g, String label, int bx, int by, int w, int color, Runnable action) {
        card(g, bx, by + 1, w, 16, 0x80000000);
        card(g, bx, by, w, 16, color);
        g.fill(bx + 2, by + 1, bx + w - 2, by + 2, 0x50FFFFFF);
        g.centeredText(font, font.plainSubstrByWidth(label, w - 4), bx + w / 2, by + 4, 0xFFFFFFFF);
        hit(bx, by, w, 16, action);
    }

    /** Runder Buchstaben-Avatar in einer festen Farbe je Name. */
    protected void avatar(GuiGraphicsExtractor g, String name, int ax, int ay) {
        card(g, ax, ay, 18, 18, 0xFF000000 | (name.hashCode() & 0x7F7F7F) + 0x404040);
        g.centeredText(font, name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(java.util.Locale.ROOT), ax + 9, ay + 5, 0xFFFFFFFF);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        for (Hit hit : List.copyOf(hits))
            if (event.x() >= hit.x() && event.x() < hit.x() + hit.w() && event.y() >= hit.y() && event.y() < hit.y() + hit.h()) {
                Sounds.tap(store);
                hit.action().run();
                return true;
            }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        scroll = Math.max(0, Math.min(maxScroll, scroll - (int) (verticalAmount * 14)));
        return true;
    }

    @Override public void removed() { Phone.remember(this); }
    @Override public boolean isPauseScreen() { return false; }
}
