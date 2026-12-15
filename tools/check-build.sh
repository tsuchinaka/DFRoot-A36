#!/bin/sh
# Verifies that the release APK carries both CVE-2026-43499 GhostLock natives
# and the Samsung KernelSU late-load daemon asset. Runs in CI after
# assembleRelease.
set -eu

APK=app/build/outputs/apk/release/app-release.apk
test -f "$APK"

TMP=$(mktemp)
trap 'rm -f "$TMP"' EXIT
unzip -p "$APK" lib/arm64-v8a/libcve43499root.so > "$TMP"
test -s "$TMP"
strings "$TMP" | grep -q '/data/local/tmp/temp_su.sock'
strings "$TMP" | grep -q -- '--umh'

unzip -p "$APK" lib/arm64-v8a/libcve43499payload.so > "$TMP"
test -s "$TMP"
strings "$TMP" | grep -q 'a36xq-A366EXXSBCZG3'
strings "$TMP" | grep -q 'slide-kaslr-ok'

unzip -p "$APK" assets/ksud > "$TMP"
test -s "$TMP"
strings "$TMP" | grep -q 'late-load'

echo "artifact checks OK"
