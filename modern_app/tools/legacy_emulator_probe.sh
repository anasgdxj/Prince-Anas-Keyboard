#!/usr/bin/env bash
# Install the signed legacy-path APK on an emulator, launch it and collect real evidence.
set -u
OUT=work/emulator-probe; mkdir -p "$OUT"
PKG=com.anasgdxj.princekeyboard
APK=$(ls work/apk/*.apk | head -1)
adb wait-for-device
adb install -r "$APK" > "$OUT/install.txt" 2>&1; cat "$OUT/install.txt"
adb logcat -c
adb shell am start -W -n $PKG/com.android.inputmethod.latin.BackupPro > "$OUT/launch.txt" 2>&1
for i in 1 2 3 4 5 6; do
  sleep 4
  adb shell screencap -p /sdcard/s$i.png && adb pull /sdcard/s$i.png "$OUT/screen$i.png" >/dev/null 2>&1
  adb shell dumpsys activity activities | grep -E "mResumedActivity|topResumedActivity" >> "$OUT/resumed.txt"
done
adb logcat -d -v threadtime > "$OUT/logcat-full.txt"
grep -nE "FATAL EXCEPTION|AndroidRuntime|Process: |ANR|Caused by|UnsatisfiedLink|Resources\\\$NotFound|InflateException|died" "$OUT/logcat-full.txt" > "$OUT/crash-summary.txt" || true
adb shell ime list -a -s > "$OUT/ime-list.txt" 2>&1
cat "$OUT/crash-summary.txt" | head -60
