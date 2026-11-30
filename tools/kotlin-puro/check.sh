#!/usr/bin/env sh
set -eu

ROOT="$(CDPATH= cd -- "$(dirname -- "$0")/../.." && pwd)"
TMP="$(mktemp -d)"
trap 'rm -rf "$TMP"' EXIT HUP INT TERM

command -v kotlinc >/dev/null 2>&1 || {
    echo "Error: no se encontró kotlinc en PATH" >&2
    exit 127
}

kotlinc \
    "$ROOT/app/src/main/java/com/zabletmist/listacompras/data/Modelos.kt" \
    "$ROOT/app/src/main/java/com/zabletmist/listacompras/ui/Formato.kt" \
    "$ROOT/tools/kotlin-puro/SmokeTest.kt" \
    -include-runtime \
    -d "$TMP/kotlin-puro-check.jar"

java -jar "$TMP/kotlin-puro-check.jar"
