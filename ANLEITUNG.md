# Create: Zuglichter (Minecraft 1.21.1, NeoForge, Create 6.0.x)

## Bauen (einmalig, Windows)
1. **Java 21 (JDK)** installieren: https://adoptium.net (Temurin 21, bei der Installation "JAVA_HOME setzen" aktivieren)
2. ZIP **vollständig entpacken**
3. `BAUEN.bat` doppelklicken. Beim ersten Mal wird viel heruntergeladen, das kann mehrere Minuten dauern.
4. `build/libs/zuglichter-1.6.0.jar` zusammen mit **Create** in den `mods`-Ordner legen.

Linux/macOS: `chmod +x gradlew && ./gradlew build`

Alternative ohne Java auf dem PC: den Inhalt des Ordners (inklusive `.github`) in ein GitHub-Repository
hochladen. Unter "Actions" > "Mod bauen" gibt es danach die Datei `zuglichter-jar` zum Herunterladen.

Auf einem Server muss die Mod auf Server UND Client installiert sein.

## Blöcke (Kreativ-Tab "Zuglichter")
| Block | Funktion | Rezept |
|---|---|---|
| Frontscheinwerfer (2x) | weißes Licht, beleuchtet die Strecke, kann Lichtgruß | Eisenklumpen oben, unten und links, Fackel Mitte, Glasscheibe rechts |
| Schlusslicht (2x) | rotes Licht | wie oben, mit Redstone-Fackel |
| Wechsellicht (1x) | fährt der Zug in Lampenrichtung: weiß, sonst rot | Frontscheinwerfer + Schlusslicht (formlos) |

## Benutzen
1. Lampe an eine Blockseite deines Zuges setzen (sie zeigt von der angeklickten Seite weg).
2. Mit **Super Glue** verkleben: Die Klebe-Auswahl muss die Lampe UND den Block dahinter einschließen.
3. Zug wie gewohnt an der Zugstation zusammenbauen.

| Taste | Wirkung |
|---|---|
| **Ö** | Zuglicht an/aus (ganzer Zug) |
| **H** | Lichtgruß: Fernlicht blinkt 3x, danach wieder wie vorher |

Ändern: Optionen > Steuerung > Tastenbelegung > "Zuglichter".
L ginge auch, ist aber in Minecraft schon mit den Fortschritten belegt.

Die Tasten wirken auf den Zug, in dem du sitzt. Sitzt du nicht, dann auf den Zug direkt neben dir,
sonst auf den Zug, den du anschaust (bis 48 Blöcke).
Eine noch nicht montierte Lampe schaltest du per Rechtsklick mit leerer Hand.

## Neu in 1.1.0
| Block | Funktion | Rezept (formlos) |
|---|---|---|
| Blinker | orange, blinkt; seitlich links und rechts der Wagenmitte anbringen | Schlusslicht + oranger Farbstoff |
| Bremslicht | leuchtet automatisch, wenn der Zug bremst | Schlusslicht + Redstone |

| Taste | Wirkung |
|---|---|
| Pfeil links / rechts | Blinker (nochmal drücken = aus) |
| Pfeil unten | Warnblinker |
| G | Tramklingel |
| K | Free Cam an/aus |
| J | Free Cam: nächsten Zug verfolgen |
| N | Free Cam: weiche Kamera |
| Pfeiltasten, Bild auf / Bild ab | Free Cam bewegen (ab 1.3.5) |
| Mausrad / Sprint + Mausrad | Tempo / Zoom |

Blinker links/rechts gilt in Fahrtrichtung. Steht der Zug, gilt deine Blickrichtung entlang des Zuges.
Free Cam: Die Oberfläche wird ausgeblendet (F1 blendet sie wieder ein). Am besten vorher hinsetzen oder neben
die Gleise stellen. Sie reicht nur so weit wie die geladenen Chunks um deine Figur. Bei Schaden endet sie.
Auf fremden Servern nur in Kreativ, Zuschauer oder als Operator.
Beim Aktualisieren die alte Jar löschen; auf Servern brauchen Server und Spieler dieselbe Version.

