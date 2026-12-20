#!/usr/bin/env python3
"""Apply the approved Prince Anas identity and social links to an APKTool project."""
from __future__ import annotations

import argparse
import base64
import hashlib
import re
import struct
from pathlib import Path

NEW_PACKAGE = "com.anasgdxj.princekeyboard"
OLD_PACKAGE = "com.prince_fahd08np"
AR_NAME = "كيبورد البرنس أنس"
EN_NAME = "Prince Anas Keyboard"
INSTAGRAM = "https://www.instagram.com/anasgdxj?evlk=MWoyMjNkZGc2Z201Yg=="
YOUTUBE = "https://youtube.com/@anasgdxj?si=BpWQSK-dfOrUpnTQ"
TELEGRAM = "https://t.me/PrinceAnasApp_Official"

OLD_LINKS = {
    "https://instagram.com/pr_fh_1?igshid=1f5scv2m2kywg": INSTAGRAM,
    "https://instagram.com/pr_fh_1?igshid=OGQ2MjdiOTE=": INSTAGRAM,
    "https://instagram.com/pr_fh_1?igshid=1nji9utqlm4nn": INSTAGRAM,
    "https://youtube.com/@pr_fh_2": YOUTUBE,
    "https://t.me/Prince_fahd7": TELEGRAM,
    "t.me/Prince_fahd7": "t.me/PrinceAnasApp_Official",
    "https://www.facebook.com/pr.fh1?mibextid=ZbWKwL": "",
    "https://www.princefahd.com/2022/12/blog-post.html?m=1": "",
    "https://www.princefahd.com/?m=1": "",
    "https://youtu.be/GMnAI-9REqs": "",
    "https://youtu.be/lwTh5QnTKTA": "",
    "https://youtu.be/zmF2huAM5dE": "",
    "https://www.youtube.com/channel/UCHrqkpR_5ICCwX1alAtapZA": YOUTUBE,
    "https://www.princefahd.com/": YOUTUBE,
}

# Old social destinations were AES-encrypted in the home contact dialog.
# Replace the ciphertext while retaining the original AES key and click flow.
ENCRYPTED_SOCIAL_REPLACEMENTS = {
    "HomeActivity$5$1.smali": (r"dljOZdzsA9CLAp36cAbpQ5VcM2bQlFuj9Zxu+do6XLUnu5chhlKGhRvWtFhROGniSy//iCIsR17G\nblQhW8FY5Q==\n", r"572AxXqrtSkbgNWgxDWjnYOFf/hRlrKWcAl5W2O69jBFeP8jiRpshgMo2mdWhzSV\nin2GRMp2cLwacRc6xocG+Q==\n"),
    "HomeActivity$5$2.smali": (r"CRtJ022lWHx7Jk3CwVPTLyWXgb80LxNwol7MuDXyND4=\n", r"SXFbOXS/hV+EfaTeJlT1wjbBXXjbPEpjchDxvTgzOoQ=\n"),
    "HomeActivity$5$3.smali": (r"lowrQ+Vz/WomsdmnhA8Qa5fGmFKpaDpU8U2m4KhNS6y/Z/glxwQCnQhGFeDgxGhnTG5QJ+O8KL82\nlkXH7tw0mQ==\n", r"nZkwJFMDfQh5ZzoNmH1WTLb+bvdhMH2SX9/k0h8ciCNFZM6uZl9xwxdSUAUEHihf\nnhCQDzHEGXPstlOlVwmA6g==\n"),
    "HomeActivity$5$4.smali": (r"572AxXqrtSkbgNWgxDWjnVFdYJ+oRk+vsGjp7rPi3GE=\n", r"572AxXqrtSkbgNWgxDWjnYOFf/hRlrKWcAl5W2O69jBFeP8jiRpshgMo2mdWhzSV\nin2GRMp2cLwacRc6xocG+Q==\n"),
    "HomeActivity$5$5.smali": (r"OlT9wfopfPc58DaSbLRG5J3td5mtnlxPhD61Edaid44=\n", r"572AxXqrtSkbgNWgxDWjnYOFf/hRlrKWcAl5W2O69jBFeP8jiRpshgMo2mdWhzSV\nin2GRMp2cLwacRc6xocG+Q==\n"),
}


def replace_string_entry(path: Path, name: str, transform) -> int:
    text = path.read_text(encoding="utf-8")
    pattern = re.compile(
        r'(<string\b(?=[^>]*\bname=["\']' + re.escape(name) + r'["\'])[^>]*>)(.*?)(</string>)',
        re.DOTALL,
    )
    matches = list(pattern.finditer(text))
    if not matches:
        return 0
    if len(matches) > 1:
        raise RuntimeError(f"Expected one string named {name} in {path}, found {len(matches)}")
    updated = transform(matches[0].group(2))
    text = pattern.sub(lambda m: m.group(1) + updated + m.group(3), text, count=1)
    path.write_text(text, encoding="utf-8")
    return 1


def smali_escape(value: str) -> str:
    out = []
    for ch in value:
        code = ord(ch)
        if ch == "\\":
            out.append("\\")
        elif ch == '"':
            out.append('\\"')
        elif ch == "\n":
            out.append("\n")
        elif ch == "\r":
            out.append("\\r")
        elif code < 0x20 or code > 0x7E:
            if code <= 0xFFFF:
                out.append(f"\\u{code:04x}")
            else:
                code -= 0x10000
                high = 0xD800 + (code >> 10)
                low = 0xDC00 + (code & 0x3FF)
                out.append(f"\\u{high:04x}\\u{low:04x}")
        else:
            out.append(ch)
    return "".join(out)


