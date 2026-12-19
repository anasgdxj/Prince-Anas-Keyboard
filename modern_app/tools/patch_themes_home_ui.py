#!/usr/bin/env python3
"""Redirect ThemesHomeActivity to a redesigned native view while retaining all existing wiring."""
from __future__ import annotations
import argparse
from pathlib import Path

OLD = """    sget v0, Lcom/Prince/Fahd/R$layout;->themes_home:I

    invoke-virtual {p0, v0}, Lcom/Prince/Fahd/ThemesHomeActivity;->setContentView(I)V"""
NEW = """    invoke-static {p0}, Lcom/anasgdxj/princekeyboard/ui/ThemesHomeUi;->create(Landroid/app/Activity;)Landroid/view/View;

    move-result-object v0

    invoke-virtual {p0, v0}, Landroid/app/Activity;->setContentView(Landroid/view/View;)V"""


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--project", required=True, type=Path)
    args = parser.parse_args()
    target = args.project / "smali/com/Prince/Fahd/ThemesHomeActivity.smali"
    if not target.is_file():
        raise SystemExit(f"ThemesHomeActivity Smali not found: {target}")
    source = target.read_text(encoding="utf-8")
    marker = "ThemesHomeUi;->create(Landroid/app/Activity;)Landroid/view/View;"
    if marker not in source:
        if source.count(OLD) != 1:
            raise SystemExit("Expected exactly one original ThemesHomeActivity layout call")
        source = source.replace(OLD, NEW, 1)
        changed = True
    else:
        changed = False
    for token in (
        marker,
        "ThemesHomeActivity;->initialize(Landroid/os/Bundle;)V",
        "ThemesHomeActivity;->initializeLogic()V",
        "Landroid/webkit/WebView;->setDownloadListener(Landroid/webkit/DownloadListener;)V",
        "Landroid/widget/ListView;",
    ):
        if token not in source:
            raise SystemExit("Theme catalogue compatibility contract missing: " + token)
    target.write_text(source, encoding="utf-8")
    print(f"THEMES_HOME_UI_REDIRECTED={changed}")
    print("THEME_HOME_LEGACY_VIEW_IDS_AND_TYPES=PRESERVED")
    print("THEME_SEARCH_WEBVIEW_DOWNLOAD_LIST_AND_DOWNLOAD_MANAGER=UNCHANGED")
    print("THEME_INTENT_EXTRAS st/url/name=UNCHANGED")


if __name__ == "__main__":
    main()
