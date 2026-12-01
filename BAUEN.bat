@echo off
cd /d "%~dp0"
call gradlew.bat build
if errorlevel 1 (
  echo.
  echo FEHLER beim Bauen. Kopiere die Meldung oben und schick sie mir.
) else (
  echo.
  echo FERTIG! Die Mod liegt im Ordner build\libs
  explorer build\libs
)
pause
