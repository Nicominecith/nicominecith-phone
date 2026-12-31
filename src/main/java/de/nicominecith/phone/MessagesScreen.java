package de.nicominecith.phone;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/** Nachrichten wie ein Messenger: Chatliste, dann Sprechblasen. */
final class MessagesScreen extends PanelScreen {
    private String open = "";
    private EditBox input;

    MessagesScreen(Store store, Screen parent) { super(store, parent, "Nachrichten"); }

    @Override
    protected void init() {
        layout();
        String draft = input == null ? "" : input.getValue();
        input = new EditBox(font, x + 6, y + h - 24, open.isEmpty() ? W - 12 : W - 46, 18, Component.literal("Text"));
        input.setMaxLength(open.isEmpty() ? 16 : 200);
        input.setHint(Component.literal(open.isEmpty() ? "Spieler suchen" : "Nachricht"));
        input.setValue(draft);
        addRenderableWidget(input);
    }

    private void show(String name) {
        open = name;
        scroll = 0;
        input = null;
        Chats.read(name);
        rebuildWidgets();
    }

    private List<String> online() {
        if (minecraft.player == null) return List.of();
        String own = minecraft.player.getGameProfile().name();
        return minecraft.player.connection.getOnlinePlayers().stream().map(i -> i.getProfile().name())
            .filter(n -> n.matches("[A-Za-z0-9_]{3,16}") && !n.equals(own))
            .sorted(String.CASE_INSENSITIVE_ORDER).toList();
    }

    private void send() {
        String text = input.getValue().trim();
        if (text.isEmpty() || minecraft.player == null) { Sounds.error(store); return; }
        minecraft.player.connection.sendCommand("msg " + open + " " + text);
        Chats.add(store, open, true, text);
        Sounds.send(store);
        input.setValue("");
        scroll = 0;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        frame(g, open.isEmpty() ? "Nachrichten" : open, 0xFF1E8E5A);
        pill(g, "<", x + 4, y + 13, 16, 0x60000000, () -> {
            if (open.isEmpty()) minecraft.gui.setScreen(parent); else show("");
        });
        int top = y + 34, bottom = y + h - 28;
        if (open.isEmpty()) list(g, top, bottom);
        else {
            Chats.read(open);
            pill(g, "X", x + W - 20, y + 13, 16, 0xFFB03B3B, () -> {
                Chats.delete(store, open);
                Sounds.delete(store);
                show("");
            });
            bubbles(g, top, bottom);
            pill(g, ">", x + W - 36, y + h - 23, 30, 0xFF1E8E5A, this::send);
        }
        super.extractRenderState(g);
    }

    private void list(GuiGraphicsExtractor g, int top, int bottom) {
        String filter = input.getValue().trim().toLowerCase(java.util.Locale.ROOT);
        List<String> names = new ArrayList<>(Chats.partners(store));
        for (String n : online()) if (!names.contains(n)) names.add(n);
        names.removeIf(n -> !n.toLowerCase(java.util.Locale.ROOT).contains(filter));
        maxScroll = Math.max(0, names.size() * ROW - (bottom - top));
        scroll = Math.min(scroll, maxScroll);
        List<String> online = online();
        if (names.isEmpty()) g.centeredText(font, "Niemand online", x + W / 2, top + 20, 0xFF9AA0AE);
        g.enableScissor(x, top, x + W, bottom);
        for (int i = 0; i < names.size(); i++) {
            String name = names.get(i);
            int ry = top + i * ROW - scroll;
            if (ry + ROW <= top || ry >= bottom) continue;
            card(g, x + 4, ry, W - 8, ROW - 3, 0xFF1F2230);
            avatar(g, name, x + 8, ry + 2);
            if (online.contains(name)) card(g, x + 22, ry + 15, 6, 6, 0xFF3DDC84);
            g.text(font, name, x + 31, ry + 3, 0xFFFFFFFF);
            var lines = Chats.lines(store, name);
            String preview = lines.isEmpty() ? "Neuer Chat" : lines.get(lines.size() - 1).text();
            g.text(font, font.plainSubstrByWidth(preview, W - 56), x + 31, ry + 13, 0xFF9AA0AE);
            if (Chats.unread(name)) card(g, x + W - 16, ry + 8, 7, 7, 0xFF3DDC84);
            int from = Math.max(ry, top), to = Math.min(ry + ROW - 3, bottom);
            hit(x + 4, from, W - 8, to - from, () -> show(name));
        }
        g.disableScissor();
    }

    private List<String> wrap(String text, int max) {
        List<String> rows = new ArrayList<>();
        while (!text.isEmpty()) {
            String part = font.plainSubstrByWidth(text, max);
            if (part.isEmpty()) break;
            int space = part.lastIndexOf(' ');
            if (part.length() < text.length() && space > 0) part = part.substring(0, space + 1);
            rows.add(part.strip());
            text = text.substring(part.length());
        }
        return rows;
    }

    private void bubbles(GuiGraphicsExtractor g, int top, int bottom) {
        var lines = Chats.lines(store, open);
        if (lines.isEmpty()) g.centeredText(font, "Schreib die erste Nachricht", x + W / 2, top + 20, 0xFF9AA0AE);
        List<List<String>> wrapped = lines.stream().map(l -> wrap(l.text(), W - 50)).toList();
        int total = wrapped.stream().mapToInt(r -> r.size() * 10 + 10).sum();
        maxScroll = Math.max(0, total - (bottom - top));
        scroll = Math.min(scroll, maxScroll);
        int by = bottom + scroll;
        g.enableScissor(x, top, x + W, bottom);
        for (int i = lines.size() - 1; i >= 0; i--) {
            List<String> rows = wrapped.get(i);
            int bw = rows.stream().mapToInt(font::width).max().orElse(0) + 12;
            int bh = rows.size() * 10 + 6;
            by -= bh + 4;
            int bx = lines.get(i).mine() ? x + W - 6 - bw : x + 6;
            card(g, bx, by, bw, bh, lines.get(i).mine() ? 0xFF1E8E5A : 0xFF2A2E3F);
            for (int r = 0; r < rows.size(); r++) g.text(font, rows.get(r), bx + 6, by + 4 + r * 10, 0xFFFFFFFF);
        }
        g.disableScissor();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!open.isEmpty() && input != null && input.isFocused() && event.isConfirmation()) { send(); return true; }
        return super.keyPressed(event);
    }
}
