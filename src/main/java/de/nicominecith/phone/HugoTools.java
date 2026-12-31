package de.nicominecith.phone;

import java.util.*;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Preise, Pay-Schutz, Chatfilter und Sitzungsinfos für SMP-Server. */
final class HugoTools {
    private static final Pattern PRICE = Pattern.compile("(?i)(?:preis|price)\\D{0,12}?(\\d[\\d.,]*[kmb]?)");
    private static final String[][] FILTERS = {
        {"TPA-Anfragen", "tpa", "tpa|teleportieren"}, {"RTP-Meldungen", "rtp", "\\brtp\\b"},
        {"Verlosungen", "giveaway", "verlosung|giveaway"}, {"Werbung", "ads", "discord\\.gg|\\.tebex|/store"}};
    private static final long STARTED = System.currentTimeMillis();
    private static long watch, confirmUntil;
    private static String confirm = "";

    static void register(Store s) {
        // Merkt sich Preise aus Item-Beschreibungen, die du selbst ansiehst
        ItemTooltipCallback.EVENT.register((stack, context, type, lines) -> {
            if (!Hugo.onServer() || stack.isEmpty()) return;
            String key = "price." + stack.getHoverName().getString();
            for (Component line : lines) {
                String text = line.getString();
                var m = PRICE.matcher(text);
                if (!m.find()) continue;
                double unit = Hugo.parse(m.group(1));
                if (!text.toLowerCase(Locale.ROOT).matches(".*(stück|each).*")) unit /= stack.getCount();
                String value = String.valueOf(Math.round(unit * 100) / 100.0);
                if (unit > 0 && !s.get(key).equals(value)) s.set(key, value);
                break;
            }
        });
        // Hohe /pay-Beträge müssen zweimal gesendet werden
        ClientSendMessageEvents.ALLOW_COMMAND.register(command -> {
            String[] part = command.trim().split("\\s+");
            if (!Hugo.onServer() || s.get("hugo.payguard").equals("false") || part.length < 3 || !part[0].equalsIgnoreCase("pay")
                    || Hugo.parse(part[2]) < limit(s)) return true;
            if (command.equals(confirm) && System.currentTimeMillis() < confirmUntil) { confirm = ""; return true; }
            confirm = command;
            confirmUntil = System.currentTimeMillis() + 10000;
            var player = Minecraft.getInstance().player;
            if (player != null) PhoneNotifications.add("Pay-Schutz", "Hoher Betrag: Befehl noch einmal senden");
            Sounds.notify(s);
            return false;
        });
        ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> {
            if (overlay || !Hugo.onServer()) return true;
            String text = message.getString().toLowerCase(Locale.ROOT);
            if (text.contains("$")) return true; // Geldmeldungen nie ausblenden
            for (String[] f : FILTERS)
                if (s.get("hugo.hide." + f[1]).equals("true") && Pattern.compile(f[2]).matcher(text).find()) return false;
            return true;
        });
    }

    private static double limit(Store s) {
        double v = Hugo.parse(s.get("hugo.limit").isEmpty() ? "100k" : s.get("hugo.limit"));
        return v > 0 ? v : 100000;
    }

    private static double price(Store s, ItemStack stack) {
        try { return Double.parseDouble(s.get("price." + stack.getHoverName().getString())) * stack.getCount(); }
        catch (NumberFormatException e) { return 0; }
    }

    static void items(Ui u, Store s) {
        var p = Minecraft.getInstance().player;
        if (p == null) return;
        ItemStack hand = p.getMainHandItem();
        double all = 0;
        int unknown = 0;
        for (int i = 0; i < 36; i++) {
            ItemStack stack = p.getInventory().getItem(i);
            if (stack.isEmpty()) continue;
            double v = price(s, stack);
            if (v > 0) all += v; else unknown++;
        }
        u.text(hand.isEmpty() ? "Nichts in der Hand" : hand.getHoverName().getString(), 76, 44, 0xFFFFFFFF);
        u.text("Wert: " + (price(s, hand) > 0 ? Hugo.money(price(s, hand)) : "unbekannt"), 76, 58, 0xFF88DD88);
        u.text("Inventar: " + Hugo.money(all), 76, 80, 0xFF88DD88);
        u.text(unknown + " ohne Preis", 76, 92, 0xFFAAAAAA);
        u.text("Preise: Item im AH ansehen", 76, 112, 0xFFAAAAAA);
        Hugo.calculator(u);
    }

    static void info(Ui u, double earned) {
        var mc = Minecraft.getInstance();
        var p = mc.player;
        if (p == null) return;
        long sec = (System.currentTimeMillis() - STARTED) / 1000;
        var ping = p.connection.getPlayerInfo(p.getUUID());
        String[] rows = {
            "Online: " + p.connection.getOnlinePlayers().size(),
            "Ping: " + (ping == null ? "?" : ping.getLatency() + " ms"),
            "FPS: " + mc.getFps(),
            "Spielzeit: " + sec / 3600 + "h " + sec / 60 % 60 + "m",
            "Erhalten/h: " + Hugo.money(sec < 60 ? 0 : Math.round(earned * 3600 / sec)),
            "Pos: " + p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ()};
        for (int i = 0; i < rows.length; i++) u.text(rows[i], 76, 44 + i * 16, 0xFFFFFFFF);
        long run = watch == 0 ? 0 : (System.currentTimeMillis() - watch) / 1000;
        u.button(watch == 0 ? "Stoppuhr starten" : "Stopp  " + run / 60 + "m " + run % 60 + "s", 16, 160, 120, 22, 0xFF2D6CDF,
            () -> watch = watch == 0 ? System.currentTimeMillis() : 0);
    }

    static void options(Ui u, Store s) {
        boolean guard = !s.get("hugo.payguard").equals("false");
        u.button("Pay-Schutz: " + (guard ? "An" : "Aus"), 6, 42, 140, 20, guard ? 0xFF2E7D32 : 0xFF55555C,
            () -> s.set("hugo.payguard", String.valueOf(!guard)));
        String[] limits = {"10k", "100k", "1m", "10m"};
        String now = s.get("hugo.limit").isEmpty() ? "100k" : s.get("hugo.limit");
        u.button("Ab " + now, 6, 66, 140, 20, 0xFF3A3A40,
            () -> s.set("hugo.limit", limits[(Arrays.asList(limits).indexOf(now) + 1) % limits.length]));
        for (int i = 0; i < FILTERS.length; i++) {
            String key = "hugo.hide." + FILTERS[i][1];
            boolean hide = s.get(key).equals("true");
            u.button(FILTERS[i][0] + (hide ? ": weg" : ": sichtbar"), 6, 96 + i * 24, 140, 20, hide ? 0xFF9B1C1C : 0xFF3A3A40,
                () -> s.set(key, String.valueOf(!hide)));
        }
    }
}
