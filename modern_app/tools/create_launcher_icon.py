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
    scale=n/48
    rows=[]
    keys=[(10,16,16,22),(18,16,24,22),(26,16,32,22),(34,16,40,22),
          (14,24,20,30),(22,24,28,30),(30,24,36,30)]
    for y in range(n):
        row=bytearray([0])
        for x in range(n):
            xx,yy=(x+.5)/scale,(y+.5)/scale
            if rounded(x+.5,y+.5,n,n*.22):
                t=(x+y)/(2*n)
                color=(int(29+22*t),int(34+8*t),int(82+72*t),255)
                if any(a<=xx<c and b<=yy<d for a,b,c,d in keys):
                    color=(241,220,171,255)
                if 17<=xx<31 and 34<=yy<39:
                    color=(255,255,255,255)
            else:
                color=(0,0,0,0)
            row.extend(color)
        rows.append(bytes(row))
    return (b"\x89PNG\r\n\x1a\n"
      +chunk(b"IHDR",struct.pack(">IIBBBBB",n,n,8,6,0,0,0))
      +chunk(b"IDAT",zlib.compress(b"".join(rows),9))
      +chunk(b"IEND",b""))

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
