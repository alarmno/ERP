#!/usr/bin/env bash
set -Eeuo pipefail

fail() { echo "ENVIRONMENT CHECK FAILED: $*" >&2; exit 1; }
echo "[environment] checking JDK"
command -v java >/dev/null 2>&1 || fail "Java is missing"
JAVA_VERSION="$(java -version 2>&1 | sed -n '1s/.*version "\([0-9]*\).*/\1/p')"
[[ "$JAVA_VERSION" == "17" ]] || fail "Expected JDK 17, found ${JAVA_VERSION:-unknown}"

echo "[environment] checking Android SDK roots"
: "${ANDROID_HOME:?ANDROID_HOME must be set}"
if [[ -n "${ANDROID_SDK_ROOT:-}" && "$ANDROID_SDK_ROOT" != "$ANDROID_HOME" ]]; then
  fail "ANDROID_SDK_ROOT and ANDROID_HOME must point to the same SDK"
fi
[[ -d "$ANDROID_HOME/platforms/android-34" ]] || fail "Missing Android platform 34"
[[ -d "$ANDROID_HOME/platforms/android-35" ]] || fail "Missing Android platform 35"
[[ -d "$ANDROID_HOME/build-tools/35.0.0" ]] || fail "Missing Android Build Tools 35.0.0"
[[ -x "$ANDROID_HOME/platform-tools/adb" ]] || fail "Missing Android platform-tools/adb"
[[ -x "$ANDROID_HOME/emulator/emulator" ]] || fail "Missing Android emulator executable"
[[ -x "$ANDROID_HOME/build-tools/35.0.0/aapt" ]] || fail "Missing aapt from Build Tools 35.0.0"

echo "[environment] checking Android command-line tools"
SDKMANAGER="$(find "$ANDROID_HOME/cmdline-tools" -type f -name sdkmanager -print -quit)"
[[ -n "$SDKMANAGER" && -x "$SDKMANAGER" ]] || fail "Android sdkmanager is missing"
"$ANDROID_HOME/platform-tools/adb" version >/dev/null
"$SDKMANAGER" --version >/dev/null 2>&1

echo "[environment] checking Gradle Wrapper"
[[ -x "./gradlew" ]] || fail "Gradle Wrapper executable ./gradlew is missing"
[[ -f "gradle/wrapper/gradle-wrapper.jar" ]] || fail "Gradle Wrapper JAR is missing"
[[ -f "gradle/wrapper/gradle-wrapper.properties" ]] || fail "Gradle Wrapper properties are missing"
WRAPPER_VERSION="$(./gradlew --version --no-daemon 2>&1 | sed -n 's/^Gradle \([0-9][^ ]*\)$/\1/p' | head -n 1)"
[[ "$WRAPPER_VERSION" == "8.13" ]] || fail "Expected Gradle Wrapper 8.13, found ${WRAPPER_VERSION:-unknown}"

echo "ENVIRONMENT_VERIFIED java=$JAVA_VERSION gradle=$WRAPPER_VERSION android_api=34,35 build_tools=35.0.0 emulator=present adb=present"
