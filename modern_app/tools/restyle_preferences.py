#!/usr/bin/env python3
"""Restyle legacy preference surfaces without modifying preference data or behavior."""
from __future__ import annotations
import argparse
import hashlib
import xml.etree.ElementTree as ET
from pathlib import Path

ANDROID = "{http://schemas.android.com/apk/res/android}"
ET.register_namespace("android", "http://schemas.android.com/apk/res/android")
BG, SURFACE, RAISED = "#FF0D0F14", "#FF161922", "#FF1D222D"
GOLD, IVORY, MUTED, RIPPLE = "#FFF5B742", "#FFFFFFFF", "#FF949BA4", "#33F5B742"
BORDER = "#FF2A303B"
STYLE_ITEMS = {
    "android:colorPrimary": SURFACE, "android:colorPrimaryDark": BG,
    "android:colorAccent": GOLD, "android:colorControlNormal": MUTED,
    "android:colorControlActivated": GOLD, "android:colorControlHighlight": RIPPLE,
    "android:windowBackground": BG, "android:colorBackground": BG,
    "android:textColorPrimary": IVORY, "android:textColorSecondary": MUTED,
    "android:textColor": IVORY, "android:statusBarColor": BG,
    "android:navigationBarColor": BG, "android:windowLightStatusBar": "false",
    "android:windowActionModeOverlay": "true",
}
PARENTS = {
    "values-v3/styles.xml": {
        "AppTheme": "@android:style/Theme.Material",
        "FullScreeen": "@android:style/Theme.Material.NoActionBar.Fullscreen",
        "NoActionBarr": "@android:style/Theme.Material.NoActionBar",
    },
    "values-v2/styles.xml": {
        "AppTheme": "@android:style/Theme.Material",
        "FullScreen": "@android:style/Theme.Material.NoActionBar.Fullscreen",
        "NoActionBar": "@android:style/Theme.Material.NoActionBar",
    },
    "values-v1/styles.xml": {
        "ElhattapAppTheme": "@android:style/Theme.Material",
        "FodaNoActionBar": "@android:style/Theme.Material.NoActionBar",
        "FodaFullScreen": "@android:style/Theme.Material.NoActionBar.Fullscreen",
    },
}

def sha(path: Path) -> str:
    return hashlib.sha256(path.read_bytes()).hexdigest()

def preferences(project: Path) -> dict[str, str]:
    root = project / "res/xml"
    return {p.relative_to(project).as_posix(): sha(p) for p in sorted(root.rglob("*.xml"))} if root.exists() else {}

def save(path: Path, tree: ET.ElementTree) -> None:
    ET.indent(tree, space="    ")
    tree.write(path, encoding="utf-8", xml_declaration=True)

def style_file(path: Path, parents: dict[str, str]) -> None:
    tree = ET.parse(path); root = tree.getroot()
    for name, parent in parents.items():
        style = next((x for x in root.findall("style") if x.get("name") == name), None)
        if style is None: raise RuntimeError(f"Missing style {name}: {path}")
        style.set("parent", parent)
        for key, value in STYLE_ITEMS.items():
            item = next((x for x in style.findall("item") if x.get("name") == key), None)
            if item is None: item = ET.SubElement(style, "item", {"name": key})
            item.text = value
    save(path, tree)

def colors_file(path: Path) -> None:
    tree = ET.parse(path); root = tree.getroot()
    values = {
        "colorPrimary": SURFACE, "colorPrimaryDark": BG, "colorAccent": GOLD,
        "colorControlHighlight": RIPPLE, "colorControlNormal": MUTED,
    }
    for name, value in values.items():
        node = next((x for x in root.findall("color") if x.get("name") == name), None)
        if node is None: node = ET.SubElement(root, "color", {"name": name})
        node.text = value
    save(path, tree)

def switch_layout(path: Path) -> None:
    tree = ET.parse(path)
    for node in tree.getroot().iter():
        if node.tag != "TextView": continue
        view_id = node.get(ANDROID + "id", "")
        if view_id == "@android:id/title":
            node.set(ANDROID + "textColor", IVORY)
        elif view_id == "@android:id/summary":
            node.set(ANDROID + "textColor", MUTED)
        if node.get(ANDROID + "textSize", "").endswith("dp"):
            node.set(ANDROID + "textSize", node.get(ANDROID + "textSize").replace("dp", "sp"))
    save(path, tree)

def category_layout(path: Path) -> None:
    tree = ET.parse(path)
    for node in tree.getroot().iter():
        if node.tag == "LinearLayout":
            view_id = node.get(ANDROID + "id", "")
            if view_id in ("@id/linear6", "@id/linear8"):
                node.set(ANDROID + "background", "@drawable/pa_settings_header_band")
            elif view_id == "@id/linear13":
                node.set(ANDROID + "background", "@drawable/pa_settings_header_card")
            elif view_id == "@id/linear14":
                node.set(ANDROID + "background", BORDER)
        elif node.tag == "TextView" and node.get(ANDROID + "id") == "@id/textview3":
            node.set(ANDROID + "textColor", GOLD)
    save(path, tree)

