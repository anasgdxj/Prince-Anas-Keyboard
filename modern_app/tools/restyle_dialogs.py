#!/usr/bin/env python3
"""Restyle the main legacy HomeActivity dialogs in Prince Anas navy/gold.

The script changes only presentation attributes and drawable references. It
asserts that every legacy view ID, view class, text value, onClick name and
inputType remains unchanged before writing the updated layout resources.
"""
from __future__ import annotations

import argparse
import hashlib
import xml.etree.ElementTree as ET
from pathlib import Path

ANDROID = "{http://schemas.android.com/apk/res/android}"
ET.register_namespace("android", "http://schemas.android.com/apk/res/android")
ET.register_namespace("app", "http://schemas.android.com/apk/res-auto")

MIDNIGHT = "#FF0B1220"
SURFACE = "#FF121D30"
RAISED = "#FF1B2940"
GOLD = "#FFD5B56D"
IVORY = "#FFF4F0E6"
MUTED = "#FFAEB8C8"

SCREENS = {
    "dilaog": {
        "required": {"linear1", "linear2", "imageview1", *[f"textview{i}" for i in range(1, 11)]},
        "titles": {"textview1"},
        "items": {f"textview{i}" for i in range(2, 11)},
        "confirm": set(),
    },
    "dialog1": {
        "required": {"linear1", "bg", "imageview1", "t1", "t2", "b1"},
        "titles": set(),
        "items": set(),
        "confirm": {"b1"},
        "fields": {"t1", "t2"},
    },
    "dialog_1": {
        "required": {"linear1", "bg", "imageview1", "linear3", "vscroll1", "t1", "t2", "b1"},
        "titles": {"t1"},
        "items": set(),
        "confirm": {"b1"},
        "body": {"t2"},
    },
    "call": {
        "required": {"linear1", "bg", "imageview1", "t1", *[f"textview{i}" for i in range(3, 9)]},
        "titles": {"t1"},
        "items": {f"textview{i}" for i in range(3, 8)},
        "confirm": {"textview8"},
    },
}

def view_id(node: ET.Element) -> str | None:
    raw = node.get(ANDROID + "id", "")
    return raw.removeprefix("@id/") if raw.startswith("@id/") else None

def snapshot(root: ET.Element) -> dict[str, tuple[str, str, str, str]]:
    result: dict[str, tuple[str, str, str, str]] = {}
    for node in root.iter():
        identifier = view_id(node)
        if identifier:
            result[identifier] = (
                node.tag,
                node.get(ANDROID + "onClick", ""),
                node.get(ANDROID + "inputType", ""),
                node.get(ANDROID + "text", ""),
            )
    return result

def write_drawables(res: Path) -> None:
    drawable = res / "drawable"
    drawable.mkdir(parents=True, exist_ok=True)
    assets = {
        "pa_dialog_screen.xml": f'''<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="{MIDNIGHT}" />
    <corners android:radius="22dp" />
</shape>
''',
        "pa_dialog_panel.xml": f'''<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <gradient android:angle="90" android:startColor="{RAISED}" android:endColor="{SURFACE}" />
    <corners android:radius="22dp" />
    <stroke android:width="1.5dp" android:color="{GOLD}" />
</shape>
''',
        "pa_dialog_logo_panel.xml": f'''<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="{SURFACE}" />
    <corners android:radius="18dp" />
    <stroke android:width="1dp" android:color="{GOLD}" />
</shape>
''',
        "pa_dialog_item.xml": f'''<?xml version="1.0" encoding="utf-8"?>
<selector xmlns:android="http://schemas.android.com/apk/res/android">
    <item android:state_pressed="true">
        <shape android:shape="rectangle">
            <solid android:color="#FF34425A" />
            <corners android:radius="13dp" />
            <stroke android:width="1.5dp" android:color="{GOLD}" />
        </shape>
    </item>
    <item>
        <shape android:shape="rectangle">
            <solid android:color="{RAISED}" />
            <corners android:radius="13dp" />
            <stroke android:width="1dp" android:color="#FF65563A" />
        </shape>
    </item>
</selector>
''',
        "pa_dialog_input.xml": f'''<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="{MIDNIGHT}" />
    <corners android:radius="12dp" />
    <stroke android:width="1dp" android:color="{GOLD}" />
</shape>
''',
        "pa_dialog_confirm.xml": f'''<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <gradient android:angle="90" android:startColor="#FFE7CC8D" android:endColor="{GOLD}" />
    <corners android:radius="14dp" />
    <stroke android:width="1dp" android:color="#FFFFE8B5" />
</shape>
''',
    }
    for name, contents in assets.items():
        target = drawable / name
        target.write_text(contents, encoding="utf-8")
        ET.parse(target)

