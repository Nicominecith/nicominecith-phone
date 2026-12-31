package de.nicominecith.phone;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/**
 * Zeichnet die ganze Leinwand als ein Bild. Viele einzelne Rechtecke übereinander
 * wurden in falscher Reihenfolge gerendert (Teile der Leinwand blieben schwarz).
 */
final class PaintTexture {
    private static final int W = PaintCanvas.COLS * PaintCanvas.CELL, H = PaintCanvas.ROWS * PaintCanvas.CELL;
    private static final Identifier ID = Identifier.fromNamespaceAndPath("nicophone", "paint_canvas");
    private static DynamicTexture texture;
    private static final int[] shown = new int[PaintCanvas.COLS * PaintCanvas.ROWS];

    static void draw(GuiGraphicsExtractor g, int[] pixels, int x, int y) {
        boolean fresh = texture == null;
        if (fresh) {
            texture = new DynamicTexture(() -> "nicophone paint", new NativeImage(W, H, false));
            Minecraft.getInstance().getTextureManager().register(ID, texture);
        }
        if (fresh || !Arrays.equals(pixels, shown)) {
            NativeImage image = texture.getPixels();
            for (int py = 0; py < H; py++)
                for (int px = 0; px < W; px++)
                    image.setPixel(px, py, pixels[py / PaintCanvas.CELL * PaintCanvas.COLS + px / PaintCanvas.CELL]);
            texture.upload();
            System.arraycopy(pixels, 0, shown, 0, shown.length);
        }
        g.blit(GuiPipeline.TEXTURED, ID, x, y, 0.0F, 0.0F, W, H, W, H);
    }
}
