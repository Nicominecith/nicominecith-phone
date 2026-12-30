package de.nicominecith.phone;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

public class PhoneMod implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        var category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("nicophone", "main"));
        var open = key("open", InputConstants.P, category);
        var twitch = key("twitch", InputConstants.O, category);
        var store = key("store", InputConstants.J, category);
        var calc = key("calc", InputConstants.H, category);
        var messages = key("messages", InputConstants.N, category);
        var data = new Store(FabricLoader.getInstance().getConfigDir());
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (open.consumeClick()) mc.gui.setScreen(AppScreen.pull(data, true, ""));
            while (store.consumeClick()) mc.gui.setScreen(AppScreen.pull(data, false, "Store"));
            while (calc.consumeClick()) mc.gui.setScreen(AppScreen.pull(data, false, "Rechner"));
            while (twitch.consumeClick()) mc.gui.setScreen(new PhoneScreen(PhoneScreen.Page.TWITCH));
            while (messages.consumeClick()) mc.gui.setScreen(new PhoneScreen(PhoneScreen.Page.MESSAGES));
        });
    }

    private static KeyMapping key(String name, int code, KeyMapping.Category category) {
        return KeyMappingHelper.registerKeyMapping(new KeyMapping("key.nicophone." + name, code, category));
    }
}
