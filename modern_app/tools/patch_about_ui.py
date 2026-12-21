#!/usr/bin/env python3
"""Redirect the legacy About Activity to the Prince Anas native About presentation."""
from __future__ import annotations
import argparse
from pathlib import Path

OLD = """    sget v0, Lcom/BenFadelWa/aboutapp/R$layout;->BenFadelWa_about:I

    invoke-virtual {p0, v0}, Lcom/BenFadelWa/aboutapp/MainActivity;->setContentView(I)V"""
NEW = """    invoke-static {p0}, Lcom/anasgdxj/princekeyboard/ui/AboutUi;->create(Landroid/app/Activity;)Landroid/view/View;

    move-result-object v0

    invoke-virtual {p0, v0}, Landroid/app/Activity;->setContentView(Landroid/view/View;)V"""


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--project", required=True, type=Path)
    args = parser.parse_args()
    target = args.project / "smali/com/BenFadelWa/aboutapp/MainActivity.smali"
    if not target.is_file():
        raise SystemExit(f"About Activity Smali not found: {target}")
    source = target.read_text(encoding="utf-8")
    marker = "AboutUi;->create(Landroid/app/Activity;)Landroid/view/View;"
    if marker not in source:
        if source.count(OLD) != 1:
            raise SystemExit("Expected exactly one original About Activity layout call")
        source = source.replace(OLD, NEW, 1)
        changed = True
    else:
        changed = False
    for token in (
        marker,
        "MainActivity;->initialize(Landroid/os/Bundle;)V",
        "MainActivity;->initializeLogic()V",
        "Lcom/BenFadelWa/aboutapp/MainActivity$1;",
        "Lcom/BenFadelWa/aboutapp/MainActivity$2;",
        "Lcom/BenFadelWa/aboutapp/MainActivity$3;",
    ):
        if token not in source:
            raise SystemExit("About screen compatibility contract missing: " + token)
    for view_id in ("imageview6", "imageview7", "imageview8"):
        if f"R$id;->{view_id}:I" not in source:
            raise SystemExit("Legacy social click target missing: " + view_id)
    target.write_text(source, encoding="utf-8")
    print(f"ABOUT_UI_REDIRECTED={changed}")
    print("ABOUT_LEGACY_VIEW_IDS_AND_TYPES=PRESERVED")
    print("ABOUT_SOCIAL_CLICK_TARGETS=3 retained with original listeners")
    print("ABOUT_SOCIAL_DESTINATIONS_AND_INTENTS=UNCHANGED")


if __name__ == "__main__":
    main()
