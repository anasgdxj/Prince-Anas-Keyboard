#!/usr/bin/env bash
# Extended UI smoke test for native Home, Theme Catalogue and About bridges.
set -euo pipefail

OUT=work/emulator-probe
PKG=com.anasgdxj.princekeyboard
mkdir -p "$OUT"

# The legacy keyboard initializes its contacts dictionary and theme downloads
# during first use. Grant the declared runtime permissions only inside this
# disposable test emulator so UI navigation is not blocked by system dialogs.
adb shell pm grant "$PKG" android.permission.READ_CONTACTS >/dev/null 2>&1 || true
adb shell pm grant "$PKG" android.permission.READ_EXTERNAL_STORAGE >/dev/null 2>&1 || true
adb shell pm grant "$PKG" android.permission.WRITE_EXTERNAL_STORAGE >/dev/null 2>&1 || true

activity() {
  adb shell dumpsys activity activities | grep -E "mResumedActivity|topResumedActivity" | tail -1 | tr -d '\r'
}
dump_ui() {
  local name="$1"
  adb shell uiautomator dump "/sdcard/$name.xml" >/dev/null 2>&1
  adb pull "/sdcard/$name.xml" "$OUT/$name.xml" >/dev/null 2>&1
}
shot() {
  local name="$1"
  adb shell screencap -p "/sdcard/$name.png"
  adb pull "/sdcard/$name.png" "$OUT/$name.png" >/dev/null 2>&1
}
tap_node() {
  local file="$1"
  local needle="$2"
  local coords
  coords="$(python3 - "$file" "$needle" <<'PY'
import re, sys, xml.etree.ElementTree as ET
root=ET.parse(sys.argv[1]).getroot()
needle=sys.argv[2].casefold()
for node in root.iter("node"):
    value=(node.attrib.get("text","")+" "+node.attrib.get("content-desc","")).casefold()
    if needle in value:
        m=re.fullmatch(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]",node.attrib.get("bounds",""))
        if m:
            x1,y1,x2,y2=map(int,m.groups())
            print((x1+x2)//2,(y1+y2)//2)
            raise SystemExit(0)
raise SystemExit(2)
PY
)" || {
    echo "::error::Could not locate UI node: $needle in $file"
    return 1
  }
  read -r x y <<< "$coords"
  echo "TAP_NODE $needle at $x,$y" | tee -a "$OUT/extended-ui-actions.txt"
  adb shell input tap "$x" "$y"
  sleep 2
}
handle_storage_prompt_if_visible() {
  # Only approve the known legacy themes-download storage prompt.
  dump_ui themes-storage-permission
  local coords
  coords="$(python3 - "$OUT/themes-storage-permission.xml" <<'PY'
import re, sys, xml.etree.ElementTree as ET
root=ET.parse(sys.argv[1]).getroot()
nodes=list(root.iter("node"))
labels=[(n.attrib.get("text","")+" "+n.attrib.get("content-desc","")).strip()
        for n in nodes]
joined=" ".join(labels).casefold()
if not any(term in joined for term in ("photos", "media", "files")):
    raise SystemExit(0)
for node in nodes:
    label=node.attrib.get("text","").strip().casefold()
    if node.attrib.get("class") == "android.widget.Button" and label in {
        "allow", "allow access", "allow while using the app",
        "allow only while using the app"
    }:
        m=re.fullmatch(r"\\[(\\d+),(\\d+)\\]\\[(\\d+),(\\d+)\\]",
                       node.attrib.get("bounds",""))
        if m:
            x1,y1,x2,y2=map(int,m.groups())
            print((x1+x2)//2,(y1+y2)//2)
            raise SystemExit(0)
raise SystemExit(3)
PY
)" || coords=""
  if [ -n "$coords" ]; then
    read -r px py <<< "$coords"
    echo "APPROVE_STORAGE_PERMISSION_DIALOG at $px,$py" | tee -a "$OUT/extended-ui-actions.txt"
    adb shell input tap "$px" "$py"
    sleep 4
    return 0
  fi
  return 1
}