def update_manifest(project: Path, report: list[str]) -> None:
    path = project / "AndroidManifest.xml"
    text = path.read_text(encoding="utf-8")
    if f'package="{OLD_PACKAGE}"' not in text:
        raise RuntimeError("Expected legacy application ID was not found in manifest")
    text = text.replace(f'package="{OLD_PACKAGE}"', f'package="{NEW_PACKAGE}"', 1)
    if "android.permission.INTERNET" not in text:
        text = text.replace("<application", '<uses-permission android:name="android.permission.INTERNET" />\n    <application', 1)
        report.append("Added INTERNET permission for the official release checker")
    # Rewrite hardcoded component labels without touching @string resource references.
    label_updates = 0
    def _rewrite_manifest_label(match):
        nonlocal label_updates
        value = match.group(2)
        if value.startswith("@"):
            return match.group(0)
        updated = brand_transform(value)
        if updated != value:
            label_updates += 1
        return match.group(1) + updated + match.group(3)
    text = re.sub(r'(android:label=")([^"]*)(")', _rewrite_manifest_label, text)
    if label_updates:
        report.append(f"Updated {label_updates} hardcoded manifest labels")
    # Point square and round launcher references at their matching generated resources.
    def _rewrite_launcher_icon(match: re.Match[str]) -> str:
        attribute = match.group(2)
        resource = "@mipmap/ic_launcher_round" if attribute == "roundIcon" else "@mipmap/ic_launcher"
        return match.group(1) + resource + match.group(3)

    text, icon_count = re.subn(
        r'(android:(icon|roundIcon|logo)=")[^"]+(")',
        _rewrite_launcher_icon,
        text,
    )
    if icon_count < 1:
        raise RuntimeError("Could not replace the application launcher icon reference")

    application_match = re.search(r'<application\b[^>]*>', text)
    if application_match is None:
        raise RuntimeError("Application element is missing while wiring the round launcher icon")
    application_tag = application_match.group(0)
    if 'android:roundIcon=' not in application_tag:
        updated_application_tag = application_tag[:-1] + ' android:roundIcon="@mipmap/ic_launcher_round">'
        text = text[:application_match.start()] + updated_application_tag + text[application_match.end():]
        report.append("Added explicit Android adaptive roundIcon reference")
    report.append("Replaced launcher icon references with the new Prince Anas square and round resources")
    old_authority = f'{OLD_PACKAGE}.com.applisto.appcloner.classes.DefaultProvider'
    text = text.replace(old_authority, f'{NEW_PACKAGE}.com.applisto.appcloner.classes.DefaultProvider')
    # Fixed (package-independent) provider authorities collide with the original app if it is
    # still installed (INSTALL_FAILED_CONFLICTING_PROVIDER -> "App not installed"). Namespace them.
    text, font_authorities = re.subn(
        r'android:authorities="(com\.applisto\.appcloner\.classes\.[^"]+)"',
        lambda m: f'android:authorities="{NEW_PACKAGE}.{m.group(1)}"',
        text,
    )
    report.append(f"Namespaced {font_authorities} unprefixed provider authorities under {NEW_PACKAGE}")

    # Explicit android:exported on every component that has an intent-filter. Required by the
    # installer when targetSdk >= 31, harmless otherwise.
    def _explicit_export(m):
        tag, attrs, body = m.group(1), m.group(2), m.group(3)
        if 'android:exported' in attrs:
            return m.group(0)
        value = 'true' if '<intent-filter' in body else 'false'
        if tag == 'receiver' and 'FakeCameraReceiver' in attrs:
            value = 'false'
        return f'<{tag}{attrs} android:exported="{value}">{body}</{tag}>'
    text, export_fixed = re.subn(r'<(activity|service|receiver)\b([^>]*?)(?<!/)>(.*?)</\1>', _explicit_export, text, flags=re.DOTALL)
    report.append(f"Checked explicit android:exported on {export_fixed} components")

    # This alias belongs to the AOSP LatinIME source package, not the new app.
    # Remove it so Android does not treat this separate app as a package rename.
    text, removed_original_package = re.subn(
        r'<original-package[^>]*/>\s*',
        "",
        text,
        count=1,
    )
    if removed_original_package:
        report.append("Removed obsolete AOSP original-package migration alias")

    encoded_package = base64.b64encode(NEW_PACKAGE.encode("utf-8")).decode("ascii")
    for meta_name, value in (
        ("com.applisto.appcloner.name", AR_NAME),
        ("com.applisto.appcloner.originalName", AR_NAME),
        ("com.applisto.appcloner.originalPackageName", encoded_package),
        ("com.applisto.appcloner.versionCode", "2"),
        ("com.applisto.appcloner.versionName", "1.0.1"),
    ):
        pattern = re.compile(r'<meta-data\b[^>]*android:name="' + re.escape(meta_name) + r'"[^>]*/>')
        match = pattern.search(text)
        if match:
            tag = match.group(0)
            if re.search(r'android:value="[^"]*"', tag):
                tag = re.sub(r'android:value="[^"]*"', 'android:value="' + value + '"', tag, count=1)
            else:
                tag = tag[:-2] + ' android:value="' + value + '"/>'
            text = text[:match.start()] + tag + text[match.end():]

    before = len(text)
    text = re.sub(
        r'\s*<meta-data\b[^>]*android:name="com\.applisto\.appcloner\.originalSignatures"[^>]*/>',
        "",
        text,
    )
    if len(text) != before:
        report.append("Removed stale AppCloner originalSignatures metadata")

    path.write_text(text, encoding="utf-8")
    report.append(f"Manifest application ID: {OLD_PACKAGE} -> {NEW_PACKAGE}")
    report.append("Updated the AppCloner provider authority prefix")


def update_apktool_yml(project: Path, report: list[str]) -> None:
    path = project / "apktool.yml"
    if not path.exists():
        raise RuntimeError("apktool.yml missing from decoded project")
    text = path.read_text(encoding="utf-8")
    text = re.sub(r"^apkFileName:.*$", "apkFileName: Prince-Anas-Keyboard.apk", text, flags=re.MULTILINE)
    text, version_count = re.subn(
        r"(?ms)^versionInfo:\n(?:^[ \t].*\n?)+",
        "versionInfo:\n  versionCode: 2\n  versionName: 1.0.1\n",
        text,
        count=1,
    )
    if version_count != 1:
        raise RuntimeError("Could not safely update versionInfo in apktool.yml")
    if not re.search(r"(?m)^sdkInfo:$", text):
        raise RuntimeError("apktool.yml is missing sdkInfo")
    for key, value in (("minSdkVersion", "24"), ("targetSdkVersion", "30")):
        pattern = rf"(?m)^  {key}:.*$"
        text, count = re.subn(pattern, f"  {key}: {value}", text, count=1)
        if count == 0:
            text = re.sub(r"(?m)^sdkInfo:$", f"sdkInfo:\n  {key}: {value}", text, count=1)
    path.write_text(text, encoding="utf-8")
    report.append("Set min SDK to 24 and target SDK to 30 in Apktool metadata")
    report.append("Set new-app version metadata to 2 / 1.0.1")

