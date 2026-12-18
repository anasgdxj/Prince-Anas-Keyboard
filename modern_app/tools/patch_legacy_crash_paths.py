#!/usr/bin/env python3
"""Patch legacy LatinIME crash paths without changing keyboard core behavior."""
from __future__ import annotations
import argparse
from pathlib import Path

DICT = Path("smali/com/android/inputmethod/latin/DictionaryEditor.smali")
DOMAIN = Path("smali/com/android/inputmethod/latin/DomainEditor.smali")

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

def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("apktool_project", type=Path)
    args = parser.parse_args()
    root = args.apktool_project
    replace_once(root / DICT, OLD_CONTACTS, NEW_CONTACTS, "contacts-permission-and-security-guard")
    replace_once(root / DOMAIN, OLD_DOMAIN, NEW_DOMAIN, "domain-editor-null-guard")
    d = (root / DICT).read_text(encoding="utf-8")
    p = (root / DOMAIN).read_text(encoding="utf-8")
    assert 'checkSelfPermission(Ljava/lang/String;)I' in d
    assert '.catch Ljava/lang/SecurityException;' in d
    assert 'if-eqz v2, :cond_help_screen_missing' in p
    assert 'invoke-virtual {v2, v3}, Landroid/preference/Preference;->setTitle' in p
    print("CRASH_PATCH_STATIC_VALIDATION=PASS")

if __name__ == "__main__":
    main()
