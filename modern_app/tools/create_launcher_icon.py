#!/usr/bin/env python3
"""Generate unified Prince Anas Keyboard launcher icons (golden 'A' on deep navy).

Uses pure Python stdlib with 4x supersampled anti-aliasing so the icons render
crisply on all Android densities (mdpi..xxxhdpi) and stay visually identical
to the in-app PrinceAnasIcon mark.
"""
from __future__ import annotations

import argparse
import math
import struct
import zlib
from pathlib import Path

DEFAULT_ROOT = Path(__file__).resolve().parents[1]
SIZES = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
SUPERSAMPLE = 4


def _png_chunk(kind: bytes, data: bytes) -> bytes:
    body = kind + data
    return (
        struct.pack(">I", len(data))
        + body
        + struct.pack(">I", zlib.crc32(body) & 0xFFFFFFFF)
    )


def _clamp(v: float, lo: float = 0.0, hi: float = 1.0) -> float:
    return lo if v < lo else (hi if v > hi else v)


def _lerp(a: float, b: float, t: float) -> float:
    return a + (b - a) * t


def _mix_rgba(
    c1: tuple[float, float, float, float],
    c2: tuple[float, float, float, float],
    t: float,
) -> tuple[float, float, float, float]:
    t = _clamp(t)
    return (
        _lerp(c1[0], c2[0], t),
        _lerp(c1[1], c2[1], t),
        _lerp(c1[2], c2[2], t),
        _lerp(c1[3], c2[3], t),
    )


def _rounded_rect_sdf(x: float, y: float, cx: float, cy: float, hw: float, hh: float, r: float) -> float:
    dx = abs(x - cx) - (hw - r)
    dy = abs(y - cy) - (hh - r)
    return math.hypot(max(dx, 0.0), max(dy, 0.0)) + min(max(dx, dy), 0.0) - r


def _segment_dist(px: float, py: float, ax: float, ay: float, bx: float, by: float) -> float:
    abx, aby = bx - ax, by - ay
    denom = abx * abx + aby * aby
    if denom == 0:
        return math.hypot(px - ax, py - ay)
    t = _clamp(((px - ax) * abx + (py - ay) * aby) / denom)
    return math.hypot(px - (ax + t * abx), py - (ay + t * aby))


def _point_in_round_shape(u: float, v: float, circular: bool) -> float:
    """Return signed distance (<=0 inside) in normalized 0..48 coordinate space."""
    if circular:
        return math.hypot(u - 24.0, v - 24.0) - 23.0
    return _rounded_rect_sdf(u, v, 24.0, 24.0, 23.2, 23.2, 10.6)


def _sample_icon(u: float, v: float, circular: bool) -> tuple[float, float, float, float]:
    """Sample RGBA in 0..255 for normalized coordinate (u, v) in [0, 48]."""
    outer_sd = _point_in_round_shape(u, v, circular)
    if outer_sd > 0.0:
        return (0.0, 0.0, 0.0, 0.0)

    # Rich deep navy diagonal gradient (#0F1533 -> #1B2352 -> #252E69)
    t = _clamp((u * 0.6 + v * 0.9) / 72.0)
    bg = _mix_rgba((15.0, 21.0, 51.0, 255.0), (35.0, 44.0, 102.0, 255.0), t)

    # Subtle radial warm highlight behind the golden 'A'
    glow_d = math.hypot(u - 24.0, v - 21.5)
    glow = max(0.0, 1.0 - glow_d / 18.0) ** 2 * 0.14
    color = _mix_rgba(bg, (232.0, 201.0, 127.0, 255.0), glow)

    # Refined gold border rim inside the badge
    border_d = abs(outer_sd + 1.15)
    if border_d < 0.55:
        color = _mix_rgba(color, (217.0, 181.0, 102.0, 255.0), 0.42 * (1.0 - border_d / 0.55))

    # Minimal gold gradient for the sculpted 'A' monogram + spacebar accent
    gold_t = _clamp((v - 9.0) / 26.0)
    gold = _mix_rgba((247.0, 232.0, 184.0, 255.0), (199.0, 154.0, 62.0, 255.0), gold_t)

    # Subtle crown diamond above the 'A' apex
    diamond_d = abs(u - 24.0) * 1.15 + abs(v - 9.0) * 0.95 - 1.55
    # Primary sculpted 'A' legs & crossbar in normalized 48x48 space
    left_leg = _segment_dist(u, v, 24.0, 12.2, 13.8, 34.4) - 2.15
    right_leg = _segment_dist(u, v, 24.0, 12.2, 34.2, 34.4) - 2.15
    crossbar = _segment_dist(u, v, 17.6, 26.6, 30.4, 26.6) - 1.55
    left_serif = _segment_dist(u, v, 11.4, 34.6, 16.4, 34.6) - 1.1
    right_serif = _segment_dist(u, v, 31.6, 34.6, 36.6, 34.6) - 1.1
    # Minimal keyboard spacebar accent bar below the monogram
    spacebar = _rounded_rect_sdf(u, v, 24.0, 39.4, 7.6, 1.15, 1.15)

    glyph_sd = min(diamond_d, left_leg, right_leg, crossbar, left_serif, right_serif)
    if glyph_sd <= 0.0:
        color = gold
    elif spacebar <= 0.0:
        color = _mix_rgba(gold, (255.0, 250.0, 235.0, 255.0), 0.35)

    return color


