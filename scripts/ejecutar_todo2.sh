#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

# Parámetros de prueba para forzar casos que no cumplan (ajústalos según tu política)
MIN_CREDITOS="${1:-1}"
MAX_CREDITOS="${2:-4}"

OUTPUT_DIR="$ROOT_DIR/Output"
CATALOGO_JSON="$OUTPUT_DIR/catalogoExp.json"
SALIDA_PROLOG="$OUTPUT_DIR/resultado.json"
JAVA_SRC_DIR="$ROOT_DIR/java/src"
JAVA_OUT_DIR="$ROOT_DIR/java/build/classes"

mkdir -p "$OUTPUT_DIR" "$JAVA_OUT_DIR"

echo "=========================================="
echo "1. Ejecutando etapa C"
echo "=========================================="
if [ -f "CMakeLists.txt" ]; then
    cmake -S "$ROOT_DIR" -B "$ROOT_DIR/build"
    cmake --build "$ROOT_DIR/build"
    if [ -x "$ROOT_DIR/build/Debug/CreadorDeHorarios.exe" ]; then
        "$ROOT_DIR/build/Debug/CreadorDeHorarios.exe"
    elif [ -x "$ROOT_DIR/build/CreadorDeHorarios.exe" ]; then
        "$ROOT_DIR/build/CreadorDeHorarios.exe"
    elif [ -x "$ROOT_DIR/build/CreadorDeHorarios" ]; then
        "$ROOT_DIR/build/CreadorDeHorarios"
    fi
fi

echo "=========================================="
echo "2. Ejecutando etapa Racket (prueba)"
echo "=========================================="
racket "$ROOT_DIR/main.rkt" "$MIN_CREDITOS" "$MAX_CREDITOS" || racket "$ROOT_DIR/main.rkt"

echo "=========================================="
echo "3. Ejecutando etapa Prolog (prueba)"
echo "=========================================="
swipl -q -s "$ROOT_DIR/main.pl" \
      -g "main, halt." \
      -t "halt(1)"

if [ -f "$SALIDA_PROLOG" ]; then
    echo "--- Resumen en $SALIDA_PROLOG ---"
    grep -o '"cumple"[[:space:]]*:[[:space:]]*false' "$SALIDA_PROLOG" | wc -l | xargs -I{} echo "Casos con \"cumple\": false -> {}"
    grep -o '"cumple"[[:space:]]*:[[:space:]]*true' "$SALIDA_PROLOG" | wc -l | xargs -I{} echo "Casos con \"cumple\": true  -> {}"
fi

echo "=========================================="
echo "4. Compilando y ejecutando Java"
echo "=========================================="
mapfile -t JAVA_FILES < <(find "$JAVA_SRC_DIR" -type f -name "*.java")
if [ ${#JAVA_FILES[@]} -eq 0 ]; then
    echo "No se encontraron archivos .java en $JAVA_SRC_DIR" >&2
    exit 1
fi

javac -encoding UTF-8 -d "$JAVA_OUT_DIR" "${JAVA_FILES[@]}"

MAIN_CLASS="Main"
if grep -rn "public static void main" "$JAVA_SRC_DIR" | head -n 1 | grep -q "package "; then
    PKG=$(grep -h "^package " "$JAVA_SRC_DIR/Main.java" 2>/dev/null | sed -E 's/package[[:space:]]+([^;]+);/\1/' | tr -d '\r')
    if [ -n "$PKG" ]; then
        MAIN_CLASS="${PKG}.Main"
    fi
fi

java -cp "$JAVA_OUT_DIR" "$MAIN_CLASS" --prolog "$SALIDA_PROLOG" --catalogo "$CATALOGO_JSON"