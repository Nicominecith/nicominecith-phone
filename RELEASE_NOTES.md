# Nicominecith Phone 1.12.0

## Twitch-Chat-Erweiterungen

- Twitch-Nachrichten zeigen den Display-Namen und die vom Sender gewählte Chat-Farbe.
- BTTV- und 7TV-Emote-Kataloge werden für globale und kanalbezogene Emotes geladen.
- Ein Emote-Auswahlschirm fügt Emote-Codes direkt in die Nachricht ein. Die Codes werden im Minecraft-Chat aktuell als Text angezeigt.
- Twitch enthält eine Ingame-Suche und Kanalprofile mit Live-Status, Kategorie, Titel und Zuschauerzahl.
- Aus einem Profil lässt sich der Chat-Kanal wechseln, ohne Minecraft zu verlassen.
- Der Twitch-Chat bleibt im Telefon und im bearbeitbaren HUD-Overlay verfügbar.
- Hintergrund und Lizenzentscheidung zu den bereitgestellten Chatty- und Twitch-Java-API-Archiven stehen in `TWITCH-INTEGRATION.md`.

## Einstellungen

- Einstellungen sind in die Seiten Allgemein, Startbildschirm und Twitch aufgeteilt.
- Startbildschirm: App-Namen und Dock ein-/ausblenden, alphabetische Sortierung, Löschbestätigung.
- Twitch: Anzeigemodus, Overlay-Editor, Skalierung in 10%-Schritten und Deckkraft in 10%-Schritten.
- Bestehende Sperrbildschirm-, Animations-, Uhr-, Gehäuse-, Wallpaper- und Download-Optionen bleiben verfügbar.
- Taste R oder „Ausrichtung“ dreht das Handy zwischen Hoch- und Querformat.
- Der Dreh-Keybind erkennt den aktiven Telefonbildschirm ohne Minecraft-interne Screen-Felder.
- Twitch-Suche und Profile laufen im Minecraft-Telefon. Der externe Browser wird von der Twitch-App nur für den Device-Code-Login geöffnet.
- Twitch-Streams, Clips, VODs und Twitch-Webnavigation laufen über MCEF direkt in Minecraft, nicht in einem externen Browserfenster.
- MCEF Modern muss zusätzlich zur Phone-Mod installiert sein. Der MCEF-Erststart lädt die passenden Chromium-Dateien herunter.

## Twitch Login

- Twitch-Anmeldung läuft per Device Code im Browser. Der Mod verwendet die öffentliche Client-ID und enthält kein Client-Secret.
- Das Twitch-Konto autorisiert `chat:read` und `chat:edit`; Token und rotierender Refresh-Token werden lokal in `config/nicophone/phone.properties` gespeichert.
- Im Twitch-Bildschirm den Kanal eintragen und „Mit Twitch anmelden“ drücken. Den angezeigten Code im geöffneten Twitch-Browser bestätigen. Danach erneut „Chat verbinden“ drücken.

## Chat-Anzeige

- Die Twitch-Karte bleibt als kameragebundene schwebende Karte beim Laufen sichtbar.
- Im Twitch-Bildschirm mit „Ansicht“ oder in Einstellungen zwischen Hologramm, kompaktem Overlay und Aus umschalten.
- Für den Ingame-Twitch-Player muss MCEF Modern installiert sein.

## NoRisk Client

- Läuft als normale Fabric-Mod im NoRisk-Profil; es gibt keine NoRisk-exklusive API oder Client-Dateien.
- Im NoRisk Launcher ein Fabric-Profil mit passender Minecraft-Version auswählen und die Phone-JAR sowie Fabric API zu diesem Profil hinzufügen.
- Der Workflow baut getrennte JARs für 1.21.10, 1.21.11, 26.1.2, 26.2, 26.3 und 26.4.

## Updates

- Beim Start wird das neueste GitHub-Release für dieselbe Minecraft-Version geprüft und geladen.
- Das Update wird nach dem Beenden von Minecraft in die aktive Mod-JAR installiert.
- Der Release-Build muss im Repository `Nicominecith/nicominecith-phone` auf `main` veröffentlicht sein.

## Steuerung

K öffnet das Telefon. Unter Optionen → Steuerung kannst du K ändern. Die übrigen Apps haben keine separaten Mod-Tasten.

Wallpaper: PNG/JPG nach `config/nicophone/wallpapers` kopieren.

## Bedienung und Symbole

- Twitch-Overlay in Einstellungen über „Chat Overlay bearbeiten“ direkt im Spiel ziehen; Größe und Deckkraft lassen sich dort ändern.
- App-Icon etwa eine halbe Sekunde gedrückt halten, um App-Info zu öffnen. Installierte Store-Apps lassen sich dort öffnen oder löschen; System-Apps bleiben installiert.
- Laufende Store-Downloads haben jetzt „Abbrechen“; „Downloads zurücksetzen“ beendet ebenfalls alle laufenden Downloads.
- Die App-Kacheln verwenden eigene Pixel-Icons ohne zusätzliche Buchstaben-Überlagerung.
- Paint bietet ein Pixel-Leinwand, Farbauswahl und PNG-Speichern unter `config/nicophone/paint.png`.
- Kamera bietet einen Sucher und speichert Fotos im Minecraft-Screenshot-Ordner.
- Text speichert lokale Textzeilen im Telefon.
- Tetris ist als weiteres herunterladbares Spiel im Store verfügbar.
- R dreht den aktuell geöffneten Telefonbildschirm; ein späterer Druck kann keinen alten App-Bildschirm mehr umstellen.
# UI- und Stabilitätsupdate

- Twitch-Webseiten werden im Handy-Display angezeigt; der separate Twitch-Chat-HUD verschwindet während das Handy geöffnet ist.
- Wische auf dem Handy von oben nach unten für Minecraft-Chatmeldungen und aktuelle Twitch-Livestreams.
- Die Nachrichten-App kann die Spielerliste der aktuellen Welt filtern und Empfänger direkt auswählen.
- App-Logos, Download-Anzeige und UI-Klicksound wurden überarbeitet.
- Versionsadapter bleiben für 1.21.10, 1.21.11 und 26.1.2 getrennt.

