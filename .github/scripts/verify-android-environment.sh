#!/usr/bin/env bash
set -Eeuo pipefail
fail() { echo "ENVIRONMENT CHECK FAILED: $*" >&2; exit 1; }
command -v java >/dev/null 2>&1 || fail "Java is missing"
JAVA_VERSION="$(java -version 2>&1 | sed -n '1s/.*version "\([0-9]*\).*/\1/p')"
[[ "$JAVA_VERSION" == "17" ]] || fail "Expected JDK 17, found ${JAVA_VERSION:-unknown}"
: "${ANDROID_HOME:?ANDROID_HOME must be set}"
[[ -d "$ANDROID_HOME/platforms/android-34" ]] || fail "Missing Android platform 34"
[[ -d "$ANDROID_HOME/platforms/android-35" ]] || fail "Missing Android platform 35"
[[ -d "$ANDROID_HOME/build-tools/35.0.0" ]] || fail "Missing Android Build Tools 35.0.0"
[[ -x "./gradlew" ]] || fail "Gradle Wrapper executable ./gradlew is missing"
[[ -f "gradle/wrapper/gradle-wrapper.jar" ]] || fail "Gradle Wrapper JAR is missing"
WRAPPER_VERSION="$(./gradlew --version --no-daemon 2>&1 | sed -n 's/^Gradle \([0-9][^ ]*\)$/\1/p' | head -n 1)"
[[ "$WRAPPER_VERSION" == "8.13" ]] || fail "Expected Gradle Wrapper 8.13, found ${WRAPPER_VERSION:-unknown}"
echo "Environment verified: JDK $JAVA_VERSION, Gradle $WRAPPER_VERSION, Android API 34/35, Build Tools 35.0.0."