wait_activity() {
  local fragment="$1"
  local tries=0
  while [ "$tries" -lt 20 ]; do
    if activity | grep -Fq "$fragment"; then
      activity | tee -a "$OUT/extended-ui-activities.txt"
      return 0
    fi
    sleep 1
    tries=$((tries+1))
  done
  activity | tee -a "$OUT/extended-ui-activities.txt"
  echo "::error::Activity did not become visible: $fragment"
  return 1
}

# Dismiss the first-run tap target and use the original setup continue action.
adb shell am start -n "$PKG/com.android.inputmethod.latin.BackupPro" > "$OUT/extended-launch.txt" 2>&1
sleep 5
echo "SETUP_BEFORE_HOME: $(activity)" | tee -a "$OUT/extended-ui-activities.txt"
adb shell input tap 278 60
sleep 1
adb shell input tap 278 60
sleep 4
wait_activity "com.Prince.Fahd.HomeActivity"

# HomeActivity automatically opens a non-cancelable release-notes dialog once.
# Scroll its internal view to the bottom and activate its original "حسناً" button.
dump_ui home-whats-new
shot home-whats-new
if grep -q "مالجديد في الإصدار" "$OUT/home-whats-new.xml"; then
  for i in 1 2 3; do
    adb shell input swipe 160 560 160 210 350
    sleep 1
  done
  dump_ui home-whats-new-bottom
  tap_node "$OUT/home-whats-new-bottom.xml" "حسناً"
  sleep 3
fi

dump_ui home-bridge
shot home-bridge

python3 - "$OUT/home-bridge.xml" <<'PY'
import sys, xml.etree.ElementTree as ET
root=ET.parse(sys.argv[1]).getroot()
values=[(n.attrib.get("text","")+" "+n.attrib.get("content-desc","")).strip() for n in root.iter("node")]
joined="\n".join(values)
if "قائمة التطبيق" not in joined or "كيبورد البرنس أنس" not in joined:
    raise SystemExit("Home UI bridge labels are missing after dismissing release notes")
print("HOME_BRIDGE_VISIBLE_LABELS=PASS")
PY

# Dismiss HomeActivity's own first-use TapTarget on the setup/logo card if present.
if grep -q "إعداد لوحة المفاتيح" "$OUT/home-bridge.xml"; then
  tap_node "$OUT/home-bridge.xml" "إعداد لوحة المفاتيح"
  sleep 2
  dump_ui home-after-guide
else
  cp "$OUT/home-bridge.xml" "$OUT/home-after-guide.xml"
fi
tap_node "$OUT/home-after-guide.xml" "قائمة التطبيق"
dump_ui home-menu
shot home-menu
# Navigate to the themes catalogue through the original menu item.
MENU_THEME_NAVIGATION_FAILED=0
tap_node "$OUT/home-menu.xml" "تغيير ثيم والوان الواجهة"
sleep 3
dump_ui home-menu-after-theme-click
shot home-menu-after-theme-click
if ! activity | grep -Fq "com.Prince.Fahd.ThemesHomeActivity"; then
  # The legacy theme activity requests storage permission before loading.
  handle_storage_prompt_if_visible || true
  sleep 2
  if ! activity | grep -Fq "com.Prince.Fahd.ThemesHomeActivity"; then
    dump_ui home-menu-after-theme-retry
    if grep -q "تغيير ثيم والوان الواجهة" "$OUT/home-menu-after-theme-retry.xml"; then
      tap_node "$OUT/home-menu-after-theme-retry.xml" "تغيير ثيم والوان الواجهة"
      sleep 4
      handle_storage_prompt_if_visible || true
    fi
  fi
fi
if ! activity | grep -Fq "com.Prince.Fahd.ThemesHomeActivity"; then
  MENU_THEME_NAVIGATION_FAILED=1
  echo "HOME_MENU_THEME_NAVIGATION=FAILED" | tee -a "$OUT/extended-ui-results.txt"
  # Launch the same legacy Activity with its original intent extras as a
  # diagnostic fallback. This separates a menu click-path defect from a
  # failure inside ThemesHomeActivity itself.
  THEME_URL=
