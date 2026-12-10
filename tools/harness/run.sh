#!/usr/bin/env bash
# Runs the engine checks on a plain JVM, so CI tests the real generator, light engine and save
# format without a device or an emulator.
set -euo pipefail
cd "$(dirname "$0")/../.."

out=build/harness
rm -rf "$out"
mkdir -p "$out"

# Everything the engine does outside rendering and the Android shell is plain Java, so the
# classes that import no Android type can be compiled and run here.
mapfile -t sources < <(grep -L -E '^import (android|javax\.microedition)' \
    $(find app/src/main/java/dev/opencraft -name '*.java') | sort)

echo "compiling ${#sources[@]} engine classes"
javac -nowarn -d "$out" "${sources[@]}" tools/harness/EngineChecks.java
java -cp "$out" dev.opencraft.harness.EngineChecks
