package de.nicominecith.phone;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;

/** Laufen, Drehen und Verschieben, während das Handy offen ist. */
final class Controls {
    static KeyMapping rotate, open;
    private Controls() {}

    /** Gibt Bewegungstasten an das Spiel weiter. */
    static boolean move(KeyEvent event, boolean down) {
        var o = Minecraft.getInstance().options;
        for (KeyMapping key : new KeyMapping[]{o.keyUp, o.keyDown, o.keyLeft, o.keyRight, o.keyJump, o.keyShift, o.keySprint})
            if (key.matches(event)) { key.setDown(down); return true; }
        return false;
    }

    static int offset(Store s, String key) {
        try { return Integer.parseInt(s.get(key)); }
        catch (NumberFormatException e) { return 0; }
    }

    /** Hält das Handy auf dem Bildschirm. */
    static int place(int screen, int size, int offset) {
        return Math.max(8, Math.min(screen - size - 8, (screen - size) / 2 + offset));
    }
}