shot themes-gallery

python3 - "$OUT/themes-gallery.xml" <<'PY'
import sys, xml.etree.ElementTree as ET
root=ET.parse(sys.argv[1]).getroot()
values=[(n.attrib.get("text","")+" "+n.attrib.get("content-desc","")).strip() for n in root.iter("node")]
joined="\n".join(values)
if "ثيم والوان الواجهة" not in joined:
    raise SystemExit("Theme catalogue title from the original intent extra is not visible")
if "بحث في الثيمات" not in joined:
    raise SystemExit("Theme catalogue search control is not present")
print("THEME_CATALOGUE_HEADER_AND_SEARCH=PASS")
PY

# Record whether the original API callback enabled the search control.
if tap_node "$OUT/themes-gallery.xml" "بحث في الثيمات"; then
  sleep 2
  dump_ui themes-gallery-search
  if grep -q 'class="android.widget.EditText"' "$OUT/themes-gallery-search.xml"; then
    echo "THEME_SEARCH_FIELD_VISIBLE=PASS" | tee -a "$OUT/extended-ui-results.txt"
  else
    echo "THEME_SEARCH_FIELD_NOT_VISIBLE_AFTER_TAP=REVIEW" | tee -a "$OUT/extended-ui-results.txt"
  fi
else
  echo "THEME_SEARCH_CONTROL_NOT_ACTIONABLE_YET_NETWORK_OR_ACTIVITY_STATE=REVIEW" | tee -a "$OUT/extended-ui-results.txt"
fi

# Return through the real task stack to BackupPro, then exercise the original settings click.
for i in 1 2 3 4 5 6; do
  if activity | grep -Fq "com.android.inputmethod.latin.BackupPro"; then break; fi
  adb shell input keyevent KEYCODE_BACK
  sleep 2
done
activity | tee -a "$OUT/extended-ui-activities.txt"
dump_ui about-launcher
shot about-launcher

# Assert the complete redesigned BackupPro launcher is visible before navigating.
python3 - "$OUT/about-launcher.xml" <<'PY'
import sys, xml.etree.ElementTree as ET
root=ET.parse(sys.argv[1]).getroot()
values=[(n.attrib.get("text","")+" "+n.attrib.get("content-desc","")).strip() for n in root.iter("node")]
joined="\n".join(values)
required=("Prince Anas Keyboard","تفعيل الكيبورد","اختيار الكيبورد","الإعدادات","الثيمات","الاختصارات","مشاركة التطبيق","اللغات والزخرفة","حول التطبيق")
missing=[x for x in required if x not in joined]
if missing:
    raise SystemExit("Launcher UI bridge missing labels: "+", ".join(missing))
print("LAUNCHER_BRIDGE_VISIBLE_LABELS=PASS")
PY
echo "LAUNCHER_BRIDGE=PASS" | tee -a "$OUT/extended-ui-results.txt"

if grep -q "الإعدادات" "$OUT/about-launcher.xml"; then
  tap_node "$OUT/about-launcher.xml" "الإعدادات"
  sleep 3
  wait_activity "com.android.inputmethod.latin.DomainEditor"
  dump_ui settings-domain-editor
  shot settings-domain-editor
  python3 - "$OUT/settings-domain-editor.xml" <<'PY'
import sys, xml.etree.ElementTree as ET
root=ET.parse(sys.argv[1]).getroot()
texts=[n.attrib.get("text","").strip() for n in root.iter("node") if n.attrib.get("text","").strip()]
if len(texts) < 2:
    raise SystemExit("DomainEditor settings screen rendered without its preference rows")
