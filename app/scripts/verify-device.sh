#!/usr/bin/env bash
set -euo pipefail
root="$(cd "$(dirname "$0")/.." && pwd)"
out="$root/device-verification"
mkdir -p "$out/screenshots"
# Remove stale captures so a successful gate requires fresh emulator output.
rm -f "$out/screenshots/"*.png
pkg=in.edu.jdsgcollege.bokakhat
trap 'adb logcat -d -t 1500 > "$out/logcat.txt" || true' EXIT
adb wait-for-device
adb shell input keyevent 82
adb shell wm size 1080x2400
adb shell wm density 420
adb install -r "$root/app/build/outputs/apk/debug/app-debug.apk"
adb install -r "$root/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk"
adb shell pm clear "$pkg"
set +e
adb shell am instrument -w -r "$pkg.test/androidx.test.runner.AndroidJUnitRunner" | tee "$out/instrumentation.txt"
instrument_status=${PIPESTATUS[0]}
set -e
remote="/sdcard/Android/data/$pkg/files/screenshots"
# Pull what was captured even when instrumentation fails, for diagnosis.
adb pull "$remote/." "$out/screenshots/" || true
test "$instrument_status" -eq 0
grep -Eq 'OK \([3-9][0-9]* tests?\)|OK \([1-9][0-9]+ tests?\)' "$out/instrumentation.txt"
if grep -Eq 'FAILURES!!!|INSTRUMENTATION_FAILED|INSTRUMENTATION_ABORTED' "$out/instrumentation.txt"; then exit 1; fi
for name in 01-home 02-notices 03-notices-demo 04-notice-detail 05-campus 06-about 07-account 08-auth 09-student-profile 10-teacher-profile 11-settings 12-home-dark; do
  if [[ ! -s "$out/screenshots/$name.png" ]]; then
    adb exec-out run-as "$pkg" cat "$remote/$name.png" > "$out/screenshots/$name.png"
  fi
  test -s "$out/screenshots/$name.png"
done
python3 - "$out/screenshots" <<'PY'
import pathlib, struct, sys, zlib
directory = pathlib.Path(sys.argv[1])
for path in sorted(directory.glob("*.png")):
    data = path.read_bytes()
    assert data.startswith(b"\x89PNG\r\n\x1a\n"), f"Invalid PNG: {path}"
    pos = 8
    end = False
    dimensions = None
    while pos + 12 <= len(data):
        n, = struct.unpack_from(">I", data, pos)
        kind = data[pos+4:pos+8]
        chunk = data[pos+8:pos+8+n]
        assert pos+12+n <= len(data), f"Truncated PNG: {path}"
        crc, = struct.unpack_from(">I", data, pos+8+n)
        assert zlib.crc32(kind+chunk) == crc, f"Corrupt PNG: {path}"
        if kind == b"IHDR":
            dimensions = struct.unpack_from(">II", chunk)
        if kind == b"IEND":
            end = True
            break
        pos += 12+n
    assert end and dimensions == (1080, 2400), f"Unexpected screenshot dimensions or incomplete PNG: {path}: {dimensions}"
    print(path.name, dimensions)
PY
