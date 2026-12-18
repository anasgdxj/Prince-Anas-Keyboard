#!/usr/bin/env python3
"""Restore flattened APK resource files to paths recorded in resources.arsc."""
from __future__ import annotations

import argparse
import collections
import json
import re
import struct
import zipfile
from pathlib import Path, PurePosixPath

SOURCE_PREFIX = "keyboard_prince_fahoodi_analysis/apk_extracted/"
CHAR_TO_BYTE = {
    "۟": 0x83, "۠": 0xE1, "ۡ": 0xED, "ۢ": 0xF3, "ۣ": 0xFA,
    "ۤ": 0xF1, "ۥ": 0xD1, "ۦ": 0xAA, "ۧ": 0xBA, "ۨ": 0xBF,
}
FILE_TYPES = {
    "anim", "animator", "color", "drawable", "font", "interpolator",
    "layout", "menu", "mipmap", "navigation", "raw", "transition", "xml",
}
RESOURCE_RE = re.compile(r"^\s*resource\s+(0x[0-9a-fA-F]+)\s+([^\s]+)")
VALUE_RE = re.compile(r'^\s*\(([^)]*)\)\s+"([^"]+)"\s*$')


def raw_local_name(zip_path: Path, info: zipfile.ZipInfo) -> bytes:
    with zip_path.open("rb") as stream:
        stream.seek(info.header_offset)
        header = stream.read(30)
        if len(header) != 30 or header[:4] != b"PK\x03\x04":
            raise ValueError(f"Invalid local ZIP header: {info.filename!r}")
        name_len, extra_len = struct.unpack_from("<HH", header, 26)
        name = stream.read(name_len)
        if len(name) != name_len or len(stream.read(extra_len)) != extra_len:
            raise ValueError(f"Truncated ZIP filename or extra field: {info.filename!r}")
        return name


def parse_resources(dump: Path) -> list[dict]:
    entries = []
    current = None
    for line_no, line in enumerate(dump.read_text(encoding="utf-8", errors="replace").splitlines(), 1):
        match = RESOURCE_RE.match(line)
        if match:
            full_name = match.group(2)
            if "/" in full_name:
                rtype, rname = full_name.split("/", 1)
                current = (int(match.group(1), 16), rtype, rname, line_no)
            else:
                current = None
            continue
        value = VALUE_RE.match(line)
        if value and current and current[1] in FILE_TYPES:
            qualifier, value_path = value.groups()
            filename = PurePosixPath(value_path).name
            if filename and filename not in (".", ".."):
                entries.append({
                    "id": current[0], "type": current[1], "name": current[2],
                    "qualifier": qualifier.strip(), "filename": filename,
                    "source_line": current[3],
                })
    return entries


def encode_name(filename: str) -> bytes:
    stem, dot, suffix = filename.rpartition(".")
    if not dot:
        stem, suffix = filename, ""
    if not stem or (dot and not suffix.isascii()):
        raise ValueError(f"Unsupported resource filename: {filename!r}")
    try:
        encoded = b"".join(bytes((0xA6, CHAR_TO_BYTE[ch])) for ch in stem)
    except KeyError as exc:
        raise ValueError(f"Unmapped character {exc.args[0]!r} in {filename!r}") from exc
    return encoded + (b"." + suffix.encode("ascii") if dot else b"")


def zip_info(path: str, stored: bool = False) -> zipfile.ZipInfo:
    info = zipfile.ZipInfo(path)
    info.compress_type = zipfile.ZIP_STORED if stored else zipfile.ZIP_DEFLATED
    info.create_system = 3
    info.external_attr = (0o100644 & 0xFFFF) << 16
    return info


