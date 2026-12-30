package de.nicominecith.phone;

import java.time.*;
import java.util.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.Level;

/** Homescreen, Playcraft Store und Apps. */
class AppScreen extends Screen implements Ui {
    private static final String[] BASE = {"Store", "Telefon", "Nachrichten", "Notizen", "Rechner", "Uhr",
        "Kalender", "Wetter", "Kompass", "Twitch", "Wallpaper"};
    private static final String[] EXTRA = {"Nether", "Wegpunkte", "Werkzeug"};
    private static final Map<String, Long> DOWNLOADS = new HashMap<>();

    private record Zone(int x, int y, int w, int h, Runnable action) {}
    private final List<Zone> zones = new ArrayList<>();
    private final Store store;
    private GuiGraphicsExtractor g;
    private Games game;
    private String app = "", expr = "", number = "", notice = "";
    private long noticeUntil;
    private int x, y, scroll;
    private long watch, timerEnd, pulledAt, closingAt, appAt;
    private boolean locked;

    AppScreen(Store store) {
        super(Component.literal("Nicominecith Phone"));
        this.store = store;
    }

    /** Handy aus der Tasche holen, optional gesperrt oder direkt in einer App. */
    static AppScreen pull(Store store, boolean locked, String app) {
        var screen = new AppScreen(store);
        screen.pulledAt = System.currentTimeMillis();
        screen.locked = locked;
        screen.app = app;
        return screen;
    }

    @Override public void onClose() { if (closingAt == 0) closingAt = System.currentTimeMillis(); }

    /** Block mit heller und dunkler Kante. */
    private void block(int bx, int by, int w, int h, int color) {
        rect(bx, by, w, h, color);
        rect(bx, by, w, 2, 0x55FFFFFF);
        rect(bx, by, 2, h, 0x55FFFFFF);
        rect(bx, by + h - 2, w, 2, 0x66000000);
        rect(bx + w - 2, by, 2, h, 0x66000000);
    }

    @Override public void rect(int rx, int ry, int w, int h, int color) { g.fill(x + rx, y + ry, x + rx + w, y + ry + h, color); }
    @Override public void text(String s, int cx, int ty, int color) { g.centeredText(font, s, x + cx, y + ty, color); }
    @Override public void button(String label, int bx, int by, int w, int h, int color, Runnable action) {
        block(bx, by, w, h, color);
        text(font.plainSubstrByWidth(label, w - 2), bx + w / 2, by + (h - 8) / 2, 0xFFFFFFFF);
        zones.add(new Zone(bx, by, w, h, action));
    }

    private boolean installed(String name) { return ("," + store.get("installed") + ",").contains("," + name + ","); }

    private void openApp(String name) {
        int gameId = Arrays.asList(Games.NAMES).indexOf(name);
        game = gameId >= 0 ? new Games(gameId) : null;
        switch (name) {
            case "Twitch" -> minecraft.gui.setScreen(new PhoneScreen(PhoneScreen.Page.TWITCH));
            case "Notizen" -> minecraft.gui.setScreen(new PhoneScreen(PhoneScreen.Page.NOTES));
            case "Nachrichten" -> minecraft.gui.setScreen(new PhoneScreen(PhoneScreen.Page.MESSAGES));
            case "Wallpaper" -> minecraft.gui.setScreen(new PhoneScreen(PhoneScreen.Page.WALLPAPER));
            default -> { app = name; scroll = 0; appAt = System.currentTimeMillis(); }
        }
    }

