"""Hilt texture of Ryujin Jakka (64x64). Usage: cabo.py <output png>.
x 0..10, y 0..56: one face of the grip, 8 px per model unit, top row at model height 7;
x 16..48, y 0..24: bronze of the guard and of the pommel cap."""
import random, sys
from PIL import Image

PURPLE, GOLD, BRONZE = (0x43, 0x29, 0x6B), (0xB9, 0xA3, 0x5A), (0x8E, 0x7B, 0x3E)
PX = 8                 # pixels per model unit
BAND0, PERIOD = 1.375, 1.2  # centre of the lowest band of the model and the distance between bands

def shade(c, k):
    return tuple(max(0, min(255, round(v * k))) for v in c) + (255,)

rng = random.Random(7)
im = Image.new('RGBA', (64, 64), shade(PURPLE, 1))
# Grip: gold diamonds on a purple braid, one centred on every band.
for py in range(64):
    height = 7 - (py + .5) / PX
    off = (height - BAND0 + PERIOD / 2) % PERIOD - PERIOD / 2
    for px in range(10):
        across = abs(px + .5 - 5) / 4.6
        along = abs(off) / (PERIOD * .46)
        if across + along < 1:
            k = 1.12 if off > 0 else .88
            if across + along < .38:
                k *= .74
            c = shade(GOLD, k + rng.uniform(-.05, .05))
        else:
            weave = 1.14 if (px + py) % 4 < 2 else .88
            if across + along < 1.28:
                weave = .66  # shadow of the cord around the opening
            c = shade(PURPLE, weave + rng.uniform(-.05, .05))
        im.putpixel((px, py), c)
# Bronze, brighter on top, with a little grain.
for py in range(24):
    for px in range(16, 48):
        k = 1.12 - .24 * py / 23 + rng.uniform(-.09, .09)
        im.putpixel((px, py), shade(BRONZE, k))
im.save(sys.argv[1])
