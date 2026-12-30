package de.nicominecith.phone;

/** Merkt sich den verbundenen Chat, solange das Spiel läuft. */
final class TwitchSession {
    private static volatile TwitchChat chat;
    private TwitchSession() {}
    static TwitchChat chat() { return chat; }
    static void setChat(TwitchChat value) {
        if (chat != null && chat != value) chat.close();
        chat = value;
    }
}
