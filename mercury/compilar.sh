#!/bin/sh
# ============================================================
#  Compila el motor de PackSong escrito en Mercury.
#  Ejecutar desde la terminal "MSYS2 UCRT64" (o Linux/macOS)
#  con el compilador de Mercury (mmc) en el PATH:
#      export PATH=/c/mercury/bin:$PATH
#      ./compilar.sh
#  Resultado: packsong.exe (copiado tambien a ../dist/)
# ============================================================
set -e
cd "$(dirname "$0")"

# --make resuelve las dependencias entre los cuatro modulos
# (packsong -> empacador -> reglas -> tipos) y genera el ejecutable.
# Con --linkage static el .exe no necesita las DLL de MSYS2.
mmc --make --linkage static packsong

mkdir -p ../dist
if [ -f packsong.exe ]; then
    cp packsong.exe ../dist/
else
    cp packsong ../dist/
fi
echo "Motor compilado y copiado a dist/"
