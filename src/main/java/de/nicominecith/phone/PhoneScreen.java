package de.nicominecith.phone;

import java.net.URI;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.Screenshot;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import com.mojang.blaze3d.Blaze3D;

class PhoneScreen extends Screen {
    enum Page { LOCK, HOME, TWITCH, TWITCH_MEDIA, TWITCH_DISCOVER, TWITCH_PROFILE, EMOTES, WALLPAPER, NOTES, TEXT, PAINT, CAMERA, INFO, MESSAGES, CALC, SHOPPING }

    private record Tap(int x, int y, int w, String label, Runnable action) {
        boolean hit(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + 18; }
    }
    private final List<Tap> taps = new ArrayList<>();
    private static boolean photoMode;
    private static int photoDelay;
    private boolean dragging;
    private double dragX, dragY;
    private Map<String, TwitchEmotes.Emote> emoteMap = Map.of();
    private List<TwitchEmotes.Emote> emoteSource;

    private int W = 160, H = 260;

    private final Store store = new Store(FabricLoader.getInstance().getConfigDir());
    private Page page;
    private TwitchChat chat;
    private EditBox input, target;
    private String result = "";
    private int x, y;
    private int emotePage;
    private boolean authButtonLogin;
    private List<TwitchApi.Channel> foundChannels = List.of();
    private TwitchApi.Channel viewedChannel;
    private String twitchNotice = "";
    private static volatile PhoneScreen activePhone;
    private final PaintCanvas paint = new PaintCanvas();
    private boolean painting, paintSaved;

    PhoneScreen(Page page) {
        super(Component.literal("Nicominecith Phone"));
        this.page = page;
        if (page == Page.PAINT) paint.load(paintWork());
        if (page == Page.TWITCH) this.chat = TwitchSession.chat();
    }

    static void deactivate() { activePhone = null; }

