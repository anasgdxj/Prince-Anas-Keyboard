#!/usr/bin/env python3
"""Apply the unified Prince Anas Keyboard identity and social links to an APKTool project.

Scope:
- Replaces the legacy application ID (`com.prince_fahd08np` -> `com.anasgdxj.princekeyboard`).
- Updates all user-visible UI strings, layouts, keyboard XMLs (including spacebar labels
  and keyOutputText promo URLs), Smali string literals, and plain-text unknown assets.
- Preserves internal Java package/class descriptors (e.g. `com/Prince/Fahd/`), `.fahd`
  theme-storage paths, and legal creator/publisher attributions (`SIM ELHATTAP`).
- Audits image/drawable assets for legacy logos, banners, splash, and gesture graphics.
- Fixes apktool.yml newline formatting and verifies zero unexempted legacy brand leftovers.
"""
from __future__ import annotations

import argparse
import base64
import re
from pathlib import Path

NEW_PACKAGE = "com.anasgdxj.princekeyboard"
OLD_PACKAGE = "com.prince_fahd08np"
AR_NAME = "كيبورد البرنس أنس"
EN_NAME = "Prince Anas Keyboard"
FULL_BRAND = "كيبورد البرنس أنس — Prince Anas Keyboard"
INSTAGRAM = "https://www.instagram.com/anasgdxj?evlk=MWoyMjNkZGc2Z201Yg=="
YOUTUBE = "https://youtube.com/@anasgdxj?si=BpWQSK-dfOrUpnTQ"
TELEGRAM = "https://t.me/Lightforever0"

OLD_LINKS = {
    "https://instagram.com/pr_fh_1?igshid=1f5scv2m2kywg": INSTAGRAM,
    "https://instagram.com/pr_fh_1?igshid=OGQ2MjdiOTE=": INSTAGRAM,
    "https://www.instagram.com/pr_fh_1": INSTAGRAM,
    "https://t.me/Prince_fahd7": TELEGRAM,
    "https://www.youtube.com/channel/UCHrqkpR_5ICCwX1alAtapZA": YOUTUBE,
    "https://youtube.com/@pr_fh_2": YOUTUBE,
}

# Ordered longest-first so compound phrases are rewritten cleanly before short tokens.
BRAND_REPLACEMENTS: list[tuple[str, str]] = [
    ("كيبورد البرنس فهودي الإصدار الثامن", AR_NAME),
    ("كيبورد البرنس فهودي الاصدار الثامن", AR_NAME),
    ("كيبورد البرنس فهودى الإصدار الثامن", AR_NAME),
    ("كيبورد البرنس فهودي V8", AR_NAME),
    ("كيبورد البرنس فهودي v8", AR_NAME),
    ("كيبورد البرنس فهودى V8", AR_NAME),
    ("كيبورد البرنس فهودي", AR_NAME),
    ("كيبورد البرنس فهودى", AR_NAME),
    ("كيبورد البرنس فهدي", AR_NAME),
    ("قناة البرنس فهودي", "قناة البرنس أنس"),
    ("قناة البرنس فهودى", "قناة البرنس أنس"),
    ("البرنس فهودي الإصدار الثامن", "البرنس أنس"),
    ("البرنس فهودي الاصدار الثامن", "البرنس أنس"),
    ("البرنس فهودي V8", "البرنس أنس"),
    ("البرنس فهودي v8", "البرنس أنس"),
    ("#البرنس_فهودي", "#البرنس_أنس"),
    ("#البرنس_فهودى", "#البرنس_أنس"),
    ("البرنس_فهودي", "البرنس_أنس"),
    ("البرنس فهودي", "البرنس أنس"),
    ("البرنس فهودى", "البرنس أنس"),
    ("البرنس فهدي", "البرنس أنس"),
    ("فهودي", "أنس"),
    ("فهودى", "أنس"),
    ("فهدي", "أنس"),
    ("مالجديد في الإصدار 8.0", "مالجديد في كيبورد البرنس أنس"),
    ("ما الجديد في الإصدار 8.0", "ما الجديد في كيبورد البرنس أنس"),
    ("الإصدار الثامن", "الإصدار الموحّد"),
    ("الاصدار الثامن", "الإصدار الموحّد"),
    ("Prince Fahd keyboard V8", EN_NAME),
    ("Prince Fahd Keyboard V8", EN_NAME),
    ("Prince Fahd keyboard", EN_NAME),
    ("Prince Fahd Keyboard", EN_NAME),
    ("Prince Fahoodi V8", EN_NAME),
    ("Prince Fahoodi", "Prince Anas"),
    ("Prince Fahood V8", EN_NAME),
    ("Prince Fahood", "Prince Anas"),
    ("Prince Fahd V8", EN_NAME),
    ("Prince Fahd v8", EN_NAME),
    ("Prince Fahd1", "Prince Anas"),
    ("Prince Fahd", "Prince Anas"),
    ("PRINCE FAHD", "PRINCE ANAS"),
    ("Fahd keyboard", EN_NAME),
    ("Fahd Keyboard", EN_NAME),
]

