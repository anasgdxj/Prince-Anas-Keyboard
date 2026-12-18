#!/usr/bin/env python3
"""Validate the reconstructed app's HomeActivity and IME on a clean emulator."""
from pathlib import Path
import subprocess
import sys
import time

PKG = "com.anasgdxj.princekeyboard"
HOME_ACTIVITY = PKG + "/com.Prince.Fahd.HomeActivity"
IME_COMPONENT = PKG + "/com.android.inputmethod.latin.DictionaryEditor"
APK = Path(sys.argv[1])
OUT = Path("home-validation-output")
OUT.mkdir(parents=True, exist_ok=True)


def save(name: str, value: str) -> None:
    (OUT / name).write_text(value, encoding="utf-8", errors="replace")


def adb(*args: str, check: bool = True, timeout: int = 45) -> str:
    try:
        result = subprocess.run(
            ["adb", *args],
            text=True,
            stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT,
            check=check,
            timeout=timeout,
        )
        return result.stdout
    except subprocess.TimeoutExpired as exc:
        message = f"ADB_TIMEOUT after {timeout}s: adb {' '.join(args)}"
        if check:
            raise RuntimeError(message) from exc
        return message


def main() -> int:
    if not APK.is_file() or APK.stat().st_size < 1_000_000:
        raise RuntimeError(f"Release APK is missing or too small: {APK}")

    print(f"APK_BYTES={APK.stat().st_size}", flush=True)
    print(adb("install", "-r", str(APK)).strip(), flush=True)
    adb("logcat", "-c", check=False)

    # Pre-grant legacy storage permissions when Android permits it, so the
    # HomeActivity test measures its layout/resources rather than a prompt.
    for permission in (
        "android.permission.READ_EXTERNAL_STORAGE",
        "android.permission.WRITE_EXTERNAL_STORAGE",
        "android.permission.READ_MEDIA_IMAGES",
        "android.permission.READ_MEDIA_VIDEO",
        "android.permission.READ_MEDIA_AUDIO",
    ):
        adb("shell", "pm", "grant", PKG, permission, check=False)

    ime_list = adb("shell", "ime", "list", "-a", "-s")
    registered = IME_COMPONENT in {line.strip() for line in ime_list.splitlines()}
    enable_result = adb("shell", "ime", "enable", IME_COMPONENT, check=False)
    set_result = adb("shell", "ime", "set", IME_COMPONENT, check=False)
    time.sleep(3)
    default_ime = adb("shell", "settings", "get", "secure", "default_input_method", check=False).strip()
    enabled_imes = adb("shell", "settings", "get", "secure", "enabled_input_methods", check=False).strip()
    ime_active = registered and default_ime == IME_COMPONENT and IME_COMPONENT in enabled_imes

    save("ime-state.txt", "\n".join((
        "COMPONENT=" + IME_COMPONENT,
        "REGISTERED=" + str(registered),
        "ENABLE_RESULT=" + enable_result,
        "SET_RESULT=" + set_result,
        "DEFAULT_IME=" + default_ime,
        "ENABLED_IMES=" + enabled_imes,
    )))

    adb("shell", "am", "force-stop", PKG, check=False)
    start_result = adb("shell", "am", "start", "-n", HOME_ACTIVITY, check=False)
    time.sleep(8)

    activity = adb("shell", "dumpsys", "activity", "activities", check=False)
    save("activity-state.txt", activity)
    resumed = [
        line.strip()
        for line in activity.splitlines()
        if "mResumedActivity" in line or "topResumedActivity" in line or "ResumedActivity:" in line
    ]
    home_visible = any("com.Prince.Fahd.HomeActivity" in line for line in resumed)

    screen = subprocess.run(
        ["adb", "exec-out", "screencap", "-p"],
        stdout=subprocess.PIPE,
        stderr=subprocess.PIPE,
        check=False,
        timeout=45,
    )
    screen_ok = screen.returncode == 0 and screen.stdout.startswith(b"\x89PNG\r\n\x1a\n") and len(screen.stdout) > 10000
    if screen.stdout:
        (OUT / "home-activity-screen.png").write_bytes(screen.stdout)

    pids = adb("shell", "pidof", PKG, check=False).split()
    logs = "\n".join(
        adb("logcat", "-d", "-v", "threadtime", "--pid=" + pid, check=False, timeout=45)
        for pid in pids
    )
    save("app-process-logcat.txt", logs)
    bad_markers = (
        "FATAL EXCEPTION",
        "Resources$NotFoundException",
        "ActivityNotFoundException",
        "FileNotFoundException",
        "VerifyError",
        "NoClassDefFoundError",
    )
    bad = any(marker in logs for marker in bad_markers)
    process_ok = bool(pids)

    print("IME_CAN_BE_ENABLED_AND_SELECTED=" + ("PASS" if ime_active else "FAIL"), flush=True)
    print("HOME_ACTIVITY_RESUMED=" + ("PASS" if home_visible else "FAIL"), flush=True)
    print("APP_PROCESS_ALIVE=" + ("PASS" if process_ok else "FAIL"), flush=True)
    print("HOME_SCREENSHOT_CAPTURED=" + ("PASS" if screen_ok else "FAIL"), flush=True)
    print("APP_FATAL_EXCEPTION=" + ("YES" if bad else "NO"), flush=True)
    if not home_visible:
        print("HOME_START_RESULT=" + start_result[:2000].replace("\n", " "), flush=True)
        print("RESUMED_ACTIVITY=" + (" | ".join(resumed) if resumed else "NOT_FOUND"), flush=True)
    if bad:
        for line in logs.splitlines():
            if any(marker in line for marker in bad_markers):
                print(line, flush=True)

    ok = ime_active and home_visible and process_ok and screen_ok and not bad
    print("HOME_ACTIVITY_AND_IME_RUNTIME_TEST=" + ("PASS" if ok else "FAIL"), flush=True)
    return 0 if ok else 1


if __name__ == "__main__":
    raise SystemExit(main())