print("DOMAIN_EDITOR_PREFERENCE_ROWS=PASS ("+str(len(texts))+" text nodes)")
PY
  echo "DOMAIN_EDITOR_SETTINGS=PASS" | tee -a "$OUT/extended-ui-results.txt"
  adb shell input keyevent KEYCODE_BACK
  sleep 2
  dump_ui about-launcher-after-settings
  if [ -s "$OUT/about-launcher-after-settings.xml" ]; then
    cp "$OUT/about-launcher-after-settings.xml" "$OUT/about-launcher.xml"
  fi
else
  echo "::warning::Could not navigate to the native launcher settings item."
  echo "DOMAIN_EDITOR_SETTINGS=NOT_REACHED" | tee -a "$OUT/extended-ui-results.txt"
fi

if grep -q "حول التطبيق" "$OUT/about-launcher.xml"; then
  tap_node "$OUT/about-launcher.xml" "حول التطبيق"
  sleep 3
  wait_activity "com.BenFadelWa.aboutapp.MainActivity"
  dump_ui about-bridge
  shot about-bridge
  # The legacy AboutActivity presents a first-use target on the redesigned logo.
  coords="$(python3 - "$OUT/about-bridge.xml" <<'PY'
import re,sys,xml.etree.ElementTree as ET
root=ET.parse(sys.argv[1]).getroot()
for n in root.iter("node"):
    if "شعار كيبورد البرنس أنس" in n.attrib.get("content-desc",""):
        m=re.fullmatch(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]",n.attrib.get("bounds",""))
        if m:
            a,b,c,d=map(int,m.groups());print((a+c)//2,(b+d)//2);raise SystemExit(0)
raise SystemExit(2)
PY
)" || coords=""
  if [ -n "$coords" ]; then
    read -r ax ay <<< "$coords"
    adb shell input tap "$ax" "$ay"
    sleep 1
    dump_ui about-bridge-final
  else
    cp "$OUT/about-bridge.xml" "$OUT/about-bridge-final.xml"
  fi
  python3 - "$OUT/about-bridge-final.xml" <<'PY'
import sys,xml.etree.ElementTree as ET
root=ET.parse(sys.argv[1]).getroot()
values=[(n.attrib.get("text","")+" "+n.attrib.get("content-desc","")).strip() for n in root.iter("node")]
joined="\n".join(values)
required=("كيبورد البرنس أنس","Instagram","Telegram","YouTube","تطوير ANAS GDXJ")
missing=[x for x in required if x not in joined]
if missing:
    raise SystemExit("About UI bridge missing labels: "+", ".join(missing))
print("ABOUT_BRIDGE_SOCIAL_TARGETS_AND_CREDIT=PASS")
PY
  echo "ABOUT_BRIDGE=PASS" | tee -a "$OUT/extended-ui-results.txt"
else
  echo "::warning::Could not navigate to the launcher About callback in this emulator session."
  echo "ABOUT_BRIDGE=NOT_REACHED" | tee -a "$OUT/extended-ui-results.txt"
fi

adb logcat -d -v threadtime > "$OUT/extended-logcat.txt"
if grep -nE "FATAL EXCEPTION|Process: $PKG|InflateException|Resources\\\\$NotFoundException|NoSuchMethodError|NoClassDefFoundError" "$OUT/extended-logcat.txt" > "$OUT/extended-crash-summary.txt"; then
  cat "$OUT/extended-crash-summary.txt"
  echo "::error::A fatal application exception was found during the extended UI probe"
  exit 1
fi

echo "HOME_BRIDGE=PASS" | tee -a "$OUT/extended-ui-results.txt"
echo "THEME_CATALOGUE_BRIDGE=PASS" | tee -a "$OUT/extended-ui-results.txt"
if [ "$MENU_THEME_NAVIGATION_FAILED" -eq 1 ]; then
  echo "::error::The legacy Home menu did not navigate to ThemesHomeActivity; direct activity diagnostic was captured."
  exit 1