    @Override
    protected void init() {
        activePhone = this;
        taps.clear();
        boolean wide = store.get("phone.orientation").equals("landscape");
        W = wide ? 260 : 160;
        H = wide ? 160 : 260;
        x = Controls.place(width, W, Controls.offset(store, "phone.dx"));
        y = Controls.place(height, H, Controls.offset(store, "phone.dy"));
        String draft = input == null ? null : input.getValue();
        input = null;
        switch (page) {
            case LOCK -> button("Entsperren", 30, wide ? 130 : 215, 100, () -> open(Page.HOME));
            case HOME -> {
                button("Twitch", 14, 50, 62, () -> open(Page.TWITCH));
                button("Notizen", wide ? 98 : 84, 50, 62, () -> open(Page.NOTES));
                button("Wallpaper", wide ? 182 : 14, 50, 62, () -> open(Page.WALLPAPER));
                button("Info", 14, 78, 62, () -> open(Page.INFO));
                button("Nachrichten", wide ? 98 : 84, 78, 62, () -> open(Page.MESSAGES));
                button("Rechner", wide ? 182 : 14, 78, 62, () -> open(Page.CALC));
            }
            case TWITCH -> {
                boolean landscape = W > H;
                fieldAt(chat == null ? store.get("twitch.channel") : store.get("twitch.draft"), chat == null ? "Kanalname" : "Nachricht",
                    14, landscape ? 111 : 190, landscape ? 232 : 132);
                if (chat != null) store.set("twitch.draft", "");
                authButtonLogin = !TwitchOAuth.loggedIn(store);
                if (chat == null) button(authButtonLogin ? "Mit Twitch anmelden" : "Chat verbinden", 14,
                    landscape ? 136 : 212, landscape ? 112 : 132, this::connect);
                else {
                    button("Senden", 14, landscape ? 136 : 212, landscape ? 48 : 40,
                        () -> { chat.send(input.getValue()); Sounds.send(store); input.setValue(""); store.set("twitch.draft", ""); });
                    button("Emotes", landscape ? 68 : 58, landscape ? 136 : 212, landscape ? 52 : 44, this::openEmotes);
                    button(landscape ? "Medien" : "Mehr", landscape ? 176 : 106, landscape ? 136 : 212,
                        landscape ? 54 : 40, () -> open(Page.TWITCH_MEDIA));
                }
                if (landscape) {
                    button("Entdecken", 14, 25, 68, () -> open(Page.TWITCH_DISCOVER));
                    button("Profil", 88, 25, 48, () -> loadProfile(store.get("twitch.channel")));
                    button("Emotes", 142, 25, 52, this::openEmotes);
                    button("▶ Live", 200, 25, 48, this::watchTyped);
                    if (chat == null) button("▶ Stream ansehen", 60, 82, 140, this::watchTyped);
                } else if (chat == null) {
                    button("▶ Stream ansehen", 14, 130, 132, this::watchTyped);
                    button("Wer ist live?", 14, 154, 132, () -> open(Page.TWITCH_DISCOVER));
                } else button("▶ Stream ansehen", 14, 20, 132, () -> openTwitchSite(""));
            }
            case TWITCH_MEDIA -> {
                boolean landscape = W > H;
                button("Stream in Minecraft", 14, landscape ? 48 : 54, landscape ? 144 : 132,
                    () -> openTwitchSite(""));
                button("Clips", landscape ? 14 : 14, landscape ? 72 : 80, landscape ? 68 : 132,
                    () -> openTwitchSite("/clips"));
                button("Videos", landscape ? 88 : 14, landscape ? 72 : 106, landscape ? 68 : 132,
                    () -> openTwitchSite("/videos"));
                button("Streamer suchen", landscape ? 162 : 14, landscape ? 72 : 132, landscape ? 78 : 132,
                    () -> open(Page.TWITCH_DISCOVER));
                button("Kanalprofil", landscape ? 14 : 14, landscape ? 98 : 158, landscape ? 68 : 132,
                    () -> loadProfile(store.get("twitch.channel")));
                button("Zurück", landscape ? 88 : 30, landscape ? 98 : 218, landscape ? 68 : 100,
                    () -> open(Page.TWITCH));
                if (TwitchOAuth.loggedIn(store)) button("Abmelden", landscape ? 162 : 30, landscape ? 98 : 188,
                    landscape ? 78 : 100, () -> { TwitchOAuth.logout(store); chat = null; open(Page.TWITCH); });
            }
            case TWITCH_DISCOVER -> {
                boolean landscape = W > H;
                fieldAt(store.get("twitch.search"), "Streamer suchen", 10, landscape ? 39 : 42,
                    landscape ? 174 : 140);
                button("Suchen", landscape ? 188 : 10, landscape ? 39 : 64, landscape ? 60 : 140,
                    this::searchChannels);
                int count = Math.min(landscape ? 4 : 5, foundChannels.size());
                for (int i = 0; i < count; i++) {
                    TwitchApi.Channel channel = foundChannels.get(i);
                    int rowY = (landscape ? 64 : 90) + i * (landscape ? 17 : 21);
                    button(font.plainSubstrByWidth((channel.live() ? "● " : "○ ") + channel.name(), landscape ? 116 : 92),
                        10, rowY, landscape ? 122 : 96, () -> loadProfile(channel.login()));
                    button("Profil", landscape ? 140 : 110, rowY, landscape ? 48 : 40,
                        () -> loadProfile(channel.login()));
                }
                button("Zurück", landscape ? 188 : 30, landscape ? 130 : 212,
                    landscape ? 60 : 100, () -> open(Page.TWITCH));
            }
            case TWITCH_PROFILE -> {
                boolean landscape = W > H;
                button("▶ Stream ansehen", 10, landscape ? 104 : 170, landscape ? 198 : 140, () -> {
                    if (viewedChannel != null) minecraft.gui.setScreen(new TwitchBrowserScreen(this, store, TwitchBrowserScreen.live(viewedChannel.login())));
                });
                button("Kanal wechseln", 10, landscape ? 126 : 194, landscape ? 118 : 140, () -> {
                    if (viewedChannel != null) {
                        store.set("twitch.channel", viewedChannel.login());
                        chat = null;
                        TwitchSession.setChat(null);
                        open(Page.TWITCH);
                    }
                });
                button("Zurück", landscape ? 138 : 30, landscape ? 126 : 218,
                    landscape ? 70 : 100, () -> open(Page.TWITCH_DISCOVER));
            }
            case EMOTES -> {
                List<TwitchEmotes.Emote> available = TwitchEmotes.list();
                int columns = wide ? 4 : 2;
                int capacity = wide ? 16 : 18;
                int start = emotePage * capacity;
                for (int i = 0; i < Math.min(capacity, available.size() - start); i++) {
                    TwitchEmotes.Emote emote = available.get(start + i);
                    int column = i % columns, row = i / columns;
                    int bw = wide ? 56 : 64;
                    int bx = 10 + column * (wide ? 60 : 70);
                    int by = 42 + row * 20;
                    button(font.plainSubstrByWidth(emote.name(), bw - 6), bx, by, bw, () -> {
                        store.set("twitch.draft", store.get("twitch.draft") + emote.name() + " ");
                        open(Page.TWITCH);
                    });
                }
                int pageCount = Math.max(1, (available.size() + capacity - 1) / capacity);
                button("<", wide ? 14 : 14, wide ? 132 : 232, wide ? 42 : 38,
                    () -> { emotePage = Math.floorMod(emotePage - 1, pageCount); rebuildWidgets(); });
                button("Zurück", wide ? 94 : 58, wide ? 132 : 232, wide ? 70 : 42, () -> open(Page.TWITCH));
                button(">", wide ? 188 : 108, wide ? 132 : 232, wide ? 42 : 38,
                    () -> { emotePage = (emotePage + 1) % pageCount; rebuildWidgets(); });
            }
            case WALLPAPER -> {
                for (int i = 0; i < 4; i++) {
                    String id = String.valueOf(i);
                    button("Farbe " + (i + 1), i % 2 == 0 ? 14 : 84, 40 + i / 2 * 22, 62, () -> pick(id));
                }
                String[] looks = {"Java", "Bundle", "Bedrock", "Bedrock 2"};
                for (int i = 0; i < looks.length; i++) {
                    String id = "mc" + (i + 1);
                    button(looks[i], i % 2 == 0 ? 14 : 84, (wide ? 84 : 92) + i / 2 * 22, 62, () -> pick(id));
                }
                List<Path> files = store.wallpapers();
                int fileLimit = wide ? 0 : 2;
                for (int i = 0; i < Math.min(fileLimit, files.size()); i++) {
                    String name = files.get(i).getFileName().toString();
                    button(font.plainSubstrByWidth(name, wide ? 220 : 120), 14, 142 + i * 22, wide ? 232 : 132, () -> pick(name));
                }
                button("Ordner öffnen", 14, wide ? 130 : 205, 132, () -> Blaze3D.openUri(store.walls.toUri()));
            }
            case NOTES -> {
                field(store.get("note"), "Notiz");
                button("Speichern", 30, wide ? 130 : 212, 100, () -> store.set("note", input.getValue()));
            }
            case TEXT -> {
                field("", "Nachricht schreiben");
                input.setMaxLength(180);
                button("Senden", 30, wide ? 130 : 212, 100, this::sendLocalText);
            }
            case PAINT -> paintButtons(wide);
            case CAMERA -> {
                button("Foto aufnehmen", 14, wide ? 130 : 190, wide ? 150 : 132, this::capturePhoto);
                button("Screenshots", wide ? 172 : 14, wide ? 130 : 212, wide ? 74 : 132,
                    () -> Blaze3D.openUri(FabricLoader.getInstance().getGameDir().resolve("screenshots").toUri()));
            }
            case INFO -> { }
            case MESSAGES -> {
                String name = target == null ? "" : target.getValue();
                List<String> online = onlinePlayers(name);
                target = new EditBox(font, x + 14, y + 50, 92, 18, Component.literal("Spielername"));
                target.setMaxLength(16);
                target.setHint(Component.literal("Spielername"));
                target.setValue(name);
                addRenderableWidget(target);
                button("Suchen", 110, 50, 38, () -> rebuildWidgets());
                int rows = Math.min(W > H ? 2 : 4, online.size());
                for (int i = 0; i < rows; i++) {
                    String playerName = online.get(i);
                    int rowY = (W > H ? 76 : 78) + i * (W > H ? 17 : 21);
                    button("● " + font.plainSubstrByWidth(playerName, 112), 12, rowY, 136,
                        () -> target.setValue(playerName));
                }
                field("", "Nachricht");
                input.setMaxLength(200);
                button("Senden", 30, wide ? 130 : 212, 100, this::message);
            }
            case SHOPPING -> {
                List<String> items = shopping();
                int rows = Math.min(wide ? 3 : 6, items.size());
                for (int i = 0; i < rows; i++) {
                    int item = items.size() - rows + i;
                    button("✔ " + font.plainSubstrByWidth(items.get(item), W - 48), 14, (wide ? 36 : 40) + i * 20, W - 28, () -> {
                        items.remove(item);
                        store.set("shopping", String.join("\n", items));
                        rebuildWidgets();
                    });
                }
                field("", "Was brauchst du?");
                button("Hinzufügen", 30, wide ? 130 : 212, 100, this::addItem);
            }
            case CALC -> {
                field("", "z.B. 64*27+5");
                button("=", 30, wide ? 130 : 212, 100, this::calculate);
            }
        }
        if (input != null && draft != null) input.setValue(draft);
        if (page != Page.LOCK) {
            if (wide) button("⌂", 222, 4, 24, () -> open(Page.HOME));
            else button("●", 65, 236, 30, () -> open(Page.HOME));
        }
    }

