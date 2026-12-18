#!/usr/bin/env python3
"""Rewrite obfuscated resource filenames as ASCII without changing resource IDs."""
from __future__ import annotations
import argparse, json, os, struct, tempfile, zipfile
from pathlib import Path

def read_len8(data, pos):
    first = data[pos]; pos += 1
    if first & 0x80:
        return ((first & 0x7f) << 8) | data[pos], pos + 1
    return first, pos

def write_len8(value):
    if value > 0x7fff: raise ValueError("String too long")
    return bytes((0x80 | (value >> 8), value & 255)) if value > 127 else bytes((value,))

def parse_pool(arsc):
    typ, hs, total = struct.unpack_from("<HHI", arsc, 0)
    if typ != 2 or hs != 12 or total != len(arsc): raise ValueError("Invalid resources.arsc header")
    typ, ph, size = struct.unpack_from("<HHI", arsc, 12)
    if typ != 1 or ph < 28 or 12 + size > len(arsc): raise ValueError("Invalid global string pool")
    count, styles, flags, strings_at, styles_at = struct.unpack_from("<IIIII", arsc, 20)
    if not flags & 0x100: raise ValueError("Global string pool is not UTF-8")
    if strings_at < ph + 4 * (count + styles): raise ValueError("Invalid string offsets")
    chunk = arsc[12:12+size]
    offsets = [struct.unpack_from("<I", chunk, ph + 4*i)[0] for i in range(count)]
    style_offsets = [struct.unpack_from("<I", chunk, ph + 4*(count+i))[0] for i in range(styles)]
    strings = []
    for i, off in enumerate(offsets):
        p = strings_at + off
        chars, p = read_len8(chunk, p); nbytes, p = read_len8(chunk, p)
        raw = chunk[p:p+nbytes]
        if len(raw) != nbytes or p+nbytes >= len(chunk) or chunk[p+nbytes] != 0:
            raise ValueError(f"Malformed string pool entry {i}")
        value = raw.decode("utf-8", "surrogatepass")
        if len(value.encode("utf-16le", "surrogatepass")) // 2 != chars:
            raise ValueError(f"String pool length mismatch at {i}")
        strings.append((value, raw))
    style_data = chunk[styles_at:] if styles else b""
    return dict(size=size, header=ph, count=count, styles=styles, flags=flags,
                strings_at=strings_at, style_offsets=style_offsets,
                strings=strings, style_data=style_data)

def rewrite_pool(arsc, pool, mapping):
    data = bytearray(); offsets = []; written = set()
    for value, old_raw in pool["strings"]:
        offsets.append(len(data))
        if value in mapping:
            value = mapping[value]; raw = value.encode("ascii"); written.add(value)
        else:
            raw = old_raw
        chars = len(value.encode("utf-16le", "surrogatepass")) // 2
        data += write_len8(chars) + write_len8(len(raw)) + raw + b"\0"
    if written != set(mapping.values()): raise ValueError("Not all filename strings were rewritten")
    offset_values = offsets + pool["style_offsets"]
    offset_blob = struct.pack(f"<{len(offset_values)}I", *offset_values) if offset_values else b""
    strings_at = pool["header"] + len(offset_blob)
    data += b"\0" * ((-(strings_at + len(data))) % 4)
    styles_at = strings_at + len(data) if pool["styles"] else 0
    size = styles_at + len(pool["style_data"]) if pool["styles"] else strings_at + len(data)
    header = struct.pack("<HHIIIIII", 1, pool["header"], size, pool["count"],
                         pool["styles"], pool["flags"], strings_at, styles_at)
    chunk = header + offset_blob + bytes(data) + pool["style_data"]
    if len(chunk) != size: raise ValueError("String pool rebuild size mismatch")
    result = bytearray(arsc[:12] + chunk + arsc[12+pool["size"]:])
    struct.pack_into("<I", result, 4, len(result))
    return bytes(result)