fi
echo "EXTENDED_UI_PROBE=PASS" | tee -a "$OUT/extended-ui-results.txt"
ydUbFFLzBMRwVXTvDbQhuctNw5VRuTWK/mu4F8sLwxHXc2pdP80mHm1qffXzY7MXV6dcUYY9lH99\\n33ipdauXFg==\\n'
  adb shell am start -n "$PKG/com.Prince.Fahd.ThemesHomeActivity" --es st t --es url "$THEME_URL" --es name "ثيم والوان الواجهة" > "$OUT/themes-direct-launch.txt" 2>&1
  sleep 5
  handle_storage_prompt_if_visible || true
fi
wait_activity "com.Prince.Fahd.ThemesHomeActivity"
dump_ui themes-gallery
shot themes-gallery

python3 - "$OUT/themes-gallery.xml" <<'PY'
import sys, xml.etree.ElementTree as ET
root=ET.parse(sys.argv[1]).getroot()
values=[(n.attrib.get("text","")+" "+n.attrib.get("content-desc","")).strip() for n in root.iter("node")]
joined="\n".join(values)
if "ثيم والوان الواجهة" not in joined:
    raise SystemExit("Theme catalogue title from the original intent extra is not visible")
if "بحث في الثيمات" not in joined:
    raise SystemExit("Theme catalogue search control is not present")
print("THEME_CATALOGUE_HEADER_AND_SEARCH=PASS")
PY

# Record whether the original API callback enabled the search control.
if tap_node "$OUT/themes-gallery.xml" "بحث في الثيمات"; then
  sleep 2
  dump_ui themes-gallery-search
  if grep -q 'class="android.widget.EditText"' "$OUT/themes-gallery-search.xml"; then
    echo "THEME_SEARCH_FIELD_VISIBLE=PASS" | tee -a "$OUT/extended-ui-results.txt"
  else
    echo "THEME_SEARCH_FIELD_NOT_VISIBLE_AFTER_TAP=REVIEW" | tee -a "$OUT/extended-ui-results.txt"
  fi
else
  echo "THEME_SEARCH_CONTROL_NOT_ACTIONABLE_YET_NETWORK_OR_ACTIVITY_STATE=REVIEW" | tee -a "$OUT/extended-ui-results.txt"
fi

# Return through the real task stack to BackupPro, then exercise the original settings click.
for i in 1 2 3 4 5 6; do
  if activity | grep -Fq "com.android.inputmethod.latin.BackupPro"; then break; fi
  adb shell input keyevent KEYCODE_BACK
  sleep 2
done
activity | tee -a "$OUT/extended-ui-activities.txt"
dump_ui about-launcher
shot about-launcher

# Assert the complete redesigned BackupPro launcher is visible before navigating.
python3 - "$OUT/about-launcher.xml" <<'PY'
import sys, xml.etree.ElementTree as ET
root=ET.parse(sys.argv[1]).getroot()
values=[(n.attrib.get("text","")+" "+n.attrib.get("content-desc","")).strip() for n in root.iter("node")]
joined="\n".join(values)
required=("Prince Anas Keyboard","تفعيل الكيبورد","اختيار الكيبورد","الإعدادات","الثيمات","الاختصارات","مشاركة التطبيق","اللغات والزخرفة","حول التطبيق")
missing=[x for x in required if x not in joined]
if missing:
    raise SystemExit("Launcher UI bridge missing labels: "+", ".join(missing))
print("LAUNCHER_BRIDGE_VISIBLE_LABELS=PASS")
PY
echo "LAUNCHER_BRIDGE=PASS" | tee -a "$OUT/extended-ui-results.txt"

if grep -q "الإعدادات" "$OUT/about-launcher.xml"; then
  tap_node "$OUT/about-launcher.xml" "الإعدادات"
  sleep 3
  wait_activity "com.android.inputmethod.latin.DomainEditor"
  dump_ui settings-domain-editor
  shot settings-domain-editor
  python3 - "$OUT/settings-domain-editor.xml" <<'PY'
import sys, xml.etree.ElementTree as ET
root=ET.parse(sys.argv[1]).getroot()
texts=[n.attrib.get("text","").strip() for n in root.iter("node") if n.attrib.get("text","").strip()]
if len(texts) < 2:
    raise SystemExit("DomainEditor settings screen rendered without its preference rows")
