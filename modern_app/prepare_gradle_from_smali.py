#!/usr/bin/env python3
"""Prepare a Gradle packaging project while preserving legacy bytecode via Apktool."""
from __future__ import annotations
import argparse
import shutil
import xml.etree.ElementTree as ET
from pathlib import Path

ANDROID = "{http://schemas.android.com/apk/res/android}"
ET.register_namespace("android", "http://schemas.android.com/apk/res/android")
APP_ID = "com.anasgdxj.princekeyboard"
def modernize_manifest(src: Path, dest: Path) -> dict[str, int]:
    tree = ET.parse(src)
    root = tree.getroot()
    root.set("package", APP_ID)
    for sdk in list(root.findall("uses-sdk")):
        root.remove(sdk)
    for key in (ANDROID + "compileSdkVersion", ANDROID + "compileSdkVersionCodename"):
        root.attrib.pop(key, None)
    for key in ("platformBuildVersionCode", "platformBuildVersionName"):
        root.attrib.pop(key, None)
    app = root.find("application")
    if app is None:
        raise SystemExit("Manifest is missing application element")

    counts = {"activity": 0, "activity-alias": 0, "service": 0, "receiver": 0, "provider": 0}
    for tag in counts:
        for component in app.findall(tag):
            if component.get(ANDROID + "exported") is None:
                has_filter = component.find("intent-filter") is not None
                if tag in ("activity", "activity-alias", "service", "receiver"):
                    exported = has_filter
                    name = component.get(ANDROID + "name", "")
                    if tag == "service" and name in {
                        "com.android.inputmethod.latin.DictionaryEditor",
                        "com.android.inputmethod.latin.spellcheck.AndroidSpellCheckerService",
                    }:
                        exported = True
                else:
                    exported = False
                component.set(ANDROID + "exported", "true" if exported else "false")
            counts[tag] += 1

    dest.parent.mkdir(parents=True, exist_ok=True)
    ET.indent(tree, space="    ")
    tree.write(dest, encoding="utf-8", xml_declaration=True)
    # Apktool bytecode build must use the same modernized component contract.
    if src.resolve() != dest.resolve():
        shutil.copy2(dest, src)
    return counts

def count_files(path: Path, suffix: str | None = None) -> int:
    if not path.exists():
        return 0
    return sum(1 for file in path.rglob("*") if file.is_file() and (suffix is None or file.name.endswith(suffix)))

def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--apktool-project", required=True, type=Path)
    parser.add_argument("--bytecode-project", required=True, type=Path)
    parser.add_argument("--project-root", required=True, type=Path)
    args = parser.parse_args()

    apk = args.apktool_project.resolve()
    bytecode = args.bytecode_project.resolve()
    root = args.project_root.resolve()
    main_dir = root / "app" / "src" / "main"

    if bytecode.exists():
        shutil.rmtree(bytecode)
    shutil.copytree(apk, bytecode)

    for folder in ("java", "res", "assets", "jniLibs"):
        target = main_dir / folder
        if target.exists():
            shutil.rmtree(target)
        target.mkdir(parents=True, exist_ok=True)

    # The original Apktool APK is the authoritative container for resources,
    # assets, native libraries and the patched manifest. Gradle is used only to
    # compile the maintained AndroidX runtime and the bridge class into DEX.
    # Feeding Apktool's synthetic values/* resource symbol maps to AAPT is unsafe:
    # they contain path-literal metadata rather than valid Android values.
    manifest_stats = modernize_manifest(apk / "AndroidManifest.xml", apk / "AndroidManifest.xml")
    shutil.copy2(apk / "AndroidManifest.xml", bytecode / "AndroidManifest.xml")

    # Gradle gets a minimal manifest and empty resource/asset/native folders.
    # Its APK is only a DEX source; final packaging starts from legacy-bytecode.apk.
    gradle_manifest = main_dir / "AndroidManifest.xml"
    gradle_manifest.write_text(
        f'''<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="{APP_ID}">
    <application android:label="Prince Anas Keyboard" />
</manifest>
''',
        encoding="utf-8",
    )
    resource_count = count_files(apk / "res")
    asset_count = count_files(apk / "assets")

    native_count = count_files(apk / "lib", ".so")
    skipped_abis: list[str] = []
    supported = {"armeabi-v7a", "arm64-v8a", "x86", "x86_64", "riscv64"}
    lib_root = apk / "lib"
    if lib_root.exists():
        skipped_abis = sorted(
            folder.name for folder in lib_root.iterdir()
            if folder.is_dir() and folder.name not in supported
        )

    # Keep the original AndroidX implementation in the legacy DEX for now.
    # Replacing it with Maven bytecode before merging its resource table would
    # change generated R IDs and can break the existing application at runtime.
    preserved_androidx = sum(
        count_files(smali_root / "androidx", ".smali")
        for smali_root in bytecode.glob("smali*")
    )

    # The legacy classes remain compiled DEX/Smali. This tiny marker gives Gradle
    # its own base DEX and retains references to the AndroidX libraries in D8.
    bootstrap = main_dir / "java" / "com" / "anasgdxj" / "princekeyboard" / "BuildMarker.java"
    bootstrap.parent.mkdir(parents=True, exist_ok=True)
    bootstrap.write_text(
        """package com.anasgdxj.princekeyboard;
public final class BuildMarker {
    private BuildMarker() {}
    public static Class<?>[] androidXRuntimeTypes() {
        return new Class<?>[] {
            androidx.appcompat.app.AppCompatActivity.class,
            androidx.appcompat.widget.Toolbar.class,
            androidx.core.content.ContextCompat.class,
            androidx.activity.ComponentActivity.class,
            androidx.fragment.app.Fragment.class,
            androidx.exifinterface.media.ExifInterface.class,
            androidx.loader.app.LoaderManager.class,
            androidx.viewpager.widget.ViewPager.class,
            androidx.tracing.Trace.class
        };
    }
}
""",
        encoding="utf-8",
    )

    smali_count = sum(count_files(path, ".smali") for path in bytecode.glob("smali*"))
    unknown_count = count_files(apk / "unknown")
    report = (
        "Prince Anas Keyboard Gradle bytecode-bridge report\n"
        f"applicationId={APP_ID}\n"
        f"manifest_component_counts={manifest_stats}\n"
        f"resource_file_count={resource_count}\n"
        "resource_symbol_names_normalized=0 (original Apktool resource table preserved)\n"
        f"asset_file_count={asset_count}\n"
        f"native_library_file_count={native_count}\n"
        f"unsupported_abis_skipped={skipped_abis}\n"
        f"legacy_smali_file_count={smali_count}\n"
        f"legacy_androidx_smali_preserved={preserved_androidx}\n"
        f"legacy_unknown_payload_file_count={unknown_count}\n"
        "Legacy application classes remain in the original Apktool DEX files.\n"
        "Existing AndroidX implementation is preserved in legacy DEX; Maven AndroidX artifacts are compile-only until resource IDs can be migrated safely.\n"
        "No missing 64-bit native library is fabricated.\n"
        "This is a controlled Gradle/DEX bridge; source-level Java modernization remains separate work.\n"
    )
    (root / "migration-input-report.txt").write_text(report, encoding="utf-8")
    print(report)

if __name__ == "__main__":
    main()
