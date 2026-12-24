#!/usr/bin/env python3
"""Mirror of the inner world of Senbonzakura (B4): paints the still water, sixteen by sixteen, in eight slow frames that repeat without a seam."""
import math
from pathlib import Path
from PIL import Image

OUT = Path(__file__).resolve().parents[3] / "src/main/resources/assets/bleachmod/textures/block/inner_mirror.png"
FRAMES, SIZE, DEEP, LIGHT, ALPHA = 8, 16, (42, 33, 80), (98, 84, 150), 132 # DEEP is the #2A2150 of the design


def main():
    img = Image.new("RGBA", (SIZE, SIZE * FRAMES)); k = 2 * math.pi / SIZE
    for f in range(FRAMES):
        t = 2 * math.pi * f / FRAMES
        for y in range(SIZE):
            for x in range(SIZE):
                # Whole waves only: each side of the tile meets the opposite one.
                w = math.sin(k * (x + 2 * y) + t) + math.sin(k * (2 * x - y) - t) + .6 * math.sin(k * 3 * y + t); a = max(0, min(1, (w - .9) / 3.4)) * .55
                img.putpixel((x, y + f * SIZE), tuple(round(DEEP[i] + (LIGHT[i] - DEEP[i]) * a) for i in range(3)) + (round(ALPHA + 22 * a),))
    OUT.parent.mkdir(parents=True, exist_ok=True); img.save(OUT, optimize=True); print(OUT.name, img.size)


if __name__ == "__main__": main()