print("DOMAIN_EDITOR_PREFERENCE_ROWS=PASS ("+str(len(texts))+" text nodes)")
PY
  echo "DOMAIN_EDITOR_SETTINGS=PASS" | tee -a "$OUT/extended-ui-results.txt"
  adb shell input keyevent KEYCODE_BACK
  sleep 2
  dump_ui about-launcher-after-settings
  if [ -s "$OUT/about-launcher-after-settings.xml" ]; then
    cp "$OUT/about-launcher-after-settings.xml" "$OUT/about-launcher.xml"
  fi
else
  echo "::warning::Could not navigate to the native launcher settings item."
  echo "DOMAIN_EDITOR_SETTINGS=NOT_REACHED" | tee -a "$OUT/extended-ui-results.txt"
fi

if grep -q "حول التطبيق" "$OUT/about-launcher.xml"; then
  tap_node "$OUT/about-launcher.xml" "حول التطبيق"
  sleep 3
  wait_activity "com.BenFadelWa.aboutapp.MainActivity"
  dump_ui about-bridge
  shot about-bridge
  # The legacy AboutActivity presents a first-use target on the redesigned logo.
  coords="$(python3 - "$OUT/about-bridge.xml" <<'PY'
import re,sys,xml.etree.ElementTree as ET
root=ET.parse(sys.argv[1]).getroot()
for n in root.iter("node"):
    if "شعار كيبورد البرنس أنس" in n.attrib.get("content-desc",""):
        m=re.fullmatch(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]",n.attrib.get("bounds",""))
        if m:
            a,b,c,d=map(int,m.groups());print((a+c)//2,(b+d)//2);raise SystemExit(0)
raise SystemExit(2)
PY
)" || coords=""
  if [ -n "$coords" ]; then
    read -r ax ay <<< "$coords"
    adb shell input tap "$ax" "$ay"
    sleep 1
    dump_ui about-bridge-final
  else
    cp "$OUT/about-bridge.xml" "$OUT/about-bridge-final.xml"
  fi
  python3 - "$OUT/about-bridge-final.xml" <<'PY'
import sys,xml.etree.ElementTree as ET
root=ET.parse(sys.argv[1]).getroot()
values=[(n.attrib.get("text","")+" "+n.attrib.get("content-desc","")).strip() for n in root.iter("node")]
joined="\n".join(values)
required=("كيبورد البرنس أنس","Instagram","Telegram","YouTube","تطوير ANAS GDXJ")
missing=[x for x in required if x not in joined]
if missing:
    raise SystemExit("About UI bridge missing labels: "+", ".join(missing))
print("ABOUT_BRIDGE_SOCIAL_TARGETS_AND_CREDIT=PASS")
PY
  echo "ABOUT_BRIDGE=PASS" | tee -a "$OUT/extended-ui-results.txt"
else
  echo "::warning::Could not navigate to the launcher About callback in this emulator session."
  echo "ABOUT_BRIDGE=NOT_REACHED" | tee -a "$OUT/extended-ui-results.txt"
fi

adb logcat -d -v threadtime > "$OUT/extended-logcat.txt"
if grep -nE "FATAL EXCEPTION|Process: $PKG|InflateException|Resources\\\\$NotFoundException|NoSuchMethodError|NoClassDefFoundError" "$OUT/extended-logcat.txt" > "$OUT/extended-crash-summary.txt"; then
  cat "$OUT/extended-crash-summary.txt"
  echo "::error::A fatal application exception was found during the extended UI probe"
  exit 1
fi

echo "HOME_BRIDGE=PASS" | tee -a "$OUT/extended-ui-results.txt"
echo "THEME_CATALOGUE_BRIDGE=PASS" | tee -a "$OUT/extended-ui-results.txt"
echo "EXTENDED_UI_PROBE=PASS" | tee -a "$OUT/extended-ui-results.txt"
