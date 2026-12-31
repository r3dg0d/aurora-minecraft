#!/usr/bin/env python3
"""Draws AURORA Resource Enhancements from formulas and packs it.

Usage: build_resourcepack.py VERSION OUTPUT_DIR
Every texture is computed here. Nothing is copied from, or traced over, the game's own files.
"""
import json
import math
import pathlib
import random
import struct
import sys
import zipfile
import zlib

ROOT = pathlib.Path(__file__).resolve().parent.parent
STAMP = (2026, 1, 1, 0, 0, 0)  # reproducible archives


def png(w, h, pixel):
    rows = b"".join(b"\0" + b"".join(bytes(max(0, min(255, round(c * 255))) for c in pixel(x, y)) for x in range(w)) for y in range(h))
    chunk = lambda kind, data: struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data))
    return b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)) + chunk(b"IDAT", zlib.compress(rows, 9)) + chunk(b"IEND", b"")


def smooth(a, b, x):
    t = max(0.0, min(1.0, (x - a) / (b - a)))
    return t * t * (3 - 2 * t)


class Noise:
    """Value noise that repeats every `period` cells."""

    def __init__(self, seed, period):
        r = random.Random(seed)
        self.n = period
        self.v = [[r.random() for _ in range(period)] for _ in range(period)]

    def __call__(self, x, y):
        n, xi, yi = self.n, math.floor(x), math.floor(y)
        fx, fy = smooth(0, 1, x - xi), smooth(0, 1, y - yi)
        g = lambda i, j: self.v[(yi + j) % n][(xi + i) % n]
        return (g(0, 0) * (1 - fx) + g(1, 0) * fx) * (1 - fy) + (g(0, 1) * (1 - fx) + g(1, 1) * fx) * fy


def rain():
    """Fine, almost colourless streaks. The strip repeats vertically."""
    r = random.Random(7)
    img = [[0.0] * 64 for _ in range(256)]
    for _ in range(34):
        x, top, length, power = r.randrange(64), r.randrange(256), r.randrange(16, 46), 0.18 + 0.42 * r.random() ** 2
        for i in range(length):
            y = (top + i) % 256
            img[y][x] = max(img[y][x], power * (i / length) ** 1.3)
    return png(64, 256, lambda x, y: (0.80, 0.88, 0.97, img[y][x]))


def snow():
    r = random.Random(11)
    img = [[0.0] * 64 for _ in range(256)]
    for _ in range(105):
        x, y, big = r.randrange(64), r.randrange(256), r.random()
        a = 0.45 + 0.5 * r.random()
        for dx, dy, k in ((0, 0, 1.0), (1, 0, 1.0), (0, 1, 1.0), (1, 1, 1.0)) if big > 0.62 else ((0, 0, 1.0),):
            img[(y + dy) % 256][(x + dx) % 64] = max(img[(y + dy) % 256][(x + dx) % 64], a * k)
        if big > 0.86:
            for dx, dy in ((-1, 0), (-1, 1), (2, 0), (2, 1), (0, -1), (1, -1), (0, 2), (1, 2)):
                img[(y + dy) % 256][(x + dx) % 64] = max(img[(y + dy) % 256][(x + dx) % 64], a * 0.4)
    return png(64, 256, lambda x, y: (0.97, 0.985, 1.0, img[y][x]))


def sun():
    def pixel(x, y):
        px, py = abs(x + 0.5 - 32), abs(y + 0.5 - 32)
        box, r = max(px, py), math.hypot(px, py)
        if box < 8:
            t = 1 - box / 8
            return 1.0, 0.95 + 0.05 * t, 0.80 + 0.18 * t, 1.0
        glow = 0.42 * max(0.0, 1 - (r - 6) / 25) ** 2.4
        return glow * 1.0, glow * 0.80, glow * 0.52, 1.0
    return png(64, 64, pixel)


CRATERS = [(3, 4, 2.3), (10, 3, 1.4), (11, 10, 2.6), (5, 11, 1.7), (7, 7, 1.1), (13, 6, 0.9), (2, 9, 0.8)]


