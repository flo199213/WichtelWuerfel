# Bauen & Installieren

## Automatisch (empfohlen)
- Version in `app/build.gradle.kts` erhöhen (`versionCode` +1, `versionName`), optional `.github/release-notes/vX.Y.Z.md` schreiben, pushen.
- GitHub Actions baut die APK, signiert sie und veröffentlicht das Release. Installierte Apps bieten das Update beim nächsten Start an.
- Einmalig vorher: `tools/keystore-secret.bat` auf dem PC ausführen und das Secret `SIGNING_KEYSTORE_B64` in GitHub anlegen. Dabei wird derselbe Schlüssel verwendet wie bei den lokalen Builds.

## Lokal bauen (Windows, ohne Android Studio, optional)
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

## Updates
- Die App prüft beim Start (nur mit Internet), ob es auf GitHub ein neueres Release gibt, und bietet das Update an. Abschaltbar unter Optionen → Updates.
- Updates funktionieren nur mit **demselben Signierschlüssel**: `%USERPROFILE%\.android\debug.keystore` bzw. das gleichnamige GitHub-Secret. **Diese Datei sichern!**

## USB-Debugging einschalten (Beispiel OPPO/ColorOS)
1. Einstellungen → Über das Telefon → 7× auf die Versionsnummer tippen
2. Zusätzliche Einstellungen → Entwickleroptionen → **USB-Debugging** an
3. Handy verbinden und die Abfrage am Handy bestätigen
