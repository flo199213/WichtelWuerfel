# Absturz analysieren

## Weg 1 – in der App (ohne PC)
1. App stürzt ab, öffnen.
2. Beim nächsten Öffnen erscheint „Die App ist beim letzten Mal abgestürzt“.
3. **Kopieren** oder **Teilen** und den Bericht weitergeben.
4. „Bericht löschen und App starten“

Technik: `App.java` fängt alle Ausnahmen ab und schreibt `files/crash.txt`. `MainActivity` zeigt dann zuerst `CrashActivity`.

## Weg 2 – per USB (`absturz-log.bat`)
1. Einmal `build.bat` ausgeführt haben (installiert adb).
2. USB-Debugging an, Handy verbinden, Abfrage bestätigen.
3. `absturz-log.bat` doppelklicken: startet die App, wartet 6 s und schreibt `absturz-log.txt` mit:
   - Gerätedaten
   - `files/crash.txt` (per `run-as`, nur bei Debug-Builds)
   - Crash-Puffer (`logcat -b crash`)
   - Fehler im Log (AndroidRuntime, ActivityManager …)
4. `absturz-log.txt` öffnet sich im Editor; Inhalt weitergeben.

`absturz-log.txt` enthält Gerätedaten und ist per `.gitignore` vom Repo ausgeschlossen.
