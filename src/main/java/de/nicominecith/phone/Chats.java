package de.nicominecith.phone;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Flüsternachrichten je Spieler, gespeichert in phone.properties. */
final class Chats {
    record Line(boolean mine, String text) {}
    private static final String NAME = "([A-Za-z0-9_]{3,16})";
    private static final List<Pattern> INCOMING = List.of(
        Pattern.compile("^(?:\\[[^\\]]*\\] ?)?" + NAME + " (?:whispers to you|flüstert dir(?: zu)?): (.+)$"),
        Pattern.compile("^\\[(?:[^\\]]* )?" + NAME + " (?:->|→) (?:me|mich|dir|du)\\] ?(.+)$", Pattern.CASE_INSENSITIVE),
        Pattern.compile("^(?:From|Von) (?:\\[[^\\]]*\\] )?" + NAME + ": (.+)$"));
    private static final Set<String> unread = new HashSet<>();

    private Chats() {}

    static void receive(Store store, String raw) {
        String text = raw.replaceAll("§.", "").trim();
        for (Pattern p : INCOMING) {
            Matcher m = p.matcher(text);
            if (!m.matches()) continue;
            add(store, m.group(1), false, m.group(2));
            unread.add(m.group(1));
            PhoneNotifications.add(m.group(1), m.group(2));
            Sounds.message(store);
            return;
        }
    }

    static List<String> partners(Store store) {
        return new ArrayList<>(Arrays.stream(store.get("msg.partners").split(",")).filter(s -> !s.isBlank()).toList());
    }

    static List<Line> lines(Store store, String name) {
        return store.get("msg." + name).lines().filter(l -> l.length() > 2)
            .map(l -> new Line(l.startsWith("1|"), l.substring(2))).toList();
    }

    static void add(Store store, String name, boolean mine, String text) {
        List<String> all = new ArrayList<>(store.get("msg." + name).lines().toList());
        all.add((mine ? "1|" : "0|") + text.replace('\n', ' '));
        while (all.size() > 40) all.remove(0);
        store.set("msg." + name, String.join("\n", all));
        List<String> partners = partners(store);
        partners.remove(name);
        partners.add(0, name);
        store.set("msg.partners", String.join(",", partners.subList(0, Math.min(20, partners.size()))));
    }

    static void delete(Store store, String name) {
        store.set("msg." + name, "");
        List<String> partners = partners(store);
        partners.remove(name);
        store.set("msg.partners", String.join(",", partners));
        unread.remove(name);
    }

    static boolean unread(String name) { return unread.contains(name); }
    static void read(String name) { unread.remove(name); }
}
