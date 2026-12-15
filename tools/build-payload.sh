#!/bin/sh
# Builds the target-specific CVE-2026-43499 GhostLock payload and root helper
# from payload/src with the Android NDK. Runs in CI before Gradle packaging.
set -eu

SDK_ROOT="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-/usr/local/lib/android/sdk}}"
NDK="${ANDROID_NDK_HOME:-$SDK_ROOT/ndk/29.0.14206865}"
CC="$NDK/toolchains/llvm/prebuilt/linux-x86_64/bin/aarch64-linux-android35-clang"
test -x "$CC"

SRC=payload/src
APP=app/src/main/jniLibs/arm64-v8a/libcve43499payload.so
ROOT=app/src/main/jniLibs/arm64-v8a/libcve43499root.so
mkdir -p "$(dirname "$APP")" "$(dirname "$ROOT")"

"$CC" -DAPP_PAYLOAD=1 -fPIC -O2 -g0 -Wall -Wextra \
  -Wno-unused-parameter -Wno-sign-compare \
  -I"$SRC" -DTARGET_HEADER='"targets/a36xq-A366EXXSBCZG3/target.h"' \
  "$SRC/main.c" "$SRC/util.c" "$SRC/slide_app.c" "$SRC/fops.c" \
  "$SRC/pipe.c" "$SRC/root.c" "$SRC/preload.c" \
  -shared -pthread -o "$APP"

"$CC" -fPIE -pie -O2 -g0 -Wall -Wextra "$SRC/su_daemon.c" -ldl -o "$ROOT"

ls -l "$APP" "$ROOT"
sha256sum "$APP" "$ROOT"
