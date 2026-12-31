package de.nicominecith.phone;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public class PhoneMod implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        var category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("nicophone", "main"));
        // Keep one shortcut so Minecraft's built-in key bindings cannot overlap.
        var open = key("open", InputConstants.KEY_K, category);
        var rotate = key("rotate", InputConstants.KEY_R, category);
        Controls.open = open;
        Controls.rotate = rotate;
        var data = new Store(FabricLoader.getInstance().getConfigDir());
        AutoUpdater.check(data);
        HugoTools.register(data);
        // Nur Servermeldungen, damit niemand per Chat eine Zahlung vortäuschen kann
        net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) { Hugo.onMessage(data, message.getString()); Chats.receive(data, message.getString()); }
        });
        ClientReceiveMessageEvents.CHAT.register((message, signedMessage, sender, chatType, time) -> {
            if (sender == null || message == null) return;
            PhoneNotifications.add(sender.name(), message.getString());
            Chats.receive(data, message.getString());
            var player = net.minecraft.client.Minecraft.getInstance().player;
            if (player != null && !sender.name().equals(player.getGameProfile().name())) Sounds.notify(data);
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("nicophone", "mini_video"),
                TwitchBrowserScreen::renderMini);
        // Overlay verschieben, solange ein Menü oder der Chat offen ist
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            ScreenMouseEvents.allowMouseClick(screen).register((s, event) ->
                    !TwitchBrowserScreen.miniPressed(event.x(), event.y(), event.button()));
            ScreenMouseEvents.allowMouseRelease(screen).register((s, event) -> !TwitchBrowserScreen.miniReleased());
            ScreenMouseEvents.allowMouseDrag(screen).register((s, event, dx, dy) ->
                    !TwitchBrowserScreen.miniDragged(event.x(), event.y()));
            ScreenMouseEvents.allowMouseScroll(screen).register((s, mx, my, horizontal, vertical) ->
                    !TwitchBrowserScreen.miniScrolled(mx, my, vertical));
            ScreenEvents.remove(screen).register(s -> TwitchBrowserScreen.miniReleased());
        });
        // Erst im ersten Tick anmelden, dann ist der NoRisk Client fertig geladen
        boolean[] noRiskDone = {false};
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!noRiskDone[0]) { noRiskDone[0] = true; NoRiskModule.register(data); }
            if (NoRiskModule.consumeOpenRequest()) mc.gui.setScreen(new SettingsScreen(data, null));
            TwitchBrowserScreen.tickMini(mc);
            Alarm.tick(data);
            Extras.tick(mc);
            Hugo.tick(data);
            PhoneScreen.tickPhoto(mc);
            while (open.consumeClick()) if (!PhoneScreen.snap() && NoRiskModule.enabled(data)) Phone.open(mc, data);
            while (rotate.consumeClick()) {
                if (!PhoneScreen.rotateCurrent())
                    data.set("phone.orientation", data.get("phone.orientation").equals("landscape") ? "portrait" : "landscape");
            }
        });
    }

    private static KeyMapping key(String name, int code, KeyMapping.Category category) {
        return KeyMappingHelper.registerKeyMapping(new KeyMapping("key.nicophone." + name, code, category));
    }
}
