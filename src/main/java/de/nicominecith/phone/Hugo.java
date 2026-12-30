package de.nicominecith.phone;

import java.util.*;
import java.util.regex.*;
import net.minecraft.client.Minecraft;

/** Hugo-SMP-App: liest nur Zahlungsmeldungen, sendet und bezahlt nie selbst. */
final class Hugo {
    private static final String NAME = "(?<name>[A-Za-z0-9_.]{3,17})", SUM = "[$€]?(?<sum>\\d[\\d.,]*[kKmMbB]?)[$€]?";
    private static final String PRE = "^(?:\\[[^\\]]*\\]\\s*)?";
    private static final Pattern[] PAY = {
        Pattern.compile(PRE + NAME + " (?:has )?(?:paid|sent) you " + SUM + "[.!]?$"),
        Pattern.compile(PRE + NAME + " hat dir " + SUM + " (?:gezahlt|bezahlt|überwiesen|gegeben|gesendet)[.!]?$"),
        Pattern.compile(PRE + "(?:You(?: have)? received|Du hast) " + SUM + " (?:from|von) " + NAME + "(?: erhalten| bekommen)?[.!]?$")};
    private static final Map<String, Double> bids = new HashMap<>();
    private static final Deque<String> log = new ArrayDeque<>();
    private static long end;
    private static String winner = "", lastMoney = "";
    private static int page, unit;
    private static double total;

    static boolean onServer() {
        var server = Minecraft.getInstance().getCurrentServer();
        if (server == null) return false;
        String host = server.ip.toLowerCase(Locale.ROOT).trim().replaceFirst(":\\d+$", "").replaceFirst("\\.$", "");
        for (String d : new String[]{"hugosmp.net", "hugo-smp.net"}) if (host.equals(d) || host.endsWith("." + d)) return true;
        return false;
    }

    static void onMessage(Store s, String raw) {
        if (!onServer()) return;
        String line = raw.replaceAll("§.", "").trim();
        if (line.contains("$") || line.contains("€") || line.toLowerCase(Locale.ROOT).contains("paid")) lastMoney = line;
        List<Pattern> patterns = new ArrayList<>(List.of(PAY));
        // Eigenes Format aus phone.properties (hugo.pattern) mit den Gruppen name und sum
        if (!s.get("hugo.pattern").isEmpty()) try { patterns.add(0, Pattern.compile(s.get("hugo.pattern"))); }
        catch (PatternSyntaxException e) { System.err.println("[nicophone] hugo.pattern: " + e); }
        for (Pattern p : patterns) {
            Matcher m = p.matcher(line);
            if (!m.matches()) continue;
            String name = m.group("name");
            double sum = parse(m.group("sum"));
            total += sum;
            log.addFirst(name + "  " + money(sum));
            while (log.size() > 8) log.removeLast();
            if (end > System.currentTimeMillis()) bids.merge(name, sum, Double::sum);
            Sounds.notify(s);
            return;
        }
    }

    static double parse(String t) {
        char c = Character.toLowerCase(t.charAt(t.length() - 1));
        double f = c == 'k' ? 1e3 : c == 'm' ? 1e6 : c == 'b' ? 1e9 : 1;
        if (f > 1) t = t.substring(0, t.length() - 1);
        t = f == 1 && t.matches("\\d{1,3}([.,]\\d{3})+") ? t.replaceAll("[.,]", "") : t.replace(',', '.');
        try { return Double.parseDouble(t) * f; } catch (NumberFormatException e) { return 0; }
    }

    static String money(double v) {
        return v >= 1e9 ? v / 1e9 + "B" : v >= 1e6 ? v / 1e6 + "M" : v >= 1e3 ? v / 1e3 + "K" : String.valueOf((long) v);
    }

    private static List<Map.Entry<String, Double>> ranking() {
        return bids.entrySet().stream().sorted(Map.Entry.<String, Double>comparingByValue().reversed()).toList();
    }

