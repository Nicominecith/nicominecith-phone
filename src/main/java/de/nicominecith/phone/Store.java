package de.nicominecith.phone;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** Einstellungen und Dateien unter config/nicophone. */
final class Store {
    private static final Map<Path, Properties> SHARED = new ConcurrentHashMap<>();
    final Path dir, walls;
    private final Path file;
    private final Properties props;

    Store(Path configDir) {
        dir = configDir.resolve("nicophone");
        walls = dir.resolve("wallpapers");
        file = dir.resolve("phone.properties");
        props = SHARED.computeIfAbsent(file.toAbsolutePath().normalize(), path -> {
            Properties loaded = new Properties();
            if (Files.exists(path)) try (var in = Files.newBufferedReader(path)) { loaded.load(in); }
            catch (IOException e) { System.err.println("[nicophone] " + e); }
            return loaded;
        });
        try {
            Files.createDirectories(walls);
        } catch (IOException e) { System.err.println("[nicophone] " + e); }
    }

    String get(String key) { return props.getProperty(key, ""); }

    void set(String key, String value) {
        if (value.equals(props.getProperty(key))) return;
        synchronized (props) {
            props.setProperty(key, value);
            try (var out = Files.newBufferedWriter(file)) { props.store(out, "Twitch-Tokens lokal; niemals weitergeben."); }
            catch (IOException e) { System.err.println("[nicophone] " + e); }
        }
    }

    List<Path> wallpapers() {
        try (var files = Files.list(walls)) {
            return files.filter(p -> p.toString().toLowerCase(Locale.ROOT).matches(".*\\.(png|jpe?g)")).sorted().toList();
        } catch (IOException e) { return List.of(); }
    }
}
