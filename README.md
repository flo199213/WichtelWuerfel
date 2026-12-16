# Wichtel Würfel

Android-App, die das Würfeln bei einem **Wichtelspiel** übernimmt: Sie sagt an, wer dran ist, würfelt, liest das Ergebnis vor und merkt sich heimlich, welches Geschenk wem gehört. Damit sorgt sie dafür, dass am Ende **niemand sein eigenes Geschenk auspackt oder wieder mit nach Hause nimmt**.

- Das Spiel läuft komplett **offline**; Internet wird nur für die **optionale Update-Prüfung** genutzt
- **Keine Drittanbieter-Bibliotheken**, auch kein AndroidX: nur Android-Framework + Java
- Läuft ab **Android 5.0 (API 21)** bis Android 16 (target/compile SDK 36)
- Gebaut **ohne Android Studio** über `build.bat` (Windows)

> Diese README ist so geschrieben, dass eine künftige KI (oder ein Mensch) ohne Vorwissen weiterentwickeln kann.
> Sie beschreibt Anforderungen, Spielregeln, Architektur, Datenformate, Build, Prüfwerkzeuge, Versionen und bekannte Stolperfallen.

---

## Inhalt

1. [Schnellstart](#1-schnellstart)
2. [Repository-Struktur](#2-repository-struktur)
3. [Ursprüngliche Anforderungen](#3-ursprüngliche-anforderungen)
4. [Spielregeln, wie die App sie umsetzt](#4-spielregeln-wie-die-app-sie-umsetzt)
5. [Bildschirme & Funktionen](#5-bildschirme--funktionen)
6. [Architektur & Code](#6-architektur--code)
7. [Datenmodell & Speicherung](#7-datenmodell--speicherung)
8. [Würfel-Wahrscheinlichkeiten](#8-würfel-wahrscheinlichkeiten)
9. [Ton: Sprachausgabe, Melodien, Soundeffekte](#9-ton-sprachausgabe-melodien-soundeffekte)
10. [Design-System](#10-design-system)
11. [Build & Installation](#11-build--installation)
12. [Prüfen ohne Android SDK](#12-prüfen-ohne-android-sdk)
13. [Versionen & Releases](#13-versionen--releases)
14. [Bekannte Stolperfallen & Entscheidungen](#14-bekannte-stolperfallen--entscheidungen)
15. [Arbeitsweise & Konventionen für Weiterentwicklung](#15-arbeitsweise--konventionen-für-weiterentwicklung)
16. [Dokumentation (docs/)](#16-dokumentation-docs)

---

## 1. Schnellstart

| Ziel | Vorgehen |
|---|---|
| App installieren | Neueste APK aus den [GitHub-Releases](../../releases) aufs Handy laden und öffnen („Unbekannte Quellen“ erlauben). Danach aktualisiert sich die App selbst (Abfrage beim Start) |
| Neue Version veröffentlichen | `versionName`/`versionCode` in `app/build.gradle.kts` erhöhen, optional `.github/release-notes/vX.Y.Z.md`, pushen → **GitHub Actions baut und veröffentlicht automatisch** |
| Lokal bauen (Windows, optional) | `build.bat` doppelklicken → `WichtelWuerfel.apk` liegt im Projektordner |
| Absturz analysieren | `absturz-log.bat` (Handy per USB, USB-Debugging an) oder Absturzbericht in der App |
| Code prüfen ohne SDK | `tools/stubcheck/check.sh` und `tools/sim/run.sh` (Linux/macOS/WSL, JDK 11+, Python 3) |
| So funktioniert's (Video) | `docs/Erklaervideo/Wichtel_Wuerfel_Erklaervideo.mp4` |

---

## 2. Repository-Struktur

```
.
├── app/
│   ├── build.gradle.kts              App-Modul (namespace de.wichtelwuerfel.app, minSdk 21, target/compile 36, Java 8)
│   ├── proguard-rules.pro
│   └── src/main/
│       ├── AndroidManifest.xml       INTERNET (nur Update-Prüfung), REQUEST_INSTALL_PACKAGES (Selbst-Update), <queries> für TTS
│       ├── assets/fonts/             Archivo Black, Comic Relief Bold, Anton, Poppins Medium/Bold (+ OFL-Lizenzen)
│       ├── java/de/wichtelwuerfel/app/   gesamter Quellcode (siehe Kapitel 6)
│       └── res/                      Layouts, Vektor-Icons, Shapes, Mipmaps (App-Icon), Strings (deutsch), Themes
├── design/                           Quell-SVGs des App-Icons (Wichtel im GTA-VI-/Vice-City-Stil)
├── builds/                           alle bisher gebauten APKs, benannt nach Version (Quelle der Release-Assets)
├── docs/                             Erklärvideo (+ Quellcode), Sounds, Anleitungen
├── .github/                          workflows/build-release.yml (baut + veröffentlicht), workflows/releases.yml (Archiv v1.0–v1.10), release-notes/
├── tools/
│   ├── stubcheck/                    Kompilier-Check ohne Android SDK (Android-Stubs + R.java-Generator)
│   └── sim/                          Simulationen der Spiellogik (tausende Zufallsspiele)
├── gradle/wrapper/                   Gradle-Wrapper 8.13
├── build.gradle.kts / settings.gradle.kts / gradle.properties
├── gradlew / gradlew.bat
├── build.bat                         Ein-Klick-Build für Windows (lädt JDK 17 + Android SDK automatisch)
└── absturz-log.bat                   liest Absturzbericht + Logcat per adb vom Handy
```

Nicht im Repo (per `.gitignore`): `local.properties` (SDK-Pfad), APKs außerhalb von `builds/`, Build-Ordner, `absturz-log.txt` (enthält Gerätedaten).

---

## 3. Ursprüngliche Anforderungen

Zusammenfassung der Vorgaben des Auftraggebers. Sie gelten weiter, solange nichts anderes gewünscht wird.

**Allgemein**
- App-Name „Wichtel Würfel“. Icon: kleiner Wichtel im GTA-VI-Stil. Das Design darf **nichts mit Weihnachten** zu tun haben, deshalb türkise statt roter Mütze, Sonnenbrille und Vice-City-Sonnenuntergang.
- Maximal kompatibel mit allen Android-Versionen und zukunftssicher.
- Alle Seiten sind **statisch Vollbild und scrollen nicht**. Wird Inhalt zu groß, scrollt **der Inhalt selbst** (eine Liste in einer Karte) oder es gibt eine Unterseite.
- Design: verspielt, freundlich, Flat-Cards mit weichen Schatten, geschwungene Bereiche, abgerundete Kacheln, verspielte Displayschriften, Vorschaukarten für Schriftarten, kompakte Icons, Haupt-Aktionsbuttons unten.
- **Keine Drittanbieter-Bibliotheken.** Für den Betrieb darf **keine Internetverbindung nötig** sein. Später ergänzt: eine *optionale* Update-Prüfung gegen die GitHub-Releases (v1.11.0), absturzsicher ohne Internet.
- Bildschirm bleibt im laufenden Spiel wach. Der Zustand wird **nach jeder Aktion gespeichert**.

**Spielprinzip:** Spieler werden in Sitzreihenfolge angelegt. Jeder wählt eine **geheime Farbe** seines Geschenks aus einer Liste gut unterscheidbarer Farben, jede mit einer Nummer in der Mitte. Diese Zuordnung darf im normalen Spielablauf **nie** sichtbar werden.

**Startseite:** Spielname als editierbare Überschrift (nur über den Stift), „Spieler hinzufügen“, scrollbare Spielerliste mit lustigen Avataren, unten „Spiel starten/fortsetzen“, oben rechts Drucken und Zahnrad.

**Drucken:** Anzahl Spieler abfragen, PDF mit **8 rechteckigen Farbkacheln pro Seite**, Druckdialog öffnen.

**Einstellungen (Zahnrad):** Liste aller Spiele mit direkt editierbarem Namen. Tippen auf die Karte lädt das Spiel. Icons in der Reihenfolge **Log, Löschen, Admin (Zahnrad)**. Der Admin-Bereich ist passwortgeschützt und zeigt bzw. bearbeitet, vor wem welches Geschenk liegt, ob es ausgepackt ist und wem es gehört (verdeckt bis zum Antippen).

**Im Spiel:** Oben steht, wer dran ist. Darunter die Farbkacheln, dann das Ergebnis als Text für eine einstellbare Zeit, laut vorgelesen in einstellbarem Tempo. Danach ist der nächste Spieler dran.

---

## 4. Spielregeln, wie die App sie umsetzt

Die Logik steckt vollständig in `GameEngine.java` und ist ohne Android testbar (siehe `tools/sim`).

### Sitzordnung & Richtungen
- Die Spielerliste ist die Sitzreihenfolge **im Uhrzeigersinn**. Der Nächste in der Liste ist der **linke Nachbar** und ist als Nächstes dran.
- „Nach links“: jedes Geschenk wandert zum **nächsten** Spieler der Liste (`Collections.rotate(giftAt, 1)`).
- „Nach rechts“: zum **vorherigen** Spieler (`rotate(-1)`).
- Rechter Nachbar = vorheriger Listenplatz, linker Nachbar = nächster Listenplatz.

### Phasen (`Game.phase`)
| Phase | Bedeutung |
|---|---|
| `SETUP` | nicht gestartet; Spieler können hinzugefügt, umsortiert, gelöscht werden |
| `TURN` | Spieler am Zug tippt die Kachel des Geschenks vor sich (oder „Kein Geschenk“) → es wird gewürfelt |
| `SWAP` | nach einer 1: Auswahl, gegen welches Geschenk getauscht wurde (oder „Nicht getauscht“) |
| `PICK` | nach einer 6 in der Verteilrunde: Auswahl, welches Pool-Geschenk genommen wurde (wer schon eins hat: „Eigenes behalten“ möglich) |
| `RESULT` | Ergebnis wird angezeigt bzw. vorgelesen; danach `TURN` des nächsten Spielers |
| `FINISHED` | Spielende |

### Ablauf
1. **Start:** Alle Geschenke liegen im **Pool**, alle Plätze sind „Unbekannt“ (`giftAt[i] = Game.NONE = -1`). So weiß niemand, wem welches Geschenk gehört.
2. **Verteilrunde** (solange der Pool nicht leer ist):
   - Wer laut App kein Geschenk hat, tippt die Kachel **„Kein Geschenk“** (`GiftTileView.NO_GIFT = 0`). Diese Kachel gibt es nur in der Verteilrunde.
   - Die **6** bedeutet hier „Du darfst dir ein Geschenk aus dem Pool aussuchen“ (Phase `PICK`). Wer schon eins hat, darf es gegen eins aus dem Pool **tauschen** oder es behalten.
   - **Ausgepackt wird erst, wenn alle Geschenke verteilt sind.** Das wird einmal angesagt: „Damit sind alle Geschenke verteilt – ab jetzt heißt die 6: auspacken!“
3. **Augenzahlen:**

   | Zahl | Aktion |
   |---|---|
   | 1 | Tausch gegen ein beliebiges Geschenk **auf dem Tisch** (wer selbst keins hat, nimmt sich eins; der andere steht dann ohne da). „Nicht getauscht“ ist möglich. |
   | 2 | „Geschenk mit [rechter Nachbar] tauschen“ |
   | 3 | „Geschenk mit [linker Nachbar] tauschen“ |
   | 4 | Alle Geschenke eins nach links |
   | 5 | Alle Geschenke eins nach rechts |
   | 6 | Verteilrunde: Pool-Auswahl. Danach: **Auspacken** |

   Leere Plätze („Unbekannt“) wandern bei Rotation und Nachbartausch mit.
4. **6 ist ausgeschlossen** (nach der Verteilrunde), wenn das Geschenk vor dem Spieler **sein eigenes** oder **schon ausgepackt** ist.
5. **Abgleich mit dem Tisch:** Tippt jemand eine andere Kachel, als laut App vor ihm liegt, fragt die App nach („Wirklich sicher?“). Bei Bestätigung passt `takeOrSync()` den gespeicherten Stand an (Tausch der beiden Geschenke bzw. Pool). Die laut App erwartete Kachel leuchtet gold, bei gelb- oder orangetönigen Kacheln violett.
6. **Letztes Geschenk ausgepackt, aber jemand hat noch sein eigenes:** Einmalige Ansage „… Das war das letzte Geschenk! Aber noch hat nicht jeder ein fremdes Geschenk vor sich – das Spiel geht weiter!“. Ab dann ist der Würfel **gesteuert** (`steeredAction()`): Eine Tiefensuche über die nächsten 3–5 Züge wählt das Ergebnis, das am schnellsten dazu führt, dass jeder ein fremdes Geschenk hat. Feste Ergebnisse (2–5) haben Vorrang vor der 1, bei der man auf die Wahl des Spielers angewiesen ist.
7. **Ende:** alle Geschenke ausgepackt **und** niemand hat sein eigenes vor sich (`isOver()`). Ablauf am Ende:
   1. Aktionsansage („X würfelt die 5. Alle Geschenke nach rechts …“)
   2. 2 s Pause, damit die Geschenke weitergegeben werden können
   3. Gewinner-Melodie
   4. `Game.END_TEXT`

### Ansagen
- Normal: „Melanie würfelt die 3. Geschenk mit Kirill tauschen! Danach ist Kirill am Zug…“
- Nach einem Tausch wird nur gesagt, **gegen welches Geschenk** getauscht wurde und wer danach dran ist.
- Unter den Kacheln bleibt das **letzte Ergebnis in Kurzform** stehen (`Game.lastShort`).

### Geheimhaltung
- **Farbwahl (ab v1.11.0):** Die Farbkacheln werden gedruckt (genau eine pro Spieler), ausgeschnitten, umgedreht und gemischt. Jeder **zieht verdeckt** eine, klebt sie auf sein Geschenk und tippt beim Anlegen deren Farbe an.
  - Beim Anlegen werden **immer alle 24 Farben** gezeigt. Früher wurden vergebene Farben ausgeblendet; dadurch konnte schon der zweite Spieler erkennen, welche Farbe der erste hat.
  - Wird eine bereits vergebene Farbe gewählt (nur bei einem Versehen möglich), erscheint ein Hinweis, der nicht verrät, wem sie gehört.
- Besitzer sind nur im **Admin-Bereich** sichtbar: passwortgeschützt, verdeckt bis zum Antippen, `FLAG_SECURE` sperrt Screenshots.
- Das **Log** ist ohne Passwort einsehbar. Es enthält daher nur, was am Tisch ohnehin sichtbar ist, **nie Besitzer** und **nie den Grund**, warum eine 6 ausgeschlossen war (der würde den Besitzer verraten).
- Die **Debug-Anzeige** (Wahrscheinlichkeiten) kann Besitzer indirekt verraten („6: 0 %“). Sie ist deshalb nur per Admin-Passwort schaltbar.

---

## 5. Bildschirme & Funktionen

| Activity | Layout | Inhalt |
|---|---|---|
| `MainActivity` | `activity_main.xml` | Kopf mit Wellenverlauf (`WaveDrawable`), Spielname (nur über Stift editierbar), Drucken/Zahnrad, überlappende Karte „Spieler hinzufügen“, Spielerliste (umbenennen, nach oben schieben, löschen – nur vor Spielstart), Start/Fortsetzen. Zeigt zuerst den Absturzbericht, falls einer vorliegt |
| `AddPlayerActivity` | `activity_add_player.xml` | Name, Avatar (antippen = neu würfeln), geheime Farbwahl: **alle 24 Farben immer sichtbar** (verdeckt gezogene Kachel antippen) |
| `GameActivity` | `activity_game.xml` | Spiel: Kopf (Spieler, Zug/Pool/ausgepackt, **Spielzeit**, Lautsprecher an/aus), Panels Turn / Swap+Pick / Result / End. Kacheln über `TileGrid` (füllt die Fläche dynamisch). Bildschirm bleibt wach (`FLAG_KEEP_SCREEN_ON`). Intro-Melodie + Ansage beim Start/Fortsetzen |
| `PrintActivity` | `activity_print.xml` | Anzahl wählen, Vorschau, Druck über `TilePrintAdapter` (A4-PDF, 8 Kacheln/Seite, 2×4, mit Schnittlinien) |
| `SettingsActivity` | `activity_settings.xml`, `item_game.xml` | Spieleliste, Karte antippen = laden, Name direkt editierbar, Icons Log / Löschen / Admin |
| `OptionsActivity` | `activity_options.xml` | Anzeigedauer, Vorlesen an/aus + Tempo + Probe, Melodien/Soundeffekte an/aus + Anhören, Stimme (4 Varianten + Gerätestimmen), Würfelglück (Pool-6-Chance, Garantie-6, steigende Chance, Neulings-Bonus), Überschrift-Schrift (Vorschaukarten), Admin-Passwort, Debug-Schalter, **Updates** (beim Start prüfen an/aus, „Jetzt nach Updates suchen“, installierte Version) |
| `AdminEditActivity` | `activity_admin_edit.xml`, `item_admin_gift.xml` | wer am Zug ist; pro Geschenk: liegt vor (inkl. „Unbekannt (Pool)“), ausgepackt, gehört (verdeckt). Änderungen tauschen automatisch, damit die Zuordnung eindeutig bleibt. „Zurücksetzen“ = Spiel auf SETUP |
| `LogActivity` | `activity_log.xml` | Protokoll des Spiels, nach Tagen gruppiert |
| `CrashActivity` | programmatisch | Absturzbericht anzeigen, kopieren, teilen. Bewusst ohne eigene Layouts/Schriften, damit sie selbst nicht abstürzt |

Admin-Passwort: Wird beim ersten Öffnen des Admin-Bereichs festgelegt und als SHA-256 mit Salt gespeichert (5000 Runden).

---

## 6. Architektur & Code

Reines Java 8, rund 5.300 Zeilen, Paket `de.wichtelwuerfel.app`. Keine Fragmente, kein AndroidX: jede Seite ist eine eigene `Activity`.

| Datei | Aufgabe |
|---|---|
| `App.java` | `Application`: globaler `UncaughtExceptionHandler`, schreibt `files/crash.txt` |
| `Game.java`, `Player.java` | Datenmodell + JSON (de)serialisierung + `repair()` für inkonsistente Stände; `Game.log()` |
| `GameEngine.java` | **Alle Spielregeln**: start/reset, roll, swap, pick, Rotation, Nachbartausch, Wahrscheinlichkeiten, gesteuertes Endspiel, Garantie-6, Ansagetexte, Kurzformen, Log-Einträge |
| `Store.java` | Singleton: `games.json` (AtomicFile) + SharedPreferences (Einstellungen, Admin-Hash) |
| `GiftColors.java` | 24 Geschenkfarben mit Nummer und Name, Helligkeit, Textfarbe |
| `Ui.java` | Schriften (Assets), Edge-to-Edge, Systemleisten-Insets, rekursives Abschalten von `clipChildren` für Schatten |
| `Speaker.java` | TextToSpeech-Wrapper: deutsche Offline-Stimmen, Stimmen-Presets, Fertig-Callback per Utterance-ID |
| `Melody.java` | Synthetisierte Melodien/Effekte über `AudioTrack` (keine Audiodateien) |
| `Dialogs.java` | Bestätigung, Eingabe, Admin-Passwort-Abfrage |
| `GiftTileView` / `TileGrid` / `TileAdapter` | Geschenk-Kachel (Nummer, Name, ausgepackt-Haken, Pool-Schild, Leuchten, „Kein Geschenk“); `TileGrid` berechnet Spalten und Größe so, dass die Fläche bestmöglich gefüllt ist; `TileAdapter` für GridViews (Farbwahl, Druckvorschau) |
| `AvatarView` | prozedurale Monster-Avatare aus einem Seed (keine Bilddateien) |
| `DiceView` | gezeichneter Würfel mit Roll-Animation; **endet ohne Umspringen** auf dem gewürfelten Wert |
| `WaveDrawable`, `ConfettiView` | geschwungener Kopf-Verlauf, Konfetti am Spielende |
| `TilePrintAdapter` | `PrintDocumentAdapter` → `PrintedPdfDocument` |
| `UpdateChecker` | Optionale Update-Prüfung: `GET https://api.github.com/repos/flo199213/WichtelWuerfel/releases/latest` (Hintergrund-Thread, 6 s Timeout, jeder Fehler wird still ignoriert). Vergleicht `tag_name` mit dem installierten `versionName`, fragt nach (Aktualisieren / Später / Überspringen), lädt die erste `.apk` des Releases in den Cache und installiert sie über `PackageInstaller` (ohne FileProvider/AndroidX). Ab API 26 vorher die Erlaubnis „Apps aus dieser Quelle“ einholen |
| `InstallReceiver` | Ergebnis der Installations-Session: Bestätigungsdialog des Systems öffnen, Erfolg/Fehler melden (z. B. anderer Signaturschlüssel) |

**Typische Erweiterungspunkte**
- Neue Regel bzw. Augenzahl-Bedeutung: `GameEngine.roll()`, `actionText()`, `shortAction()`, `probabilities()`. Danach `tools/sim` anpassen und laufen lassen.
- Neue Einstellung: Getter/Setter in `Store`, dann UI in `OptionsActivity` (Helfer `addStepper()`, `addSwitch()`) und gegebenenfalls in `Store.rules()` übernehmen.
- Neue Seite: Activity + Layout + Manifest-Eintrag. Layout immer über `Ui.setup(this, R.layout.x)` setzen (Schriften, Insets, Schatten).

---

## 7. Datenmodell & Speicherung

**Datei:** `files/games.json`, atomar geschrieben, nach jeder Aktion.

```json
{ "version": 1, "games": [ {
  "id": "uuid", "name": "Wichtelrunde 1", "createdAt": 0, "updatedAt": 0,
  "players": [ { "id": "uuid", "name": "Anna", "color": 5, "avatar": 123456789 } ],
  "giftAt": [5, -1, 3],          // pro Sitzplatz: Farb-ID des Geschenks davor, -1 = unbekannt/Pool
  "unwrapped": [5],              // ausgepackte Geschenke (Farb-IDs)
  "unwrappedBy": ["uuid"],       // Spieler, die schon mal ausgepackt haben (Neulings-Bonus)
  "phase": "TURN", "current": 0, "lastPlayer": 2, "lastRoll": 4,
  "lastText": "…Ansage…", "lastShort": "Anna: 4 – alle Geschenke nach links",
  "swapGift": -1, "turns": 12, "playMillis": 754000, "noSix": 3,
  "log": [ { "t": 1700000000000, "m": "Text" } ]   // max. 20.000 Einträge
} ] }
```

- Der Besitzer eines Geschenks ergibt sich aus `players[i].color`. Eine eigene Besitzer-Tabelle gibt es nicht.
- `playMillis` zählt nur, solange `GameActivity` sichtbar ist, und stoppt beim Spielende.
- `noSix` zählt Würfe in Folge ohne 6, über alle Spieler hinweg (für die Garantie-6).

**SharedPreferences** (`wichtel_prefs`):

| Schlüssel | Typ / Standard | Bedeutung |
|---|---|---|
| `currentGame` | String | ID des geladenen Spiels |
| `resultSeconds` | int 7 | Anzeigedauer des Ergebnisses (2–60 s) |
| `speechOn`, `speechRate` | true, 1.0 | Vorlesen, Tempo 0,5–2,0 |
| `voicePreset` | `female` | `female` / `male` / `cute` / `mickey` |
| `voiceF`, `voiceM` | "" | gewählte Gerätestimme (leer = automatisch) |
| `melody` | true | Melodien **und** Soundeffekte |
| `font` | `archivo` | Überschrift-Schrift: `archivo` / `comic` / `anton` |
| `poolSix` | int 35 | 6-Chance in der Verteilrunde für Spieler **ohne** Geschenk (%) |
| `pityAfter` | int 10 | Garantie-6 nach N Würfen ohne 6 (0 = aus) |
| `boostOn`, `boostStart`, `boostInterval`, `boostStep` | true, 20, 5, 3 | steigende Auspack-6: ab X min alle Y min um Z Prozentpunkte, max. 50 % |
| `newbieOn`, `newbieFactor` | true, 1.10 | Faktor für Spieler, die noch nie ausgepackt haben |
| `debug` | false | Wahrscheinlichkeiten im Spielkopf (nur mit Admin-Passwort schaltbar) |
| `updateCheck` | true | beim Start nach Updates suchen |
| `skipUpdate` | "" | Release-Tag, das der Nutzer überspringen will |
| `adminSalt`, `adminHash` | – | Admin-Passwort (SHA-256, gesalzen) |

---

## 8. Würfel-Wahrscheinlichkeiten

Es gibt eine einzige Quelle der Wahrheit: `GameEngine.probabilities(game, seat, gift, rules)` liefert `double[7]` (Index 1–6). `roll()` zieht genau daraus, und die Debug-Anzeige zeigt dasselbe an.

Die Fälle werden in dieser Reihenfolge geprüft:
1. **Verteilrunde** (Pool nicht leer): Spieler **ohne** Geschenk haben P(6) = `poolSix`, alle anderen 1/6.
2. **Gesteuertes Endspiel** (alles ausgepackt, nicht vorbei): 100 % auf das Ergebnis der Tiefensuche.
3. **6 erlaubt** (Geschenk nicht eigenes, nicht ausgepackt): P(6) = `sixProbability()`, also 1/6 plus Zeit-Boost, mal Neulings-Faktor (Obergrenze 50 % bzw. 90 %).
4. Sonst ist die 6 ausgeschlossen, 1–5 je 20 %.
5. **Garantie-6:** Ist `noSix >= pityAfter` und ist eine 6 im aktuellen Fall möglich, gilt P(6) = 100 %.

Die Zahlen 1–5 teilen sich die Restwahrscheinlichkeit gleichmäßig. Zufall kommt aus `SecureRandom`.

Simulationsergebnisse (`tools/sim`): Das Endspiel dauert im Schnitt etwa 1,1 Züge, höchstens 3. Die Verteilrunde bei 8 Spielern dauert mit 35 % etwa 50 Züge, mit 17 % etwa 110.

---

## 9. Ton: Sprachausgabe, Melodien, Soundeffekte

- **Sprachausgabe:** Android-`TextToSpeech`, nur **deutsche Offline-Stimmen** (`isNetworkConnectionRequired() == false`). Presets:
  - natürlich weiblich / männlich: Gerätestimme, Tonhöhe 1,0
  - Cute: weibliche Stimme, Tonhöhe 1,55, Tempo ×1,05
  - Micky Maus: männliche Stimme, Tonhöhe 2,0, Tempo ×1,15

  Ob eine Stimme weiblich oder männlich ist, wird nur aus ihrem Namen geschätzt (`Speaker.guessFemale`). Die Zuordnung ist in den Optionen manuell wählbar.
- **Ergebnisanzeige:** Es geht erst weiter, wenn die Anzeigezeit abgelaufen **und** das Vorlesen fertig ist. Tippen überspringt.
- **Melodien/Effekte** (`Melody.java`, synthetisiert: Sinus + Obertöne, abklingende Hüllkurve, 22,05 kHz):
  - Start/Fortsetzen: `playStart` (Arpeggio), danach Ansage „Los geht's! …“ bzw. „Willkommen zurück! …“
  - 6 in der Verteilrunde: `playChime` (Glöckchen-Klingeln)
  - 6 beim Auspacken: `playBell` („Ding Ding Ding“ wie die Ringglocke beim Boxen)
  - Spielende: `playWin` (Fanfare), nach Aktionsansage und 2 s Pause
  - Hörproben aller Sounds liegen in `docs/Sounds/`. „Wuhuuu“ wurde verworfen, weil es zu künstlich klang.

---

## 10. Design-System

| Token | Wert |
|---|---|
| Hintergrund | `#FFF6EE` (Creme) |
| Primär (Violett) | `#6A4CFF`, dunkel `#4B30D9`, soft `#E6E0FF` |
| Koralle | `#FF7657` · Türkis `#22BFAF` · Sonne `#FFC53D` |
| Text | `#2B2540`, sekundär `#6E6787` |
| Karten | weiß, Radius 22 dp, Elevation 6 dp |
| Schriften | Display: Archivo Black (wählbar: Comic Relief, Anton) · Fließtext: Poppins Medium/Bold |
| Fonts zuweisen | per `android:tag`: `display`, `bold`, `keep` (unverändert); sonst Poppins Medium. Wird in `Ui.applyFonts()` angewendet |

**Geschenkfarben** (`GiftColors`, Nummer = ID): 1 Rot, 2 Königsblau, 3 Gelb, 4 Dunkelgrün, 5 Orange, 6 Lila, 7 Türkis, 8 Pink, 9 Braun, 10 Schwarz, 11 Weiß, 12 Hellgrün, 13 Himmelblau, 14 Grau, 15 Bordeaux, 16 Rosa, 17 Oliv, 18 Lavendel, 19 Apricot, 20 Navy, 21 Mint, 22 Petrol, 23 Ocker, 24 Beige. Daraus ergeben sich **maximal 24 Spieler**. Die Reihenfolge ist so gewählt, dass kleine Runden die eindeutigsten Farben bekommen. Der Druck verwendet die ersten N Farben.

**App-Icon:** Wichtel mit türkiser Mütze und Sonnenbrille vor Vice-City-Sonnenuntergang mit Palmen. Quelle: `design/*.svg`. Gerendert als adaptive Icon-Layer (inkl. monochrom für Android 13+) und Legacy-PNGs in `res/mipmap-*`.

---

## 11. Build & Installation

**Windows ohne Android Studio – `build.bat`:**
1. Lädt beim ersten Mal **Java 17** (Temurin, portabel) nach `%LOCALAPPDATA%\WichtelBuild\jdk17`.
2. Lädt die **Android SDK Command-line Tools** nach `%LOCALAPPDATA%\Android\Sdk`, akzeptiert die Lizenzen und installiert `platforms;android-36`, `build-tools;35.0.0` und `platform-tools`.
3. Schreibt `local.properties` und baut mit `gradlew.bat assembleDebug` (Gradle 8.13, AGP 8.11.1).
4. Kopiert das Ergebnis nach `WichtelWuerfel.apk`. Ist ein Handy per USB-Debugging verbunden, bietet es Installation und Start an.

`build.bat clean` baut alles neu. Der erste Lauf lädt etwa 600 MB, danach dauert ein Build Sekunden bis wenige Minuten.

**Wichtig:** Die `.bat`-Dateien brauchen **CRLF**-Zeilenenden (über `.gitattributes` gesichert) und sind UTF-8 mit `chcp 65001`.

Die APKs sind **Debug-signiert** (Debug-Keystore des bauenden PCs). APKs von verschiedenen PCs lassen sich nicht übereinander installieren; vorher deinstallieren.

**Selbst-Update – wichtig:**
- Ein Update lässt sich nur über eine bestehende Installation legen, wenn beide APKs mit **demselben Schlüssel** signiert sind. Die APKs sind mit dem Debug-Keystore des bauenden PCs signiert (`%USERPROFILE%\.android\debug.keystore`).
- Derselbe Schlüssel liegt als Secret `SIGNING_KEYSTORE_B64` in GitHub. CI-Builds sind dadurch kompatibel zu lokal gebauten APKs. **Die Datei trotzdem sichern.** Geht der Schlüssel verloren, müssen alle Nutzer einmal deinstallieren und neu installieren; die App meldet das beim Update.
- Die Update-Prüfung funktioniert nur, solange das Repo **öffentlich** ist. Bei einem privaten Repo antwortet die GitHub-API mit 404, und die App bleibt still.
- Die App fragt immer `releases/latest` ab. Das neueste Release muss also als „Latest“ markiert sein; der Workflow macht das mit dem letzten Eintrag in `releases.json`.

**Absturz-Analyse:**
- In der App: Nach einem Absturz zeigt der nächste Start den Bericht mit Kopieren/Teilen.
- Per USB: `absturz-log.bat` liest `files/crash.txt` (über `run-as`), den Crash-Puffer und Logcat und schreibt `absturz-log.txt`.

---

## 12. Prüfen ohne Android SDK

Die Entwicklungsumgebung der KI hatte weder Android SDK noch Internet. Deshalb gibt es zwei Werkzeuge (Linux/macOS/WSL, JDK 11+, Python 3):

```bash
tools/stubcheck/check.sh        # Kompilier-Check gegen Android-Stubs
tools/sim/run.sh                # Simulationen (Sim, Pity, Pool); optional: tools/sim/run.sh LogDemo
```

- `tools/stubcheck/spec.txt` beschreibt kompakt **alle verwendeten Android-Klassen und -Methoden** mit ihren echten Signaturen. `gen.py` erzeugt daraus Stub-Klassen, `gen_r.py` erzeugt `R.java` aus den Ressourcen und meldet fehlende `@string`/`@drawable`/… Verweise.
- **Neue Android-APIs müssen in `spec.txt` ergänzt werden**, mit der echten Signatur. Der Check findet Tipp-, Typ- und Ressourcenfehler, prüft aber nicht, ob eine API wirklich so existiert.
- `tools/sim` spielt tausende Zufallsspiele und prüft dabei: Eindeutigkeit der Geschenke, Pool-Konsistenz, keine unerlaubte 6, kein Auspacken in der Verteilrunde, Garantie-6, Spielende erreicht.

Der echte Build läuft auf dem Windows-PC des Nutzers über `build.bat`.

---

## 13. Versionen & Releases

Jede Version ist ein Git-Tag mit GitHub-Release, an dem die damals gebaute APK hängt. Die Historie wurde aus den Zwischenständen der Entwicklung (22.11.2026) rekonstruiert. Ab `v1.1.0` ist jeder Tag-Stand byte-genau der Quellcode der jeweiligen APK. Bei `v1.0.0` fehlt nur die damalige README-Fassung.

| Tag | APK | Wesentliche Änderungen |
|---|---|---|
| v1.0.0 | WichtelWuerfel_1 | Erste Version: Spieler, geheime Farben, Würfeln, Drucken, Einstellungen, Admin, Vorlesen; `build.bat` |
| v1.1.0 | _2 | Start mit Geschenke-Pool, gesteuertes Endspiel, steigende 6-Chance + Neulings-Bonus, Log pro Spiel, Stimmenauswahl, Würfel endet ohne Umspringen |
| v1.2.0 | _3 | `TileGrid` füllt die Fläche, 6 = Pool-Auswahl, Kachel „Kein Geschenk“, Auspacken erst nach Verteilung, erhöhte Pool-6-Chance |
| v1.3.0 | _4 | Bestätigungsabfrage bei abweichender Kachel, Debug-Anzeige (Admin), Schatten-Fix, **2/3 = Nachbartausch** |
| v1.4.0 | _5 | Scroll-Clipping-Fix, Pool-Bonus nur ohne Geschenk, goldene Hervorhebung, Spielzeit-Anzeige |
| v1.5.0 | _6 | Saubere Listen-Oberkante, dezenteres Leuchten, keine eckigen Schatten |
| v1.6.0 | _7 | Start-/Gewinner-Melodie, Start-/Fortsetzungsansage |
| v1.7.0 | _8 | Einstellungsseite: Laden per Tipp, Icon-Reihenfolge; Spielname nur über Stift |
| v1.8.0 | _9 | Soundeffekte für die 6 (Klingeln / Ringglocke), **Garantie-6** |
| v1.9.0 | _10 | Letztes Ergebnis unter den Kacheln, neuer Ablauf am Spielende |
| v1.10.0 | _Latest | Absturzbericht + `absturz-log.bat`, **Fix Absturz auf ColorOS 15 (OPPO)** |
| v1.11.0 | erstes CI-Build | **Selbst-Update** aus GitHub-Releases, **geheime Farbwahl** durch verdecktes Ziehen (alle Farben immer sichtbar) |

**So entstehen die Releases (ab v1.11.0 vollautomatisch):**
- `.github/workflows/build-release.yml` läuft bei jedem Push auf `main`, der `app/`, die Gradle-Dateien oder `.github/release-notes/` ändert. Manuell: Actions → „Build & Release“ → Run workflow.
- Ablauf: Version aus `app/build.gradle.kts` lesen → Tag `v<versionName>`. **Gibt es das Release schon, passiert nichts.** Sonst:
  1. Signierschlüssel aus dem Secret installieren.
  2. `./gradlew assembleDebug` (JDK 17, Android SDK des Runners) und Signatur prüfen.
  3. Release mit APK `WichtelWuerfel_vX.Y.Z.apk` und Notiz `.github/release-notes/vX.Y.Z.md` (falls vorhanden) als **Latest** veröffentlichen.
- **Neue Version veröffentlichen:**
  1. `versionCode` +1 und `versionName` erhöhen.
  2. Optional `.github/release-notes/vX.Y.Z.md` schreiben; die erste Zeile wird Release-Titel.
  3. Committen und pushen.
- **Signierschlüssel:** Repository-Secret `SIGNING_KEYSTORE_B64` = Base64 der `debug.keystore` des Entwickler-PCs (Standard-Passwort `android`). Einmalig per `tools/keystore-secret.bat` einrichten. Ohne Secret bricht der Build mit Fehlermeldung ab, damit nie eine APK mit fremdem Schlüssel erscheint.
- `.github/workflows/releases.yml` + `releases.json` + `builds/` sind nur das **Archiv** der Versionen v1.0.0–v1.10.0, die damals lokal gebaut wurden.

Hinweis: Bis einschließlich v1.10.0 meldet die App selbst `versionName 1.0` / `versionCode 1`. Ab dem Stand nach v1.10.0 steht in `app/build.gradle.kts` `versionCode 11` / `versionName "1.10.0"`. **Bei jeder neuen Version beide erhöhen**, dann Tag und Release anlegen.

---

## 14. Bekannte Stolperfallen & Entscheidungen

- **ColorOS 15 (OPPO):** `Window.getInsetsController()` vor `setContentView()` führt zu einer NPE. Deshalb in `Ui.setup()` erst `setContentView`, dann `enableEdgeToEdge`, und den Controller über `getDecorView().getWindowInsetsController()` holen, in `try/catch`.
- **Edge-to-Edge auf allen Versionen:** Ab API 35 ist es erzwungen. Für ein einheitliches Bild wird es auf allen Versionen aktiviert, die Insets setzt `Ui.applySystemBarPadding()` als Padding des Root-Views.
- **Schatten vs. Scroll-Clipping:** Damit Elevation-Schatten nicht eckig abgeschnitten werden, schaltet `Ui.applyFonts()` `clipChildren`/`clipToPadding` überall ab, **außer** bei Scroll-Containern und deren **direkten Eltern**. Android begrenzt eine Scroll-Liste nur, wenn ihr Parent `clipChildren=true` hat; sonst läuft der Inhalt über die Grenzen. Scroll-Container haben im Layout `clipToPadding` = Standard (true).
- **Software-Layer-Views** (`GiftTileView`, `DiceView`) zeichnen Schatten und Leuchten mit `setShadowLayer` und dürfen nur in ihrem eigenen Rechteck malen. Deshalb braucht `GiftTileView` einen inneren Abstand größer als Schein + Schatten (`pad = 0,085 × min(w,h)`).
- **Kein Internet:** Es gibt keine heruntergeladenen Schriften oder Stimmen; Melodien werden synthetisiert statt aus Dateien geladen.
- Ist der **Rechte/Linke-Nachbar** bei 2 Spielern dieselbe Person, ist das gewollt.
- **Werbung/Geheimnis:** Neue Log-Einträge oder Anzeigen dürfen **nie** Besitzer verraten, auch nicht indirekt.

---

## 15. Arbeitsweise & Konventionen für Weiterentwicklung

- Sprache der App und aller Texte: **Deutsch**. Der Nutzer kommuniziert auf Deutsch und möchte **knappe Antworten in Stichpunkten**.
- **Code-Kommentare in neuem Code auf Englisch** (Wunsch des Nutzers). Bestehende Kommentare sind überwiegend deutsch; beim Bearbeiten gern umstellen.
- Der Nutzer arbeitet unter **Windows ohne Android Studio**: Werkzeuge immer als `.bat` bzw. Windows-tauglich liefern.
- Gearbeitet wird **nur noch im Repo** (lokaler Klon). APKs der Releases liegen in `builds/`.
- Vor dem Übergeben einer Änderung:
  1. `tools/stubcheck/check.sh` muss grün sein.
  2. Bei Regeländerungen zusätzlich `tools/sim/run.sh`.
  3. Dann baut der Nutzer mit `build.bat`.
- Keine Bibliotheken, minSdk 21 halten. Internet nur für die optionale Update-Prüfung; das Spiel muss ohne Netz voll funktionieren.

---

## 16. Dokumentation (`docs/`)

| Pfad | Inhalt |
|---|---|
| `docs/Erklaervideo/Wichtel_Wuerfel_Erklaervideo.mp4` | Hochformat-Erklärvideo (1080×1920, 71 s): Spielablauf für Mitspieler + Werbeblock „Würfelglück“ |
| `docs/Erklaervideo/quellcode/` | Python-Quellcode, der das Video komplett erzeugt (Pillow + ffmpeg), mit eigener README |
| `docs/Sounds/` | Hörproben der App-Sounds (WAV) |
| `docs/Anleitungen/` | Spielanleitung für Mitspieler, Bauen & Installieren, Absturz-Log |

Lizenzen: Die Schriften stehen unter der SIL Open Font License (`app/src/main/assets/fonts/LICENSES_OFL.txt`). Der übrige Inhalt ist ein privates Projekt von flo199213.
