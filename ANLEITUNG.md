# Schienenwelt – Deutsche Züge (NeoForge 1.21.1)

Fahrbare deutsche Züge auf **ganz normalen Minecraft-Schienen** – ohne Create, ohne andere Mods.
Jeder Wagen läuft mit zwei Drehgestellen auf dem Gleis, dadurch fahren auch 300 Meter lange Züge
sauber durch Kurven, über Rampen und Weichen.

## Installation

1. NeoForge **21.1.200 oder neuer** für Minecraft 1.21.1 installieren.
2. `schienenwelt-1.0.0.jar` in den Ordner `mods` legen.
3. Spiel starten – im Kreativinventar gibt es den Reiter **„Schienenwelt – Deutsche Züge“**.

Die Mod verträgt sich mit deiner Zuglichter-Mod (beide können gleichzeitig installiert sein).

## Die Züge

| Zug | Wagen | Höchstgeschwindigkeit | Besonderheit |
|---|---|---|---|
| BR 612 RegioSwinger | 2 oder 4 (Doppeltraktion) | 160 km/h | Dieselsound |
| ICE 4 (BR 412) | 4–13 | 250 km/h | langer Bug, Stromabnehmer |
| Talent 2 (BR 1442) | 3–6 | 160 km/h | S-Bahn |
| Regio-Shuttle RS1 (BR 650) | 1–3 | 120 km/h | Führerstand an jedem Ende |
| BR 146 + Doppelstockwagen | 2–7 | 160 km/h | Lok vorne, Steuerwagen hinten (Wendezug) |
| Straßenbahn NGT | 3–5 Teile | 70 km/h | Niederflur, Gelenkwagen |

Jeder Zug hat 3 Lackierungen (im Zug-Menü wählbar).

## Zug aufgleisen

- **Rechtsklick auf eine Schiene** mit dem Zug-Item: Die Zugspitze steht an der angeklickten Schiene und
  zeigt in deine Blickrichtung, der Rest des Zuges steht auf dem Gleis hinter dem Klickpunkt.
- **Schleichen + Rechtsklick in die Luft**: Wagenzahl ändern (beim RS1: Lackierung).
- Das Gleis muss lang genug sein (ein 7-teiliger ICE braucht ca. 180 Blöcke).
- Tipp: Parallele Gleise mit **mindestens 4 Blöcken Abstand** bauen – die Züge sind maßstabsgetreu (1 Block = 1 m).

## Einsteigen und fahren

- **Rechtsklick vorne in den Zug** (Bereich des Führerstands) → Führerstand.
  **Rechtsklick weiter hinten** → Sitzplatz für Fahrgäste. Schleichen = aussteigen.
- Wenn ein Lokführer im Zug sitzt, kommen andere nur bei **offenen Türen** hinein.

### Tasten im Führerstand (alle in den Steuerungs-Einstellungen änderbar)

| Taste | Funktion |
|---|---|
| **R** | Fahrtrichtung: 0 → Vorwärts → Rückwärts |
| **W / S** | Fahrhebel hoch / runter (Fahren bzw. Bremsen) |
| **Leertaste** | Schnellbremse |
| **O** | Türen auf/zu (nur im Stand; mit Türschließ-Piepen) |
| **I** | Spitzenlicht an/aus |
| **H / B** | Horn tief / hoch (gedrückt halten) |
| **G** | AFB (Tempomat) – danach stellen W/S die Zielgeschwindigkeit |
| **V** | Sifa bestätigen |
| **M** | Zug-Menü (Linie, Ziel, Lackierung, Sifa, Zugbeeinflussung, Ansagen) |

Mit offenen Türen gibt es keine Zugkraft (Traktionssperre) – wie in echt.

### Führerstandsanzeige

Unten rechts: Geschwindigkeit, Tachoband mit Markierungen (rot = Höchstgeschwindigkeit,
gelb = erlaubte Geschwindigkeit der Bremskurve, lila = AFB-Ziel), Fahrhebel, Richtung,
Meldeleuchten (TÜR, LICHT, SIFA, LZB, AFB), Zielgeschwindigkeit mit Entfernung und nächster Halt.

### Sicherheitssysteme

- **Zugbeeinflussung (LZB-Bremskurve):** Vor einem Halt zeigenden Signal, einer niedrigeren
  Geschwindigkeitstafel oder dem Gleisende wird eine Bremskurve berechnet. Wer zu schnell ist,
  bekommt erst einen Warnton, dann eine **Zwangsbremsung**. Überfährt man ein rotes Signal: Zwangsbremsung.
- **Sifa:** Spätestens alle 30 Sekunden Fahrt eine Taste drücken (V, W, S), sonst Warnton und danach Zwangsbremsung.
- Beides kann im Zug-Menü ausgeschaltet werden.

## Streckenblöcke

| Block | Benutzung |
|---|---|
| **Ks-Signal** | Neben das Gleis stellen, **Gesicht zum ankommenden Zug**. Rechtsklick: Halt ↔ Fahrt. Redstone-Strom schaltet auf Fahrt. |
| **Geschwindigkeitstafel (Lf 7)** | Neben das Gleis, Gesicht zum Zug. Rechtsklick +10 km/h, Schleichen + Rechtsklick −10 km/h. Wie beim Vorbild zeigt die Tafel km/h geteilt durch 10 (8 = 80 km/h). |
| **Bahnhofsschild** | Neben den Bahnsteig stellen, Rechtsklick → Name eingeben. Züge kündigen den Halt an („Nächster Halt: …“ mit Gong) und zeigen ihn auf der Anzeige. |
| **Prellbock** | Deko für das Gleisende (Züge halten am Gleisende ohnehin). |

Signale und Tafeln wirken, wenn sie **höchstens 2 Blöcke neben dem Gleis** stehen.
Weichen: Normale Minecraft-Kurvenschienen mit Hebel/Redstone umstellen – die Züge folgen der aktuellen Lage.

## Fahrgäste

Fahrgäste sehen oben Linie, Ziel, Geschwindigkeit und den nächsten Halt. Bei Annäherung an ein
Bahnhofsschild kommt eine große Ansage mit Gong; ist der Bahnhof das Ziel des Zuges, heißt es
„Endstation. Bitte alle aussteigen.“ Die Türen öffnen auf der Bahnsteigseite.

## Zug entfernen

**Schleichen + Linksklick** auf den Zug. Im Überlebensmodus bekommst du das Item zurück.

## Selbst bauen

`BAUEN.bat` doppelklicken (Windows) – die fertige Mod liegt danach in `build\libs`.
Die Sounds und Texturen werden mit `tools_sounds.py` und `tools_ressourcen.py` erzeugt.
