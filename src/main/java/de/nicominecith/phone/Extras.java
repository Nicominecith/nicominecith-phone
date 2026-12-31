package de.nicominecith.phone;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

/** 20 kleine Werkzeug-Apps. */
final class Extras {
    static final List<String> NAMES = List.of("Koordinaten", "Todesort", "Inventar", "Hunger", "Effekte", "XP", "Chunk",
        "Abstand", "Biom", "Spieler", "Countdown", "Zähler", "Lautlos", "Tempo", "Item-Zahl", "Laufweg", "FPS", "Ja/Nein", "Höhe", "Leben");
    private static String death = "Noch kein Tod", answer = "?";
    private static int count;
    private static long until;
    private static double lx, lz, speed, walked;
    private static int[] mark;

    static void tick(Minecraft mc) {
        var p = mc.player;
        if (p == null) return;
        double step = Math.hypot(p.getX() - lx, p.getZ() - lz);
        if (step > 10) step = 0; // Teleport zählt nicht
        lx = p.getX(); lz = p.getZ();
        walked += step;
        speed = speed * 0.8 + step * 20 * 0.2;
        if (p.isDeadOrDying()) death = p.getBlockX() + " / " + p.getBlockY() + " / " + p.getBlockZ();
    }

    private static void line(Ui u, int row, String text) { u.text(text, 76, 40 + row * 14, 0xFFFFFFFF); }
    private static void button(Ui u, String label, Runnable action) { u.button(label, 26, 170, 100, 22, 0xFF2D6CDF, action); }

    private static String open = "";
    private static int menuPage;

    static void draw(String app, Ui u, Store store) {
        if (app.equals("Tools")) {
            if (open.isEmpty()) {
                for (int i = 0; i < 10; i++) {
                    String name = NAMES.get(menuPage * 10 + i);
                    u.button(name, 4 + i % 2 * 74, 22 + i / 2 * 28, 70, 24, 0xFF2C2C3A, () -> open = name);
                }
                u.button(menuPage == 0 ? "Weiter ›" : "‹ Zurück", 40, 170, 72, 20, 0xFF2D6CDF, () -> menuPage = 1 - menuPage);
                return;
            }
            u.button("‹ Liste", 4, 196, 50, 16, 0xFF3A3A40, () -> open = "");
            app = open;
        }
        if (app.equals("SMP")) { Hugo.draw(u, store); return; }
        var mc = Minecraft.getInstance();
        var p = mc.player;
        if (p == null) return;
        int x = p.getBlockX(), y = p.getBlockY(), z = p.getBlockZ();
        u.round(6, 24, 140, 140, 0xC022222C);
        switch (app) {
            case "Koordinaten" -> { line(u, 0, x + " / " + y + " / " + z); button(u, "Kopieren", () -> mc.keyboardHandler.setClipboard(x + " " + y + " " + z)); }
            case "Todesort" -> { line(u, 0, death); button(u, "Kopieren", () -> mc.keyboardHandler.setClipboard(death)); }
            case "Inventar" -> {
                int free = 0;
                for (int i = 0; i < 36; i++) if (p.getInventory().getItem(i).isEmpty()) free++;
                line(u, 0, "Freie Plätze: " + free);
            }
            case "Hunger" -> { line(u, 0, "Hunger: " + p.getFoodData().getFoodLevel() + " / 20"); line(u, 1, "Sättigung: " + (int) p.getFoodData().getSaturationLevel()); }
            case "Effekte" -> {
                int row = 0;
                for (var e : p.getActiveEffects()) if (row < 9) line(u, row++, e.getEffect().value().getDisplayName().getString() + " " + e.getDuration() / 20 + "s");
                if (row == 0) line(u, 0, "Keine Effekte");
            }
            case "XP" -> { line(u, 0, "Level " + p.experienceLevel); line(u, 1, (int) (p.experienceProgress * 100) + " % bis zum nächsten"); }
            case "Chunk" -> { line(u, 0, "Chunk " + (x >> 4) + " / " + (z >> 4)); line(u, 1, "Im Chunk " + (x & 15) + " / " + (z & 15)); }
            case "Abstand" -> {
                line(u, 0, mark == null ? "Kein Punkt gesetzt" : (int) Math.hypot(x - mark[0], z - mark[1]) + " Blöcke");
                button(u, "Punkt setzen", () -> mark = new int[]{x, z});
            }
            case "Biom" -> line(u, 0, p.level().getBiome(p.blockPosition()).getRegisteredName().replace("minecraft:", ""));
            case "Spieler" -> {
                var all = p.connection.getOnlinePlayers();
                line(u, 0, "Online: " + all.size());
                all.stream().map(i -> i.getProfile().name()).sorted().limit(10).forEach(new java.util.function.Consumer<String>() {
                    int row = 1;
                    public void accept(String n) { line(u, row++, n); }
                });
            }
            case "Countdown" -> {
                line(u, 0, Math.max(0, (until - System.currentTimeMillis() + 999) / 1000) + " s");
                u.button("+10 s", 26, 100, 100, 22, 0xFF3A3A40, () -> until = Math.max(until, System.currentTimeMillis()) + 10000);
                button(u, "Reset", () -> until = 0);
            }
            case "Zähler" -> {
                line(u, 0, String.valueOf(count));
                u.button("+1", 26, 100, 100, 22, 0xFF3FA34D, () -> count++);
                button(u, "Reset", () -> count = 0);
            }
            case "Lautlos" -> {
                boolean off = store.get("sounds").equals("false");
                line(u, 0, off ? "Handy ist stumm" : "Töne sind an");
                button(u, off ? "Töne an" : "Stumm", () -> store.set("sounds", off ? "true" : "false"));
            }
            case "Tempo" -> line(u, 0, String.format("%.1f Blöcke/s", speed));
            case "Item-Zahl" -> {
                ItemStack hand = p.getMainHandItem();
                int n = 0;
                for (int i = 0; i < 36; i++) if (ItemStack.isSameItem(hand, p.getInventory().getItem(i))) n += p.getInventory().getItem(i).getCount();
                line(u, 0, hand.isEmpty() ? "Item in die Hand nehmen" : hand.getHoverName().getString());
                if (!hand.isEmpty()) line(u, 1, n + " im Inventar");
            }
            case "Laufweg" -> { line(u, 0, (int) walked + " Blöcke gelaufen"); button(u, "Reset", () -> walked = 0); }
            case "FPS" -> line(u, 0, mc.getFps() + " FPS");
            case "Ja/Nein" -> { line(u, 0, answer); button(u, "Entscheiden", () -> answer = Math.random() < 0.5 ? "Ja" : "Nein"); }
            case "Höhe" -> { line(u, 0, "Y = " + y); if (y > -59) line(u, 1, (y + 59) + " bis Y -59 (Diamanten)"); }
            case "Leben" -> { line(u, 0, "Leben: " + (int) p.getHealth() + " / " + (int) p.getMaxHealth()); line(u, 1, "Rüstung: " + p.getArmorValue()); }
            default -> { }
        }
    }
}
