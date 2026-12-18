#!/usr/bin/env python3
"""Audit the rebuilt keyboard APK against the original legacy LatinIME JNI ABI.

The original app deliberately exposes native handles as jint/int. That API must
remain unchanged for binary/Smali compatibility. On 64-bit builds, native
pointers must therefore be hidden behind a tested 32-bit handle registry;
casting a pointer to jint is never acceptable.
"""
from __future__ import annotations

import argparse
import hashlib
import sys
import zipfile
from pathlib import Path

ENGINE = "libjni_latinime_pt2_new.so"

# Exact descriptors extracted from the original APK's ProximityInfo.smali and
# BinaryDictionary.smali. These are legacy API compatibility checks only;
# they do NOT by themselves prove that jint handles are safe on a 64-bit ABI.
EXPECTED_LEGACY_METHODS = {
    "ProximityInfo.smali": {
        "setProximityInfoNative": "(IIIII[II[I[I[I[I[I[F[F[F)I",
        "releaseProximityInfoNative": "(I)V",
    },
    "BinaryDictionary.smali": {
        "openNative": "(Ljava/lang/String;JJIIIII)I",
        "closeNative": "(I)V",
        "getSuggestionsNative": "(II[I[I[III[C[I)I",
        "getBigramsNative": "(I[CI[II[C[IIII)I",
        "isValidWordNative": "(I[CI)Z",
    },
}


def elf_info(data: bytes) -> str:
    if len(data) < 20 or data[:4] != bytes((0x7F, 0x45, 0x4C, 0x46)):
        return "not an ELF shared library"
    elf_class = {1: "ELF32", 2: "ELF64"}.get(data[4], f"class={data[4]}")
    endian = "<" if data[5] == 1 else ">" if data[5] == 2 else None
    if endian is None:
        return f"{elf_class}, unknown byte order"
    machine_num = int.from_bytes(data[18:20], "little" if endian == "<" else "big")
    machine = {
        3: "x86",
        8: "MIPS",
        40: "ARM",
        62: "x86_64",
        183: "AArch64",
    }.get(machine_num, f"e_machine={machine_num}")
    return f"{elf_class} {machine}"


def native_methods(path: Path) -> dict[str, str]:
    found: dict[str, str] = {}
    if not path.exists():
        return found
    for line in path.read_text(encoding="utf-8", errors="replace").splitlines():
        if ".method" not in line or " native " not in f" {line} ":
            continue
        token = line.strip().split()[-1]
        if "(" in token:
            name = token.split("(", 1)[0]
            found[name] = token[len(name):]
    return found


def handle_bridge_source_present(root: Path) -> tuple[bool, list[str]]:
    """Require the planned bridge implementation, build file and test source."""
    required = [
        root / "CMakeLists.txt",
        root / "legacy_handle_registry.h",
        root / "jni_bridge.cpp",
        root / "tests" / "handle_registry_test.cpp",
    ]
    missing = [str(p) for p in required if not p.is_file()]
    if missing:
        return False, missing

    header = required[1].read_text(encoding="utf-8", errors="replace")
    bridge = required[2].read_text(encoding="utf-8", errors="replace")
    test = required[3].read_text(encoding="utf-8", errors="replace")
    markers_ok = (
        "LegacyHandleRegistry" in header
        and "legacy_handle_registry.h" in bridge
        and "LegacyHandleRegistry" in test
    )
    if not markers_ok:
        missing.append("registry implementation markers not found in header/bridge/test")
    return markers_ok, missing


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("apk", type=Path)
    parser.add_argument("--smali-root", type=Path, required=True)
    parser.add_argument("--bridge-source-root", type=Path, required=True)
    parser.add_argument("--report", type=Path, required=True)
    args = parser.parse_args()

    if not args.apk.is_file():
        parser.error(f"APK not found: {args.apk}")

    digest = hashlib.sha256(args.apk.read_bytes()).hexdigest()
    lines = [
        "# Native ABI audit",
        f"- APK: {args.apk}",
        f"- SHA-256: {digest}",
        "",
        "## Native libraries",
    ]

    try:
        with zipfile.ZipFile(args.apk) as apk:
            names = apk.namelist()
            libs = sorted(n for n in names if n.startswith("lib/") and n.endswith(".so"))
            abi_dirs = sorted({n.split("/")[1] for n in libs if n.count("/") >= 2})
            lines.append(f"- ABI directories: {', '.join(abi_dirs) if abi_dirs else 'none'}")
            for name in libs:
                lines.append(f"- {name}: {elf_info(apk.read(name))}")
            arm64_path = f"lib/arm64-v8a/{ENGINE}"
            arm64_present = arm64_path in names
            arm64_valid = arm64_present and elf_info(apk.read(arm64_path)) == "ELF64 AArch64"
    except zipfile.BadZipFile as exc:
        print(f"Invalid APK ZIP: {exc}", file=sys.stderr)
        return 2

    lines.extend(["", "## Original JNI API compatibility"])
    smali_files = {
        "ProximityInfo.smali": next(args.smali_root.rglob("ProximityInfo.smali"), None),
        "BinaryDictionary.smali": next(args.smali_root.rglob("BinaryDictionary.smali"), None),
    }
    legacy_contract_ok = True
    for file_name, expected_methods in EXPECTED_LEGACY_METHODS.items():
        path = smali_files[file_name]
        if path is None:
            legacy_contract_ok = False
            lines.append(f"- {file_name}: missing")
            continue
        found = native_methods(path)
        for method, expected in expected_methods.items():
            actual = found.get(method)
            valid = actual == expected
            legacy_contract_ok = legacy_contract_ok and valid
            lines.append(
                f"- {file_name} {method}: {actual or 'missing'} "
                f"({'matches original JNI contract' if valid else f'EXPECTED {expected}'})"
            )

    bridge_present, bridge_missing = handle_bridge_source_present(args.bridge_source_root)
    lines.extend([
        "",
        "## 64-bit handle bridge",
        "- Legacy JNI handles are 32-bit jint values and must stay API-compatible.",
        f"- Handle registry bridge source and test present: {'yes' if bridge_present else 'no'}",
    ])
    if bridge_missing:
        lines.extend(f"- Missing/incomplete: {item}" for item in bridge_missing)

    ready = bool(arm64_valid and legacy_contract_ok and bridge_present)
    lines.extend([
        "",
        "## Release decision",
        f"- ARM64 engine library present: {'yes' if arm64_present else 'no'}",
        f"- ARM64 ELF class/machine valid: {'yes' if arm64_valid else 'no'}",
        f"- Original JNI API signatures match Smali: {'yes' if legacy_contract_ok else 'no'}",
        f"- Tested 64-bit-safe handle bridge source present: {'yes' if bridge_present else 'no'}",
        f"- Release-ready by static ABI checks: {'yes' if ready else 'NO'}",
        "",
        "The original jint JNI API is not itself 64-bit-safe when used as a raw pointer. "
        "The ARM64 implementation must map opaque jint IDs to native objects through a "
        "tested handle registry. Never cast native pointers to jint, rename another .so, "
        "or sign an APK without the matching engine. Static checks do not replace device tests.",
    ])

    args.report.parent.mkdir(parents=True, exist_ok=True)
    args.report.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print("\n".join(lines))
    if not ready:
        print(
            "::error::Release blocked: ARM64 engine or tested 64-bit-safe handle bridge is missing. "
            "The unsigned APK remains for diagnostics only.",
            file=sys.stderr,
        )
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
