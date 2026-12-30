package de.nicominecith.phone;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/** Small local notification history for server chat and phone actions. */
final class PhoneNotifications {
    record Entry(String title, String body, long time) {}
    private static final ArrayDeque<Entry> ITEMS = new ArrayDeque<>();
    private PhoneNotifications() {}

    static synchronized void add(String title, String body) {
        String cleanTitle = title == null || title.isBlank() ? "Nachricht" : title.trim();
        String cleanBody = body == null ? "" : body.trim().replace('\n', ' ');
        ITEMS.addLast(new Entry(cleanTitle, cleanBody, Instant.now().getEpochSecond()));
        while (ITEMS.size() > 20) ITEMS.removeFirst();
    }

    static synchronized List<Entry> recent() {
        return List.copyOf(new ArrayList<>(ITEMS));
    }

    static synchronized void clear() { ITEMS.clear(); }
}