def write_drawables(res: Path) -> None:
    selector = f'''<?xml version="1.0" encoding="utf-8"?>
<selector xmlns:android="http://schemas.android.com/apk/res/android">
    <item android:state_pressed="true"><shape android:shape="rectangle"><solid android:color="{RAISED.lower()}" /><corners android:radius="16dp" /><stroke android:width="1dp" android:color="{BORDER.lower()}" /></shape></item>
    <item><shape android:shape="rectangle"><solid android:color="{SURFACE.lower()}" /><corners android:radius="16dp" /><stroke android:width="1dp" android:color="{BORDER.lower()}" /></shape></item>
</selector>
'''
    band = f'''<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <solid android:color="{BG.lower()}" /><corners android:topLeftRadius="16dp" android:topRightRadius="16dp" /><stroke android:width="1dp" android:color="{BORDER.lower()}" />
</shape>
'''
    card = f'''<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <gradient android:angle="90" android:startColor="{RAISED.lower()}" android:endColor="{SURFACE.lower()}" /><corners android:radius="16dp" /><stroke android:width="1dp" android:color="{BORDER.lower()}" />
</shape>
'''
    variants = {"sim_elhattapBS.xml": selector, "pa_settings_header_band.xml": band, "pa_settings_header_card.xml": card}
    for name, data in variants.items():
        target = res / "drawable" / name
        target.parent.mkdir(parents=True, exist_ok=True); target.write_text(data, encoding="utf-8")
        if name == "sim_elhattapBS.xml":
            target = res / "drawable-v11" / name
            target.parent.mkdir(parents=True, exist_ok=True); target.write_text(data, encoding="utf-8")

def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("project", type=Path)
    args = parser.parse_args()
    project = args.project.resolve(); res = project / "res"
    if not (project / "AndroidManifest.xml").is_file(): parser.error("Expected an Apktool decoded project")
    before = preferences(project)
    for relative, parents in PARENTS.items(): style_file(res / relative, parents)
    colors_file(res / "values-v3/colors.xml")
    for relative in ("layout-v5/sim3_swich.xml", "layout-v5/sim3_swich_layout.xml"):
        switch_layout(res / relative)
    for relative in ("layout-v7/sim_layout_slide3.xml", "layout-v7/sim_layout_slide4.xml", "layout-v7/sim_layout_slide5.xml"):
        category_layout(res / relative)
    animation = res / "layout-v6/SimElhattapAnimation.xml"
    text = animation.read_text(encoding="utf-8")
    text = text.replace('android:tint="#ff000000"', f'android:tint="{GOLD.lower()}"')
    text = text.replace('android:src="#ff000000"', f'android:src="{GOLD.lower()}"')
    text = text.replace('android:textColor="#ff000000"', f'android:textColor="{IVORY.lower()}"')
    animation.write_text(text, encoding="utf-8"); ET.parse(animation)
    write_drawables(res)
    after = preferences(project)
    if before != after: raise RuntimeError("Preference XML changed; keys/defaults must remain byte-for-byte identical")
    targets = [res / x for x in (
        "values-v1/styles.xml", "values-v2/styles.xml", "values-v3/styles.xml", "values-v3/colors.xml",
        "layout-v5/sim3_swich.xml", "layout-v5/sim3_swich_layout.xml", "layout-v6/SimElhattapAnimation.xml",
        "layout-v7/sim_layout_slide3.xml", "layout-v7/sim_layout_slide4.xml", "layout-v7/sim_layout_slide5.xml",
        "drawable/sim_elhattapBS.xml", "drawable-v11/sim_elhattapBS.xml",
        "drawable/pa_settings_header_band.xml", "drawable/pa_settings_header_card.xml")]
    hashes = {p: sha(p) for p in targets}
    for p in targets: ET.parse(p)
    if any(sha(p) != value for p, value in hashes.items()): raise RuntimeError("XML validation changed a file unexpectedly")
    report = [
        f"Carbon/amber preference themes updated: {sum(len(x) for x in PARENTS.values())} styles",
        "Preference row cards, animated heading and 3 category headers restyled",
        f"Preference XML files unchanged: {len(before)}; keys and defaults preserved byte-for-byte",
        "Both drawable and drawable-v11 card selectors updated",
        "XML parse validation: PASS",
    ]
    out = project / "PRINCE_ANAS_SETTINGS_REDESIGN_REPORT.txt"
    out.write_text("\n".join(report) + "\n", encoding="utf-8")
    print("\n".join(report)); print(f"Settings redesign report: {out}")
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
