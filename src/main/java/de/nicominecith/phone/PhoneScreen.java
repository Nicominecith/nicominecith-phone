package de.nicominecith.phone;

import java.net.URI;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import com.mojang.blaze3d.Blaze3D;

class PhoneScreen extends Screen {
    enum Page { LOCK, HOME, TWITCH, WALLPAPER, NOTES, INFO, MESSAGES, CALC }

    private static final int W = 160, H = 260;

    private final Store store = new Store(FabricLoader.getInstance().getConfigDir());
    private Page page;
    private TwitchChat chat;
    private EditBox input, target;
    private String result = "";
    private int x, y;
    private boolean authButtonLogin;

    PhoneScreen(Page page) {
        super(Component.literal("Nicominecith Phone"));
        this.page = page;
        if (page == Page.TWITCH) this.chat = TwitchOverlay.chat();
    }

    @Override
    protected void init() {
        x = (width - W) / 2;
        y = Math.max(0, (height - H) / 2);
        String draft = input == null ? null : input.getValue();
        input = null;
        switch (page) {
            case LOCK -> button("Entsperren", 30, 215, 100, () -> open(Page.HOME));
            case HOME -> {
                button("Twitch", 14, 50, 62, () -> open(Page.TWITCH));
                button("Notizen", 84, 50, 62, () -> open(Page.NOTES));
                button("Wallpaper", 14, 78, 62, () -> open(Page.WALLPAPER));
                button("Info", 84, 78, 62, () -> open(Page.INFO));
                button("Nachrichten", 14, 106, 62, () -> open(Page.MESSAGES));
                button("Rechner", 84, 106, 62, () -> open(Page.CALC));
            }
            case TWITCH -> {
                field(chat == null ? store.get("twitch.channel") : "", chat == null ? "Kanalname" : "Nachricht");
                if (chat == null) {
                    authButtonLogin = !TwitchOAuth.loggedIn(store);
                    button(authButtonLogin ? "Mit Twitch anmelden" : "Chat verbinden", 14, 212, 132, this::connect);
                }
                else {
                    button("Senden", 14, 212, 46, () -> { chat.send(input.getValue()); input.setValue(""); });
                    button("Stream ▶", 64, 212, 48, () -> Blaze3D.openUri(URI.create("https://www.twitch.tv/" + store.get("twitch.channel"))));
                    button("Edit", 114, 212, 32, () -> minecraft.gui.setScreen(new OverlayEditorScreen()));
                }
            }
            case WALLPAPER -> {
                for (int i = 0; i < 4; i++) {
                    String id = String.valueOf(i);
                    button("Farbe " + (i + 1), i % 2 == 0 ? 14 : 84, 40 + i / 2 * 22, 62, () -> pick(id));
                }
                List<Path> files = store.wallpapers();
                for (int i = 0; i < Math.min(5, files.size()); i++) {
                    String name = files.get(i).getFileName().toString();
                    button(font.plainSubstrByWidth(name, 120), 14, 92 + i * 22, 132, () -> pick(name));
                }
                button("Ordner öffnen", 14, 205, 132, () -> Blaze3D.openUri(store.walls.toUri()));
            }
            case NOTES -> {
                field(store.get("note"), "Notiz");
                button("Speichern", 30, 212, 100, () -> store.set("note", input.getValue()));
            }
            case INFO -> { }
            case MESSAGES -> {
                String name = target == null ? "" : target.getValue();
                target = new EditBox(font, x + 14, y + 50, 132, 18, Component.literal("Spielername"));
                target.setMaxLength(16);
                target.setHint(Component.literal("Spielername"));
                target.setValue(name);
                addRenderableWidget(target);
                field("", "Nachricht");
                input.setMaxLength(200);
                button("Senden", 30, 212, 100, this::message);
            }
            case CALC -> {
                field("", "z.B. 64*27+5");
                button("=", 30, 212, 100, this::calculate);
            }
        }
        if (input != null && draft != null) input.setValue(draft);
        if (page != Page.LOCK) button("●", 65, 236, 30, () -> open(Page.HOME));
    }

