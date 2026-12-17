#!/usr/bin/env bash
set -euo pipefail
mkdir -p instrumentation-results
trap 'adb logcat -d -t 2000 > instrumentation-results/logcat.txt 2>&1 || true' EXIT
shopt -s nullglob
app=(ci-apks/app/*.apk)
test=(ci-apks/test/*.apk)
[[ ${#app[@]} -eq 1 && ${#test[@]} -eq 1 ]] || { echo "Expected exactly one app and one test APK"; exit 1; }
adb install -t ci-apks/previous/*.apk
pkg=com.wallpaperstudio.debug
adb shell run-as "$pkg" touch files-preserved
adb shell dumpsys package "$pkg" | grep -F "versionCode=$((APP_VERSION_CODE-1)) "
adb install -r -t "${app[0]}"
adb shell dumpsys package "$pkg" | grep -F "versionCode=$APP_VERSION_CODE "
adb shell run-as "$pkg" cat files-preserved
echo "Upgrade preserved application data"
adb install -t "${test[0]}"
component="$(adb shell pm list instrumentation | tr -d '\r' | awk '/target=com\.wallpaperstudio\.debug\)/ {sub(/^instrumentation:/,"",$1); print $1}')"
[[ "$component" == com.wallpaperstudio.debug.test/androidx.test.runner.AndroidJUnitRunner ]] || { echo "Unexpected instrumentation: $component"; exit 1; }
adb shell am instrument -w "$component" | tr -d '\r' | tee instrumentation-results/results.txt
if grep -Eq 'FAILURES!!!|INSTRUMENTATION_FAILED|INSTRUMENTATION_ABORTED|Process crashed|shortMsg=' instrumentation-results/results.txt; then
  exit 1
fi
count="$(sed -nE 's/^OK \(([0-9]+) tests?\)[[:space:]]*$/\1/p' instrumentation-results/results.txt)"
[[ "$count" =~ ^[0-9]+$ ]] && (( count >= 12 )) || { echo "Expected at least twelve successful tests"; exit 1; }
echo "Verified $count instrumentation tests."

