#!/usr/bin/env python3
"""Restyle popup mini-keyboard panels and key preview surfaces.

The original LatinKeyboardBaseView, keyBackground references, key dimensions,
IDs, and runtime IME classes are intentionally untouched. Only root popup
panels and standalone preview TextView presentation are changed.
"""
from __future__ import annotations

import argparse
import xml.etree.ElementTree as ET
from pathlib import Path

ANDROID = "{http://schemas.android.com/apk/res/android}"
LATIN = "{http://schemas.android.com/apk/res-auto}"
ET.register_namespace("android", "http://schemas.android.com/apk/res/android")
ET.register_namespace("latin", "http://schemas.android.com/apk/res-auto")

MIDNIGHT = "#FF0B1220"
SURFACE = "#FF121D30"
GOLD = "#FFD5B56D"
IVORY = "#FFF4F0E6"

def structure(root: ET.Element) -> list[tuple[str, str, str]]:
    result = []
    for node in root.iter():
        result.append((
            node.tag,
            node.get(ANDROID + "id", ""),
            node.get(LATIN + "keyBackground", ""),
        ))
    return result

def write_drawables(res: Path) -> None:
    draw = res / "drawable"
    draw.mkdir(parents=True, exist_ok=True)
    (draw / "pa_popup_panel.xml").write_text(f'''<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <gradient android:angle="90" android:startColor="{SURFACE}" android:endColor="{MIDNIGHT}" />
    <corners android:radius="14dp" />
    <stroke android:width="1.5dp" android:color="{GOLD}" />
</shape>
''', encoding="utf-8")
    (draw / "pa_key_preview.xml").write_text(f'''<?xml version="1.0" encoding="utf-8"?>
<selector xmlns:android="http://schemas.android.com/apk/res/android">
    <item android:state_pressed="true">
        <shape android:shape="rectangle">
            <solid android:color="#FF34425A" />
            <corners android:radius="8dp" />
            <stroke android:width="1dp" android:color="{GOLD}" />
        </shape>
    </item>
    <item>
        <shape android:shape="rectangle">
            <solid android:color="{SURFACE}" />
            <corners android:radius="8dp" />
            <stroke android:width="1dp" android:color="{GOLD}" />
        </shape>
    </item>
</selector>
''', encoding="utf-8")
    for p in (draw / "pa_popup_panel.xml", draw / "pa_key_preview.xml"):
        ET.parse(p)

def restyle_preview(path: Path) -> None:
    tree = ET.parse(path)
    root = tree.getroot()
    if root.tag != "TextView":
        raise RuntimeError(f"{path}: expected standalone TextView key preview")
    before = structure(root)
    root.set(ANDROID + "background", "@drawable/pa_key_preview")
    root.set(ANDROID + "textColor", IVORY)
    after = structure(root)
    if before != after:
        raise RuntimeError(f"{path}: key preview view contract changed")
    ET.indent(tree, space="    ")
    tree.write(path, encoding="utf-8", xml_declaration=True)
    ET.parse(path)

def restyle_popup(path: Path) -> None:
    tree = ET.parse(path)
    root = tree.getroot()
    if root.tag != "LinearLayout":
        raise RuntimeError(f"{path}: expected mini keyboard LinearLayout root")
    children = [n for n in root.iter() if n.tag == "com.android.inputmethod.latin.LatinKeyboardBaseView"]
    if len(children) != 1:
        raise RuntimeError(f"{path}: expected one original LatinKeyboardBaseView")
    child = children[0]
    key_background = child.get(LATIN + "keyBackground", "")
    if not key_background:
        raise RuntimeError(f"{path}: LatinKeyboardBaseView keyBackground missing")
    before = structure(root)
    root.set(ANDROID + "background", "@drawable/pa_popup_panel")
    after = structure(root)
    if before != after:
        raise RuntimeError(f"{path}: mini keyboard class/ID/keyBackground contract changed")
    # Explicitly re-check the theme's key background so popup theming does not
    # override per-theme keycaps or selection behavior.
    if child.get(LATIN + "keyBackground", "") != key_background:
        raise RuntimeError(f"{path}: selected keyboard keyBackground was changed")
    ET.indent(tree, space="    ")
    tree.write(path, encoding="utf-8", xml_declaration=True)
    ET.parse(path)

def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("project", type=Path)
    args = parser.parse_args()
    project = args.project.resolve()
    res = project / "res"
    if not (project / "AndroidManifest.xml").is_file():
        parser.error("Expected an Apktool decoded project")
    write_drawables(res)
    previews = (
        res / "layout/key_preview_ics.xml",
        res / "layout-v1/key_preview_ics1.xml",
    )
    popups = (
        res / "layout-v2/ab_theme_layout_v5.xml",
        res / "layout-v2/ab_theme_layout_v3.xml",
    )
    for p in previews + popups:
        if not p.is_file():
            raise FileNotFoundError(p)
    for p in previews:
        restyle_preview(p)
    for p in popups:
        restyle_popup(p)

    report = [
        "Standalone key preview layouts: navy/gold selector and ivory text",
        "Mini keyboard popup panels: midnight navy gradient and champagne-gold border",
        "LatinKeyboardBaseView implementation and IDs preserved",
        "Per-theme latin:keyBackground references preserved byte-for-byte",
        "Original key geometry, dimensions and view hierarchy preserved",
        "XML parse and popup contract validation: PASS",
    ]
    out = project / "PRINCE_ANAS_KEYBOARD_POPUP_REDESIGN_REPORT.txt"
    out.write_text("\n".join(report) + "\n", encoding="utf-8")
    print("\n".join(report))
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
