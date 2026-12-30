package de.nicominecith.phone;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;

/** Handy-Töne aus dem Minecraft-Klick in verschiedenen Tonhöhen. */
final class Sounds {
    private Sounds() {}
    static void tap(Store s) { play(s, 1.1F, 0.5F); }
    static void open(Store s) { play(s, 1.4F, 0.55F); }
    static void back(Store s) { play(s, 0.8F, 0.55F); }
    static void unlock(Store s) { play(s, 1.7F, 0.6F); }
    static void notify(Store s) { play(s, 2.0F, 0.7F); }

    private static void play(Store s, float pitch, float volume) {
        if (s.get("sounds").equals("false")) return;
        Minecraft.getInstance().getSoundManager()
            .play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(), pitch, volume));
    }
}