    private void button(String label, int bx, int by, int w, Runnable action) {
        taps.add(new Tap(x + bx, y + by, w, label, action));
    }

    private void drawTaps(GuiGraphicsExtractor g) {
        for (Tap t : taps) {
            int color = 0xFF2D6CDF;
            g.fill(t.x() + 1, t.y(), t.x() + t.w() - 1, t.y() + 18, color);
            g.fill(t.x(), t.y() + 1, t.x() + t.w(), t.y() + 17, color);
            g.centeredText(font, font.plainSubstrByWidth(t.label(), t.w() - 4), t.x() + t.w() / 2, t.y() + 5, 0xFFFFFFFF);
        }
    }

    private void field(String value, String hint) {
        fieldAt(value, hint, 14, H > W ? 190 : 111, W - 28);
    }

    private void fieldAt(String value, String hint, int bx, int by, int fieldWidth) {
        input = new EditBox(font, x + bx, y + by, fieldWidth, 18, Component.literal(hint));
        input.setMaxLength(450);
        input.setHint(Component.literal(hint));
        input.setValue(value);
        addRenderableWidget(input);
    }

    private void open(Page next) {
        if (next == Page.HOME) { minecraft.gui.setScreen(new AppScreen(store)); return; }
        page = next;
        input = null;
        target = null;
        result = "";
        rebuildWidgets();
        if (next == Page.TWITCH_DISCOVER && foundChannels.isEmpty()) loadLive();
    }

    private void watchTyped() {
        String typed = input == null ? "" : input.getValue().trim().toLowerCase(Locale.ROOT).replace("#", "");
        if (chat == null && typed.matches("[a-z0-9_]{1,25}")) store.set("twitch.channel", typed);
        openTwitchSite("");
    }

    private void loadLive() {
        if (!TwitchOAuth.loggedIn(store)) { twitchNotice = "Bitte zuerst mit Twitch anmelden."; return; }
        twitchNotice = "Livestreams werden geladen ...";
        TwitchOAuth.withValidToken(store, (login, token) -> {
            if (token.isBlank()) { runOnClient(() -> twitchNotice = "Bitte neu anmelden."); return; }
            TwitchApi.liveStreams(token).whenComplete((channels, error) -> runOnClient(() -> {
                if (!foundChannels.isEmpty() || page != Page.TWITCH_DISCOVER) return;
                if (error != null) { twitchNotice = "Laden fehlgeschlagen"; return; }
                foundChannels = channels;
                twitchNotice = "";
                rebuildWidgets();
            }));
        });
    }

