#!/usr/bin/env bash
set -Eeuo pipefail

: "${ANDROID_HOME:?ANDROID_HOME must point to the Android SDK directory}"
SDKMANAGER="$(find "$ANDROID_HOME/cmdline-tools" -type f -name sdkmanager -print -quit)"
if [[ -z "$SDKMANAGER" || ! -x "$SDKMANAGER" ]]; then
  echo "Android sdkmanager was not found under $ANDROID_HOME/cmdline-tools." >&2
  exit 1
fi

printf 'y\ny\ny\ny\ny\ny\ny\ny\ny\ny\n' | "$SDKMANAGER" --licenses
"$SDKMANAGER" \
  "platform-tools" \
  "emulator" \
  "platforms;android-34" \
  "platforms;android-35" \
  "build-tools;35.0.0"

echo "Installed Android SDK packages:"
"$SDKMANAGER" --list_installed
