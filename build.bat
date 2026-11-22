@echo off
setlocal EnableExtensions EnableDelayedExpansion
chcp 65001 >nul
title Wichtel Wuerfel - Build

rem ===================================================================
rem  Wichtel Würfel - APK bauen ohne Android Studio
rem
rem  Beim ersten Start werden automatisch heruntergeladen (einmalig):
rem    - Java 17 (Eclipse Temurin, portabel)  -> %LOCALAPPDATA%\WichtelBuild\jdk17
rem    - Android SDK Command-line Tools        -> %LOCALAPPDATA%\Android\Sdk
rem    - Android Plattform 36, Build-Tools, Platform-Tools (adb)
rem    - Gradle 8.13 (über den Gradle-Wrapper) -> %USERPROFILE%\.gradle
rem  Danach dauert ein Build nur noch Sekunden bis wenige Minuten.
rem
rem  Aufruf:  build.bat            -> Debug-APK bauen (+ optional aufs Handy)
rem           build.bat clean      -> vorher aufräumen
rem ===================================================================

set "PROJ=%~dp0"
if "%PROJ:~-1%"=="\" set "PROJ=%PROJ:~0,-1%"
set "TOOLS=%LOCALAPPDATA%\WichtelBuild"
set "JDK_DIR=%TOOLS%\jdk17"
set "SDK=%LOCALAPPDATA%\Android\Sdk"
set "CMDLINE_URL=https://dl.google.com/android/repository/commandlinetools-win-13114758_latest.zip"
set "CMDLINE_URL_FALLBACK=https://dl.google.com/android/repository/commandlinetools-win-11076708_latest.zip"
set "JDK_URL=https://api.adoptium.net/v3/binary/latest/17/ga/windows/x64/jdk/hotspot/normal/eclipse"
set "APK_NAME=WichtelWuerfel.apk"

echo.
echo  =============================================
echo     Wichtel Würfel - APK wird gebaut
echo  =============================================
echo.

if not exist "%TOOLS%" mkdir "%TOOLS%"

where curl.exe >nul 2>&1 || (echo [FEHLER] curl.exe nicht gefunden. Windows 10 ab Version 1803 wird benötigt. & goto :fail)
where tar.exe  >nul 2>&1 || (echo [FEHLER] tar.exe nicht gefunden. Windows 10 ab Version 1803 wird benötigt. & goto :fail)

rem -------------------------------------------------------------- Java 17
set "JAVA_OK="
if exist "%JDK_DIR%\bin\java.exe" (
    set "JAVA_HOME=%JDK_DIR%"
    set "JAVA_OK=1"
)
if not defined JAVA_OK if defined JAVA_HOME if exist "%JAVA_HOME%\bin\java.exe" (
    "%JAVA_HOME%\bin\java.exe" -version 2>&1 | findstr /r /c:"version \"1[7-9]" /c:"version \"2[0-9]" >nul && set "JAVA_OK=1"
)
if not defined JAVA_OK (
    echo [1/4] Java 17 wird heruntergeladen ^(ca. 190 MB, einmalig^) ...
    curl.exe -L --fail --retry 3 -o "%TOOLS%\jdk.zip" "%JDK_URL%" || (echo [FEHLER] Download von Java fehlgeschlagen. & goto :fail)
    if exist "%TOOLS%\jdk_tmp" rmdir /s /q "%TOOLS%\jdk_tmp"
    mkdir "%TOOLS%\jdk_tmp"
    tar.exe -xf "%TOOLS%\jdk.zip" -C "%TOOLS%\jdk_tmp" || (echo [FEHLER] Java konnte nicht entpackt werden. & goto :fail)
    for /d %%D in ("%TOOLS%\jdk_tmp\*") do (
        if exist "%JDK_DIR%" rmdir /s /q "%JDK_DIR%"
        move "%%D" "%JDK_DIR%" >nul
    )
    rmdir /s /q "%TOOLS%\jdk_tmp"
    del "%TOOLS%\jdk.zip"
    if not exist "%JDK_DIR%\bin\java.exe" (echo [FEHLER] Java-Installation unvollständig. & goto :fail)
    set "JAVA_HOME=%JDK_DIR%"
) else (
    echo [1/4] Java gefunden: !JAVA_HOME!
)
set "PATH=%JAVA_HOME%\bin;%PATH%"

rem ---------------------------------------------------------- Android SDK
if defined ANDROID_HOME if exist "%ANDROID_HOME%\cmdline-tools\latest\bin\sdkmanager.bat" set "SDK=%ANDROID_HOME%"
set "SDKM=%SDK%\cmdline-tools\latest\bin\sdkmanager.bat"

