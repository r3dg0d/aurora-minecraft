#!/usr/bin/env python3
"""Draws AURORA's ambient particle textures from formulas. Output: src/main/resources/assets/aurora/textures/particle."""
import math
import pathlib
import struct
import zlib

OUT = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/assets/aurora/textures/particle"


def png(name, size, pixel):
    rows = b"".join(b"\0" + b"".join(bytes(max(0, min(255, round(c * 255))) for c in pixel(x, y)) for x in range(size)) for y in range(size))
    chunk = lambda kind, data: struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))
    head = struct.pack(">IIBBBBB", size, size, 8, 6, 0, 0, 0)
    (OUT / f"{name}.png").write_bytes(b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", head) + chunk(b"IDAT", zlib.compress(rows, 9)) + chunk(b"IEND", b""))


def radius(x, y, size):
    return math.hypot(x + 0.5 - size / 2, y + 0.5 - size / 2) / (size / 2)


def ripple(x, y):
    r = radius(x, y, 32)
    ring = max(0.0, 1 - abs(r - 0.84) / 0.14)
    inner = max(0.0, 1 - abs(r - 0.48) / 0.10) * 0.45
    return 1, 1, 1, max(ring, inner)


def glow(x, y):
    r = radius(x, y, 16)
    core = 1.0 if r < 0.30 else 0.0
    return 1, 1, 1, max(core, 0.55 * max(0.0, 1 - r) ** 1.6)


def mist(x, y):
    r = radius(x, y, 64)
    wobble = 0.12 * math.sin(math.atan2(y - 32, x - 32) * 3 + 1) + 0.07 * math.sin(math.atan2(y - 32, x - 32) * 5)
    t = max(0.0, 1 - r / (0.86 + wobble))
    return 1, 1, 1, t * t * (3 - 2 * t)


def mote(x, y):
    return 1, 1, 1, 1.0 if 3 <= x <= 4 and 3 <= y <= 4 else 0.0


LEAVES = [
    ["........", "...##...", "..#o##..", ".##o###.", ".###o##.", "..##o#..", "...#o...", "....o..."],
    ["........", ".##.....", ".#o##...", "..#o##..", "..##o##.", "...##o#.", ".....o..", "........"],
    ["........", "..##....", ".#o#.##.", "..#oo##.", ".##oo#..", ".#.o#...", "...o....", "........"],
]


def leaf(shape):
    def pixel(x, y):
        c = LEAVES[shape][y][x]
        shade = 0.72 if c == "o" else 0.86 + 0.14 * ((x * 5 + y * 3) % 4) / 3
        return shade, shade, shade, 0.0 if c == "." else 1.0
    return pixel


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    png("ripple", 32, ripple)
    png("glow", 16, glow)
    png("mist", 64, mist)
    png("mote", 8, mote)
    for i in range(3):
        png(f"leaf_{i}", 8, leaf(i))
