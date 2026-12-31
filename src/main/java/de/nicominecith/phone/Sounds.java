package de.nicominecith.phone;

import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/** Handy-Töne aus Minecraft-Geräuschen. */
final class Sounds {
    private Sounds() {}
    static void tap(Store s) { play(s, SoundEvents.EXPERIENCE_ORB_PICKUP, 1.8F, 0.15F); }
    static void open(Store s) { play(s, SoundEvents.ITEM_PICKUP, 1.4F, 0.6F); }
    static void back(Store s) { play(s, SoundEvents.ITEM_PICKUP, 0.8F, 0.6F); }
    static void unlock(Store s) { play(s, SoundEvents.EXPERIENCE_ORB_PICKUP, 1.2F, 0.6F); }
    static void notify(Store s) { play(s, SoundEvents.EXPERIENCE_ORB_PICKUP, 2.0F, 0.8F); }
    static void shutter(Store s) { play(s, SoundEvents.BOOK_PAGE_TURN, 1.8F, 1.0F); }
    static void installed(Store s) { play(s, SoundEvents.PLAYER_LEVELUP, 1.6F, 0.5F); }
    static void send(Store s) { play(s, SoundEvents.BOOK_PAGE_TURN, 1.3F, 0.7F); }

    static void message(Store s) { play(s, SoundEvents.NOTE_BLOCK_BELL, 1.4F, 0.9F); }
    static void error(Store s) { play(s, SoundEvents.NOTE_BLOCK_BASS, 0.7F, 0.7F); }
    static void delete(Store s) { play(s, SoundEvents.ITEM_FRAME_REMOVE_ITEM, 0.9F, 0.8F); }
    static void toggle(Store s, boolean on) { play(s, SoundEvents.NOTE_BLOCK_HAT, on ? 1.6F : 1.0F, 0.6F); }
    static void close(Store s) { play(s, SoundEvents.NOTE_BLOCK_PLING, 0.6F, 0.35F); }
    static void live(Store s) { play(s, SoundEvents.NOTE_BLOCK_CHIME, 1.3F, 0.7F); }

    private static void play(Store s, Object sound, float pitch, float volume) {
        if (s.get("sounds").equals("false")) return;
        // Je nach Version ist ein Ton direkt ein SoundEvent oder ein Holder
        SoundEvent event = sound instanceof Holder<?> h ? (SoundEvent) h.value() : (SoundEvent) sound;
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(Holder.direct(event), pitch, volume));
    }
}
