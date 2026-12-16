@echo off
chcp 65001 >nul
rem ===================================================================
rem  Copies the signing key (debug.keystore of this PC) as base64 to the
rem  clipboard and opens the GitHub page to store it as secret
rem  SIGNING_KEYSTORE_B64. Needed once so GitHub Actions signs the APKs
rem  with the same key as the app already installed on the phones.
rem ===================================================================
set "KS=%USERPROFILE%\.android\debug.keystore"
if not exist "%KS%" (
    echo [FEHLER] %KS% nicht gefunden. Bitte zuerst einmal build.bat ausfuehren.
    pause
    exit /b 1
)
powershell -NoProfile -Command "[Convert]::ToBase64String([IO.File]::ReadAllBytes($env:KS)) | Set-Clipboard"
if errorlevel 1 (
    echo [FEHLER] Kopieren fehlgeschlagen.
    pause
    exit /b 1
)
echo.
echo  Schluessel ist in der Zwischenablage.
echo  Gleich oeffnet sich GitHub:
echo    Name:   SIGNING_KEYSTORE_B64
echo    Secret: Strg+V
echo    -> "Add secret"
echo.
echo  Danach die Zwischenablage leeren (z. B. irgendein Wort kopieren).
start "" "https://github.com/flo199213/WichtelWuerfel/settings/secrets/actions/new"
pause
