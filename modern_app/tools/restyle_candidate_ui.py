#!/usr/bin/env python3
"""Apply Prince Anas navy/gold styling to the legacy candidate suggestion strip.

Only presentation resources are edited. CandidateView class, IDs, rendering logic,
selection/correction callbacks and keyboard layout semantics remain untouched.
"""
from __future__ import annotations
import argparse
import xml.etree.ElementTree as ET
from pathlib import Path

ANDROID = "{http://schemas.android.com/apk/res/android}"
ET.register_namespace("android", "http://schemas.android.com/apk/res/android")
SURFACE, RAISED = "#FF121D30", "#FF1B2940"
GOLD, IVORY, MUTED = "#FFD5B56D", "#FFF4F0E6", "#FFAEB8C8"

def save(path: Path, tree: ET.ElementTree) -> None:
    ET.indent(tree, space="    ")
    tree.write(path, encoding="utf-8", xml_declaration=True)

def update_colors(path: Path) -> None:
    tree = ET.parse(path); root = tree.getroot()
    values = {"candidate_normal": IVORY, "candidate_recommended": GOLD, "candidate_other": MUTED}
    for name, value in values.items():
        node = next((x for x in root.findall("color") if x.get("name") == name), None)
        if node is None: raise RuntimeError(f"Candidate color resource missing: {name}")
        node.text = value
    save(path, tree)

def update_candidates_layout(path: Path) -> None:
    tree = ET.parse(path); root = tree.getroot()
    if root.tag != "LinearLayout": raise RuntimeError("Unexpected candidates.xml root element")
    children = [x for x in root if x.tag == "com.android.inputmethod.latin.CandidateView"]
    if len(children) != 1 or children[0].get(ANDROID + "id") != "@id/candidates":
        raise RuntimeError("CandidateView view contract changed; refusing layout replacement")
    root.set(ANDROID + "background", "@drawable/pa_candidate_strip")
    save(path, tree)

def update_preview_layout(path: Path) -> None:
    tree = ET.parse(path); root = tree.getroot()
    if root.tag != "TextView": raise RuntimeError("Unexpected candidate_preview.xml root element")
    root.set(ANDROID + "textColor", IVORY)
    root.set(ANDROID + "background", "@drawable/pa_candidate_preview")
    root.set(ANDROID + "textSize", "18sp")
    save(path, tree)

def write_drawables(res: Path) -> None:
    drawable = res / "drawable"; drawable.mkdir(parents=True, exist_ok=True)
    strip = f'''<?xml version="1.0" encoding="utf-8"?>
<layer-list xmlns:android="http://schemas.android.com/apk/res/android">
    <item>
        <shape android:shape="rectangle">
            <solid android:color="{SURFACE.lower()}" />
            <corners android:topLeftRadius="10dp" android:topRightRadius="10dp" android:bottomLeftRadius="0dp" android:bottomRightRadius="0dp" />
        </shape>
    </item>
    <item android:gravity="top" android:height="1dp">
        <shape android:shape="rectangle"><solid android:color="{GOLD.lower()}" /></shape>
    </item>
</layer-list>
'''
    preview = f'''<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <gradient android:angle="90" android:startColor="{RAISED.lower()}" android:endColor="{SURFACE.lower()}" />
    <corners android:radius="12dp" />
    <stroke android:width="1.5dp" android:color="{GOLD.lower()}" />
</shape>
'''
    (drawable / "pa_candidate_strip.xml").write_text(strip, encoding="utf-8")
    (drawable / "pa_candidate_preview.xml").write_text(preview, encoding="utf-8")

def main() -> int:
    parser = argparse.ArgumentParser(); parser.add_argument("project", type=Path); args = parser.parse_args()
    project = args.project.resolve(); res = project / "res"
    if not (project / "AndroidManifest.xml").is_file(): parser.error("Expected an Apktool decoded project")
    colors, candidates, preview = (res / "values/colors.xml", res / "layout/candidates.xml", res / "layout/candidate_preview.xml")
    for path in (colors, candidates, preview):
        if not path.is_file(): raise FileNotFoundError(path)
    update_colors(colors); update_candidates_layout(candidates); update_preview_layout(preview); write_drawables(res)
    for path in (colors, candidates, preview, res / "drawable/pa_candidate_strip.xml", res / "drawable/pa_candidate_preview.xml"): ET.parse(path)
    checked = ET.parse(candidates).getroot()
    node = next((x for x in checked if x.tag == "com.android.inputmethod.latin.CandidateView"), None)
    if node is None or node.get(ANDROID + "id") != "@id/candidates":
        raise RuntimeError("CandidateView class/ID changed during styling")
    report = [
        "Candidate suggestion strip: midnight navy with a champagne-gold top rule",
        "Candidate preview popup: raised navy surface with gold outline and ivory text",
        "Suggestion colors: normal=ivory, recommended=gold, other=muted ivory",
        "CandidateView implementation, view ID, suggestion ordering, selection and touch callbacks preserved",
        "XML parse and CandidateView contract validation: PASS",
    ]
    out = project / "PRINCE_ANAS_CANDIDATE_UI_REPORT.txt"
    out.write_text("\n".join(report) + "\n", encoding="utf-8")
    print("\n".join(report)); print(f"Candidate UI report: {out}")
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
