#!/usr/bin/env python3
"""Apply the Prince Anas carbon/amber design to decoded legacy app screens.

Only visual attributes are touched (colors, button shapes, brand images). View ids,
layout structure, class names and Smali logic are unchanged so every function keeps working.
"""
from __future__ import annotations
import re
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from create_launcher_icon import png  # noqa: E402

NAVY = "#ff0d0f14"
GOLD = "#fff5b742"
GOLD_LIGHT = "#ffffffff"
CREAM = "#ff161922"
SCREENS = ["main", "home", "switch_lang", "themes_home", "themes_home_1", "themes", "opinion",
           "comment", "vireson", "viewimage", "dialog_1", "dialog1", "refresh", "custom_dialog",
           "dilaog", "call", "com", "the", "view", "xion", "welcome"]
BRAND_IMAGES = {"icon": 512, "icon_elhattap": 512, "capo_fo2": 256}
BTN_SHAPE = """<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="#ff161922" />
    <corners android:radius="14dp" />
    <stroke android:width="1.5dp" android:color="#ff2a303b" />
</shape>
"""
OLD_DARK = ("#ff141414", "#ff121212", "#ff000000", "#ff111111", "#ff222222")


def restyle_line(line: str, state: dict) -> str:
    is_button = line.lstrip().startswith(("<Button", "<CheckBox"))
    is_text = line.lstrip().startswith("<TextView")
    if line.lstrip().startswith("<LinearLayout") and 'layout_height="45.0dp"' in line and 'background="#ffffffff"' in line:
        state["header"] = True
        return line.replace('android:background="#ffffffff"', f'android:background="{NAVY}"')
    if "</LinearLayout>" in line:
        state["header"] = False
    if is_button:
        line = re.sub(r'android:background="(#[0-9a-fA-F]{8})"', 'android:background="@drawable/pa_btn_navy"', line)
        line = re.sub(r'android:textColor="#ffffffff"', f'android:textColor="{GOLD_LIGHT}"', line)
        return line
    if state.get("header") and is_text:
        return re.sub(r'android:textColor="#[0-9a-fA-F]{8}"', f'android:textColor="{GOLD_LIGHT}"', line)
    # thin dividers use the subtle surface border
    if 'layout_height="1.0dp"' in line or 'layout_height="0.5dp"' in line:
        line = re.sub(r'android:background="#[0-9a-fA-F]{8}"', f'android:background="#ff2a303b"', line)
    line = line.replace('android:background="#ffffffff"', f'android:background="{CREAM}"')
    for old in OLD_DARK:
        line = line.replace(f'android:textColor="{old}"', f'android:textColor="{NAVY}"')
        line = line.replace(f'android:background="{old}"', f'android:background="{NAVY}"')
    return line


def main() -> int:
    project = Path(sys.argv[1])
    report = []
    res = project / "res"
    (res / "drawable").mkdir(parents=True, exist_ok=True)
    (res / "drawable" / "pa_btn_navy.xml").write_text(BTN_SHAPE, encoding="utf-8")
    changed = 0
    for d in sorted(res.glob("layout*")):
        for name in SCREENS:
            f = d / f"{name}.xml"
            if not f.is_file():
                continue
            text = f.read_text(encoding="utf-8")
            state = {}
            new = "\n".join(restyle_line(l, state) for l in text.split("\n"))
            if new != text:
                f.write_text(new, encoding="utf-8")
                changed += 1
    report.append(f"Restyled {changed} legacy screen layouts with the carbon/amber theme")
    cache = {}
    replaced = 0
    for d in res.glob("drawable*"):
        for name, size in BRAND_IMAGES.items():
            for f in (d / name, d / f"{name}.png"):
                if f.is_file() and f.read_bytes()[:4] == b"\x89PNG":
                    cache.setdefault(size, png(size))
                    f.write_bytes(cache[size])
                    replaced += 1
    report.append(f"Replaced {replaced} legacy brand/portrait images with the Prince Anas mark")
    assets = Path(__file__).resolve().parents[1] / "assets" / "spacebar"
    space_icons = 0
    for d in res.glob("drawable*"):
        for name, asset in (("y1", "200x50"), ("y4", "200x50"), ("y5", "200x50"), ("y3", "160x35")):
            f = d / name
            if f.is_file() and f.read_bytes()[:4] == b"\x89PNG":
                f.write_bytes((assets / f"space_label_{asset}.png").read_bytes())
                space_icons += 1
    report.append(f"Replaced {space_icons} legacy spacebar brand labels with neutral keyboard labels")
    smali_changed = 0
    for f in (project / "smali").glob("com/Prince/Fahd/*Activity.smali"):
        t = f.read_text(encoding="utf-8")
        n = re.sub(r'(const-string v\d+, )"#000000"', r'\1"#0B1F44"', t)
        if n != t:
            f.write_text(n, encoding="utf-8")
            smali_changed += 1
    report.append(f"Updated default accent/text color constants in {smali_changed} activities")
    print("\n".join(report))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