## Neu in 1.3.0
| Taste | Wirkung |
|---|---|
| V (halten) | Horn tief |
| B (halten) | Horn hoch (länger als 10 Sekunden hupt es nicht) |
| R | Abfahrtssignal |
| I | Innenbeleuchtung |
| U | Zug-Menü |

Im Zug-Menü wählst du pro Zug: Horn tief, Horn hoch (je 4 Arten), Abfahrtssignal (4 Arten), Lautstärke und
ob das Signal automatisch beim Anfahren kommt (nach mindestens 3 Sekunden Halt, nur bei Zügen mit Teilen
dieser Mod). "Anhören" spielt den Sound nur für dich. Die Auswahl wird mit der Welt gespeichert.
Baust du den Zug an der Station auseinander und neu zusammen, ist er für Create ein neuer Zug und die
Auswahl beginnt wieder beim Standard.

Neuer Block: Innenbeleuchtung (Frontscheinwerfer + Glasscheibe, formlos). Am besten an die Wagendecke.
Alle Sounds sind selbst erzeugt (tools_sounds.py).

## Neu in 1.6.0: Türanimation
- Türen öffnen und schließen jetzt **animiert** (5 Schritte, ca. 0,6 Sekunden), auch am fahrenden Zug.
- Der Flügel bleibt sichtbar: er fährt erst nach außen und gleitet dann an der Außenwand zur Seite (S-Bahn/Straßenbahn: zwei Flügel auseinander, Pendeltür: schwingt auf).
- **Außen ist die Seite, in die du beim Setzen geschaut hast.** Falsch herum? Tür abbauen und aus der anderen Richtung setzen.
- Offen kann man hindurchgehen; zum Schließen per Rechtsklick den schmalen Streifen an der Außenseite anklicken oder **X** drücken.

## Neu in 1.5.9: bessere Türen
- Alle Türen sind jetzt **2 Blöcke hoch** (setzt man wie eine normale Tür, der obere Teil kommt automatisch).
- **Echtes Fenster**: man sieht durch die Tür nach draußen. Fensterrahmen mit hellem Rand und farbigem Innenrand, Türknopf, Sockelleiste.
- Neu: **Zugtür dunkel (Vorlage)** nach deinem Bild (dunkler Körper, helle Umrandung, blauer Fensterrand). Rezept: Eisentür + schwarzer Farbstoff.
- Beim Test: Türen aus 1.5.8 bestehen nur aus einem Block und bekommen keine obere Hälfte; neu setzen.

## Neu in 1.5.8: Zugtüren
| Block | Öffnung | Rezept (formlos) |
|---|---|---|
| ICE 4 Tür (BR 412) | ein Flügel gleitet zur Seite | Eisentür + weißer Farbstoff |
| Straßenbahn-Tür | zwei Flügel gleiten auseinander | Eisentür + gelber Farbstoff |
| S-Bahn-Tür | zwei Flügel gleiten auseinander | Eisentür + roter Farbstoff |
| Regionalzug-Tür | ein Flügel gleitet zur Seite | Eisentür + blauer Farbstoff |
| Pendeltür (Doppelstock) | Flügel schwingt nach außen | Eisentür + grüner Farbstoff |
Die Tür ist seit 1.5.9 2 Blöcke hoch.
Sie schaut so, wie du beim Setzen blickst. Rechtsklick öffnet/schließt. Offen kann man hindurchgehen, zu ist sie fest.
- **X**: alle Türen des Zuges öffnen/schließen (Zug wählen wie bei den Lichtern).
- **Türautomatik** (Standard AN): öffnet alle Türen, sobald der Zug an einem Bahnhof hält, und schließt sie beim Anfahren. **Y** schaltet sie für diesen Zug ab (gilt bis zum Neustart).
- Die Automatik öffnet beide Seiten, nicht nur die Bahnsteigseite.
- Mit Super Glue am Zug befestigen.

### Test-Checkliste (1.5.8)
- Tür im Zug: öffnet X sie, kann man durchlaufen, schließt sie wieder?
- Öffnen die Türen beim Halt am Bahnhof und schließen beim Losfahren?

