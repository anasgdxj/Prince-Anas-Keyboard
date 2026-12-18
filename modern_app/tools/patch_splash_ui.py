#!/usr/bin/env python3
"""Redirect the legacy splash Activity to the native Prince Anas splash view."""
from __future__ import annotations
import argparse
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
    if "#D5B56D" not in logic or "#0B1220" not in logic or "#F4F0E6" not in logic:
        if logic.count('"#000000"') != 2 or logic.count('"#FFFFFF"') != 1:
            raise SystemExit("Unexpected splash fallback palette; refusing unsafe replacement")
        logic = logic.replace('"#000000"', '"#D5B56D"', 1)
        logic = logic.replace('"#FFFFFF"', '"#0B1220"', 1)
        logic = logic.replace('"#000000"', '"#F4F0E6"', 1)
        source = source[:start] + logic + source[end:]
        palette_updated = True
    else:
        palette_updated = False

    if "SplashUi;->create(Landroid/app/Activity;)Landroid/view/View;" not in source:
        raise SystemExit("Splash UI bridge reference missing after patch")
    target.write_text(source, encoding="utf-8")
    print(f"SPLASH_UI_REDIRECTED={redirected}")
    print(f"SPLASH_DEFAULT_PALETTE_UPDATED={palette_updated}")
    print("SPLASH_LEGACY_TIMER_AND_ROUTING=PRESERVED")

if __name__ == "__main__":
    main()
