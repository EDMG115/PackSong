@echo off
rem ============================================================
rem  Compila el motor de PackSong desde cmd.exe o PowerShell.
rem  En Windows el compilador de Mercury se llama "mercury"
rem  (mercury.bat), porque "mmc" choca con la Consola de
rem  Administracion de Microsoft.
rem  Requiere en el PATH:  C:\msys64\ucrt64\bin  y  C:\mercury\bin
rem  Resultado: packsong.exe (copiado tambien a ..\dist\)
rem ============================================================
setlocal
cd /d "%~dp0"

if exist "C:\msys64\ucrt64\bin" set "PATH=C:\msys64\ucrt64\bin;%PATH%"
if exist "C:\mercury\bin" set "PATH=C:\mercury\bin;%PATH%"

call mercury --make --linkage static packsong
if errorlevel 1 goto :error

if not exist ..\dist mkdir ..\dist
copy /y packsong.exe ..\dist\ >nul
echo Motor compilado y copiado a dist\
exit /b 0

:error
echo *** Error al compilar el motor de Mercury ***
exit /b 1
