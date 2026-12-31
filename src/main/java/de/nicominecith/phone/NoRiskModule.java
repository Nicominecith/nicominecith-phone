package de.nicominecith.phone;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.function.Supplier;

/**
 * Trägt das Handy als Modul ins Rechts-Shift-Menü des NoRisk Clients ein.
 * Alles läuft über Reflection: Zum Bauen wird keine NoRisk-Datei gebraucht,
 * und ohne NoRisk startet die Mod ganz normal.
 */
final class NoRiskModule {
    private static final String KEY = "module.enabled";
    private static boolean registered, openRequested;

    private NoRiskModule() {}

    /** Ohne NoRisk ist das Handy immer an. */
    static boolean enabled(Store data) {
        return !registered || !data.get(KEY).equals("false");
    }

    /** true genau einmal, nachdem im Menü "Öffnen" geklickt wurde. */
    static boolean consumeOpenRequest() {
        boolean result = openRequested;
        openRequested = false;
        return result;
    }

    static void register(Store data) {
        if (!FabricLoader.getInstance().isModLoaded("nrcowolib")) return;
        try {
            register(data, NoRiskModule.class.getClassLoader());
            registered = true;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            System.err.println("[nicophone] NoRisk-Modul konnte nicht angemeldet werden: " + e);
        }
    }

    static void register(Store data, ClassLoader loader) throws ReflectiveOperationException {
        String api = "gg.norisk.ui.modules.api.";
        Class<?> entryClass = Class.forName(api + "ModuleEntry", true, loader);
        Class<?> category = Class.forName(api + "ModuleCategory", true, loader);
        Class<?> provider = Class.forName(api + "ModuleProvider", true, loader);
        Class<?> function0 = Class.forName("kotlin.jvm.functions.Function0", true, loader);
        Object unit = Class.forName("kotlin.Unit", true, loader).getField("INSTANCE").get(null);

        Object no = function(function0, () -> false);
        Object open = function(function0, () -> { openRequested = true; return unit; });
        Object toggle = function(function0, () -> {
            data.set(KEY, data.get(KEY).equals("false") ? "true" : "false");
            return unit;
        });

        Object[] args = {
                "nicophone",                                        // id
                "Nicos Phone",                                      // Name
                category.getField("ALL").get(null),                 // Kategorie
                function(function0, () -> !data.get(KEY).equals("false")),
                toggle,
                open,                                               // onOpen
                null,                                               // keine NoRisk-Einstellungen
                function(function0, () -> Identifier.fromNamespaceAndPath("nicophone", "icon.png")),
                function(function0, () -> true),                    // neu: sortiert das Menü nach oben
                no, no,                                             // bannbar, serverseitig gesperrt
                "Nicominecith",
                no,                                                 // Blur
                null,                                               // onReset
                function(function0, List::of),                      // Reset-Gruppen
                null,
                List.of("phone", "handy", "twitch", "nico"),        // Suchbegriffe
                null, null, null,
                true,                                               // an/aus schaltbar
                null,                                               // Linksklick = an/aus
                open,                                               // Rechtsklick = Handy öffnen
                null,
                50,
                function(function0, () -> true),                    // im Menü sichtbar
                null,
                true,
                function(function0, () -> "nicophone.module.description"),
                false
        };

        Object entry = null;
        for (var constructor : entryClass.getConstructors())
            if (constructor.getParameterCount() == args.length) entry = constructor.newInstance(args);
        if (entry == null) throw new NoSuchMethodException("ModuleEntry hat sich geändert");

        Object companion = provider.getField("Companion").get(null);
        try {
            // Ganz vorne einfügen, damit das Handy die erste Karte im Menü ist
            var field = companion.getClass().getDeclaredField("_entries");
            field.setAccessible(true);
            @SuppressWarnings("unchecked")
            var entries = (List<Object>) field.get(null);
            entries.add(0, entry);
        } catch (ReflectiveOperationException | RuntimeException e) {
            companion.getClass().getMethod("register", entryClass).invoke(companion, entry);
        }
    }

    private static Object function(Class<?> type, Supplier<?> body) {
        return Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, (proxy, method, args) ->
                switch (method.getName()) {
                    case "invoke" -> body.get();
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> "NicophoneFunction";
                });
    }
}