    private void connect() {
        String channel = input.getValue().trim().toLowerCase(Locale.ROOT).replace("#", "");
        if (!channel.matches("[a-z0-9_]{1,25}")) { result = "Ungültiger Kanalname"; return; }
        store.set("twitch.channel", channel);
        if (!TwitchOAuth.loggedIn(store)) {
            TwitchOAuth.login(store);
            result = "Browseranmeldung gestartet";
            return;
        }
        if (TwitchOAuth.working()) return;
        TwitchOAuth.withValidToken(store, (login, token) -> minecraft.execute(() -> {
            if (token.isBlank()) { result = TwitchOAuth.status(); return; }
            TwitchChat next = new TwitchChat();
            if (!next.connect(channel, login, token)) { result = "Chat konnte nicht verbunden werden"; return; }
            chat = next;
            TwitchSession.setChat(next);
            TwitchEmotes.load(channel, token);
            input = null;
            rebuildWidgets();
        }));
    }

    private void searchChannels() {
        String query = input == null ? "" : input.getValue().trim();
        if (query.isBlank()) { twitchNotice = "Suchbegriff eingeben"; return; }
        store.set("twitch.search", query);
        twitchNotice = "Suche läuft ...";
        TwitchOAuth.withValidToken(store, (login, token) -> {
            if (token.isBlank()) { runOnClient(() -> twitchNotice = "Bitte zuerst mit Twitch anmelden."); return; }
            TwitchApi.search(query, token).whenComplete((channels, error) -> runOnClient(() -> {
                if (error != null) { twitchNotice = "Twitch-Suche fehlgeschlagen"; foundChannels = List.of(); }
                else { foundChannels = channels; twitchNotice = channels.isEmpty() ? "Keine Kanäle gefunden" : channels.size() + " Kanäle"; }
                rebuildWidgets();
            }));
        });
    }

    private void loadProfile(String login) {
        String clean = login == null ? "" : login.trim().replace("#", "");
        if (!clean.matches("[a-zA-Z0-9_]{1,25}")) { twitchNotice = "Kanalname eingeben"; open(Page.TWITCH_DISCOVER); return; }
        viewedChannel = null;
        twitchNotice = "Profil wird geladen ...";
        open(Page.TWITCH_PROFILE);
        TwitchOAuth.withValidToken(store, (user, token) -> {
            if (token.isBlank()) { runOnClient(() -> { twitchNotice = "Bitte zuerst mit Twitch anmelden."; rebuildWidgets(); }); return; }
            TwitchApi.profile(clean, token).whenComplete((profile, error) -> runOnClient(() -> {
                viewedChannel = profile;
                twitchNotice = error == null ? "" : "Profil konnte nicht geladen werden";
                rebuildWidgets();
            }));
        });
    }

    private void openTwitchSite(String suffix) {
        String channel = store.get("twitch.channel").trim().toLowerCase(Locale.ROOT);
        if (!channel.matches("[a-z0-9_]{1,25}")) {
            twitchNotice = "Erst einen gültigen Kanal verbinden.";
            open(Page.TWITCH);
            return;
        }
        if (suffix.isEmpty()) startChat(channel);
        minecraft.gui.setScreen(new TwitchBrowserScreen(this, store, suffix.isEmpty()
            ? TwitchBrowserScreen.live(channel)
            : "https://m.twitch.tv/" + channel + suffix));
    }

    /** Verbindet den Chat auch ohne Anmeldung (dann nur mitlesen). */
    private void startChat(String channel) {
        if (chat != null) return;
        if (!TwitchOAuth.loggedIn(store)) { useChat(channel, "", ""); return; }
        TwitchOAuth.withValidToken(store, (login, token) -> minecraft.execute(() -> useChat(channel, login, token)));
    }

    private void useChat(String channel, String login, String token) {
        if (chat != null) return;
        TwitchChat next = new TwitchChat();
        if (!next.connect(channel, login, token)) return;
        chat = next;
        TwitchSession.setChat(next);
        if (!token.isBlank()) TwitchEmotes.load(channel, token);
        input = null;
        rebuildWidgets();
    }

    private void runOnClient(Runnable action) {
        if (minecraft != null) minecraft.execute(action);
    }

    @Override
    public void tick() {
        if (page == Page.TWITCH && chat == null && authButtonLogin == TwitchOAuth.loggedIn(store)) {
            authButtonLogin = !TwitchOAuth.loggedIn(store);
            rebuildWidgets();
        }
        super.tick();
    }

    /** Nutzt den normalen /msg-Befehl: keine Mod auf dem Server nötig. */
    private void message() {
        String name = target.getValue().trim(), text = input.getValue().trim();
        if (!name.matches("[A-Za-z0-9_]{3,16}") || text.isEmpty()) result = "Name und Text eingeben";
        else if (minecraft.player == null) result = "Nicht in einer Welt";
        else {
            minecraft.player.connection.sendCommand("msg " + name + " " + text);
            input.setValue("");
            result = "Gesendet, Antwort im Chat";
        }
    }

    private List<String> onlinePlayers(String query) {
        if (minecraft.player == null || minecraft.player.connection == null) return List.of();
        String filter = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        return minecraft.player.connection.getOnlinePlayers().stream()
            .map(info -> info.getProfile().name())
            .filter(name -> filter.isEmpty() || name.toLowerCase(Locale.ROOT).contains(filter))
            .distinct().sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }

