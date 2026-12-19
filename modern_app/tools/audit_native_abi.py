#!/usr/bin/env python3
"""Audit the rebuilt keyboard APK against the original legacy LatinIME JNI ABI."""
from __future__ import annotations
import argparse, hashlib, sys, zipfile
from pathlib import Path

ENGINE = "libjni_latinime_pt2_new.so"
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
    elf_class = {1:"ELF32", 2:"ELF64"}.get(data[4], f"class={data[4]}")
    endian = "<" if data[5] == 1 else ">" if data[5] == 2 else None
    if endian is None: return f"{elf_class}, unknown byte order"
    machine_num = int.from_bytes(data[18:20], "little" if endian == "<" else "big")
    machine = {3:"x86", 8:"MIPS", 40:"ARM", 62:"x86_64", 183:"AArch64"}.get(machine_num, f"e_machine={machine_num}")
    return f"{elf_class} {machine}"

def min_load_alignment(data: bytes) -> int:
    """Smallest p_align of PT_LOAD segments in an ELF64 little-endian file (0 if none)."""
    import struct
    if len(data) < 64 or data[:4] != b"\x7fELF" or data[4] != 2 or data[5] != 1:
        return 0
    phoff = struct.unpack_from("<Q", data, 32)[0]
    phentsize, phnum = struct.unpack_from("<HH", data, 54)
    aligns = []
    for i in range(phnum):
        off = phoff + i * phentsize
        p_type = struct.unpack_from("<I", data, off)[0]
        if p_type == 1:
            aligns.append(struct.unpack_from("<Q", data, off + 48)[0])
    return min(aligns) if aligns else 0

def native_methods(path: Path) -> dict[str, str]:
    found = {}
    if not path.exists(): return found
    for line in path.read_text(encoding="utf-8", errors="replace").splitlines():
        if ".method" not in line or " native " not in f" {line} ": continue
        token = line.strip().split()[-1]
        if "(" in token:
            name = token.split("(", 1)[0]
            found[name] = token[len(name):]
    return found

def handle_bridge_source_present(root: Path) -> tuple[bool, list[str]]:
    files = {
        "cmake": root / "CMakeLists.txt",
        "registry": root / "legacy_handle_registry.h",
        "proximity": root / "source/native/jni/com_android_inputmethod_keyboard_ProximityInfo.cpp",
        "dictionary": root / "source/native/jni/com_android_inputmethod_latin_BinaryDictionary.cpp",
        "test": root / "tests/handle_registry_test.cpp",
    }
    missing = [str(p) for p in files.values() if not p.is_file()]
    if missing: return False, missing
    header = files["registry"].read_text(encoding="utf-8", errors="replace")
    proximity = files["proximity"].read_text(encoding="utf-8", errors="replace")
    dictionary = files["dictionary"].read_text(encoding="utf-8", errors="replace")
    test = files["test"].read_text(encoding="utf-8", errors="replace")
    checks = {
        "registry header": "LegacyHandleRegistry" in header,
        "ProximityInfo registration path": "com/android/inputmethod/latin/ProximityInfo" in proximity,
        "ProximityInfo registry insert/remove": "gProximityInfoHandles.insert" in proximity and "gProximityInfoHandles.remove" in proximity,
        "Dictionary registry insert/get/remove": all(x in dictionary for x in ("gDictionaryHandles.insert", "gDictionaryHandles.get", "gDictionaryHandles.remove")),
        "ProximityInfo lookup": "gProximityInfoHandles.get" in dictionary and "pInfo.get()" in dictionary,
        "no raw jint-to-pointer casts": all(x not in dictionary + proximity for x in ("(Dictionary*)dict", "(ProximityInfo*)proximityInfo")),
        "concurrency/lifetime test": "LegacyHandleRegistry" in test and "std::thread" in test,
    }
    missing.extend(label for label, ok in checks.items() if not ok)
    return not missing, missing

