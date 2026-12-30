package de.nicominecith.phone;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.resources.Identifier;

final class Images {
    private Images() {}
    static void draw(GuiGraphicsExtractor g, String name, int x, int y, int w, int h) {
        g.blit(GuiPipeline.TEXTURED, Identifier.fromNamespaceAndPath("nicophone", "textures/" + name + ".png"),
            x, y, 0.0F, 0.0F, w, h, w, h);
    }
}
