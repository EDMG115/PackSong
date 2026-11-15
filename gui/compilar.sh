#!/bin/sh
# ============================================================
#  Compila la interfaz grafica de PackSong (Java Swing).
#  Para MSYS2, Git Bash, Linux o macOS. Requiere JDK 17+.
#  Resultado: ../dist/PackSong.jar
# ============================================================
set -e
cd "$(dirname "$0")"

rm -rf build
mkdir -p build/classes ../dist

JAR=jar
if ! command -v jar >/dev/null 2>&1 && [ -n "$JAVA_HOME" ]; then
    JAR="$JAVA_HOME/bin/jar"
fi

find src -name '*.java' > build/fuentes.txt
javac --release 17 -encoding UTF-8 -Xlint:unchecked,deprecation,rawtypes -d build/classes @build/fuentes.txt
cp -r recursos/. build/classes/
"$JAR" --create --file ../dist/PackSong.jar --main-class packsong.VentanaPrincipal -C build/classes .

echo "GUI compilada: dist/PackSong.jar"
