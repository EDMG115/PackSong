@echo off
rem ============================================================
rem  PackSong: compila la GUI (Java) y, si hay compilador de
rem  Mercury, tambien el motor. Todo queda en la carpeta dist\
rem ============================================================
setlocal
cd /d "%~dp0"

echo === Interfaz grafica (Java Swing) ===
call gui\compilar.bat
if errorlevel 1 exit /b 1

echo.
echo === Motor (Mercury) ===
if exist "C:\mercury\bin" set "PATH=C:\mercury\bin;C:\msys64\ucrt64\bin;%PATH%"
where mercury >nul 2>nul
if errorlevel 1 (
    echo No se encontro el compilador de Mercury ^(mercury.bat^).
    echo Compila el motor desde la terminal MSYS2 UCRT64 con:  mercury/compilar.sh
    exit /b 0
)
call mercury\compilar.bat
