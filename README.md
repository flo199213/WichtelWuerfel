# Wichtel Würfel

Android-App zum Würfeln eines Wichtelspiels – komplett offline, ohne Bibliotheken von Drittanbietern.

## Öffnen & Bauen

1. Android Studio öffnen → **Open** → diesen Ordner `WichtelGameApp` wählen.
2. Gradle-Sync abwarten (lädt einmalig Gradle 8.13 und das Android-Gradle-Plugin 8.11.1).
3. **Run ▶** auf Gerät oder Emulator – oder per Konsole: `gradlew.bat assembleDebug`
   → APK unter `app/build/outputs/apk/debug/app-debug.apk`.

Falls Android Studio ein Update für das Gradle-Plugin vorschlägt, kann es bedenkenlos angenommen werden.

## Technik

| | |
|---|---|
| Sprache | Java 8, nur Android-Framework-APIs (kein AndroidX, keine Bibliotheken) |
| minSdk | 21 (Android 5.0) – läuft auf praktisch allen aktiven Geräten |
| target/compileSdk | 36 (Android 16), Edge-to-Edge auf allen Versionen |
| Internet | keine Berechtigung, kein Netzwerkzugriff |
| Speicherung | `games.json` (atomar geschrieben) + SharedPreferences, nach jeder Aktion |
| Vorlesen | Android-Sprachausgabe (TextToSpeech, Deutsch) |
| Drucken | Android-Druckdialog (PDF wird lokal erzeugt, auch „Als PDF speichern“) |
| Schriften | Archivo Black, Comic Relief, Anton, Poppins – SIL Open Font License, liegen in `app/src/main/assets/fonts` |

## Spielregeln, wie die App sie umsetzt

- **Sitzordnung:** Spieler werden in der Reihenfolge im **Uhrzeigersinn** angelegt. Der Nächste in der Liste ist der **linke Nachbar** und ist als Nächstes am Zug.
- **„Nach links eins weiter“** (2 und 4): jedes Geschenk wandert zum nächsten Spieler der Liste. **„Nach rechts“** (3 und 5): zum vorherigen.
- Beim Start liegt vor jedem Spieler sein **eigenes** Geschenk.
- Der Spieler am Zug tippt die Farbe seines Geschenks an. Weicht sie vom gespeicherten Stand ab, passt die App ihren Stand an den Tisch an.
- **6 ist ausgeschlossen**, wenn das eigene Geschenk vor dem Spieler liegt – und zusätzlich, wenn das Geschenk vor ihm schon ausgepackt ist (es gibt dann nichts mehr auszupacken).
- **1:** Die App fragt, gegen welche Farbe getauscht wurde („Nicht getauscht“ ist auch möglich).
- **Ende:** wenn alle Geschenke ausgepackt sind **und** niemand sein eigenes Geschenk vor sich hat. Sonst geht es weiter.
- Die Farben/Besitzer sind nur im passwortgeschützten Admin-Bereich sichtbar (verdeckt bis zum Antippen; Screenshots dort gesperrt).

## Projektstruktur

```
app/src/main/java/de/wichtelwuerfel/app/
  MainActivity         Startseite (Spielname, Spielerliste, Start/Fortsetzen)
  AddPlayerActivity    Spieler + geheime Farbe anlegen
  GameActivity         Spielablauf (Würfeln, Tauschen, Ergebnis, Ende)
  PrintActivity        Farbkacheln drucken (8 pro Seite)  → TilePrintAdapter
  SettingsActivity     Spieleliste (umbenennen, laden, bearbeiten, löschen)
  OptionsActivity      Anzeigedauer, Vorlesen + Tempo, Überschrift-Schrift, Admin-Passwort
  AdminEditActivity    Zustand der Geschenke ansehen/korrigieren, Spiel zurücksetzen
  GameEngine           Spielregeln
  Game, Player, Store  Datenmodell und Speicherung
  GiftColors           24 gut unterscheidbare Farben mit Nummern
  *View, WaveDrawable  gezeichnete UI-Elemente (Kacheln, Würfel, Monster-Avatare, Konfetti)
design/                Quell-SVGs des App-Icons
```