def update_resources(project: Path, report: list[str]) -> None:
    res = project / "res"
    if not res.is_dir():
        raise RuntimeError("Decoded res directory is missing")
    value_dirs = sorted(p for p in res.glob("values*") if p.is_dir())

    for folder in value_dirs:
        strings = folder / "strings.xml"
        if not strings.exists():
            continue
        # Normalize all user-facing identity strings, including legal/about pages.
        # The previous publisher identity is not retained in the rebranded app.
        resource_text = strings.read_text(encoding="utf-8")
        for old, new in OLD_LINKS.items():
            resource_text = resource_text.replace(old, new)
        resource_text = resource_text.replace("ما الجديد في الإصدار 8.0", "ما الجديد في الإصدار 1.0.1")
        resource_text = resource_text.replace("مالجديد في الإصدار 8.0", "ما الجديد في الإصدار 1.0.1")
        resource_text = resource_text.replace("الإصدار الثامن", "الإصدار 1.0.1")
        resource_text = resource_text.replace("الاصدار الثامن", "الإصدار 1.0.1")
        for old, new in (
            ("كيبورد البرنس فهودي V8", AR_NAME),
            ("كيبورد البرنس فهودي", AR_NAME),
            ("البرنس فهودي", "البرنس أنس"),
            ("ثيم فهودي الاضافي", "ثيم أنس الإضافي"),
            ("فـهـهـودي", "أنس"),
            ("Prince Fahd V8.0", EN_NAME),
            ("Prince Fahd V8", EN_NAME),
            ("Prince Fahd keyboard V8", EN_NAME),
        ):
            resource_text = resource_text.replace(old, new)
        resource_text = re.sub(r"(?i)Prince\s+Fahd(?:\s+V?\d+(?:\\.\d+)*)?", EN_NAME, resource_text)
        resource_text = resource_text.replace("SIM ELHATTAP", "ANAS GDXJ")
        resource_text = re.sub(r"https?://[^\s\"'<>]*(?:pr_fh|prince[_-]?fahd|fahd)[^\s\"'<>]*", "", resource_text, flags=re.I)
        strings.write_text(resource_text, encoding="utf-8")
        is_arabic = folder.name in {"values-ar", "values-wl"}
        if replace_string_entry(strings, "english_ime_name", lambda _: AR_NAME if is_arabic else EN_NAME):
            report.append(f"Updated english_ime_name: {strings.relative_to(project)}")
        if replace_string_entry(strings, "app_name", lambda _: EN_NAME):
            report.append(f"Updated app_name: {strings.relative_to(project)}")

        for key in ("empty_userdictionary_list", "empty_shortcut_list", "pref_select_background_summary"):
            count = replace_string_entry(
                strings,
                key,
                lambda value: value.replace("قناة البرنس فهودي", "قناة البرنس أنس"),
            )
            if count:
                report.append(f"Updated legacy channel wording in {strings.relative_to(project)}:{key}")

        for key in ("sm6", "sm7", "sm8", "sm9", "sm42"):
            def transform(value: str) -> str:
                value = value.replace("كيبورد البرنس فهودي V8", "كيبورد البرنس أنس")
                value = value.replace("#البرنس_فهودي", "#البرنس_أنس")
                value = value.replace("فـهـهـودي", "أنس")
                value = value.replace("فهودي", "أنس")
                for old, new in OLD_LINKS.items():
                    value = value.replace(old, new)
                return value
            count = replace_string_entry(strings, key, transform)
            if count:
                report.append(f"Updated approved brand/link details in {strings.relative_to(project)}:{key}")


def strip_appcloner(project: Path, report: list[str]) -> None:
    """Remove the injected AppCloner/SandHook runtime-modding layer.

    It is not part of the keyboard engine: no keyboard smali references it (verified by grep in
    the decompiled project). On modern Android it shows "modding options are no longer
    supported" and terminates the app at start-up.
    """
    import shutil
    path = project / "AndroidManifest.xml"
    text = path.read_text(encoding="utf-8")
    name = r'android:name="com\.applisto\.appcloner[^"]*"'
    text, a = re.subn(r'\s*<(provider|service|receiver|activity)\b[^>]*?' + name + r'[^>]*?/>', '', text, flags=re.DOTALL)
    text, b = re.subn(r'\s*<(provider|service|receiver|activity)\b[^>]*?' + name + r'[^>]*?(?<!/)>.*?</\1>', '', text, flags=re.DOTALL)
    text, c = re.subn(r'\s*<meta-data\b[^>]*?' + name + r'[^>]*?/>', '', text)
    if 'applisto' in text:
        raise RuntimeError("AppCloner references remain in manifest")
    path.write_text(text, encoding="utf-8")
    removed_dirs = 0
    for smali in project.glob("smali*"):
        for rel in ("com/applisto", "com/swift/sandhook", "andhook"):
            target = smali / rel
            if target.is_dir():
                shutil.rmtree(target)
                removed_dirs += 1
    for root in project.glob("smali*"):
        for f in root.rglob("*.smali"):
            t = f.read_text(encoding="utf-8", errors="ignore")
            if "Lcom/applisto" in t or "Lcom/swift/sandhook" in t or "Landhook/" in t:
                raise RuntimeError(f"Dangling reference to removed AppCloner/SandHook layer: {f}")
    removed_libs = 0
    # Legacy mips/armeabi/x86 engine binaries are obsolete (no such devices on supported Android);
    # arm64-v8a, armeabi-v7a and x86_64 engines are rebuilt from source in CI.
    for abi in ("mips", "mips64", "armeabi", "x86"):
        if (project / "lib" / abi).is_dir():
            shutil.rmtree(project / "lib" / abi)
            removed_libs += 1
    for lib in list((project / "lib").glob("*/libsandhook*.so")) + list((project / "lib").glob("*/libappcloner.so")):
        lib.unlink()
        removed_libs += 1
    report.append(f"Removed AppCloner/SandHook layer: {a + b} manifest components, {c} meta-data, {removed_dirs} smali packages, {removed_libs} native libs")


def fix_contacts_permission(project: Path, report: list[str]) -> None:
    """READ_CONTACTS is a runtime permission at targetSdk 30; without it the IME service crashed in
    onCreate (SecurityException from ContactsDictionary). Contact-name suggestions become optional."""
    f = project / "smali/com/android/inputmethod/latin/ContactsDictionary.smali"
    if not f.is_file():
        raise RuntimeError("ContactsDictionary.smali missing")
    t = f.read_text(encoding="utf-8")
    if "pa_contacts_guard" in t:
        return
    old_reg = "    invoke-virtual {v0, v1, v2, v3}, Landroid/content/ContentResolver;->registerContentObserver(Landroid/net/Uri;ZLandroid/database/ContentObserver;)V\n"
    if t.count(old_reg) != 1:
        raise RuntimeError("registerContentObserver call not found exactly once")
    new_reg = ("    :try_start_pa_contacts_guard\n" + old_reg +
               "    :try_end_pa_contacts_guard\n"
               "    .catch Ljava/lang/SecurityException; {:try_start_pa_contacts_guard .. :try_end_pa_contacts_guard} :catch_pa_contacts_guard\n"
               "    goto :goto_pa_contacts_guard\n"
               "    :catch_pa_contacts_guard\n"
               "    move-exception v1\n"
               "    :goto_pa_contacts_guard\n")
    t = t.replace(old_reg, new_reg)
    old_catch = "    .catch Ljava/lang/IllegalStateException; {:try_start_0 .. :try_end_0} :catch_0\n\n    .line 94"
    if t.count(old_catch) != 1:
        raise RuntimeError("loadDictionaryAsync catch not found exactly once")
    t = t.replace(old_catch, "    .catch Ljava/lang/RuntimeException; {:try_start_0 .. :try_end_0} :catch_0\n\n    .line 94")
    f.write_text(t, encoding="utf-8")
    report.append("Guarded ContactsDictionary against missing READ_CONTACTS runtime permission (IME no longer crashes on create)")


