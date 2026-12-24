#!/usr/bin/env bash
set -euo pipefail

APP_NAME="yarolis-cam-pro"
TIMESTAMP="$(date +"%Y%m%d_%H%M")"
DIST_DIR="dist"

echo "Running Android unit tests..."
./gradlew testDebugUnitTest

echo "Building installable debug APK..."
./gradlew assembleDebug

mkdir -p "$DIST_DIR"
RAW_APK="$(find app/build/outputs/apk/debug -name "*.apk" -type f -print -quit)"
if [[ -z "$RAW_APK" ]]; then
  echo "No APK was generated." >&2
  exit 1
fi

FINAL_APK="$DIST_DIR/${APP_NAME}_${TIMESTAMP}.apk"
cp "$RAW_APK" "$FINAL_APK"
echo "APK ready: $FINAL_APK"
