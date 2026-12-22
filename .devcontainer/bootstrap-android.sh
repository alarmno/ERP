#!/usr/bin/env bash
set -Eeuo pipefail

SDK_ROOT="${ANDROID_HOME:-/opt/android-sdk}"
CMDLINE_TOOLS_VERSION="11076708"
ARCHIVE="/tmp/android-commandlinetools.zip"
WORK="/tmp/android-commandlinetools"

mkdir -p "$SDK_ROOT/cmdline-tools" "$WORK"
if [[ ! -x "$SDK_ROOT/cmdline-tools/latest/bin/sdkmanager" ]]; then
  curl --fail --location --retry 3 \
    "https://dl.google.com/android/repository/commandlinetools-linux-${CMDLINE_TOOLS_VERSION}_latest.zip" \
    --output "$ARCHIVE"
  unzip -q -o "$ARCHIVE" -d "$WORK"
  rm -rf "$SDK_ROOT/cmdline-tools/latest"
  mv "$WORK/cmdline-tools" "$SDK_ROOT/cmdline-tools/latest"
fi

export ANDROID_HOME="$SDK_ROOT"
export ANDROID_SDK_ROOT="$SDK_ROOT"
export PATH="$SDK_ROOT/cmdline-tools/latest/bin:$SDK_ROOT/platform-tools:$SDK_ROOT/emulator:$PATH"

yes | sdkmanager --licenses >/dev/null
bash .github/scripts/install-android-sdk.sh
bash .github/scripts/verify-android-environment.sh

echo "AQ_SANADAT_CODESPACE_READY sdk=$ANDROID_HOME java=$(java -version 2>&1 | head -n 1)"
