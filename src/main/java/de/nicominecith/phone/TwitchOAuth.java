package de.nicominecith.phone;

import com.mojang.blaze3d.Blaze3D;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.function.BiConsumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;

/** Twitch public-client Device Code login. No client secret is used or stored. */
final class TwitchOAuth {
    static final String CLIENT_ID = "cea4t2ndkbq8jbs92r5tmkxpj8tx4p";
    private static final String TOKEN_URL = "https://id.twitch.tv/oauth2/token";
    private static final String DEVICE_URL = "https://id.twitch.tv/oauth2/device";
    private static final HttpClient HTTP = HttpClient.newBuilder().build();
    private static volatile String status = "";
    private static volatile boolean working;
    /** Zählt bei jedem Abmelden hoch, damit laufende Anmeldungen nichts mehr speichern. */
    private static volatile int session;

    private TwitchOAuth() {}

    static String status() { return status; }
    static boolean working() { return working; }
    static boolean loggedIn(Store store) { return !store.get("twitch.user").isBlank() && !store.get("twitch.token").isBlank(); }

    static void logout(Store store) {
        session++;
        String token = store.get("twitch.token");
        for (String key : new String[]{"token", "refresh", "user", "expiresAt"}) store.set("twitch." + key, "");
        TwitchSession.setChat(null);
        status = "Von Twitch abgemeldet.";
        if (!token.isBlank()) HTTP.sendAsync(HttpRequest.newBuilder(URI.create("https://id.twitch.tv/oauth2/revoke"))
            .header("Content-Type", "application/x-www-form-urlencoded")
            .POST(HttpRequest.BodyPublishers.ofString(form("client_id", CLIENT_ID, "token", token))).build(),
            HttpResponse.BodyHandlers.discarding());
    }

    static void login(Store store) {
        if (working) return;
        working = true;
        int mine = session;
        status = "Twitch-Anmeldung wird vorbereitet ...";
        Thread thread = new Thread(() -> {
            try {
                String scopes = "chat:read chat:edit user:read:follows moderator:read:followers";
                String device = post(DEVICE_URL, form("client_id", CLIENT_ID, "scopes", scopes));
                String code = value(device, "device_code");
                String userCode = value(device, "user_code");
                String verification = value(device, "verification_uri");
                int interval = Math.max(2, number(device, "interval", 5));
                long deadline = System.currentTimeMillis() + Math.max(30, number(device, "expires_in", 600)) * 1000L;
                if (code.isBlank() || userCode.isBlank() || verification.isBlank()) throw new IllegalStateException("Twitch hat keinen Anmeldecode geliefert.");
                status = "Browser öffnen und Code eingeben: " + userCode;
                Minecraft.getInstance().execute(() -> Blaze3D.openUri(URI.create(verification)));
                while (System.currentTimeMillis() < deadline) {
                    Thread.sleep(interval * 1000L);
                    if (mine != session) return;
                    String body = post(TOKEN_URL, form("client_id", CLIENT_ID, "device_code", code,
                        "scopes", scopes, "grant_type", "urn:ietf:params:oauth:grant-type:device_code"));
                    String token = value(body, "access_token");
                    if (!token.isBlank()) {
                        String refresh = value(body, "refresh_token");
                        int expires = number(body, "expires_in", 14400);
                        String login = validate(token);
                        if (mine != session) return;
                        store.set("twitch.token", token);
                        store.set("twitch.refresh", refresh);
                        store.set("twitch.expiresAt", String.valueOf(Instant.now().getEpochSecond() + expires));
                        store.set("twitch.user", login);
                        status = "Angemeldet als " + login + ". Jetzt Kanal eingeben und erneut tippen.";
                        return;
                    }
                    if (body.contains("authorization_pending")) {
                        status = "Code " + userCode + " im Browser bestätigen ...";
                        continue;
                    }
                    if (body.contains("slow_down")) { interval += 5; continue; }
                    if (body.contains("access_denied")) throw new IllegalStateException("Twitch-Anmeldung abgelehnt.");
                    if (body.contains("expired_token")) throw new IllegalStateException("Anmeldecode abgelaufen. Bitte erneut anmelden.");
                    throw new IllegalStateException("Twitch-Login fehlgeschlagen: " + safeMessage(body));
                }
                throw new IllegalStateException("Anmeldecode abgelaufen. Bitte erneut anmelden.");
            } catch (Exception e) {
                status = e.getMessage() == null ? "Twitch-Anmeldung fehlgeschlagen." : e.getMessage();
            } finally { working = false; }
        }, "nicophone-twitch-login");
        thread.setDaemon(true);
        thread.start();
    }

