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
    private boolean closed, typing, moving;
    private boolean visible;
    private double dragX, dragY;
    /** Die eine offene Webseite; läuft weiter, wenn das Handy weggesteckt ist. */
    private static TwitchBrowserScreen current;
    private boolean initializing;
    private int phoneX, phoneY, phoneW = 160, phoneH = 260;
    private int viewX, viewY, viewW, viewH;

    /** Vorschaubild des Streams. Echtes Twitch-Video braucht H.264, das MCEF nicht mitbringt. */
    static String live(String channel) {
        return "data:text/html,<body style='margin:0;background:black'><img id=i style='width:100%'><script>"
            + "function r(){i.src='https://static-cdn.jtvnw.net/previews-ttv/live_user_"
            + channel.toLowerCase(java.util.Locale.ROOT) + "-640x360.jpg?t='+Date.now()}r();setInterval(r,30000)</script>";
    }

    private static String channelOf(String url) {
        var m = java.util.regex.Pattern.compile("live_user_([a-z0-9_]+)-").matcher(url);
        return url.startsWith("data:") && m.find() ? m.group(1) : "";
    }

    /** Verbindet den Chat passend zum geöffneten Stream. */
    private static void connectChat(Store store, String channel) {
        var old = TwitchSession.chat();
        if (channel.isEmpty() || old != null && old.channel().equals(channel)) return;
        if (TwitchOAuth.loggedIn(store) && !TwitchOAuth.working())
            TwitchOAuth.withValidToken(store, (user, token) ->
                Minecraft.getInstance().execute(() -> startChat(channel, user, token)));
        else startChat(channel, "", "");
    }

    private static void startChat(String channel, String user, String token) {
        if (current == null || !channelOf(current.url).equals(channel)) return;
        var old = TwitchSession.chat();
        if (old != null && old.channel().equals(channel)) return;
        TwitchChat next = new TwitchChat();
        next.connect(channel, user, token);
        TwitchSession.setChat(next);
        if (!token.isBlank()) TwitchEmotes.load(channel, token);
    }

    TwitchBrowserScreen(Screen parent, Store store, String url) {
        super(Component.literal("Twitch"));
        this.parent = parent;
        this.store = store;
        this.url = url;
        if (current != null) current.dispose();
        current = this;
        connectChat(store, channelOf(url));
    }

    private void updateBounds() {
        // Gleiche Größe wie das normale Handy
        boolean wide = store.get("phone.orientation").equals("landscape");
        phoneW = wide ? 260 : 168;
        phoneH = wide ? 168 : Math.min(260, height - 8);
        phoneX = Controls.place(width, phoneW, Controls.offset(store, "phone.dx"));
        phoneY = Controls.place(height, phoneH, Controls.offset(store, "phone.dy"));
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
        visible = true;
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
        graphics.text(font, typing ? "Tippen" : "Laufen", phoneX + 50, phoneY + phoneH - 12, typing ? 0xFFFFD60A : 0xFF7CE38B);
        graphics.text(font, "Zurück", phoneX + 96, phoneY + phoneH - 12, 0xFFFFFFFF);
        graphics.text(font, "Web", phoneX + phoneW - 30, phoneY + 6, 0xFFDDDDDD);

        if (textureView != null) {
            blit(graphics, textureView, viewX, viewY, viewX + viewW, viewY + viewH);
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
                    graphics.text(font, font.plainSubstrByWidth(lines.get(n), phoneW - 12), phoneX + 6, row += 11, chat.colorForLine(lines.get(n)));
            }
        }
        graphics.fill(phoneX + phoneW / 2 - 25, phoneY + phoneH - 6, phoneX + phoneW / 2 + 25, phoneY + phoneH - 3, 0xFFAAAAAA);
    }

    private static void blit(GuiGraphicsExtractor graphics, GpuTextureView view, int x0, int y0, int x1, int y1) {
        graphics.guiRenderState.addGuiElement(new BlitRenderState(
            GuiPipeline.TEXTURED,
            TextureSetup.singleTexture(view, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)),
            new Matrix3x2f(graphics.pose()),
            x0, y0, x1, y1,
            0.0F, 1.0F, 0.0F, 1.0F,
            0xFFFFFFFF, graphics.scissorStack.peek()));
    }

    private static int miniX, miniY, miniW, miniH, grabX, grabY;
    private static long miniSeen;
    private static boolean miniDrag;

    /** Video-Overlay. Bei offenem Menü oder Chat mit der Maus verschiebbar. */
    static void renderMini(GuiGraphicsExtractor graphics) {
        TwitchBrowserScreen web = current;
        if (web == null || web.visible || web.store.get("pip").equals("false") || !NoRiskModule.enabled(web.store)) return;
        MCEFBrowser b = web.browser;
        GpuTextureView view = b == null ? null : b.getTextureView();
        if (view == null || web.viewW <= 0) return;
        var mc = Minecraft.getInstance();
        var window = mc.getWindow();
        var chat = web.store.get("pip.chat").equals("false") || channelOf(web.url).isEmpty() ? null : TwitchSession.chat();
        int w = miniWidth(web.store);
        int h = w * web.viewH / web.viewW;
        int total = h + (chat == null ? 0 : 56);
        int freeX = Math.max(1, window.getGuiScaledWidth() - w - 4), freeY = Math.max(1, window.getGuiScaledHeight() - total - 4);
        if (miniDrag) {
            int nx = (int) (mc.mouseHandler.xpos() * window.getGuiScaledWidth() / window.getScreenWidth()) - grabX;
            int ny = (int) (mc.mouseHandler.ypos() * window.getGuiScaledHeight() / window.getScreenHeight()) - grabY;
            web.store.set("pip.x", String.valueOf(Math.max(0, Math.min(1000, (nx - 2) * 1000 / freeX))));
            web.store.set("pip.y", String.valueOf(Math.max(0, Math.min(1000, (ny - 2) * 1000 / freeY))));
        }
        int corner = SettingsScreen.pick(web.store, "pip.corner", 4);
        int x, y;
        if (web.store.get("pip.x").isEmpty()) {
            x = corner == 0 || corner == 2 ? window.getGuiScaledWidth() - w - 6 : 6;
            y = corner < 2 ? 6 : Math.max(6, window.getGuiScaledHeight() - total - 50);
        } else {
            x = 2 + freeX * Controls.offset(web.store, "pip.x") / 1000;
            y = 2 + freeY * Controls.offset(web.store, "pip.y") / 1000;
        }
        miniX = x; miniY = y; miniW = w; miniH = total; miniSeen = System.currentTimeMillis();
        graphics.fill(x - 2, y - 2, x + w + 2, y + total + 2, 0xB0101014);
        blit(graphics, view, x, y, x + w, y + h);
        if (chat != null) {
            var lines = chat.lines();
            int row = y + h + 2;
            for (int n = Math.max(0, lines.size() - 5); n < lines.size(); n++, row += 11)
                graphics.text(mc.font, mc.font.plainSubstrByWidth(lines.get(n), w - 4), x + 2, row, chat.colorForLine(lines.get(n)));
        }
    }

    static int miniWidth(Store store) {
        int w = Controls.offset(store, "pip.w");
        return w == 0 ? 140 : Math.max(80, Math.min(260, w));
    }

    private static boolean onMini(double mx, double my) {
        return current != null && System.currentTimeMillis() - miniSeen < 200
            && mx >= miniX && mx < miniX + miniW && my >= miniY && my < miniY + miniH;
    }

    /** Linksklick zieht das Overlay, Rechtsklick öffnet es wieder im Handy. */
    static boolean miniPressed(double mx, double my, int button) {
        if (!onMini(mx, my)) return false;
        if (button == 1) {
            Minecraft.getInstance().gui.setScreen(current);
        } else {
            miniDrag = true;
            grabX = (int) mx - miniX;
            grabY = (int) my - miniY;
        }
        return true;
    }

    static boolean miniReleased() {
        boolean was = miniDrag;
        miniDrag = false;
        return was;
    }

    static boolean miniScrolled(double mx, double my, double amount) {
        if (!onMini(mx, my) || amount == 0) return false;
        current.store.set("pip.w", String.valueOf(Math.max(80, Math.min(260, miniWidth(current.store) + (amount > 0 ? 10 : -10)))));
        return true;
    }

    /** Außerhalb einer Welt soll nichts unsichtbar weiterspielen. */
    static void tickMini(Minecraft mc) {
        if (current != null && !current.visible && mc.player == null) {
            current.dispose();
            Phone.remember(null);
        }
    }

    private void dispose() {
        closed = true;
        MCEFBrowser b = browser;
        browser = null;
        if (b != null) b.close();
        if (current == this) current = null;
    }

    /** GUI-Einheiten in echte Bildschirmpixel, sonst ist der Stream unscharf. */
    private int px(double gui) { return (int) (gui * Math.min(Phone.lowGraphics(store) ? 1 : 3, Minecraft.getInstance().getWindow().getGuiScale())); }

    private boolean insideDisplay(double mx, double my) {
        return mx >= viewX && mx < viewX + viewW && my >= viewY && my < viewY + viewH;
    }

    private MouseButtonEvent localEvent(MouseButtonEvent event) {
        return new MouseButtonEvent(px(event.x() - viewX), px(event.y() - viewY), event.buttonInfo());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        boolean onPhone = event.x() >= phoneX - 4 && event.x() < phoneX + phoneW + 4
            && event.y() >= phoneY - 5 && event.y() < phoneY + phoneH + 5;
        // oberer Rand oder Rechtsklick: Handy verschieben
        if (onPhone && (event.y() < phoneY + 15 || event.button() == 1)) {
            moving = true;
            dragX = event.x() - phoneX;
            dragY = event.y() - phoneY;
            return true;
        }
        if (event.y() >= phoneY + phoneH - 14 && event.x() >= phoneX && event.x() < phoneX + phoneW) {
            if (event.x() >= phoneX + phoneW - 40) {
                store.set("phone.orientation", store.get("phone.orientation").equals("landscape") ? "portrait" : "landscape");
                updateBounds();
                if (browser != null) browser.resize(px(viewW), px(viewH));
            } else if (event.x() >= phoneX + 92 && event.x() < phoneX + 134) {
                Screen back = parent;
                dispose();
                minecraft.gui.setScreen(back);
            } else if (event.x() >= phoneX + 45 && event.x() < phoneX + 92) typing = !typing;
            else if (event.x() < phoneX + 45) Blaze3D.openUri(java.net.URI.create(url.startsWith("data:")
                ? "https://www.twitch.tv/" + channelOf(url) : url));
            return true;
        }
        MCEFBrowser current = browser;
        if (current != null && insideDisplay(event.x(), event.y())) current.onMouseClicked(localEvent(event), doubleClick);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (moving) { moving = false; return true; }
        MCEFBrowser current = browser;
        if (current != null && insideDisplay(event.x(), event.y())) current.onMouseReleased(localEvent(event));
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (!moving) return super.mouseDragged(event, dx, dy);
        store.set("phone.dx", String.valueOf((int) (event.x() - dragX) - (width - phoneW) / 2));
        store.set("phone.dy", String.valueOf((int) (event.y() - dragY) - (height - phoneH) / 2));
        updateBounds();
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

    /** ESC steckt nur das Handy weg, die Seite bleibt offen. */
    @Override
    public void onClose() {
        minecraft.gui.setScreen(null);
    }

    @Override
    public void removed() {
        visible = false;
        Phone.remember(this);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (super.keyPressed(event)) return true;
        if (!typing) {
            if (Controls.move(event, true)) return true;
            if (Controls.rotate.matches(event)) {
                store.set("phone.orientation", store.get("phone.orientation").equals("landscape") ? "portrait" : "landscape");
                init();
                return true;
            }
        }
        MCEFBrowser current = browser;
        if (current != null) current.onKeyPressed(event);
        return true;
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (Controls.move(event, false) && !typing) return true;
        MCEFBrowser current = browser;
        if (current != null) current.onKeyReleased(event);
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (!typing) return true;
        MCEFBrowser current = browser;
        if (current != null) current.onCharTyped(event);
        return true;
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
