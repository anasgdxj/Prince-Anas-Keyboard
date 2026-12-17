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
RESOURCE_TAGS = {
    "attr", "bool", "color", "dimen", "drawable", "fraction", "id", "integer",
    "layout", "menu", "mipmap", "navigation", "plurals", "raw", "string",
    "style", "transition", "xml", "array", "anim", "animator", "interpolator",
}

def copy_tree(src: Path, dst: Path) -> int:
    if not src.exists():
        return 0
    shutil.copytree(src, dst, dirs_exist_ok=True)
    return sum(1 for path in dst.rglob("*") if path.is_file())

def normalize_resources(res_root: Path) -> dict[tuple[str, str], str]:
    """Normalize illegal resource symbols, preserving explicit public resource IDs."""
    aliases: dict[tuple[str, str], str] = {}
    for file in res_root.glob("values*/*.xml"):
        # Apktool emits synthetic xmls.xml symbol tables with file-path literals;
        # AAPT requires XML-typed values to be resource references. The actual
        # XML files under res/xml*/ are copied separately and recreate these IDs.
        if file.name == "xmls.xml":
            file.unlink()
            continue
        tree = ET.parse(file)
        changed = False
        for element in tree.getroot().iter():
            old_name = element.get("name")
            if not old_name or "-" not in old_name:
                continue
            resource_type = element.get("type") or (
                element.tag if element.tag in RESOURCE_TAGS else None
            )
            if not resource_type:
                continue
            new_name = old_name.replace("-", "_")
            aliases[(resource_type, old_name)] = new_name
            element.set("name", new_name)
            changed = True
        if changed:
            ET.indent(tree, space="    ")
            tree.write(file, encoding="utf-8", xml_declaration=True)

    for file in res_root.rglob("*.xml"):
        try:
            text = file.read_text(encoding="utf-8")
        except UnicodeDecodeError:
            continue
        original = text
        for (resource_type, old_name), new_name in aliases.items():
            text = text.replace(f"@{resource_type}/{old_name}", f"@{resource_type}/{new_name}")
            text = text.replace(f"@+{resource_type}/{old_name}", f"@+{resource_type}/{new_name}")
        if text != original:
            file.write_text(text, encoding="utf-8")
    return aliases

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

    manifest_stats = modernize_manifest(apk / "AndroidManifest.xml", main_dir / "AndroidManifest.xml")
    aliases = normalize_resources(apk / "res")
    # Keep the untouched Apktool resource tree in the bytecode project.
    # Apktool's xmls.xml symbol table is required when rebuilding the legacy APK.
    # The Gradle/AAPT resource tree is normalized separately below; in particular,
    # its synthetic xmls.xml is excluded because Gradle AAPT cannot compile its
    # path-literal entries. Do not copy that normalized tree back over bytecode.
    shutil.copy2(apk / "AndroidManifest.xml", bytecode / "AndroidManifest.xml")
    resource_count = copy_tree(apk / "res", main_dir / "res")
    asset_count = copy_tree(apk / "assets", main_dir / "assets")

    native_count = 0
    skipped_abis: list[str] = []
    supported = {"armeabi-v7a", "arm64-v8a", "x86", "x86_64", "riscv64"}
    lib_root = apk / "lib"
    if lib_root.exists():
        for abi_dir in lib_root.iterdir():
            if not abi_dir.is_dir():
                continue
            if abi_dir.name not in supported:
                skipped_abis.append(abi_dir.name)
                continue
            destination = main_dir / "jniLibs" / abi_dir.name
            shutil.copytree(abi_dir, destination, dirs_exist_ok=True)
            native_count += count_files(destination, ".so")

    # Remove the old embedded AndroidX bytecode so the Gradle AndroidX dependencies
    # provide one coherent maintained implementation at runtime.
    removed_androidx = 0
    for smali_root in bytecode.glob("smali*"):
        androidx = smali_root / "androidx"
        if androidx.exists():
            removed_androidx += count_files(androidx, ".smali")
            shutil.rmtree(androidx)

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
        f"resource_symbol_names_normalized={len(aliases)}\n"
        f"asset_file_count={asset_count}\n"
        f"native_library_file_count={native_count}\n"
        f"unsupported_abis_skipped={skipped_abis}\n"
        f"legacy_smali_file_count={smali_count}\n"
        f"legacy_androidx_smali_removed={removed_androidx}\n"
        f"legacy_unknown_payload_file_count={unknown_count}\n"
        "Legacy application classes are assembled from the original Smali into secondary DEX files.\n"
        "AndroidX is supplied by maintained Gradle Maven dependencies.\n"
        "No missing 64-bit native library is fabricated.\n"
        "This is a controlled Gradle/DEX bridge; source-level Java modernization remains separate work.\n"
    )
    (root / "migration-input-report.txt").write_text(report, encoding="utf-8")
    print(report)

if __name__ == "__main__":
    main()
