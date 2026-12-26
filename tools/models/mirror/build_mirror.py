#!/usr/bin/env python3
"""Inner world of Senbonzakura (B4): paints the still water, the blade, the moon and the petal. All of it drawn here, nothing copied."""
import json
import math
import random
from pathlib import Path
from PIL import Image

ASSETS = Path(__file__).resolve().parents[3] / "src/main/resources/assets/bleachmod/textures"
FRAMES, SIZE, DEEP, LIGHT, ALPHA = 8, 16, (42, 33, 80), (98, 84, 150), 132 # DEEP is the #2A2150 of the design
# The blade, in blocks; the same numbers as MirrorBlade.java. Its back is towards the avenue, on +x, and its edge away from it.
HIGH, WIDE, POINT, BEND, DENSITY, LEFT = 18, 2.4, 13.4, .9, 16, -1.5


def water(size, name):
    img = Image.new("RGBA", (size, size * FRAMES)); k = 2 * math.pi / size
    for f in range(FRAMES):
        t = 2 * math.pi * f / FRAMES
        for y in range(size):
            for x in range(size):
                # Whole waves only: each side of the tile meets the opposite one.
                w = math.sin(k * (x + 2 * y) + t) + math.sin(k * (2 * x - y) - t) + .6 * math.sin(k * 3 * y + t); a = max(0, min(1, (w - .9) / 3.4)) * .55
                img.putpixel((x, y + f * size), tuple(round(DEEP[i] + (LIGHT[i] - DEEP[i]) * a) for i in range(3)) + (round(ALPHA + 22 * a),))
    img.save(ASSETS / f"block/{name}.png", optimize=True)


def edge(h):
    u = max(0, (h - POINT) / (HIGH - POINT)); return -WIDE / 2 + WIDE * u ** 1.9 + bend(h)


def bend(h): return BEND * (h / HIGH) ** 3


def blade():
    """Steel: a pale band along the edge, a dark body with the ridge, and long quiet scratches. The outline is cut by the mesh, not here."""
    w, h = 64, HIGH * DENSITY; img = Image.new("RGBA", (w, h)); r = random.Random(5); grain = [r.uniform(-7, 7) for _ in range(w)]
    for py in range(h):
        y = (h - py - .5) / DENSITY; wave = .03 * math.sin(y * 1.3)
        for px in range(w):
            x = LEFT + (px + .5) / DENSITY; near = x - edge(y); back = WIDE / 2 + bend(y) - x
            if near < .07: c = (255, 236, 252)
            elif near < .62 + wave: c = (240, 236, 250)
            elif near < .70 + wave: c = (208, 208, 236)
            elif back > 1.02: c = (160, 168, 206)
            elif back > .95: c = (205, 209, 236)
            else: c = (122, 130, 176)
            g = grain[(px + int(bend(y) * -DENSITY)) % w] if near >= .62 + wave else 0; img.putpixel((px, py), tuple(max(0, min(255, round(v + g))) for v in c) + (255,))
    for x in range(60, 64):
        for y in range(4): img.putpixel((x, y), (255, 255, 255, 255)) # plain white, for what has only colour
    img.save(ASSETS / "entity/inner_blade.png", optimize=True)


def blossom():
    """Short strokes of four pinks, whole: no hole and no green."""
    n = 16; img = Image.new("RGBA", (n, n)); r = random.Random(21); pinks = [(236, 166, 202), (224, 144, 186), (248, 194, 219), (202, 118, 162), (255, 218, 234)]
    for y in range(n):
        x = 0
        while x < n:
            c = pinks[r.choices(range(5), (8, 7, 5, 4, 2))[0]]; long = r.randint(1, 4)
            for k in range(x, min(n, x + long)): v = r.randint(-5, 5); img.putpixel((k, y), tuple(max(0, min(255, i + v)) for i in c) + (255,))
            x += long
    img.save(ASSETS / "block/inner_blossom.png", optimize=True)


def moon():
    n = 20; img = Image.new("RGBA", (n, n)); seas = [(6, 5, 3, 3), (12, 4, 2, 3), (13, 10, 3, 3), (4, 12, 3, 4), (9, 9, 2, 2)]
    for y in range(n):
        for x in range(n):
            if math.hypot(x + .5 - n / 2, y + .5 - n / 2) > n / 2: continue
            img.putpixel((x, y), ((246, 227, 232) if any(a <= x < a + w and b <= y < b + h for a, b, w, h in seas) else (255, 243, 240)) + (255,))
    (ASSETS / "environment").mkdir(exist_ok=True); img.save(ASSETS / "environment/inner_moon.png", optimize=True)


def petal():
    rows = ["..PP....", ".PLLP.P.", "PLLLLPLP", "PLLLLLLP", "PMLLLLP.", ".PMLLP..", "..PMP...", "...P...."]; colours = {"P": (238, 158, 196), "L": (255, 214, 232), "M": (222, 128, 176)}
    img = Image.new("RGBA", (8, 8))
    for y, row in enumerate(rows):
        for x, k in enumerate(row):
            if k in colours: img.putpixel((x, y), colours[k] + (255,))
    img.save(ASSETS / "entity/inner_petal.png", optimize=True)


def main():
    water(SIZE, "inner_mirror"); water(SIZE * 2, "inner_mirror_tile"); blossom(); blade(); moon(); petal()
    (ASSETS / "block/inner_mirror_tile.png.mcmeta").write_text((ASSETS / "block/inner_mirror.png.mcmeta").read_text())


if __name__ == "__main__": main()
