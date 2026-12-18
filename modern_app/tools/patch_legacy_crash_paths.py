#!/usr/bin/env python3
"""Patch legacy LatinIME crash paths without changing keyboard core behavior."""
from __future__ import annotations
import argparse
from pathlib import Path

DICT = Path("smali/com/android/inputmethod/latin/DictionaryEditor.smali")
DOMAIN = Path("smali/com/android/inputmethod/latin/DomainEditor.smali")
KEYBOARD_VIEW = Path("smali/com/android/inputmethod/latin/LatinKeyboardBaseView.smali")

OLD_CONTACTS = """    .line 706
    new-instance v8, Lcom/android/inputmethod/latin/ContactsDictionary;

    .line 707
    const/4 v9, 0x4

    invoke-direct {v8, p0, v9}, Lcom/android/inputmethod/latin/ContactsDictionary;-><init>(Landroid/content/Context;I)V

    .line 706
    iput-object v8, p0, Lcom/android/inputmethod/latin/DictionaryEditor;->mContactsDictionary:Lcom/android/inputmethod/latin/ContactsDictionary;

    .line 710
    :cond_3
"""
NEW_CONTACTS = """    # Contacts are optional. Never request permission from the IME service.
    const-string v9, "android.permission.READ_CONTACTS"

    invoke-virtual {p0, v9}, Landroid/content/Context;->checkSelfPermission(Ljava/lang/String;)I

    move-result v9

    if-eqz v9, :cond_contacts_permission_granted

    const/4 v8, 0x0

    iput-object v8, p0, Lcom/android/inputmethod/latin/DictionaryEditor;->mContactsDictionary:Lcom/android/inputmethod/latin/ContactsDictionary;

    goto :cond_3

    :cond_contacts_permission_granted
    .line 706
    :try_start_contacts_dictionary
    new-instance v8, Lcom/android/inputmethod/latin/ContactsDictionary;

    .line 707
    const/4 v9, 0x4

    invoke-direct {v8, p0, v9}, Lcom/android/inputmethod/latin/ContactsDictionary;-><init>(Landroid/content/Context;I)V
    :try_end_contacts_dictionary
    .catch Ljava/lang/SecurityException; {:try_start_contacts_dictionary .. :try_end_contacts_dictionary} :catch_contacts_dictionary

    iput-object v8, p0, Lcom/android/inputmethod/latin/DictionaryEditor;->mContactsDictionary:Lcom/android/inputmethod/latin/ContactsDictionary;

    goto :cond_3

    :catch_contacts_dictionary
    move-exception v8

    const/4 v8, 0x0

    iput-object v8, p0, Lcom/android/inputmethod/latin/DictionaryEditor;->mContactsDictionary:Lcom/android/inputmethod/latin/ContactsDictionary;

    .line 710
    :cond_3
"""
OLD_DOMAIN = """    move-result-object v2

    new-instance v3, Ljava/lang/String;

    invoke-direct {v3, v1}, Ljava/lang/String;-><init>([C)V

    invoke-virtual {v2, v3}, Landroid/preference/Preference;->setTitle(Ljava/lang/CharSequence;)V

    .line 141
"""
NEW_DOMAIN = """    move-result-object v2

    # help_screen is absent in some reconstructed preference trees.
    # It is a branding-only title update; skip it safely when unavailable.
    if-eqz v2, :cond_help_screen_missing

    new-instance v3, Ljava/lang/String;

    invoke-direct {v3, v1}, Ljava/lang/String;-><init>([C)V

    invoke-virtual {v2, v3}, Landroid/preference/Preference;->setTitle(Ljava/lang/CharSequence;)V

    :cond_help_screen_missing
    .line 141
"""

def replace_once(path: Path, old: str, new: str, label: str) -> None:
    text = path.read_text(encoding="utf-8")
    if new in text:
        print(f"ALREADY_PATCHED {label}")
        return
    count = text.count(old)
    if count != 1:
        raise SystemExit(f"PATCH_ABORT {label}: expected one anchor, found {count} in {path}")
    path.write_text(text.replace(old, new, 1), encoding="utf-8")
    print(f"PATCHED {label}")

