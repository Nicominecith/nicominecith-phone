# 📱 Nicominecith Phone 1.5.0

Ein Handy für Minecraft im Blockstil. Rein clientseitig: Auf dem Server muss nichts installiert sein.

## Download
Nimm die JAR, deren Name auf deine Minecraft-Version endet:

| Minecraft | Datei | Java |
|---|---|---|
| 1.21.10 / 1.21.11 | `...+1.21.10.jar` / `...+1.21.11.jar` | 21 |
| 26.1.2 / 26.2 / 26.3 / 26.4 | `...+<Version>.jar` | 25 |

## Installation
1. Fabric Loader (mindestens 0.20.1) für deine Version installieren.
2. Fabric API und die JAR in den `mods`-Ordner legen.
3. Optional: Mod Menu, um Beschreibung und Icon zu sehen.

## Steuerung (änderbar unter Optionen → Steuerung)
| Taste | Funktion |
|---|---|
| P | Handy aus der Tasche holen |
| J | Playcraft Store |
| H | Rechner |
| O | Twitch |
| N | Nachrichten |
| Esc | Handy wegstecken |
| Pfeiltasten | Block Runner, Snake, 2048 |

## Voreinstellungen
| Einstellung | Standard |
|---|---|
| Sperrbildschirm | beim Öffnen mit P |
| Wallpaper | blauer Farbverlauf |
| Installierte Apps | Store, Telefon, Nachrichten, Notizen, Rechner, Uhr, Kalender, Wetter, Kompass, Twitch, Wallpaper |
| Im Store | 10 Spiele, Nether-Rechner, Wegpunkte, Werkzeug-Anzeige |
| Download-Dauer | 5 Sekunden (nur Animation, es wird nichts aus dem Internet geladen) |
| Twitch | nur lesen, bis ein Login eingetragen ist |

## Einrichten
Alles liegt unter `config/nicophone/`.

- **Eigene Wallpaper:** PNG oder JPG in den Ordner `wallpapers` legen, dann in der App *Wallpaper* auswählen.
- **Twitch schreiben:** in `phone.properties` die Zeilen `twitch.user=deinname` und `twitch.token=...` eintragen (Rechte `chat:read`, `chat:edit`). Den Token niemals weitergeben.

## Gut zu wissen
- Die Telefon-App überträgt keine Stimme. Sie bittet per `/msg` um einen Anruf.
- „Stream ▶“ öffnet den Stream im Browser.
- Wetter zeigt nur den aktuellen Zustand, keine Vorhersage.
- Prüfe vor dem Spielen die Regeln deines Servers. Eine Garantie gegen Bans gibt es nicht.
