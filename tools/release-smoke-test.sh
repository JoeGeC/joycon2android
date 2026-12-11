#!/usr/bin/env bash
# Installs an APK on the one connected device, launches it, and passes only once the
# main screen is showing and the app is still alive. Usage: release-smoke-test.sh <apk>
set -euo pipefail

apk=${1:?usage: release-smoke-test.sh <apk>}
package=com.joegec.joycon2android
marker='content-desc="Settings"' # the main screen's top-bar settings button
timeout_seconds=${SMOKE_TIMEOUT_SECONDS:-60}
dump=$(mktemp)
dump_error=
trap 'rm -f "$dump"' EXIT

fail() {
  echo "FAIL: $1" >&2
  echo "--- crash log ---" >&2
  adb logcat -d -b crash >&2 || true
  echo "--- last screen ---" >&2
  cat "$dump" >&2 || true
  exit 1
}

adb wait-for-device
# -g grants runtime permissions, so the notification onboarding and BLE prompts stay away.
if ! install_output=$(adb install -r -g "$apk" 2>&1); then
  echo "$install_output" >&2
  if grep -q INSTALL_FAILED_UPDATE_INCOMPATIBLE <<<"$install_output"; then
    echo "A copy signed with another key is installed: run 'adb uninstall $package' first." >&2
  fi
  exit 1
fi

adb shell am force-stop "$package"
adb logcat -c -b crash
adb shell am start -n "$package/.MainActivity" >/dev/null

deadline=$((SECONDS + timeout_seconds))
while ((SECONDS < deadline)); do
  sleep 2
  adb shell pidof "$package" >/dev/null || fail "the app is not running"
  adb shell rm -f /sdcard/smoke.xml
  # uiautomator dump can exit 0 without writing the file; retry rather than let set -e end the run.
  if ! dump_error=$(adb shell uiautomator dump /sdcard/smoke.xml 2>&1) ||
    ! adb shell cat /sdcard/smoke.xml >"$dump" 2>/dev/null; then
    continue
  fi
  if grep -q "package=\"$package\"" "$dump" && grep -q "$marker" "$dump"; then
    sleep 3
    adb shell pidof "$package" >/dev/null || fail "the app died after showing the main screen"
    echo "PASS: the main screen is showing"
    exit 0
  fi
done
fail "the main screen did not appear within ${timeout_seconds}s (last uiautomator output: ${dump_error:-none})"
