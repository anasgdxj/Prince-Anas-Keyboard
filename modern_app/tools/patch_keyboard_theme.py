#!/usr/bin/env python3
"""Apply a restrained navy-and-gold palette to the legacy native IME resources.

This deliberately changes only color resources. Keyboard XML, key codes, touch
handling, suggestion selection, language switching and IME service wiring stay
untouched.
"""
from __future__ import annotations

import argparse
import re
import xml.etree.ElementTree as ET
from pathlib import Path

PALETTE = {
    "candidate_normal": "#FFF4F0E6",
    "candidate_recommended": "#FFD5B56D",
    "button_color": "#FFD5B56D",
    "candidate_other": "#FFE6D9B8",
    "latinkeyboard_extension_background": "#E6111D30",
    "latinkeyboard_feedback_language_text": "#FFF4F0E6",
}

def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--project", required=True, type=Path)
    args = parser.parse_args()
    values = args.project / "res" / "values"
    colors = values / "colors.xml"
    if not colors.is_file():
        raise SystemExit(f"Required keyboard color resource file is missing: {colors}")

    tree = ET.parse(colors)
    root = tree.getroot()
    changed = []
    for name, value in PALETTE.items():
        matches = [node for node in root.findall("color") if node.get("name") == name]
        if len(matches) != 1:
            raise SystemExit(f"Expected exactly one color resource {name}, found {len(matches)}")
        node = matches[0]
        if (node.text or "").strip().lower() != value.lower():
            node.text = value
            changed.append(name)

    ET.indent(tree, space="    ")
    tree.write(colors, encoding="utf-8", xml_declaration=True)

    # Guard the palette against accidental edits to structural resources.
    check = ET.parse(colors).getroot()
    actual = {node.get("name"): (node.text or "").strip().upper()
              for node in check.findall("color")}
    for name, value in PALETTE.items():
        if actual.get(name) != value:
            raise SystemExit(f"Keyboard palette verification failed for {name}")

    report = args.project / "PRINCE_ANAS_KEYBOARD_THEME_REPORT.txt"
    report.write_text(
        "NATIVE_IME_PALETTE=navy-and-gold\n"
        "UPDATED_COLOR_RESOURCES=" + (", ".join(changed) if changed else "already current") + "\n"
        "KEY_CODES=unchanged\n"
        "IME_SERVICE=unchanged\n"
        "SUGGESTION_SELECTION=unchanged\n"
        "LANGUAGE_SWITCHING=unchanged\n",
        encoding="utf-8",
    )
    print(report.read_text(encoding="utf-8"), end="")
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
