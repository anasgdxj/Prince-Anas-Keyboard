#!/usr/bin/env python3
"""Runtime smoke test for the reconstructed Prince Anas keyboard APK."""
from pathlib import Path
import subprocess
import sys
import time

OUT = Path("work/output")
OUT.mkdir(parents=True, exist_ok=True)
PKG = "com.anasgdxj.princekeyboard"
IME_COMPONENT = PKG + "/com.android.inputmethod.latin.DictionaryEditor"

def adb(*args, check=True, timeout=90):
    try:
        return subprocess.run(
            ["adb", *args], text=True, stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT, check=check, timeout=timeout
        ).stdout
    except subprocess.TimeoutExpired as exc:
        message = f"ADB_TIMEOUT after {timeout}s: adb {' '.join(args)}"
        if check:
            raise RuntimeError(message) from exc
        return message
    except subprocess.CalledProcessError as exc:
        output = exc.stdout or ""
        message = f"ADB_COMMAND_FAILED exit={exc.returncode}: adb {' '.join(args)}\\n{output}"
        raise RuntimeError(message) from exc

def save(name, value):
    (OUT / name).write_text(value, encoding="utf-8", errors="replace")

# Wait for the emulator transport and Android framework before launching.
adb("wait-for-device", timeout=180)
boot = adb("shell", "getprop", "sys.boot_completed", timeout=60).strip()
if boot != "1":
    raise RuntimeError("ANDROID_BOOT_NOT_COMPLETED: sys.boot_completed=" + boot)
print(adb("install", "-r", str(OUT / "Prince-Anas-Keyboard-phase1-release.apk"), timeout=240).strip())
adb("logcat", "-c")
launcher_component = PKG + "/com.android.inputmethod.latin.BackupPro"
launch_result = adb("shell", "am", "start", "-W", "-n", launcher_component, timeout=120)
save("initial-launch-result.txt", launch_result)
time.sleep(20)

startup = adb("logcat", "-d", "-v", "threadtime")
save("emulator-startup-logcat.txt", startup)
activity = adb("shell", "dumpsys", "activity", "activities")
save("activity-state.txt", activity)
ime = adb("shell", "ime", "list", "-a", "-s")
save("installed-input-methods.txt", ime)
ime_registered = IME_COMPONENT in {line.strip() for line in ime.splitlines()}
ime_enable_result = adb("shell", "ime", "enable", IME_COMPONENT, check=False)
ime_set_result = adb("shell", "ime", "set", IME_COMPONENT, check=False)
time.sleep(3)
default_ime = adb("shell", "settings", "get", "secure", "default_input_method", check=False).strip()
enabled_imes = adb("shell", "settings", "get", "secure", "enabled_input_methods", check=False).strip()
ime_dump = adb("shell", "dumpsys", "input_method", check=False)
save("input-method-state.txt", "\n".join((
    "COMPONENT=" + IME_COMPONENT,
    "REGISTERED=" + str(ime_registered),
    "ENABLE_RESULT=" + ime_enable_result,
    "SET_RESULT=" + ime_set_result,
    "DEFAULT_IME=" + default_ime,
    "ENABLED_IMES=" + enabled_imes,
    "DUMPSYS_HAS_COMPONENT=" + str(IME_COMPONENT in ime_dump),
)))
ime_active = (
    default_ime == IME_COMPONENT
    and IME_COMPONENT in enabled_imes
    and IME_COMPONENT in ime_dump
)

dump = adb("shell", "uiautomator", "dump", "--compressed", "/sdcard/window.xml", check=False, timeout=30)
tree = adb("exec-out", "cat", "/sdcard/window.xml", check=False, timeout=15)
if not tree.strip().startswith("<?xml"):
    tree = ""
save("window-hierarchy.xml", tree)
save("uiautomator-dump-command.txt", dump)

try:
    screen = subprocess.run(["adb", "exec-out", "screencap", "-p"],
                            stdout=subprocess.PIPE, stderr=subprocess.PIPE,
                            check=False, timeout=45)
    screen_data = screen.stdout
except subprocess.TimeoutExpired:
    screen_data = b""
(OUT / "runtime-screen.png").write_bytes(screen_data)

