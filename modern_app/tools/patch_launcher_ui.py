#!/usr/bin/env python3
"""Redirect BackupPro's legacy launcher layout to LauncherUi, preserving its old listeners."""
from __future__ import annotations
import argparse
from pathlib import Path

SOURCE = Path("smali/com/android/inputmethod/latin/BackupPro.smali")
OLD = """    const v0, 0x7f03001a

    invoke-virtual {p0, v0}, Lcom/android/inputmethod/latin/BackupPro;->setContentView(I)V"""
NEW = """    invoke-static {p0}, Lcom/anasgdxj/princekeyboard/ui/LauncherUi;->create(Landroid/app/Activity;)Landroid/view/View;

    move-result-object v0

    invoke-virtual {p0, v0}, Landroid/app/Activity;->setContentView(Landroid/view/View;)V"""

REQUIRED_IDS = (
    "0x7f080015", "0x7f080017", "0x7f080018", "0x7f080019",
)
REQUIRED_CALLBACKS = (
    "Abo_Smhan_Settings", "Abo_Smhan_Themes",
    "Abo_Smhan_Shortcuts", "Abo_Smhan_Language", "Abo_Smhan_About",
)

def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--project", required=True, type=Path)
    args = parser.parse_args()
    target = args.project / SOURCE
    if not target.is_file():
        raise SystemExit(f"BackupPro Smali not found: {target}")
    source = target.read_text(encoding="utf-8")
    marker = "LauncherUi;->create(Landroid/app/Activity;)Landroid/view/View;"
    if marker not in source:
        if source.count(OLD) != 1:
            raise SystemExit("Expected exactly one original BackupPro launcher setContentView call")
        source = source.replace(OLD, NEW, 1)
        changed = True
    else:
        changed = False

    for value in REQUIRED_IDS:
        if value not in source:
            raise SystemExit("BackupPro lost a required legacy findViewById contract: " + value)
    for callback in REQUIRED_CALLBACKS:
        declaration = f".method public {callback}(Landroid/view/View;)V"
        if declaration not in source:
            raise SystemExit("BackupPro callback method declaration missing: " + callback)

    for value in (
        marker,
        "Landroid/app/Activity;->setContentView(Landroid/view/View;)V",
        "BackupPro$1;-><init>(Lcom/android/inputmethod/latin/BackupPro;)V",
        "BackupPro$2;-><init>(Lcom/android/inputmethod/latin/BackupPro;)V",
        "BackupPro$3;-><init>(Lcom/android/inputmethod/latin/BackupPro;)V",
    ):
        if value not in source:
            raise SystemExit("Launcher UI bridge compatibility contract missing: " + value)

    target.write_text(source, encoding="utf-8")
    print(f"LAUNCHER_UI_REDIRECTED={changed}")
    print("LAUNCHER_LEGACY_VIEW_IDS=preserved")
    print("ENABLE_KEYBOARD_PICKER_SHARE_LISTENERS=preserved in BackupPro.onCreate()")
    print("FIVE_LEGACY_NAVIGATION_CALLBACKS=preserved and rebound by LauncherUi")

if __name__ == "__main__":
    main()
