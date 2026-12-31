package de.nicominecith.phone;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.Arrays;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import com.mojang.blaze3d.systems.RenderSystem; // ab26.4
import net.minecraft.client.renderer.texture.ExternalTextureProvider; // ab26.4
import net.minecraft.client.renderer.texture.TextureResources; // ab26.4
//alt import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/**
 * Zeichnet die ganze Leinwand als ein Bild. Viele einzelne Rechtecke übereinander
 * wurden in falscher Reihenfolge gerendert (Teile der Leinwand blieben schwarz).
 */
final class PaintTexture {
    private static final int W = PaintCanvas.COLS * PaintCanvas.CELL, H = PaintCanvas.ROWS * PaintCanvas.CELL;
    private static final Identifier ID = Identifier.fromNamespaceAndPath("nicophone", "paint_canvas");
    private static TextureResources texture; // ab26.4
    private static NativeImage image; // ab26.4
    //alt private static DynamicTexture texture;
    private static final int[] shown = new int[PaintCanvas.COLS * PaintCanvas.ROWS];

    static void draw(GuiGraphicsExtractor g, int[] pixels, int x, int y) {
        boolean fresh = texture == null;
        if (fresh) {
            image = new NativeImage(W, H, false); // ab26.4
            texture = TextureResources.from2dImage(() -> "nicophone paint", image); // ab26.4
            Minecraft.getInstance().getTextureManager().registerProvider(ID, new ExternalTextureProvider(texture)); // ab26.4
            //alt texture = new DynamicTexture(() -> "nicophone paint", new NativeImage(W, H, false));
            //alt Minecraft.getInstance().getTextureManager().register(ID, texture);
        }
        if (fresh || !Arrays.equals(pixels, shown)) {
            //alt NativeImage image = texture.getPixels();
            for (int py = 0; py < H; py++)
                for (int px = 0; px < W; px++)
                    image.setPixel(px, py, pixels[py / PaintCanvas.CELL * PaintCanvas.COLS + px / PaintCanvas.CELL]);
            image.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), texture.texture()); // ab26.4
            //alt texture.upload();
            System.arraycopy(pixels, 0, shown, 0, shown.length);
        }
        g.blit(GuiPipeline.TEXTURED, ID, x, y, 0.0F, 0.0F, W, H, W, H);
    }
}