def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--apk", required=True, type=Path)
    ap.add_argument("--report", required=True, type=Path)
    ap.add_argument("--map", type=Path)
    args = ap.parse_args()
    report = json.loads(args.report.read_text(encoding="utf-8"))
    resources = report.get("resources", [])
    if not resources: raise SystemExit("No resource entries in report")
    old_names = sorted({x["path"].rsplit("/", 1)[-1] for x in resources})
    with zipfile.ZipFile(args.apk) as src:
        bad = src.testzip()
        if bad: raise SystemExit(f"Input ZIP CRC error: {bad}")
        pool = parse_pool(src.read("resources.arsc"))
        values = [v for v, _ in pool["strings"]]
        eligible = [n for n in old_names if values.count(n) == 1]
        missing = sorted(set(old_names) - set(eligible))
        for item in resources:
            if item["type"] == "layout" and item["path"].rsplit("/",1)[-1] not in eligible:
                raise SystemExit(f"Layout path not represented in resource table: {item['path']}")
        resource_paths = {}
        for item in resources:
            original_path = item["path"]
            original_name = original_path.rsplit("/", 1)[-1]
            previous = resource_paths.setdefault(original_name, original_path)
            if previous != original_path:
                raise SystemExit(f"Resource filename maps to multiple APK paths: {original_name}")

        mapping = {n: f"r{i:06d}{Path(n).suffix}" for i,n in enumerate(eligible,1)}
        # Android's AssetManager requires the full ZIP path in resources.arsc.
        # Keep the resource table value and the ZIP entry path identical.
        table_mapping = {
            old_name: resource_paths[old_name].rsplit("/", 1)[0] + "/" + new_name
            for old_name, new_name in mapping.items()
        }
        arsc = rewrite_pool(src.read("resources.arsc"), pool, table_mapping)
        expected = {x["path"] for x in resources}
        absent = sorted(expected - set(src.namelist()))
        if absent: raise SystemExit(f"Missing source resources: {absent[:10]}")
        fd, tmp = tempfile.mkstemp(suffix=".apk", dir=args.apk.parent); os.close(fd)
        try:
            with zipfile.ZipFile(tmp, "w", allowZip64=True) as out:
                for info in src.infolist():
                    name = info.filename
                    if name == "resources.arsc": payload = arsc
                    else: payload = src.read(info)
                    if name.startswith("res/"):
                        parent, sep, base = name.rpartition("/")
                        if base in mapping: name = parent + sep + mapping[base]
                    ni = zipfile.ZipInfo(name, date_time=info.date_time)
                    ni.compress_type = info.compress_type
                    ni.create_system = info.create_system
                    ni.external_attr = info.external_attr
                    ni.internal_attr = info.internal_attr
                    out.writestr(ni, payload)
            with zipfile.ZipFile(tmp) as check:
                bad = check.testzip()
                if bad: raise SystemExit(f"Rewritten ZIP CRC error: {bad}")
                names = set(check.namelist())
                new_expected = {
                    x["path"].rsplit("/",1)[0] + "/" + mapping[x["path"].rsplit("/",1)[-1]]
                    for x in resources if x["path"].rsplit("/",1)[-1] in mapping
                }
                if new_expected - names: raise SystemExit("Renamed resource paths missing from APK")
                if check.read("resources.arsc") != arsc: raise SystemExit("Resource table write mismatch")
                rewritten_pool = parse_pool(check.read("resources.arsc"))
                rewritten_values = {value for value, _ in rewritten_pool["strings"]}
                missing_table_paths = sorted(set(table_mapping.values()) - rewritten_values)
                if missing_table_paths:
                    raise SystemExit(f"Resource table is missing {len(missing_table_paths)} full APK paths: {missing_table_paths[:10]}")
            os.replace(tmp, args.apk)
        finally:
            if os.path.exists(tmp): os.unlink(tmp)
    for item in resources:
        folder, _, base = item["path"].rpartition("/")
        if base in mapping:
            item["original_path"] = item["path"]
            item["path"] = folder + "/" + mapping[base]
    report["layout_paths"] = [x["path"] for x in resources if x["type"] == "layout"]
    report["ascii_resource_filenames"] = len(mapping)
    report["resource_table_full_paths"] = len(table_mapping)
    report["unmapped_resource_filenames"] = missing
    args.report.write_text(json.dumps(report, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    map_path = args.map or args.report.with_name("resource-filename-map.json")
    map_path.write_text(json.dumps(mapping, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(f"RESOURCE_FILENAMES_RENAMED={len(mapping)}")
    print(f"RESOURCE_FILENAMES_LEFT_UNCHANGED={len(missing)}")
    print(f"UPDATED_LAYOUT_PATHS={len(report['layout_paths'])}")
    print(f"RESOURCE_TABLE_FULL_PATHS={len(table_mapping)}")

if __name__ == "__main__":
    main()
