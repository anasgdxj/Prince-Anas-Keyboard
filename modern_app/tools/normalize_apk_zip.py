#!/usr/bin/env python3
"""Rebuild a legacy APK ZIP with standards-compliant UTF-8 names and clean extras.

The legacy extraction bundle contains ZIP entries whose filename bytes are
CP437-compatible while the UTF-8 language flag is unset. Java's ZipFile rejects
that central directory. Python's zipfile can read it using the ZIP fallback
encoding; this script writes the same decoded path strings as UTF-8 and drops
obsolete Unix extra fields so Java/APKTool can safely parse the archive.
"""
from __future__ import annotations

import argparse
import os
import sys
import zipfile
from pathlib import Path


# The legacy extraction bundle stores the obfuscated resource file names (Arabic combining marks
# U+06DF..U+06E8 in the original APK's resources.arsc) as two-byte pairs 0xA6 <code>. Reading them as
# CP437 produced mojibake, so resources.arsc referenced files that did not exist in the rebuilt APK
# (Resources$NotFoundException at launch). The mapping below was derived by matching every
# resources.arsc file reference to the bundle entries (all 2049 names match; the six ambiguous
# symbols were resolved by comparing image sizes across densities of the same resource).
OBFUSCATION_MAP = {
    0x83: "\u06df", 0xe1: "\u06e0", 0xed: "\u06e1", 0xf3: "\u06e2", 0xfa: "\u06e3",
    0xf1: "\u06e4", 0xd1: "\u06e5", 0xaa: "\u06e6", 0xba: "\u06e7", 0xbf: "\u06e8",
}


def restore_name(name: str) -> str:
    try:
        raw = name.encode("cp437")
    except UnicodeEncodeError:
        return name
    out = []
    i = 0
    while i < len(raw):
        if raw[i] == 0xA6 and i + 1 < len(raw) and raw[i + 1] in OBFUSCATION_MAP:
            out.append(OBFUSCATION_MAP[raw[i + 1]])
            i += 2
        else:
            out.append(raw[i : i + 1].decode("cp437"))
            i += 1
    return "".join(out)


def normalize(source: Path, destination: Path) -> tuple[int, int]:
    if not source.is_file():
        raise FileNotFoundError(source)

    destination.parent.mkdir(parents=True, exist_ok=True)
    count = 0
    total_uncompressed = 0

    with zipfile.ZipFile(source, "r") as zin:
        bad_entry = zin.testzip()
        if bad_entry is not None:
            raise RuntimeError(f"Source ZIP failed CRC validation at: {bad_entry}")

        seen: set[str] = set()
        with zipfile.ZipFile(destination, "w", allowZip64=True) as zout:
            zout.comment = b""
            for original in zin.infolist():
                name = restore_name(original.filename)
                if name in seen:
                    raise RuntimeError(f"Duplicate ZIP path after decoding: {name!r}")
                seen.add(name)

                info = zipfile.ZipInfo(name, date_time=original.date_time)
                info.compress_type = original.compress_type
                info.create_system = original.create_system
                info.create_version = original.create_version
                info.extract_version = original.extract_version
                info.external_attr = original.external_attr
                info.internal_attr = original.internal_attr
                info.extra = b""
                info.comment = b""
                info.flag_bits = 0  # zipfile sets UTF-8 bit 11 for non-ASCII names
                info.file_size = original.file_size

                data = zin.read(original)
                zout.writestr(info, data)
                count += 1
                total_uncompressed += len(data)

    with zipfile.ZipFile(destination, "r") as check:
        if len(check.infolist()) != count:
            raise RuntimeError("Normalized ZIP entry count changed unexpectedly")
        bad_entry = check.testzip()
        if bad_entry is not None:
            raise RuntimeError(f"Normalized ZIP failed CRC validation at: {bad_entry}")

    return count, total_uncompressed


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("source", type=Path)
    parser.add_argument("destination", type=Path)
    args = parser.parse_args()

    if args.source.resolve() == args.destination.resolve():
        parser.error("source and destination must be different files")

    count, uncompressed = normalize(args.source, args.destination)
    print(
        f"Normalized {count} ZIP entries; uncompressed bytes={uncompressed}; "
        f"output bytes={args.destination.stat().st_size}"
    )
    return 0


if __name__ == "__main__":
    try:
        raise SystemExit(main())
    except Exception as exc:
        print(f"ZIP normalization failed: {exc}", file=sys.stderr)
        raise SystemExit(1)
