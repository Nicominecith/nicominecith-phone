package de.nicominecith.phone;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.time.Duration;

/** BTTV/7TV emote catalogue, loaded asynchronously for the current channel.
 * Uses the Helix user lookup flow also represented by the supplied Twitch-Java-API archive,
 * with the current Client-ID header that this older library does not send.
 */
final class TwitchEmotes {
    record Emote(String name, String provider, String imageUrl) {}

    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    private static volatile String channel = "";
    private static volatile String status = "Noch nicht geladen";
    private static volatile List<Emote> emotes = List.of();

    private TwitchEmotes() {}

    static List<Emote> list() { return emotes; }
    static String status() { return status; }

    static void load(String requestedChannel, String token) {
        String clean = requestedChannel.trim().toLowerCase(Locale.ROOT);
        if (clean.isBlank() || token.isBlank()) return;
        channel = clean;
        emotes = List.of();
        status = "Lade BTTV/7TV-Emotes ...";
        CompletableFuture.runAsync(() -> {
            try {
                String userId = "";
                try { userId = twitchUserId(clean, token); }
                catch (Exception ignored) { }
                Map<String, Emote> found = new LinkedHashMap<>();
                try { addBttv(found, "https://api.betterttv.net/3/cached/emotes/global", "BTTV"); }
                catch (Exception ignored) { }
                try { addSevenTv(found, "https://7tv.io/v3/emote-sets/global", "7TV", false); }
                catch (Exception ignored) { }
                if (!userId.isBlank()) {
                    try { addBttv(found, "https://api.betterttv.net/3/cached/users/twitch/" + userId, "BTTV"); }
                    catch (Exception ignored) { }
                    try { addSevenTv(found, "https://7tv.io/v3/users/twitch/" + userId, "7TV", true); }
                    catch (Exception ignored) { }
                }
                List<Emote> result = found.values().stream()
                    .sorted(Comparator.comparing(Emote::name, String.CASE_INSENSITIVE_ORDER)).toList();
                if (channel.equals(clean)) {
                    emotes = result;
                    status = result.isEmpty() ? "Keine Emotes gefunden" : result.size() + " Emotes geladen";
                }
            } catch (Exception e) {
                if (channel.equals(clean)) status = "Emotes nicht erreichbar";
            }
        });
    }

    private static String twitchUserId(String login, String token) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("https://api.twitch.tv/helix/users?login=" + login))
            .timeout(Duration.ofSeconds(12))
            .header("Client-ID", TwitchOAuth.CLIENT_ID)
            .header("Authorization", "Bearer " + token)
            .GET().build();
        JsonArray data = JsonParser.parseString(HTTP.send(request, HttpResponse.BodyHandlers.ofString()).body())
            .getAsJsonObject().getAsJsonArray("data");
        return data.isEmpty() ? "" : data.get(0).getAsJsonObject().get("id").getAsString();
    }

    private static void addBttv(Map<String, Emote> out, String url, String provider) throws Exception {
        JsonElement root = fetch(url);
        if (root.isJsonArray()) addBttvArray(out, root.getAsJsonArray(), provider);
        else if (root.isJsonObject()) {
            JsonObject object = root.getAsJsonObject();
            addBttvArray(out, object.getAsJsonArray("channelEmotes"), provider);
            addBttvArray(out, object.getAsJsonArray("sharedEmotes"), provider);
        }
    }

    private static void addBttvArray(Map<String, Emote> out, JsonArray array, String provider) {
        if (array == null) return;
        for (JsonElement item : array) {
            JsonObject emote = item.getAsJsonObject();
            String name = string(emote, "code"), id = string(emote, "id");
            if (!name.isBlank() && !id.isBlank()) out.putIfAbsent(name,
                new Emote(name, provider, "https://cdn.betterttv.net/emote/" + id + "/2x"));
        }
    }

    private static void addSevenTv(Map<String, Emote> out, String url, String provider, boolean channelSet) throws Exception {
        JsonObject root = fetch(url).getAsJsonObject();
        JsonObject set = channelSet ? root.getAsJsonObject("emote_set") : root;
        if (set == null || !set.has("emotes") || !set.get("emotes").isJsonArray()) return;
        for (JsonElement item : set.getAsJsonArray("emotes")) {
            JsonObject emote = item.getAsJsonObject();
            String name = string(emote, "name");
            JsonObject data = emote.has("data") ? emote.getAsJsonObject("data") : null;
            JsonObject host = data != null && data.has("host") ? data.getAsJsonObject("host") : null;
            if (name.isBlank() || host == null || !host.has("url")) continue;
            String base = string(host, "url");
            String file = "";
            JsonArray files = host.getAsJsonArray("files");
            if (files != null) for (JsonElement f : files) {
                JsonObject candidate = f.getAsJsonObject();
                String format = string(candidate, "format");
                if (format.equalsIgnoreCase("WEBP") || format.equalsIgnoreCase("PNG")) {
                    file = string(candidate, "name");
                    if (format.equalsIgnoreCase("WEBP")) break;
                }
            }
            if (!file.isBlank()) out.putIfAbsent(name, new Emote(name, provider, "https:" + base + "/" + file));
        }
    }

    private static JsonElement fetch(String url) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(12))
            .header("User-Agent", "NicominecithPhone/1.11.0")
            .GET().build();
        HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) throw new IllegalStateException("HTTP " + response.statusCode());
        return JsonParser.parseString(response.body());
    }

    private static String string(JsonObject object, String key) {
        return object.has(key) && !object.get(key).isJsonNull() ? object.get(key).getAsString() : "";
    }
}