if not exist "%SDKM%" (
    echo [2/4] Android SDK Command-line Tools werden heruntergeladen ^(ca. 150 MB, einmalig^) ...
    if not exist "%SDK%" mkdir "%SDK%"
    curl.exe -L --fail --retry 3 -o "%TOOLS%\cmdline.zip" "%CMDLINE_URL%" || (
        echo      Erste Quelle nicht erreichbar, versuche Alternative ...
        curl.exe -L --fail --retry 3 -o "%TOOLS%\cmdline.zip" "%CMDLINE_URL_FALLBACK%" || (echo [FEHLER] Download der Android-Tools fehlgeschlagen. & goto :fail)
    )
    if exist "%TOOLS%\cmdline_tmp" rmdir /s /q "%TOOLS%\cmdline_tmp"
    mkdir "%TOOLS%\cmdline_tmp"
    tar.exe -xf "%TOOLS%\cmdline.zip" -C "%TOOLS%\cmdline_tmp" || (echo [FEHLER] Android-Tools konnten nicht entpackt werden. & goto :fail)
    if not exist "%SDK%\cmdline-tools" mkdir "%SDK%\cmdline-tools"
    if exist "%SDK%\cmdline-tools\latest" rmdir /s /q "%SDK%\cmdline-tools\latest"
    move "%TOOLS%\cmdline_tmp\cmdline-tools" "%SDK%\cmdline-tools\latest" >nul
    rmdir /s /q "%TOOLS%\cmdline_tmp"
    del "%TOOLS%\cmdline.zip"
    if not exist "%SDKM%" (echo [FEHLER] sdkmanager nicht gefunden. & goto :fail)
) else (
    echo [2/4] Android SDK gefunden: %SDK%
)
set "ANDROID_HOME=%SDK%"
set "ANDROID_SDK_ROOT=%SDK%"

if not exist "%SDK%\platforms\android-36\android.jar" goto :installsdk
if not exist "%SDK%\build-tools\35.0.0" goto :installsdk
if not exist "%SDK%\platform-tools\adb.exe" goto :installsdk
echo [3/4] SDK-Pakete sind vorhanden.
goto :sdkready

:installsdk
echo [3/4] Lizenzen werden akzeptiert und SDK-Pakete installiert ^(einmalig, dauert etwas^) ...
(for /L %%i in (1,1,40) do @echo y) | call "%SDKM%" --sdk_root="%SDK%" --licenses >nul 2>&1
call "%SDKM%" --sdk_root="%SDK%" "platforms;android-36" "build-tools;35.0.0" "platform-tools"
if errorlevel 1 (echo [FEHLER] Installation der SDK-Pakete fehlgeschlagen. & goto :fail)

:sdkready
rem local.properties mit SDK-Pfad schreiben (Backslashes für Gradle verdoppeln)
set "SDK_ESC=%SDK:\=\\%"
> "%PROJ%\local.properties" echo sdk.dir=%SDK_ESC%

rem ---------------------------------------------------------------- Build
echo [4/4] App wird gebaut ...
echo.
pushd "%PROJ%"
if /i "%~1"=="clean" (
    call gradlew.bat clean
)
call gradlew.bat assembleDebug
set "BUILD_ERR=%ERRORLEVEL%"
popd
if not "%BUILD_ERR%"=="0" (
    echo.
    echo [FEHLER] Der Build ist fehlgeschlagen ^(siehe Meldungen oben^).
    goto :fail
)

set "APK=%PROJ%\app\build\outputs\apk\debug\app-debug.apk"
if not exist "%APK%" (echo [FEHLER] APK nicht gefunden: %APK% & goto :fail)
copy /y "%APK%" "%PROJ%\%APK_NAME%" >nul

echo.
echo  =============================================
echo   FERTIG!  APK: %PROJ%\%APK_NAME%
echo  =============================================
echo.

rem -------------------------------------------- optional: aufs Handy installieren
set "ADB=%SDK%\platform-tools\adb.exe"
if not exist "%ADB%" goto :end
"%ADB%" start-server >nul 2>&1
set "DEVICE="
for /f "skip=1 tokens=1,2" %%a in ('"%ADB%" devices') do (
    if "%%b"=="device" set "DEVICE=%%a"
)
if not defined DEVICE (
    echo Kein Handy per USB-Debugging verbunden.
    echo Tipp: Die Datei %APK_NAME% einfach aufs Handy kopieren und dort öffnen.
    goto :end
)
choice /c JN /m "Handy %DEVICE% gefunden. App jetzt installieren"
if errorlevel 2 goto :end
"%ADB%" -s %DEVICE% install -r "%PROJ%\%APK_NAME%"
if errorlevel 1 (
    echo [HINWEIS] Installation fehlgeschlagen. Falls schon eine andere Version installiert ist, diese zuerst deinstallieren.
) else (
    "%ADB%" -s %DEVICE% shell monkey -p de.wichtelwuerfel.app -c android.intent.category.LAUNCHER 1 >nul 2>&1
    echo App installiert und gestartet.
)

:end
echo.
pause
endlocal
exit /b 0

:fail
echo.
pause
endlocal
exit /b 1
