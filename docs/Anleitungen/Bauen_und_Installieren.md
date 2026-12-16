# Bauen & Installieren (Windows, ohne Android Studio)

## Bauen
1. `build.bat` im Projektordner doppelklicken.
2. Beim ersten Mal werden automatisch geladen (Internet nötig, etwa 600 MB):
   - Java 17 → `%LOCALAPPDATA%\WichtelBuild\jdk17`
   - Android SDK (Plattform 36, Build-Tools 35, adb) → `%LOCALAPPDATA%\Android\Sdk`
   - Gradle 8.13 → `%USERPROFILE%\.gradle`
3. Ergebnis: **`WichtelWuerfel.apk`** im Projektordner.
4. `build.bat clean` baut alles neu.

## Installieren
- **Per Kabel:** Handy mit USB-Debugging verbinden. `build.bat` fragt am Ende „App jetzt installieren?“.
- **Ohne Kabel:** APK aufs Handy kopieren (oder aus den GitHub-Releases laden), antippen, „Installation aus unbekannten Quellen“ erlauben.
- Stammt eine installierte Version von einem anderen PC (anderer Debug-Schlüssel), muss sie zuerst deinstalliert werden.

## USB-Debugging einschalten (Beispiel OPPO/ColorOS)
1. Einstellungen → Über das Telefon → 7× auf die Versionsnummer tippen
2. Zusätzliche Einstellungen → Entwickleroptionen → **USB-Debugging** an
3. Handy verbinden und die Abfrage am Handy bestätigen
