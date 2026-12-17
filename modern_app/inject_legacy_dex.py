#!/usr/bin/env python3
"""Inject bytecode rebuilt from the original Smali into the Gradle APK."""
from __future__ import annotations
import argparse
import re
import shutil
import zipfile
from pathlib import Path

DEX_RE = re.compile(r"^classes(\\d*)\\.dex$")

def dex_sort(name: str) -> tuple[int, str]:
    match = DEX_RE.match(name)
    if not match:
        return (0, name)
    return (int(match.group(1) or "1"), name)

def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--gradle-apk", required=True, type=Path)
    parser.add_argument("--legacy-apk", required=True, type=Path)
    parser.add_argument("--apktool-project", required=True, type=Path)
    parser.add_argument("--output", required=True, type=Path)
    args = parser.parse_args()

    if not zipfile.is_zipfile(args.gradle_apk) or not zipfile.is_zipfile(args.legacy_apk):
        raise SystemExit("Input APK is not a valid ZIP archive")

    args.output.parent.mkdir(parents=True, exist_ok=True)
    if args.output.exists():
        args.output.unlink()

    with zipfile.ZipFile(args.gradle_apk, "r") as gradle_zip:
        gradle_names = set(gradle_zip.namelist())
        gradle_dex = sorted(
            [name for name in gradle_names if DEX_RE.match(name)],
            key=dex_sort,
        )
        if not gradle_dex or gradle_dex[0] != "classes.dex":
            raise SystemExit("Gradle APK must provide the base classes.dex")
        next_index = max(dex_sort(name)[0] for name in gradle_dex) + 1
        entries: list[tuple[str, bytes, int]] = []
        for info in gradle_zip.infolist():
            if info.is_dir():
                continue
            entries.append((info.filename, gradle_zip.read(info.filename), info.compress_type))

    legacy_dex_added = 0
    legacy_dex_names: list[str] = []
    with zipfile.ZipFile(args.legacy_apk, "r") as legacy_zip:
        legacy_dex_names = sorted(
            [name for name in legacy_zip.namelist() if DEX_RE.match(name)],
            key=dex_sort,
        )
        if not legacy_dex_names:
            raise SystemExit("Apktool did not produce any DEX files")
        for name in legacy_dex_names:
            target_name = "classes.dex" if next_index == 1 else f"classes{next_index}.dex"
            while target_name in gradle_names:
                next_index += 1
                target_name = f"classes{next_index}.dex"
            entries.append((target_name, legacy_zip.read(name), zipfile.ZIP_DEFLATED))
            gradle_names.add(target_name)
            next_index += 1
            legacy_dex_added += 1

    # Preserve original APK unknown payload files (keyboard layouts, images,
    # extension resources) at their original relative paths where possible.
    unknown_root = args.apktool_project / "unknown"
    unknown_added = unknown_skipped = 0
    if unknown_root.exists():
        for file in sorted(unknown_root.rglob("*")):
            if not file.is_file():
                continue
            relative = file.relative_to(unknown_root).as_posix()
            if relative.startswith("../") or relative.startswith("/"):
                raise SystemExit(f"Unsafe unknown resource path: {relative}")
            if relative in gradle_names:
                unknown_skipped += 1
                continue
            entries.append((relative, file.read_bytes(), zipfile.ZIP_DEFLATED))
            gradle_names.add(relative)
            unknown_added += 1

    with zipfile.ZipFile(args.output, "w") as out:
        out.writestr("META-INF/legacy-bytecode-bridge.txt",
                     ("Legacy DEX files appended: " + ", ".join(legacy_dex_names) + "\\n").encode(),
                     compress_type=zipfile.ZIP_DEFLATED)
        for name, data, compression in entries:
            out.writestr(name, data, compress_type=compression)

    with zipfile.ZipFile(args.output, "r") as final_zip:
        final_dex = sorted([name for name in final_zip.namelist() if DEX_RE.match(name)], key=dex_sort)
        bad_duplicates = [name for name in final_zip.namelist() if final_zip.namelist().count(name) > 1]
        if bad_duplicates:
            raise SystemExit(f"Duplicate ZIP entries found: {sorted(set(bad_duplicates))[:10]}")
        if len(final_dex) != len(gradle_dex) + legacy_dex_added:
            raise SystemExit("Final APK DEX count does not match injection report")

    print(
        f"Gradle DEX files={len(gradle_dex)}; legacy DEX files appended={legacy_dex_added}; "
        f"unknown payload files added={unknown_added}; skipped collisions={unknown_skipped}"
    )
    print("Final DEX order: " + ", ".join(final_dex))
    print(f"Output APK size: {args.output.stat().st_size} bytes")

if __name__ == "__main__":
    main()
