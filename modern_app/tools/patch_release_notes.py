#!/usr/bin/env python3
"""Replace stale hard-coded 8.0 welcome copy with the APK's actual release version."""
from __future__ import annotations

import argparse
import re
from pathlib import Path

TITLE_MARKER = r"\u0645\u0627\u0644\u062c\u062f\u064a\u062f"
BODY_MARKER = r"\u0645\u0631\u062d\u0628\u0627"

TITLE_TEMPLATE = "ما الجديد في الإصدار {version}"
BODY_TEMPLATE = (
    "مرحباً بك في Prince Anas Keyboard.\n\n"
    "هذا الإصدار يقدّم تجربة أوضح بهوية ANAS GDXJ:\n"
    "• واجهة رئيسية وإعدادات وثيمات بتصميم موحّد.\n"
    "• مركز تحديثات رسمي مرتبط بقناة تيليجرام.\n"
    "• تحسينات على لوحة المفاتيح والثبات.\n\n"
    "تابع قناة Prince Anas Keyboard الرسمية لمعرفة الإصدارات الجديدة."
)


def smali_escape(value: str) -> str:
    output: list[str] = []
    for char in value:
        codepoint = ord(char)
        if char == "\\":
            output.append("\\\\")
        elif char == '"':
            output.append('\\"')
        elif char == "\n":
            output.append("\\n")
        elif codepoint > 0x7E:
            output.append(f"\\u{codepoint:04x}")
        else:
            output.append(char)
    return "".join(output)


def replace_const_string(lines: list[str], marker: str, value: str, label: str) -> None:
    matches = [
        index for index, line in enumerate(lines)
        if line.lstrip().startswith("const-string ")
        and marker in line
    ]
    if len(matches) != 1:
        raise SystemExit(f"Expected exactly one {label} constant in HomeActivity.smali; found {len(matches)}")

    index = matches[0]
    match = re.match(r'^(\s*const-string\s+v\d+,\s*)"(?:[^"\\]|\\.)*"(\s*)$', lines[index])
    if not match:
        raise SystemExit(f"Could not safely parse the {label} Smali constant")

    lines[index] = match.group(1) + '"' + smali_escape(value) + '"' + match.group(2)


def patch_legacy_layouts(project: Path, version: str) -> None:
    replacements = {
        "res/layout-v1/HA_UP_SETTINGS.xml": (
            ('android:text="FH KEYBOARD"', 'android:text="PRINCE ANAS KEYBOARD"'),
            ('android:text="Versoin 7"', f'android:text="Version: {version}"'),
        ),
        "res/layout-v1/BenFadelWa_about.xml": (
            (r'android:text="Build Version\\nVersion: 7.0"',
             f'android:text="Version: {version}"'),
        ),
        "res/layout-v6/SimElhattapAnimation.xml": (
            ('android:text="VEREION V8.0"', f'android:text="VERSION {version}"'),
        ),
    }

    for relative_path, entries in replacements.items():
        path = project / relative_path
        if not path.is_file():
            raise SystemExit(f"Required legacy layout is missing: {relative_path}")
        content = path.read_text(encoding="utf-8")
        for old, new in entries:
            count = content.count(old)
            if count != 1:
                raise SystemExit(
                    f"Expected one stale label {old!r} in {relative_path}; found {count}"
                )
            content = content.replace(old, new, 1)
        path.write_text(content, encoding="utf-8")

    checks = {
        "res/layout-v1/HA_UP_SETTINGS.xml": ("FH KEYBOARD", "Versoin 7"),
        "res/layout-v1/BenFadelWa_about.xml": ("Build Version", "Version: 7.0"),
        "res/layout-v6/SimElhattapAnimation.xml": ("VEREION V8.0",),
    }
    for relative_path, forbidden in checks.items():
        content = (project / relative_path).read_text(encoding="utf-8")
        remaining = [value for value in forbidden if value in content]
        if remaining:
            raise SystemExit(
                f"Stale identity/version labels remain in {relative_path}: {remaining}"
            )

    print("LEGACY_RESOURCE_LABELS=REMOVED")


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--project", required=True, type=Path)
    args = parser.parse_args()

    apktool_metadata = args.project / "apktool.yml"
    smali_file = args.project / "smali/com/Prince/Fahd/HomeActivity.smali"
    if not apktool_metadata.is_file() or not smali_file.is_file():
        raise SystemExit("Release notes patch requires apktool.yml and HomeActivity.smali")

    metadata_text = apktool_metadata.read_text(encoding="utf-8")
    version_info = re.search(r"(?ms)^versionInfo:\s*\n((?:^[ \t].*(?:\n|$))*)", metadata_text)
    if not version_info:
        raise SystemExit("APKTool versionInfo block is missing")
    version_match = re.search(
        r"""(?m)^[ \t]+versionName:\s*['"]?([^'"\s#]+)""",
        version_info.group(1),
    )
    version = version_match.group(1).strip() if version_match else ""
    if not re.fullmatch(r"[A-Za-z0-9][A-Za-z0-9._+-]{0,31}", version):
        raise SystemExit(f"APKTool versionInfo.versionName is missing or invalid: {version!r}")

    lines = smali_file.read_text(encoding="utf-8").splitlines()
    replace_const_string(lines, TITLE_MARKER, TITLE_TEMPLATE.format(version=version), "release title")
    replace_const_string(lines, BODY_MARKER, BODY_TEMPLATE, "release notes body")

    output = "\n".join(lines) + "\n"
    if "8.0" in output:
        raise SystemExit("A stale 8.0 version string remains in HomeActivity.smali")
    if "Prince Anas Keyboard" not in output or "قناة تيليجرام" not in BODY_TEMPLATE:
        raise SystemExit("The new Prince Anas release notes did not pass content validation")

    smali_file.write_text(output, encoding="utf-8")
    patch_legacy_layouts(args.project, version)
    print(f"RELEASE_NOTES_VERSION={version}")
    print("RELEASE_NOTES_TEXT=PRINCE_ANAS_REFRESHED")
    print("LEGACY_VERSION_8_0=REMOVED")


if __name__ == "__main__":
    main()
