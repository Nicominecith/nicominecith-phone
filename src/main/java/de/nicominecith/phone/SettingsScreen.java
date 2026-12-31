package de.nicominecith.phone;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Modul-Einstellungen: Tasten, Grafik und Mini-Video. */
final class SettingsScreen extends Screen {
    private static final int BW = 150, BH = 20;
    private record Row(Supplier<String> label, Runnable action) {}
    private final Store store;
    private final Screen parent;
    private final List<Row> rows = new ArrayList<>();
    private KeyMapping waiting;

    SettingsScreen(Store store, Screen parent) {
        super(Component.literal("Nicos Phone"));
        this.store = store;
        this.parent = parent;
        key("Handy öffnen", Controls.open);
        key("Handy drehen", Controls.rotate);
        toggle("Low-Grafik-Modus", "lowgfx", false);
        toggle("Animationen", "anim", true);
        toggle("Mini-Video im Spiel", "pip", true);
        String[] corners = {"oben rechts", "oben links", "unten rechts", "unten links"};
        cycle("Video-Ecke", "pip.corner", corners);
        cycle("Video-Größe", "pip.size", "klein", "mittel", "groß");
        cycle("Gehäuse", "case", Skin.CASES);
        toggle("Handy-Töne", "sounds", true);
        rows.add(new Row(() -> "Ausrichtung: " + (store.get("phone.orientation").equals("landscape") ? "quer" : "hoch"),
            () -> store.set("phone.orientation", store.get("phone.orientation").equals("landscape") ? "portrait" : "landscape")));
        rows.add(new Row(() -> "Position zurücksetzen", () -> { store.set("phone.dx", "0"); store.set("phone.dy", "0"); }));
        rows.add(new Row(() -> "Fertig", this::onClose));
    }

    private void key(String name, KeyMapping mapping) {
        rows.add(new Row(() -> name + ": " + (waiting == mapping ? "> Taste drücken <" : mapping.getTranslatedKeyMessage().getString()),
            () -> waiting = mapping));
    }

    private void toggle(String name, String key, boolean byDefault) {
        Supplier<Boolean> on = () -> store.get(key).isEmpty() ? byDefault : store.get(key).equals("true");
        rows.add(new Row(() -> name + ": " + (on.get() ? "An" : "Aus"), () -> store.set(key, String.valueOf(!on.get()))));
    }

    /** Gespeichert wird die Nummer der Auswahl. */
    private void cycle(String name, String key, String... values) {
        Supplier<Integer> index = () -> pick(store, key, values.length);
        rows.add(new Row(() -> name + ": " + values[index.get()],
            () -> store.set(key, String.valueOf((index.get() + 1) % values.length))));
    }

    static int pick(Store store, String key, int count) {
        String v = store.get(key);
        return v.matches("\\d") && Integer.parseInt(v) < count ? Integer.parseInt(v) : 0;
    }

    private int bx(int i) { return width / 2 - BW - 3 + i % 2 * (BW + 6); }
    private int by(int i) { return Math.max(30, height / 2 - 70) + i / 2 * (BH + 4); }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        g.fill(0, 0, width, height, 0xC0101118);
        g.centeredText(font, "Nicos Phone – Einstellungen", width / 2, by(0) - 18, 0xFFFFFFFF);
        for (int i = 0; i < rows.size(); i++) {
            g.fill(bx(i), by(i), bx(i) + BW, by(i) + BH, 0xFF2D3346);
            g.centeredText(font, font.plainSubstrByWidth(rows.get(i).label().get(), BW - 4), bx(i) + BW / 2, by(i) + 6, 0xFFFFFFFF);
        }
        super.extractRenderState(g);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        for (int i = 0; i < rows.size(); i++)
            if (event.x() >= bx(i) && event.x() < bx(i) + BW && event.y() >= by(i) && event.y() < by(i) + BH) {
                waiting = null;
                Sounds.tap(store);
                rows.get(i).action().run();
                return true;
            }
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