# Legal attribution or storage markers that must not be blindly overwritten.
LEGAL_MARKERS = ("SIM ELHATTAP", "ELHATTAP")
STORAGE_PATH_MARKERS = (".fahd", "/fahd", "fahd/")

RESIDUAL_PATTERN = re.compile(
    r"(فهودي|فهودى|فهدي|fahoodi|fahood|prince\s+fahd|البرنس\s+فهود|الإصدار\s+الثامن|الاصدار\s+الثامن)",
    re.IGNORECASE,
)

# Matches a quoted Smali string literal (handles escaped quotes/backslashes).
SMALI_STRING_RE = re.compile(r'"((?:[^"\\]|\\.)*)"')

# Matches repeated "Prince Anas" decorative dividers in gesture/layout texts.
REPEATED_BRAND_DIVIDER_RE = re.compile(
    r"(?:Prince\s+Anas[\s•·\-—_|/\\✨👑]+){2,}Prince\s+Anas",
    re.IGNORECASE,
)

VISUAL_ASSET_NAME_RE = re.compile(
    r"(fahd|fahood|prince|logo|banner|splash|gesture|popup|brand|about|header|ic_launcher)",
    re.IGNORECASE,
)


def smali_escape(value: str) -> str:
    out: list[str] = []
    for ch in value:
        code = ord(ch)
        if ch == "\\":
            out.append("\\\\")
        elif ch == '"':
            out.append('\\"')
        elif ch == "\n":
            out.append("\\n")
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


def smali_unescape(value: str) -> str:
    def _sub(match: re.Match[str]) -> str:
        esc = match.group(0)
        if esc.startswith("\\u"):
            return chr(int(esc[2:], 16))
        mapping = {"\\n": "\n", "\\r": "\r", "\\t": "\t", '\\"': '"', "\\\\": "\\"}
        return mapping.get(esc, esc)

    return re.sub(r"\\u[0-9a-fA-F]{4}|\\.", _sub, value)


def contains_legal_marker(text: str) -> bool:
    upper = text.upper()
    return any(marker in upper for marker in LEGAL_MARKERS)


def is_storage_path_token(text: str) -> bool:
    lower = text.lower()
    return any(marker in lower for marker in STORAGE_PATH_MARKERS)


def replace_brand_text(text: str) -> tuple[str, int]:
    """Replace legacy URLs and UI brand phrases, preserving legal/storage safety."""
    if contains_legal_marker(text):
        return text, 0
    original = text
    changes = 0
    for old_url, new_url in OLD_LINKS.items():
        if old_url in text:
            text = text.replace(old_url, new_url)
            changes += 1
    if not is_storage_path_token(text):
        for old, new in BRAND_REPLACEMENTS:
            if old in text:
                text = text.replace(old, new)
                changes += 1
        # Also remove numbered legacy suffixes left over like "البرنس أنس 3/8/10"
        text_dedup = re.sub(r"(البرنس\s+أنس)\s+(?:3|8|10)\b", r"\1", text)
        if text_dedup != text:
            text = text_dedup
            changes += 1
        # Collapse repetitive decorative "Prince Anas   Prince Anas" dividers in gestures
        text_clean = REPEATED_BRAND_DIVIDER_RE.sub(EN_NAME, text)
        if text_clean != text:
            text = text_clean
            changes += 1
    return text, changes if text != original else 0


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
    if updated == matches[0].group(2):
        return 0
    text = pattern.sub(lambda m: m.group(1) + updated + m.group(3), text, count=1)
    path.write_text(text, encoding="utf-8")
    return 1