def moon(phase):
    """phase 0 is full; the shadow then crosses the square face from one side to the other."""
    grain = Noise(3, 16)

    def pixel(x, y):
        px, py = x - 24, y - 24
        r = math.hypot(x + 0.5 - 32, y + 0.5 - 32)
        lit = (1.0 - abs(phase - 4) / 4.0) if phase else 0.0  # share of the face in shadow
        glow = 0.20 * (1 - lit) * max(0.0, 1 - (r - 7) / 23) ** 2.2
        if not (0 <= px < 16 and 0 <= py < 16):
            return glow * 0.70, glow * 0.82, glow, 1.0
        edge = lit * 16
        dark = (px + 0.5) < edge if phase <= 4 else (15.5 - px) < edge
        shade = 0.90 + 0.10 * grain(px * 0.9, py * 0.9)
        for cx, cy, cr in CRATERS:
            d = math.hypot(px - cx, py - cy)
            shade *= 0.80 if d < cr else 1.06 if d < cr + 0.9 and px + py > cx + cy else 1.0
        shade = min(1.0, shade) * (0.045 if dark else 1.0)
        return shade * 0.93, shade * 0.96, shade, 1.0
    return png(64, 64, pixel)


def clouds():
    """Broad drifting banks with ragged edges; repeats in both directions."""
    a, b, c = Noise(21, 8), Noise(22, 16), Noise(23, 64)
    f = lambda x, y: a(x / 32, y / 32) * 0.55 + b(x / 16, y / 16) * 0.30 + c(x / 4, y / 4) * 0.15
    return png(256, 256, lambda x, y: (1, 1, 1, 1.0 if f(x, y) > 0.575 else 0.0))


def end_sky():
    a, b = Noise(31, 4), Noise(32, 8)
    r = random.Random(33)
    stars = {(r.randrange(128), r.randrange(128)): r.random() for _ in range(230)}

    def pixel(x, y):
        n = a(x / 32, y / 32) * 0.6 + b(x / 16, y / 16) * 0.4
        cloud = smooth(0.42, 0.85, n)
        s = stars.get((x, y), 0.0) ** 3
        return 0.10 + 0.20 * cloud + 0.7 * s, 0.10 + 0.12 * cloud + 0.7 * s, 0.17 + 0.30 * cloud + 0.8 * s, 1.0
    return png(128, 128, pixel)


SPLASH = [["........", "........", "........", "...#....", "........", "........", "........", "........"],
          ["........", "........", "...#....", "........", "....#...", "........", "........", "........"],
          ["........", "..#.....", "........", ".....#..", "........", "...#....", "........", "........"],
          ["........", "......#.", "........", ".#......", "........", "........", "....#...", "........"]]


def splash(i):
    return png(8, 8, lambda x, y: (0.82, 0.90, 0.98, 0.62 if SPLASH[i][y][x] == "#" else 0.0))


def files():
    base = "assets/minecraft/textures/"
    out = {base + "environment/rain.png": rain(), base + "environment/snow.png": snow(), base + "environment/clouds.png": clouds(),
           base + "environment/end_sky.png": end_sky(), base + "environment/celestial/sun.png": sun()}
    names = ["full_moon", "waning_gibbous", "third_quarter", "waning_crescent", "new_moon", "waxing_crescent", "first_quarter", "waxing_gibbous"]
    for i, name in enumerate(names):
        out[f"{base}environment/celestial/moon/{name}.png"] = moon(i)
    for i in range(4):
        out[f"{base}particle/splash_{i}.png"] = splash(i)
    meta = {"pack": {"description": "Sky, weather and light for AURORA", "min_format": 84, "max_format": 104}}
    out["pack.mcmeta"] = (json.dumps(meta, indent=2) + "\n").encode()
    icon = ROOT / "src/main/resources/assets/aurora/icon.png"
    out["pack.png"] = icon.read_bytes()
    out["LICENSE.txt"] = (ROOT / "resourcepack/LICENSE.txt").read_bytes()
    return out


if __name__ == "__main__":
    version, target = sys.argv[1], pathlib.Path(sys.argv[2])
    target.mkdir(parents=True, exist_ok=True)
    path = target / f"aurora-resource-enhancements-{version}.zip"
    with zipfile.ZipFile(path, "w", zipfile.ZIP_DEFLATED) as z:
        for name, data in sorted(files().items()):
            info = zipfile.ZipInfo(name, STAMP)
            info.compress_type = zipfile.ZIP_DEFLATED
            info.external_attr = 0o644 << 16
            z.writestr(info, data)
    print(path.name)
