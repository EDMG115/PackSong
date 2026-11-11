#!/bin/sh
# Ejecuta el motor con cada archivo de prueba y muestra la respuesta.
# Uso (desde la carpeta mercury, despues de compilar):  ./pruebas/probar.sh
cd "$(dirname "$0")"
MOTOR=../packsong
[ -f ../packsong.exe ] && MOTOR=../packsong.exe
for f in *.compra *.txt; do
    echo "=== $f"
    grep '^%' "$f" | sed 's/^% */   /'
    "$MOTOR" < "$f"
    echo
done