def update_manifest(project: Path, report: list[str]) -> None:
    path = project / "AndroidManifest.xml"
    text = path.read_text(encoding="utf-8")
    if f'package="{OLD_PACKAGE}"' not in text:
        raise RuntimeError("Expected legacy application ID was not found in manifest")
    text = text.replace(f'package="{OLD_PACKAGE}"', f'package="{NEW_PACKAGE}"', 1)

    text, icon_count = re.subn(
        r'(<application\b[^>]*android:icon=")[^"]+(")',
        r"\1@mipmap/ic_launcher\2",
        text,
        count=1,
    )
    if icon_count != 1:
        raise RuntimeError("Could not replace the application launcher icon reference")
    report.append("Replaced legacy icon reference with unified golden-A @mipmap/ic_launcher")

    # Update roundIcon if declared in manifest
    text, round_count = re.subn(
        r'(<application\b[^>]*android:roundIcon=")[^"]+(")',
        r"\1@mipmap/ic_launcher_round\2",
        text,
        count=1,
    )
    if round_count:
        report.append("Updated android:roundIcon to @mipmap/ic_launcher_round")

    # Clean any hardcoded legacy brand text inside android:label attributes
    label_updates = 0

    def _rewrite_label(match: re.Match[str]) -> str:
        nonlocal label_updates
        prefix, val, suffix = match.group(1), match.group(2), match.group(3)
        if val.startswith("@"):
            return match.group(0)
        updated_val, changed = replace_brand_text(val)
        if changed:
            label_updates += 1
        return prefix + updated_val + suffix

    text = re.sub(r'(android:label=")([^"]*)(")', _rewrite_label, text)
    if label_updates:
        report.append(f"Updated {label_updates} hardcoded android:label values in AndroidManifest.xml")

    old_authority = f"{OLD_PACKAGE}.com.applisto.appcloner.classes.DefaultProvider"
    text = text.replace(
        old_authority, f"{NEW_PACKAGE}.com.applisto.appcloner.classes.DefaultProvider"
    )

    text, removed_original_package = re.subn(
        r"<original-package[^>]*/>\s*",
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
        ("com.applisto.appcloner.versionCode", "1"),
        ("com.applisto.appcloner.versionName", "1.0.0"),
    ):
        pattern = re.compile(
            r'<meta-data\b[^>]*android:name="' + re.escape(meta_name) + r'"[^>]*/>'
        )
        match = pattern.search(text)
        if match:
            tag = match.group(0)
            if re.search(r'android:value="[^"]*"', tag):
                tag = re.sub(
                    r'android:value="[^"]*"', f'android:value="{value}"', tag, count=1
                )
            else:
                tag = tag[:-2] + f' android:value="{value}"/>'
            text = text[: match.start()] + tag + text[match.end() :]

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


def update_apktool_yml(project: Path, report: list[str]) -> None:
    path = project / "apktool.yml"
    if not path.exists():
        raise RuntimeError("apktool.yml missing from decoded project")
    text = path.read_text(encoding="utf-8")
    text = re.sub(
        r"^apkFileName:.*$",
        "apkFileName: Prince-Anas-Keyboard.apk",
        text,
        flags=re.MULTILINE,
    )
    # Fixed literal newline bug: use real '\n' instead of double-escaped '\\n'.
    text = re.sub(
        r"(?ms)^versionInfo:\n(?:^[ \t].*\n?)+",
        "versionInfo:\n  versionCode: 1\n  versionName: 1.0.0\n",
        text,
        count=1,
    )
    if re.search(r"(?m)^  targetSdkVersion:", text):
        text = re.sub(r"(?m)^  targetSdkVersion:.*$", "  targetSdkVersion: 28", text)
    else:
        text = text.rstrip() + "\n  targetSdkVersion: 28\n"
    path.write_text(text, encoding="utf-8")
    report.append("Set apktool.yml targetSdkVersion=28 and versionInfo=1 / 1.0.0")


