#!/usr/bin/env bash
set -euo pipefail

# Ubicarse siempre en la raíz del repositorio
ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

OUTPUT_DIR="$ROOT_DIR/Output"
CATALOGO_JSON="$OUTPUT_DIR/catalogoExp.json"
SALIDA_PROLOG="$OUTPUT_DIR/resultado.json"
JAVA_SRC_DIR="$ROOT_DIR/java/src"
JAVA_OUT_DIR="$ROOT_DIR/java/build/classes"

mkdir -p "$OUTPUT_DIR" "$JAVA_OUT_DIR"

echo "1. Compilando y ejecutando etapa C"
if [ -f "CMakeLists.txt" ]; then
    cmake -S "$ROOT_DIR" -B "$ROOT_DIR/build"
    cmake --build "$ROOT_DIR/build"
    # Ajusta el nombre del binario generado en build/ si difiere
    if [ -x "$ROOT_DIR/build/mainDePrueba" ]; then
        "$ROOT_DIR/build/mainDePrueba"
    elif [ -x "$ROOT_DIR/build/mainDePrueba.exe" ]; then
        "$ROOT_DIR/build/mainDePrueba.exe"
    fi
else
    gcc -O2 -Wall *.c -o "$ROOT_DIR/build/mainDePrueba"
    "$ROOT_DIR/build/mainDePrueba"
fi

echo "2. Ejecutando etapa Racket"
racket "$ROOT_DIR/main.rkt"

echo "3. Ejecutando etapa Prolog"
# Ajusta el predicado inicial de main.pl si tiene otro nombre o argumentos
swipl -q -s "$ROOT_DIR/main.pl" \
      -g "main, halt." \
      -t "halt(1)"

echo "4. Compilando y ejecutando Java (java/src)"
mapfile -t JAVA_FILES < <(find "$JAVA_SRC_DIR" -type f -name "*.java")
if [ ${#JAVA_FILES[@]} -eq 0 ]; then
    echo "No se encontraron archivos .java en $JAVA_SRC_DIR" >&2
    exit 1
fi

javac -encoding UTF-8 -d "$JAVA_OUT_DIR" "${JAVA_FILES[@]}"

# Si Main está en un paquete (ej. package principal;), usa principal.Main
MAIN_CLASS="Main"
if grep -rn "public static void main" "$JAVA_SRC_DIR" | head -n 1 | grep -q "package "; then
    PKG=$(grep -h "^package " "$JAVA_SRC_DIR/Main.java" 2>/dev/null | sed -E 's/package[[:space:]]+([^;]+);/\1/' | tr -d '\r')
    if [ -n "$PKG" ]; then
        MAIN_CLASS="${PKG}.Main"
    fi
fi

java -cp "$JAVA_OUT_DIR" "$MAIN_CLASS" --prolog "$SALIDA_PROLOG" --catalogo "$CATALOGO_JSON"