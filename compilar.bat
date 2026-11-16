@echo off
rem ============================================================
rem  PackSong: compila la interfaz grafica (Java).
rem  El motor se compila aparte, en la terminal MSYS2 UCRT64:
rem      cd mercury
rem      mmc --make --linkage static packsong
rem ============================================================
cd /d "%~dp0"
call gui\compilar.bat