    @Override
    public void tick() {
        if (closingAt > 0 && System.currentTimeMillis() - closingAt >= 250) { super.onClose(); return; }
        if (game != null) game.tick();
        for (var it = DOWNLOADS.entrySet().iterator(); it.hasNext(); ) {
            var d = it.next();
            if (System.currentTimeMillis() - d.getValue() >= 5000) {
                store.set("installed", store.get("installed") + "," + d.getKey());
                notice = d.getKey() + " installiert";
                noticeUntil = System.currentTimeMillis() + 3000;
                it.remove();
            }
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        g = graphics;
        x = (width - 152) / 2;
        y = (height - 220) / 2;
        zones.clear();
        long now = System.currentTimeMillis();
        float p = closingAt > 0 ? 1 - Math.min(1f, (now - closingAt) / 250f) : Math.min(1f, (now - pulledAt) / 550f);
        float ease = 1 - (1 - p) * (1 - p) * (1 - p);
        y += (int) ((1 - ease) * height);
        x += (int) ((1 - ease) * 90);
        // Gehaeuse aus Steinbloecken
        for (int bx = -10; bx < 162; bx += 12)
            for (int by = -18; by < 242; by += 13)
                if (bx < -4 || bx > 140 || by < -12 || by > 228)
                    block(bx, by, 12, 13, ((bx * 7 + by * 3) & 4) == 0 ? 0xFF6E6E73 : 0xFF5A5A60);
        rect(-2, -12, 156, 248, 0xFF101018);
        text(LocalTime.now().toString().substring(0, 5), 16, -10, 0xFFFFFFFF);
        rect(54, -11, 44, 8, 0xFF000000);
        if (game == null && app.isEmpty()) Wallpaper.draw(this, store, 0, -2);
        if (locked) lockScreen();
        else if (game != null) game.draw(this);
        else if (app.isEmpty()) home();
        else app();
        if (System.currentTimeMillis() < noticeUntil) {
            rect(8, -10, 136, 16, 0xFF000000);
            text(notice, 76, -6, 0xFF88DD88);
        }
        float zoom = (now - appAt) / 220f;
        if (zoom < 1) block((int) (76 - 76 * zoom), (int) (110 - 110 * zoom), (int) (152 * zoom), (int) (220 * zoom), 0xFF3B7D3A);
        // Blockige Hand
        block(146, 170, 26, 64, 0xFFC68E6A);
        block(132, 176, 22, 14, 0xFFD39B76);
        block(136, 196, 18, 14, 0xFFD39B76);
        block(146, 234, 26, 60, 0xFF2AA7A0);
        button("━━━", 46, 222, 60, 12, 0xFF101018, () -> { app = ""; game = null; scroll = 0; appAt = System.currentTimeMillis(); });
    }

    private void lockScreen() {
        zones.clear();
        Wallpaper.draw(this, store, 0, -2);
        text(LocalTime.now().toString().substring(0, 5), 76, 50, 0xFFFFFFFF);
        text(LocalDate.now().toString(), 76, 66, 0xFFDDDDDD);
        int bob = (int) (Math.sin(System.currentTimeMillis() / 200.0) * 3);
        button("Entsperren", 26, 170 + bob, 100, 22, 0xFF3B7D3A, () -> { locked = false; appAt = System.currentTimeMillis(); });
    }

    private void home() {
        List<String> all = new ArrayList<>(List.of(BASE));
        for (String s : EXTRA) if (installed(s)) all.add(s);
        for (String s : Games.NAMES) if (installed(s)) all.add(s);
        for (int i = scroll; i < Math.min(all.size(), scroll + 12); i++) {
            String name = all.get(i);
            int n = i - scroll, bx = 4 + n % 3 * 50, by = 8 + n / 3 * 50;
            button(name.substring(0, 2), bx + 8, by, 28, 28, 0xFF000000 | (name.hashCode() & 0x7F7F7F) + 0x303030, () -> openApp(name));
            text(font.plainSubstrByWidth(name, 48), bx + 22, by + 31, 0xFFFFFFFF);
        }
        if (all.size() > 12) button("Mehr Apps", 40, 206, 72, 14, 0xFF3A3A40, () -> scroll = scroll + 12 < all.size() ? scroll + 12 : 0);
    }

    private void app() {
        text(app.equals("Store") ? "Playcraft Store" : app, 76, 2, 0xFFFFFFFF);
        var p = minecraft.player;
        switch (app) {
            case "Store" -> {
                List<String> items = new ArrayList<>(List.of(EXTRA));
                items.addAll(List.of(Games.NAMES));
                for (int i = scroll; i < Math.min(items.size(), scroll + 7); i++) {
                    String name = items.get(i);
                    int by = 20 + (i - scroll) * 25;
                    text(name, 46, by + 6, 0xFFFFFFFF);
                    Long start = DOWNLOADS.get(name);
                    if (start != null) ring(125, by + 10, (System.currentTimeMillis() - start) / 5000f);
                    else if (installed(name)) button("Öffnen", 100, by, 50, 20, 0xFF3A3A40, () -> openApp(name));
                    else button("Laden", 100, by, 50, 20, 0xFF2D6CDF, () -> DOWNLOADS.put(name, System.currentTimeMillis()));
                }
                button("Weiter", 40, 200, 72, 16, 0xFF3A3A40, () -> scroll = scroll + 7 < items.size() ? scroll + 7 : 0);
            }
            case "Rechner" -> {
                text(expr.isEmpty() ? "0" : expr, 76, 30, 0xFFFFFFFF);
                String[] keys = {"C", "(", ")", "/", "7", "8", "9", "*", "4", "5", "6", "-", "1", "2", "3", "+", "0", ".", "<", "="};
                for (int i = 0; i < keys.length; i++) {
                    String k = keys[i];
                    button(k, 4 + i % 4 * 37, 52 + i / 4 * 32, 34, 29, i % 4 == 3 ? 0xFFFF9F0A : 0xFF3A3A40, () -> calc(k));
                }
            }
            case "Telefon" -> {
                text(number.isEmpty() ? "Spieler wählen" : number, 76, 16, 0xFFAAAAAA);
                if (p == null) break;
                var names = p.connection.getOnlinePlayers().stream().map(i -> i.getProfile().name()).limit(6).toList();
                for (int i = 0; i < names.size(); i++) { String n = names.get(i); button(n, 16, 30 + i * 22, 120, 19, 0xFF3A3A40, () -> number = n); }
                button("Um Anruf bitten", 16, 180, 120, 22, 0xFF3FA34D, () -> {
                    if (!number.isEmpty()) { p.connection.sendCommand("msg " + number + " Ruf mich bitte an!"); number = ""; }
                });
            }
            case "Uhr" -> {
                long now = System.currentTimeMillis();
                text("Stoppuhr: " + (watch == 0 ? 0 : (now - watch) / 1000) + " s", 76, 40, 0xFFFFFFFF);
                button(watch == 0 ? "Start" : "Stopp", 40, 56, 72, 20, 0xFF2D6CDF, () -> watch = watch == 0 ? System.currentTimeMillis() : 0);
                long left = Math.max(0, (timerEnd - now + 999) / 1000);
                text("Timer: " + (timerEnd > 0 && left == 0 ? "Fertig!" : left + " s"), 76, 100, 0xFFFFFFFF);
                button("+1 Minute", 40, 116, 72, 20, 0xFF2D6CDF, () -> timerEnd = Math.max(timerEnd, System.currentTimeMillis()) + 60000);
            }
            case "Kalender" -> {
                var month = YearMonth.now();
                text(month.getMonthValue() + "/" + month.getYear(), 76, 20, 0xFFFF6961);
                int offset = month.atDay(1).getDayOfWeek().getValue() - 1;
                for (int d = 1; d <= month.lengthOfMonth(); d++) {
                    int cell = d - 1 + offset;
                    text(String.valueOf(d), 14 + cell % 7 * 21, 40 + cell / 7 * 20,
                        d == LocalDate.now().getDayOfMonth() ? 0xFFFF6961 : 0xFFFFFFFF);
                }
            }
            case "Wetter" -> {
                if (p == null) break;
                // Nur der Zustand von jetzt, keine Vorhersage
                var level = p.level();
                var pos = p.blockPosition();
                if (level.dimension() != Level.OVERWORLD) { text("Hier gibt es kein Wetter", 76, 80, 0xFFFFFFFF); break; }
                boolean wet = level.isRaining(), storm = level.isThundering();
                if (!wet) rect(60, 30, 32, 32, 0xFFFFD60A);
                else {
                    int cloud = storm ? 0xFF6B6B72 : 0xFFD0D0D8;
                    rect(52, 36, 48, 18, cloud);
                    rect(62, 28, 24, 10, cloud);
                    long step = System.currentTimeMillis() / 80 % 12;
                    for (int i = 0; i < 4; i++) rect(57 + i * 11, 56 + (int) ((step + i * 3) % 12), 2, 5, 0xFF5AC8FA);
                }
                text("Jetzt: " + (storm ? "Gewitter" : wet ? "Niederschlag" : "Klar"), 76, 86, 0xFFFFFFFF);
                text("Biom: " + level.getBiome(pos).getRegisteredName().replace("minecraft:", ""), 76, 110, 0xFFAAAAAA);
                text("Licht: " + level.getMaxLocalRawBrightness(pos) + "  Höhe: " + pos.getY(), 76, 124, 0xFFAAAAAA);
            }
            case "Kompass" -> {
                if (p != null) {
                    String[] d = {"Süden", "Westen", "Norden", "Osten"};
                    text(d[Math.floorMod(Math.round(p.getYRot() / 90f), 4)], 76, 70, 0xFFFF6961);
                    text("X " + p.getBlockX() + "  Y " + p.getBlockY() + "  Z " + p.getBlockZ(), 76, 90, 0xFFFFFFFF);
                }
            }
            case "Nether" -> {
                if (p != null) {
                    boolean nether = p.level().dimension() == Level.NETHER;
                    double f = nether ? 8 : 1 / 8.0;
                    text(nether ? "In der Oberwelt:" : "Im Nether:", 76, 60, 0xFFFF9F0A);
                    text("X " + (int) Math.floor(p.getX() * f) + "  Z " + (int) Math.floor(p.getZ() * f), 76, 80, 0xFFFFFFFF);
                }
            }
            case "Wegpunkte" -> {
                text(store.get("waypoint").isEmpty() ? "Keiner gespeichert" : store.get("waypoint"), 76, 70, 0xFFFFFFFF);
                if (p != null) button("Position merken", 26, 100, 100, 22, 0xFF2D6CDF,
                    () -> store.set("waypoint", p.getBlockX() + " / " + p.getBlockY() + " / " + p.getBlockZ()));
            }
            case "Werkzeug" -> {
                if (p == null) break;
                int line = 30;
                for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.MAINHAND, EquipmentSlot.HEAD,
                        EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                    var item = p.getItemBySlot(slot);
                    if (item.getMaxDamage() <= 0) continue;
                    text(font.plainSubstrByWidth(item.getHoverName().getString(), 140), 76, line, 0xFFFFFFFF);
                    text((item.getMaxDamage() - item.getDamageValue()) + " / " + item.getMaxDamage(), 76, line + 11, 0xFF88DD88);
                    line += 28;
                }
            }
            default -> { }
        }
    }

