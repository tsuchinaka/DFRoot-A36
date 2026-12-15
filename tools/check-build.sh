#!/bin/sh
# Verifies that the release APK carries the expected official DFRoot chain
# markers and that the A36 module still declares a 6.6 vermagic. Runs in CI
# after assembleRelease.
set -eu

APK=app/build/outputs/apk/release/app-release.apk
test -f "$APK"

TMP=$(mktemp)
trap 'rm -f "$TMP"' EXIT
unzip -p "$APK" lib/arm64-v8a/libdfroot.so > "$TMP"
strings "$TMP" | grep -q '/vendor/bin/insmod'
strings "$TMP" | grep -q '/dev/dfm0'
strings "$TMP" | grep -q 'libbinderdebug.so'

unzip -p "$APK" lib/arm64-v8a/libbootstrap.so > "$TMP"
strings "$TMP" | grep -q '/data/local/tmp/.ksud-stage'
strings "$TMP" | grep -q '/data/adb/ksud'

test -f app/src/main/jni/ko/dfroot-android15-6.6.ko
strings app/src/main/jni/ko/dfroot-android15-6.6.ko | grep -q 'vermagic=6.6'
strings app/src/main/jni/ko/dfroot-android15-6.6.ko | grep -q 'task_defex_enforce'
strings app/src/main/jni/ko/dfroot-android15-6.6.ko | grep -q '/data/user_de/0/df.root/files/bootstrap'

echo "artifact checks OK"
