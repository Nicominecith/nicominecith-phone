package de.nicominecith.phone;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.zip.ZipFile;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.loader.api.FabricLoader;

/** Checks the latest GitHub release and stages the matching Minecraft jar for next launch. */
final class AutoUpdater {
    private static final String RELEASE_API = "https://api.github.com/repos/Nicominecith/nicominecith-phone/releases/latest";
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(12)).build();
    private AutoUpdater() {}

    static void check(Store store) {
        Thread thread = new Thread(() -> {
            try {
                var container = FabricLoader.getInstance().getModContainer("nicophone").orElse(null);
                if (container == null) return;
                String current = container.getMetadata().getVersion().getFriendlyString();
                String mcVersion = current.contains("+") ? current.substring(current.indexOf('+') + 1) : "";
                if (mcVersion.isBlank()) return;
                HttpRequest request = HttpRequest.newBuilder(URI.create(RELEASE_API))
                    .timeout(Duration.ofSeconds(20)).header("Accept", "application/vnd.github+json")
                    .header("User-Agent", "Nicominecith-Phone-Updater").GET().build();
                HttpResponse<String> response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() != 200) { store.set("update.status", "Updateprüfung nicht erreichbar (HTTP " + response.statusCode() + ")."); return; }
                String tag = jsonValue(response.body(), "tag_name");
                var value = container.getMetadata().getCustomValue("nicophone:build");
                int installedBuild = value == null ? 0 : buildNumber("build." + value.getAsString());
                int order = compareVersions(tag, current);
                if (order < 0 || order == 0 && (installedBuild == 0 || buildNumber(tag) <= installedBuild)) { store.set("update.status", "Telefon ist aktuell."); return; }
                String download = matchingAsset(response.body(), mcVersion);
                if (download.isBlank()) { store.set("update.status", "Für Minecraft " + mcVersion + " wurde keine passende Update-JAR gefunden."); return; }
                Path target = installedJar(container.getOrigin().getPaths());
                if (target == null) { store.set("update.status", "Update gefunden, aber die JAR konnte nicht bestimmt werden."); return; }
                Path updates = FabricLoader.getInstance().getConfigDir().resolve("nicophone").resolve("updates");
                Files.createDirectories(updates);
                Path staged = updates.resolve("nicominecith-phone-latest.jar.part");
                HttpRequest jarRequest = HttpRequest.newBuilder(URI.create(download)).timeout(Duration.ofMinutes(3))
                    .header("User-Agent", "Nicominecith-Phone-Updater").GET().build();
                HttpResponse<Path> jarResponse = HTTP.send(jarRequest, HttpResponse.BodyHandlers.ofFile(staged));
                if (jarResponse.statusCode() != 200 || Files.size(staged) < 10_000) {
                    Files.deleteIfExists(staged);
                    store.set("update.status", "Update-Download fehlgeschlagen.");
                    return;
                }
                try (ZipFile jar = new ZipFile(staged.toFile())) {
                    if (jar.getEntry("fabric.mod.json") == null) throw new IOException("Download ist keine Fabric-Mod-JAR");
                }
                Path ready = updates.resolve("nicominecith-phone-latest.jar");
                Files.move(staged, ready, StandardCopyOption.REPLACE_EXISTING);
                scheduleInstall(target, ready, updates);
                store.set("update.status", "Update " + tag + " geladen. Es wird nach dem Beenden von Minecraft installiert.");
            } catch (Exception e) {
                store.set("update.status", "Automatische Updateprüfung fehlgeschlagen: " + shortError(e));
            }
        }, "nicophone-auto-update");
        thread.setDaemon(true);
        thread.start();
    }

    private static Path installedJar(java.util.List<Path> paths) {
        for (Path path : paths) {
            if (Files.isRegularFile(path) && path.getFileName().toString().toLowerCase().endsWith(".jar")) return path.toAbsolutePath();
        }
        return null;
    }

    private static void scheduleInstall(Path target, Path staged, Path dir) throws IOException {
        long pid = ProcessHandle.current().pid();
        String os = System.getProperty("os.name", "").toLowerCase();
        if (os.contains("win")) {
            Path script = dir.resolve("install-update.ps1");
            Files.writeString(script, """
                param([string]$Target, [string]$Staged, [long]$GamePid)
                while (Get-Process -Id $GamePid -ErrorAction SilentlyContinue) { Start-Sleep -Seconds 2 }
                try {
                  $Backup = $Target + '.bak'
                  if (Test-Path $Target) { Move-Item -Force $Target $Backup }
                  Move-Item -Force $Staged $Target
                  Remove-Item -Force $Backup -ErrorAction SilentlyContinue
                } catch { }
                """);
            new ProcessBuilder("powershell.exe", "-NoProfile", "-ExecutionPolicy", "Bypass", "-WindowStyle", "Hidden",
                "-File", script.toString(), target.toString(), staged.toString(), String.valueOf(pid))
                .redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
        } else {
            Path script = dir.resolve("install-update.sh");
            Files.writeString(script, """
                #!/bin/sh
                target=$1
                staged=$2
                pid=$3
                while kill -0 "$pid" 2>/dev/null; do sleep 2; done
                backup="$target.bak"
                [ ! -f "$target" ] || mv -f "$target" "$backup"
                if mv -f "$staged" "$target"; then rm -f "$backup"; else [ ! -f "$backup" ] || mv -f "$backup" "$target"; fi
                """);
            new ProcessBuilder("sh", script.toString(), target.toString(), staged.toString(), String.valueOf(pid))
                .redirectInput(ProcessBuilder.Redirect.from(Path.of("/dev/null").toFile()))
                .redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
        }
    }

    private static String matchingAsset(String json, String mc) {
        Matcher assets = Pattern.compile("\\\"name\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"\\s*,\\s*\\\"label\\\".*?\\\"browser_download_url\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"", Pattern.DOTALL).matcher(json);
        while (assets.find()) {
            String name = assets.group(1);
            String url = assets.group(2).replace("\\/", "/").replace("\\u002B", "+");
            if (name.toLowerCase().endsWith(".jar") && !name.toLowerCase().contains("sources")
                && (name.endsWith("+" + mc + ".jar") || name.endsWith("-" + mc + ".jar"))) return url;
        }
        return "";
    }

    private static String jsonValue(String json, String key) {
        Matcher m = Pattern.compile("\\\"" + Pattern.quote(key) + "\\\"\\s*:\\s*\\\"((?:\\\\.|[^\\\"])*)\\\"").matcher(json);
        return m.find() ? m.group(1).replace("\\/", "/").replace("\\u002B", "+") : "";
    }

    private static int compareVersions(String releaseTag, String installed) {
        int[] a = versionNumbers(releaseTag), b = versionNumbers(installed);
        for (int i = 0; i < 3; i++) if (a[i] != b[i]) return Integer.compare(a[i], b[i]);
        return 0;
    }

    private static int buildNumber(String value) {
        Matcher m = Pattern.compile("build\\.(\\d+)").matcher(value);
        return m.find() ? Integer.parseInt(m.group(1)) : 0;
    }

    private static int[] versionNumbers(String value) {
        Matcher m = Pattern.compile("(\\d+)\\.(\\d+)\\.(\\d+)").matcher(value);
        if (!m.find()) return new int[] {0, 0, 0};
        return new int[] {Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3))};
    }

    private static String shortError(Exception e) {
        String message = e.getMessage();
        if (message == null || message.isBlank()) return e.getClass().getSimpleName();
        return message.length() > 90 ? message.substring(0, 90) : message;
    }
}