def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("apk", type=Path)
    parser.add_argument("--smali-root", type=Path, required=True)
    parser.add_argument("--bridge-source-root", type=Path, required=True)
    parser.add_argument("--report", type=Path, required=True)
    args = parser.parse_args()
    if not args.apk.is_file(): parser.error(f"APK not found: {args.apk}")
    digest = hashlib.sha256(args.apk.read_bytes()).hexdigest()
    lines = ["# Native ABI audit", f"- APK: {args.apk}", f"- SHA-256: {digest}", "", "## Native libraries"]
    try:
        with zipfile.ZipFile(args.apk) as apk:
            names = apk.namelist()
            libs = sorted(n for n in names if n.startswith("lib/") and n.endswith(".so"))
            abi_dirs = sorted({n.split("/")[1] for n in libs if n.count("/") >= 2})
            lines.append(f"- ABI directories: {', '.join(abi_dirs) if abi_dirs else 'none'}")
            for name in libs: lines.append(f"- {name}: {elf_info(apk.read(name))}")
            arm64_path = f"lib/arm64-v8a/{ENGINE}"
            arm64_present = arm64_path in names
            arm64_valid = arm64_present and elf_info(apk.read(arm64_path)) == "ELF64 AArch64"
            arm64_align_ok = arm64_present and min_load_alignment(apk.read(arm64_path)) >= 16384
            lines.append(f"- {arm64_path} minimum LOAD alignment: {min_load_alignment(apk.read(arm64_path)) if arm64_present else 'n/a'} (16 KB pages require >= 16384)")
            v7a_path = f"lib/armeabi-v7a/{ENGINE}"
            v7a_valid = v7a_path in names and elf_info(apk.read(v7a_path)) == "ELF32 ARM"
            x64_path = f"lib/x86_64/{ENGINE}"
            x64_valid = x64_path in names and elf_info(apk.read(x64_path)) == "ELF64 x86_64"
            unexpected_abis = [a for a in abi_dirs if a not in ("arm64-v8a", "armeabi-v7a", "x86_64")]
            lines.append(f"- ARMv7 engine valid (ELF32 ARM): {'yes' if v7a_valid else 'no'}; x86_64 engine valid: {'yes' if x64_valid else 'no'}; unexpected legacy ABI dirs: {unexpected_abis or 'none'}")
            infos = {i.filename: i for i in apk.infolist()}
            storage_problems = []
            if "resources.arsc" in infos and infos["resources.arsc"].compress_type != zipfile.ZIP_STORED:
                storage_problems.append("resources.arsc is compressed")
            for n in libs:
                if infos[n].compress_type != zipfile.ZIP_STORED:
                    storage_problems.append(f"{n} is compressed")
            dict_count = 0
            for i in apk.infolist():
                if i.file_size > 4096 and not i.filename.startswith(("lib/", "classes")):
                    head = apk.read(i.filename)[:4]
                    if head[:2] == b"\x78\xb1" and head[2:4] == b"\x01\x00":
                        dict_count += 1
                        if i.compress_type != zipfile.ZIP_STORED:
                            storage_problems.append(f"dictionary {i.filename.encode('unicode_escape').decode()} is compressed")
            lines.append(f"- LatinIME dictionaries found: {dict_count}")
            if dict_count == 0:
                storage_problems.append("no LatinIME dictionary found")
            storage_ok = not storage_problems
            lines.extend(f"- STORAGE PROBLEM: {p}" for p in storage_problems)
    except zipfile.BadZipFile as exc:
        print(f"Invalid APK ZIP: {exc}", file=sys.stderr); return 2
    lines.extend(["", "## Original JNI API compatibility"])
    smali_files = {
        "ProximityInfo.smali": next(args.smali_root.rglob("ProximityInfo.smali"), None),
        "BinaryDictionary.smali": next(args.smali_root.rglob("BinaryDictionary.smali"), None),
    }
    contract_ok = True
    for filename, expected in EXPECTED_LEGACY_METHODS.items():
        path = smali_files[filename]
        if path is None:
            contract_ok = False; lines.append(f"- {filename}: missing"); continue
        found = native_methods(path)
        for method, signature in expected.items():
            actual = found.get(method); valid = actual == signature
            contract_ok = contract_ok and valid
            lines.append(f"- {filename} {method}: {actual or 'missing'} ({'match' if valid else 'EXPECTED ' + signature})")
    bridge_ok, bridge_missing = handle_bridge_source_present(args.bridge_source_root)
    lines.extend(["", "## 64-bit handle bridge",
        "- The legacy Smali API uses jint handles; native pointers must remain native pointers.",
        f"- Registry/JNI adapter static checks: {'passed' if bridge_ok else 'failed'}"])
    if bridge_missing: lines.extend(f"- Incomplete: {item}" for item in bridge_missing)
    ready = bool(v7a_valid and x64_valid and not unexpected_abis and arm64_valid and arm64_align_ok and storage_ok and contract_ok and bridge_ok)
    lines.extend(["", "## Release decision",
        f"- ARM64 engine library present: {'yes' if arm64_present else 'no'}",
        f"- ARM64 ELF class/machine valid: {'yes' if arm64_valid else 'no'}",
        f"- ARMv7 / x86_64 engine libraries valid, no stale legacy ABIs: {'yes' if (v7a_valid and x64_valid and not unexpected_abis) else 'no'}",
        f"- ARM64 library 16 KB page aligned: {'yes' if arm64_align_ok else 'no'}",
        f"- resources.arsc, native libraries and dictionaries stored uncompressed: {'yes' if storage_ok else 'no'}",
        f"- Original JNI descriptors match Smali: {'yes' if contract_ok else 'no'}",
        f"- 64-bit-safe handle bridge static checks: {'yes' if bridge_ok else 'no'}",
        f"- Release-ready by static ABI checks: {'yes' if ready else 'NO'}",
        "",
        "Static ABI checks do not replace device tests for input, dictionary open/close, suggestions, bigrams and word validation. Auxiliary AppCloner/SandHook hooks are outside the LatinIME engine audit; their ARM64 behavior remains unverified."])
    args.report.parent.mkdir(parents=True, exist_ok=True)
    args.report.write_text("\n".join(lines) + "\n", encoding="utf-8")
    print("\n".join(lines))
    if not ready:
        print("::error::Release blocked: ARM64 LatinIME engine or safe handle bridge is missing.", file=sys.stderr)
        return 1
    return 0

if __name__ == "__main__":
    raise SystemExit(main())
