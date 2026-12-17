#!/usr/bin/env python3
"""Append Gradle-compiled AndroidX DEX files to the Apktool-rebuilt legacy APK."""
from __future__ import annotations

import argparse
import re
import zipfile
from pathlib import Path

DEX_RE = re.compile(r"^classes(\d*)\.dex$")


def dex_sort(name: str) -> tuple[int, str]:
    match = DEX_RE.match(name)
    return (int(match.group(1) or "1"), name) if match else (0, name)


def list_dex(names: list[str]) -> list[str]:
    return sorted((name for name in names if DEX_RE.match(name)), key=dex_sort)


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--gradle-apk", required=True, type=Path,
                        help="Gradle APK used only as the source of compiled DEX files")
    parser.add_argument("--legacy-apk", required=True, type=Path,
                        help="Apktool-rebuilt APK that owns the final manifest/resources/assets/libs")
    parser.add_argument("--output", required=True, type=Path)
    args = parser.parse_args()

    for apk in (args.gradle_apk, args.legacy_apk):
        if not zipfile.is_zipfile(apk):
            raise SystemExit(f"Input APK is not a valid ZIP archive: {apk}")

    args.output.parent.mkdir(parents=True, exist_ok=True)
    if args.output.exists():
        args.output.unlink()

    with zipfile.ZipFile(args.legacy_apk, "r") as legacy_zip:
        legacy_names = legacy_zip.namelist()
        legacy_dex = list_dex(legacy_names)
        if not legacy_dex or legacy_dex[0] != "classes.dex":
            raise SystemExit("Apktool APK must contain the original classes.dex")
        if "resources.arsc" not in legacy_names:
            raise SystemExit("Apktool APK is missing resources.arsc; refusing to discard original resources")
        if "AndroidManifest.xml" not in legacy_names:
            raise SystemExit("Apktool APK is missing AndroidManifest.xml")

        existing = set(legacy_names)
        entries = [(info, legacy_zip.read(info.filename)) for info in legacy_zip.infolist()
                   if not info.is_dir()]

    with zipfile.ZipFile(args.gradle_apk, "r") as gradle_zip:
        gradle_dex = list_dex(gradle_zip.namelist())
        if not gradle_dex:
            raise SystemExit("Gradle APK did not produce any DEX files")

        next_index = max(dex_sort(name)[0] for name in legacy_dex) + 1
        added: list[tuple[str, bytes]] = []
        for source_name in gradle_dex:
            target_name = f"classes{next_index}.dex"
            while target_name in existing:
                next_index += 1
                target_name = f"classes{next_index}.dex"
            added.append((target_name, gradle_zip.read(source_name)))
            existing.add(target_name)
            next_index += 1

    with zipfile.ZipFile(args.output, "w") as out:
        for info, data in entries:
            out.writestr(info, data)
        out.writestr(
            "META-INF/gradle-dex-bridge.txt",
            ("Gradle DEX files appended: " + ", ".join(name for name, _ in added) + "\\n").encode(),
            compress_type=zipfile.ZIP_DEFLATED,
        )
        for name, data in added:
            out.writestr(name, data, compress_type=zipfile.ZIP_DEFLATED)

    with zipfile.ZipFile(args.output, "r") as final_zip:
        final_names = final_zip.namelist()
        final_dex = list_dex(final_names)
        duplicates = sorted({name for name in final_names if final_names.count(name) > 1})
        if duplicates:
            raise SystemExit(f"Duplicate ZIP entries found: {duplicates[:10]}")
        if len(final_dex) != len(legacy_dex) + len(added):
            raise SystemExit("Final APK DEX count does not match the injection report")
        with zipfile.ZipFile(args.legacy_apk, "r") as source_zip:
            original_resources = source_zip.read("resources.arsc")
        if final_zip.read("resources.arsc") != original_resources:
            raise SystemExit("Original resource table changed during DEX injection")

    print(f"Original legacy DEX files preserved={len(legacy_dex)}")
    print(f"Gradle DEX files appended={len(added)}")
    print("Final DEX order: " + ", ".join(final_dex))
    print("Original manifest, resource table, assets, native libraries and unknown payload retained.")
    print(f"Output APK size: {args.output.stat().st_size} bytes")


if __name__ == "__main__":
    main()
