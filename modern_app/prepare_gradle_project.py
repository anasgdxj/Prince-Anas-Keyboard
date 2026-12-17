#!/usr/bin/env python3
"""Prepare a real Android Gradle source set from the legacy APK analysis outputs."""
from __future__ import annotations
import argparse
import shutil
import xml.etree.ElementTree as ET
from pathlib import Path

ET.register_namespace("android", "http://schemas.android.com/apk/res/android")
ANDROID = "{http://schemas.android.com/apk/res/android}"
APP_ID = "com.anasgdxj.princekeyboard"
ANDROIDX_PREFIXES = ("androidx/", "android/support/")
SUPPORT_TO_ANDROIDX = {
    "android.support.v4.app": "androidx.core.app",
    "android.support.v4.os": "androidx.core.os",
    "android.support.v4.graphics.drawable": "androidx.core.graphics.drawable",
}
FRAMEWORK_DUPLICATES = {
    "android/media/Image.java",
    "android/annotation/SuppressLint.java",
    "android/annotation/TargetApi.java",
    "android/net/http/HttpResponseCache.java",
    "android/net/http/SslCertificate.java",
    "android/net/http/SslError.java",
}

def copy_tree(src: Path, dst: Path) -> int:
    if not src.exists():
        return 0
    shutil.copytree(src, dst, dirs_exist_ok=True)
    return sum(1 for p in dst.rglob("*") if p.is_file())

def prepare_sources(src: Path, dest: Path) -> dict[str, int]:
    if not src.is_dir():
        raise SystemExit(f"JADX source directory does not exist: {src}")
    if dest.exists():
        shutil.rmtree(dest)
    dest.mkdir(parents=True)
    copied = skipped = 0
    relocated = False
    for file in src.rglob("*.java"):
        rel = file.relative_to(src).as_posix()
        if (rel == "INVALID_PACKAGE/R.java" or rel in FRAMEWORK_DUPLICATES
                or rel.startswith(ANDROIDX_PREFIXES)):
            skipped += 1
            continue
        content = file.read_text(encoding="utf-8", errors="replace")
        content = content.replace("INVALID_PACKAGE.R", f"{APP_ID}.R")
        for old_package, new_package in SUPPORT_TO_ANDROIDX.items():
            content = content.replace(old_package, new_package)
        if rel == "java/io/ByteArrayOutputStrean.java":
            target_rel = "com/applisto/appcloner/classes/ByteArrayOutputStrean.java"
            content = content.replace("package java.io;", "package com.applisto.appcloner.classes;", 1)
            content = content.replace(
                "import java.io.ByteArrayOutputStrean;",
                "import com.applisto.appcloner.classes.ByteArrayOutputStrean;",
            )
            relocated = True
        else:
            content = content.replace(
                "import java.io.ByteArrayOutputStrean;",
                "import com.applisto.appcloner.classes.ByteArrayOutputStrean;",
            )
            target_rel = rel
        target = dest / target_rel
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_text(content, encoding="utf-8")
        copied += 1
    return {
        "java_copied": copied,
        "java_skipped_androidx_or_framework_or_generated": skipped,
        "byte_array_helper_relocated": int(relocated),
    }

def modernize_manifest(src: Path, dest: Path) -> dict[str, int]:
    tree = ET.parse(src)
    root = tree.getroot()
    if root.tag != "manifest":
        raise SystemExit("Unexpected AndroidManifest.xml root element")
    root.set("package", APP_ID)
    for sdk in list(root.findall("uses-sdk")):
        root.remove(sdk)
    for key in (ANDROID + "compileSdkVersion", ANDROID + "compileSdkVersionCodename"):
        root.attrib.pop(key, None)
    for key in ("platformBuildVersionCode", "platformBuildVersionName"):
        root.attrib.pop(key, None)

    app = root.find("application")
    if app is None:
        raise SystemExit("AndroidManifest.xml has no application element")
    counts = {"activity": 0, "activity-alias": 0, "service": 0, "receiver": 0, "provider": 0}
    for tag in counts:
        for component in app.findall(tag):
            name = component.get(ANDROID + "name", "")
            if component.get(ANDROID + "exported") is None:
                if tag in ("activity", "activity-alias"):
                    actions = {a.get(ANDROID + "name") for a in component.findall(".//action")}
                    categories = {c.get(ANDROID + "name") for c in component.findall(".//category")}
                    exported = ("android.intent.action.MAIN" in actions
                                and "android.intent.category.LAUNCHER" in categories)
                elif tag == "service":
                    exported = name in {
                        "com.android.inputmethod.latin.DictionaryEditor",
                        "com.android.inputmethod.latin.spellcheck.AndroidSpellCheckerService",
                    }
                else:
                    exported = False
                component.set(ANDROID + "exported", "true" if exported else "false")
            counts[tag] += 1

    dest.parent.mkdir(parents=True, exist_ok=True)
    ET.indent(tree, space="    ")
    tree.write(dest, encoding="utf-8", xml_declaration=True)
    return counts

def copy_supported_jni(src: Path, dst: Path) -> tuple[int, list[str]]:
    if not src.exists():
        return 0, []
    supported = {"arm64-v8a", "armeabi-v7a", "x86", "x86_64", "riscv64"}
    copied, skipped = 0, []
    for abi_dir in src.iterdir():
        if not abi_dir.is_dir():
            continue
        if abi_dir.name not in supported:
            skipped.append(abi_dir.name)
            continue
        target = dst / abi_dir.name
        shutil.copytree(abi_dir, target, dirs_exist_ok=True)
        copied += sum(1 for p in target.rglob("*") if p.is_file())
    return copied, skipped

def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--jadx-sources", required=True, type=Path)
    parser.add_argument("--apktool-project", required=True, type=Path)
    parser.add_argument("--project-root", required=True, type=Path)
    args = parser.parse_args()
    apk, root = args.apktool_project, args.project_root
    main_dir = root / "app" / "src" / "main"
    for folder in ("java", "res", "assets", "jniLibs"):
        path = main_dir / folder
        if path.exists():
            shutil.rmtree(path)
        path.mkdir(parents=True, exist_ok=True)

    source_stats = prepare_sources(args.jadx_sources, main_dir / "java")
    manifest_stats = modernize_manifest(apk / "AndroidManifest.xml", main_dir / "AndroidManifest.xml")
    resource_count = copy_tree(apk / "res", main_dir / "res")
    asset_count = copy_tree(apk / "assets", main_dir / "assets")
    native_count, skipped_abis = copy_supported_jni(apk / "lib", main_dir / "jniLibs")
    unknown_count = copy_tree(apk / "unknown", main_dir / "assets" / "_legacy_unknown")
    report = (
        "Prince Anas Keyboard Gradle migration input report\n"
        f"applicationId={APP_ID}\n"
        f"source_stats={source_stats}\n"
        f"manifest_component_counts={manifest_stats}\n"
        f"resource_file_count={resource_count}\n"
        f"asset_file_count={asset_count}\n"
        f"native_library_file_count={native_count}\n"
        f"unsupported_abis_skipped={skipped_abis}\n"
        f"legacy_unknown_payload_file_count={unknown_count}\n"
        "AndroidX sources are supplied by maintained Gradle dependencies.\n"
        "The original APK contains no arm64-v8a native library; do not fabricate one.\n"
        "JADX output is decompiled source. Gradle compilation and device tests are still required.\n"
    )
    (root / "migration-input-report.txt").write_text(report, encoding="utf-8")
    print(report)

if __name__ == "__main__":
    main()
