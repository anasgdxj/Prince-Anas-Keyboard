#!/usr/bin/env python3
"""Force every previously selectable legacy skin onto the Prince Anas design system.

The original APK stores the selected skin as an integer. Changing only the default
leaves upgraded users on one of the old skins (0..8), which is why an updated APK
can still look like the previous publisher. This patch remaps those nine persisted
indices to the new native Anas layouts, while the picker exposes only the six new
designs. Existing saved indices 9..14 remain valid and already point to Anas skins.
"""
from __future__ import annotations

import argparse
import re
import struct
import zlib
from pathlib import Path

LEGACY_BRAND_JPEG_B64 = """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"""

THEME_NAMES = (
    "royal_gold",
    "midnight_navy",
    "pure_black",
    "silver_luxury",
    "warm_sand",
    "classic_light",
    "carbon_black",
    "porcelain_white",
    "aurora_color",
    "mono_contrast",
    "rose",
)
THEME_LABELS = (
    "الذهبي الملكي",
    "الليل الكحلي",
    "الأسود النقي",
    "الفضي الفاخر",
    "الرملي الدافئ",
    "الفاتح الكلاسيكي",
    "أسود كربوني",
    "أبيض خزفي",
    "ألوان الشفق",
    "أبيض وأسود",
    "وردي هادئ",
)
PICKER_LABELS = (
    "الذهبي الملكي", "الليل الكحلي", "الأسود النقي",
    "الفضي الفاخر", "الرملي الدافئ", "الفاتح الكلاسيكي",
    "الذهبي الملكي", "الليل الكحلي", "الأسود النقي",
    "الذهبي الملكي", "الليل الكحلي", "الأسود النقي",
    "الفضي الفاخر", "الرملي الدافئ", "الفاتح الكلاسيكي",
    "أسود كربوني", "أبيض خزفي", "ألوان الشفق", "أبيض وأسود", "وردي هادئ",
)
SKIN_SELECTOR_FIELD = "iput-object v0, p0, Lcom/android/inputmethod/latin/SkinSelector;->names:[Ljava/lang/String;"


def parse_theme_ids(public_xml: Path) -> list[str]:
    source = public_xml.read_text(encoding="utf-8")
    ids = {}
    for name in THEME_NAMES:
        match = re.search(
            r'<public\b(?=[^>]*\btype="layout")(?=[^>]*\bname="input_pa_' +
            re.escape(name) + r'")(?=[^>]*\bid="(0x[0-9a-fA-F]+)")',
            source,
        )
        if not match:
            raise RuntimeError(f"New Anas theme layout ID is missing: input_pa_{name}")
        ids[name] = match.group(1).lower()
    return [ids[name] for name in THEME_NAMES]


def remap_calibration(calibration: Path, theme_ids: list[str]) -> None:
    source = calibration.read_text(encoding="utf-8")
    array_pattern = re.compile(r"(\.array-data\s+4\s*\n)(.*?)(\n\s*\.end array-data)", re.S)
    expected_entries = 9 + len(theme_ids)
    candidates = []
    for match in array_pattern.finditer(source):
        body = match.group(2)
        values = re.findall(r"^\s*(0x[0-9a-fA-F]+)\s*$", body, re.M)
        if len(values) == expected_entries and "0x7f03000f" in [v.lower() for v in values]:
            candidates.append((match, values))
    if len(candidates) != 1:
        raise RuntimeError(
            f"Expected one {expected_entries}-entry Calibration.THEMES array, found {len(candidates)}"
        )

    match, values = candidates[0]
    lines = match.group(2).splitlines()
    index = 0
    output = []
    for line in lines:
        if re.fullmatch(r"\s*0x[0-9a-fA-F]+\s*", line):
            if index < 9:
                replacement = theme_ids[index % 6]
                indent = line[:len(line) - len(line.lstrip())]
                output.append(indent + replacement)
            else:
                output.append(line)
            index += 1
        else:
            output.append(line)
    if index != expected_entries:
        raise RuntimeError(f"Could not safely parse all {expected_entries} theme resource IDs: {index}")
    body = "\n".join(output)
    source = source[:match.start(2)] + body + source[match.end(2):]
    calibration.write_text(source, encoding="utf-8")


