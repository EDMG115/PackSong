@echo off
rem Abre PackSong. Requiere haber ejecutado compilar.bat antes.
cd /d "%~dp0"
if not exist dist\PackSong.jar (
    echo Falta dist\PackSong.jar. Ejecuta primero compilar.bat
    pause
    exit /b 1
)
start "PackSong" javaw -jar dist\PackSong.jar
