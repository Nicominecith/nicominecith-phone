package de.nicominecith.phone;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.dimaskama.mcef.api.MCEFApi;
import net.dimaskama.mcef.api.MCEFBrowser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2f;

/** Twitch web experience rendered inside Minecraft through the MCEF Modern API. */
final class TwitchBrowserScreen extends Screen {
    private final Screen parent;
    private final String url;
    private volatile MCEFBrowser browser;
    private volatile String status = "Twitch wird im Minecraft-Fenster geladen ...";
    private boolean closed;
    private boolean initializing;

    TwitchBrowserScreen(Screen parent, String url) {
        super(Component.literal("Twitch"));
        this.parent = parent;
        this.url = url;
    }

    @Override
    protected void init() {
        MCEFBrowser current = browser;
        if (current != null) { current.resize(width, height); return; }
        if (initializing) return;
        initializing = true;
        MCEFApi.getInstanceFuture().whenComplete((api, error) -> Minecraft.getInstance().execute(() -> {
            initializing = false;
            if (closed) return;
            if (error != null) {
                status = "MCEF konnte nicht gestartet werden. Prüfe, ob MCEF Modern installiert ist.";
                return;
            }
            try {
                MCEFBrowser created = api.createBrowser(url, false);
                created.resize(width, height);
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
        MCEFBrowser current = browser;
        GpuTextureView textureView = current == null ? null : current.getTextureView();
        if (textureView != null) {
            graphics.guiRenderState.addGuiElement(new BlitRenderState(
                RenderPipelines.GUI_TEXTURED,
                TextureSetup.singleTexture(textureView,
                    RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)),
                new Matrix3x2f(graphics.pose()),
                0, 0, width, height,
                0.0F, 1.0F, 0.0F, 1.0F,
                0xFFFFFFFF, graphics.scissorStack.peek()));
        } else {
            graphics.fill(0, 0, width, height, 0xFF111116);
            graphics.centeredText(font, status, width / 2, height / 2, 0xFFFFFFFF);
            if (status.isBlank()) graphics.centeredText(font, "Twitch wird geladen ...", width / 2, height / 2, 0xFFFFFFFF);
        }
        if (current != null) graphics.requestCursor(current.getCursorType());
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
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        MCEFBrowser current = browser;
        if (current != null) current.onMouseClicked(event, doubleClick);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        MCEFBrowser current = browser;
        if (current != null) current.onMouseReleased(event);
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        MCEFBrowser current = browser;
        if (current != null) current.onMouseScrolled((int) mouseX, (int) mouseY, verticalAmount);
        return true;
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        MCEFBrowser current = browser;
        if (current != null) current.onMouseMoved((int) mouseX, (int) mouseY);
        super.mouseMoved(mouseX, mouseY);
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
