package de.nicominecith.phone;

import com.mojang.blaze3d.Blaze3D;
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
        "Kalender", "Wetter", "Kompass", "Twitch", "WhatsApp", "Musik", "YouTube", "Maps", "Galerie", "Wecker", "Banking", "Shoppingliste", "Wallpaper", "Einstellungen", "Paint", "Kamera", "Text"};
    private static final String[] DOCK = {"Telefon", "Nachrichten", "Rechner", "Einstellungen"};
    private static final String[] EXTRA = {"SMP", "Taschenlampe", "Stacks", "Schere Stein Papier", "Würfel", "Münzwurf", "Spielzeit", "Ping", "Nether", "Wegpunkte", "Werkzeug"};
    private static final long STARTED = System.currentTimeMillis();
    private int dice;
    private String coin = "", duel = "Wähle!";
    private int items = 64;
    private boolean lamp;
    private Gallery gallery;
    private boolean wasOver;
    private int lastScore;
    private final MiniMap map = new MiniMap();
    private static final Map<String, Long> DOWNLOADS = new HashMap<>();

    private record Zone(int x, int y, int w, int h, Runnable action, String appName, boolean inner) {}
    private final List<Zone> zones = new ArrayList<>();
    private final Store store;
    private GuiGraphicsExtractor g;
    private Games game;
    private String app = "", expr = "", number = "", notice = "";
    private long noticeUntil;
    private int x, y, scroll;
    private long watch, timerEnd, pulledAt, closingAt, appAt;
    private boolean locked, confirmReset, confirmDelete;
    private int settingsPage;
    private String pressedApp = "", infoApp = "";
    private long pressedAt;
    private boolean longPressOpened;
    private boolean notificationOpen, trackingSwipe, liveLoading;
    private double swipeStartY, dragX, dragY;
    private boolean dragging, inner;
    private double innerX, innerScale = 1;
    private long liveLoadedAt;
    private List<TwitchApi.Channel> liveStreams = List.of();
    private String liveStatus = "Mit Twitch anmelden, um aktuelle Livestreams zu sehen.";

    AppScreen(Store store) {
        super(Component.literal("Nicominecith Phone"));
        this.store = store;
        PhoneScreen.deactivate();
    }

    /** Handy aus der Tasche holen, optional gesperrt oder direkt in einer App. */
    static AppScreen pull(Store store, boolean locked, String app) {
        var screen = new AppScreen(store);
        screen.pulledAt = !Phone.animations(store) ? 0 : System.currentTimeMillis();
        screen.locked = locked && !store.get("lock").equals("false");
        screen.app = app;
        return screen;
    }

    @Override public void onClose() {
        if (closingAt == 0) Sounds.close(store);
        if (!Phone.animations(store)) super.onClose();
        else if (closingAt == 0) closingAt = System.currentTimeMillis();
    }

    /** Beim erneuten Rausholen: alles bleibt, nur die Animation startet neu. */
    void resume() {
        closingAt = 0;
        pulledAt = Phone.animations(store) ? System.currentTimeMillis() : 0;
        dragging = false;
        trackingSwipe = false;
        pressedApp = "";
        PhoneScreen.deactivate();
    }

    @Override public void removed() { Phone.remember(this); }

    private boolean landscape() { return store.get("phone.orientation").equals("landscape"); }

    @Override public void rect(int rx, int ry, int w, int h, int color) {
        g.fill(x + rx, y + ry, x + rx + w, y + ry + h, color);
    }
    @Override public void image(String name, int ix, int iy, int w, int h) { Images.draw(g, name, x + ix, y + iy, w, h); }
    @Override public void text(String s, int cx, int ty, int color) {
        g.centeredText(font, s, x + cx, y + ty, color);
    }
    @Override public void button(String label, int bx, int by, int w, int h, int color, Runnable action) {
        round(bx, by + 1, w, h, 0x66000000);
        round(bx, by, w, h, color);
        rect(bx + 2, by + 1, w - 4, 1, 0x50FFFFFF);
        rect(bx + 2, by + h - 2, w - 4, 1, 0x30000000);
        text(font.plainSubstrByWidth(label, w - 2), bx + w / 2, by + (h - 8) / 2, 0xFFFFFFFF);
        zones.add(new Zone(bx, by, w, h, action, "", inner));
    }

    private boolean installed(String name) { return ("," + store.get("installed") + ",").contains("," + name + ","); }

    private void openApp(String name) {
        infoApp = "";
        if (name.equals("SMP") && !Hugo.onServer()) {
            notice = "Nur auf Servern";
            noticeUntil = System.currentTimeMillis() + 3000;
            return;
        }
        int gameId = Arrays.asList(Games.NAMES).indexOf(name);
        game = gameId >= 0 ? new Games(gameId) : null;
        wasOver = false; lastScore = 0;
        if (name.equals("Galerie")) gallery = new Gallery(net.fabricmc.loader.api.FabricLoader.getInstance().getGameDir().resolve("screenshots"));
        if (name.equals("Musik")) Music.scan(store.dir.resolve("music"));
        switch (name) {
            case "YouTube" -> web("https://m.youtube.com/");
            case "WhatsApp" -> web("https://web.whatsapp.com/");
            case "Shoppingliste" -> minecraft.gui.setScreen(new PhoneScreen(PhoneScreen.Page.SHOPPING));
            case "Twitch" -> minecraft.gui.setScreen(new PhoneScreen(PhoneScreen.Page.TWITCH));
            case "Notizen" -> minecraft.gui.setScreen(new PhoneScreen(PhoneScreen.Page.NOTES));
            case "Nachrichten" -> minecraft.gui.setScreen(new MessagesScreen(store, this));
            case "Wallpaper" -> minecraft.gui.setScreen(new PhoneScreen(PhoneScreen.Page.WALLPAPER));
            case "Paint" -> minecraft.gui.setScreen(new PhoneScreen(PhoneScreen.Page.PAINT));
            case "Kamera" -> minecraft.gui.setScreen(new PhoneScreen(PhoneScreen.Page.CAMERA));
            case "Text" -> minecraft.gui.setScreen(new PhoneScreen(PhoneScreen.Page.TEXT));
            default -> { app = name; scroll = 0; appAt = System.currentTimeMillis(); }
        }
    }

    private void web(String url) { minecraft.gui.setScreen(new TwitchBrowserScreen(this, store, url)); }

    @Override
    public void tick() {
        if (closingAt > 0 && System.currentTimeMillis() - closingAt >= 250) { super.onClose(); return; }
        if (!pressedApp.isEmpty() && !longPressOpened && System.currentTimeMillis() - pressedAt >= 500) {
            infoApp = pressedApp;
            confirmDelete = false;
            longPressOpened = true;
        }
        if (game != null) {
            game.tick();
            if (game.over && !wasOver) Sounds.back(store);
            else if (game.score > lastScore + 1 || (game.id != 10 && game.score > lastScore)) Sounds.unlock(store);
            else if (game.moved) Sounds.tap(store);
            game.moved = false; wasOver = game.over; lastScore = game.score;
        }
        for (var it = DOWNLOADS.entrySet().iterator(); it.hasNext(); ) {
            var d = it.next();
            if (System.currentTimeMillis() - d.getValue() >= 5000) {
                store.set("installed", store.get("installed") + "," + d.getKey());
                notice = d.getKey() + " installiert";
                Sounds.installed(store);
                noticeUntil = System.currentTimeMillis() + 3000;
                it.remove();
            }
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        g = graphics;
        boolean wide = landscape();
        int w = wide ? 248 : 152, h = wide ? 150 : 220;
        // Ansichten ohne eigenes Querformat werden verkleinert mittig gezeigt
        boolean scaled = wide && !nativeWide();
        innerScale = scaled ? 0.69 : 1;
        innerX = scaled ? w / 2.0 - 76 * innerScale : 0;
        inner = false;
        x = Controls.place(width, w, Controls.offset(store, "phone.dx"));
        y = Controls.place(height, h, Controls.offset(store, "phone.dy")) ;
        zones.clear();
        long now = System.currentTimeMillis();
        float p = closingAt > 0 ? 1 - Math.min(1f, (now - closingAt) / 250f) : Math.min(1f, (now - pulledAt) / 650f);
        float q = p - 1;
        float ease = 1 + 2.7f * q * q * q + 1.7f * q * q; // federt leicht über das Ziel
        y += (int) ((1 - ease) * height);
        x += (int) ((1 - ease) * 90 + Math.sin(p * Math.PI) * 30);
        graphics.pose().pushMatrix();
        float grow = 0.55f + 0.45f * ease;
        graphics.pose().translate(x + w / 2f, y + h / 2f);
        graphics.pose().rotate((1 - ease) * 0.6f);
        float since = closingAt > 0 || pulledAt == 0 ? 1 : (now - pulledAt - 380) / 420f;
        float squash = since > 0 && since < 1 ? (float) (Math.sin(since * Math.PI * 3) * (1 - since) * 0.05) : 0;
        graphics.pose().scale(grow * (1 + squash), grow * (1 - squash));
        graphics.pose().translate(-x - w / 2f, -y - h / 2f);
        Skin.frame(this, store, -8, -18, w + 16, h + (wide ? 36 : 40));
        if (game == null) {
            Wallpaper.draw(this, store, 0, -12, w, wide ? 174 : 248);
            if (!locked && !app.isEmpty()) rect(0, -12, w, h + 28, 0xA8101118);
        }
        // Statusleiste: Uhr, Kamera-Insel, Empfang, Akku
        text(Skin.time(store), 22, -9, 0xFFFFFFFF);
        round(w / 2 - 18, -11, 36, 10, 0xFF000000);
        for (int k = 0; k < 4; k++) rect(w - 37 + k * 3, -3 - k * 2, 2, 2 + k * 2, 0xFFFFFFFF);
        round(w - 21, -9, 16, 8, 0x88FFFFFF);
        rect(w - 5, -7, 1, 4, 0x88FFFFFF);
        rect(w - 19, -7, 11, 4, 0xFF4CD964);
        if (scaled) {
            graphics.pose().pushMatrix();
            graphics.pose().translate((float) (x + innerX), (float) y);
            graphics.pose().scale((float) innerScale, (float) innerScale);
            graphics.pose().translate(-x, -y);
            inner = true;
        }
        if (locked) lockScreen();
        else if (game != null) {
            game.draw(this);
            String key = "best." + game.id;
            int best = store.get(key).matches("\\d+") ? Integer.parseInt(store.get(key)) : 0;
            // Nur Spiele, bei denen mehr Punkte besser sind
            boolean ranked = game.id == 0 || game.id == 1 || game.id == 4 || game.id == 6 || game.id == 10;
            if (ranked && game.over && game.score > best) store.set(key, String.valueOf(game.score));
            if (ranked) text("Best " + Math.max(best, game.score), 76, 13, 0xFFFFD60A);
            if (game.over) { round(30, 86, 92, 18, 0xE0000000); text("Spiel vorbei", 76, 91, 0xFFFFFFFF); }
        }
        else if (app.isEmpty()) home();
        else app();
        if (System.currentTimeMillis() < noticeUntil) {
            rect(8, -10, 136, 16, 0xFF000000);
            text(notice, 76, -6, 0xFF88DD88);
        }
        float zoom = !Phone.animations(store) ? 1 : (now - appAt) / 220f;
        if (zoom < 1) round((int) (76 - 76 * zoom), (int) (110 - 110 * zoom), (int) (152 * zoom), (int) (220 * zoom), 0x66101018);
        if (!infoApp.isEmpty()) { zones.clear(); appInfo(); }
        if (notificationOpen) drawNotifications();
        if (scaled) { graphics.pose().popMatrix(); inner = false; }
        if (!notificationOpen) {
            round(w / 2 - 24, wide ? 156 : 227, 48, 3, 0xCCFFFFFF);
            zones.add(new Zone(w / 2 - 36, wide ? 150 : 220, 72, 16, () -> { Sounds.back(store); app = ""; game = null; scroll = 0; appAt = System.currentTimeMillis(); }, "", false));
        }
        float glow = closingAt > 0 ? 0 : 1 - Math.min(1f, (System.currentTimeMillis() - pulledAt - 300) / 450f);
        if (pulledAt > 0 && glow > 0 && glow <= 1) {
            graphics.fill(x, y - 12, x + w, y + h + 16, (int) (glow * glow * 140) << 24 | 0x66E0FF);
            int line = y - 12 + (int) ((1 - glow) * (h + 24));
            graphics.fill(x, line, x + w, line + 3, (int) (glow * 230) << 24 | 0xFFFFFF);
        }
        graphics.pose().popMatrix();
    }

    private void refreshLiveStreams() {
        if (liveLoading || System.currentTimeMillis() - liveLoadedAt < 60_000) return;
        if (!TwitchOAuth.loggedIn(store)) {
            liveStatus = "Mit Twitch anmelden, um aktuelle Livestreams zu sehen.";
            return;
        }
        if (TwitchOAuth.working()) {
            liveStatus = "Twitch-Zugang wird gerade erneuert ...";
            return;
        }
        liveLoading = true;
        liveStatus = "Livekanäle werden geladen ...";
        TwitchOAuth.withValidToken(store, (user, token) -> {
            if (token.isBlank()) {
                minecraft.execute(() -> { liveLoading = false; liveStatus = "Twitch-Anmeldung erneuern."; });
                return;
            }
            TwitchApi.liveStreams(token).whenComplete((channels, error) -> minecraft.execute(() -> {
                liveLoading = false;
                liveLoadedAt = System.currentTimeMillis();
                liveStreams = error == null && channels != null ? channels : List.of();
                liveStatus = error == null ? (liveStreams.isEmpty() ? "Gerade keine Streams gefunden." : "")
                    : "Livestreams konnten nicht geladen werden.";
            }));
        });
    }

    private void drawNotifications() {
        refreshLiveStreams();
        zones.clear();
        rect(0, -12, 152, 232, 0xF0101118);
        rect(0, -12, 152, 26, 0xFF20232D);
        text("Benachrichtigungen", 70, -3, 0xFFFFFFFF);
        button("×", 130, -9, 16, 16, 0xFF393B46, () -> notificationOpen = false);

        text("NACHRICHTEN", 76, 23, 0xFF55C8D0);
        List<PhoneNotifications.Entry> messages = PhoneNotifications.recent();
        if (messages.isEmpty()) text("Noch keine neuen Nachrichten", 76, 43, 0xFFB7B7C0);
        else {
            int count = Math.min(4, messages.size());
            for (int i = 0; i < count; i++) {
                PhoneNotifications.Entry item = messages.get(messages.size() - count + i);
                int rowY = 34 + i * 22;
                round(8, rowY, 136, 20, 0xFF242630);
                text(font.plainSubstrByWidth(item.title(), 124), 76, rowY + 2, 0xFFFFFFFF);
                text(font.plainSubstrByWidth(item.body(), 124), 76, rowY + 11, 0xFFB9BAC5);
            }
        }

        int liveTop = messages.isEmpty() ? 63 : 128;
        text("TWITCH LIVE", 76, liveTop, 0xFFBF89FF);
        if (liveStreams.isEmpty()) text(font.plainSubstrByWidth(liveStatus, 136), 76, liveTop + 18, 0xFFB7B7C0);
        else {
            for (int i = 0; i < Math.min(3, liveStreams.size()); i++) {
                TwitchApi.Channel channel = liveStreams.get(i);
                int rowY = liveTop + 12 + i * 20;
                button("● " + font.plainSubstrByWidth(channel.name(), 88), 8, rowY, 136, 18, 0xFF292330,
                    () -> minecraft.gui.setScreen(new TwitchBrowserScreen(this, store, TwitchBrowserScreen.live(channel.login()))));
            }
        }
        button("Alle Benachrichtigungen löschen", 8, 193, 136, 18, 0xFF30313A, () -> PhoneNotifications.clear());
    }

    private void lockScreen() {
        zones.clear();
        rect(10, 21, 132, 174, 0x44101420);
        text(Skin.time(store), 76, 58, 0xFFFFFFFF);
        text(LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("EEEE, d. MMMM", Locale.GERMAN)),
            76, 76, 0xFFEEEEEE);
        rect(70, 105, 12, 11, 0xFFE9EFF7);
        rect(66, 115, 20, 17, 0xFFE9EFF7);
        text("Dein Handy", 76, 147, 0xFFE9EFF7);
        text("Tippe zum Entsperren", 76, 164, 0xFFCCCCCC);
        button("Entsperren", 26, 182, 100, 22, 0xFF2D6CDF, () -> { Sounds.unlock(store); locked = false; appAt = System.currentTimeMillis(); });
    }

    private void appIcon(String name, int bx, int by, boolean label) {
        Icons.draw(this, name, bx, by, 3);
        if (name.equals("Nachrichten") && !PhoneNotifications.recent().isEmpty()) {
            round(bx + 23, by - 2, 11, 11, 0xFFE44848);
            text(String.valueOf(Math.min(9, PhoneNotifications.recent().size())), bx + 29, by, 0xFFFFFFFF);
        }
        if (name.equals("Maps") && !MiniMap.allowed(store)) { // Schloss wie bei gesperrten Modulen
            round(bx + 21, by - 3, 13, 13, 0xEE202126);
            rect(bx + 25, by - 1, 5, 1, 0xFFD0D0D0);
            rect(bx + 25, by, 1, 3, 0xFFD0D0D0);
            rect(bx + 29, by, 1, 3, 0xFFD0D0D0);
            rect(bx + 24, by + 3, 7, 5, 0xFFD0D0D0);
            rect(bx + 27, by + 4, 1, 2, 0xFF202126);
        }
        boolean showLabel = label && !store.get("home.labels").equals("false");
        if (showLabel) text(font.plainSubstrByWidth(shortName(name), 50), bx + 16, by + 35, 0xFFFFFFFF);
        zones.add(new Zone(bx, by, 32, showLabel ? 44 : 32, () -> openApp(name), name, inner));
    }

    private String shortName(String name) {
        if (font.width(name) <= 50) return name;
        return switch (name) {
            case "TicTacToe" -> "TicTac";
            case "Shoppingliste" -> "Einkauf";
            case "Block Runner" -> "Runner";
            case "Minensucher" -> "Minen";
            case "Creeper-Klick" -> "Creeper";
            case "Lichter aus" -> "Lichter";
            case "Zahlenraten" -> "Zahlen";
            case "Schere Stein Papier" -> "SSP";
            case "Taschenlampe" -> "Lampe";
            case "Einstellungen" -> "Optionen";
            default -> name;
        };
    }

    private boolean wideHome() {
        return landscape() && !locked && app.isEmpty() && game == null && !notificationOpen && infoApp.isEmpty();
    }

    /** Diese Ansichten haben ein eigenes Querformat-Layout. */
    private boolean nativeWide() {
        return wideHome() || landscape() && !locked && !notificationOpen && infoApp.isEmpty() && game == null
            && (app.equals("Einstellungen") || app.equals("Rechner"));
    }

    private void home() {
        List<String> all = new ArrayList<>(List.of(BASE));
        all.removeAll(List.of(DOCK));
        for (String s : EXTRA) if (installed(s)) all.add(s);
        for (String s : Games.NAMES) if (installed(s)) all.add(s);
        all.add("Tools");
        if (store.get("home.sort").equals("true")) all.sort(String.CASE_INSENSITIVE_ORDER);
        boolean wide = wideHome();
        if (wide) all.addAll(0, List.of(DOCK));
        int per = wide ? 10 : 9, cols = wide ? 5 : 3;
        int pages = (all.size() + per - 1) / per;
        if (scroll >= pages) scroll = 0;
        for (int i = scroll * per; i < Math.min(all.size(), scroll * per + per); i++)
            appIcon(all.get(i), wide ? 10 + i % cols * 49 : 9 + i % cols * 51, (wide ? 6 : 8) + i % per / cols * 50, true);
        int mid = wide ? 124 : 76, row = wide ? 112 : 162;
        if (pages > 1) {
            button("<", mid - 56, row, 18, 14, 0x66000000, () -> scroll = (scroll + pages - 1) % pages);
            button(">", mid + 38, row, 18, 14, 0x66000000, () -> scroll = (scroll + 1) % pages);
            for (int i = 0; i < pages; i++) rect(mid - pages * 4 + i * 8, row + 5, 4, 4, i == scroll ? 0xFFFFFFFF : 0x66FFFFFF);
        }
        if (!wide && !store.get("home.dock").equals("false")) {
            round(3, 180, 146, 40, 0x66FFFFFF);
            for (int i = 0; i < DOCK.length; i++) appIcon(DOCK[i], 7 + i * 36, 184, false);
        }
    }

    private void toggle(String label, String key, boolean byDefault, int y0) { toggle(label, key, byDefault, 4, 144, y0); }

    private void toggle(String label, String key, boolean byDefault, int x0, int w, int y0) {
        boolean on = store.get(key).isEmpty() ? byDefault : store.get(key).equals("true");
        round(x0, y0, w, 22, 0xFF22222C);
        text(font.plainSubstrByWidth(label, w - 36), x0 + (w - 32) / 2, y0 + 7, 0xFFFFFFFF);
        button(on ? "An" : "Aus", x0 + w - 30, y0 + 3, 28, 16, on ? 0xFF34A853 : 0xFF55555C, () -> store.set(key, String.valueOf(!on)));
    }

    private void modSettings() { minecraft.gui.setScreen(new SettingsScreen(store, this)); }

    private void wideSettings() {
        toggle("Sperre", "lock", true, 4, 119, 19);
        toggle("Animation", "anim", true, 4, 119, 43);
        toggle("Low-Grafik", "lowgfx", false, 4, 119, 67);
        toggle("12-h-Uhr", "clock12", false, 4, 119, 91);
        toggle("App-Namen", "home.labels", true, 125, 119, 19);
        toggle("Sortiert", "home.sort", false, 125, 119, 43);
        toggle("Töne", "sounds", true, 125, 119, 67);
        toggle("Löschfrage", "apps.confirmDelete", true, 125, 119, 91);
        button("Tasten & Mod-Einstellungen", 4, 118, 240, 20, 0xFF2D6CDF, this::modSettings);
    }

    private void settings() {
        if (nativeWide()) { wideSettings(); return; }
        String[] pages = {"Allgemein", "Startbildschirm"};
        text(pages[settingsPage], 76, 17, 0xFFAAAAAA);
        switch (settingsPage) {
            case 0 -> {
                toggle("Sperrbildschirm", "lock", true, 38);
                toggle("Animationen", "anim", true, 61);
                toggle("12-Stunden-Uhr", "clock12", false, 84);
                button("Gehäuse: " + Skin.CASES[Skin.index(store)], 4, 111, 144, 20, 0xFF2D6CDF,
                    () -> store.set("case", String.valueOf((Skin.index(store) + 1) % Skin.CASES.length)));
                button("Tasten & Grafik", 4, 134, 144, 20, 0xFF2D6CDF, this::modSettings);
                button(confirmReset ? "Wirklich löschen?" : "Downloads zurücksetzen", 4, 157, 144, 20, 0xFFB03030, () -> {
                    if (confirmReset) { store.set("installed", ""); DOWNLOADS.clear(); }
                    confirmReset = !confirmReset;
                });
                text(font.plainSubstrByWidth(store.get("update.status"), 144), 76, 186, 0xFFAAAAAA);
                text("Nicominecith Phone " + net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("nicophone")
                    .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse(""), 76, 201, 0xFF888899);
            }
            default -> {
                toggle("App-Namen anzeigen", "home.labels", true, 38);
                toggle("Dock anzeigen", "home.dock", true, 61);
                toggle("Apps alphabetisch", "home.sort", false, 84);
                toggle("Löschen bestätigen", "apps.confirmDelete", true, 107);
                button("Ausrichtung: " + (landscape() ? "Querformat" : "Hochformat"), 4, 134, 144, 20, 0xFF2D6CDF,
                    () -> store.set("phone.orientation", landscape() ? "portrait" : "landscape"));
                text("R dreht das Handy", 76, 162, 0xFFBBBBBB);
                toggle("Handy-Töne", "sounds", true, 178);
            }
        }
        button("‹", 4, 211, 24, 16, 0xFF3A3A40, () -> settingsPage = Math.floorMod(settingsPage - 1, pages.length));
        button("Seite " + (settingsPage + 1) + "/" + pages.length, 34, 211, 84, 16, 0xFF303038,
            () -> settingsPage = (settingsPage + 1) % pages.length);
        button("›", 124, 211, 24, 16, 0xFF3A3A40, () -> settingsPage = (settingsPage + 1) % pages.length);
    }

    private void app() {
        int width0 = nativeWide() ? 248 : 152;
        int accent = switch (app) {
            case "Store" -> 0xFF2E9E5B;
            case "Musik" -> 0xFFC2367A;
            case "Maps", "Wetter", "Kompass" -> 0xFF1A73E8;
            case "Banking" -> 0xFFB8860B;
            case "Uhr", "Wecker", "Kalender" -> 0xFFC2562E;
            default -> 0xFF5B4BC4;
        };
        round(2, 17, width0 - 4, (nativeWide() ? 150 : 220) - 19, 0x99101018);
        rect(0, 0, width0, 15, accent);
        rect(0, 15, width0, 1, 0x60FFFFFF);
        text(app.equals("Store") ? "Playcraft Store" : app, width0 / 2, 4, 0xFFFFFFFF);
        button("<", 2, 1, 14, 13, 0xFF3A3A40, () -> { Sounds.back(store); app = ""; scroll = 0; confirmReset = false; });
        var p = minecraft.player;
        switch (app) {
            case "Einstellungen" -> settings();
            case "Store" -> {
                List<String> items = new ArrayList<>(List.of(EXTRA));
                items.addAll(List.of(Games.NAMES));
                for (int i = scroll; i < Math.min(items.size(), scroll + 7); i++) {
                    String name = items.get(i);
                    int by = 20 + (i - scroll) * 25;
                    round(2, by - 2, 148, 24, 0xFF22222C);
                    Icons.draw(this, name, 4, by - 2, 2);
                    text(font.plainSubstrByWidth(name, 70) .equals(name) ? name : shortName(name), 64, by + 6, 0xFFFFFFFF);
                    Long start = DOWNLOADS.get(name);
                    if (start != null) {
                        rect(30, by + 17, 66, 2, 0xFF55555C);
                        rect(30, by + 17, (int) Math.min(66, (System.currentTimeMillis() - start) * 66 / 5000), 2, 0xFF2D9CFF);
                        button("Stopp", 100, by, 50, 20, 0xFFB03030, () -> {
                            DOWNLOADS.remove(name);
                            notice = name + " Download abgebrochen";
                            noticeUntil = System.currentTimeMillis() + 2500;
                        });
                    }
                    else if (installed(name)) button("Öffnen", 100, by, 50, 20, 0xFF3A3A40, () -> openApp(name));
                    else button("Laden", 100, by, 50, 20, 0xFF2D6CDF, () -> DOWNLOADS.put(name, System.currentTimeMillis()));
                }
                button("Weiter", 40, 200, 72, 16, 0xFF3A3A40, () -> scroll = scroll + 7 < items.size() ? scroll + 7 : 0);
            }
            case "Rechner" -> {
                boolean flat = nativeWide();
                int cols = flat ? 5 : 4;
                text(expr.isEmpty() ? "0" : expr, flat ? 124 : 76, flat ? 24 : 30, 0xFFFFFFFF);
                String[] keys = {"C", "(", ")", "/", "7", "8", "9", "*", "4", "5", "6", "-", "1", "2", "3", "+", "0", ".", "<", "="};
                for (int i = 0; i < keys.length; i++) {
                    String k = keys[i];
                    button(k, 4 + i % cols * (flat ? 48 : 37), (flat ? 36 : 52) + i / cols * (flat ? 26 : 32),
                        flat ? 46 : 34, flat ? 24 : 29, "/*-+".contains(k) ? 0xFFFF9F0A : 0xFF3A3A40, () -> calc(k));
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
            case "Würfel" -> {
                round(46, 40, 60, 60, 0xFFF0F0F0);
                text(dice == 0 ? "?" : String.valueOf(dice), 76, 66, 0xFF4040C0);
                button("Würfeln", 30, 130, 92, 22, 0xFF2D6CDF, () -> dice = 1 + new Random().nextInt(6));
            }
            case "Münzwurf" -> {
                round(46, 40, 60, 60, 0xFFE8B923);
                text(coin.isEmpty() ? "?" : coin, 76, 66, 0xFFFFFFFF);
                button("Werfen", 30, 130, 92, 22, 0xFF2D6CDF, () -> coin = new Random().nextBoolean() ? "Kopf" : "Zahl");
            }
            case "Spielzeit" -> {
                long min = (System.currentTimeMillis() - STARTED) / 60000;
                text("Seit dem ersten Öffnen", 76, 50, 0xFFAAAAAA);
                text(min / 60 + " h " + min % 60 + " min", 76, 70, 0xFFFFFFFF);
                if (min >= 120) text("Zeit für eine Pause?", 76, 100, 0xFFFFD60A);
            }
            case "Ping" -> {
                var info = p == null ? null : p.connection.getPlayerInfo(p.getUUID());
                text("Verbindung zum Server", 76, 50, 0xFFAAAAAA);
                text(info == null ? "Unbekannt" : info.getLatency() + " ms", 76, 70, 0xFF88DD88);
            }
            case "Galerie" -> { if (gallery != null) gallery.draw(this); }
            case "Wecker" -> {
                boolean on = store.get("alarm.on").equals("true");
                text(Alarm.time(store), 76, 40, on ? 0xFF88DD88 : 0xFFFFFFFF);
                button("+1 Std", 20, 60, 52, 20, 0xFF3A3A40, () -> Alarm.shift(store, 60));
                button("-1 Std", 80, 60, 52, 20, 0xFF3A3A40, () -> Alarm.shift(store, -60));
                button("+1 Min", 20, 84, 52, 20, 0xFF3A3A40, () -> Alarm.shift(store, 1));
                button("-1 Min", 80, 84, 52, 20, 0xFF3A3A40, () -> Alarm.shift(store, -1));
                button(on ? "Wecker ist an" : "Wecker ist aus", 26, 120, 100, 22, on ? 0xFF34A853 : 0xFF55555C,
                    () -> { store.set("alarm.on", String.valueOf(!on)); Alarm.stop(); });
                button("Klingeln stoppen", 26, 150, 100, 20, 0xFFB03030, Alarm::stop);
            }
            case "Banking" -> {
                if (p == null) break;
                text("Dein Inventar", 76, 24, 0xFFAAAAAA);
                var items = new net.minecraft.world.item.Item[]{net.minecraft.world.item.Items.EMERALD,
                    net.minecraft.world.item.Items.DIAMOND, net.minecraft.world.item.Items.GOLD_INGOT, net.minecraft.world.item.Items.IRON_INGOT};
                String[] labels = {"Smaragde", "Diamanten", "Goldbarren", "Eisenbarren"};
                for (int i = 0; i < items.length; i++) {
                    int count = 0;
                    var inventory = p.getInventory();
                    for (int slot = 0; slot < inventory.getContainerSize(); slot++)
                        if (inventory.getItem(slot).is(items[i])) count += inventory.getItem(slot).getCount();
                    round(8, 40 + i * 30, 136, 24, 0xFF22222C);
                    text(labels[i] + ": " + count, 76, 48 + i * 30, 0xFFFFFFFF);
                }
            }
            case "Musik" -> {
                var songs = Music.scan(store.dir.resolve("music"));
                round(36, 24, 80, 60, 0xFF2A2A33);
                text(Music.paused ? "Pause" : Music.title.isEmpty() ? "Bereit" : "Läuft", 76, 50, 0xFF4CD964);
                text(songs.isEmpty() ? "Keine MP3 im Ordner" : font.plainSubstrByWidth(Music.title, 140), 76, 94, 0xFFFFFFFF);
                if (songs.isEmpty()) text("config/nicophone/music", 76, 108, 0xFFAAAAAA);
                button("<<", 14, 122, 36, 22, 0xFF3A3A40, () -> Music.skip(-1));
                button(Music.title.isEmpty() || Music.paused ? "▶" : "II", 56, 122, 40, 22, 0xFF2D6CDF, Music::toggle);
                button(">>", 102, 122, 36, 22, 0xFF3A3A40, () -> Music.skip(1));
                button("Leiser", 14, 150, 40, 18, 0xFF3A3A40, () -> Music.volume = Math.max(0, Music.volume - 10));
                text(Music.volume + "%", 76, 155, 0xFFBBBBBB);
                button("Lauter", 98, 150, 40, 18, 0xFF3A3A40, () -> Music.volume = Math.min(100, Music.volume + 10));
                button("Stopp", 46, 176, 60, 18, 0xFFB03030, Music::stop);
            }
            case "Maps" -> {
                if (p == null) break;
                if (!MiniMap.allowed(store)) {
                    text("Auf diesem Server", 76, 90, 0xFFFF6961);
                    text("gesperrt", 76, 104, 0xFFFF6961);
                    break;
                }
                map.load(store);
                map.draw(this);
                button("Ziel hier", 8, 206, 66, 14, 0xFF1A73E8, () -> store.set("map.target", p.getBlockX() + "," + p.getBlockZ()));
                button("Ziel weg", 78, 206, 66, 14, 0xFF55555C, () -> store.set("map.target", ""));
                button("+", 8, 188, 20, 16, 0xFF3A3A40, () -> map.zoom = Math.max(1, map.zoom / 2));
                button("-", 124, 188, 20, 16, 0xFF3A3A40, () -> map.zoom = Math.min(4, map.zoom * 2));
                text(p.getBlockX() + " / " + p.getBlockZ(), 76, 192, 0xFFFFFFFF);
            }
            case "Taschenlampe" -> {
                if (lamp) round(4, 20, 144, 150, 0xFFFFFFE8);
                button(lamp ? "Aus" : "An", 46, 180, 60, 22, 0xFF2D6CDF, () -> lamp = !lamp);
            }
            case "Stacks" -> {
                text(items + " Items", 76, 30, 0xFFFFFFFF);
                text(items / 64 + " Stacks + " + items % 64, 76, 46, 0xFF88DD88);
                text(String.format(Locale.GERMAN, "%.2f Shulkerkisten", items / 1728.0), 76, 62, 0xFFBF89FF);
                int[] steps = {1, 16, 64, 1728};
                for (int i = 0; i < steps.length; i++) {
                    int step = steps[i];
                    button("+" + step, 10, 80 + i * 24, 62, 20, 0xFF2D6CDF, () -> items = Math.min(1_000_000, items + step));
                    button("-" + step, 80, 80 + i * 24, 62, 20, 0xFF3A3A40, () -> items = Math.max(0, items - step));
                }
            }
            case "Schere Stein Papier" -> {
                text(duel, 76, 60, 0xFFFFFFFF);
                String[] moves = {"Schere", "Stein", "Papier"};
                for (int i = 0; i < 3; i++) {
                    int mine = i;
                    button(moves[i], 26, 100 + i * 28, 100, 22, 0xFF2D6CDF, () -> {
                        int other = new Random().nextInt(3);
                        int result = Math.floorMod(mine - other, 3);
                        duel = moves[other] + ": " + (result == 0 ? "Gleich!" : result == 1 ? "Gewonnen!" : "Verloren!");
                    });
                }
            }
            default -> Extras.draw(app, this, store);
        }
    }

    private boolean removable(String name) {
        return installed(name) && !List.of(BASE).contains(name) && !List.of(DOCK).contains(name);
    }

    private void appInfo() {
        round(4, 20, 144, 196, 0xF022222C);
        text("App-Info", 76, 28, 0xFFFFFFFF);
        Icons.draw(this, infoApp, 60, 42, 3);
        text(font.plainSubstrByWidth(infoApp, 136), 76, 78, 0xFFFFFFFF);
        String state = DOWNLOADS.containsKey(infoApp) ? "Wird geladen ..." : installed(infoApp) ? "Installiert" : "System-App";
        text(state, 76, 94, 0xFFBBBBBB);
        if (DOWNLOADS.containsKey(infoApp)) {
            button("Download abbrechen", 14, 122, 124, 20, 0xFFB03030, () -> {
                DOWNLOADS.remove(infoApp);
                notice = infoApp + " Download abgebrochen";
                noticeUntil = System.currentTimeMillis() + 2500;
                infoApp = "";
            });
        } else if (installed(infoApp)) {
            button("Öffnen", 14, 122, 58, 20, 0xFF2D6CDF, () -> openApp(infoApp));
            if (removable(infoApp)) button("Löschen", 78, 122, 60, 20, 0xFFB03030, () -> {
                if (store.get("apps.confirmDelete").equals("false")) uninstall(infoApp);
                else confirmDelete = true;
            });
        } else {
            text("System-Apps können nicht", 76, 119, 0xFFAAAAAA);
            text("entfernt werden.", 76, 130, 0xFFAAAAAA);
        }
        if (confirmDelete && !infoApp.isEmpty() && removable(infoApp)) {
            text("App wirklich löschen?", 76, 153, 0xFFFFAAAA);
            button("Ja", 26, 160, 44, 18, 0xFFB03030, () -> { confirmDelete = false; uninstall(infoApp); });
            button("Nein", 82, 160, 44, 18, 0xFF3A3A40, () -> confirmDelete = false);
        }
        button("Zurück", 40, 184, 72, 20, 0xFF3A3A40, () -> { infoApp = ""; confirmDelete = false; });
    }

    private void uninstall(String name) {
        List<String> names = new ArrayList<>();
        for (String item : store.get("installed").split(",")) if (!item.isBlank() && !item.equals(name)) names.add(item);
        store.set("installed", String.join(",", names));
        DOWNLOADS.remove(name);
        infoApp = "";
        confirmDelete = false;
        notice = name + " gelöscht";
        noticeUntil = System.currentTimeMillis() + 2500;
    }

    private double[] phonePoint(double px, double py) {
        return new double[]{px - x, py - y};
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
        double[] point = phonePoint(event.x(), event.y());
        double mx = point[0], my = point[1];
        int w = landscape() ? 248 : 152, h = landscape() ? 168 : 242;
        // Rechtsklick irgendwo aufs Handy verschiebt es
        if (event.button() == 1 && mx >= -14 && mx < w + 14 && my >= -20 && my < h) {
            dragging = true;
            dragX = mx;
            dragY = my;
            return true;
        }
        boolean island = mx >= w / 2 - 22 && mx < w / 2 + 22 && my >= -18 && my < 0;
        boolean edge = my >= -20 && my < h && (mx >= -14 && mx < 0 || mx >= w && mx < w + 14);
        if (island || edge) {
            dragging = true;
            dragX = mx;
            dragY = my;
            return true;
        }
        if (mx >= 0 && mx <= w - 28 && my >= -18 && my < 0) {
            trackingSwipe = true;
            swipeStartY = event.y();
            return true;
        }
        for (Zone z : List.copyOf(zones))
            if (hit(z, mx, my)) {
                if (!infoApp.isEmpty()) { Sounds.tap(store); z.action.run(); return true; }
                if (!z.appName.isEmpty()) {
                    pressedApp = z.appName;
                    pressedAt = System.currentTimeMillis();
                    longPressOpened = false;
                    return true;
                }
                Sounds.tap(store);
                z.action.run();
                return true;
            }
        if (!infoApp.isEmpty()) return true;
        return super.mouseClicked(event, doubleClick);
    }

    /** Verkleinert gezeichnete Flächen brauchen die umgerechnete Mausposition. */
    private boolean hit(Zone z, double mx, double my) {
        if (z.inner) { mx = (mx - innerX) / innerScale; my = my / innerScale; }
        return mx >= z.x && mx < z.x + z.w && my >= z.y && my < z.y + z.h;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (!dragging) return super.mouseDragged(event, dx, dy);
        int w = landscape() ? 248 : 152, h = landscape() ? 150 : 220;
        store.set("phone.dx", String.valueOf((int) (event.x() - dragX) - (width - w) / 2));
        store.set("phone.dy", String.valueOf((int) (event.y() - dragY) - (height - h) / 2));
        return true;
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        Controls.move(event, false);
        return super.keyReleased(event);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragging) { dragging = false; return true; }
        if (trackingSwipe) {
            trackingSwipe = false;
            double delta = event.y() - swipeStartY;
            if (delta > 24) {
                notificationOpen = true;
                refreshLiveStreams();
                return true;
            }
            if (delta < -24) {
                notificationOpen = false;
                return true;
            }
            if (notificationOpen) { notificationOpen = false; return true; }
        }
        if (!pressedApp.isEmpty()) {
            if (!longPressOpened) {
                if (System.currentTimeMillis() - pressedAt >= 500) { infoApp = pressedApp; confirmDelete = false; }
                else { Sounds.open(store); openApp(pressedApp); }
            }
            pressedApp = "";
            longPressOpened = false;
            return true;
        }
        if (!infoApp.isEmpty()) return true;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        double[] point = phonePoint(mouseX, mouseY);
        if ((notificationOpen || app.isEmpty()) && point[0] >= 0 && point[0] <= (landscape() ? 248 : 152) && point[1] >= -18 && point[1] <= (landscape() ? 168 : 220)) {
            if (verticalAmount < 0) { notificationOpen = true; refreshLiveStreams(); return true; }
            if (verticalAmount > 0 && notificationOpen) { notificationOpen = false; return true; }
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean charTyped(net.minecraft.client.input.CharacterEvent event) {
        String k = Character.toString(event.codepoint()).replace(",", ".");
        if (app.equals("Rechner") && "0123456789+-*/().".contains(k)) { calc(k); return true; }
        return super.charTyped(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (game != null) {
            int k = event.key();
            if (k == 32 && game.id == 10) { game.drop(); return true; }
            int d = event.isUp() || k == 87 ? 0 : event.isRight() || k == 68 ? 1 : event.isDown() || k == 83 ? 2 : event.isLeft() || k == 65 ? 3 : -1;
            if (d >= 0) { game.move(d); return true; }
        }
        if (app.equals("Rechner")) {
            if (event.isConfirmation()) { calc("="); return true; }
            if (event.key() == 259) { calc("<"); return true; }
        }
        if (Controls.rotate.matches(event)) {
            store.set("phone.orientation", landscape() ? "portrait" : "landscape");
            return true;
        }
        if (Controls.move(event, true)) return true;
        return super.keyPressed(event);
    }

    @Override public boolean isPauseScreen() { return false; }
}