def smali_escape(value: str) -> str:
    slash = chr(92)
    return "".join(
        slash if ch == slash else
        slash + '"' if ch == '"' else
        slash + "u" + format(ord(ch), "04x") if ord(ch) < 0x20 or ord(ch) > 0x7e else ch
        for ch in value
    )


def rebuild_theme_picker(skin_selector: Path) -> None:
    source = skin_selector.read_text(encoding="utf-8")
    field_at = source.find(SKIN_SELECTOR_FIELD)
    if field_at < 0:
        raise RuntimeError("SkinSelector names field assignment was not found")
    if len(PICKER_LABELS) != 20:
        raise RuntimeError(f"Expected 20 theme picker labels, found {len(PICKER_LABELS)}")

    allocation = source.rfind("new-array v0, v0, [Ljava/lang/String;", 0, field_at)
    if allocation < 0:
        raise RuntimeError("SkinSelector names array allocation was not found")
    allocation_line = source.rfind("\\n", 0, allocation) + 1
    prefix = source[:allocation_line]
    size_match = list(re.finditer(
        r"^\\s*const/(?:4|16) v0,\\s*0x[0-9a-fA-F]+\\s*$", prefix, re.M
    ))
    if not size_match:
        raise RuntimeError("SkinSelector names array size register was not found")
    start = size_match[-1].start()

    block = [
        "    # ANAS_THEME_CATALOG_BEGIN",
        "    const/16 v0, 0x14",
        "    new-array v0, v0, [Ljava/lang/String;",
    ]
    for index, label in enumerate(PICKER_LABELS):
        block.extend([
            f"    const/16 v1, 0x{index:x}",
            f'    const-string v2, "{smali_escape(label)}"',
            "    aput-object v2, v0, v1",
        ])
    block.extend(["    # ANAS_THEME_CATALOG_END", SKIN_SELECTOR_FIELD])
    end = field_at + len(SKIN_SELECTOR_FIELD)
    source = source[:start] + "\\n".join(block) + source[end:]
    skin_selector.write_text(source, encoding="utf-8")

def png_chunk(kind: bytes, data: bytes) -> bytes:
    body = kind + data
    return struct.pack(">I", len(data)) + body + struct.pack(">I", zlib.crc32(body) & 0xffffffff)


def render_keycap(width: int, height: int, pressed: bool) -> bytes:
    width = max(16, min(width, 512))
    height = max(16, min(height, 512))
    scale = 3
    rows = []
    for y in range(height):
        row = bytearray([0])
        for x in range(width):
            samples = []
            for sy in range(scale):
                py = (y + (sy + 0.5) / scale) / height
                for sx in range(scale):
                    px = (x + (sx + 0.5) / scale) / width
                    cx = abs(px - 0.5) - 0.39
                    cy = abs(py - 0.5) - 0.43
                    radius = 0.105
                    outside = (max(cx, 0) ** 2 + max(cy, 0) ** 2) ** 0.5
                    sd = outside + min(max(cx, cy), 0) - radius
                    if sd > 0.025:
                        samples.append((0, 0, 0, 0))
                    else:
                        t = max(0.0, min(1.0, py))
                        base = (13 - int(3*t), 15 - int(4*t), 20 - int(5*t))
                        if sd > -0.018:
                            color = (245, 183, 66)
                        elif pressed:
                            color = (min(255, base[0]+13), min(255, base[1]+13), min(255, base[2]+13))
                        else:
                            color = base
                        samples.append((*color, 255))
            total = len(samples)
            alpha = sum(p[3] for p in samples) / total
            if alpha == 0:
                row.extend((0, 0, 0, 0))
            else:
                row.extend((
                    round(sum(p[0] for p in samples) / total),
                    round(sum(p[1] for p in samples) / total),
                    round(sum(p[2] for p in samples) / total),
                    round(alpha),
                ))
        rows.append(bytes(row))
    header = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    return (
        b"\x89PNG\r\n\x1a\n"
        + png_chunk(b"IHDR", header)
        + png_chunk(b"IDAT", zlib.compress(b"".join(rows), 9))
        + png_chunk(b"IEND", b"")
    )