    private void button(String label, int bx, int by, int w, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> action.run())
            .bounds(x + bx, y + by, w, 18).build());
    }

    private void field(String value, String hint) {
        input = new EditBox(font, x + 14, y + 190, 132, 18, Component.literal(hint));
        input.setMaxLength(450);
        input.setHint(Component.literal(hint));
        input.setValue(value);
        addRenderableWidget(input);
        setInitialFocus(input);
    }

    private void open(Page next) {
        if (next == Page.HOME) { minecraft.gui.setScreen(new AppScreen(store)); return; }
        page = next;
        input = null;
        target = null;
        result = "";
        rebuildWidgets();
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
            TwitchOverlay.setChat(next);
            input = null;
            rebuildWidgets();
        }));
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

    private void calculate() {
        try { result = "= " + Calc.eval(input.getValue()); }
        catch (RuntimeException e) { result = "Ungültige Rechnung"; }
    }

    private void pick(String wallpaper) {
        store.set("wallpaper", wallpaper);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (input != null && input.isFocused() && event.isConfirmation()) {
            if (page == Page.MESSAGES) message();
            else if (page == Page.CALC) calculate();
            else if (page == Page.NOTES) store.set("note", input.getValue());
            else if (chat == null) connect();
            else { chat.send(input.getValue()); input.setValue(""); }
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        Ui ui = new Ui() {
            public void rect(int rx, int ry, int w, int h, int c) { g.fill(x + rx, y + ry, x + rx + w, y + ry + h, c); }
            public void text(String t, int cx, int ty, int c) { }
            public void button(String l, int bx, int by, int w, int h, int c, Runnable a) { }
        };
        Skin.frame(ui, store, x - 2, y, W + 4, H);
        Wallpaper.draw(ui, store, 4, 6);
        g.fill(x + 60, y + 6, x + 100, y + 13, 0xFF000000);

        LocalDateTime now = LocalDateTime.now();
        g.text(font, Skin.time(store), x + 10, y + 8, 0xFFFFFFFF);
        g.text(font, "▂▄▆", x + W - 28, y + 8, 0xFFFFFFFF);

        switch (page) {
            case LOCK -> {
                g.centeredText(font, now.format(DateTimeFormatter.ofPattern("HH:mm")), x + W / 2, y + 60, 0xFFFFFFFF);
                g.centeredText(font, now.format(DateTimeFormatter.ofPattern("EEEE, d. MMMM", Locale.GERMANY)), x + W / 2, y + 76, 0xFFDDDDDD);
            }
            case HOME -> g.centeredText(font, "Nicominecith Phone", x + W / 2, y + 28, 0xFFFFFFFF);
            case TWITCH -> drawChat(g);
            case WALLPAPER -> g.centeredText(font, "Wallpaper", x + W / 2, y + 24, 0xFFFFFFFF);
            case NOTES -> {
                g.centeredText(font, "Notizen", x + W / 2, y + 24, 0xFFFFFFFF);
                drawWrapped(g, List.of(store.get("note")), y + 42, y + 184);
            }
            case MESSAGES, CALC -> {
                g.centeredText(font, page == Page.CALC ? "Rechner" : "Nachrichten", x + W / 2, y + 24, 0xFFFFFFFF);
                g.centeredText(font, result, x + W / 2, y + 120, 0xFFFFFFFF);
            }
            case INFO -> {
                var p = minecraft.player;
                if (p != null) drawWrapped(g, List.of("X: " + p.getBlockX(), "Y: " + p.getBlockY(), "Z: " + p.getBlockZ(),
                    "Leben: " + (int) p.getHealth(), "FPS: " + minecraft.getFps()), y + 40, y + 200);
            }
        }
        super.extractRenderState(g);
    }

    private void drawChat(GuiGraphicsExtractor g) {
        g.fill(x + 8, y + 20, x + W - 8, y + 186, 0xCC18181B);
        g.fill(x + 8, y + 20, x + W - 8, y + 34, 0xFF9146FF);
        g.centeredText(font, chat == null ? "Twitch Login" : "#" + store.get("twitch.channel"), x + W / 2, y + 23, 0xFFFFFFFF);
        if (chat != null) drawWrapped(g, chat.lines(), y + 38, y + 184);
        else drawWrapped(g, List.of(TwitchOAuth.status().isBlank() ? "Mit Twitch anmelden, um Chat zu lesen und zu schreiben." : TwitchOAuth.status()), y + 42, y + 184);
    }

    /** Bricht Zeilen um und zeigt die neuesten, die hineinpassen. */
    private void drawWrapped(GuiGraphicsExtractor g, List<String> texts, int top, int bottom) {
        List<String> rows = new ArrayList<>();
        for (String text : texts) {
            while (!text.isEmpty()) {
                String part = font.plainSubstrByWidth(text, W - 24);
                if (part.isEmpty()) break;
                rows.add(part);
                text = text.substring(part.length());
            }
        }
        int max = (bottom - top) / 10;
        for (int i = Math.max(0, rows.size() - max), line = top; i < rows.size(); i++, line += 10)
            g.text(font, rows.get(i), x + 12, line, 0xFFFFFFFF);
    }

    @Override
    public void removed() {
        if (chat != null) TwitchOverlay.setChat(chat);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
