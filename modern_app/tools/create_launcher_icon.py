#!/usr/bin/env python3
"""Generate deterministic Prince Anas launcher icons without external packages."""
from pathlib import Path
import argparse
import struct
import zlib

DEFAULT_ROOT = Path(__file__).resolve().parents[1]
SIZES = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}

def chunk(kind, data):
    body = kind + data
    return struct.pack(">I", len(data)) + body + struct.pack(">I", zlib.crc32(body) & 0xffffffff)

def rounded(x, y, n, radius):
    cx = min(max(x, radius), n-radius)
    cy = min(max(y, radius), n-radius)
    return (x-cx)**2 + (y-cy)**2 <= radius**2

def png(n):
    """Draw a distinct Prince Anas monogram: gold A on a midnight-blue keycap."""
    import math
    scale = 4
    side = n * scale
    rows = []
    # Supersampling keeps the diagonal monogram clean at every density.
    for y in range(side):
        row = bytearray([0])
        for x in range(side):
            xx = (x + 0.5) / scale
            yy = (y + 0.5) / scale
            radius = n * 0.20
            cx = min(max(xx, radius), n - radius)
            cy = min(max(yy, radius), n - radius)
            inside = (xx - cx) ** 2 + (yy - cy) ** 2 <= radius ** 2
            if not inside:
                row.extend((0, 0, 0, 0))
                continue
            t = (xx + yy) / (2 * n)
            color = [int(18 + 13 * t), int(23 + 14 * t), int(61 + 39 * t), 255]

            # A geometric capital A built from two thick strokes and a crossbar.
            def near_segment(px, py, ax, ay, bx, by, thickness):
                dx, dy = bx - ax, by - ay
                denom = dx * dx + dy * dy
                u = 0 if denom == 0 else max(0, min(1, ((px-ax)*dx + (py-ay)*dy) / denom))
                qx, qy = ax + u*dx, ay + u*dy
                return (px-qx)**2 + (py-qy)**2 <= thickness**2

            gold = (
                near_segment(xx, yy, n*0.22, n*0.72, n*0.49, n*0.20, n*0.075)
                or near_segment(xx, yy, n*0.49, n*0.20, n*0.78, n*0.72, n*0.075)
                or near_segment(xx, yy, n*0.34, n*0.53, n*0.66, n*0.53, n*0.060)
            )
            if gold:
                color = [244, 218, 164, 255]

            # Three subtle keycaps anchor the mark to the keyboard identity.
            for kx in (0.36, 0.50, 0.64):
                if n*0.80 <= yy <= n*0.86 and abs(xx - n*kx) <= n*0.045:
                    color = [235, 231, 220, 255]
            row.extend(color)
        rows.append(bytes(row))
    raw = b"".join(rows)
    # Downsample by averaging each 4x4 block with alpha-aware RGB values.
    pixels = bytearray()
    for y in range(n):
        for x in range(n):
            block = []
            for sy in range(scale):
                off = (y*scale+sy)*side*4 + x*scale*4
                for sx in range(scale):
                    block.append(raw[off+sx*4:off+sx*4+4])
            alpha = sum(p[3] for p in block) // 16
            if alpha:
                rgb = [sum(p[i] for p in block) // 16 for i in range(3)]
            else:
                rgb = [0, 0, 0]
            pixels.extend((*rgb, alpha))
    scanlines = b"".join(b"\0" + bytes(pixels[y*n*4:(y+1)*n*4]) for y in range(n))
    return (b"\\x89PNG\\r\\n\\x1a\\n"
      + chunk(b"IHDR", struct.pack(">IIBBBBB", n, n, 8, 6, 0, 0, 0))
      + chunk(b"IDAT", zlib.compress(scanlines, 9))
      + chunk(b"IEND", b""))

def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("project", nargs="?", type=Path, default=DEFAULT_ROOT,
                        help="APKTool decoded project (defaults to modern_app)")
    root = parser.parse_args().project.resolve()
    for density,size in SIZES.items():
        path=root/f"res/mipmap-{density}/ic_launcher.png"
        path.parent.mkdir(parents=True,exist_ok=True)
        path.write_bytes(png(size))
        print(path.relative_to(root),size)

if __name__ == "__main__":
    main()
