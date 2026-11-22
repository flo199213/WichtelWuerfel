@echo off
setlocal EnableExtensions EnableDelayedExpansion
chcp 65001 >nul
title Wichtel Wuerfel - Absturz-Log

rem ===================================================================
rem  Liest den Absturzbericht der App per USB vom Handy aus.
rem  Voraussetzung: build.bat wurde schon einmal ausgeführt (adb ist dann installiert),
rem  am Handy ist USB-Debugging aktiv und das Handy ist per Kabel verbunden.
rem ===================================================================

set "PROJ=%~dp0"
if "%PROJ:~-1%"=="\" set "PROJ=%PROJ:~0,-1%"
set "SDK=%LOCALAPPDATA%\Android\Sdk"
if defined ANDROID_HOME if exist "%ANDROID_HOME%\platform-tools\adb.exe" set "SDK=%ANDROID_HOME%"
set "ADB=%SDK%\platform-tools\adb.exe"
set "PKG=de.wichtelwuerfel.app"
set "OUT=%PROJ%\absturz-log.txt"

if not exist "%ADB%" (
    echo [FEHLER] adb nicht gefunden. Bitte zuerst einmal build.bat ausführen.
    goto :end
)

"%ADB%" start-server >nul 2>&1
set "DEVICE="
for /f "skip=1 tokens=1,2" %%a in ('"%ADB%" devices') do (
    if "%%b"=="device" set "DEVICE=%%a"
    if "%%b"=="unauthorized" set "UNAUTH=1"
)
if defined UNAUTH if not defined DEVICE (
    echo Bitte am Handy die Abfrage "USB-Debugging zulassen?" bestätigen und dieses Skript erneut starten.
    goto :end
)
if not defined DEVICE (
    echo Kein Handy gefunden.
    echo  1. Am Handy: Einstellungen - Über das Telefon - 7x auf "Build-Nummer"/"Versionsnummer" tippen
    echo  2. Einstellungen - Zusätzliche Einstellungen - Entwickleroptionen - "USB-Debugging" einschalten
    echo  3. Handy per USB-Kabel verbinden, Abfrage am Handy bestätigen, Skript erneut starten.
    goto :end
)

echo Handy gefunden: %DEVICE%
echo App wird gestartet und das Log mitgeschnitten ...
"%ADB%" -s %DEVICE% logcat -c
"%ADB%" -s %DEVICE% shell am force-stop %PKG% >nul 2>&1
"%ADB%" -s %DEVICE% shell monkey -p %PKG% -c android.intent.category.LAUNCHER 1 >nul 2>&1
timeout /t 6 /nobreak >nul

> "%OUT%" echo ===== Wichtel Würfel - Absturz-Log =====
>> "%OUT%" echo.
>> "%OUT%" echo ----- Gerät -----
"%ADB%" -s %DEVICE% shell getprop ro.product.manufacturer >> "%OUT%" 2>&1
"%ADB%" -s %DEVICE% shell getprop ro.product.model >> "%OUT%" 2>&1
"%ADB%" -s %DEVICE% shell getprop ro.build.version.release >> "%OUT%" 2>&1
"%ADB%" -s %DEVICE% shell getprop ro.build.display.id >> "%OUT%" 2>&1
>> "%OUT%" echo.
>> "%OUT%" echo ----- Absturzbericht der App (falls vorhanden) -----
"%ADB%" -s %DEVICE% exec-out run-as %PKG% cat files/crash.txt >> "%OUT%" 2>&1
>> "%OUT%" echo.
>> "%OUT%" echo ----- Crash-Puffer -----
"%ADB%" -s %DEVICE% logcat -d -b crash >> "%OUT%" 2>&1
>> "%OUT%" echo.
>> "%OUT%" echo ----- Fehler im Log -----
"%ADB%" -s %DEVICE% logcat -d -v time AndroidRuntime:E ActivityManager:W ActivityTaskManager:W System.err:W %PKG%:V *:F >> "%OUT%" 2>&1

echo.
echo Fertig: %OUT%
echo Bitte den Inhalt dieser Datei an Claude schicken.
start "" notepad "%OUT%"

:end
echo.
pause
endlocal