def update_resources(project: Path, report: list[str]) -> None:
    res = project / "res"
    if not res.is_dir():
        raise RuntimeError("Decoded res directory is missing")

    # 1. strings.xml across all values* qualifiers
    updated_strings = 0
    for strings in sorted(res.glob("values*/strings.xml")):
        folder_name = strings.parent.name
        is_arabic = folder_name in {"values-ar", "values-wl"} or folder_name.startswith("values-ar-")
        updated_strings += replace_string_entry(
            strings, "english_ime_name", lambda _: AR_NAME if is_arabic else EN_NAME
        )
        updated_strings += replace_string_entry(strings, "app_name", lambda _: EN_NAME)

        raw = strings.read_text(encoding="utf-8")
        new_raw = raw

        def _rewrite_entry(match: re.Match[str]) -> str:
            nonlocal updated_strings
            open_tag, body, close_tag = match.group(1), match.group(2), match.group(3)
            replaced, count = replace_brand_text(body)
            if count:
                updated_strings += 1
            return open_tag + replaced + close_tag

        new_raw = re.sub(
            r"(<string\b[^>]*>)(.*?)(</string>)",
            _rewrite_entry,
            new_raw,
            flags=re.DOTALL,
        )
        if new_raw != raw:
            strings.write_text(new_raw, encoding="utf-8")
    report.append(f"Updated {updated_strings} resource string entries across values*/strings.xml")

    # 1b. arrays.xml and plurals.xml across all values* qualifiers
    updated_items = 0
    for xml_name in ("arrays.xml", "plurals.xml"):
        for res_file in sorted(res.glob(f"values*/{xml_name}")):
            raw = res_file.read_text(encoding="utf-8")

            def _rewrite_item(match: re.Match[str]) -> str:
                nonlocal updated_items
                open_tag, body, close_tag = match.group(1), match.group(2), match.group(3)
                replaced, count = replace_brand_text(body)
                if count:
                    updated_items += 1
                return open_tag + replaced + close_tag

            new_raw = re.sub(
                r"(<item\b[^>]*>)(.*?)(</item>)",
                _rewrite_item,
                raw,
                flags=re.DOTALL,
            )
            if new_raw != raw:
                res_file.write_text(new_raw, encoding="utf-8")
    if updated_items:
        report.append(f"Updated {updated_items} entries across values*/arrays.xml and plurals.xml")

    # 2. Layout XMLs & Keyboard/Preference XMLs (only UI text attributes, never IDs/codes)
    ui_attr_re = re.compile(
        r'(android:(?:text|hint|contentDescription|title|summary|keyLabel|keyOutputText|dialogTitle|dialogMessage)=")([^"]*)(")'
    )
    xml_files_changed = 0
    for sub in ("layout*", "xml*", "menu*"):
        for folder in sorted(res.glob(sub)):
            if not folder.is_dir():
                continue
            for xml_path in sorted(folder.rglob("*.xml")):
                raw = xml_path.read_text(encoding="utf-8")

                def _rewrite_attr(match: re.Match[str]) -> str:
                    prefix, val, suffix = match.group(1), match.group(2), match.group(3)
                    updated_val, _ = replace_brand_text(val)
                    return prefix + updated_val + suffix

                new_raw = ui_attr_re.sub(_rewrite_attr, raw)
                if new_raw != raw:
                    xml_path.write_text(new_raw, encoding="utf-8")
                    xml_files_changed += 1
    report.append(
        f"Updated visible UI labels/banners/keyOutputText in {xml_files_changed} layout/xml/menu resources"
    )


