#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

BUILD_TYPE="${1:-debug}"

case "$BUILD_TYPE" in
  debug)
    ./gradlew assembleDebug
    APK_PATH="app/build/outputs/apk/debug/app-debug.apk"
    ;;
  release)
    ./gradlew assembleRelease
    APK_PATH="app/build/outputs/apk/release/app-release-unsigned.apk"
    ;;
  *)
    echo "Usage: $0 [debug|release]"
    exit 1
    ;;
esac

if [[ -f "$APK_PATH" ]]; then
  cp "$APK_PATH" "$SCRIPT_DIR/"
  echo "APK built successfully: $SCRIPT_DIR/$(basename "$APK_PATH")"
else
  echo "Build finished, check app/build/outputs/apk/ for output."
fi
