#!/usr/bin/env python3
"""Append only the validated Gradle application marker DEX to the Apktool-rebuilt legacy APK."""
from __future__ import annotations

import argparse
import re
import struct
import zipfile
from pathlib import Path

DEX_RE = re.compile(r"^classes(\d*)\.dex$")


def dex_sort(name: str) -> tuple[int, str]:
    match = DEX_RE.match(name)
    return (int(match.group(1) or "1"), name) if match else (0, name)


def list_dex(names: list[str]) -> list[str]:
    return sorted((name for name in names if DEX_RE.match(name)), key=dex_sort)


def read_uleb128(data: bytes, offset: int) -> tuple[int, int]:
    value = shift = 0
    while True:
        if offset >= len(data) or shift > 28:
            raise SystemExit("Malformed DEX ULEB128 value")
        byte = data[offset]
        offset += 1
        value |= (byte & 0x7f) << shift
        if byte < 0x80:
            return value, offset
        shift += 7


def dex_defined_classes(data: bytes) -> set[str]:
    """Read class descriptors from a DEX header without external tools."""
    if len(data) < 112 or not data.startswith(b"dex\n"):
        raise SystemExit("Input contains an invalid DEX file")
    string_count, string_offset = struct.unpack_from("<II", data, 56)
    type_count, type_offset = struct.unpack_from("<II", data, 64)
    class_count, class_offset = struct.unpack_from("<II", data, 96)
    if string_offset + string_count * 4 > len(data):
        raise SystemExit("DEX string table is outside file bounds")
    if type_offset + type_count * 4 > len(data):
        raise SystemExit("DEX type table is outside file bounds")
    if class_offset + class_count * 32 > len(data):
        raise SystemExit("DEX class table is outside file bounds")
    strings: list[str] = []
    for index in range(string_count):
        pos = struct.unpack_from("<I", data, string_offset + index * 4)[0]
        _, pos = read_uleb128(data, pos)
        end = data.find(b"\0", pos)
        if end < 0:
            raise SystemExit("DEX string is not null terminated")
        strings.append(data[pos:end].decode("utf-8", errors="replace"))
    types: list[str] = []
    for index in range(type_count):
        string_index = struct.unpack_from("<I", data, type_offset + index * 4)[0]
        if string_index >= len(strings):
            raise SystemExit("DEX type references invalid string index")
        types.append(strings[string_index])
    defined: set[str] = set()
    for index in range(class_count):
        type_index = struct.unpack_from("<I", data, class_offset + index * 32)[0]
        if type_index >= len(types):
            raise SystemExit("DEX class references invalid type index")
        descriptor = types[type_index]
        if descriptor in defined:
            raise SystemExit(f"Duplicate class descriptor inside DEX: {descriptor}")
        defined.add(descriptor)
    return defined


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--gradle-apk", required=True, type=Path,
                        help="Gradle APK used only as the source of compiled DEX files")
    parser.add_argument("--legacy-apk", required=True, type=Path,
                        help="Apktool-rebuilt APK that owns the final manifest/resources/assets/libs")
    parser.add_argument("--output", required=True, type=Path)
    parser.add_argument("--required-class", action="append", default=[],
                        help="Require this exact DEX class descriptor in the final APK; repeat as needed")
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
        legacy_classes: set[str] = set()
        for name in legacy_dex:
            legacy_classes.update(dex_defined_classes(legacy_zip.read(name)))
        entries = [(info, legacy_zip.read(info.filename)) for info in legacy_zip.infolist()
                   if not info.is_dir()]

    with zipfile.ZipFile(args.gradle_apk, "r") as gradle_zip:
        gradle_dex = list_dex(gradle_zip.namelist())
        if not gradle_dex:
            raise SystemExit("Gradle APK did not produce any DEX files")

        next_index = max(dex_sort(name)[0] for name in legacy_dex) + 1
        added: list[tuple[str, bytes]] = []
        bridge_classes: set[str] = set()
        skipped_gradle_dex: list[str] = []
        marker = "Lcom/anasgdxj/princekeyboard/BuildMarker;"
        required_classes = set(args.required_class)
        for source_name in gradle_dex:
            source_data = gradle_zip.read(source_name)
            defined = dex_defined_classes(source_data)
            # AGP may emit Kotlin runtime, Android API stubs and R8 support DEX
            # files. Inject every DEX made exclusively of app-owned classes,
            # not only the one that happens to contain BuildMarker. This matters
            # when D8 splits a project class into a separate DEX.
            if not defined or not all(
                name.startswith("Lcom/anasgdxj/princekeyboard/") for name in defined
            ):
                skipped_gradle_dex.append(source_name)
                continue
            duplicates = sorted(defined & (legacy_classes | bridge_classes))
            if duplicates:
                raise SystemExit(
                    "Gradle app DEX duplicates existing classes: "
                    f"{duplicates[:20]}"
                )
            bridge_classes.update(defined)
            target_name = f"classes{next_index}.dex"
            while target_name in existing:
                next_index += 1
                target_name = f"classes{next_index}.dex"
            added.append((target_name, source_data))
            existing.add(target_name)
            next_index += 1

    with zipfile.ZipFile(args.output, "w") as out:
        for info, data in entries:
            # Android 11+ requires resources.arsc to be uncompressed and
            # aligned on a 4-byte boundary. zipalign applies the alignment
            # after this archive is assembled and before signing.
            if info.filename == "resources.arsc":
                info.compress_type = zipfile.ZIP_STORED
            # Android's resource XML parser opens compiled XML as a seekable
            # asset. Keep every res/**/*.xml entry uncompressed so
            # AssetManager.openXmlBlockAsset can open it on-device.
            elif info.filename.startswith("res/") and info.filename.endswith(".xml"):
                info.compress_type = zipfile.ZIP_STORED
            # Native libraries must remain uncompressed so zipalign can place
            # their data at 16-KB boundaries in the final signed APK.
            elif info.filename.endswith(".so"):
                info.compress_type = zipfile.ZIP_STORED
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
        resource_info = final_zip.getinfo("resources.arsc")
        if resource_info.compress_type != zipfile.ZIP_STORED:
            raise SystemExit("resources.arsc must be stored uncompressed for Android 11+")
        if final_zip.read("resources.arsc") != original_resources:
            raise SystemExit("Original resource table changed during DEX injection")

    if "Lcom/anasgdxj/princekeyboard/BuildMarker;" not in bridge_classes:
        raise SystemExit("Gradle bridge marker class is missing from generated DEX")
    missing_required = sorted(required_classes - bridge_classes)
    if missing_required:
        raise SystemExit(
            "Required Gradle app classes were not injected: " + ", ".join(missing_required)
        )
    print(f"Original legacy DEX files preserved={len(legacy_dex)}")
    print(f"Gradle DEX files appended={len(added)}")
    print(f"Non-application Gradle DEX files skipped={len(skipped_gradle_dex)}")
    print(f"Gradle app-owned DEX files appended={len(added)}")
    print(f"Gradle bridge classes validated={len(bridge_classes)}; no platform or duplicate classes found")
    print("Required classes validated: " + ", ".join(sorted(required_classes)))
    print("Final DEX order: " + ", ".join(final_dex))
    print("Original manifest, resource table, assets, native libraries and unknown payload retained.")
    print(f"Output APK size: {args.output.stat().st_size} bytes")


if __name__ == "__main__":
    main()