    static void tick(Store s) {
        if (end == 0 || System.currentTimeMillis() < end) return;
        end = 0;
        var r = ranking();
        winner = r.isEmpty() ? "Keine Gebote" : r.get(0).getKey() + " (" + money(r.get(0).getValue()) + ")";
        PhoneNotifications.add("Auktion", "Gewinner: " + winner);
        Sounds.installed(s);
    }

    private static void copy(String text) { Minecraft.getInstance().keyboardHandler.setClipboard(text); }

    static void draw(Ui u, Store s) {
        if (!onServer()) { u.text("Nur auf Hugo SMP", 76, 90, 0xFFFF6961); return; }
        String[] tabs = {"Deal", "Geld", "Item", "Info", "Opt"};
        for (int i = 0; i < 5; i++) { int n = i; u.button(tabs[i], 2 + i * 30, 19, 28, 16, page == i ? 0xFF9B1C1C : 0xFF3A3A40, () -> page = n); }
        if (page == 0) {
            long left = Math.max(0, (end - System.currentTimeMillis()) / 1000);
            if (end == 0) {
                int[] min = {1, 3, 5, 10};
                for (int i = 0; i < 4; i++) { int m = min[i]; u.button(m + " min", 4 + i * 37, 42, 34, 20, 0xFF2D6CDF,
                    () -> { bids.clear(); winner = ""; end = System.currentTimeMillis() + m * 60000L; }); }
                if (!winner.isEmpty()) u.text("Gewinner: " + winner, 76, 70, 0xFFFFD60A);
            } else {
                u.text("Läuft: " + left / 60 + ":" + String.format("%02d", left % 60), 76, 46, 0xFF88DD88);
                u.button("Jetzt beenden", 30, 60, 92, 18, 0xFFB03030, () -> end = 1);
            }
            var r = ranking();
            for (int i = 0; i < Math.min(5, r.size()); i++) {
                var e = r.get(i);
                String text = (i + 1) + ". " + e.getKey() + " " + money(e.getValue());
                if (end == 0 && i > 0) u.button(text + " ⧉", 4, 84 + i * 19, 144, 17, 0xFF3A3A40,
                    () -> copy("/pay " + e.getKey() + " " + BigDecimalText.of(e.getValue())));
                else u.text(text, 76, 88 + i * 19, 0xFFFFFFFF);
            }
            if (end == 0 && r.size() > 1) u.text("Tippen: Rückzahlung kopieren", 76, 190, 0xFFAAAAAA);
        } else if (page == 1) {
            u.text("Erhalten: " + money(total), 76, 42, 0xFF88DD88);
            int y = 58;
            for (String row : log) { u.text(row, 76, y, 0xFFFFFFFF); y += 12; }
            if (log.isEmpty()) u.text("Noch keine Zahlung erkannt", 76, 70, 0xFFAAAAAA);
            u.button("Geld-Zeile kopieren", 16, 180, 120, 20, 0xFF3A3A40, () -> copy(lastMoney));
        } else if (page == 2) {
            HugoTools.items(u, s);
        } else if (page == 3) {
            HugoTools.info(u, total);
        } else if (page == 4) {
            HugoTools.options(u, s);
        }
    }

    static void calculator(Ui u) {
            int[] units = {1000, 10000, 100000, 1000000};
            double each = units[unit];
            u.button("Rechner: " + money(each) + "/Stk", 4, 132, 120, 22, 0xFF2D6CDF, () -> unit = (unit + 1) % units.length);
            u.text("16 Stück: " + money(each * 16), 76, 158, 0xFFFFFFFF);
            u.text("1 Stack: " + money(each * 64), 76, 170, 0xFFFFFFFF);
            u.text("1 Shulker: " + money(each * 1728), 76, 182, 0xFFFFFFFF);
    }

    private static final class BigDecimalText {
        static String of(double v) { return java.math.BigDecimal.valueOf(v).stripTrailingZeros().toPlainString(); }
    }
}