# Reach HomeActivity through the app's real first-run flow. It is intentionally
# not exported, so launching it directly with adb am start is an invalid test.
# Dismiss the emulator's occasional System UI ANR dialog ("Wait") if present,
# then tick the app's own "do not show this page again" checkbox. This stores
# click=1; relaunching the launcher must then route SwitchLangActivity to Home.
size = adb("shell", "wm", "size", check=False).strip()
match = __import__("re").search(r"(\d+)x(\d+)", size)
width, height = (int(match.group(1)), int(match.group(2))) if match else (320, 640)
adb("shell", "input", "tap", str(width // 2), str(int(height * 0.57)), check=False)
time.sleep(4)
adb("shell", "input", "tap", str(int(width * 0.5)), str(int(height * 0.86)), check=False)
time.sleep(3)
setup_after_checkbox = adb("shell", "dumpsys", "activity", "activities", check=False, timeout=30)
save("setup-after-checkbox-state.txt", setup_after_checkbox)
adb("shell", "am", "force-stop", PKG, check=False, timeout=10)
launch_result = adb("shell", "am", "start", "-W", "-n", launcher_component, check=False, timeout=120)
save("home-activity-launch.txt", launch_result)
time.sleep(15)
home_activity_state = adb("shell", "dumpsys", "activity", "activities", check=False, timeout=30)
save("home-activity-state.txt", home_activity_state)
home_resumed = [
    line.strip() for line in home_activity_state.splitlines()
    if "mResumedActivity" in line or "topResumedActivity" in line or "ResumedActivity:" in line
]
home_ok = any("com.Prince.Fahd.HomeActivity" in line for line in home_resumed)
try:
    home_screen = subprocess.run(["adb", "exec-out", "screencap", "-p"],
                                 stdout=subprocess.PIPE, stderr=subprocess.PIPE,
                                 check=False, timeout=45)
    home_screen_data = home_screen.stdout
except subprocess.TimeoutExpired:
    home_screen_data = b""
(OUT / "home-screen.png").write_bytes(home_screen_data)
home_screen_ok = (
    len(home_screen_data) > 10000
    and home_screen_data.startswith(bytes((137, 80, 78, 71, 13, 10, 26, 10)))
)
home_dump = adb("shell", "uiautomator", "dump", "--compressed", "/sdcard/home-window.xml",
                check=False, timeout=30)
home_tree = adb("exec-out", "cat", "/sdcard/home-window.xml", check=False, timeout=15)
if not home_tree.strip().startswith("<?xml"):
    home_tree = ""
save("home-window-hierarchy.xml", home_tree)

pids = adb("shell", "pidof", PKG, check=False).split()
proc_logs = "\n".join(adb("logcat", "-d", "-v", "threadtime", "--pid=" + p,
                          check=False) for p in pids)
save("app-process-logcat.txt", proc_logs)

resumed = [line.strip() for line in activity.splitlines()
           if "mResumedActivity" in line or "topResumedActivity" in line or "ResumedActivity:" in line]
expected_activity = any("com.Prince.Fahd.SwitchLangActivity" in line for line in resumed)
bad_markers = ("FATAL EXCEPTION", "Resources$NotFoundException",
               "ActivityNotFoundException", "FileNotFoundException")
bad = any(marker in proc_logs for marker in bad_markers)
expected_labels = ("تفعيل لوحة المفاتيح", "اختيار لوحة المفاتيح")
ui_ok = bool(tree) and all(label in tree for label in expected_labels)
expected_home_labels = (
    "كيبورد البرنس أنس",
    "اختصارات الكلمات",
    "الثيمات",
    "الإعدادات",
    "اللغات والزخرفة",
    "التحديثات والاختصارات",
)
home_ui_ok = bool(home_tree) and all(label in home_tree for label in expected_home_labels)
screen_ok = len(screen_data) > 10000 and screen_data.startswith(bytes((137, 80, 78, 71, 13, 10, 26, 10)))
process_ok = bool(pids)

print("APP_PIDS=" + ",".join(pids))
print("RESUMED_ACTIVITY=" + (" | ".join(resumed) if resumed else "NOT_FOUND"))
print("SETUP_SCREEN_ACTIVITY=" + ("PASS" if expected_activity else "FAIL"))
print("SETUP_SCREEN_WIDGETS=" + ("PASS" if ui_ok else "FAIL"))
print("INPUT_METHOD_REGISTERED=" + ("PASS" if ime_registered else "FAIL"))
print("INPUT_METHOD_CAN_BE_ENABLED_AND_SELECTED=" + ("PASS" if ime_active else "FAIL"))
print("HOME_ACTIVITY_RESUMED=" + ("PASS" if home_ok else "FAIL"))
print("HOME_LAUNCHED_THROUGH_FIRST_RUN_FLOW=" + ("PASS" if home_ok else "FAIL"))
print("HOME_SCREEN_CAPTURED=" + ("PASS" if home_screen_ok else "FAIL"))
print("HOME_UI_CONTENT=" + ("PASS" if home_ui_ok else "FAIL"))
print("APP_PROCESS_ALIVE=" + ("PASS" if process_ok else "FAIL"))
print("APP_FATAL_EXCEPTION=" + ("YES" if bad else "NO"))
print("UI_HIERARCHY_CAPTURED=" + ("YES" if bool(tree) else "NO"))
print("SCREENSHOT_CAPTURED=" + ("YES" if screen_ok else "NO"))
if bad:
    for line in proc_logs.splitlines():
        if any(marker in line for marker in bad_markers):
            print(line)
if not ui_ok:
    print("UI_TREE_PREVIEW=" + tree[:4000].replace("\n", " "))
if not home_ui_ok:
    print("HOME_UI_TREE_PREVIEW=" + home_tree[:5000].replace("\n", " "))
if not home_ok:
    print("HOME_START_RESULT=" + launch_result[:2000].replace("\n", " "))
    print("HOME_RESUMED_ACTIVITY=" + (" | ".join(home_resumed) if home_resumed else "NOT_FOUND"))
ok = process_ok and not bad and expected_activity and ime_registered and ime_active and screen_ok and home_ok and home_screen_ok and home_ui_ok
print("ANDROID_SETUP_AND_IME_SMOKE_TEST=" + ("PASS" if ok else "FAIL"))
sys.exit(0 if ok else 1)
