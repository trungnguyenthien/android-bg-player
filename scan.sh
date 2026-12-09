#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

echo "=== [1/4] ktlint (Kotlin Coding Style) ==="
./gradlew ktlintCheck

echo "=== [2/4] Kotlin Compile Check ==="
./gradlew compileDebugKotlin

echo "=== [3/4] Android Lint (Security, Correctness, Performance, Style) ==="
./gradlew lintDebug

echo "=== [4/4] Unit Tests ==="
./gradlew testDebugUnitTest

echo "All scans passed!"
