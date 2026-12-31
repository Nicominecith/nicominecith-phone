package de.nicominecith.phone;

import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

/** Live-Kanäle, denen man folgt, und die eigenen Follower. */
final class FollowsScreen extends PanelScreen {
    private boolean followers, loading, loaded;
    private List<TwitchApi.Channel> list = List.of();
    private String notice = "";
    private int request;

    FollowsScreen(Store store, Screen parent) { super(store, parent, "Follows"); }

    @Override
    protected void init() {
        layout();
        if (!loaded) load();
    }

    private void load() {
        loaded = true;
        scroll = 0;
        list = List.of();
        if (!TwitchOAuth.loggedIn(store)) { notice = "Nicht angemeldet"; loaded = false; return; }
        if (TwitchOAuth.working()) { notice = "Anmeldung läuft, gleich neu laden"; loaded = false; return; }
        int mine = ++request;
        boolean wantFollowers = followers;
        loading = true;
        notice = "Lädt ...";
        TwitchOAuth.withValidToken(store, (user, token) -> {
            if (token.isBlank()) {
                minecraft.execute(() -> { if (mine == request) { loading = false; notice = "Bitte neu anmelden"; } });
                return;
            }
            (wantFollowers ? TwitchApi.followers(token) : TwitchApi.liveStreams(token))
                .whenComplete((result, error) -> minecraft.execute(() -> {
                    if (mine != request) return;
                    loading = false;
                    if (error != null) { notice = TwitchApi.explain(error); Sounds.error(store); return; }
                    list = result;
                    notice = result.isEmpty() ? (wantFollowers ? "Noch keine Follower" : "Gerade ist niemand live") : "";
                    if (!result.isEmpty() && !wantFollowers) Sounds.live(store);
                }));
        });
    }

    private void tab(boolean value) { followers = value; load(); }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g) {
        frame(g, followers ? "Meine Follower" : "Ich folge · Live", 0xFF772CE8);
        pill(g, "<", x + 4, y + 13, 16, 0x60000000, () -> minecraft.gui.setScreen(parent));
        pill(g, "Live", x + 6, y + 35, 50, followers ? 0xFF2A2E3F : 0xFF9146FF, () -> tab(false));
        pill(g, "Follower", x + 60, y + 35, 58, followers ? 0xFF9146FF : 0xFF2A2E3F, () -> tab(true));
        pill(g, "Neu", x + 122, y + 35, 44, 0xFF2A2E3F, this::load);
        int top = y + 56, bottom = y + h - 26;
        maxScroll = Math.max(0, list.size() * ROW - (bottom - top));
        scroll = Math.min(scroll, maxScroll);
        if (!notice.isEmpty()) {
            int line = top + 20;
            for (String part : notice.split("\n")) {
                g.centeredText(font, font.plainSubstrByWidth(part, W - 8), x + W / 2, line, 0xFFB8BCC8);
                line += 11;
            }
        }
        g.enableScissor(x, top, x + W, bottom);
        for (int i = 0; i < list.size(); i++) {
            var c = list.get(i);
            int ry = top + i * ROW - scroll;
            if (ry + ROW <= top || ry >= bottom) continue;
            card(g, x + 4, ry, W - 8, ROW - 3, 0xFF1F2230);
            avatar(g, c.name(), x + 8, ry + 2);
            g.text(font, font.plainSubstrByWidth(c.name(), 90), x + 31, ry + 3, 0xFFFFFFFF);
            g.text(font, font.plainSubstrByWidth(c.live() ? c.game() : "Follower", W - 42), x + 31, ry + 13, 0xFF9AA0AE);
            if (c.live()) {
                String viewers = "● " + c.viewers();
                g.text(font, viewers, x + W - 8 - font.width(viewers), ry + 3, 0xFFFF5C5C);
                int from = Math.max(ry, top), to = Math.min(ry + ROW - 3, bottom);
                hit(x + 4, from, W - 8, to - from, () -> {
                    store.set("twitch.channel", c.login());
                    minecraft.gui.setScreen(new TwitchBrowserScreen(this, store, TwitchBrowserScreen.live(c.login())));
                });
            }
        }
        g.disableScissor();
        if (!TwitchOAuth.loggedIn(store) || notice.startsWith("Neue Rechte"))
            pill(g, TwitchOAuth.working() ? "Warte auf Browser ..." : "Mit Twitch anmelden", x + 14, y + h - 22, W - 28, 0xFF9146FF, () -> {
                if (TwitchOAuth.loggedIn(store)) TwitchOAuth.logout(store);
                TwitchOAuth.login(store);
                loaded = false;
                notice = "Code im Browser bestätigen,\ndann auf \"Neu\" tippen";
            });
        String status = TwitchOAuth.working() ? TwitchOAuth.status() : "";
        if (!status.isEmpty()) g.centeredText(font, font.plainSubstrByWidth(status.replace("Browser öffnen und ", ""), W - 8), x + W / 2, bottom - 10, 0xFFFFD60A);
        super.extractRenderState(g);
    }
}