    private List<String> shopping() {
        return new ArrayList<>(store.get("shopping").lines().filter(line -> !line.isBlank()).toList());
    }

    private void addItem() {
        String text = input.getValue().trim();
        if (text.isEmpty()) return;
        List<String> items = shopping();
        items.add(text);
        store.set("shopping", String.join("\n", items));
        input = null;
        rebuildWidgets();
    }

    private void calculate() {
        try { result = "= " + Calc.eval(input.getValue()); }
        catch (RuntimeException e) { result = "Ungültige Rechnung"; }
    }

    private void pick(String wallpaper) {
        store.set("wallpaper", wallpaper);
    }

    private void sendLocalText() {
        String message = input.getValue().trim().replace('\n', ' ').replace('\r', ' ');
        if (message.isEmpty()) return;
        List<String> lines = new ArrayList<>();
        if (!store.get("text.history").isBlank()) lines.addAll(Arrays.asList(store.get("text.history").split("\\n")));
        lines.add("Du: " + message);
        while (lines.size() > 30) lines.remove(0);
        store.set("text.history", String.join("\n", lines));
        input.setValue("");
    }

    private Path paintWork() { return store.dir.resolve("paint-work.png"); }

    private void paintButtons(boolean wide) {
        PaintCanvas.Tool[] tools = PaintCanvas.Tool.values();
        String[] names = {"Stift", "Gummi", "Eimer"};
        for (int i = 0; i < tools.length; i++) {
            PaintCanvas.Tool tool = tools[i];
            button(names[i], wide ? 160 : 8 + i * 49, wide ? 78 + i * 19 : 182, wide ? 92 : 46,
                () -> paint.tool = tool);
        }
        int left = wide ? 160 : 8, top = wide ? 136 : 202, step = wide ? 23 : 37, w = wide ? 22 : 34;
        button(paint.size + "px", left, top, w, () -> { paint.size = paint.size % 3 + 1; rebuildWidgets(); });
        button("↶", left + step, top, w, () -> { paint.undo(); changed(); });
        button("Neu", left + step * 2, top, w, () -> { paint.clear(); changed(); });
        button(paintSaved ? "✔" : "Save", left + step * 3, top, w, this::savePaint);
    }

    private void changed() {
        if (!paintSaved) return;
        paintSaved = false;
        rebuildWidgets();
    }

    /** Landet bei den Screenshots und damit auch in der Galerie. */
    private void savePaint() {
        try {
            String name = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd_HH.mm.ss")) + "_paint.png";
            paint.write(FabricLoader.getInstance().getGameDir().resolve("screenshots").resolve(name), 8);
            paintSaved = true;
            rebuildWidgets();
        } catch (java.io.IOException e) {
            System.err.println("[nicophone] " + e);
        }
    }

    private void capturePhoto() {
        photoMode = true;
        minecraft.gui.setScreen(null);
    }

    /** Im Fotomodus löst die Handy-Taste aus. */
    static boolean snap() {
        if (!photoMode) return false;
        photoMode = false;
        photoDelay = 2;
        return true;
    }

    static void tickPhoto(Minecraft minecraft) {
        if (photoDelay == 0 || --photoDelay > 0) return;
        Screenshot.grab(minecraft, false);
        Sounds.shutter(new Store(FabricLoader.getInstance().getConfigDir()));
        minecraft.gui.setScreen(new PhoneScreen(Page.CAMERA));
    }

    private int paintLeft() { return x + 8; }
    private int paintTop() { return y + 24; }
    private int paintCol(double mx) { return (int) Math.floor((mx - paintLeft()) / PaintCanvas.CELL); }
    private int paintRow(double my) { return (int) Math.floor((my - paintTop()) / PaintCanvas.CELL); }
    private int swatchX(int i) { return x + (W > H ? 160 + i % 4 * 23 : 10 + i % 6 * 23); }
    private int swatchY(int i) { return y + (W > H ? 24 + i / 4 * 17 : 148 + i / 6 * 16); }

    private void drawPaint(GuiGraphicsExtractor g) {
        int left = paintLeft(), top = paintTop(), cell = PaintCanvas.CELL;
        int right = left + PaintCanvas.COLS * cell, bottom = top + PaintCanvas.ROWS * cell;
        // Rahmen nur außen herum, unter der Leinwand liegt nichts
        g.fill(left - 2, top - 2, right + 2, top, 0xFF77777F);
        g.fill(left - 2, bottom, right + 2, bottom + 2, 0xFF77777F);
        g.fill(left - 2, top, left, bottom, 0xFF77777F);
        g.fill(right, top, right + 2, bottom, 0xFF77777F);
        PaintTexture.draw(g, paint.pixels, left, top);
        for (int i = 0; i < PaintCanvas.COLORS.length; i++) {
            int sx = swatchX(i), sy = swatchY(i);
            g.fill(sx - 1, sy - 1, sx + 21, sy + 14, PaintCanvas.COLORS[i] == paint.color ? 0xFFFFFFFF : 0xFF55555C);
            g.fill(sx + 1, sy + 1, sx + 19, sy + 12, PaintCanvas.COLORS[i]);
        }
    }

    /** Weiße Linie unter dem gewählten Werkzeug. */
    private void markTool(GuiGraphicsExtractor g) {
        boolean wide = W > H;
        int i = paint.tool.ordinal();
        int left = x + (wide ? 160 : 8 + i * 49), top = y + (wide ? 78 + i * 19 : 182), w = wide ? 92 : 46;
        g.fill(left + 3, top + 15, left + w - 3, top + 17, 0xFFFFFFFF);
    }

