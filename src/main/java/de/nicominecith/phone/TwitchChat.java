package de.nicominecith.phone;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.*;
import java.util.concurrent.CompletionStage;

/** Twitch-Chat über IRC. Ohne Token nur lesen, mit Token auch schreiben. */
final class TwitchChat implements WebSocket.Listener {
    private final List<String> lines = new ArrayList<>();
    private final Map<String, Integer> userColors = new HashMap<>();
    private final StringBuilder buffer = new StringBuilder();
    private volatile WebSocket socket;
    private volatile boolean closed;
    private String channel = "", user = "";
    private volatile boolean joined;
    private volatile int attempt;

    String channel() { return channel; }
    private volatile boolean failed;
    private int retries;
    boolean failed() { return failed || closed; }

    /** Ohne Antwort bis zu dreimal neu versuchen, anonym. */
    private void watch() {
        int mine = attempt;
        java.util.concurrent.CompletableFuture.delayedExecutor(10, java.util.concurrent.TimeUnit.SECONDS).execute(() -> {
            if (closed || joined || mine != attempt) return;
            if (++retries > 3) { failed = true; add("Keine Verbindung. Kanalname und Internet prüfen."); return; }
            add("Keine Antwort, Versuch " + retries + " ...");
            if (socket != null) socket.abort();
            socket = null;
            user = "";
            buffer.setLength(0);
            open(false, "justinfan" + (10000 + new Random().nextInt(80000)), "");
        });
    }
    synchronized List<String> lines() { return List.copyOf(lines); }
    synchronized int colorForLine(String line) {
        int colon = line.indexOf(':');
        if (colon > 0) return userColors.getOrDefault(line.substring(0, colon).toLowerCase(Locale.ROOT), 0xFFF0F0F0);
        return 0xFFBBBBBB;
    }

    private synchronized void add(String line) {
        lines.add(line);
        if (lines.size() > 100) lines.remove(0);
    }

    boolean connect(String name, String login, String token) {
        String clean = name.trim().toLowerCase(Locale.ROOT).replace("#", "");
        if (!clean.matches("[a-z0-9_]{1,25}")) { add("Ungültiger Kanalname"); return false; }
        channel = clean;
        boolean auth = !login.isBlank() && !token.isBlank();
        user = auth ? login.trim().toLowerCase(Locale.ROOT) : "";
        String nick = auth ? user : "justinfan" + (10000 + new Random().nextInt(80000));
        add("Verbinde mit #" + channel + " ...");
        open(auth, nick, token);
        return true;
    }

    private void open(boolean auth, String nick, String token) {
        attempt++;
        watch();
        HttpClient.newHttpClient().newWebSocketBuilder()
            .buildAsync(URI.create("wss://irc-ws.chat.twitch.tv:443"), this)
            .whenComplete((ws, error) -> {
                if (error != null) { add("Fehler: " + error); System.err.println("[nicophone] Twitch-Chat: " + error); return; }
                if (closed) { ws.abort(); return; }
                String pass = auth ? "PASS oauth:" + token.trim().replace("oauth:", "") + "\r\n" : "";
                ws.sendText("CAP REQ :twitch.tv/tags twitch.tv/commands twitch.tv/membership\r\n" + pass
                    + "NICK " + nick + "\r\nJOIN #" + channel + "\r\n", true)
                  .whenComplete((s, failed) -> {
                      if (failed != null) add("Senden an Twitch fehlgeschlagen");
                      else socket = s;
                  });
            });
    }

    void send(String message) {
        String text = message.replace('\r', ' ').replace('\n', ' ').trim();
        if (text.isEmpty()) return;
        if (user.isEmpty()) { add("Zum Schreiben Login in phone.properties eintragen"); return; }
        if (socket == null) { add("Noch nicht verbunden"); return; }
        socket.sendText("PRIVMSG #" + channel + " :" + text + "\r\n", true);
        add(user + ": " + text);
    }

    void close() {
        closed = true;
        if (socket != null) socket.abort();
    }

    @Override
    public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
        buffer.append(data);
        int end;
        while ((end = buffer.indexOf("\r\n")) >= 0) {
            String raw = buffer.substring(0, end);
            buffer.delete(0, end + 2);
            if (raw.startsWith("PING")) ws.sendText("PONG" + raw.substring(4) + "\r\n", true);
            else handle(raw);
        }
        ws.request(1);
        return null;
    }

    private void handle(String raw) {
        String display = "";
        int color = 0xFFF0F0F0;
        String message = raw;
        if (raw.startsWith("@")) {
            int space = raw.indexOf(' ');
            if (space > 0) {
                String tags = raw.substring(1, space);
                message = raw.substring(space + 1);
                for (String tag : tags.split(";")) {
                    int eq = tag.indexOf('=');
                    if (eq < 0) continue;
                    String key = tag.substring(0, eq), value = tag.substring(eq + 1);
                    if (key.equals("display-name")) display = value;
                    if (key.equals("color") && value.matches("#[0-9A-Fa-f]{6}"))
                        color = 0xFF000000 | Integer.parseInt(value.substring(1), 16);
                }
            }
        }
        if (message.contains("Login authentication failed") && !user.isEmpty()) {
            user = "";
            add("Login abgelaufen: neu anmelden. Lese nur mit.");
            if (socket != null) socket.abort();
            socket = null;
            open(false, "justinfan" + (10000 + new Random().nextInt(80000)), "");
            return;
        }
        int msg = message.indexOf(" PRIVMSG #"), bang = message.indexOf('!');
        if (msg > 0 && bang > 1) {
            int text = message.indexOf(" :", msg);
            if (text > 0) {
                String login = message.substring(1, bang).toLowerCase(Locale.ROOT);
                String name = display.isBlank() ? message.substring(1, bang) : display;
                synchronized (this) { userColors.put(login, color); userColors.put(name.toLowerCase(Locale.ROOT), color); }
                add(name + ": " + message.substring(text + 2));
            }
        } else if (message.contains(" 366 ") || message.contains(" ROOMSTATE #")) {
            if (!joined) add("Verbunden!");
            joined = true;
        }
        else if (message.contains(" NOTICE ")) add(message.substring(message.lastIndexOf(" :") + 2));
    }

    @Override
    public CompletionStage<?> onClose(WebSocket ws, int code, String reason) { reconnect(); return null; }

    @Override
    public void onError(WebSocket ws, Throwable error) { reconnect(); }

    private void reconnect() {
        if (closed) return;
        socket = null;
        joined = false;
        buffer.setLength(0);
        user = "";
        add("Chat getrennt, verbinde neu (nur lesen) ...");
        java.util.concurrent.CompletableFuture.delayedExecutor(5, java.util.concurrent.TimeUnit.SECONDS).execute(() -> {
            if (!closed) open(false, "justinfan" + (10000 + new Random().nextInt(80000)), "");
        });
    }
}
