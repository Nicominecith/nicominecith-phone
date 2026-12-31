package de.nicominecith.phone;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Modul-Einstellungen im Stil der NoRisk-Module. */
final class SettingsScreen extends Screen {
    private static final int HEAD = 30, ROW = 17, CONTROL = 130;
    private enum Kind { SECTION, CHECK, CHOICE, SLIDER, KEY, BUTTON }
    private record Row(Kind kind, String name, String key, boolean byDefault, String[] values, KeyMapping mapping, Runnable action) {}

    private final Store store;
    private final Screen parent;
    private final List<Row> rows = new ArrayList<>();
    private KeyMapping waiting;
    private boolean sliding;
    private int scroll;

    SettingsScreen(Store store, Screen parent) {
        super(Component.literal("Nicos Phone"));
        this.store = store;
        this.parent = parent;
        section("DISPLAY");
        check("Video-Overlay", "pip", true);
        rows.add(new Row(Kind.SLIDER, "Overlay-Größe", "pip.w", false, null, null, null));
        check("Chat im Overlay", "pip.chat", true);
        choice("Overlay-Ecke", "pip.corner", "Oben rechts", "Oben links", "Unten rechts", "Unten links");
        choice("Gehäuse", "case", Skin.CASES);
        choice("Ausrichtung", "phone.orientation", "Hoch", "Quer");
        section("SETTINGS");
        check("Low-Grafik-Modus", "lowgfx", false);
        check("Animationen", "anim", true);
        check("Handy-Töne", "sounds", true);
        check("App-Namen anzeigen", "home.labels", true);
        check("12-Stunden-Uhr", "clock12", false);
        section("TASTEN");
        rows.add(new Row(Kind.KEY, "Handy öffnen", "", false, null, Controls.open, null));
        rows.add(new Row(Kind.KEY, "Handy drehen", "", false, null, Controls.rotate, null));
        section("AKTIONEN");
        button("Handy zentrieren", () -> { store.set("phone.dx", "0"); store.set("phone.dy", "0"); });
        button("Overlay-Position zurücksetzen", () -> { store.set("pip.x", ""); store.set("pip.y", ""); });
        button("Twitch abmelden", () -> TwitchOAuth.logout(store));
    }

    private void section(String name) { rows.add(new Row(Kind.SECTION, name, "", false, null, null, null)); }
    private void check(String name, String key, boolean byDefault) { rows.add(new Row(Kind.CHECK, name, key, byDefault, null, null, null)); }
    private void choice(String name, String key, String... values) { rows.add(new Row(Kind.CHOICE, name, key, false, values, null, null)); }
    private void button(String name, Runnable action) { rows.add(new Row(Kind.BUTTON, name, "", false, null, null, action)); }

    /** Gespeichert wird die Nummer der Auswahl. */
    static int pick(Store store, String key, int count) {
        String v = store.get(key);
        return v.matches("\\d") && Integer.parseInt(v) < count ? Integer.parseInt(v) : 0;
    }

    private boolean on(Row r) { return store.get(r.key()).isEmpty() ? r.byDefault() : store.get(r.key()).equals("true"); }

    private int index(Row r) {
        if (r.key().equals("phone.orientation")) return store.get(r.key()).equals("landscape") ? 1 : 0;
        return pick(store, r.key(), r.values().length);
    }

    private void turn(Row r, int step) {
        int next = Math.floorMod(index(r) + step, r.values().length);
        if (r.key().equals("phone.orientation")) store.set(r.key(), next == 1 ? "landscape" : "portrait");
        else store.set(r.key(), String.valueOf(next));
        if (r.key().equals("pip.corner")) { store.set("pip.x", ""); store.set("pip.y", ""); }
    }

    private int pw() { return Math.min(430, width - 16); }
    private int ph() { return Math.min(320, height - 16); }
    private int left() { return (width - pw()) / 2; }
    private int top() { return (height - ph()) / 2; }
    private int listTop() { return top() + HEAD + 24; }
    private int listBottom() { return top() + ph() - 6; }
    private int controlX() { return left() + pw() - CONTROL - 12; }
    private int maxScroll() { return Math.max(0, rows.size() * ROW - (listBottom() - listTop())); }

