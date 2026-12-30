package de.nicominecith.phone;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.*;
import java.util.concurrent.CompletionStage;

/** Twitch-Chat über IRC. Ohne Token nur lesen, mit Token auch schreiben. */
final class TwitchChat implements WebSocket.Listener {
    private final List<String> lines = new ArrayList<>();
    private final StringBuilder buffer = new StringBuilder();
    private volatile WebSocket socket;
    private volatile boolean closed;
    private String channel = "", user = "";

    synchronized List<String> lines() { return List.copyOf(lines); }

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
        HttpClient.newHttpClient().newWebSocketBuilder()
            .buildAsync(URI.create("wss://irc-ws.chat.twitch.tv:443"), this)
            .whenComplete((ws, error) -> {
                if (error != null) { add("Verbindung fehlgeschlagen"); return; }
                if (closed) { ws.abort(); return; }
                String pass = auth ? "PASS oauth:" + token.trim().replace("oauth:", "") + "\r\n" : "";
                ws.sendText(pass + "NICK " + nick + "\r\nJOIN #" + channel + "\r\n", true)
                  .thenAccept(s -> socket = s);
            });
        return true;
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
        int msg = raw.indexOf(" PRIVMSG #"), bang = raw.indexOf('!');
        if (msg > 0 && bang > 1) {
            int text = raw.indexOf(" :", msg);
            if (text > 0) add(raw.substring(1, bang) + ": " + raw.substring(text + 2));
        } else if (raw.contains(" 366 ")) add("Verbunden!");
        else if (raw.contains(" NOTICE ")) add(raw.substring(raw.lastIndexOf(" :") + 2));
    }

    @Override
    public CompletionStage<?> onClose(WebSocket ws, int code, String reason) { add("Chat getrennt"); return null; }

    @Override
    public void onError(WebSocket ws, Throwable error) { add("Chat-Fehler, bitte neu verbinden"); }
}