def render_png(size: int, circular: bool = False) -> bytes:
    rows: list[bytes] = []
    ss = SUPERSAMPLE
    inv_ss2 = 1.0 / (ss * ss)

    for y in range(size):
        row = bytearray([0])
        for x in range(size):
            r_acc = g_acc = b_acc = a_acc = 0.0
            for sy in range(ss):
                v = ((y + (sy + 0.5) / ss) / size) * 48.0
                for sx in range(ss):
                    u = ((x + (sx + 0.5) / ss) / size) * 48.0
                    cr, cg, cb, ca = _sample_icon(u, v, circular)
                    if ca > 0.0:
                        r_acc += cr
                        g_acc += cg
                        b_acc += cb
                        a_acc += ca
            if a_acc <= 0.0:
                row.extend((0, 0, 0, 0))
            else:
                alpha_factor = 1.0 / (a_acc / 255.0)
                rr = int(_clamp(r_acc * alpha_factor / 255.0) * 255.0 + 0.5)
                gg = int(_clamp(g_acc * alpha_factor / 255.0) * 255.0 + 0.5)
                bb = int(_clamp(b_acc * alpha_factor / 255.0) * 255.0 + 0.5)
                aa = int(_clamp(a_acc * inv_ss2 / 255.0) * 255.0 + 0.5)
                row.extend((rr, gg, bb, aa))
        rows.append(bytes(row))

    ihdr = struct.pack(">IIBBBBB", size, size, 8, 6, 0, 0, 0)
    return (
        b"\x89PNG\r\n\x1a\n"
        + _png_chunk(b"IHDR", ihdr)
        + _png_chunk(b"IDAT", zlib.compress(b"".join(rows), 9))
        + _png_chunk(b"IEND", b"")
    )


def png(size: int) -> bytes:
    """Backward-compatible square PNG API used by redesign_legacy_ui.py."""
    return render_png(size, circular=False)


ADAPTIVE_BG_XML = """<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">
    <gradient
        android:type="linear"
        android:angle="315"
        android:startColor="#0F1533"
        android:centerColor="#19214D"
        android:endColor="#252E69" />
</shape>
"""

ADAPTIVE_FG_XML = """<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp"
    android:height="108dp"
    android:viewportWidth="108"
    android:viewportHeight="108">
    <!-- Subtle inner gold emblem matching create_launcher_icon.py PNGs -->
    <path
        android:fillColor="#F3E2B3"
        android:pathData="M54,24 L57.2,27.6 L54,31.2 L50.8,27.6 Z" />
    <path
        android:strokeColor="#DFBA68"
        android:strokeWidth="5.4"
        android:strokeLineCap="round"
        android:strokeLineJoin="round"
        android:pathData="M54,33.5 L36.5,72.5 M54,33.5 L71.5,72.5 M42.8,59 L65.2,59 M32.5,72.8 L40.8,72.8 M67.2,72.8 L75.5,72.8" />
    <path
        android:fillColor="#F3E2B3"
        android:pathData="M41.5,79.5 L66.5,79.5 A2.1,2.1 0 0 1 66.5,83.7 L41.5,83.7 A2.1,2.1 0 0 1 41.5,79.5 Z" />
</vector>
"""

ADAPTIVE_LAUNCHER_XML = """<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/ic_launcher_prince_anas_bg" />
    <foreground android:drawable="@drawable/ic_launcher_prince_anas_fg" />
</adaptive-icon>
"""


def write_adaptive_icons(root: Path) -> None:
    """Replace any legacy adaptive icon XMLs so Android 8+ shows the golden 'A'."""
    anydpi_dir = root / "res/mipmap-anydpi-v26"
    if not anydpi_dir.is_dir():
        return
    has_adaptive = any(
        (anydpi_dir / name).is_file()
        for name in ("ic_launcher.xml", "ic_launcher_round.xml")
    )
    if not has_adaptive:
        return

    drawable_dir = root / "res/drawable"
    drawable_dir.mkdir(parents=True, exist_ok=True)
    bg_path = drawable_dir / "ic_launcher_prince_anas_bg.xml"
    fg_path = drawable_dir / "ic_launcher_prince_anas_fg.xml"
    bg_path.write_text(ADAPTIVE_BG_XML, encoding="utf-8")
    fg_path.write_text(ADAPTIVE_FG_XML, encoding="utf-8")
    print(bg_path.relative_to(root))
    print(fg_path.relative_to(root))

    for xml_name in ("ic_launcher.xml", "ic_launcher_round.xml"):
        target = anydpi_dir / xml_name
        if target.is_file():
            target.write_text(ADAPTIVE_LAUNCHER_XML, encoding="utf-8")
            print(target.relative_to(root))


def main() -> int:
    parser = argparse.ArgumentParser(description="Generate Prince Anas Keyboard launcher icons.")
    parser.add_argument(
        "project",
        nargs="?",
        type=Path,
        default=DEFAULT_ROOT,
        help="APKTool decoded project directory (defaults to modern_app)",
    )
    parser.add_argument(
        "--with-brand-logo",
        action="store_true",
        help="Also emit a 256px unified brand mark at res/drawable/prince_anas_logo.png",
    )
    args = parser.parse_args()
    root = args.project.resolve()

    for density, size in SIZES.items():
        mip_dir = root / f"res/mipmap-{density}"
        mip_dir.mkdir(parents=True, exist_ok=True)
        square_path = mip_dir / "ic_launcher.png"
        square_path.write_bytes(render_png(size, circular=False))
        round_path = mip_dir / "ic_launcher_round.png"
        round_path.write_bytes(render_png(size, circular=True))
        print(f"{square_path.relative_to(root)} ({size}x{size})")
        print(f"{round_path.relative_to(root)} ({size}x{size})")

    write_adaptive_icons(root)

    if args.with_brand_logo:
        logo_path = root / "res/drawable/prince_anas_logo.png"
        logo_path.parent.mkdir(parents=True, exist_ok=True)
        logo_path.write_bytes(render_png(256, circular=False))
        print(f"{logo_path.relative_to(root)} (256x256)")

    return 0


if __name__ == "__main__":
    raise SystemExit(main())
