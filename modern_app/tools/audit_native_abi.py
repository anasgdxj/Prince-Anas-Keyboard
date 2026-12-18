#!/usr/bin/env python3
"""Audit the native ABI and JNI pointer width of a rebuilt keyboard APK.

The legacy LatinIME engine exposes native pointers through Java int handles.
A 64-bit .so alone is not sufficient: the Java/JNI contract must also be
ported to 64-bit handles (or a separately tested handle-table bridge).
"""
from __future__ import annotations

import argparse
import hashlib
import re
import sys
import zipfile
from pathlib import Path

ENGINE = "libjni_latinime_pt2_new.so"
EXPECTED_POINTER_METHODS = {
    "ProximityInfo.smali": {
        "setProximityInfoNative": ("(IIIII[II[I[I[I[I[I[F[F[F)", "J"),
        "releaseProximityInfoNative": ("(J)", "V"),
    },
    "BinaryDictionary.smali": {
        "openNative": ("(Ljava/lang/String;JJIIIII)", "J"),
        "closeNative": ("(J)", "V"),
        "getSuggestionsNative": ("(JJ[I[I[III[C[I)", "I"),
        "getBigramsNative": ("(J[CI[II[C[IIII)", "I"),
        "isValidWordNative": ("(J[CI)", "Z"),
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


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("apk", type=Path)
    parser.add_argument("--smali-root", type=Path, required=True)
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

    lines.extend(["", "## JNI handle contract"])
    smali_files = {
        "ProximityInfo.smali": next(args.smali_root.rglob("ProximityInfo.smali"), None),
        "BinaryDictionary.smali": next(args.smali_root.rglob("BinaryDictionary.smali"), None),
    }
    pointer_contract_ok = True
    for file_name, expected_methods in EXPECTED_POINTER_METHODS.items():
        path = smali_files[file_name]
        if path is None:
            pointer_contract_ok = False
            lines.append(f"- {file_name}: missing")
            continue
        found = native_methods(path)
        for method, (expected_prefix, expected_return) in expected_methods.items():
            descriptor = found.get(method)
            valid = bool(descriptor and descriptor.startswith(expected_prefix)
                         and descriptor.endswith(expected_return))
            pointer_contract_ok = pointer_contract_ok and valid
            lines.append(
                f"- {file_name} {method}: {descriptor or 'missing'} "
                f"({'64-bit-safe JNI handle signature' if valid else 'legacy 32-bit handle or unexpected JNI signature'})"
            )

    ready = bool(arm64_valid and pointer_contract_ok)
    lines.extend([
        "",
        "## Release decision",
        f"- ARM64 engine library present: {'yes' if arm64_present else 'no'}",
        f"- ARM64 ELF class/machine valid: {'yes' if arm64_valid else 'no'}",
        f"- JNI handle declarations are 64-bit-safe: {'yes' if pointer_contract_ok else 'no'}",
        f"- Release-ready by static ABI checks: {'yes' if ready else 'NO'}",
        "",
        "A 64-bit library must be compiled from the matching engine source and use the same JNI "
        "contract as the app. Do not copy a different LatinIME library or merely rename a .so. "
        "Static checks do not replace runtime keyboard tests on a 64-bit-only device.",
    ])

    args.report.parent.mkdir(parents=True, exist_ok=True)
    args.report.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print("\n".join(lines))
    if not ready:
        print(
            "::error::Release blocked: ARM64 engine/JNI ABI is not ready. "
            "The unsigned APK remains available for diagnostics only.",
            file=sys.stderr,
        )
        return 1
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