## Neu in 1.5.7: Lichtsätze ICE 4 und BR 146
Gleiche Funktion wie die Standard-Lampen (Licht-Taste, Lichtgruß, Wechsellicht, Innenlicht), nur anderes Aussehen.
| Block | Aussehen | Rezept (formlos) |
|---|---|---|
| ICE 4 Frontlicht | zwei schmale LED-Leisten | Frontscheinwerfer + Eisenbarren |
| ICE 4 Schlusslicht | rote LED-Leisten | Schlusslicht + Eisenbarren |
| ICE 4 Wechsellicht | vorn weiß, hinten rot (Triebkopf an beiden Enden) | ICE-4-Front + ICE-4-Schluss |
| ICE 4 Innenleiste | lange LED-Leiste für den Fahrgastraum | Innenbeleuchtung + Eisenbarren |
| BR 146 Frontlicht | breites Gehäuse, drei weiße Leuchten im Dreieck | Frontscheinwerfer + Eisenbarren |
| BR 146 Schlusslicht | drei rote Leuchten | Schlusslicht + Eisenbarren |
| BR 146 Wechsellicht | vorn weiß, hinten rot | BR-146-Front + BR-146-Schluss |
Auch hier mit Super Glue an den Zug kleben.

## Neu in 1.5.6
- **Abfahrtstafel**: Rezept = Ankunftstafel + Uhr (formlos). Gleiche Einstellung wie die Ankunftstafel (Ziel = Bahnhofsname).
  Wartende Bahnen zeigen "Einsteigen" in Grün, kommende "gleich" / "in 2 Min".
- **Uhrzeit** oben rechts in beiden Tafeln (Minecraft-Tag: 6:00 Uhr = Sonnenaufgang).
- Überschrift zeigt jetzt Titel und Bahnhofsname zusammen.

## Neu in 1.5.5

### Ankunftstafel
Rezept (formlos): Eisenbarren + Glasscheibe + Glowstonestaub + Redstone.
Die Tafel zeigt bis zu 3 Bahnen mit Linie, Ziel und Zeit ("fährt ein", "40 Sek", "3 Min", "hält").
Linie und Ziel nimmt sie von der Zielanzeige am Zug, sonst vom Zugnamen. Es zählen Züge mit Fahrplan-Ziel
(Create-Bahnhof) und Züge, die an einem Bahnhof stehen.
Einstellen mit dem Anzeigen-Werkzeug (Rechtsklick): "Linie" = Überschrift, **"Ziel" = Name des Create-Bahnhofs**
(genau wie im Bahnhofsblock, leer = alle Bahnhöfe), Farben, Breite 1-6.
Wer im Zug sitzt, sieht oben "Nächster Halt: ...".
Die Zeit ist eine Schätzung aus Entfernung und Tempo.

### Test-Checkliste (1.5.5)
- Bahnhofsname in der Tafel eintragen, Zug mit Fahrplan losschicken: erscheint er, läuft der Countdown, steht "hält"?
- Zug mit Zielanzeige: stehen Linie und Ziel in der Tafel?
- "Nächster Halt" erscheint beim Einsteigen und nach jedem Halt?

## Neu in 1.5.0

### Zielanzeige
| Gegenstand | Rezept (formlos) |
|---|---|
| Zielanzeige | Eisenbarren + Glasscheibe + Glowstonestaub |
| Anzeigen-Werkzeug | Eisenbarren + Redstone + gelber Farbstoff |

1. Anzeige seitlich oder vorne an die Bahn setzen, mit Super Glue verkleben.
2. Mit dem Werkzeug in der Hand rechtsklicken, auch am fahrenden Zug. Oder U > "Zielanzeigen bearbeiten".
3. Linie, Ziel, Zusatzzeile, Farben (auch Hex-Code), Breite 1-6 Blöcke, Effekt (Normal, Blinken, Wechsel).
   "Ganzer Zug" ändert alle Anzeigen der Bahn auf einmal. Lange Texte werden Lauftext.