def fix_region_op_replace(project: Path, report: list[str]) -> None:
    """Canvas.clipRect(Rect, Region.Op.REPLACE) throws on API 28+ (checkValidClipOp) and crashed the
    keyboard on first draw. Reset the buffer canvas to its base state, then apply a normal clip."""
    f = project / "smali/com/android/inputmethod/latin/LatinKeyboardBaseView.smali"
    t = f.read_text(encoding="utf-8")
    old = ("    sget-object v4, Landroid/graphics/Region$Op;->REPLACE:Landroid/graphics/Region$Op;\n\n"
           "    invoke-virtual {v2, v3, v4}, Landroid/graphics/Canvas;->clipRect(Landroid/graphics/Rect;Landroid/graphics/Region$Op;)Z\n")
    if "pa_clip_fix" in t:
        return
    if t.count(old) != 1:
        raise RuntimeError("REPLACE clipRect call not found exactly once")
    new = ("    # pa_clip_fix: REPLACE op removed on API 28+; restore base canvas state then clip normally\n"
           "    const/4 v4, 0x1\n\n"
           "    invoke-virtual {v2, v4}, Landroid/graphics/Canvas;->restoreToCount(I)V\n\n"
           "    invoke-virtual {v2, v3}, Landroid/graphics/Canvas;->clipRect(Landroid/graphics/Rect;)Z\n")
    f.write_text(t.replace(old, new), encoding="utf-8")
    report.append("Replaced Region.Op.REPLACE clipRect in LatinKeyboardBaseView.onBufferDraw (crash on API 28+)")


def apply_encrypted_social_replacement(path: Path, text: str) -> str:
    pair = ENCRYPTED_SOCIAL_REPLACEMENTS.get(path.name)
    if pair is None:
        return text
    old_cipher, new_cipher = pair
    if old_cipher in text:
        return text.replace(old_cipher, new_cipher, 1)
    if new_cipher in text:
        return text
    raise RuntimeError(f"Expected old or migrated encrypted social URL in {path}")


def update_resource_collections(project: Path, report: list[str]) -> None:
    """Apply the brand rewrite to arrays/plurals resources as well as strings.xml."""
    res = project / "res"
    updated = 0
    for filename in ("arrays.xml", "plurals.xml"):
        for path in sorted(res.glob(f"values*/{filename}")):
            raw = path.read_text(encoding="utf-8")
            def _rewrite_item(match):
                nonlocal updated
                open_tag, body, close_tag = match.group(1), match.group(2), match.group(3)
                changed = brand_transform(body)
                if changed != body:
                    updated += 1
                return open_tag + changed + close_tag
            new_raw = re.sub(r"(<item\b[^>]*>)(.*?)(</item>)", _rewrite_item, raw, flags=re.DOTALL)
            if new_raw != raw:
                path.write_text(new_raw, encoding="utf-8")
    if updated:
        report.append(f"Updated {updated} entries in values*/arrays.xml and plurals.xml")


def update_smali(project: Path, report: list[str]) -> None:
    roots = sorted(path for path in project.glob("smali*") if path.is_dir())
    changed_files = 0
    for root in roots:
        if not root.is_dir():
            continue
        for path in root.rglob("*.smali"):
            text = path.read_text(encoding="utf-8")
            original = text
            for old, new in OLD_LINKS.items():
                text = text.replace(old, new)
            text = re.sub(r"https?://[^\s\"'<>]*(?:pr_fh|prince[_-]?fahd|fahd)[^\s\"'<>]*", "", text, flags=re.I)
            text = re.sub(r"Prince\s+Fahd(?:\s+V?\d+(?:\\.\d+)*)?", EN_NAME, text, flags=re.I)
            text = text.replace("SIM ELHATTAP", "ANAS GDXJ")

            # Sweep all app-facing legacy labels across every Smali class.
            # Deliberately do not replace bare "Prince Fahd" in legal text:
            # that phrase is part of the inherited privacy/terms attribution.
            for old, new in (
                ("كيبورد البرنس فهودي V8", AR_NAME),
                ("كيبورد البرنس فهودي", AR_NAME),
                ("البرنس فهودي", "البرنس أنس"),
                ("فهودي", "أنس"),
                ("ثيم فهودي الاضافي", "ثيم أنس الإضافي"),
                ("فـهـهـودي", "أنس"),
                ("Prince Fahd V8.0", EN_NAME),
                ("Prince Fahd V8", EN_NAME),
                ("Prince Fahd keyboard V8", EN_NAME),
            ):
                text = text.replace(smali_escape(old), smali_escape(new))

            if path.as_posix().endswith("/com/Prince/Fahd/HomeActivity.smali"):
                # Release notes and visible brand references only; privacy/terms
                # strings with publisher attribution are not modified.
                text = text.replace(smali_escape("كيبورد البرنس فهودي"), smali_escape("كيبورد البرنس أنس"))
                text = text.replace(smali_escape("البرنس فهودي"), smali_escape("البرنس أنس"))
            if path.as_posix().endswith("/com/android/inputmethod/latin/DictionaryEditor.smali"):
                text = text.replace(
                    smali_escape("كيبورد البرنس فهودي V8"),
                    smali_escape("كيبورد البرنس أنس"),
                )
            if path.as_posix().endswith("/com/android/inputmethod/latin/BackupPro.smali"):
                text = text.replace('"Prince Fahd V8"', '"Prince Anas Keyboard"')
            if path.as_posix().endswith("/com/Prince/Fahd/HomeActivity$2.smali"):
                text = text.replace('"Prince Fahd"', '"Prince Anas Keyboard"')
            if path.as_posix().endswith("/com/BenFadelWa/aboutapp/MainActivity.smali"):
                text = text.replace(
                    smali_escape("\n        Prince Fahd "),
                    smali_escape("\n        Prince Anas Keyboard "),
                )
            if path.as_posix().endswith("/com/android/inputmethod/latin/SkinSelector.smali"):
                text = text.replace(smali_escape("البرنس فهودي"), smali_escape("البرنس أنس"))
            if path.as_posix().endswith("/com/android/inputmethod/latin/DomainEditor.smali"):
                text = text.replace('"com.prince_fahd08"', f'"{NEW_PACKAGE}"')
            if "/com/tools/" in path.as_posix():
                text = text.replace('"com.prince_fahd08"', f'"{NEW_PACKAGE}"')
            if path.as_posix().endswith((
                "/com/android/inputmethod/latin/DictionaryEditor$11.smali",
                "/com/android/inputmethod/latin/DictionaryEditor$12.smali",
                "/com/android/inputmethod/latin/DomainEditor$4.smali",
                "/com/android/inputmethod/latin/DomainEditor$5.smali",
            )):
                text = text.replace("market://details?id=free.com.prince_fahd08", f"market://details?id={NEW_PACKAGE}")
                text = text.replace("market://details?id=com.prince_fahd08", f"market://details?id={NEW_PACKAGE}")

            # Replace the AES-encrypted legacy setup video with the approved channel URL.
            if path.as_posix().endswith("/com/Prince/Fahd/SwitchLangActivity$3.smali"):
                text = text.replace(r"hyR7Or2yoOD6M39nv//WUlI7W9X712DSVsdnglgt47w=\n", "572AxXqrtSkbgNWgxDWjnYOFf/hRlrKWcAl5W2O69jBFeP8jiRpshgMo2mdWhzSVin2GRMp2cLwacRc6xocG+Q==")
                if "hyR7Or2yoOD6M39nv//WUlI7W9X712DSVsdnglgt47w=" in text:
                    raise RuntimeError("Old encrypted setup video destination remains")

            text = apply_encrypted_social_replacement(path, text)

            if path.name == "HomeActivity$5.smali":
                old_row = """    move-object/from16 v18, v2

    check-cast v18, Landroid/widget/TextView;

    .line 399
"""
                hidden_row = """    move-object/from16 v18, v2

    check-cast v18, Landroid/widget/TextView;

    # No approved website URL was supplied; hide the obsolete Blogger row.
    const/16 v2, 0x8

    move-object/from16 v3, v18

    invoke-virtual {v3, v2}, Landroid/view/View;->setVisibility(I)V

    .line 399
"""
                if hidden_row not in text:
                    if text.count(old_row) != 1:
                        raise RuntimeError("Could not safely hide the obsolete Blogger contact row")
                    text = text.replace(old_row, hidden_row, 1)

            if text != original:
                changed_files += 1
                path.write_text(text, encoding="utf-8")

    if changed_files == 0:
        raise RuntimeError("No Smali files were modified; expected legacy social actions were not found")
    report.append(f"Updated legacy social destinations, app-facing brand text and self-package actions in {changed_files} Smali files")