    static void withValidToken(Store store, BiConsumer<String, String> ready) {
        String token = store.get("twitch.token"), user = store.get("twitch.user");
        if (token.isBlank() || user.isBlank()) { ready.accept("", ""); return; }
        long expires = parseLong(store.get("twitch.expiresAt"), 0);
        if (expires == 0 || expires > Instant.now().getEpochSecond() + 120) { ready.accept(user, token); return; }
        if (working) return;
        String refresh = store.get("twitch.refresh");
        if (refresh.isBlank()) { ready.accept("", ""); return; }
        working = true;
        int mine = session;
        status = "Twitch-Zugang wird erneuert ...";
        Thread thread = new Thread(() -> {
            try {
                String body = post(TOKEN_URL, form("client_id", CLIENT_ID, "grant_type", "refresh_token", "refresh_token", refresh));
                String next = value(body, "access_token");
                if (next.isBlank()) throw new IllegalStateException("Twitch-Zugang abgelaufen. Bitte erneut anmelden.");
                String nextRefresh = value(body, "refresh_token");
                int duration = number(body, "expires_in", 14400);
                if (mine != session) return;
                store.set("twitch.token", next);
                if (!nextRefresh.isBlank()) store.set("twitch.refresh", nextRefresh);
                store.set("twitch.expiresAt", String.valueOf(Instant.now().getEpochSecond() + duration));
                status = "Twitch-Zugang erneuert.";
                ready.accept(user, next);
            } catch (Exception e) {
                status = e.getMessage() == null ? "Twitch-Zugang abgelaufen. Bitte erneut anmelden." : e.getMessage();
                ready.accept("", "");
            } finally { working = false; }
        }, "nicophone-twitch-refresh");
        thread.setDaemon(true);
        thread.start();
    }

    private static String validate(String token) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("https://id.twitch.tv/oauth2/validate"))
            .header("Authorization", "OAuth " + token).GET().build();
        String body = HTTP.send(request, HttpResponse.BodyHandlers.ofString()).body();
        String login = value(body, "login");
        if (login.isBlank()) throw new IllegalStateException("Twitch konnte den Login nicht bestätigen.");
        return login;
    }

    private static String post(String url, String data) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
            .header("Content-Type", "application/x-www-form-urlencoded")
            .POST(HttpRequest.BodyPublishers.ofString(data)).build();
        HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() >= 500) throw new IllegalStateException("Twitch ist gerade nicht erreichbar.");
        return response.body();
    }

    private static String form(String... pairs) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < pairs.length; i += 2) {
            if (out.length() > 0) out.append('&');
            out.append(URLEncoder.encode(pairs[i], StandardCharsets.UTF_8)).append('=')
                .append(URLEncoder.encode(pairs[i + 1], StandardCharsets.UTF_8));
        }
        return out.toString();
    }

    private static String value(String json, String key) {
        Matcher m = Pattern.compile("\\\"" + Pattern.quote(key) + "\\\"\\s*:\\s*\\\"([^\\\"]*)\\\"").matcher(json);
        return m.find() ? m.group(1) : "";
    }
    private static int number(String json, String key, int fallback) {
        Matcher m = Pattern.compile("\\\"" + Pattern.quote(key) + "\\\"\\s*:\\s*(\\d+)").matcher(json);
        try { return m.find() ? Integer.parseInt(m.group(1)) : fallback; } catch (NumberFormatException e) { return fallback; }
    }
    private static long parseLong(String value, long fallback) { try { return Long.parseLong(value); } catch (NumberFormatException e) { return fallback; } }
    private static String safeMessage(String body) {
        String message = value(body, "message");
        return message.isBlank() ? "HTTP-Antwort konnte nicht verarbeitet werden." : message;
    }
}
