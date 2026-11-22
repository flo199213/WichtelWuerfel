# Wichtel Würfel

Android-App zum Würfeln eines Wichtelspiels – komplett offline, ohne Bibliotheken von Drittanbietern.

## Bauen (ohne Android Studio)

**`build.bat` doppelklicken.** Das Skript

1. lädt beim ersten Mal automatisch Java 17 (`%LOCALAPPDATA%\WichtelBuild\jdk17`) und das Android SDK (`%LOCALAPPDATA%\Android\Sdk`) herunter und akzeptiert die SDK-Lizenzen,
2. baut die App mit dem Gradle-Wrapper,
3. legt die fertige **`WichtelWuerfel.apk`** in diesen Ordner,
4. bietet an, die App direkt aufs Handy zu installieren, falls eines per USB-Debugging verbunden ist.

Der erste Lauf braucht Internet und einige Minuten (ca. 600 MB Downloads), danach geht es schnell.
`build.bat clean` baut alles neu.

Ohne USB-Kabel: `WichtelWuerfel.apk` aufs Handy kopieren, antippen und „Installation aus unbekannten Quellen“ erlauben.

Alternativ lässt sich der Ordner auch in Android Studio öffnen.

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
- **Start / Verteilphase:** Alle Geschenke liegen in der Mitte (**Pool**), alle Plätze sind „Unbekannt“. Wer noch kein Geschenk vor sich hat, tippt zum Würfeln die Kachel **„Kein Geschenk“** (gibt es nur, solange der Pool nicht leer ist). Solange der Pool nicht leer ist, bedeutet die **6: „Du darfst dir ein Geschenk aus dem Pool aussuchen“** und fällt für Spieler **ohne** Geschenk mit erhöhter Chance (einstellbar, Standard 35 %), für alle anderen normal mit 1 zu 6 – wer schon eins hat, darf es gegen eins aus dem Pool tauschen oder behalten. Ausgepackt wird erst, wenn alle Geschenke verteilt sind (wird einmal angesagt).
- **2: „Geschenk mit [rechter Nachbar] tauschen“**, **3: „Geschenk mit [linker Nachbar] tauschen“** – der rechte Nachbar ist der vorherige Spieler der Liste, der linke der nächste.
- **4: „Alle Geschenke nach links eins weiter“** – jedes Geschenk wandert zum nächsten Spieler der Liste. **5: „nach rechts“** – zum vorherigen. Leere Plätze wandern mit.
- **1:** Getauscht wird mit einem Geschenk auf dem Tisch (wer selbst keins hat, nimmt sich eins – der andere steht dann ohne da). „Nicht getauscht“ ist auch möglich. Angesagt wird nur, gegen welches Geschenk getauscht wurde und wer danach dran ist.
- **Nach der Verteilphase ist die 6 ausgeschlossen**, wenn das eigene Geschenk vor dem Spieler liegt oder das Geschenk schon ausgepackt ist.
- **Würfelglück (gilt für die Auspack-6):** Nach einer einstellbaren Spielzeit (Standard 20 min) steigt die Chance auf die 6 in einstellbaren Schritten (Standard alle 5 min um 3 Prozentpunkte, höchstens 50 %). Spieler, die noch nie ausgepackt haben, bekommen optional einen kleinen Bonus-Faktor (Standard +10 %). Gezählt wird nur die Zeit im Spielbildschirm.
- **Garantie-6:** Kam einstellbar viele Würfe in Folge (Standard 10) keine 6, kommt beim nächsten Wurf, bei dem eine 6 nach den Regeln möglich ist, garantiert eine 6 (0 = aus).
- **Letztes Geschenk ausgepackt, aber jemand hat noch sein eigenes:** Das wird genau einmal angesagt. Danach liefert der Würfel gezielt das Ergebnis, das am schnellsten dazu führt, dass jeder ein fremdes Geschenk hat.
- **Ende:** wenn alle Geschenke ausgepackt sind **und** niemand sein eigenes Geschenk vor sich hat.
- **Anzeige im Spiel:** Die Kachel des Geschenks, das laut Spielverlauf vor dem Spieler liegt, leuchtet gold. Oben steht die aktive Spielzeit (zählt nur im Spielbildschirm und stoppt beim Spielende).
- **Melodien & Ansagen:** Beim Starten bzw. Fortsetzen erklingt eine kurze Startmelodie mit Ansage („Los geht's! …“ bzw. „Willkommen zurück! …“), beim Spielende eine Gewinner-Melodie vor der Abschluss-Ansage. Die Melodien werden in der App synthetisiert (keine Audiodateien) und sind in den Optionen abschaltbar. Bei einer 6 gibt es zusätzlich einen Soundeffekt: ein helles Klingeln in der Verteilrunde, eine Ringglocke „Ding Ding Ding“ beim Auspacken.
- **Log:** Jedes Spiel führt ein Protokoll aller Vorgänge (Einstellungen → Log-Symbol, ohne Passwort). Es enthält nur, was am Tisch ohnehin sichtbar ist – nie, wem ein Geschenk gehört.
- Besitzer sind nur im passwortgeschützten Admin-Bereich sichtbar (verdeckt bis zum Antippen; Screenshots dort gesperrt).

## Stimmen

In den Optionen: **Natürlich weiblich**, **Natürlich männlich**, **Cute** und **Micky Maus**. Verwendet werden die deutschen Offline-Stimmen des Geräts; Cute und Micky Maus entstehen über Tonhöhe und Tempo. Welche Gerätestimme als weiblich bzw. männlich dient, ist dort ebenfalls wählbar. Fehlen deutsche Stimmen: Android-Einstellungen → Sprachausgabe → Sprachdaten installieren.

## Projektstruktur

```
app/src/main/java/de/wichtelwuerfel/app/
  MainActivity         Startseite (Spielname, Spielerliste, Start/Fortsetzen)
  AddPlayerActivity    Spieler + geheime Farbe anlegen
  GameActivity         Spielablauf (Würfeln, Tauschen, Ergebnis, Ende)
  PrintActivity        Farbkacheln drucken (8 pro Seite)  → TilePrintAdapter
  SettingsActivity     Spieleliste (umbenennen, laden, bearbeiten, löschen)
  OptionsActivity      Anzeigedauer, Vorlesen, Stimme, Würfelglück, Überschrift-Schrift, Admin-Passwort
  LogActivity          Protokoll eines Spiels
  AdminEditActivity    Zustand der Geschenke ansehen/korrigieren, Spiel zurücksetzen
  GameEngine           Spielregeln
  Game, Player, Store  Datenmodell und Speicherung
  GiftColors           24 gut unterscheidbare Farben mit Nummern
  *View, WaveDrawable  gezeichnete UI-Elemente (Kacheln, Würfel, Monster-Avatare, Konfetti)
design/                Quell-SVGs des App-Icons
```
