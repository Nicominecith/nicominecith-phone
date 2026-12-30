package de.nicominecith.phone;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Drag the live preview to place the Twitch panel, with size and opacity controls. */
final class OverlayEditorScreen extends Screen {
    private final Store store = new Store(FabricLoader.getInstance().getConfigDir());
    private String layout;
    private boolean dragging;
    private double grabX, grabY;
    private int panelX, panelY, panelW, panelH;

    OverlayEditorScreen() {
        super(Component.literal("Twitch-Overlay bearbeiten"));
        layout = TwitchOverlay.mode().equals("overlay") ? "overlay" : "hologram";
        TwitchOverlay.setEditing(true);
    }

    @Override
    protected void init() {
        int center = width / 2;
        button("Modus: " + label(), center - 85, height - 94, 170, 20, () -> {
            layout = layout.equals("hologram") ? "overlay" : "hologram";
            TwitchOverlay.setMode(layout);
            rebuildWidgets();
        });
        button("Größe −", center - 85, height - 69, 78, 20, () -> TwitchOverlay.adjustScale(layout, -10));
        button("Größe +", center + 7, height - 69, 78, 20, () -> TwitchOverlay.adjustScale(layout, 10));
        button("Deckkraft −", center - 85, height - 44, 78, 20, () -> TwitchOverlay.adjustOpacity(layout, -10));
        button("Deckkraft +", center + 7, height - 44, 78, 20, () -> TwitchOverlay.adjustOpacity(layout, 10));
        button("Zurücksetzen", center - 85, height - 19, 78, 18, () -> {
            TwitchOverlay.setPosition(layout, layout.equals("hologram") ? 0.56 : 0.77, layout.equals("hologram") ? 0.48 : 0.02);
            TwitchOverlay.adjustScale(layout, 100 - TwitchOverlay.scale(layout));
            TwitchOverlay.adjustOpacity(layout, 82 - TwitchOverlay.opacity(layout));
        });
        button("Fertig", center + 7, height - 19, 78, 18, () -> minecraft.gui.setScreen(AppScreen.pull(store, false, "Einstellungen")));
        button("×", width - 34, 12, 22, 18, () -> minecraft.gui.setScreen(AppScreen.pull(store, false, "Einstellungen")));
    }

    private void button(String text, int x, int y, int w, int h, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(text), b -> action.run()).bounds(x, y, w, h).build());
    }

    private String label() { return layout.equals("hologram") ? "Hologramm" : "Overlay"; }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        graphics.fill(0, 0, width, height, 0xA8000000);
        graphics.centeredText(font, "Twitch-Chat platzieren", width / 2, 22, 0xFFFFFFFF);
        graphics.centeredText(font, "Karte mit gedrückter Maustaste ziehen", width / 2, 40, 0xFFDDDDDD);
        panelW = TwitchOverlay.panelWidth(layout);
        panelH = TwitchOverlay.panelHeight(layout);
        panelX = (int) ((width - panelW) * TwitchOverlay.position(layout, "x"));
        panelY = (int) ((height - panelH) * TwitchOverlay.position(layout, "y"));
        TwitchOverlay.drawCard(graphics, panelX, panelY, layout, true);
        graphics.centeredText(font, "Größe " + TwitchOverlay.scale(layout) + "%   Deckkraft " + TwitchOverlay.opacity(layout) + "%",
            width / 2, height - 113, 0xFFFFFFFF);
        super.extractRenderState(graphics);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) return true;
        if (event.x() >= panelX && event.x() <= panelX + panelW && event.y() >= panelY && event.y() <= panelY + panelH) {
            dragging = true;
            grabX = event.x() - panelX;
            grabY = event.y() - panelY;
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (!dragging) return super.mouseDragged(event, dx, dy);
        int maxX = Math.max(1, width - panelW), maxY = Math.max(1, height - panelH);
        int left = (int) Math.max(0, Math.min(maxX, event.x() - grabX));
        int top = (int) Math.max(0, Math.min(maxY, event.y() - grabY));
        TwitchOverlay.setPosition(layout, left / (double) maxX, top / (double) maxY);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragging) { dragging = false; return true; }
        return super.mouseReleased(event);
    }

    @Override public boolean isPauseScreen() { return false; }
    @Override public void removed() { TwitchOverlay.setEditing(false); }
}
