# Twitch-Integration

Die Phone-App verwendet Chatty-Funktionen als native Minecraft-Oberfläche:

- Twitch-Chat mit Display-Namen und Chatfarben
- BTTV- und 7TV-Kataloge für globale und kanalbezogene Emote-Codes
- Emote-Auswahl zum Einfügen in eine Twitch-Nachricht
- Ingame-Suche nach Twitch-Kanälen
- Kanalprofile mit Live-Status, Kategorie, Streamtitel und Zuschauerzahl
- Kanalwechsel vom Profil zurück in den Twitch-Chat

Chatty selbst ist eine Swing-Desktop-App und wird nicht in Minecraft eingebettet. Die Emote-Auswahl setzt Codes in Nachrichten ein; der aktuelle Minecraft-Chat rendert die Emote-Bilder noch nicht als Grafiken. Twitch-Seiten, Streams, Clips und VODs werden durch MCEF Modern innerhalb des Minecraft-Fensters gezeigt. Der externe Browser wird nur für die Device-Code-Anmeldung geöffnet. MCEF Modern ist eine zusätzliche Fabric-Mod und lädt beim ersten Start plattformpassende Chromium-Dateien.

Die gelieferte Twitch-Java-API stammt aus 2021 und sendet bei ihren Helix-Anfragen keinen `Client-ID`-Header. Sie kann deshalb Twitch-Helix nicht zuverlässig ansprechen. Die Mod implementiert die benötigte Helix-Nutzerabfrage mit der Twitch-Client-ID und dem lokalen OAuth-Token selbst.

Es wurden keine Java-Quelldateien oder Assets aus Chatty oder Twitch-Java-API übernommen. Verwendet wurden die im Chatty-Projekt beschriebenen Chat-/Emote-Funktionen und die im Twitch-Java-API-Projekt dargestellte Helix-Nutzerabfrage.
