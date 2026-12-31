package de.nicominecith.phone;

import com.mojang.blaze3d.Blaze3D;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.dimaskama.mcef.api.MCEFApi;
import net.dimaskama.mcef.api.MCEFBrowser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2f;

/** Shows the Twitch page inside the phone's display area. */
final class TwitchBrowserScreen extends Screen {
    private final Screen parent;
    private final Store store;
    private final String url;
    private volatile MCEFBrowser browser;
    private volatile String status = "Seite wird geladen ...";
    private boolean closed;
    private boolean initializing;
    private int phoneX, phoneY, phoneW = 160, phoneH = 260;
    private int viewX, viewY, viewW, viewH;

    /** Vorschaubild des Streams, lädt jede Minute neu (braucht keinen Video-Codec). */
    static String live(String channel) {
        return "data:text/html,<meta http-equiv=refresh content=60><body style='margin:0;background:black'>"
            + "<img style='width:100%' src='https://static-cdn.jtvnw.net/previews-ttv/live_user_"
            + channel.toLowerCase(java.util.Locale.ROOT) + "-640x360.jpg'>";
    }

    TwitchBrowserScreen(Screen parent, Store store, String url) {
        super(Component.literal("Twitch"));
        this.parent = parent;
        this.store = store;
        this.url = url;
    }

    private void updateBounds() {
        // Gleiche Größe wie das normale Handy
        boolean wide = store.get("phone.orientation").equals("landscape");
        phoneW = wide ? 260 : 168;
        phoneH = wide ? 168 : Math.min(260, height - 8);
        phoneX = (width - phoneW) / 2;
        phoneY = (height - phoneH) / 2;
        viewX = phoneX + 4;
        viewY = phoneY + 15;
        viewW = phoneW - 8;
        viewH = phoneH - 31;
        if (url.startsWith("data:")) { // Video 16:9, mittig
            viewH = Math.min(viewH, viewW * 9 / 16);
            viewW = viewH * 16 / 9;
            viewX = phoneX + (phoneW - viewW) / 2;
            viewY = phoneY + 15;
        }
    }

