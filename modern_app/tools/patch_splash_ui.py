#!/usr/bin/env python3
"""Redirect the legacy splash Activity to the native Prince Anas splash view."""
from __future__ import annotations
import argparse
import re
from pathlib import Path

OLD = """    sget v0, Lcom/Prince/Fahd/R$layout;->main:I

    invoke-virtual {p0, v0}, Lcom/Prince/Fahd/MainActivity;->setContentView(I)V"""
NEW = """    invoke-static {p0}, Lcom/anasgdxj/princekeyboard/ui/SplashUi;->create(Landroid/app/Activity;)Landroid/view/View;

    move-result-object v0

    invoke-virtual {p0, v0}, Landroid/app/Activity;->setContentView(Landroid/view/View;)V"""

def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--project", required=True, type=Path)
    args = parser.parse_args()
    target = args.project / "smali/com/Prince/Fahd/MainActivity.smali"
    if not target.is_file():
        raise SystemExit(f"MainActivity Smali not found: {target}")
    source = target.read_text(encoding="utf-8")
    if "SplashUi;->create(Landroid/app/Activity;)Landroid/view/View;" not in source:
        if source.count(OLD) != 1:
            raise SystemExit("Expected exactly one original MainActivity splash setContentView call")
        source = source.replace(OLD, NEW, 1)
        redirected = True
    else:
        redirected = False

    start = source.find(".method private initializeLogic()V")
    end = source.find(".end method", start)
    if start < 0 or end < 0:
        raise SystemExit("MainActivity initializeLogic method not found")
    logic = source[start:end]
    # The generic legacy color restyler runs before this bridge and may already
    # have changed the old hex values. Target the default assignments by field,
    # so both the untouched and intermediate navy/white palette are accepted.
    default_palette = {
        "colour": "#D5B56D",
        "colourBackgrund": "#0B1220",
        "colourText": "#F4F0E6",
    }
    for field, value in default_palette.items():
        pattern = re.compile(
            r'(const-string\\s+(v\\d+),\\s+)"#[0-9a-fA-F]{6}"'
            r'(\\s+iput-object\\s+\\2,\\s+p0,\\s+Lcom/Prince/Fahd/MainActivity;->'
            + re.escape(field) + r':Ljava/lang/String;)'
        )
        logic, count = pattern.subn(
            lambda match: f'{match.group(1)}"{value}"{match.group(3)}',
            logic,
            count=1,
        )
        if count != 1:
            raise SystemExit(
                f"Expected exactly one default color assignment for {field}; found {count}"
            )
    for value in default_palette.values():
        if value not in logic:
            raise SystemExit(f"Splash default palette verification failed for {value}")
    source = source[:start] + logic + source[end:]
    palette_updated = True

    if "SplashUi;->create(Landroid/app/Activity;)Landroid/view/View;" not in source:
        raise SystemExit("Splash UI bridge reference missing after patch")
    target.write_text(source, encoding="utf-8")
    print(f"SPLASH_UI_REDIRECTED={redirected}")
    print(f"SPLASH_DEFAULT_PALETTE_UPDATED={palette_updated}")
    print("SPLASH_LEGACY_TIMER_AND_ROUTING=PRESERVED")

if __name__ == "__main__":
    main()