def restore(source_path: Path, dump_path: Path, output_path: Path, report_path: Path) -> dict:
    entries = parse_resources(dump_path)
    if not entries:
        raise ValueError("AAPT2 resource dump contains no file-backed resources")

    by_basename = collections.defaultdict(list)
    records = []
    prefix = SOURCE_PREFIX.encode("ascii")
    with zipfile.ZipFile(source_path) as source:
        bad = source.testzip()
        if bad is not None:
            raise ValueError(f"Source ZIP CRC failure: {bad!r}")
        for info in source.infolist():
            if info.is_dir() or not info.filename.startswith(SOURCE_PREFIX):
                continue
            raw_path = raw_local_name(source_path, info)
            if not raw_path.startswith(prefix):
                raise ValueError(f"Unexpected raw source path: {raw_path!r}")
            record = {
                "info": info, "raw_path": raw_path,
                "basename": raw_path.rsplit(b"/", 1)[-1],
            }
            records.append(record)
            by_basename[record["basename"]].append(record)

        mapped = []
        used_offsets = set()
        output_paths = {}
        type_counts = collections.Counter()
        for entry in entries:
            raw_basename = encode_name(entry["filename"])
            matches = by_basename.get(raw_basename, [])
            if len(matches) != 1:
                raise ValueError(
                    f"{entry['type']}/{entry['name']} maps to {len(matches)} source files "
                    f"(encoded basename {raw_basename.hex()})"
                )
            record = matches[0]
            qualifier = entry["qualifier"]
            if qualifier and not re.fullmatch(r"[A-Za-z0-9-]+", qualifier):
                raise ValueError(f"Invalid Android resource qualifier: {qualifier!r}")
            folder = entry["type"] + (f"-{qualifier}" if qualifier else "")
            out_path = f"res/{folder}/{entry['filename']}"
            if out_path in output_paths:
                if output_paths[out_path] != record["info"].header_offset:
                    raise ValueError(f"Two different source files map to {out_path}")
            else:
                output_paths[out_path] = record["info"].header_offset
                entry["path"] = out_path
                entry["size_bytes"] = record["info"].file_size
                mapped.append((entry, record))
                used_offsets.add(record["info"].header_offset)
            type_counts[entry["type"]] += 1

        by_root = collections.defaultdict(list)
        for record in records:
            by_root[record["basename"]].append(record)
        required = {}
        for name in (b"resources.arsc", b"AndroidManifest.xml"):
            if len(by_root[name]) != 1:
                raise ValueError(f"Expected exactly one {name.decode()} in source bundle")
            required[name] = by_root[name][0]

        output_path.parent.mkdir(parents=True, exist_ok=True)
        with zipfile.ZipFile(output_path, "w", allowZip64=True) as output:
            # The 14-byte resources.arsc name puts its local data at byte 44.
            for name in (b"resources.arsc", b"AndroidManifest.xml"):
                output.writestr(
                    zip_info(name.decode("ascii"), stored=(name == b"resources.arsc")),
                    source.read(required[name]["info"]),
                )

            retained_paths = {"resources.arsc", "AndroidManifest.xml"}
            for record in records:
                if record["info"].header_offset in used_offsets:
                    continue
                if record["basename"] in (b"resources.arsc", b"AndroidManifest.xml"):
                    continue
                relative_raw = record["raw_path"][len(prefix):]
                relative = relative_raw.decode("cp437").replace("\\", "/")
                parts = PurePosixPath(relative).parts
                if not relative or relative.startswith("/") or ".." in parts:
                    raise ValueError(f"Unsafe unreferenced APK path: {relative!r}")
                if relative in retained_paths:
                    raise ValueError(f"Duplicate unreferenced APK path: {relative!r}")
                retained_paths.add(relative)
                output.writestr(
                    zip_info(relative, stored=relative.endswith(".so")),
                    source.read(record["info"]),
                )

            for entry, record in mapped:
                output.writestr(zip_info(entry["path"]), source.read(record["info"]))

    with zipfile.ZipFile(output_path) as check:
        bad = check.testzip()
        if bad is not None:
            raise ValueError(f"Restored APK CRC failure: {bad!r}")
        names = [item.filename for item in check.infolist()]
        if len(names) != len(set(names)):
            raise ValueError("Duplicate APK ZIP paths after resource restoration")
        arsc = check.getinfo("resources.arsc")
        with output_path.open("rb") as stream:
            stream.seek(arsc.header_offset)
            header = stream.read(30)
        name_len, extra_len = struct.unpack_from("<HH", header, 26)
        data_offset = arsc.header_offset + 30 + name_len + extra_len
        if arsc.compress_type != zipfile.ZIP_STORED or data_offset % 4:
            raise ValueError(f"resources.arsc alignment failure: method={arsc.compress_type}, offset={data_offset}")
        layout_paths = sorted({entry["path"] for entry, _ in mapped if entry["type"] == "layout"})
        if len(layout_paths) != 205:
            raise ValueError(f"Expected 205 unique layout files, found {len(layout_paths)}")

    report = {
        "file_backed_resource_entries": len(entries),
        "unique_resource_files_restored": len(mapped),
        "resource_files_by_type": dict(sorted(type_counts.items())),
        "unique_resource_output_paths": len(output_paths),
        "non_resource_root_entries_retained": len(records) - len(used_offsets),
        "resources_arsc_data_offset": data_offset,
        "resources_arsc_stored": True,
        "output_apk_bytes": output_path.stat().st_size,
        "layout_paths": layout_paths,
        "resources": [
            {"id": f"0x{entry['id']:08x}", "type": entry["type"],
             "name": entry["name"], "qualifier": entry["qualifier"],
             "path": entry["path"], "size_bytes": entry["size_bytes"]}
            for entry, _ in mapped
        ],
    }
    report_path.parent.mkdir(parents=True, exist_ok=True)
    report_path.write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    return report


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("source_zip", type=Path)
    parser.add_argument("aapt2_dump", type=Path)
    parser.add_argument("output_apk", type=Path)
    parser.add_argument("report_json", type=Path)
    args = parser.parse_args()
    report = restore(args.source_zip, args.aapt2_dump, args.output_apk, args.report_json)
    print(f"RESOURCE_FILES_RESTORED={report['unique_resource_files_restored']}")
    print(f"RESOURCE_FILES_BY_TYPE={json.dumps(report['resource_files_by_type'], sort_keys=True)}")
    print(f"LAYOUT_FILES_RESTORED={len(report['layout_paths'])}")
    print(f"RESOURCES_ARSC_DATA_OFFSET={report['resources_arsc_data_offset']}")
    print(f"RESTORED_APK_BYTES={report['output_apk_bytes']}")


if __name__ == "__main__":
    try:
        main()
    except Exception as exc:
        print(f"Resource restoration failed: {exc}", file=__import__("sys").stderr)
        raise SystemExit(1)
