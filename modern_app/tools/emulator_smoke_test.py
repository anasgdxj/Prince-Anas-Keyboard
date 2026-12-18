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

def adb(*args, check=True):
    return subprocess.run(["adb", *args], text=True, stdout=subprocess.PIPE,
                          stderr=subprocess.STDOUT, check=check).stdout

def save(name, value):
    (OUT / name).write_text(value, encoding="utf-8", errors="replace")

print(adb("install", "-r", str(OUT / "Prince-Anas-Keyboard-phase1-release.apk")).strip())
adb("logcat", "-c")
adb("shell", "monkey", "-p", PKG, "1")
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

dump = adb("shell", "uiautomator", "dump", "--compressed", "/sdcard/window.xml", check=False)
tree = adb("exec-out", "cat", "/sdcard/window.xml", check=False)
if not tree.strip().startswith("<?xml"):
    tree = ""
save("window-hierarchy.xml", tree)
save("uiautomator-dump-command.txt", dump)

screen = subprocess.run(["adb", "exec-out", "screencap", "-p"],
                        stdout=subprocess.PIPE, stderr=subprocess.PIPE, check=False)
(OUT / "runtime-screen.png").write_bytes(screen.stdout)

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
expected_labels = ("تفعيل الكيبورد", "إختيار الكيبورد")
ui_ok = bool(tree) and all(label in tree for label in expected_labels)
screen_ok = len(screen.stdout) > 10000 and screen.stdout.startswith(b"\x89PNG\r\n\x1a\n")
process_ok = bool(pids)

print("APP_PIDS=" + ",".join(pids))
print("RESUMED_ACTIVITY=" + (" | ".join(resumed) if resumed else "NOT_FOUND"))
print("SETUP_SCREEN_ACTIVITY=" + ("PASS" if expected_activity else "FAIL"))
print("SETUP_SCREEN_WIDGETS=" + ("PASS" if ui_ok else "FAIL"))
print("INPUT_METHOD_REGISTERED=" + ("PASS" if ime_registered else "FAIL"))
print("INPUT_METHOD_CAN_BE_ENABLED_AND_SELECTED=" + ("PASS" if ime_active else "FAIL"))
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
ok = process_ok and not bad and expected_activity and ime_registered and ime_active and screen_ok
print("ANDROID_SETUP_AND_IME_SMOKE_TEST=" + ("PASS" if ok else "FAIL"))
sys.exit(0 if ok else 1)
