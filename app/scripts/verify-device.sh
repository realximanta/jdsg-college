#!/usr/bin/env bash
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
out="$root/device-verification"
mkdir -p "$out/screenshots"
pkg=in.edu.jdsgcollege.bokakhat
trap 'adb logcat -d -t 1500 > "$out/logcat.txt" || true' EXIT
adb shell wm size 1080x2400
adb shell wm density 420
adb install -r "$root/app/build/outputs/apk/debug/app-debug.apk"
adb install -r "$root/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk"
adb shell pm clear "$pkg"
set +e
adb shell am instrument -w -r "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "$out/instrumentation.txt"
instrument_status=${PIPESTATUS[0]}
set -e
adb pull "/sdcard/Android/data/$pkg/files/screenshots/." "$out/screenshots/" || true
test "$instrument_status" -eq 0
grep -Eq 'OK \([0-9]+ tests?\)' "$out/instrumentation.txt"
if grep -Eq 'FAILURES!!!|INSTRUMENTATION_FAILED|INSTRUMENTATION_ABORTED' "$out/instrumentation.txt"; then exit 1; fi
for name in 01-home 02-notices 03-notices-demo 04-notice-detail 05-campus 06-about 07-account 08-auth 09-student-profile 10-teacher-profile 11-settings 12-home-dark; do
  test -s "$out/screenshots/$name.png"
done