    private void ring(int cx, int cy, float progress) {
        for (int i = 0; i < 24; i++) {
            double a = i / 24.0 * Math.PI * 2;
            rect(cx + (int) Math.round(Math.sin(a) * 9) - 1, cy - (int) Math.round(Math.cos(a) * 9) - 1, 3, 3,
                i < progress * 24 ? 0xFF2D9CFF : 0xFF55555C);
        }
        rect(cx - 2, cy - 2, 5, 5, 0xFF2D9CFF);
    }

    private void calc(String k) {
        if (k.equals("C") || expr.equals("Fehler")) expr = "";
        if (k.equals("<")) expr = expr.isEmpty() ? "" : expr.substring(0, expr.length() - 1);
        else if (k.equals("=")) {
            try { expr = Calc.eval(expr); } catch (RuntimeException e) { expr = "Fehler"; }
        } else if (!k.equals("C") && expr.length() < 22) expr += k;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x() - x, my = event.y() - y;
        for (Zone z : List.copyOf(zones))
            if (mx >= z.x && mx < z.x + z.w && my >= z.y && my < z.y + z.h) { z.action.run(); return true; }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (game != null) {
            int d = event.isUp() ? 0 : event.isRight() ? 1 : event.isDown() ? 2 : event.isLeft() ? 3 : -1;
            if (d >= 0) { game.move(d); return true; }
        }
        return super.keyPressed(event);
    }

    @Override public boolean isPauseScreen() { return false; }
}