def restyle(path: Path, name: str, config: dict[str, set[str]]) -> tuple[dict[str, tuple[str, str, str, str]], dict[str, tuple[str, str, str, str]]]:
    tree = ET.parse(path)
    root = tree.getroot()
    before = snapshot(root)
    missing = config["required"] - set(before)
    if missing:
        raise RuntimeError(f"{path}: missing required legacy IDs: {sorted(missing)}")

    root.set(ANDROID + "background", "@drawable/pa_dialog_screen")

    for node in root.iter():
        identifier = view_id(node)

        if node.tag == "LinearLayout":
            if identifier in {"linear1"}:
                node.set(ANDROID + "background", "@drawable/pa_dialog_logo_panel")
            elif identifier in {"linear2", "bg"}:
                node.set(ANDROID + "background", "@drawable/pa_dialog_panel")
            elif identifier == "linear3":
                node.set(ANDROID + "background", "@android:color/transparent")

        if node.tag == "EditText" and identifier in config.get("fields", set()):
            node.set(ANDROID + "textColor", IVORY)
            node.set(ANDROID + "textColorHint", MUTED)
            node.set(ANDROID + "background", "@drawable/pa_dialog_input")

        if node.tag == "Button" and identifier in config.get("confirm", set()):
            node.set(ANDROID + "textColor", MIDNIGHT)
            node.set(ANDROID + "textStyle", "bold")
            node.set(ANDROID + "background", "@drawable/pa_dialog_confirm")

        if node.tag == "TextView":
            if identifier in config["titles"]:
                node.set(ANDROID + "textColor", GOLD)
                node.set(ANDROID + "textStyle", "bold")
            elif identifier in config["items"]:
                node.set(ANDROID + "textColor", IVORY)
                node.set(ANDROID + "background", "@drawable/pa_dialog_item")
            elif identifier in config["confirm"]:
                node.set(ANDROID + "textColor", MIDNIGHT)
                node.set(ANDROID + "textStyle", "bold")
                node.set(ANDROID + "background", "@drawable/pa_dialog_confirm")
            elif identifier in config.get("body", set()):
                node.set(ANDROID + "textColor", MUTED)

    after = snapshot(root)
    if before != after:
        raise RuntimeError(f"{path}: view IDs/classes/text/callbacks/inputType changed")
    ET.indent(tree, space="    ")
    tree.write(path, encoding="utf-8", xml_declaration=True)
    ET.parse(path)
    return before, after

def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("project", type=Path)
    args = parser.parse_args()
    project = args.project.resolve()
    res = project / "res"
    if not (project / "AndroidManifest.xml").is_file():
        parser.error("Expected an Apktool decoded project containing AndroidManifest.xml")

    write_drawables(res)
    report = []
    total = 0
    for name, config in SCREENS.items():
        variants = sorted(
            p for folder in res.glob("layout*")
            if folder.is_dir()
            for p in [folder / f"{name}.xml"]
            if p.is_file()
        )
        if not variants:
            raise FileNotFoundError(f"No layout variant found for {name}.xml")
        for path in variants:
            before, after = restyle(path, name, config)
            total += 1
            report.append(
                f"{path.relative_to(project)}: restyled; "
                f"{len(before)} legacy IDs preserved; class/text/onClick/inputType audit PASS"
            )

    out = project / "PRINCE_ANAS_DIALOG_REDESIGN_REPORT.txt"
    report.extend([
        "Dialogs use midnight navy panels, gold borders and pressed states, ivory text and gold title accents.",
        "Custom input fields use navy backgrounds, gold outlines and muted hints.",
        "All dialog layouts parsed successfully; no legacy listener or EditText inputType changed.",
        "Dialog screen count: " + str(total),
    ])
    out.write_text("\n".join(report) + "\n", encoding="utf-8")
    print("\n".join(report))
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
