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

# ---- Dismiss the legacy tap-target tutorial overlay and capture the redesigned screens ----
for i in 1 2 3; do adb shell input tap 160 290; sleep 2; adb shell screencap -p /sdcard/d$i.png; adb pull /sdcard/d$i.png "$OUT/after-tutorial$i.png" >/dev/null 2>&1; done
adb shell dumpsys activity activities | grep -E "mResumedActivity" > "$OUT/resumed-after-tutorial.txt"

# ---- IME runtime test ----
IME=$PKG/com.android.inputmethod.latin.DictionaryEditor
adb shell ime enable $IME > "$OUT/ime-enable.txt" 2>&1
adb shell ime set $IME >> "$OUT/ime-enable.txt" 2>&1
adb shell settings get secure default_input_method > "$OUT/ime-default.txt"
adb shell ime list -s >> "$OUT/ime-default.txt"
adb shell input keyevent KEYCODE_HOME
cat > "$OUT/uitap.py" <<'PY'
import re,sys
# usage: uitap.py ui.xml edit|text:<substr>   -> prints "x y" center of first match
x=open(sys.argv[1],encoding='utf-8').read(); mode=sys.argv[2]
for m in re.finditer(r'<node [^>]*>',x):
    n=m.group(0)
    b=re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',n)
    if not b: continue
    ok = ('class="android.widget.EditText"' in n) if mode=='edit' else (mode[5:].lower() in (re.search(r'text="([^"]*)"',n).group(1)+' '+re.search(r'content-desc="([^"]*)"',n).group(1)).lower())
    if ok:
        a,bb,c,d=map(int,b.groups()); print((a+c)//2,(bb+d)//2); break
PY
dump() { adb shell uiautomator dump /sdcard/$1.xml >/dev/null 2>&1; adb pull /sdcard/$1.xml "$OUT/$1.xml" >/dev/null 2>&1; }
adb shell am start -n com.android.settings/.Settings > "$OUT/contact-start.txt" 2>&1
sleep 6; dump ui0
adb shell screencap -p /sdcard/t0.png && adb pull /sdcard/t0.png "$OUT/ime0.png" >/dev/null 2>&1
python3 "$OUT/uitap.py" "$OUT/ui0.xml" "text:search" > "$OUT/search-tap.txt"
read SX SY < "$OUT/search-tap.txt" || true
[ -n "${SX:-}" ] && adb shell input tap $SX $SY
sleep 4; dump ui1
python3 "$OUT/uitap.py" "$OUT/ui1.xml" edit > "$OUT/edit-tap.txt"
read X Y < "$OUT/edit-tap.txt" || true
cat "$OUT/edit-tap.txt"
[ -n "${X:-}" ] && adb shell input tap $X $Y
sleep 5
adb shell screencap -p /sdcard/t1.png && adb pull /sdcard/t1.png "$OUT/ime1.png" >/dev/null 2>&1
adb shell dumpsys input_method > "$OUT/dumpsys-ime.txt" 2>&1
grep -E "mInputShown|mCurMethodId|mShowRequested|isInputViewShown|mCurId" "$OUT/dumpsys-ime.txt" | head -20 > "$OUT/ime-state.txt"
cat "$OUT/ime-state.txt"
adb shell wm size > "$OUT/wm-size.txt"
adb logcat -d -v threadtime > "$OUT/logcat-full.txt"
grep -nE "FATAL EXCEPTION|UnsatisfiedLink|InflateException|NotFoundException|LatinIME|DictionaryEditor|jni_latinime" "$OUT/logcat-full.txt" | head -80 > "$OUT/ime-log-summary.txt"

# ---- Typing test (coordinates from the 320x640 emulator screenshot of the Arabic layout) ----
shot() { adb shell screencap -p /sdcard/$1.png; adb pull /sdcard/$1.png "$OUT/$1.png" >/dev/null 2>&1; }
edit_text() { dump $1; python3 - "$OUT/$1.xml" <<'PY'
import re,sys
x=open(sys.argv[1],encoding='utf-8').read()
m=re.search(r'<node [^>]*class="android.widget.EditText"[^>]*>',x)
print(re.search(r'text="([^"]*)"',m.group(0)).group(1) if m else "NO_EDITTEXT")
PY
}
tap() { adb shell input tap $1 $2; sleep 0.7; }
tap 102 495; tap 132 495; tap 161 495      # ب ل ا
edit_text ui_t1 > "$OUT/typed-1-letters.txt"; shot type1
tap 165 607                                # space
tap 190 495; tap 220 495                   # ت ن
edit_text ui_t2 > "$OUT/typed-2-space.txt"; shot type2
tap 290 552                                # delete
edit_text ui_t3 > "$OUT/typed-3-delete.txt"; shot type3
tap 120 607                                # language / mode key left of space
sleep 1; shot type4; dump ui_t4
tap 165 607; tap 60 495
edit_text ui_t5 > "$OUT/typed-5-after-switch.txt"; shot type5
tap 292 607                                # action key
sleep 1; shot type6
for f in typed-*.txt; do :; done; head -v -n1 "$OUT"/typed-*.txt
adb shell input tap $X $Y; sleep 3; shot reopen; adb shell dumpsys input_method | grep mInputShown | head -1 > "$OUT/ime-state-reopen.txt"
tap 25 607; sleep 1; shot sym1; edit_text ui_s1 > "$OUT/typed-6-symbols-key.txt"
tap 25 607; sleep 1
adb shell input swipe 100 607 250 607 300; sleep 2; shot lang1
tap 102 495; edit_text ui_l1 > "$OUT/typed-7-after-space-swipe.txt"; shot lang2
adb shell input swipe 250 607 100 607 300; sleep 2; shot lang3
adb shell input keyevent KEYCODE_BACK; sleep 1; shot hide1
adb shell dumpsys input_method | grep -E "mInputShown" | head -2 > "$OUT/ime-state-after-back.txt"
adb logcat -d -v threadtime > "$OUT/logcat-full.txt"
grep -nE "FATAL EXCEPTION|UnsatisfiedLink|InflateException|NotFoundException|Process: com.anasgdxj|compressed" "$OUT/logcat-full.txt" | head -40 > "$OUT/crash-summary2.txt"
cat "$OUT/crash-summary2.txt"

# ---- Theme system test: select each Prince Anas theme in the real skin selector, then render the keyboard ----
adb shell input keyevent KEYCODE_HOME
THEMES="الذهبي الملكي|الليل الكحلي|الأسود النقي|الفضي الفاخر|الرملي الدافئ|الفاتح الكلاسيكي"
n=0
IFS='|' read -ra TL <<< "$THEMES"
for T in "${TL[@]}"; do
  n=$((n+1))
  adb shell am start -a com.android.inputmethod.latin.INPUT_SKIN_SELECTOR > "$OUT/skin-start-$n.txt" 2>&1
  sleep 3; dump skin_ui_$n
  shot skin_list_$n
  if [ "$n" -eq 1 ]; then
    grep -Fq "Prince Anas Themes" "$OUT/skin_ui_$n.xml" || {
      echo "::error::The selector title was not updated"
      exit 1
    }
  fi
  python3 "$OUT/uitap.py" "$OUT/skin_ui_$n.xml" "text:$T" > "$OUT/skin-tap-$n.txt"
  read TX TY < "$OUT/skin-tap-$n.txt" || TX=""
  if [ -z "${TX:-}" ]; then adb shell input swipe 160 500 160 100 300; sleep 1; dump skin_ui_$n; python3 "$OUT/uitap.py" "$OUT/skin_ui_$n.xml" "text:$T" > "$OUT/skin-tap-$n.txt"; read TX TY < "$OUT/skin-tap-$n.txt" || TX=""; fi
  if [ -z "${TX:-}" ]; then
    echo "::error::Theme label not found in SkinSelector: $T"
    exit 1
  fi
  adb shell input tap "$TX" "$TY"
  sleep 2
  adb shell input keyevent KEYCODE_HOME
  adb shell am start -n com.android.settings/.Settings >/dev/null 2>&1; sleep 4
  dump th_ui_a; python3 "$OUT/uitap.py" "$OUT/th_ui_a.xml" "text:search" > "$OUT/th-search.txt"; read SX SY < "$OUT/th-search.txt" || true
  [ -n "${SX:-}" ] && adb shell input tap $SX $SY; sleep 3
  dump th_ui_b; python3 "$OUT/uitap.py" "$OUT/th_ui_b.xml" edit > "$OUT/th-edit.txt"; read EX EY < "$OUT/th-edit.txt" || true
  [ -n "${EX:-}" ] && adb shell input tap $EX $EY; sleep 3
  tap 102 495; tap 132 495; tap 161 495
  shot theme_$n
  adb shell dumpsys input_method | grep -E "mInputShown" | head -1 > "$OUT/theme-$n-ime-state.txt"
  adb shell input keyevent KEYCODE_BACK; adb shell input keyevent KEYCODE_BACK
  adb shell input keyevent KEYCODE_HOME
done
# persistence: kill the IME process, reopen a text field, the last theme must still be active
adb shell am force-stop $PKG; sleep 2
adb shell ime enable $IME; adb shell ime set $IME; sleep 2
adb shell am start -n com.android.settings/.Settings >/dev/null 2>&1; sleep 4
dump th_ui_a; python3 "$OUT/uitap.py" "$OUT/th_ui_a.xml" "text:search" > "$OUT/th-search.txt"; read SX SY < "$OUT/th-search.txt" || true
[ -n "${SX:-}" ] && adb shell input tap $SX $SY; sleep 3
dump th_ui_b; python3 "$OUT/uitap.py" "$OUT/th_ui_b.xml" edit > "$OUT/th-edit.txt"; read EX EY < "$OUT/th-edit.txt" || true
[ -n "${EX:-}" ] && adb shell input tap $EX $EY; sleep 4
shot theme_persist
adb logcat -d -v threadtime > "$OUT/logcat-full.txt"
grep -nE "FATAL EXCEPTION|Process: com.anasgdxj|InflateException|NotFoundException" "$OUT/logcat-full.txt" | head -20 > "$OUT/crash-summary3.txt"; cat "$OUT/crash-summary3.txt"
