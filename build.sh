#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")"
if [ -z "${ANDROID_HOME:-}" ]; then export ANDROID_HOME="${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}"; fi
if [ ! -f "$ANDROID_HOME/platforms/android-35/android.jar" ]; then echo "Android SDK 35 saknas: $ANDROID_HOME" >&2; exit 1; fi
./bootstrap-wrapper.sh
./test.sh
./gradlew --no-daemon :app:assembleDebug
printf '\nAPK: %s/app/build/outputs/apk/debug/app-debug.apk\n' "$PWD"