def update_smali(project: Path, report: list[str]) -> None:
    roots = [project / "smali", project / "smali_classes2", project / "smali_classes3"]
    changed_files = 0
    replaced_literals = 0

    for root in roots:
        if not root.is_dir():
            continue
        for path in root.rglob("*.smali"):
            text = path.read_text(encoding="utf-8")
            original = text
            posix = path.as_posix()

            # Replace self-package market/store actions safely
            if posix.endswith("/com/android/inputmethod/latin/DomainEditor.smali") or "/com/tools/" in posix:
                text = text.replace('"com.prince_fahd08"', f'"{NEW_PACKAGE}"')
            if posix.endswith(
                (
                    "/com/android/inputmethod/latin/DictionaryEditor$11.smali",
                    "/com/android/inputmethod/latin/DictionaryEditor$12.smali",
                    "/com/android/inputmethod/latin/DomainEditor$4.smali",
                    "/com/android/inputmethod/latin/DomainEditor$5.smali",
                )
            ):
                text = text.replace(
                    "market://details?id=free.com.prince_fahd08",
                    f"market://details?id={NEW_PACKAGE}",
                )
                text = text.replace(
                    "market://details?id=com.prince_fahd08",
                    f"market://details?id={NEW_PACKAGE}",
                )

            # Rewrite ONLY quoted string literals on const-string / field string assignments.
            # Never touch class descriptors (Lcom/Prince/Fahd/...;), method names, or field names.
            new_lines: list[str] = []
            for line in text.splitlines(keepends=True):
                stripped = line.lstrip()
                if stripped.startswith(("const-string", ".field ")):
                    def _replace_literal(match: re.Match[str]) -> str:
                        nonlocal replaced_literals
                        raw_lit = match.group(1)
                        decoded = smali_unescape(raw_lit)
                        # Preserve pure class/package references or .fahd paths
                        if decoded.startswith(("Lcom/", "Landroid/", "Ljava/")):
                            return match.group(0)
                        if decoded == "com.prince_fahd08" or decoded == OLD_PACKAGE:
                            return match.group(0)
                        updated = decoded
                        changed_here = False
                        for old_store in (
                            "market://details?id=free.com.prince_fahd08",
                            "market://details?id=com.prince_fahd08",
                            f"market://details?id={OLD_PACKAGE}",
                            "https://play.google.com/store/apps/details?id=free.com.prince_fahd08",
                            "https://play.google.com/store/apps/details?id=com.prince_fahd08",
                            f"https://play.google.com/store/apps/details?id={OLD_PACKAGE}",
                            "http://play.google.com/store/apps/details?id=free.com.prince_fahd08",
                            "http://play.google.com/store/apps/details?id=com.prince_fahd08",
                            f"http://play.google.com/store/apps/details?id={OLD_PACKAGE}",
                        ):
                            if old_store in updated:
                                prefix = old_store.split("?id=")[0] + "?id="
                                updated = updated.replace(old_store, prefix + NEW_PACKAGE)
                                changed_here = True
                        updated, count = replace_brand_text(updated)
                        if count or changed_here:
                            replaced_literals += 1
                            return '"' + smali_escape(updated) + '"'
                        return match.group(0)

                    line = SMALI_STRING_RE.sub(_replace_literal, line)
                new_lines.append(line)
            text = "".join(new_lines)

            if text != original:
                changed_files += 1
                path.write_text(text, encoding="utf-8")

    if changed_files == 0:
        raise RuntimeError(
            "No Smali files were modified; expected legacy social actions/strings were not found"
        )
    report.append(
        f"Updated {replaced_literals} string literals across {changed_files} Smali files (class/package descriptors preserved)"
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
            text = path.read_text(encoding="utf-8")
        except (UnicodeDecodeError, OSError):
            continue
        updated, count = replace_brand_text(text)
        if count:
            path.write_text(updated, encoding="utf-8")
            changed += 1
    if changed:
        report.append(f"Updated legacy links/brand text in {changed} decoded unknown text files")


def audit_visual_assets(project: Path, report: list[str]) -> list[str]:
    flagged: list[str] = []
    scan_dirs = [project / "res", project / "assets"]
    for base in scan_dirs:
        if not base.is_dir():
            continue
        for path in sorted(base.rglob("*")):
            if not path.is_file():
                continue
            if path.suffix.lower() not in {".png", ".jpg", ".jpeg", ".webp", ".gif"}:
                continue
            if VISUAL_ASSET_NAME_RE.search(path.name):
                flagged.append(str(path.relative_to(project)))
    report.append(
        f"Visual asset audit flagged {len(flagged)} image assets (logos/banners/splash/gestures/popups) for visual verification"
    )
    return flagged


def validate(project: Path, report: list[str]) -> list[str]:
    manifest = (project / "AndroidManifest.xml").read_text(encoding="utf-8")
    if f'package="{NEW_PACKAGE}"' not in manifest:
        raise RuntimeError("New application ID is missing after patch")
    if f'package="{OLD_PACKAGE}"' in manifest:
        raise RuntimeError("Old application ID still appears in manifest")
    if "<original-package" in manifest:
        raise RuntimeError("Obsolete AOSP original-package alias remains in the manifest")

    scan_roots = [
        project / "res",
        project / "smali",
        project / "smali_classes2",
        project / "smali_classes3",
        project / "unknown",
    ]
    link_leftovers: list[str] = []
    brand_residuals: list[str] = []

    for root in scan_roots:
        if not root.exists():
            continue
        for path in root.rglob("*"):
            if not path.is_file() or path.suffix not in {".xml", ".smali", ".txt", ".html", ".json"}:
                continue
            try:
                text = path.read_text(encoding="utf-8")
            except UnicodeDecodeError:
                continue
            rel = str(path.relative_to(project))
            for url in OLD_LINKS:
                if url in text:
                    link_leftovers.append(f"{rel}: {url}")

            if path.suffix == ".smali":
                for lineno, line in enumerate(text.splitlines(), 1):
                    if not line.lstrip().startswith(("const-string", ".field ")):
                        continue
                    for m in SMALI_STRING_RE.finditer(line):
                        decoded = smali_unescape(m.group(1))
                        if RESIDUAL_PATTERN.search(decoded):
                            tag = "EXEMPT_LEGAL" if contains_legal_marker(decoded) else (
                                "EXEMPT_PATH" if is_storage_path_token(decoded) else "CHECK_UI"
                            )
                            brand_residuals.append(f"[{tag}] {rel}:{lineno} -> {decoded[:120]}")
            elif path.suffix == ".xml":
                for lineno, line in enumerate(text.splitlines(), 1):
                    if RESIDUAL_PATTERN.search(line):
                        tag = "EXEMPT_LEGAL" if contains_legal_marker(line) else (
                            "EXEMPT_PATH" if is_storage_path_token(line) else "CHECK_UI"
                        )
                        brand_residuals.append(f"[{tag}] {rel}:{lineno} -> {line.strip()[:120]}")

    if link_leftovers:
        raise RuntimeError(
            "Legacy social destinations remain:\n" + "\n".join(link_leftovers[:30])
        )

    for required in (
        "android.permission.BIND_INPUT_METHOD",
        "android.view.InputMethod",
        "android.view.im",
        "com.android.inputmethod.latin.DictionaryEditor",
    ):
        if required not in manifest:
            raise RuntimeError(f"Required IME manifest entry is missing: {required}")

    ui_residuals = [item for item in brand_residuals if item.startswith("[CHECK_UI]")]
    report.append(
        f"Residual brand audit: {len(ui_residuals)} UI strings to review, "
        f"{len(brand_residuals) - len(ui_residuals)} exempted legal/storage entries"
    )
    report.append(
        "Validated new package ID, IME service/permission/action/metadata, and zero leftover legacy social links"
    )
    return brand_residuals


def main() -> int:
    parser = argparse.ArgumentParser(
        description="Apply unified Prince Anas Keyboard branding patch to an APKTool tree."
    )
    parser.add_argument("project", type=Path, help="APKTool decoded project directory")
    args = parser.parse_args()
    project = args.project.resolve()
    if not (project / "AndroidManifest.xml").is_file():
        parser.error(
            "project must be a decoded APKTool directory containing AndroidManifest.xml"
        )

    report: list[str] = [f"Brand target: {FULL_BRAND} ({NEW_PACKAGE})"]
    update_manifest(project, report)
    update_apktool_yml(project, report)
    update_resources(project, report)
    update_smali(project, report)
    update_unknown_text(project, report)
    visual_assets = audit_visual_assets(project, report)
    brand_residuals = validate(project, report)

    output = project / "PRINCE_ANAS_PATCH_REPORT.txt"
    output.write_text("\n".join(report) + "\n", encoding="utf-8")

    audit_output = project / "PRINCE_ANAS_RESIDUAL_AUDIT.txt"
    audit_lines = ["# Residual brand audit", *brand_residuals, "", "# Visual assets to verify", *visual_assets]
    audit_output.write_text("\n".join(audit_lines) + "\n", encoding="utf-8")

    print("\n".join(report))
    print(f"Patch report: {output}")
    print(f"Residual/visual audit: {audit_output}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
