#!/usr/bin/env bash
# Fails if an APK asks for network access. OwnMusic promises to have none (docs/TZ.md), and a library
# can add the permission through manifest merging without anyone noticing.
# Usage: scripts/check-no-internet.sh path/to/app.apk
set -euo pipefail

apk=$1
sdk=${ANDROID_HOME:?Set ANDROID_HOME to the Android SDK folder}
[ -f "$apk" ] || { echo "::error::APK not found: $apk"; exit 1; }

aapt2=$(find "$sdk/build-tools" -maxdepth 2 \( -name aapt2 -o -name aapt2.exe \) -type f | sort -V | tail -n 1)
[ -n "$aapt2" ] || { echo "::error::aapt2 not found under $sdk/build-tools"; exit 1; }

permissions=$("$aapt2" dump permissions "$apk")
echo "$permissions"
if grep -q "android\.permission\.INTERNET" <<< "$permissions"; then
  echo "::error::$apk requests android.permission.INTERNET. Find the library in the manifest merger report."
  exit 1
fi
echo "OK: no INTERNET permission"
