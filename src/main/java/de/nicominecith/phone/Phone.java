package de.nicominecith.phone;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Merkt sich, wo man am Handy war, und die Grafik-Einstellungen. */
final class Phone {
    private static Screen last;

    private Phone() {}

    static void remember(Screen screen) { last = screen; }

    /** Holt das Handy genau so wieder raus, wie es weggesteckt wurde. */
    static void open(Minecraft mc, Store data) {
        Screen screen = last;
        if (screen == null) screen = AppScreen.pull(data, true, "");
        else if (screen instanceof AppScreen app) app.resume();
        mc.gui.setScreen(screen);
    }

    static boolean lowGraphics(Store s) { return s.get("lowgfx").equals("true"); }

    static boolean animations(Store s) { return !lowGraphics(s) && !s.get("anim").equals("false"); }
}