Die Tafel ragt über den Block hinaus (mittig). Direkt daneben sollte nichts davor stehen.
Vorlagen liegen in config/zuglichter/anzeige_vorlagen.json.
Mit Schematics kopierte Anzeigen teilen sich ihren Inhalt mit dem Original.

### Free Cam
Die Figur bleibt jetzt mit WASD steuerbar (auch am Führerstand). Die Maus dreht Kamera und Figur,
WASD läuft deshalb in Blickrichtung der Kamera (bei Anvisieren/Kamerafahrt in Blickrichtung der Figur).
| Taste | Wirkung |
|---|---|
| , | Kamerapunkt setzen |
| . | Kamerafahrt starten/stoppen (Tempo: Mausrad) |
| Rücktaste | alle Punkte löschen |
| O | nächsten Zug anvisieren |

### Test-Checkliste (1.5.0)
- Anzeige zeigt "12 Gohlis-Nord", Schrift nicht gespiegelt, auch auf allen vier Seiten
- Werkzeug öffnet den Editor in der Welt und am fahrenden Zug
- Inhalt bleibt nach Neuladen der Welt, auf dem Zug und nach dem Auseinanderbauen
- Free Cam: WASD bewegt die Figur, Pfeile die Kamera; K beendet sauber

## Neu in 1.3.5: Eigene Sounds
1. Im Spiel U drücken (an einem Zug) und "Ordner öffnen". Ordner: `config/zuglichter/sounds/` in der Instanz.
2. `.ogg`-Dateien (OGG Vorbis) in `horn_tief`, `horn_hoch`, `abfahrt` oder `klingel` legen.
3. "Neu laden" drücken, dann den Sound mit ★ auswählen.

- MP3/WAV zuerst z. B. mit Audacity als OGG Vorbis exportieren, am besten Mono.
  Stereo wird markiert und ist unabhängig von der Entfernung gleich laut.
- Horn-Sounds laufen in Schleife, solange die Taste gehalten wird (höchstens 10 Sekunden).
- Mehrspieler: Dateien werden nicht übertragen. Jeder braucht dieselbe Datei mit demselben Namen,
  sonst hört er den Standard.
- Nutze nur Sounds, die du verwenden darfst, besonders in Videos.

## Free-Cam-Tasten
Pfeiltasten bewegen, Bild auf/ab geht hoch und runter. Alles änderbar unter
Optionen > Steuerung > Tastenbelegung > "Zuglichter: Free Cam" (z. B. hoch = Leertaste).
Solange die Free Cam an ist, lösen die Pfeile keine Blinker aus.

## Test-Checkliste (1.3.5)
- Eigene OGG-Datei erscheint nach "Neu laden" und ist im Spiel hörbar
- Pfeile steuern die Free Cam; ohne Free Cam blinken sie wie vorher

## Test-Checkliste (1.3.0)
- V und B hupen, solange die Taste gehalten wird, und hören beim Loslassen auf
- U öffnet das Menü, die Auswahl bleibt nach dem Neuladen der Welt erhalten
- Signal beim Anfahren kommt genau einmal

## Test-Checkliste (1.1.0)
- Blinker links/rechts auf der richtigen Seite, auch rückwärts
- Bremslicht geht beim Anhalten an und wieder aus
- Free Cam: Figur bleibt stehen, K stellt alles wieder her

## Test-Checkliste
1. Spiel startet mit Create + Zuglichter
2. Lampen im Kreativ-Tab, richtig herum platzierbar
3. Mit Super Glue: Lampe fährt mit. Ohne: bleibt stehen
4. Ö schaltet alle Waggons, H blinkt
5. Wechsellicht ändert beim Rückwärtsfahren die Farbe
6. Nachts: Strecke vor dem Zug wird hell, keine Lichter bleiben zurück
7. Welt neu laden: Schaltzustand bleibt erhalten

## Grenzen
- Das Umgebungslicht entsteht durch unsichtbare, kurzlebige Lichtblöcke. Bei sehr schnellen Zügen
  hinkt es leicht nach. Mit Shadern kann es anders aussehen.
- Waggons in nicht geladenen Chunks (sehr lange Züge) werden beim Schalten nicht erreicht.
