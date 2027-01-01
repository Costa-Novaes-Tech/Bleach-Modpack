"""Icons of the four sealed Ryujin Jakka techniques. Usage: icones.py <output dir>. No orange, red or flame."""
import math, os, sys
from PIL import Image

OUT = sys.argv[1]
os.makedirs(OUT, exist_ok=True)

def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)

K, W, P, S, D = map(rgb, ('171310', 'F6F2EA', 'D9CDB6', 'A8957A', '4A4238'))
E1, E2, E3 = map(rgb, ('E4DDD0', 'BDB4A6', '7E766C'))
SK, SD, PU, GO = map(rgb, ('E0B896', 'B98A68', '43296B', 'B9A35A'))

def out(d, name):
    """Saves the drawing with a one pixel dark outline around it."""
    im = Image.new('RGBA', (18, 18))
    q = dict(d)
    for x, y in d:
        for a in (-1, 0, 1):
            for b in (-1, 0, 1):
                if (x + a, y + b) not in d:
                    q[(x + a, y + b)] = K
    for (x, y), c in q.items():
        if 0 <= x < 18 and 0 <= y < 18:
            im.putpixel((x, y), c)
    im.save(os.path.join(OUT, name + '.png'))

def rows(art, colours, ox=0, oy=0):
    return {(x + ox, y + oy): colours[c] for y, r in enumerate(art) for x, c in enumerate(r) if c in colours}

HAND = {'s': SK, 'd': SD, 'k': K}

# 1: the blade upright, one cut, the ground thrown up on both sides.
d = rows([
    ".......w..........",
    "......wwp.........",
    "......wwp.........",
    "......wwp.........",
    "......wwp.........",
    "......wwp.........",
    "......wwp.........",
    "......wwp.........",
    "......wwp.........",
    "......wwp.........",
    ], {'w': W, 'p': P}, 1, 1)
d.update(rows(["ggggg", ".uuu.", ".uvu.", ".uuu."], {'g': GO, 'u': PU, 'v': GO}, 6, 11))
d.update(rows([
    "a...",
    "ab..",
    ".ab.",
    ".abc",
    "aabc",
    "abbc",
    ], {'a': E1, 'b': E2, 'c': E3}, 1, 10))
d.update(rows([
    "...a",
    "..ba",
    ".ba.",
    "cba.",
    "cbaa",
    "cbba",
    ], {'a': E1, 'b': E2, 'c': E3}, 13, 10))
for x, y in ((2, 7), (15, 6), (4, 9), (13, 8)):
    d[(x, y)] = E2
out(d, 'sealed_cut')

# 2: an open fan of loose, broken strokes swept from the hilt, rising to the right.
d = {}
for radius, colour, cut in ((6.0, S, ()), (9.5, P, (52, 66)), (13.0, W, (24, 38))):
    for deg in range(6, 87):
        if cut and cut[0] < deg < cut[1]:
            continue
        x = round(2 + radius * math.cos(math.radians(deg)))
        y = round(15 - radius * math.sin(math.radians(deg)))
        d[(x, y)] = colour
# The outer strokes carry a thicker belly, as a dry brush does.
for radius, colour, lo, hi in ((12.2, P, 44, 78), (8.8, S, 10, 40)):
    for deg in range(lo, hi):
        d[(round(2 + radius * math.cos(math.radians(deg))), round(15 - radius * math.sin(math.radians(deg))))] = colour
for x, y in ((2, 15), (1, 16)):
    d[(x, y)] = PU
for x, y in ((2, 13), (3, 14), (4, 15)):
    d[(x, y)] = GO
out(d, 'sealed_sweep')

# 3: one closed fist seen from the front, the straight lines of the blow around it.
d = rows([
    "ss.ss.ss.ss",
    "sskssksskss",
    "sskssksskss",
    "ddkddkddkdd",
    "kkkkkkkksss",
    "ssssssssksd",
    "dsssssssksd",
    ".kkkkkkkssd",
    "...dddddd..",
    ], HAND, 3, 4)
d.update(rows(["uvuvuv", "vuvuvu"], {'u': PU, 'v': GO}, 6, 14))
for x, y in ((2, 2), (1, 1), (14, 2), (15, 1), (16, 8), (17, 8), (1, 8), (0, 8), (15, 14), (16, 15), (2, 14), (1, 15), (8, 1), (8, 0)):
    d[(x, y)] = W
out(d, 'ikkotsu')

# 4: two closed fists, one above the other, and the cracks they open.
FIST = [
    "ss.ss.ss",
    "sskssksd",
    "ddkddkdd",
    "kkkkkkss",
    "ssssssks",
    ".ddddddd",
    ]
d = rows(FIST, HAND, 2, 1)
d.update(rows(FIST, HAND, 2, 11))
for oy in (3, 13):
    d.update(rows(["u", "v", "u"], {'u': PU, 'v': GO}, 1, oy))
for x, y in ((10, 8), (11, 8), (12, 7), (13, 6), (13, 5), (14, 4), (15, 3), (15, 2), (16, 1), (14, 6), (15, 6), (16, 7),
             (12, 9), (13, 9), (14, 10), (14, 11), (15, 12), (16, 13), (15, 13), (13, 12), (13, 13), (12, 15), (15, 15)):
    d[(x, y)] = W
out(d, 'sokotsu')
