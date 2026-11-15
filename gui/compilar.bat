@echo off
rem ============================================================
rem  Compila la interfaz grafica de PackSong (Java Swing).
rem  Requiere JDK 17 o superior.
rem  Resultado: ..\dist\PackSong.jar
rem ============================================================
setlocal EnableDelayedExpansion
cd /d "%~dp0"

rem --- Localizar javac y jar --------------------------------------
rem El instalador de Oracle solo pone java y javac en el PATH (javapath),
rem asi que jar.exe se busca en JAVA_HOME o en "Program Files\Java".
set "JAVAC=javac"
set "JAR="
where jar >nul 2>nul && set "JAR=jar"
if not defined JAR if defined JAVA_HOME if exist "%JAVA_HOME%\bin\jar.exe" (
    set "JAR=%JAVA_HOME%\bin\jar.exe"
    set "JAVAC=%JAVA_HOME%\bin\javac.exe"
)
if not defined JAR for /d %%d in ("%ProgramFiles%\Java\jdk*") do (
    if exist "%%d\bin\jar.exe" (
        set "JAR=%%d\bin\jar.exe"
        set "JAVAC=%%d\bin\javac.exe"
    )
)
if not defined JAR (
    echo No se encontro jar.exe. Instala un JDK 17+ o define JAVA_HOME.
    goto :error
)

rem --- Compilar ---------------------------------------------------
if exist build rmdir /s /q build
mkdir build\classes

rem Lista de fuentes (con diagonales normales para el archivo @ de javac)
(for /r src %%f in (*.java) do (
    set "f=%%f"
    echo "!f:\=/!"
)) > build\fuentes.txt

"%JAVAC%" --release 17 -encoding UTF-8 -Xlint:unchecked,deprecation,rawtypes -d build\classes @build\fuentes.txt
if errorlevel 1 goto :error

xcopy /e /i /y /q recursos build\classes >nul

rem --- Empaquetar -------------------------------------------------
if not exist ..\dist mkdir ..\dist
"%JAR%" --create --file ..\dist\PackSong.jar --main-class packsong.VentanaPrincipal -C build\classes .
if errorlevel 1 goto :error

echo.
echo GUI compilada: dist\PackSong.jar
exit /b 0

:error
echo.
echo *** Error al compilar la GUI ***
exit /b 1