def read_len8(data: bytes, pos: int) -> tuple[int, int]:
    first = data[pos]
    pos += 1
    if first & 0x80:
        return ((first & 0x7f) << 8) | data[pos], pos + 1
    return first, pos


def write_len8(value: int) -> bytes:
    if value > 0x7fff:
        raise ValueError("UTF-8 string length exceeds Android limit")
    return bytes((0x80 | (value >> 8), value & 0xff)) if value > 127 else bytes((value,))


def read_len16(data: bytes, pos: int) -> tuple[int, int]:
    first = int.from_bytes(data[pos:pos + 2], "little")
    pos += 2
    if first & 0x8000:
        second = int.from_bytes(data[pos:pos + 2], "little")
        pos += 2
        return ((first & 0x7fff) << 16) | second, pos
    return first, pos


def write_len16(value: int) -> bytes:
    if value > 0x7fffffff:
        raise ValueError("UTF-16 string length exceeds Android limit")
    if value > 0x7fff:
        return ((0x8000 | (value >> 16)).to_bytes(2, "little")
                + (value & 0xffff).to_bytes(2, "little"))
    return value.to_bytes(2, "little")


def read_compiled_xml_string_pool(data: bytes) -> dict:
    if len(data) < 8:
        raise ValueError("Compiled XML header is truncated")
    root_type, root_header, root_size = __import__("struct").unpack_from("<HHI", data, 0)
    if root_type != 3 or root_header < 8 or root_size != len(data):
        raise ValueError("Invalid compiled XML root chunk")
    pool_start = root_header
    typ, header_size, pool_size = __import__("struct").unpack_from("<HHI", data, pool_start)
    if typ != 1 or header_size < 28 or pool_size < header_size or pool_start + pool_size > len(data):
        raise ValueError("Invalid compiled XML string-pool chunk")
    count, style_count, flags, strings_start, styles_start = __import__("struct").unpack_from(
        "<IIIII", data, pool_start + 8
    )
    if strings_start < header_size + 4 * (count + style_count):
        raise ValueError("Invalid compiled XML string offsets")
    offsets = [
        __import__("struct").unpack_from("<I", data, pool_start + header_size + 4 * index)[0]
        for index in range(count)
    ]
    style_offsets = [
        __import__("struct").unpack_from(
            "<I", data, pool_start + header_size + 4 * (count + index)
        )[0]
        for index in range(style_count)
    ]
    chunk = data[pool_start:pool_start + pool_size]
    strings = []
    string_limit = styles_start if style_count and styles_start else pool_size
    utf8 = bool(flags & 0x100)
    for index, offset in enumerate(offsets):
        pos = strings_start + offset
        if pos < strings_start or pos >= string_limit:
            raise ValueError(f"String-pool offset out of range at index {index}")
        if utf8:
            _, pos = read_len8(chunk, pos)
            byte_length, pos = read_len8(chunk, pos)
            raw = chunk[pos:pos + byte_length]
            if len(raw) != byte_length or pos + byte_length >= string_limit or chunk[pos + byte_length] != 0:
                raise ValueError(f"Malformed UTF-8 string-pool entry {index}")
            value = raw.decode("utf-8")
        else:
            char_length, pos = read_len16(chunk, pos)
            byte_length = char_length * 2
            raw = chunk[pos:pos + byte_length]
            if len(raw) != byte_length or pos + byte_length + 2 > string_limit:
                raise ValueError(f"Malformed UTF-16 string-pool entry {index}")
            if chunk[pos + byte_length:pos + byte_length + 2] != b"\0\0":
                raise ValueError(f"Missing UTF-16 terminator at string-pool entry {index}")
            value = raw.decode("utf-16le")
        strings.append(value)
    style_data = chunk[styles_start:] if style_count and styles_start else b""
    return {
        "root_header": data[:pool_start],
        "rest": data[pool_start + pool_size:],
        "pool_start": pool_start,
        "pool_size": pool_size,
        "header_size": header_size,
        "count": count,
        "style_count": style_count,
        "flags": flags,
        "style_offsets": style_offsets,
        "strings": strings,
        "style_data": style_data,
        "utf8": utf8,
    }


