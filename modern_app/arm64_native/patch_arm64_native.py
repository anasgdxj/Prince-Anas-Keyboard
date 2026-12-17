#!/usr/bin/env python3
"""Adapt the matching AOSP LatinIME JNI implementation for 64-bit-safe handles."""

from __future__ import annotations

import argparse
from pathlib import Path
import re
import xml.etree.ElementTree as ET

ANDROID_NS = "http://schemas.android.com/apk/res/android"
ANDROID_NAME = f"{{{ANDROID_NS}}}name"


def replace_exact(text: str, old: str, new: str, expected: int, label: str) -> str:
    count = text.count(old)
    if count != expected:
        raise RuntimeError(f"{label}: expected {expected} match(es), found {count}")
    return text.replace(old, new)


def patch_cpp(source_root: Path) -> None:
    native = source_root / "native"
    binary = native / "jni/com_android_inputmethod_latin_BinaryDictionary.cpp"
    proximity = native / "jni/com_android_inputmethod_keyboard_ProximityInfo.cpp"
    common_h = native / "jni/jni_common.h"
    common_cpp = native / "jni/jni_common.cpp"

    text = binary.read_text(encoding="utf-8")
    text = replace_exact(text, "#include <stdio.h>\\n",\n                         "#include <stdio.h>\\n#include <unistd.h>\\n", 1,\n                         "mmap and file-descriptor declarations")
    text = replace_exact(text, "return (jint)dictionary;",
                         "return registerNativeHandle(dictionary);", 1,
                         "BinaryDictionary pointer return")
    text = replace_exact(
        text, "Dictionary *dictionary = (Dictionary*)dict;",
        "Dictionary *dictionary = static_cast<Dictionary *>(resolveNativeHandle(dict));",
        4, "BinaryDictionary pointer lookup")
    text = replace_exact(
        text, "ProximityInfo *pInfo = (ProximityInfo*)proximityInfo;",
        "ProximityInfo *pInfo = static_cast<ProximityInfo *>(resolveNativeHandle(proximityInfo));",
        1, "ProximityInfo pointer lookup")

    close_start = text.find("static void latinime_BinaryDictionary_close(")
    close_end = text.find("\nvoid releaseDictBuf(", close_start)
    if close_start < 0 or close_end < 0:
        raise RuntimeError("Could not isolate BinaryDictionary close function")
    close_block = text[close_start:close_end]
    close_block = replace_exact(
        close_block,
        "Dictionary *dictionary = static_cast<Dictionary *>(resolveNativeHandle(dict));",
        "Dictionary *dictionary = static_cast<Dictionary *>(takeNativeHandle(dict));",
        1, "BinaryDictionary close handle transfer")
    text = text[:close_start] + close_block + text[close_end:]
    binary.write_text(text, encoding="utf-8")

    text = proximity.read_text(encoding="utf-8")
    text = replace_exact(
        text,
        'const char *const kClassPathName = "com/android/inputmethod/keyboard/ProximityInfo";',
        'const char *const kClassPathName = "com/android/inputmethod/latin/ProximityInfo";',
        1, "ProximityInfo class registration path")
    text = replace_exact(text, "return (jint)proximityInfo;",
                         "return registerNativeHandle(proximityInfo);", 1,
                         "ProximityInfo pointer return")
    text = replace_exact(
        text, "ProximityInfo *pi = (ProximityInfo*)proximityInfo;",
        "ProximityInfo *pi = static_cast<ProximityInfo *>(takeNativeHandle(proximityInfo));",
        1, "ProximityInfo release handle")
    proximity.write_text(text, encoding="utf-8")

    text = common_h.read_text(encoding="utf-8")
    text = replace_exact(
        text, "namespace latinime {\n",
        "namespace latinime {\n\njint registerNativeHandle(void *pointer);\n"
        "void *resolveNativeHandle(jint handle);\nvoid *takeNativeHandle(jint handle);\n",
        1, "native handle declarations")
    common_h.write_text(text, encoding="utf-8")

    text = common_cpp.read_text(encoding="utf-8")
    text = replace_exact(
        text, "#include <stdio.h>\n",
        "#include <stdio.h>\n#include <climits>\n#include <mutex>\n#include <vector>\n",
        1, "native handle headers")
    registry = """namespace latinime {

namespace {
std::mutex gNativeHandleMutex;
std::vector<void *> gNativeHandles(1, nullptr); // Handle zero is always invalid.
}

jint registerNativeHandle(void *pointer) {
    if (pointer == nullptr) return 0;
    std::lock_guard<std::mutex> lock(gNativeHandleMutex);
    if (gNativeHandles.size() > static_cast<size_t>(INT_MAX)) return 0;
    gNativeHandles.push_back(pointer);
    return static_cast<jint>(gNativeHandles.size() - 1);
}

void *resolveNativeHandle(jint handle) {
    if (handle <= 0) return nullptr;
    std::lock_guard<std::mutex> lock(gNativeHandleMutex);
    const size_t index = static_cast<size_t>(handle);
    if (index >= gNativeHandles.size()) return nullptr;
    return gNativeHandles[index];
}

void *takeNativeHandle(jint handle) {
    if (handle <= 0) return nullptr;
    std::lock_guard<std::mutex> lock(gNativeHandleMutex);
    const size_t index = static_cast<size_t>(handle);
    if (index >= gNativeHandles.size()) return nullptr;
    void *pointer = gNativeHandles[index];
    gNativeHandles[index] = nullptr;
    return pointer;
}

"""
    text = replace_exact(
        text, "namespace latinime {\n\nint registerNativeMethods(",
        registry + "int registerNativeMethods(", 1,
        "native handle registry insertion")
    common_cpp.write_text(text, encoding="utf-8")

    for path in (binary, proximity):
        body = path.read_text(encoding="utf-8")
        if re.search(r"\(jint\)\s*(dictionary|proximityInfo)", body):
            raise RuntimeError(f"Unsafe native pointer-to-jint cast remains in {path}")


def strip_appcloner_manifest_entries(manifest_path: Path) -> int:
    ET.register_namespace("android", ANDROID_NS)
    tree = ET.parse(manifest_path)
    root = tree.getroot()
    application = root.find("application")
    if application is None:
        raise RuntimeError("Manifest application element is missing")

    removed = 0
    for child in list(application):
        name = child.attrib.get(ANDROID_NAME, "")
        if name.startswith("com.applisto.appcloner."):
            application.remove(child)
            removed += 1

    tree.write(manifest_path, encoding="utf-8", xml_declaration=True)

    verify_app = ET.parse(manifest_path).getroot().find("application")
    for child in (list(verify_app) if verify_app is not None else []):
        name = child.attrib.get(ANDROID_NAME, "")
        if name.startswith("com.applisto.appcloner."):
            raise RuntimeError(f"AppCloner manifest component remains: {name}")
    return removed


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--source", type=Path, required=True)
    parser.add_argument("--manifest", type=Path, required=True)
    args = parser.parse_args()

    patch_cpp(args.source)
    removed = strip_appcloner_manifest_entries(args.manifest)
    print("Patched LatinIME JNI handles for 64-bit pointers.")
    print("Matched ProximityInfo JNI registration to the legacy app package.")
    print(f"Removed {removed} AppCloner manifest component/metadata entries.")
    print("AppCloner/SandHook hooks are disabled; the keyboard JNI is preserved.")


if __name__ == "__main__":
    main()
