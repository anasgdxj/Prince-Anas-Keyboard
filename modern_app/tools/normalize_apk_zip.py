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
                name = original.filename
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

                data = zin.read(original.filename)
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
