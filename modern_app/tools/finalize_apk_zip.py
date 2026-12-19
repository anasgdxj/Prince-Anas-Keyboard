#!/usr/bin/env python3
"""Repack an APK so that entries which Android must map directly are STORED.

Why: the original app was reconstructed from a ZIP in which every entry is deflated.
Android requires (targetSdk >= 30) resources.arsc to be stored, native libraries must be
stored to be mapped directly from the APK (and 16 KB aligned by zipalign -P 16), and the
LatinIME binary dictionaries are opened by file offset (BinaryDictionary.openNative reads
raw bytes at an offset), which only works when they are stored, not deflated.
"""
from __future__ import annotations
import argparse, sys, zipfile
from pathlib import Path

DICT_MAGIC = b"\x78\xb1"  # LatinIME binary dictionary format v1


def must_store(name: str, head: bytes) -> str | None:
    if name == "resources.arsc":
        return "resources.arsc"
    if name.startswith("lib/") and name.endswith(".so"):
        return "native library"
    if name.startswith("assets/") and name.endswith((".ogg", ".mp3", ".wav")):
        return "asset sound (opened via AssetFileDescriptor)"
    if head[:2] == DICT_MAGIC and head[2:4] == b"\x01\x00":
        return "LatinIME dictionary"
    return None


def finalize(src: Path, dst: Path) -> dict[str, int]:
    stats: dict[str, int] = {}
    with zipfile.ZipFile(src) as zin, zipfile.ZipFile(dst, "w", allowZip64=True) as zout:
        for info in zin.infolist():
            data = zin.read(info.filename)
            reason = must_store(info.filename, data[:4])
            new = zipfile.ZipInfo(info.filename, date_time=info.date_time)
            new.external_attr = info.external_attr
            new.create_system = info.create_system
            new.flag_bits = info.flag_bits & 0x800
            if reason:
                new.compress_type = zipfile.ZIP_STORED
                stats[reason] = stats.get(reason, 0) + 1
            else:
                new.compress_type = info.compress_type
            zout.writestr(new, data)
    return stats


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("source", type=Path)
    ap.add_argument("destination", type=Path)
    args = ap.parse_args()
    stats = finalize(args.source, args.destination)
    print("Stored entries:", ", ".join(f"{k}={v}" for k, v in sorted(stats.items())) or "none")
    if stats.get("resources.arsc", 0) != 1:
        print("::error::resources.arsc missing from APK", file=sys.stderr)
        return 1
    if stats.get("LatinIME dictionary", 0) < 1:
        print("::error::No LatinIME dictionary found in APK", file=sys.stderr)
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