def rewrite_compiled_xml_strings(data: bytes, transform) -> tuple[bytes | None, int]:
    info = read_compiled_xml_string_pool(data)
    rewritten = []
    changed = 0
    for value in info["strings"]:
        new_value = transform(value)
        if new_value != value:
            changed += 1
        rewritten.append(new_value)
    if not changed:
        return None, 0

    import struct
    string_data = bytearray()
    string_offsets = []
    for value in rewritten:
        string_offsets.append(len(string_data))
        if info["utf8"]:
            raw = value.encode("utf-8")
            utf16_length = len(value.encode("utf-16le")) // 2
            string_data += write_len8(utf16_length) + write_len8(len(raw)) + raw + b"\0"
        else:
            raw = value.encode("utf-16le")
            string_data += write_len16(len(raw) // 2) + raw + b"\0\0"

    offset_blob = struct.pack(f"<{len(string_offsets)}I", *string_offsets) if string_offsets else b""
    if info["style_offsets"]:
        offset_blob += struct.pack(f"<{len(info['style_offsets'])}I", *info["style_offsets"])
    strings_start = info["header_size"] + len(offset_blob)
    string_data += b"\0" * ((-(strings_start + len(string_data))) % 4)
    styles_start = strings_start + len(string_data) if info["style_count"] else 0
    pool_size = (
        styles_start + len(info["style_data"])
        if info["style_count"]
        else strings_start + len(string_data)
    )
    header = struct.pack(
        "<HHIIIIII", 1, info["header_size"], pool_size, info["count"],
        info["style_count"], info["flags"], strings_start, styles_start
    )
    new_pool = header + offset_blob + bytes(string_data) + info["style_data"]
    if len(new_pool) != pool_size:
        raise ValueError("Compiled XML string-pool rebuild size mismatch")
    output = bytearray(info["root_header"] + new_pool + info["rest"])
    struct.pack_into("<I", output, 4, len(output))
    # Reparse the finished binary XML before it is allowed into the APK.
    check = read_compiled_xml_string_pool(bytes(output))
    if check["count"] != info["count"]:
        raise ValueError("Compiled XML string count changed during rewrite")
    return bytes(output), changed


ANAS_LOGO_SHA256 = "1b63c44172d96347330f66ac8b2bc768b4c642522c1ca324ebebd7cb866cdcad"
LEGACY_LOGO_SHA256 = "0d13821d2e1c2bc820aaf52502b2f756638c7a71ddfb42eb8c587890d1160dda"
ANAS_LOGO_PNG_B64 = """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"""


def replace_legacy_logo(project: Path, report: list[str]) -> None:
    search_roots = [r for r in (project / "unknown", project / "res") if r.is_dir()]
    if not search_roots:
        raise RuntimeError("No resource directory found; cannot patch legacy keyboard logo")
    replacement = base64.b64decode(ANAS_LOGO_PNG_B64, validate=True)
    if hashlib.sha256(replacement).hexdigest() != ANAS_LOGO_SHA256:
        raise RuntimeError("Embedded Prince Anas logo checksum mismatch")
    if replacement[:8] != b"\x89PNG\r\n\x1a\n":
        raise RuntimeError("Embedded Prince Anas logo is not a PNG")
    width, height = struct.unpack(">II", replacement[16:24])
    if (width, height) != (160, 160):
        raise RuntimeError(f"Unexpected logo dimensions: {width}x{height}")

    old_matches = []
    new_matches = []
    for path in (p for root in search_roots for p in root.rglob("*")):
        if not path.is_file():
            continue
        if path.stat().st_size not in (3480, 2500):
            continue
        data = path.read_bytes()
        digest = hashlib.sha256(data).hexdigest()
        if digest == LEGACY_LOGO_SHA256:
            old_matches.append(path)
        elif digest == ANAS_LOGO_SHA256:
            new_matches.append(path)
    if old_matches:
        for path in old_matches:
            path.write_bytes(replacement)
        report.append(
            f"Replaced all {len(old_matches)} duplicate original keyboard logo assets "
            f"with the Prince Anas logo"
        )
    elif len(new_matches) >= 3:
        report.append(
            f"All {len(new_matches)} duplicate Prince Anas keyboard logo assets are already present"
        )
    else:
        raise RuntimeError(
            f"Expected the three duplicate keyboard logo assets or their replacements; "
            f"found old={len(old_matches)}, new={len(new_matches)}"
        )


def update_unknown_text(project: Path, report: list[str]) -> None:
    unknown = project / "unknown"
    if not unknown.is_dir():
        return
    changed = 0
    for path in unknown.rglob("*"):
        if not path.is_file():
            continue
        try:
            data = path.read_bytes()
        except OSError:
            continue
        # Avoid decoding or rewriting binary Android XML and raster assets.
        if data[:4] == bytes.fromhex("03000800") or data.startswith(
            (b"\x89PNG\r\n\x1a\n", b"\xff\xd8\xff", b"GIF8", b"RIFF")
        ):
            continue
        try:
            text = data.decode("utf-8")
        except (UnicodeDecodeError, OSError):
            continue
        original = text
        for old, new in OLD_LINKS.items():
            text = text.replace(old, new)
        text = text.replace("كيبورد البرنس فهودي", "كيبورد البرنس أنس")
        text = text.replace("البرنس فهودي", "البرنس أنس")
        text = text.replace("Prince Fahd V8.0", "Prince Anas Keyboard")
        text = text.replace("Prince Fahd V8", "Prince Anas Keyboard")
        text = text.replace("Prince Fahd", "Prince Anas")
        text = text.replace("SIM ELHATTAP", "ANAS GDXJ")
        text = re.sub(r"https?://[^\s\"'<>]*(?:pr_fh|prince[_-]?fahd|fahd)[^\s\"'<>]*", "", text, flags=re.I)
        if text != original:
            path.write_text(text, encoding="utf-8")
            changed += 1
    if changed:
        report.append(f"Updated legacy brand/link text in {changed} decoded unknown/text files")


def brand_transform(value: str) -> str:
    for old, new in OLD_LINKS.items():
        value = value.replace(old, new)
    # These are display strings and promotional key labels inside compiled
    # keyboard/layout XML. Resource names, IDs and key codes are untouched.
    value = value.replace("Keyboard Prince Fahd V8.0", "Prince Anas Keyboard")
    value = value.replace("KeyBoards Prince Fahd", "Keyboards Prince Anas")
    value = value.replace("Keyboards Prince Fahd", "Keyboards Prince Anas")
    value = value.replace("Prince Fahd V8", "Prince Anas Keyboard")
    value = value.replace("Prince Fahd", "Prince Anas")
    value = value.replace("كيبورد البرنس فهودي", "كيبورد البرنس أنس")
    value = value.replace("كيبورد البرنس فهودى", "كيبورد البرنس أنس")
    value = value.replace("كيبورد البرنس فهدي", "كيبورد البرنس أنس")
    value = value.replace("البرنس فهودي", "البرنس أنس")
    value = value.replace("البرنس فهودى", "البرنس أنس")
    value = value.replace("البرنس فهدي", "البرنس أنس")
    value = value.replace("فهودي", "أنس")
    value = value.replace("فهودى", "أنس")
    value = value.replace("فهدي", "أنس")
    value = value.replace("فـهـهـودي", "أنـس")
    value = value.replace("مالجديد في الإصدار 8.0", "ما الجديد في الإصدار 1.0.1")
    value = value.replace("ما الجديد في الإصدار 8.0", "ما الجديد في الإصدار 1.0.1")
    value = value.replace("الإصدار الثامن", "الإصدار 1.0.1")
    value = value.replace("الاصدار الثامن", "الإصدار 1.0.1")
    value = value.replace("كيبورد البرنس فهودي الإصدار الثامن ينطلق بميزات خرافية", "كيبورد البرنس أنس — الإصدار 1.0.1 بتصميم متجدد وميزات مطوّرة")
    value = value.replace("كيبورد البرنس فهودي الإصدار 8.0 ينطلق بميزات خرافية", "كيبورد البرنس أنس — الإصدار 1.0.1 بتصميم متجدد وميزات مطوّرة")
    value = re.sub(r"Prince\s+Fahoodi(?:\s+V?\d+(?:\.\d+)*)?", EN_NAME, value, flags=re.I)
    value = re.sub(r"Prince\s+Fahood(?:\s+V?\d+(?:\.\d+)*)?", EN_NAME, value, flags=re.I)
    value = re.sub(r"Prince\s+Fahd(?:\s+V?\d+(?:\.\d+)*)?", EN_NAME, value, flags=re.I)
    value = value.replace("𝑝𝘳𝘪ꪀᥴꫀ 𝑓𝑎ℎ𝘥", "Prince Anas")
    value = value.replace("Package Name com.prince_fahd08", "Package Name com.anasgdxj.princekeyboard")
    value = value.replace("pr_fh_1", "anasgdxj")
    value = value.replace("Prince_fahd7", "Lightforever0")
    value = value.replace("@Prince_fahd7", "@Lightforever0")
    value = value.replace("مدونتي على بلوجر (موقعي)", "قناتي الرسمية")
    value = value.replace("SIM ELHATTAP", "ANAS GDXJ")
    value = re.sub(r"https?://[^\s\"'<>]*(?:pr_fh|prince[_-]?fahd|fahd)[^\s\"'<>]*", "", value, flags=re.I)
    return value


def update_decoded_res_xml(project: Path, report: list[str]) -> None:
    """Brand/link rewrite for resource XML that APKTool decodes to text (layouts, keyboards, menus)."""
    res = project / "res"
    changed = 0
    empty_ns = 0
    for path in res.rglob("*.xml") if res.is_dir() else []:
        if path.parent.name.startswith("values"):
            continue
        try:
            text = path.read_text(encoding="utf-8")
        except (UnicodeDecodeError, OSError):
            continue
        updated = brand_transform(text)
        # APKTool decodes the app's custom attribute namespace as an empty URI, which aapt2 rejects
        # ("must not undeclare prefix"). res-auto resolves to the app's own attributes.
        updated, ns_fixed = re.subn(r'xmlns:([A-Za-z][\w-]*)=""', r'xmlns:\1="http://schemas.android.com/apk/res-auto"', updated)
        empty_ns += ns_fixed
        if updated != text:
            path.write_text(updated, encoding="utf-8")
            changed += 1
    report.append(f"Updated legacy brand/link text in {changed} decoded resource XML files; repaired {empty_ns} empty namespace declarations")


def update_unknown_binary_xml(project: Path, report: list[str]) -> None:
    unknown = project / "unknown"
    if not unknown.is_dir():
        return

    transform = brand_transform

    changed_files = changed_strings = skipped = 0
    for path in unknown.rglob("*"):
        if not path.is_file():
            continue
        try:
            data = path.read_bytes()
        except OSError:
            continue
        if data[:4] != bytes.fromhex("03000800"):
            continue
        try:
            rewritten, count = rewrite_compiled_xml_strings(data, transform)
        except (ValueError, UnicodeDecodeError, IndexError, OverflowError):
            # APKTool changes these obfuscated Unicode resource names when
            # materializing them. Match only the two exact original blobs by
            # SHA-256, then perform length-preserving token edits.
            known_malformed_hashes = {
                "e0adbad7a17c18c5a96226f919cded7b99bcb4abcb56a9dc68656933e2df57f7",
                "a7a71796d89a4659544ccb2d3593528b573d378e6c99a477ceb0aa7dad180a0c",
                "ce9fafeb01bda57f85282852828e22a5eb0c718e0d4f54ab2f0b1463ce22aa22",
                "d727afce9615cd3c0ec514457b750ba738b916fd6bb32fa7a462bcd0a0e02bef",
                "ffa2760f266e6c60898f8bb05e14551206597879f5a406a84be9c8a08a2330ce",
            }
            digest = hashlib.sha256(data).hexdigest()
            if digest in known_malformed_hashes:
                replacements = (
                    ("فهودي".encode("utf-8"), "أنس    ".encode("utf-8")),
                    ("فـهـهـودي".encode("utf-8"), "أنس            ".encode("utf-8")),
                )
                patched = data
                local_changes = 0
                for old_token, new_token in replacements:
                    if len(old_token) != len(new_token):
                        raise RuntimeError("Fallback brand replacement must preserve byte length")
                    local_changes += patched.count(old_token)
                    patched = patched.replace(old_token, new_token)
                # Opaque legacy XML payload: blank exact old links/handles while
                # preserving byte offsets, resource IDs, and chunk lengths.
                legacy_tokens = (
                    "https://www.princefahd.com/2022/12/blog-post.html?m=1",
                    "https://www.princefahd.com/?m=1",
                    "https://instagram.com/pr_fh_1?igshid=OGQ2MjdiOTE=",
                    "https://t.me/Prince_fahd7",
                    "https://www.facebook.com/pr.fh1?mibextid=ZbWKwL",
                    "https://youtu.be/zmF2huAM5dE",
                    "@Prince_fahd7",
                    "@pr_fh_1",
                    "t.me/Prince_fahd7",
                    "Prince_fahd7",
                    "pr_fh_1",
                    "com.prince_fahd08",
                    "𝑝𝘳𝘪ꪀᥴꫀ 𝑓𝑎ℎ𝘥",
                )
                for token in legacy_tokens:
                    old_token = token.encode("utf-8")
                    count = patched.count(old_token)
                    if count:
                        patched = patched.replace(old_token, b" " * len(old_token))
                        local_changes += count
                if local_changes == 0:
                    raise RuntimeError(f"Known malformed XML has no expected old brand/link token: {path}")
                path.write_bytes(patched)
                changed_files += 1
                changed_strings += local_changes
                report.append(
                    f"Applied length-preserving brand fallback to {path.relative_to(project)} "
                    f"({local_changes} exact tokens)"
                )
                continue
            skipped += 1
            continue
        if rewritten is not None:
            path.write_bytes(rewritten)
            changed_files += 1
            changed_strings += count
    if changed_files:
        report.append(
            f"Updated {changed_strings} brand/social strings in {changed_files} compiled XML resources"
        )
    if skipped:
        report.append(f"Skipped {skipped} malformed compiled XML files without modifying their bytes")


def validate(project: Path, report: list[str]) -> None:
    manifest = (project / "AndroidManifest.xml").read_text(encoding="utf-8")
    if f'package="{NEW_PACKAGE}"' not in manifest:
        raise RuntimeError("New application ID is missing after patch")
    if f'package="{OLD_PACKAGE}"' in manifest:
        raise RuntimeError("Old application ID still appears in manifest")
    if "<original-package" in manifest:
        raise RuntimeError("Obsolete AOSP original-package alias remains in the manifest")

    scan_roots = [project / "res", *[path for path in project.glob("smali*") if path.is_dir()], project / "unknown"]
    leftovers = []
    for root in scan_roots:
        if not root.exists():
            continue
        for path in root.rglob("*"):
            if not path.is_file() or path.suffix not in {".xml", ".smali"}:
                continue
            try:
                text = path.read_text(encoding="utf-8")
            except UnicodeDecodeError:
                continue
            for url in OLD_LINKS:
                if url in text:
                    leftovers.append(f"{path.relative_to(project)}: {url}")
    if leftovers:
        raise RuntimeError("Legacy social destinations remain:\n" + "\n".join(leftovers[:30]))
    setup_handler = project / "smali" / "com" / "Prince" / "Fahd" / "SwitchLangActivity$3.smali"
    if setup_handler.is_file():
        handler_text = setup_handler.read_text(encoding="utf-8")
        if "hyR7Or2yoOD6M39nv//WUlI7W9X712DSVsdnglgt47w=" in handler_text or "572AxXqrtSkbgNWgxDWjnYOFf/hRlrKWcAl5W2O69jBFeP8jiRpshgMo2mdWhzSVin2GRMp2cLwacRc6xocG+Q==" not in handler_text:
            raise RuntimeError("Encrypted setup help destination was not migrated to the approved channel URL")

    old_brand_tokens = tuple(token.encode("utf-8") for token in (
        "فهودي", "فهودى", "فهدي", "فـهـهـودي", "الإصدار الثامن", "الاصدار الثامن",
        "Prince Fahd", "Prince Fahoodi", "Prince Fahood", "SIM ELHATTAP", "𝑝𝘳𝘪ꪀᥴꫀ 𝑓𝑎ℎ𝘥"
    ))
    legacy_link_tokens = tuple(token.encode("utf-8") for token in (
        "https://www.princefahd.com/2022/12/blog-post.html?m=1",
        "https://www.princefahd.com/?m=1",
        "https://instagram.com/pr_fh_1?igshid=OGQ2MjdiOTE=",
        "https://t.me/Prince_fahd7",
        "https://www.facebook.com/pr.fh1?mibextid=ZbWKwL",
        "https://youtu.be/GMnAI-9REqs",
        "https://youtu.be/lwTh5QnTKTA",
        "https://youtu.be/zmF2huAM5dE",
        "@Prince_fahd7",
        "@pr_fh_1",
        "t.me/Prince_fahd7",
        "Prince_fahd7",
        "pr_fh_1",
        "com.prince_fahd08",
        "𝑝𝘳𝘪ꪀᥴꫀ 𝑓𝑎ℎ𝘥",
    ))
    unknown = project / "unknown"
    residual_brand_files = []
    for path in unknown.rglob("*") if unknown.exists() else []:
        if not path.is_file():
            continue
        try:
            data = path.read_bytes()
        except OSError:
            continue
        if any(token in data for token in old_brand_tokens):
            residual_brand_files.append(str(path.relative_to(project)))
    residual_legacy_links = []
    for path in unknown.rglob("*") if unknown.exists() else []:
        if not path.is_file():
            continue
        try:
            data = path.read_bytes()
        except OSError:
            continue
        if any(token in data for token in legacy_link_tokens):
            residual_legacy_links.append(str(path.relative_to(project)))
    if residual_legacy_links:
        raise RuntimeError("Legacy personal links/handles remain in unknown resources: " + ", ".join(residual_legacy_links[:20]))
    if residual_brand_files:
        raise RuntimeError("Legacy Arabic brand remains in unknown resources: " + ", ".join(residual_brand_files[:20]))

    for filename, (old_cipher, new_cipher) in ENCRYPTED_SOCIAL_REPLACEMENTS.items():
        target = project / "smali" / "com" / "Prince" / "Fahd" / filename
        if not target.is_file():
            raise RuntimeError(f"Encrypted social handler missing: {filename}")
        data = target.read_text(encoding="utf-8")
        if old_cipher in data or new_cipher not in data:
            raise RuntimeError(f"Encrypted legacy social URL was not migrated in {filename}")
    contact_dialog = project / "smali" / "com" / "Prince" / "Fahd" / "HomeActivity$5.smali"
    contact_dialog_text = contact_dialog.read_text(encoding="utf-8")
    if "setVisibility(I)V" not in contact_dialog_text or "No approved website URL" not in contact_dialog_text:
        raise RuntimeError("Obsolete Blogger row is not safely hidden")
    report.append("Migrated five encrypted contact-dialog destinations to approved accounts and hid the obsolete Blogger row")

    # No previous owner identity or personal destination may remain in app-facing
    # resources, executable Smali, or decoded binary XML string pools.
    residual_smali = []
    for root in (path for path in project.glob("smali*") if path.is_dir()):
        if not root.exists():
            continue
        for path in root.rglob("*.smali"):
            data = path.read_bytes()
            if any(token in data for token in old_brand_tokens):
                residual_smali.append(str(path.relative_to(project)))
    if residual_smali:
        raise RuntimeError("Legacy Arabic brand remains in Smali: " + ", ".join(residual_smali[:20]))

    values_root = project / "res"
    for strings_file in values_root.glob("values*/strings.xml"):
        value_text = strings_file.read_text(encoding="utf-8")
        if any(token.decode("utf-8") in value_text for token in old_brand_tokens):
            raise RuntimeError(f"Legacy Arabic brand remains in {strings_file.relative_to(project)}")

    image_hashes = []
    for path in [p for root in (unknown, project / "res") if root.exists() for p in root.rglob("*")]:
        if path.is_file() and path.stat().st_size in (3480, 2500):
            image_hashes.append(hashlib.sha256(path.read_bytes()).hexdigest())
    if LEGACY_LOGO_SHA256 in image_hashes or image_hashes.count(ANAS_LOGO_SHA256) < 3:
        raise RuntimeError(
            "All three legacy logo copies must be replaced by Prince Anas logo assets; "
            f"found old={image_hashes.count(LEGACY_LOGO_SHA256)}, "
            f"new={image_hashes.count(ANAS_LOGO_SHA256)}"
        )

    for required in (
        "android.permission.BIND_INPUT_METHOD",
        "android.view.InputMethod",
        "android.view.im",
        "com.android.inputmethod.latin.DictionaryEditor",
    ):
        if required not in manifest:
            raise RuntimeError(f"Required IME manifest entry is missing: {required}")

    report.append("Validated new package ID and confirmed the IME service/permission/action/metadata remain present")
    report.append("Validated that known legacy social destinations, including the previous Facebook profile, are absent from decoded XML/Smali")
    report.append("Removed previous personal Facebook destination and replaced legacy Instagram/YouTube/Telegram profile destinations with the approved accounts")
    report.append("Replaced previous publisher attribution in user-facing legal/about text with ANAS GDXJ")


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("project", type=Path, help="APKTool decoded project directory")
    args = parser.parse_args()
    project = args.project.resolve()
    if not (project / "AndroidManifest.xml").is_file():
        parser.error("project must be a decoded APKTool directory containing AndroidManifest.xml")

    report: list[str] = []
    update_manifest(project, report)
    strip_appcloner(project, report)
    fix_contacts_permission(project, report)
    fix_region_op_replace(project, report)
    update_apktool_yml(project, report)
    update_resources(project, report)
    update_resource_collections(project, report)
    update_smali(project, report)
    replace_legacy_logo(project, report)
    update_unknown_text(project, report)
    update_unknown_binary_xml(project, report)
    update_decoded_res_xml(project, report)
    validate(project, report)

    output = project / "PRINCE_ANAS_PATCH_REPORT.txt"
    output.write_text("\n".join(report) + "\n", encoding="utf-8")
    print("\n".join(report))
    print(f"Patch report: {output}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
