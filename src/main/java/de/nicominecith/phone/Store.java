package de.nicominecith.phone;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

/** Einstellungen und Dateien unter config/nicophone. */
final class Store {
    final Path dir, walls;
    private final Path file;
    private final Properties props = new Properties();

    Store(Path configDir) {
        dir = configDir.resolve("nicophone");
        walls = dir.resolve("wallpapers");
        file = dir.resolve("phone.properties");
        try {
            Files.createDirectories(walls);
            if (Files.exists(file)) try (var in = Files.newBufferedReader(file)) { props.load(in); }
        } catch (IOException e) { System.err.println("[nicophone] " + e); }
    }

    String get(String key) { return props.getProperty(key, ""); }

    void set(String key, String value) {
        props.setProperty(key, value);
        try (var out = Files.newBufferedWriter(file)) { props.store(out, "twitch.user und twitch.token nie weitergeben!"); }
        catch (IOException e) { System.err.println("[nicophone] " + e); }
    }

    List<Path> wallpapers() {
        try (var files = Files.list(walls)) {
            return files.filter(p -> p.toString().toLowerCase(Locale.ROOT).matches(".*\\.(png|jpe?g)")).sorted().toList();
        } catch (IOException e) { return List.of(); }
    }
}