    @Override
    protected void init() {
        updateBounds();
        MCEFBrowser current = browser;
        if (current != null) { current.resize(px(viewW), px(viewH)); return; }
        if (initializing) return;
        initializing = true;
        MCEFApi.getInstanceFuture().whenComplete((api, error) -> Minecraft.getInstance().execute(() -> {
            initializing = false;
            if (closed) return;
            if (error != null) {
                status = "MCEF konnte nicht gestartet werden.";
                return;
            }
            try {
                MCEFBrowser created = api.createBrowser(url, false);
                created.resize(px(viewW), px(viewH));
                created.setFocus(true);
                browser = created;
                status = "";
            } catch (RuntimeException e) {
                status = "Twitch-Player konnte nicht gestartet werden.";
            }
        }));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        updateBounds();
        MCEFBrowser current = browser;
        GpuTextureView textureView = current == null ? null : current.getTextureView();

        // Dim the world and draw a clear, centered handset with a fitted display.
        graphics.fill(0, 0, width, height, 0x66000000);
        int caseColor = switch (Skin.index(store)) {
            case 1 -> 0xFFA0713F;
            case 2 -> 0xFFE8B923;
            case 3 -> 0xFF4FD6D0;
            case 4 -> 0xFF2A2138;
            default -> 0xFF6E6E73;
        };
        graphics.fill(phoneX - 4, phoneY - 5, phoneX + phoneW + 4, phoneY + phoneH + 5, 0xFF101014);
        graphics.fill(phoneX, phoneY, phoneX + phoneW, phoneY + phoneH, caseColor);
        graphics.fill(phoneX + 3, phoneY + 3, phoneX + phoneW - 3, phoneY + phoneH - 3, 0xFF202126);
        graphics.fill(phoneX + 5, phoneY + 15, phoneX + phoneW - 5, phoneY + phoneH - 7, 0xFF101116);
        graphics.fill(phoneX + phoneW / 2 - 20, phoneY + 4, phoneX + phoneW / 2 + 20, phoneY + 11, 0xFF050507);
        graphics.text(font, Skin.time(store), phoneX + 10, phoneY + 6, 0xFFFFFFFF);
        graphics.text(font, "⟳", phoneX + phoneW - 20, phoneY + phoneH - 12, 0xFFFFFFFF);
        graphics.text(font, "Extern", phoneX + 8, phoneY + phoneH - 12, 0xFFFFFFFF);
        graphics.text(font, "Web", phoneX + phoneW - 30, phoneY + 6, 0xFFDDDDDD);

        if (textureView != null) {
            graphics.guiRenderState.addGuiElement(new BlitRenderState(
                GuiPipeline.TEXTURED,
                TextureSetup.singleTexture(textureView,
                    RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)),
                new Matrix3x2f(graphics.pose()),
                viewX, viewY, viewX + viewW, viewY + viewH,
                0.0F, 1.0F, 0.0F, 1.0F,
                0xFFFFFFFF, graphics.scissorStack.peek()));
        } else {
            graphics.fill(viewX, viewY, viewX + viewW, viewY + viewH, 0xFF111116);
            String message = status.isBlank() ? "Seite wird geladen ..." : status;
            graphics.centeredText(font, message, phoneX + phoneW / 2, phoneY + phoneH / 2, 0xFFFFFFFF);
        }
        if (url.startsWith("data:")) { // Vorschau oben, Chat darunter
            int row = viewY + viewH + 4, last = phoneY + phoneH - 26;
            graphics.centeredText(font, "Vorschau, kein Live-Video", phoneX + phoneW / 2, row, 0xFF999999);
            var chat = TwitchSession.chat();
            if (chat != null) {
                var lines = chat.lines();
                for (int n = Math.max(0, lines.size() - Math.max(0, (last - row - 12) / 11 + 1)); n < lines.size(); n++)
                    graphics.text(font, font.plainSubstrByWidth(lines.get(n), phoneW - 12), phoneX + 6, row += 11, 0xFFFFFFFF);
            }
        }
        graphics.fill(phoneX + phoneW / 2 - 25, phoneY + phoneH - 6, phoneX + phoneW / 2 + 25, phoneY + phoneH - 3, 0xFFAAAAAA);
    }

    /** GUI-Einheiten in echte Bildschirmpixel, sonst ist der Stream unscharf. */
    private int px(double gui) { return (int) (gui * Math.min(3, Minecraft.getInstance().getWindow().getGuiScale())); }

    private boolean insideDisplay(double mx, double my) {
        return mx >= viewX && mx < viewX + viewW && my >= viewY && my < viewY + viewH;
    }

    private MouseButtonEvent localEvent(MouseButtonEvent event) {
        return new MouseButtonEvent(px(event.x() - viewX), px(event.y() - viewY), event.buttonInfo());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.y() >= phoneY + phoneH - 14 && event.x() >= phoneX && event.x() < phoneX + phoneW) {
            if (event.x() >= phoneX + phoneW - 40) {
                store.set("phone.orientation", store.get("phone.orientation").equals("landscape") ? "portrait" : "landscape");
                updateBounds();
                if (browser != null) browser.resize(px(viewW), px(viewH));
            } else if (event.x() < phoneX + 45) Blaze3D.openUri(java.net.URI.create(url.startsWith("data:")
                ? "https://www.twitch.tv/" + url.replaceAll(".*live_user_([a-z0-9_]+)-.*", "$1") : url));
            else onClose();
            return true;
        }
        MCEFBrowser current = browser;
        if (current != null && insideDisplay(event.x(), event.y())) current.onMouseClicked(localEvent(event), doubleClick);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        MCEFBrowser current = browser;
        if (current != null && insideDisplay(event.x(), event.y())) current.onMouseReleased(localEvent(event));
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        MCEFBrowser current = browser;
        if (current != null && insideDisplay(mouseX, mouseY))
            current.onMouseScrolled(px(mouseX - viewX), px(mouseY - viewY), verticalAmount);
        return true;
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        MCEFBrowser current = browser;
        if (current != null && insideDisplay(mouseX, mouseY))
            current.onMouseMoved(px(mouseX - viewX), px(mouseY - viewY));
        super.mouseMoved(mouseX, mouseY);
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }

    @Override
    public void removed() {
        closed = true;
        MCEFBrowser current = browser;
        browser = null;
        if (current != null) current.close();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (super.keyPressed(event)) return true;
        MCEFBrowser current = browser;
        if (current != null) current.onKeyPressed(event);
        return true;
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        MCEFBrowser current = browser;
        if (current != null) current.onKeyReleased(event);
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        MCEFBrowser current = browser;
        if (current != null) current.onCharTyped(event);
        return true;
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
