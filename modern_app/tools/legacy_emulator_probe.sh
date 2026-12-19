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

# ---- IME runtime test ----
IME=$PKG/com.android.inputmethod.latin.DictionaryEditor
adb shell ime enable $IME > "$OUT/ime-enable.txt" 2>&1
adb shell ime set $IME >> "$OUT/ime-enable.txt" 2>&1
adb shell settings get secure default_input_method > "$OUT/ime-default.txt"
adb shell ime list -s >> "$OUT/ime-default.txt"
adb shell input keyevent KEYCODE_HOME
adb shell am start -a android.intent.action.INSERT -t vnd.android.cursor.dir/contact > "$OUT/contact-start.txt" 2>&1
sleep 8
adb shell uiautomator dump /sdcard/ui0.xml >/dev/null 2>&1; adb pull /sdcard/ui0.xml "$OUT/ui0.xml" >/dev/null 2>&1
adb shell screencap -p /sdcard/t0.png && adb pull /sdcard/t0.png "$OUT/ime0.png" >/dev/null 2>&1
# tap the first EditText found in the UI dump
python3 - "$OUT/ui0.xml" > "$OUT/edit-tap.txt" <<'PY'
import re,sys
x=open(sys.argv[1],encoding='utf-8').read()
for m in re.finditer(r'<node[^>]*class="android.widget.EditText"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',x):
    a,b,c,d=map(int,m.groups()); print((a+c)//2,(b+d)//2); break
PY
cat "$OUT/edit-tap.txt"
read X Y < "$OUT/edit-tap.txt" || true
[ -n "${X:-}" ] && adb shell input tap $X $Y
sleep 5
adb shell screencap -p /sdcard/t1.png && adb pull /sdcard/t1.png "$OUT/ime1.png" >/dev/null 2>&1
adb shell dumpsys input_method > "$OUT/dumpsys-ime.txt" 2>&1
grep -E "mInputShown|mCurMethodId|mShowRequested|isInputViewShown|mCurId" "$OUT/dumpsys-ime.txt" | head -20 > "$OUT/ime-state.txt"
cat "$OUT/ime-state.txt"
adb shell wm size > "$OUT/wm-size.txt"
adb logcat -d -v threadtime > "$OUT/logcat-full.txt"
grep -nE "FATAL EXCEPTION|UnsatisfiedLink|InflateException|NotFoundException|LatinIME|DictionaryEditor|jni_latinime" "$OUT/logcat-full.txt" | head -80 > "$OUT/ime-log-summary.txt"