    void rotate() {
        store.set("phone.orientation", store.get("phone.orientation").equals("landscape") ? "portrait" : "landscape");
        rebuildWidgets();
    }

    static boolean rotateCurrent() {
        PhoneScreen current = activePhone;
        if (current == null) return false;
        current.rotate();
        return true;
    }

    private void openEmotes() {
        store.set("twitch.draft", input == null ? "" : input.getValue());
        emotePage = 0;
        open(Page.EMOTES);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        boolean typing = input != null && input.isFocused() || target != null && target.isFocused();
        if (!typing) {
            if (Controls.rotate.matches(event)) { rotate(); return true; }
            if (Controls.move(event, true)) return true;
        }
        if (input != null && input.isFocused() && event.isConfirmation()) {
            if (page == Page.MESSAGES) message();
            else if (page == Page.CALC) calculate();
            else if (page == Page.NOTES) store.set("note", input.getValue());
            else if (page == Page.SHOPPING) addItem();
            else if (page == Page.TWITCH_DISCOVER) searchChannels();
            else if (page == Page.TEXT) sendLocalText();
            else if (page == Page.TWITCH && chat == null) connect();
            else if (page == Page.TWITCH) { chat.send(input.getValue()); input.setValue(""); }
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        Controls.move(event, false);
        return super.keyReleased(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        boolean onField = input != null && input.isMouseOver(event.x(), event.y())
            || target != null && target.isMouseOver(event.x(), event.y());
        if (!onField) setFocused(null);
        // Am Rand oder an der schwarzen Kamera-Insel ziehen
        boolean island = Math.abs(event.x() - (x + W / 2)) < 22 && event.y() >= y && event.y() < y + 16;
        boolean edge = event.y() >= y - 4 && event.y() < y + H + 4
            && (event.x() >= x - 10 && event.x() < x + 4 || event.x() >= x + W - 4 && event.x() < x + W + 10);
        if (island || edge || event.button() == 1 && event.x() >= x && event.x() < x + W && event.y() >= y && event.y() < y + H) {
            dragging = true;
            dragX = event.x() - x;
            dragY = event.y() - y;
            return true;
        }
        for (Tap t : List.copyOf(taps))
            if (t.hit(event.x(), event.y())) {
                Sounds.tap(store);
                t.action().run();
                return true;
            }
        if (page == Page.PAINT) {
            for (int c = 0; c < PaintCanvas.COLORS.length; c++)
                if (event.x() >= swatchX(c) && event.x() < swatchX(c) + 20
                        && event.y() >= swatchY(c) && event.y() < swatchY(c) + 13) {
                    paint.color = PaintCanvas.COLORS[c];
                    if (paint.tool == PaintCanvas.Tool.ERASER) paint.tool = PaintCanvas.Tool.PEN;
                    return true;
                }
            int col = paintCol(event.x()), row = paintRow(event.y());
            if (col >= 0 && col < PaintCanvas.COLS && row >= 0 && row < PaintCanvas.ROWS) {
                painting = true;
                paint.press(col, row);
                changed();
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging) {
            store.set("phone.dx", String.valueOf((int) (event.x() - dragX) - (width - W) / 2));
            store.set("phone.dy", String.valueOf((int) (event.y() - dragY) - (height - H) / 2));
            rebuildWidgets();
            return true;
        }
        if (page == Page.PAINT && painting) {
            paint.drag(paintCol(event.x()), paintRow(event.y()));
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragging) { dragging = false; return true; }
        if (page == Page.PAINT && painting) { painting = false; return true; }
        return super.mouseReleased(event);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        Ui ui = new Ui() {
            public void rect(int rx, int ry, int w, int h, int c) { g.fill(x + rx, y + ry, x + rx + w, y + ry + h, c); }
            public void image(String n, int ix, int iy, int w, int h) { Images.draw(g, n, x + ix, y + iy, w, h); }
            public void text(String t, int cx, int ty, int c) { }
            public void button(String l, int bx, int by, int w, int h, int c, Runnable a) { }
        };
        Skin.frame(ui, store, -2, 0, W + 4, H);
        if (page == Page.TWITCH || page == Page.TWITCH_DISCOVER || page == Page.TWITCH_PROFILE || page == Page.TWITCH_MEDIA)
            g.fill(x + 4, y + 15, x + W - 4, y + H - 12, 0xFF0E0E10);
        else Wallpaper.draw(ui, store, 4, 6, W - 8, H - 12);
        g.fill(x + W / 2 - 20, y + 6, x + W / 2 + 20, y + 13, 0xFF000000);

        LocalDateTime now = LocalDateTime.now();
        g.text(font, Skin.time(store), x + 10, y + 8, 0xFFFFFFFF);
        for (int i = 0; i < 4; i++) ui.rect(W - 37 + i * 3, 15 - i * 2, 2, 2 + i * 2, 0xFFFFFFFF);
        ui.round(W - 22, 9, 16, 8, 0x88FFFFFF);
        ui.rect(W - 20, 11, 11, 4, 0xFF4CD964);

        switch (page) {
            case LOCK -> {
                g.centeredText(font, now.format(DateTimeFormatter.ofPattern("HH:mm")), x + W / 2, y + 60, 0xFFFFFFFF);
                g.centeredText(font, now.format(DateTimeFormatter.ofPattern("EEEE, d. MMMM", Locale.GERMANY)), x + W / 2, y + 76, 0xFFDDDDDD);
            }
            case HOME -> g.centeredText(font, "Nicominecith Phone", x + W / 2, y + 28, 0xFFFFFFFF);
            case TWITCH -> drawChat(g);
            case TWITCH_MEDIA -> {
                g.centeredText(font, "Twitch Medien", x + W / 2, y + 24, 0xFFFFFFFF);
                g.centeredText(font, "Profil und Streamersuche", x + W / 2, y + 35, 0xFFDDDDDD);
            }
            case TWITCH_DISCOVER -> {
                g.centeredText(font, "Twitch entdecken", x + W / 2, y + 24, 0xFFFFFFFF);
                if (!twitchNotice.isBlank()) drawWrapped(g, List.of(twitchNotice), y + (W > H ? 57 : 78), y + (W > H ? 120 : 190));
                if (foundChannels.isEmpty() && twitchNotice.isBlank())
                    g.centeredText(font, "Streamer, Spiele oder Tags suchen", x + W / 2, y + 82, 0xFFBBBBBB);
            }
            case TWITCH_PROFILE -> {
                g.centeredText(font, "Twitch Profil", x + W / 2, y + 24, 0xFFFFFFFF);
                if (viewedChannel == null) drawWrapped(g, List.of(twitchNotice), y + 47, y + (W > H ? 115 : 180));
                else drawWrapped(g, List.of(viewedChannel.name(), "@" + viewedChannel.login(),
                    viewedChannel.live() ? "LIVE · " + viewedChannel.viewers() + " Zuschauer" : "Offline",
                    viewedChannel.game().isBlank() ? "" : "Kategorie: " + viewedChannel.game(),
                    viewedChannel.title().isBlank() ? "" : viewedChannel.title()), y + 47, y + (W > H ? 100 : 165));
            }
            case EMOTES -> {
                g.centeredText(font, "BTTV + 7TV Emotes", x + W / 2, y + 23, 0xFFFFFFFF);
                int capacity = W > H ? 16 : 18;
                int pages = Math.max(1, (TwitchEmotes.list().size() + capacity - 1) / capacity);
                g.centeredText(font, TwitchEmotes.status() + "   " + (emotePage + 1) + "/" + pages,
                    x + W / 2, y + 33, 0xFFDDDDDD);
                if (TwitchEmotes.list().isEmpty())
                    g.centeredText(font, "Verbinde den Chat, um Emotes zu laden", x + W / 2, y + 68, 0xFFBBBBBB);
            }
            case WALLPAPER -> g.centeredText(font, "Wallpaper", x + W / 2, y + 24, 0xFFFFFFFF);
            case NOTES -> {
                g.centeredText(font, "Notizen", x + W / 2, y + 24, 0xFFFFFFFF);
                drawWrapped(g, List.of(store.get("note")), y + 42, y + (W > H ? 104 : 184));
            }
            case TEXT -> {
                g.centeredText(font, "Text", x + W / 2, y + 24, 0xFFFFFFFF);
                List<String> lines = store.get("text.history").isBlank() ? List.of("Nachrichten erscheinen hier.")
                    : Arrays.asList(store.get("text.history").split("\\n"));
                int lineY = y + 46;
                int maxY = y + (W > H ? 104 : 180);
                for (String line : lines.subList(Math.max(0, lines.size() - Math.max(1, (maxY - lineY) / 22)), lines.size())) {
                    g.fill(x + 12, lineY - 3, x + W - 12, lineY + 16, 0xFF376A59);
                    String shown = font.plainSubstrByWidth(line, W - 32);
                    g.text(font, shown, x + 18, lineY, 0xFFFFFFFF);
                    lineY += 22;
                }
            }
            case PAINT -> drawPaint(g);
            case CAMERA -> {
                g.centeredText(font, "Kamera", x + W / 2, y + 24, 0xFFFFFFFF);
                int top = y + (W > H ? 38 : 42), bottom = y + (W > H ? 116 : 176);
                g.fill(x + 14, top, x + W - 14, bottom, 0xFF1E2A2B);
                for (int i = 1; i < 3; i++) g.fill(x + 14 + (W - 28) * i / 3, top, x + 15 + (W - 28) * i / 3, bottom, 0x447FFFFF);
                for (int i = 1; i < 3; i++) g.fill(x + 14, top + (bottom - top) * i / 3, x + W - 14, top + 1 + (bottom - top) * i / 3, 0x447FFFFF);
                g.centeredText(font, minecraft.player == null ? "Keine Welt geöffnet" : "Live-Sucher", x + W / 2, bottom - 14, 0xFFFFFFFF);
                g.centeredText(font, "Zielen, dann K", x + W / 2, top + 8, 0xFFBBE8C4);
            }
            case MESSAGES, CALC -> {
                g.centeredText(font, page == Page.CALC ? "Rechner" : "Nachrichten", x + W / 2, y + 24, 0xFFFFFFFF);
                if (page == Page.MESSAGES) {
                    int onlineCount = minecraft.player == null ? 0 : minecraft.player.connection.getOnlinePlayers().size();
                    g.centeredText(font, onlineCount == 0 ? "Keine Spielerliste verfügbar" : onlineCount + " Spieler online · antippen zum Auswählen",
                        x + W / 2, y + 72, 0xFFB8C6D8);
                    if (!result.isBlank()) g.centeredText(font, result, x + W / 2, y + (W > H ? 106 : 178), 0xFFFFFFFF);
                } else g.centeredText(font, result, x + W / 2, y + 120, 0xFFFFFFFF);
            }
            case SHOPPING -> g.centeredText(font, "Shoppingliste", x + W / 2, y + 24, 0xFFFFFFFF);
            case INFO -> {
                var p = minecraft.player;
                if (p != null) drawWrapped(g, List.of("X: " + p.getBlockX(), "Y: " + p.getBlockY(), "Z: " + p.getBlockZ(),
                    "Leben: " + (int) p.getHealth(), "FPS: " + minecraft.getFps()), y + 40, y + (W > H ? 138 : 200));
            }
        }
        drawTaps(g);
        if (page == Page.PAINT) markTool(g);
        super.extractRenderState(g);
    }

    private void drawChat(GuiGraphicsExtractor g) {
        boolean wide = W > H;
        int top = wide ? 44 : chat == null ? 20 : 40;
        int bottom = wide ? 106 : 186;
        g.fill(x + 8, y + top, x + W - 8, y + bottom, 0xCC18181B);
        g.fill(x + 8, y + top, x + W - 8, y + top + 14, 0xFF9146FF);
        g.centeredText(font, chat == null ? "Twitch Login" : "#" + store.get("twitch.channel"), x + W / 2, y + top + 3, 0xFFFFFFFF);
        if (chat != null) drawTwitchMessages(g, chat.lines(), y + top + 18, y + bottom - 2);
        else drawWrapped(g, List.of(TwitchOAuth.status().isBlank() ? "Mit Twitch anmelden, um Chat zu lesen und zu schreiben." : TwitchOAuth.status()), y + top + 18, y + (wide ? 80 : 126));
    }

    private record Part(String text, EmoteImages.Picture picture, int x, int color) {}

    private void drawTwitchMessages(GuiGraphicsExtractor g, List<String> messages, int top, int bottom) {
        if (emoteSource != TwitchEmotes.list()) {
            emoteSource = TwitchEmotes.list();
            emoteMap = new HashMap<>();
            for (TwitchEmotes.Emote e : emoteSource) emoteMap.put(e.name(), e);
        }
        List<List<Part>> rows = new ArrayList<>();
        int max = W - 24;
        // Nur so viele Nachrichten aufbereiten, wie höchstens sichtbar sind
        for (String message : messages.subList(Math.max(0, messages.size() - 20), messages.size())) {
            int color = chat.colorForLine(message);
            int colon = message.indexOf(": ");
            List<Part> row = new ArrayList<>();
            int cursor = 0, nameWords = colon > 0 ? message.substring(0, colon).split(" ").length : 0, index = 0;
            for (String word : message.split(" ")) {
                int tint = index++ < nameWords ? color : 0xFFF0F0F0;
                TwitchEmotes.Emote emote = emoteMap.get(word);
                EmoteImages.Picture picture = emote == null ? null : EmoteImages.get(emote);
                do {
                    String piece = picture != null ? word : font.plainSubstrByWidth(word, max);
                    int width = picture != null ? picture.width() : font.width(piece);
                    if (cursor > 0 && cursor + width > max) { rows.add(row); row = new ArrayList<>(); cursor = 0; }
                    row.add(new Part(piece, picture, cursor, tint));
                    cursor += width + 4;
                    word = picture != null || piece.isEmpty() ? "" : word.substring(piece.length());
                } while (!word.isEmpty());
            }
            rows.add(row);
        }
        int first = rows.size(), used = 0;
        while (first > 0) {
            int h = rowHeight(rows.get(first - 1));
            if (used + h > bottom - top) break;
            used += h;
            first--;
        }
        for (int i = first, line = top; i < rows.size(); line += rowHeight(rows.get(i)), i++)
            for (Part part : rows.get(i)) {
                if (part.picture() != null) EmoteImages.draw(g, part.picture(), x + 12 + part.x(), line);
                else g.text(font, part.text(), x + 12 + part.x(), line + (rowHeight(rows.get(i)) - 10) / 2, part.color());
            }
    }

    private int rowHeight(List<Part> row) {
        return row.stream().anyMatch(p -> p.picture() != null) ? EmoteImages.H + 1 : 10;
    }

    /** Bricht Zeilen um und zeigt die neuesten, die hineinpassen. */
    private void drawWrapped(GuiGraphicsExtractor g, List<String> texts, int top, int bottom) {
        List<String> rows = new ArrayList<>();
        for (String text : texts) {
            while (!text.isEmpty()) {
                String part = font.plainSubstrByWidth(text, W - 24);
                if (part.isEmpty()) break;
                int space = part.lastIndexOf(' ');
                if (part.length() < text.length() && space > 0) part = part.substring(0, space + 1);
                rows.add(part.strip());
                text = text.substring(part.length());
            }
        }
        int max = (bottom - top) / 10;
        for (int i = Math.max(0, rows.size() - max), line = top; i < rows.size(); i++, line += 10)
            g.text(font, rows.get(i), x + 12, line, 0xFFFFFFFF);
    }

    @Override
    public void removed() {
        Phone.remember(this);
        // Bild bleibt erhalten, wenn das Handy geschlossen wird
        if (page == Page.PAINT) try { paint.write(paintWork(), 1); }
        catch (java.io.IOException e) { System.err.println("[nicophone] " + e); }
        if (activePhone == this) activePhone = null;
        if (chat != null) TwitchSession.setChat(chat);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
