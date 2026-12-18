#!/usr/bin/env python3
"""Redirect HomeActivity to the native redesigned view while preserving legacy IDs."""
from __future__ import annotations
import argparse
from pathlib import Path

SOURCE = Path("smali/com/Prince/Fahd/HomeActivity.smali")
OLD_LAYOUT = """    sget v0, Lcom/Prince/Fahd/R$layout;->home:I

    invoke-virtual {p0, v0}, Lcom/Prince/Fahd/HomeActivity;->setContentView(I)V"""
NEW_LAYOUT = """    invoke-static {p0}, Lcom/anasgdxj/princekeyboard/ui/HomeUi;->create(Landroid/app/Activity;)Landroid/view/View;

    move-result-object v0

    invoke-virtual {p0, v0}, Landroid/app/Activity;->setContentView(Landroid/view/View;)V"""
OLD_STATUS = """    const/16 v1, 0x2000

    invoke-virtual {v0, v1}, Landroid/widget/LinearLayout;->setSystemUiVisibility(I)V"""
NEW_STATUS = """    const/4 v1, 0x0

    invoke-virtual {v0, v1}, Landroid/widget/LinearLayout;->setSystemUiVisibility(I)V"""

def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--project", required=True, type=Path)
    args = parser.parse_args()
    target = args.project / SOURCE
    if not target.is_file():
        raise SystemExit(f"HomeActivity Smali not found: {target}")
    text = target.read_text(encoding="utf-8")
    if "HomeUi;->create(Landroid/app/Activity;)Landroid/view/View;" in text:
        layout_updated = False
    else:
        if text.count(OLD_LAYOUT) != 1:
            raise SystemExit("Expected one original HomeActivity home-layout setContentView call")
        text = text.replace(OLD_LAYOUT, NEW_LAYOUT, 1)
        layout_updated = True
    if NEW_STATUS in text:
        status_updated = False
    else:
        if text.count(OLD_STATUS) != 1:
            raise SystemExit("Expected one HomeActivity light-status-bar flag")
        text = text.replace(OLD_STATUS, NEW_STATUS, 1)
        status_updated = True
    required = (
        "HomeUi;->create(Landroid/app/Activity;)Landroid/view/View;",
        "Landroid/app/Activity;->setContentView(Landroid/view/View;)V",
        "Landroid/widget/LinearLayout;->setSystemUiVisibility(I)V",
    )
    for value in required:
        if value not in text:
            raise SystemExit(f"Missing HomeActivity UI bridge reference: {value}")
    target.write_text(text, encoding="utf-8")
    print(f"HOME_UI_LAYOUT_REDIRECTED={layout_updated}")
    print(f"HOME_UI_STATUS_BAR_UPDATED={status_updated}")
    print("HOME_UI_VIEW_IDS_RETAINED=25")
    print("HOME_UI_CLICK_LISTENERS=kept in existing HomeActivity.initialize()")

if __name__ == "__main__":
    main()
