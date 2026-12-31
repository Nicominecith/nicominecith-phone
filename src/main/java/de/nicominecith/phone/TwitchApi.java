package de.nicominecith.phone;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Small read-only Helix client for Twitch discovery and channel profiles. */
final class TwitchApi {
    record Channel(String id, String login, String name, String title, String game,
                   String language, String thumbnail, int viewers, boolean live) {}

    private static final HttpClient HTTP = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(8)).build();
    private TwitchApi() {}

    static CompletableFuture<List<Channel>> search(String query, String token) {
        String encoded = URLEncoder.encode(query.trim(), StandardCharsets.UTF_8);
        return request("search/channels?query=" + encoded + "&first=20&live_only=false", token)
            .thenApply(root -> {
                List<Channel> result = new ArrayList<>();
                for (JsonElement element : root.getAsJsonArray("data")) {
                    JsonObject o = element.getAsJsonObject();
                    result.add(new Channel(str(o,"id"), str(o,"broadcaster_login"), str(o,"display_name"),
                        str(o,"title"), str(o,"game_name"), str(o,"broadcaster_language"),
                        str(o,"thumbnail_url"), 0, bool(o,"is_live")));
                }
                return List.copyOf(result);
            });
    }

    static CompletableFuture<Channel> profile(String login, String token) {
        String encoded = URLEncoder.encode(login.trim(), StandardCharsets.UTF_8);
        return request("users?login=" + encoded, token).thenCompose(root -> {
            JsonArray data = root.getAsJsonArray("data");
            if (data.isEmpty()) throw new IllegalStateException("Kanal nicht gefunden");
            JsonObject user = data.get(0).getAsJsonObject();
            String id = str(user,"id");
            return request("streams?user_id=" + URLEncoder.encode(id, StandardCharsets.UTF_8), token)
                .thenApply(streamRoot -> {
                    String title = "Offline", game = "", language = "";
                    int viewers = 0;
                    JsonArray streams = streamRoot.getAsJsonArray("data");
                    if (!streams.isEmpty()) {
                        JsonObject stream = streams.get(0).getAsJsonObject();
                        title = str(stream,"title"); game = str(stream,"game_name");
                        language = str(stream,"language"); viewers = number(stream,"viewer_count");
                    }
                    return new Channel(id, str(user,"login"), str(user,"display_name"), title, game,
                        language, str(user,"profile_image_url"), viewers, !streams.isEmpty());
                });
        });
    }

    private static CompletableFuture<String> self(String token) {
        return request("users", token).thenApply(root -> str(root.getAsJsonArray("data").get(0).getAsJsonObject(), "id"));
    }

    /** Live-Kanäle, denen der angemeldete Nutzer folgt. */
    static CompletableFuture<List<Channel>> liveStreams(String token) {
        return self(token).thenCompose(id -> request("streams/followed?first=100&user_id=" + id, token)).thenApply(root -> {
            List<Channel> result = new ArrayList<>();
            for (JsonElement element : root.getAsJsonArray("data")) {
                JsonObject stream = element.getAsJsonObject();
                result.add(new Channel(str(stream, "user_id"), str(stream, "user_login"),
                    str(stream, "user_name"), str(stream, "title"), str(stream, "game_name"),
                    str(stream, "language"), str(stream, "thumbnail_url"),
                    number(stream, "viewer_count"), true));
            }
            return List.copyOf(result);
        });
    }

    static CompletableFuture<List<Channel>> followers(String token) {
        return self(token).thenCompose(id -> request("channels/followers?first=100&broadcaster_id=" + id, token)).thenApply(root -> {
            List<Channel> result = new ArrayList<>();
            for (JsonElement element : root.getAsJsonArray("data")) {
                JsonObject o = element.getAsJsonObject();
                result.add(new Channel(str(o, "user_id"), str(o, "user_login"), str(o, "user_name"), "", "", "", "", 0, false));
            }
            return List.copyOf(result);
        });
    }

    static String explain(Throwable error) {
        String text = String.valueOf(error.getMessage());
        return text.contains("401") ? "Neue Rechte nötig:\nbitte neu anmelden" : "Laden fehlgeschlagen";
    }

    private static CompletableFuture<JsonObject> request(String path, String token) {
        HttpRequest request = HttpRequest.newBuilder(URI.create("https://api.twitch.tv/helix/" + path))
            .timeout(Duration.ofSeconds(12)).header("Client-ID", TwitchOAuth.CLIENT_ID)
            .header("Authorization", "Bearer " + token).GET().build();
        return HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofString()).thenApply(response -> {
            if (response.statusCode() != 200)
                throw new IllegalStateException("Twitch API: HTTP " + response.statusCode());
            return JsonParser.parseString(response.body()).getAsJsonObject();
        });
    }

    private static String str(JsonObject o, String key) {
        return o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsString() : "";
    }
    private static boolean bool(JsonObject o, String key) {
        return o.has(key) && !o.get(key).isJsonNull() && o.get(key).getAsBoolean();
    }
    private static int number(JsonObject o, String key) {
        return o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsInt() : 0;
    }
}
