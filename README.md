<p align="center"><img src="src/main/resources/create_escalators_logo.png" width="160" alt="Create: Escalators"></p>

# Create: Escalators

**Deutsch** · [English below](#english)

Funktionierende Rolltreppen und Laufbänder für [Create](https://www.curseforge.com/minecraft/mc-mods/create) 6 auf Forge 1.20.1 – gebaut für Multiplayer-Server.

## Inhalt
- **Bauformen:** Rolltreppe (45°), flache Rolltreppe und schräges Laufband (1 Block hoch auf 2 Blöcke), Laufband, Kammplatten-Podest. Alles lässt sich in einer Strecke kombinieren.
- **Gestaltung:** Edelstahl, Andesit, Messing, Kupfer · Glas-Balustrade (Glasscheibe) · Handlauf färben (Farbstoff) · Beleuchtung (Glowstone-Staub) · Balustraden einzeln umschalten (Schraubenschlüssel)
- **Antrieb:** läuft mit Create-Rotation, Drehrichtung = Fahrtrichtung · Dauerbetrieb oder Automatik (Schraubenschlüssel) · Redstone = Not-Halt · Comparator zählt die Mitfahrenden · Items am Ende wandern in Inventare
- **Zubehör:** Fahrtrichtungsanzeige (grüner Pfeil / Verbotszeichen) · Rolltreppen-Planer baut die ganze Strecke auf einmal
- **Ponder-Anleitungen** zu allem (W-Taste)

## Aufbau in Kürze
1. Rolltreppen-Antrieb setzen – Blickrichtung = Richtung der Strecke
2. Darüber das untere Podest, dann die Rolltreppen, oben wieder ein Podest (oder alles mit dem Planer)
3. Welle seitlich an den Antrieb

## Warum servertauglich?
- Genau eine Block-Entity pro Rolltreppe (der Antrieb); Segmente sind normale Blöcke
- Spieler werden auf ihrem eigenen Client bewegt → kein Rubber-Banding, keine eigenen Netzwerkpakete
- Eine einzige Entity-Abfrage pro Tick und Antrieb, nur wenn er läuft
- Die Strecke wird nur einmal pro Sekunde geprüft (einstellbar), die Stufen-Animation ist rein clientseitig

Einstellungen: `serverconfig/create_escalators-server.toml` (Länge, Höchstgeschwindigkeit, Stress, Mobs/Items, Prüfintervall).

## Bauen
```
./gradlew build
```
Die fertige Datei liegt in `build/libs/`. Automatische Tests: `./gradlew runGameTestServer`.

---

## English

Working escalators and moving walkways for [Create](https://www.curseforge.com/minecraft/mc-mods/create) 6 on Forge 1.20.1 – built for multiplayer servers.

- **Shapes:** escalator (45°), gentle escalator and inclined walkway (half slope), moving walkway, comb plate landing – freely combinable in one line
- **Styling:** steel, andesite, brass, copper · glass balustrades (glass pane) · dyeable handrails · lighting (glowstone dust) · toggle balustrades with a wrench
- **Drive:** powered by Create rotation · continuous or automatic mode · redstone emergency stop · comparator counts riders · items are handed into inventories at the end
- **Extras:** Direction Indicator · Escalator Planner builds a whole line at once · Ponder scenes for everything

**Server friendly:** one block entity per escalator, players are moved client-side (no rubber-banding, no custom packets), a single entity query per running drive and tick.

Inspired by Create: Escalated. License: MIT.
