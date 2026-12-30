package de.nicominecith.phone;

import java.time.LocalTime;

/** Wecker nach echter Uhrzeit, läuft auch bei geschlossenem Handy. */
final class Alarm {
    private static String rang = "";
    private static int beeps;
    private static long nextBeep;
    private Alarm() {}

    static String time(Store s) { return s.get("alarm").isEmpty() ? "07:00" : s.get("alarm"); }

    static void shift(Store s, int minutes) {
        s.set("alarm", LocalTime.parse(time(s)).plusMinutes(minutes).toString());
    }

    static void tick(Store s) {
        String now = LocalTime.now().toString().substring(0, 5);
        if (s.get("alarm.on").equals("true") && now.equals(time(s)) && !now.equals(rang)) {
            rang = now;
            beeps = 10;
            PhoneNotifications.add("Wecker", "Es ist " + now + " Uhr");
        }
        if (beeps > 0 && System.currentTimeMillis() >= nextBeep) {
            beeps--;
            nextBeep = System.currentTimeMillis() + 500;
            Sounds.notify(s);
        }
    }

    static void stop() { beeps = 0; }
}