def patch_keyboard_canvas(root: Path) -> None:
    path = root / KEYBOARD_VIEW
    text = path.read_text(encoding="utf-8")

    # Preserve a full-bitmap clip baseline. Region.Op.REPLACE is rejected on
    # Android P+; restore the baseline before intersecting the dirty rectangle.
    old_canvas = """    invoke-direct {v3, v4}, Landroid/graphics/Canvas;-><init>(Landroid/graphics/Bitmap;)V

    move-object/from16 v0, p0
"""
    new_canvas = """    invoke-direct {v3, v4}, Landroid/graphics/Canvas;-><init>(Landroid/graphics/Bitmap;)V

    # Save the original full-bitmap clip as the reset baseline.
    invoke-virtual {v3}, Landroid/graphics/Canvas;->save()I

    move-object/from16 v0, p0
"""
    if new_canvas not in text:
        count = text.count(old_canvas)
        if count != 1:
            raise SystemExit(f"PATCH_ABORT keyboard-canvas-baseline: expected one anchor, found {count} in {path}")
        text = text.replace(old_canvas, new_canvas, 1)
        print("PATCHED keyboard-canvas-baseline")
    else:
        print("ALREADY_PATCHED keyboard-canvas-baseline")

    old_clip = """    iget-object v3, v0, Lcom/android/inputmethod/latin/LatinKeyboardBaseView;->mDirtyRect:Landroid/graphics/Rect;

    sget-object v4, Landroid/graphics/Region$Op;->REPLACE:Landroid/graphics/Region$Op;

    invoke-virtual {v2, v3, v4}, Landroid/graphics/Canvas;->clipRect(Landroid/graphics/Rect;Landroid/graphics/Region$Op;)Z
"""
    new_clip = """    # Reset to the full-bitmap baseline so dirty clips never accumulate.
    const/4 v4, 0x1

    invoke-virtual {v2, v4}, Landroid/graphics/Canvas;->restoreToCount(I)V

    invoke-virtual {v2}, Landroid/graphics/Canvas;->save()I

    move-result v4

    iget-object v3, v0, Lcom/android/inputmethod/latin/LatinKeyboardBaseView;->mDirtyRect:Landroid/graphics/Rect;

    invoke-virtual {v2, v3}, Landroid/graphics/Canvas;->clipRect(Landroid/graphics/Rect;)Z
"""
    if new_clip not in text:
        count = text.count(old_clip)
        if count != 1:
            raise SystemExit(f"PATCH_ABORT keyboard-dirty-clip: expected one REPLACE anchor, found {count} in {path}")
        text = text.replace(old_clip, new_clip, 1)
        print("PATCHED keyboard-dirty-clip")
    else:
        print("ALREADY_PATCHED keyboard-dirty-clip")

    if "Region$Op;->REPLACE" in text or "clipRect(Landroid/graphics/Rect;Landroid/graphics/Region$Op;)Z" in text:
        raise SystemExit("PATCH_ABORT keyboard-canvas: deprecated REPLACE clip remains")
    if "Canvas;->restoreToCount(I)V" not in text or "Canvas;->clipRect(Landroid/graphics/Rect;)Z" not in text:
        raise SystemExit("PATCH_ABORT keyboard-canvas: modern clip/reset calls missing")
    path.write_text(text, encoding="utf-8")


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("apktool_project", type=Path)
    args = parser.parse_args()
    root = args.apktool_project
    replace_once(root / DICT, OLD_CONTACTS, NEW_CONTACTS, "contacts-permission-and-security-guard")
    replace_once(root / DOMAIN, OLD_DOMAIN, NEW_DOMAIN, "domain-editor-null-guard")
    patch_keyboard_canvas(root)
    d = (root / DICT).read_text(encoding="utf-8")
    p = (root / DOMAIN).read_text(encoding="utf-8")
    assert 'checkSelfPermission(Ljava/lang/String;)I' in d
    assert '.catch Ljava/lang/SecurityException;' in d
    assert 'if-eqz v2, :cond_help_screen_missing' in p
    assert 'invoke-virtual {v2, v3}, Landroid/preference/Preference;->setTitle' in p
    k = (root / KEYBOARD_VIEW).read_text(encoding="utf-8")
    assert "Region$Op;->REPLACE" not in k
    assert "Canvas;->restoreToCount(I)V" in k
    assert "Canvas;->clipRect(Landroid/graphics/Rect;)Z" in k
    print("CRASH_PATCH_STATIC_VALIDATION=PASS")

if __name__ == "__main__":
    main()
