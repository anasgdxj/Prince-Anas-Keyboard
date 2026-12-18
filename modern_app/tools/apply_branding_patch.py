#!/usr/bin/env python3
"""Apply the approved Prince Anas identity and social links to an APKTool project."""
from __future__ import annotations

import argparse
import base64
import re
from pathlib import Path

NEW_PACKAGE = "com.anasgdxj.princekeyboard"
OLD_PACKAGE = "com.prince_fahd08np"
AR_NAME = "كيبورد البرنس أنس"
EN_NAME = "Prince Anas Keyboard"
INSTAGRAM = "https://www.instagram.com/anasgdxj?evlk=MWoyMjNkZGc2Z201Yg=="
YOUTUBE = "https://youtube.com/@anasgdxj?si=BpWQSK-dfOrUpnTQ"
TELEGRAM = "https://t.me/Lightforever0"

OLD_LINKS = {
    "https://instagram.com/pr_fh_1?igshid=1f5scv2m2kywg": INSTAGRAM,
    "https://instagram.com/pr_fh_1?igshid=OGQ2MjdiOTE=": INSTAGRAM,
    "https://instagram.com/pr_fh_1?igshid=1nji9utqlm4nn": INSTAGRAM,
    "https://youtube.com/@pr_fh_2": YOUTUBE,
    "https://t.me/Prince_fahd7": TELEGRAM,
    "https://www.youtube.com/channel/UCHrqkpR_5ICCwX1alAtapZA": YOUTUBE,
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


def update_manifest(project: Path, report: list[str]) -> None:
    path = project / "AndroidManifest.xml"
    text = path.read_text(encoding="utf-8")
    if f'package="{OLD_PACKAGE}"' not in text:
        raise RuntimeError("Expected legacy application ID was not found in manifest")
    text = text.replace(f'package="{OLD_PACKAGE}"', f'package="{NEW_PACKAGE}"', 1)
    text, icon_count = re.subn(
        r'(<application\b[^>]*android:icon=")[^"]+(")',
        r'\1@mipmap/ic_launcher\2',
        text,
        count=1,
    )
    if icon_count != 1:
        raise RuntimeError("Could not replace the application launcher icon reference")
    report.append("Replaced legacy icon reference with the new Prince Anas launcher icon")
    old_authority = f'{OLD_PACKAGE}.com.applisto.appcloner.classes.DefaultProvider'
    text = text.replace(old_authority, f'{NEW_PACKAGE}.com.applisto.appcloner.classes.DefaultProvider')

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
        ("com.applisto.appcloner.versionCode", "1"),
        ("com.applisto.appcloner.versionName", "1.0.0"),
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
        "versionInfo:\n  versionCode: 1\n  versionName: 1.0.0\n",
        text,
        count=1,
    )
    if version_count != 1:
        raise RuntimeError("Could not safely update versionInfo in apktool.yml")
    if not re.search(r"(?m)^sdkInfo:$", text):
        raise RuntimeError("apktool.yml is missing sdkInfo")
    for key, value in (("minSdkVersion", "24"), ("targetSdkVersion", "36")):
        pattern = rf"(?m)^  {key}:.*$"
        text, count = re.subn(pattern, f"  {key}: {value}", text, count=1)
        if count == 0:
            text = re.sub(r"(?m)^sdkInfo:$", f"sdkInfo:\n  {key}: {value}", text, count=1)
    path.write_text(text, encoding="utf-8")
    report.append("Set min SDK to 24 and target SDK to 36 in Apktool metadata")
    report.append("Set new-app version metadata to 1 / 1.0.0")

def update_resources(project: Path, report: list[str]) -> None:
    res = project / "res"
    if not res.is_dir():
        raise RuntimeError("Decoded res directory is missing")
    value_dirs = sorted(p for p in res.glob("values*") if p.is_dir())

    for folder in value_dirs:
        strings = folder / "strings.xml"
        if not strings.exists():
            continue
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

        for key in ("sm6", "sm7", "sm8", "sm9"):
            def transform(value: str) -> str:
                value = value.replace("كيبورد البرنس فهودي V8", "كيبورد البرنس أنس")
                value = value.replace("#البرنس_فهودي", "#البرنس_أنس")
                for old, new in OLD_LINKS.items():
                    value = value.replace(old, new)
                return value
            count = replace_string_entry(strings, key, transform)
            if count:
                report.append(f"Updated approved brand/link details in {strings.relative_to(project)}:{key}")


def update_smali(project: Path, report: list[str]) -> None:
    roots = [project / "smali", project / "smali_classes2"]
    changed_files = 0
    for root in roots:
        if not root.is_dir():
            continue
        for path in root.rglob("*.smali"):
            text = path.read_text(encoding="utf-8")
            original = text
            for old, new in OLD_LINKS.items():
                text = text.replace(old, new)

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
        original = text
        for old, new in OLD_LINKS.items():
            text = text.replace(old, new)
        text = text.replace("كيبورد البرنس فهودي", "كيبورد البرنس أنس")
        text = text.replace("البرنس فهودي", "البرنس أنس")
        text = text.replace("Prince Fahd V8.0", "Prince Anas Keyboard")
        text = text.replace("Prince Fahd V8", "Prince Anas Keyboard")
        text = text.replace("Prince Fahd", "Prince Anas")
        if text != original:
            path.write_text(text, encoding="utf-8")
            changed += 1
    if changed:
        report.append(f"Updated legacy brand/link text in {changed} decoded unknown/text files")


def update_unknown_binary_xml(project: Path, report: list[str]) -> None:
    unknown = project / "unknown"
    if not unknown.is_dir():
        return

    def transform(value: str) -> str:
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
        value = value.replace("البرنس فهودي", "البرنس أنس")
        value = value.replace("فهودي", "أنس")
        value = value.replace("فـهـهـودي", "أنـس")
        return value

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
            # Two known malformed keyboard XML blobs have an oversized final
            # string entry. Only perform exact, byte-length-preserving edits
            # in those two files; never alter offsets or unrelated resources.
            if path.name in {"۟ۤۥۨ.xml", "۟ۤۦ۠.xml"}:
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
                if local_changes:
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

    scan_roots = [project / "res", project / "smali", project / "smali_classes2", project / "unknown"]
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

    for required in (
        "android.permission.BIND_INPUT_METHOD",
        "android.view.InputMethod",
        "android.view.im",
        "com.android.inputmethod.latin.DictionaryEditor",
    ):
        if required not in manifest:
            raise RuntimeError(f"Required IME manifest entry is missing: {required}")

    report.append("Validated new package ID and confirmed the IME service/permission/action/metadata remain present")
    report.append("Validated that the three supplied legacy social destinations are absent from decoded XML/Smali")
    report.append("Facebook and the legacy website were left unchanged because no replacement destinations were supplied; individual tutorial video URLs were preserved")
    report.append("Legal privacy/terms attribution and existing theme-storage directory paths were left unchanged")


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("project", type=Path, help="APKTool decoded project directory")
    args = parser.parse_args()
    project = args.project.resolve()
    if not (project / "AndroidManifest.xml").is_file():
        parser.error("project must be a decoded APKTool directory containing AndroidManifest.xml")

    report: list[str] = []
    update_manifest(project, report)
    update_apktool_yml(project, report)
    update_resources(project, report)
    update_smali(project, report)
    update_unknown_text(project, report)
    update_unknown_binary_xml(project, report)
    validate(project, report)

    output = project / "PRINCE_ANAS_PATCH_REPORT.txt"
    output.write_text("\n".join(report) + "\n", encoding="utf-8")
    print("\n".join(report))
    print(f"Patch report: {output}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
