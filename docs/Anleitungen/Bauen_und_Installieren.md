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

## Updates
- Die App prüft beim Start (nur mit Internet), ob es auf GitHub ein neueres Release gibt, und bietet das Update an. Abschaltbar unter Optionen → Updates.
- Updates funktionieren nur, wenn alle Versionen auf **demselben PC** gebaut wurden (gleicher Debug-Schlüssel `%USERPROFILE%\.android\debug.keystore`). **Diese Datei sichern!**

## Neue Version veröffentlichen
1. `versionCode` und `versionName` in `app/build.gradle.kts` erhöhen, committen und pushen.
2. `build.bat` ausführen.
3. `WichtelWuerfel.apk` als `builds/WichtelWuerfel_vX.Y.Z.apk` ablegen.
4. `.github/release-notes/vX.Y.Z.md` schreiben.
5. In `.github/releases.json` einen Eintrag mit Tag, Commit-SHA, APK-Pfad und Titel **am Ende** anhängen.
6. Committen und pushen. Der Workflow legt Tag und Release an und markiert es als „Latest“; ab dann bieten installierte Apps das Update an.

## USB-Debugging einschalten (Beispiel OPPO/ColorOS)
1. Einstellungen → Über das Telefon → 7× auf die Versionsnummer tippen
2. Zusätzliche Einstellungen → Entwickleroptionen → **USB-Debugging** an
3. Handy verbinden und die Abfrage am Handy bestätigen