    private void box(GuiGraphicsExtractor g, int x, int y, int w, int h, int fill) {
        g.fill(x, y, x + w, y + h, 0x90FFFFFF);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        int x = left(), y = top(), w = pw();
        scroll = Math.max(0, Math.min(maxScroll(), scroll));
        g.fill(x, y, x + w, y + ph(), 0xD01C2420);
        g.fill(x, y + HEAD, x + w, y + HEAD + 1, 0x40FFFFFF);
        g.text(font, "< NICOS PHONE", x + 12, y + 11, 0xFFFFFFFF);
        boolean enabled = !store.get("module.enabled").equals("false");
        g.fill(x + w - 126, y + 6, x + w - 96, y + 24, enabled ? 0xFF3FA84A : 0xFF777777);
        g.centeredText(font, enabled ? "ON" : "OFF", x + w - 111, y + 11, 0xFFFFFFFF);
        g.fill(x + w - 92, y + 6, x + w - 8, y + 24, 0xFF666A68);
        g.centeredText(font, "ZURÜCKSETZEN", x + w - 50, y + 11, 0xFFFFFFFF);
        g.text(font, "Smartphone mit Apps, Spielen und Twitch", x + 12, y + HEAD + 9, 0xFFDDDDDD);
        g.fill(x + 12, y + HEAD + 21, x + w - 12, y + HEAD + 22, 0x50FFFFFF);

        g.enableScissor(x, listTop(), x + w, listBottom());
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            int ry = listTop() + i * ROW - scroll, cx = controlX();
            if (r.kind() == Kind.SECTION) {
                g.fill(x + 12, ry + 8, x + 26, ry + 9, 0x50FFFFFF);
                g.text(font, r.name(), x + 32, ry + 5, 0xFFFFFFFF);
                g.fill(x + 38 + font.width(r.name()), ry + 8, x + w - 12, ry + 9, 0x50FFFFFF);
                continue;
            }
            g.text(font, r.name(), x + 12, ry + 5, 0xFFEEEEEE);
            switch (r.kind()) {
                case CHECK -> {
                    box(g, cx + CONTROL - 14, ry + 2, 14, 13, 0xFF35403A);
                    if (on(r)) g.centeredText(font, "✔", cx + CONTROL - 7, ry + 5, 0xFFFFFFFF);
                }
                case CHOICE -> {
                    box(g, cx, ry + 1, CONTROL, 15, 0xFF59625D);
                    g.text(font, "<", cx + 5, ry + 5, 0xFFFFFFFF);
                    g.centeredText(font, r.values()[index(r)], cx + CONTROL / 2, ry + 5, 0xFFFFFFFF);
                    g.text(font, ">", cx + CONTROL - 10, ry + 5, 0xFFFFFFFF);
                }
                case SLIDER -> {
                    int value = TwitchBrowserScreen.miniWidth(store);
                    box(g, cx, ry + 1, 38, 15, 0xFF35403A);
                    g.centeredText(font, String.valueOf(value), cx + 19, ry + 5, 0xFFFFFFFF);
                    g.fill(cx + 46, ry + 8, cx + CONTROL, ry + 9, 0xFFAAAAAA);
                    int knob = cx + 46 + (value - 80) * (CONTROL - 50) / 180;
                    g.fill(knob, ry + 3, knob + 4, ry + 14, 0xFFFFFFFF);
                }
                case KEY, BUTTON -> {
                    box(g, cx, ry + 1, CONTROL, 15, 0xFF59625D);
                    String label = r.kind() == Kind.BUTTON ? "Ausführen"
                        : waiting == r.mapping() ? "> Taste drücken <" : r.mapping().getTranslatedKeyMessage().getString();
                    g.centeredText(font, label, cx + CONTROL / 2, ry + 5, 0xFFFFFFFF);
                }
                default -> { }
            }
        }
        g.disableScissor();
        super.extractRenderState(g);
    }

    private void slide(double mx) {
        double part = Math.max(0, Math.min(1, (mx - controlX() - 46) / (CONTROL - 50)));
        store.set("pip.w", String.valueOf(80 + (int) Math.round(part * 180)));
    }

    private void reset() {
        for (Row r : rows) if (!r.key().isEmpty()) store.set(r.key(), "");
        for (String key : new String[]{"pip.x", "pip.y", "phone.dx", "phone.dy"}) store.set(key, "");
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        int x = left(), y = top(), w = pw();
        waiting = null;
        if (my >= y && my < y + HEAD) {
            if (mx >= x && mx < x + 100) onClose();
            else if (mx >= x + w - 126 && mx < x + w - 96) {
                store.set("module.enabled", String.valueOf(store.get("module.enabled").equals("false")));
            } else if (mx >= x + w - 92 && mx < x + w - 8) reset();
            return true;
        }
        if (my < listTop() || my >= listBottom() || mx < controlX() || mx >= controlX() + CONTROL) return true;
        int i = (int) (my - listTop() + scroll) / ROW;
        if (i < 0 || i >= rows.size() || rows.get(i).kind() == Kind.SECTION) return true;
        Row r = rows.get(i);
        Sounds.tap(store);
        switch (r.kind()) {
            case CHECK -> { boolean next = !on(r); store.set(r.key(), String.valueOf(next)); Sounds.toggle(store, next); }
            case CHOICE -> turn(r, mx < controlX() + CONTROL / 2 ? -1 : 1);
            case SLIDER -> { sliding = true; slide(mx); }
            case KEY -> waiting = r.mapping();
            case BUTTON -> r.action().run();
            default -> { }
        }
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (sliding) slide(event.x());
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        sliding = false;
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) (verticalAmount * ROW)));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (waiting == null) return super.keyPressed(event);
        if (event.key() != 256) try { // ESC bricht ab
            var key = (InputConstants.Key) InputConstants.class.getMethod("getKey", KeyEvent.class).invoke(null, event);
            waiting.setKey(key);
            KeyMapping.resetMapping();
            minecraft.options.save();
        } catch (ReflectiveOperationException e) {
            System.err.println("[nicophone] Taste konnte nicht gesetzt werden: " + e);
        }
        waiting = null;
        return true;
    }

    @Override public void onClose() { minecraft.gui.setScreen(parent); }

    @Override public boolean isPauseScreen() { return false; }
}
