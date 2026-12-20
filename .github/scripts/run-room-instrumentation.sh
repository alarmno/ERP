#!/usr/bin/env bash
set -Eeuo pipefail

SERIAL="${ANDROID_SERIAL:-emulator-5554}"
DIAGNOSTICS_DIR="app/build/outputs/ci-diagnostics"
mkdir -p "$DIAGNOSTICS_DIR"

capture_diagnostics() {
  local exit_code=$?
  if (( exit_code != 0 )); then
    mkdir -p "$DIAGNOSTICS_DIR"
    adb devices -l > "$DIAGNOSTICS_DIR/adb-devices.txt" 2>&1 || true
    adb -s "$SERIAL" logcat -d -b all -v threadtime > "$DIAGNOSTICS_DIR/emulator-logcat.txt" 2>&1 || true
    grep -E "AndroidRuntime|AndroidJUnitRunner|TestRunner|FATAL EXCEPTION|NoClassDefFoundError|ClassNotFoundException|SanadatDatabaseTest|Process .* died" "$DIAGNOSTICS_DIR/emulator-logcat.txt" | tail -n 400 || true
    find app/build/reports/androidTests app/build/outputs/androidTest-results -maxdepth 7 -type f -print 2>/dev/null || true
  fi
  exit "$exit_code"
}
trap capture_diagnostics EXIT

adb start-server
for attempt in $(seq 1 90); do
  state="$(adb -s "$SERIAL" get-state 2>/dev/null || true)"
  boot="$(adb -s "$SERIAL" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)"
  if [[ "$state" == "device" && "$boot" == "1" ]]; then
    break
  fi
  sleep 2
done

state="$(adb -s "$SERIAL" get-state 2>/dev/null || true)"
boot="$(adb -s "$SERIAL" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)"
if [[ "$state" != "device" || "$boot" != "1" ]]; then
  echo "Android emulator did not reach a ready state (serial=$SERIAL, state=$state, boot=$boot)." >&2
  exit 1
fi

echo "Android emulator boot completed on $SERIAL"
adb -s "$SERIAL" shell getprop ro.build.version.sdk

./gradlew :app:connectedDebugAndroidTest --stacktrace --no-daemon

python3 - <<'PY'
from pathlib import Path
import sys
import xml.etree.ElementTree as ET

result_dir = Path("app/build/outputs/androidTest-results/connected/debug")
reports = sorted(result_dir.rglob("TEST-*.xml")) if result_dir.exists() else []
if not reports:
    print(f"ERROR: no instrumentation XML reports found under {result_dir}", file=sys.stderr)
    sys.exit(1)

total_tests = total_failures = total_errors = 0
for report in reports:
    try:
        root = ET.parse(report).getroot()
    except ET.ParseError as exc:
        print(f"ERROR: invalid test report {report}: {exc}", file=sys.stderr)
        sys.exit(1)
    suites = [root] if root.tag == "testsuite" else list(root.findall(".//testsuite"))
    for suite in suites:
        tests = int(suite.attrib.get("tests", "0"))
        failures = int(suite.attrib.get("failures", "0"))
        errors = int(suite.attrib.get("errors", "0"))
        total_tests += tests
        total_failures += failures
        total_errors += errors
        print(f"{report.name}: tests={tests}, failures={failures}, errors={errors}")

print(f"ROOM_INSTRUMENTATION_TOTAL tests={total_tests}, failures={total_failures}, errors={total_errors}")
if total_tests < 1 or total_failures or total_errors:
    sys.exit(1)
PY
