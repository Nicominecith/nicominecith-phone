package de.nicominecith.phone;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;

final class Images {
    private Images() {}
    static void draw(GuiGraphicsExtractor g, String name, int x, int y, int w, int h) {
        int tw = w, th = h;
        if (name.startsWith("wallpaper/")) { // Seitenverhältnis 456x744 behalten, mittig zuschneiden
            tw = Math.max(w, h * 456 / 744);
            th = Math.max(h, w * 744 / 456);
        }
        g.blit(GuiPipeline.TEXTURED, Identifier.fromNamespaceAndPath("nicophone", "textures/" + name + ".png"),
            x, y, (tw - w) / 2.0F, (th - h) / 2.0F, w, h, tw, th);
    }
}