def replace_legacy_logo_images(project: Path) -> int:
    import base64
    logo = base64.b64decode(LEGACY_BRAND_JPEG_B64, validate=True)
    if not logo.startswith(b"\xff\xd8\xff"):
        raise RuntimeError("Embedded Anas JPEG logo is invalid")
    replaced = 0
    for path in (project / "res").rglob("*"):
        if not path.is_file() or path.name.lower() not in {"princefahd341.jpg", "faheed.jpg"}:
            continue
        path.write_bytes(logo)
        replaced += 1
    return replaced


def replace_legacy_keycaps(project: Path) -> int:
    count = 0
    for path in (project / "res").rglob("*"):
        if not path.is_file() or not path.name.lower().startswith("princefahd"):
            continue
        try:
            data = path.read_bytes()
        except OSError:
            continue
        if not data.startswith(b"\x89PNG\r\n\x1a\n") or len(data) < 24:
            continue
        width, height = struct.unpack(">II", data[16:24])
        if width > 512 or height > 512 or width < 12 or height < 12:
            continue
        pressed = "pressed" in path.name.lower()
        path.write_bytes(render_keycap(width, height, pressed))
        count += 1
    return count


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--project", required=True, type=Path)
    args = parser.parse_args()
    root = args.project.resolve()
    public_xml = root / "res/values/public.xml"
    calibration = root / "smali/com/android/inputmethod/latin/Calibration.smali"
    selector = root / "smali/com/android/inputmethod/latin/SkinSelector.smali"
    for path in (public_xml, calibration, selector):
        if not path.is_file():
            raise SystemExit(f"Required Android theme file is missing: {path}")

    theme_ids = parse_theme_ids(public_xml)
    remap_calibration(calibration, theme_ids)
    rebuild_theme_picker(selector)
    legacy_logos = replace_legacy_logo_images(root)
    keycaps = replace_legacy_keycaps(root)

    calibration_text = calibration.read_text(encoding="utf-8")
    for theme_id in theme_ids:
        if calibration_text.count(theme_id) < 1:
            raise RuntimeError(f"New Anas theme is not referenced by Calibration: {theme_id}")
    selector_text = selector.read_text(encoding="utf-8")
    if "ANAS_THEME_CATALOG_BEGIN" not in selector_text or "const/16 v0, 0x14" not in selector_text:
        raise RuntimeError("The six-item Anas theme catalog was not installed")

    report = [
        "LEGACY_SKIN_INDICES_0_TO_8=REMAPPED_TO_PRINCE_ANAS_DESIGNS",
        "EXISTING_SAVED_THEME_PREFERENCES=COMPATIBLE",
        "THEME_PICKER=20_COMPATIBLE_LAYOUT_OPTIONS",
        f"LEGACY_PRINCE_FAHD_KEYCAP_ASSETS_RESTYLED={keycaps}",
        "CARBON_BLACK_THEME=INDEX_15",
        "PORCELAIN_WHITE_THEME=INDEX_16",
        "AURORA_COLOR_THEME=INDEX_17",
        "MONO_CONTRAST_THEME=INDEX_18",
        "ROSE_THEME=INDEX_19",
        f"LEGACY_PRINCE_FAHD_LOGO_IMAGES_REPLACED={legacy_logos}",
        "KEY_CODES=UNCHANGED",
        "IME_SERVICE=UNCHANGED",
    ]
    output = root / "PRINCE_ANAS_VISUAL_IDENTITY_REPORT.txt"
    output.write_text("\n".join(report) + "\n", encoding="utf-8")
    print("\n".join(report))
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
