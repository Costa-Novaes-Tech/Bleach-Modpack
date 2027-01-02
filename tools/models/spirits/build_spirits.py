#!/usr/bin/env python3
"""Zanpakuto spirits (B4): paints the two textures and writes SpiritGeometry.java from one list of boxes.

Everything is drawn from scratch by this script. Run it from anywhere: python3 tools/models/spirits/build_spirits.py
Space: the one of Minecraft's player model, in pixels: y grows downwards, -z is the front, the feet are at y = 24.
"""
import math, random
from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parents[3]
TEXTURES = ROOT / "src/main/resources/assets/bleachmod/textures/entity/spirit"
JAVA = ROOT / "src/main/java/com/bleachmod/client/spirit/SpiritGeometry.java"
SHEET = (128, 64)


def rgb(h): return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))
def mix(a, b, t): return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


# Ramps: shadow, base, light. The bases are the palette of the approved design.
RAMP = {k: [rgb(c) for c in v.split()] for k, v in {
    "purple": "3c1d5e 6b3a98 8a55bb", "armor": "430d18 8e2430 b83c46", "gold": "8a5f1e e9c766 fff0ae", "mask": "701522 b3283a d9505a",
    "black": "0c090f 17121c 2e2636", "hair_s": "1c1220 2f2033 5a4260", "white": "a9a3ba f1eef8 ffffff", "pink": "c97a9c e9a9c4 f7cadb",
    "steel": "8d93a6 cfd4e0 ffffff", "crimson": "6a0a1c b0162f cf2c44", "ink": "0a070b 120c14 281d2c", "porcelain": "c9b7aa efe6dc fffaf3",
    "joint": "5f4f4c 8e7a76 ab9893", "hair_b": "0f0b18 1f1830 7466a6", "lilac": "6f6c9c a3a0cc d4d2ee", "lip": "b9807a dba6a0 f2cdc6", "slate": "2f3450 565d82 8a92b8", "brass": "8f6a28 d8ae52 ffe3a0", "stitch": "cfc0b6 f4e9e2 ffffff", "thread": "b30d30 e3143f ff8fa5",
}.items()}


def tone(name, t):
    """t: 0 shadow, .5 base, 1 light."""
    a, b, c = RAMP[name]; t = max(0, min(1, t))
    return mix(a, b, t * 2) if t < .5 else mix(b, c, t * 2 - 1)


class Face:
    """One side of a box while it is painted. x, y from its top left corner."""
    def __init__(self, side, w, h, seed): self.side, self.w, self.h, self.px = side, w, h, {}; self.r = random.Random(seed)
    def put(self, x, y, c, a=255):
        if 0 <= x < self.w and 0 <= y < self.h: self.px[x, y] = tuple(int(round(max(0, min(255, v)))) for v in c) + (a,)
    def cut(self, x, y): self.px[x, y] = (0, 0, 0, 0)
    @property
    def wall(self): return self.side not in ("top", "bottom")


def flat(ramp, lo=.38, hi=.62, noise=.05):
    def paint(f):
        for y in range(f.h):
            for x in range(f.w):
                t = hi + (lo - hi) * (y / max(1, f.h - 1)) if f.wall else hi if f.side == "top" else lo * .6
                f.put(x, y, tone(ramp, t + f.r.uniform(-noise, noise)))
    return paint


def cloth(ramp, folds=3, lo=.30, hi=.60):
    """Vertical folds that get deeper towards the hem."""
    def paint(f):
        for y in range(f.h):
            for x in range(f.w):
                k = y / max(1, f.h - 1)
                fold = (0, -.16, .06)[x % folds] if folds == 3 else (0, -.1, .08, -.17)[x % 4]
                t = hi + (lo - hi) * k + fold * (.35 + .65 * k) if f.wall else .55 if f.side == "top" else .08
                f.put(x, y, tone(ramp, t + f.r.uniform(-.025, .025)))
    return paint


def strands(ramp, tip=False):
    """Hair: long streaks, a sheen band, and an uneven end when it is a tip."""
    def paint(f):
        lanes = [f.r.choice((.22, .34, .46, .62)) for _ in range(f.w)]
        for i in range(1, f.w):
            if lanes[i] == lanes[i - 1]: lanes[i] = lanes[i] + .16 if lanes[i] < .4 else lanes[i] - .2
        for y in range(f.h):
            for x in range(f.w):
                sheen = .16 if f.wall and y in (1, 2) and x % 3 != 2 else 0
                f.put(x, y, tone(ramp, lanes[x] + sheen + f.r.uniform(-.04, .04)))
        if tip and f.wall:
            for x in range(f.w):
                for d in range((x * 7 + 3) % 4 % 3):
                    if f.h - 1 - d > 1: f.cut(x, f.h - 1 - d)
        if tip and f.side == "bottom":
            for x in range(f.w):
                for y in range(f.h): f.cut(x, y)
    return paint


def over(*painters):
    def paint(f):
        for p in painters: p(f)
    return paint


def limb(top=.6, bottom=.5):
    """A smooth porcelain limb: light from above and in front, a soft shadow behind and along both edges, darker where it goes into a joint."""
    def paint(f):
        side = {"front": .1, "back": -.2, "left": 0, "right": 0}.get(f.side, 0)
        for y in range(f.h):
            for x in range(f.w):
                if not f.wall: f.put(x, y, tone("porcelain", .74 if f.side == "top" else .2)); continue
                round_ = -.13 if f.w > 2 and x in (0, f.w - 1) else .07; k = y / max(1, f.h - 1)
                f.put(x, y, tone("porcelain", top + (bottom - top) * k + side + round_ - (.12 if y == f.h - 1 else 0)))
    return paint


def rows(ramp, ys, t=.55, sides=None, dash=0):
    """Bands on the walls; negative rows count from the bottom."""
    def paint(f):
        if not f.wall or sides and f.side not in sides: return
        for y in ys:
            for x in range(f.w):
                if dash and x % dash: continue
                f.put(x, y if y >= 0 else f.h + y, tone(ramp, t + (.12 if x % 4 == 1 else 0)))
    return paint


def dots(ramp, pts, side="front", t=.6):
    def paint(f):
        if f.side == side:
            for x, y in pts: f.put(x, y, tone(ramp, t))
    return paint


def art(side, text, key, only=False):
    """Pixels written as text; '.' keeps what is there and '_' is a hole."""
    lines = text.split("/")
    def paint(f):
        if f.side != side: return
        for y, line in enumerate(lines):
            for x, c in enumerate(line):
                if c == "_": f.cut(x, y)
                elif c != ".": f.put(x, y, tone(*key[c]) if isinstance(key[c], tuple) else rgb(key[c]))
    return paint


def lames(f):
    """The shoulder: laced plates that run down from the collar, a cord across them and a gold hem."""
    for y in range(f.h):
        for x in range(f.w):
            if not f.wall: f.put(x, y, tone("armor", (.62, .3)[x % 2] if f.side == "top" else .08)); continue
            if y == f.h - 1: f.put(x, y, tone("gold", .55 if x % 3 else .8)); continue
            f.put(x, y, tone("armor", ((.66, .5, .16)[x % 3] - .03 * y) if y != 2 else .12))


def plates(f):
    """The chest: a woven collar, a gold band that dips in the middle, and long plates under it."""
    mid = (f.w - 1) / 2
    for y in range(f.h):
        for x in range(f.w):
            if not f.wall: f.put(x, y, tone("armor", .35 if (x + y) % 2 else .5)); continue
            band = 2 + (1 if f.side == "front" and abs(x - mid) < 1.5 else 0)
            if y == band: c = tone("gold", .62 if x % 3 else .86)
            elif y < band: c = tone("armor", .3 if (x + y) % 2 else .5)
            else: c = tone("armor", (.68, .5, .14)[x % 3] - .05 * (y - band))
            f.put(x, y, c)
        if f.wall and y == f.h - 1:
            for x in range(2, f.w, 3): f.cut(x, y)
    if f.side == "front": # the throat stays open
        for x in range(3, f.w - 3): f.cut(x, 0)
    if f.side == "top":
        for y in range(f.h - 4, f.h):
            for x in range(2, f.w - 2): f.cut(x, y)


def petal(f):
    """Beaten gold: a bright ridge in the middle and dark edges."""
    for y in range(f.h):
        for x in range(f.w):
            mid = abs(x - (f.w - 1) / 2) / max(1, f.w / 2)
            f.put(x, y, tone("gold", (.92 if f.side == "top" else .84) - .42 * mid - .26 * y / max(1, f.h)))


def beaten(text, key):
    """A thin gold plate with this outline: the same holes in front and behind, and no rim that would close them."""
    front, back = art("front", text, key), art("back", mirrored(text), key)
    def paint(f):
        for y in range(f.h):
            for x in range(f.w): f.cut(x, y) if f.side not in ("front", "back") else f.put(x, y, tone("gold", .5))
        front(f); back(f)
        if f.side == "back":
            for k, c in list(f.px.items()):
                if c[3]: f.put(*k, tone("gold", .2))
    return paint


def torn(f):
    """The end of the sash: white, then pink, then rags."""
    for y in range(f.h):
        for x in range(f.w):
            k = y / max(1, f.h - 1); f.put(x, y, mix(tone("white", .45 - .1 * (x % 2)), tone("pink", .55), max(0, min(1, (k - .25) * 2.4))))
    if f.wall:
        for x in range(f.w):
            for d in range((0, 2, 1)[x % 3]): f.cut(x, f.h - 1 - d)
    elif f.side == "bottom":
        for y in range(f.h):
            for x in range(f.w): f.cut(x, y)


def silk(f, rim=None):
    """A thick band of nearly black hair. rim: the side (-1 or 1) that is the outline of the loop, the only one that catches light."""
    for y in range(f.h):
        for x in range(f.w):
            t = (.24, .42, .18, .34)[x % 4] + (.1 if y % 3 == 1 else 0)
            if rim and f.side == ("left" if rim > 0 else "right"): t = .7 - .12 * (x % 2)
            if rim and (f.side == "front" and x == (f.w - 1 if rim > 0 else 0) or f.side == "back" and x == (0 if rim > 0 else f.w - 1)): t = .82
            if not rim and f.side == "top": t = .7 - .25 * (x % 2)
            f.put(x, y, tone("hair_b", t))


def brocade(f):
    """The sash of the doll: black silk with small gold flowers."""
    for y in range(f.h):
        for x in range(f.w):
            f.put(x, y, tone("ink", .55 if (x + y) % 2 else .38))
            if f.wall and y in (1, f.h - 2) and (x + (1 if y == 1 else 3)) % 4 == 0: f.put(x, y, tone("brass", .62))


# ------------------------------------------------------------------------------------------------ boxes
class Sheet:
    def __init__(self, name): self.name, self.parts, self.tiles, self.boxes = name, [], {}, 0
    def part(self, name, at=(0, 0, 0), rot=(0, 0, 0), parent=None): self.parts.append([name, parent, at, rot, []]); return name
    def box(self, x, y, z, w, h, d, paint, tex=None, px=None, far=0):
        """far: 0 only close, 1 everywhere, 2 only far away, 3 only in the mirror. px: texels when they are not the size rounded up. Boxes with the same tex share their pixels."""
        px = px or tuple(max(1, int(round(v))) for v in (w, h, d)); key = tex or f"{self.name}{self.boxes}"; self.boxes += 1
        self.tiles.setdefault(key, (px, paint)); assert self.tiles[key][0] == px, (key, px)
        self.parts[-1][4].append((x, y, z, w, h, d, px, key, far))

    def pack(self):
        """Shelves, tallest first."""
        spots, x, y, shelf = {}, 0, 0, 0
        for key, ((w, h, d), _) in sorted(self.tiles.items(), key=lambda t: (-(t[1][0][1] + t[1][0][2]), -(t[1][0][0] + t[1][0][2]), t[0])):
            tw, th = 2 * (w + d), h + d
            best = None
            # First fit on a bitmap keeps the sheet at the size of the design.
            for v in range(SHEET[1] - th + 1):
                for u in range(SHEET[0] - tw + 1):
                    if all((i, j) not in self.used for i in (u, u + tw - 1) for j in (v, v + th - 1)) and all((i, j) not in self.used for j in range(v, v + th) for i in range(u, u + tw)):
                        best = (u, v); break
                if best: break
            if not best: raise SystemExit(f"{self.name}: the sheet is full at {key} {w, h, d}")
            u, v = best; spots[key] = best
            for j in range(v, v + th):
                for i in range(u, u + tw): self.used.add((i, j))
        return spots
    used = None


def paint_box(img, u, v, w, h, d, paint, seed):
    """True when some pixel is left as a hole."""
    holes = False
    for side, x, y, fw, fh in (("top", u + d, v, w, d), ("bottom", u + d + w, v, w, d), ("right", u, v + d, d, h), ("front", u + d, v + d, w, h), ("left", u + d + w, v + d, d, h), ("back", u + 2 * d + w, v + d, w, h)):
        f = Face(side, fw, fh, f"{seed}{side}"); paint(f)
        for (i, j), c in f.px.items(): img.putpixel((x + i, y + j), c); holes |= c[3] == 0
    return holes


def ring(s, tag, side, n, rx, ry, girth, depth, centre, tilt, tex, px):
    """A thick band of hair bent into a loop with a small hole: n pieces around an ellipse."""
    pts = [(side * (centre[0] + rx * math.cos(a) * math.cos(tilt) - ry * math.sin(a) * math.sin(tilt)), centre[1] + rx * math.cos(a) * math.sin(tilt) + ry * math.sin(a), centre[2]) for a in (math.pi + 2 * math.pi * i / n for i in range(n + 1))]
    for i in range(n):
        (ax, ay, az), (bx, by, _) = pts[i], pts[i + 1]; long = math.hypot(bx - ax, by - ay) + girth * .55; thick = girth - .16 * (i % 2); deep = depth - .1 * (i % 4)
        s.part(f"{tag}_{i}", ((ax + bx) / 2, (ay + by) / 2, az), (0, 0, math.degrees(math.atan2(-(bx - ax), by - ay))), tag)
        s.box(-thick / 2, -long / 2, -deep / 2, thick, long, deep, lambda f: silk(f, side), f"{tex}{side}", px)


def mirrored(text): return "/".join(r[::-1] for r in text.split("/"))


def senbonzakura():
    s = Sheet("senbonzakura"); hair = strands("hair_s"); tip = strands("hair_s", True); gold = flat("gold", .5, .85, .06); G = {"g": ("gold", .72), "G": ("gold", .95), "k": ("black", .35), "d": ("gold", .35), "r": ("mask", .5), "R": ("mask", .85), "s": ("mask", .2), "w": ("white", .6), "a": ("armor", .8), "p": ("purple", .5), "D": ("gold", .14), "W": ("gold", 1)}
    s.part("head")
    s.box(-4, -8, -4, 8, 8, 8, over(hair, lambda f: [f.put(x, y, tone("black", .3)) for x in range(8) for y in range(8)] if f.side in ("bottom", "front") else None), far=1)
    s.box(-4.35, -8.55, -3.4, 8.7, 6.6, 7.8, hair, far=1); s.box(-4.42, -8.62, -4.4, 8.84, 2.67, 1.2, hair, px=(9, 3, 1))
    # The mask: red, gold over both cheeks, and a black mouth that climbs around the nostrils.
    s.box(-3.6, -5.6, -4.75, 7.2, 5.68, .95, over(flat("mask", .4, .66, .02), art("front", "skkkrrkkks/skkkrrkkks/gkkkRRkkkg/ggrrRRrrgg/gGgrRRrgGg/ggrkkkkrgg/rrkkkkkkrr/srkkkkkkrs", G)), px=(10, 8, 1), far=1)
    s.box(-.65, -4.5, -5.45, 1.3, 2.1, .95, flat("mask", .62, .98, 0), px=(1, 2, 1)); s.box(-1.35, -2.95, -5.35, 2.7, .7, .9, flat("black", .5, .7, .02), px=(3, 1, 1))
    s.box(-2.3, -2.6, -5.75, 4.6, 2.75, 1.9, flat("black", .3, .66, .03), px=(5, 3, 2)); s.box(-1.45, -.1, -5.4, 2.9, 1.1, 1.8, flat("black", .3, .6, .02), px=(3, 1, 2))
    s.box(-1.9, -2.3, -6.0, 3.8, 1.05, .4, art("front", "dGgGGgGd/_G____G_", G), px=(8, 2, 1)); s.box(-1.25, -.8, -5.98, 2.5, .55, .38, art("front", "dGGd", G), px=(4, 1, 1))
    # The flower on the forehead: five broad petals beaten out of one plate, lying on the brow with its point over the nose.
    wing = "______/______/g_____/gg__gD/DGggGG/gGGWGG/DDgGGW/ggDDgG/_gGggg/______"
    s.part("crest", (0, -4.35, -5.35), (-6, 0, 0), "head")
    for side in (1, -1): s.part(f"petal_{'l' if side > 0 else 'r'}", (0, 0, 0), (0, -side * 5, 0), "crest"); s.box(0 if side > 0 else -4.6, -5.7, -.45, 4.6, 5.8, .6, beaten(mirrored(wing) if side > 0 else wing, G), px=(6, 10, 1), far=1)
    s.part("petal_mid", (0, .1, -.35), (-3, 0, 0), "crest"); s.box(-1.7, -5.4, -.6, 3.4, 5.8, .9, beaten("_g_g_/gGDGg/gGWGg/gGWGg/gGWGg/DGWGD/DgWgD/_gWg_/_DGD_/__g__", G), px=(5, 10, 1), far=1)
    for side in (1, -1): # riveted plates over the ears, their front leaf standing out from the hair
        t = "l" if side > 0 else "r"
        s.part(f"plate_{t}", (side * 4.45, -5.0, -.6), (0, side * 6, side * 4), "head"); s.box(-.4, -1.6, -1.2, .9, 3.2, 2.8, over(flat("gold", .42, .8, .04), dots("gold", [(1, 0), (1, 2)], "left" if side > 0 else "right", .15)), "plate", (1, 3, 3))
        s.part(f"leaf_{t}", (side * .2, -.1, -1.1), (0, side * 16, -side * 14), f"plate_{t}"); s.box(0 if side > 0 else -2.1, -1.5, -.3, 2.1, 2.8, .6, over(flat("gold", .5, .85, .04), dots("gold", [(1, 0), (1, 2)], t=.12)), "leaf", (2, 3, 1))
    s.part("knot", (0, -8.0, 1.6), (-34, 0, 0), "head"); s.box(-1.6, -3.4, -1.6, 3.2, 3.4, 3.2, over(flat("white", .4, .58, .02), rows("white", (1,), .16)), px=(3, 3, 3)); s.box(-2.2, -5.4, -2.1, 4.4, 2.3, 4.2, hair, px=(4, 2, 4))
    for side in (1, -1): # the two thin loops of the ribbon
        t = "l" if side > 0 else "r"
        s.part(f"loop_{t}", (side * 1.3, -2.3, -.6), (18, 0, side * 34), "knot"); s.box(-.4, -3.9, -.3, .8, 3.9, .6, flat("white", .42, .7), "loop", (1, 4, 1))
        s.part(f"loop_end_{t}", (0, -3.7, 0), (0, 0, -side * 58), f"loop_{t}"); s.box(-.38, -2.5, -.24, .76, 2.7, .48, flat("white", .5, .85), "loop_end", (1, 3, 1))
    s.part("body")
    s.box(-4, 0, -2, 8, 12, 4, over(cloth("purple", 3, .4, .62), art("front", "p.wkkw../..wkkw../..wkkw../..wkkw../..wkkw../..wkkw../..wkkw../..wkkw../..wkkw../..wkkw../..wkkw../..wkkw..", G)), far=1)
    s.box(-4.75, .5, -2.85, 9.5, 6.6, 5.7, plates, px=(10, 7, 6), far=1); s.box(-2.7, -.75, -2.5, 5.4, 1.9, 5.0, over(cloth("purple", 3, .4, .62), art("front", "wwkkw/wkkww", G)), px=(5, 2, 5))
    s.part("star", (0, 3.1, -3.0), (0, 0, 45), "body"); s.box(-.85, -.85, -.35, 1.7, 1.7, .7, petal, px=(2, 2, 1))
    s.part("star_top", (0, 3.1, -3.0), (0, 0, 0), "body"); s.box(-.4, -1.6, -.3, .8, 3.4, .6, petal, px=(1, 3, 1))
    for side in (1, -1): s.part(f"clasp_{'l' if side > 0 else 'r'}", (side * 3.9, .1, 0), (0, 0, side * 16), "body"); s.box(-1.0, -.55, -2.25, 2.0, 1.1, 4.5, over(flat("gold", .45, .8, .04), dots("gold", [(0, 1), (1, 1), (0, 2), (1, 2)], "top", .4)), "clasp", (2, 1, 4))
    s.part("sash", (0, 0, 0), (0, 0, 0), "body"); s.box(-4.5, 9.1, -2.65, 9, 2.7, 5.3, over(flat("white", .34, .56, .03), rows("white", (1,), .24)), px=(9, 3, 5), far=1); s.box(-1.5, 9.3, -3.7, 3, 2.3, 1.3, flat("white", .3, .7, .03), px=(3, 2, 1))
    s.part("hips"); s.box(-4.45, 11.3, -2.75, 8.9, 3.4, 5.5, cloth("purple", 3, .34, .52), px=(9, 3, 5))
    for side in (1, -1):
        t = "l" if side > 0 else "r"; out = "left" if side > 0 else "right"
        def stripe(f, out=out):
            if f.side == out:
                for y in range(f.h): f.put(2, y, tone("white", .5 - .03 * y))
        s.part(f"leg_{t}"); s.box(-2, 0, -2, 4, 12, 4, over(cloth("purple", 3, .3, .5), lambda f: [f.put(x, y, tone("armor", (.6, .34)[y % 2] - .02 * y)) for x in range(f.w) for y in range(6, 11)] if f.wall else [f.put(x, y, tone("black", .3)) for x in range(f.w) for y in range(f.h)], rows("black", (-1,), .4)), "shank", (4, 12, 4), far=1); x0 = -1.88 if side > 0 else -2.95
        s.box(x0, 1.4, -2.95, 4.83, 6.9, 5.9, over(cloth("purple", 3, .2, .5), rows("purple", (-1,), .06), stripe), px=(5, 7, 6), far=1)
        s.box(-1.35, 8.0, -2.65, 2.7, 3.1, .8, over(flat("armor", .5, .9, .03), rows("gold", (0,), .6)), "shin", (3, 3, 1))
        s.part(f"arm_{t}"); s.box(-2.1, -2.1, -2.1, 4.2, 7.4, 4.2, cloth("purple", 3, .36, .6), "upper", (4, 7, 4), far=1)
        s.part(f"fore_{t}"); s.box(-2.35, -1.9, -2.35, 4.7, 5.0, 4.7, over(cloth("purple", 3, .4, .56), rows("white", (1, 3), .5)), "cuff", (5, 5, 5), far=1)
        s.box(-1.95, 2.5, -1.95, 3.9, 2.3, 3.9, over(flat("armor", .3, .62, .03), rows("armor", (1,), .95)), "gauntlet", (4, 2, 4), far=1); s.box(-1.45, 4.5, -1.6, 2.9, 2.3, 3.2, flat("armor", .12, .4, .04), "fist", (3, 2, 3), far=1)
        # The same plates go on over the shoulder and lie close around the arm.
        s.part(f"sode_{t}"); s.box(-2.75, -2.55, -2.85, 5.5, 5.7, 5.7, lames, "sode", (6, 6, 6), far=1); s.box(-2.95, 2.75, -3.05, 5.9, .75, 6.1, flat("gold", .45, .75, .04), "sode_hem", (6, 1, 6))
    s.part("sword"); s.box(-.5, -2.1, -.62, 1, 5.2, 1.24, over(flat("purple", .5, .7, 0), rows("white", (1, 3), .35)), "grip", (1, 5, 1), far=1); s.box(-1.6, -2.75, -1.6, 3.2, .7, 3.2, flat("gold", .4, .7), "tsuba", (3, 1, 3))
    s.box(-.32, -3.5, -.7, .64, .8, 1.4, gold, "habaki", (1, 1, 1)); s.box(-.2, -11.4, -.62, .4, 8.0, 1.24, over(flat("steel", .55, .7, .02)), "blade", (1, 8, 1), far=1)
    s.part("blade_end", (0, -11.3, 0), (4, 0, 0), "sword"); s.box(-.18, -6.6, -.6, .36, 6.7, 1.16, flat("steel", .6, .85, .02), "blade_tip", (1, 7, 1)); s.box(-.15, -7.7, -.2, .3, 1.2, .72, flat("steel", .8, 1, 0), "point", (1, 1, 1))
    # His image in the mirror is the sword he is, hanging from the floor. Same pixels, twice the size.
    s.part("image")
    for y, sx, sy, sz, tex, px in ((.2, 2.2, 10, 2.7, "grip", (1, 5, 1)), (10.2, 6.2, 1.3, 6.2, "tsuba", (3, 1, 3)), (11.5, 1.4, 1.6, 2.6, "habaki", (1, 1, 1)), (13.1, .9, 13, 2.7, "blade", (1, 8, 1)), (26.0, .8, 11, 2.5, "blade_tip", (1, 7, 1)), (37.0, .6, 2, 1.5, "point", (1, 1, 1))): s.box(-sx / 2, y, -sz / 2, sx, sy, sz, None, tex, px, far=3)
    for i, (w, l, d) in enumerate(((5.0, 6, 3.3), (5.5, 8, 3.4), (4.7, 8.5, 2.7), (3.3, 7, 1.9))): s.part(f"tail_{i}"); s.box(-w / 2, -.7, -d / 2, w, l + 1.2, d, tip if i == 3 else hair, far=1)
    for t in "rl":
        for i, (w, l, d) in enumerate(((1.5, 6, 1.3), (1.4, 5.5, 1.2), (1.15, 5, 1.0))): s.part(f"lock_{t}_{i}"); s.box(-w / 2, -.3, -d / 2, w, l + .6, d, tip if i == 2 else hair, f"lock{i}", (2 if i < 2 else 1, 6 if i < 2 else 5, 1))
        for i, (w, l) in enumerate(((1.4, 7), (1.6, 6))): s.part(f"ribbon_{t}_{i}"); s.box(-w / 2, -.2, -.2, w, l + .3, .4, over(flat("white", .3, .6, .02)), f"ribbon{i}", (1 if i == 0 else 2, l, 1))
        for i, (w, l) in enumerate(((2.0, 5.5), (2.5, 6.5))): s.part(f"sash_{t}_{i}"); s.box(-w / 2, -.2, -.28, w, l + .3, .56, torn if i else over(flat("white", .36, .56, .02)), f"sash{i}", (2 if i == 0 else 3, 6 if i == 0 else 7, 1), far=1)
    return s


def benihime():
    s = Sheet("benihime"); hair = strands("hair_b"); tip = strands("hair_b", True); F = {"h": ("hair_b", .4), "p": ("porcelain", .56), "P": ("porcelain", .8), "s": ("porcelain", .34), "v": "cbbfc6", "b": "e6cdc6", "k": ("ink", .45), "c": ("crimson", .55)}; K = {"w": ("stitch", .6), "k": ("ink", .4), "c": ("crimson", .75), "b": ("brass", .65)}
    hem = over(rows("brass", (-2,), .58), rows("ink", (-1,), .4))
    s.part("head")
    s.box(-4, -8, -4, 8, 8, 8, over(hair, art("front", "hhhPPhhh/hhPPPPhh/hpPPPPph/ppPPPPpp/pvvppvvp/pbppppbp/spppppps/sspppps" + "s", F), lambda f: [f.put(x, y, tone("porcelain", .3)) for x in range(8) for y in range(8)] if f.side == "bottom" else None), far=1)
    s.box(-4.45, -9.0, -4.5, 8.9, 1.9, 9.0, hair, px=(9, 2, 9), far=1); s.box(-4.5, -7.2, -1.6, 9, 7.4, 6.2, hair, px=(9, 7, 6), far=1)
    # The crown: a broad mass, not a knot.
    s.box(-3.1, -12.4, -2.0, 6.2, 3.7, 5.4, silk, px=(6, 4, 5), far=1); s.box(-2.3, -13.1, -1.4, 4.6, 1.0, 4.2, silk, px=(5, 1, 4)); s.box(-3.3, -9.35, -2.2, 6.6, .75, 5.8, flat("lilac", .4, .75, .03), px=(7, 1, 6))
    for side in (1, -1): # pale lid, and under it one thin line
        t = "l" if side > 0 else "r"
        s.part(f"lid_{t}", (side * 1.75, -3.75, -4.0), (0, 0, side * 5), "head"); s.box(-.9, -.55, -.07, 1.8, .75, .2, flat("porcelain", .5, .72, 0), "lid", (2, 1, 1))
        s.box(-.95, .2, -.17, 1.9, .24, .3, flat("slate", .3, .5, 0), "lash", (2, 1, 1))
    s.part("face", (0, 0, 0), (0, 0, 0), "head"); s.box(-.32, -3.1, -4.32, .64, 1.0, .4, flat("porcelain", .42, .72, 0), px=(1, 1, 1)); s.box(-.7, -1.6, -4.13, 1.4, .3, .25, flat("lip", .15, .3, 0), px=(1, 1, 1)); s.box(-.62, -1.32, -4.16, 1.24, .36, .28, flat("lip", .6, .9, 0), px=(1, 1, 1))
    for side in (1, -1):
        t = "l" if side > 0 else "r"
        s.part(f"loop_{t}", (side * 2.4, -10.6, .6), (0, 0, 0), "head"); ring(s, f"loop_{t}", side, 8, 3.0, 1.75, 2.7, 3.4, (3.6, -1.1, 0), math.radians(-30), "band", (3, 4, 3));
        s.part(f"loop_far_{t}", (side * 3.4, -1.3, 0), (0, 0, -side * 30), f"loop_{t}"); s.box(-3.9, -2.6, -1.6, 7.8, 5.2, 3.2, over(silk, art("front", "......../......../..____../......../........", F), art("back", "......../......../..____../......../........", F)), "band_far", (8, 5, 3), far=2)
        # By the ears the hair is gathered in lilac and hangs in a small full loop.
        s.part(f"ear_{t}", (side * 4.6, -6.6, .9), (0, 0, 0), "head"); s.box(-.9, -.6, -1.5, 1.8, 1.2, 3.0, flat("lilac", .4, .7, .03), "ear_tie", (2, 1, 3)); ring(s, f"ear_{t}", side, 6, .95, 1.9, 1.7, 2.6, (.9, 2.4, 0), math.radians(-12), "band_small", (2, 3, 3))
    s.part("body"); s.box(-4, 0, -2, 8, 12, 4, over(cloth("crimson", 4, .3, .56), art("front", ".kkppkk./.ckppkkc/..ckkkc./...ckkc./....ckc./.....cc.", F), art("top", "......../..pppp../..pppp../..pppp..", F)), far=1)
    s.box(-2.6, -.8, .3, 5.2, 2.0, 2.5, over(flat("ink", .4, .7, .03), rows("crimson", (0,), .6)), px=(5, 2, 3))
    s.box(-4.45, 6.0, -2.65, 8.9, 4.8, 5.3, brocade, px=(9, 5, 5), far=1); s.box(-4.55, 7.9, -2.8, 9.1, .9, 5.6, flat("crimson", .5, .72, .03), px=(9, 1, 6)); s.box(-.7, 7.6, -3.15, 1.4, 1.5, .6, flat("brass", .5, .85, 0), px=(1, 1, 1))
    s.part("bow", (0, 8.0, 2.7), (0, 0, 0), "body"); s.box(-1.1, -1.4, -.1, 2.2, 2.8, 1.7, flat("ink", .4, .8, .03), px=(2, 3, 2))
    edge = lambda f: [f.put(x, y, tone("crimson", .62)) for x in range(f.w) for y in range(f.h) if f.wall and f.side in ("front", "back") and (x in (0, f.w - 1) or y in (0, f.h - 1))]
    for side in (1, -1):
        t = "l" if side > 0 else "r"
        s.part(f"bow_{t}", (side * .6, 0, .5), (0, -side * 14, -side * 20), "bow"); s.box(0 if side > 0 else -5, -1.7, -.6, 5, 3.6, 1.3, over(flat("ink", .4, .7, .03), edge), "bow", (5, 4, 1))
        s.part(f"bow_tail_{t}", (side * .9, 1.0, .5), (7, 0, -side * 9), "bow"); s.box(-1.05, 0, -.25, 2.1, 6.6, .5, over(flat("ink", .35, .65, .03), rows("crimson", (-1,), .6)), "bow_tail", (2, 7, 1))
    # One robe in three pieces, each a little wider. The hem hangs just over the ground: no feet to be seen.
    s.part("skirt_0", (0, 10.4, 0)); s.box(-4.65, 0, -2.9, 9.3, 4.7, 5.8, over(cloth("crimson", 4, .42, .52), art("front", "......w../........./......w../........./......w..", K)), px=(9, 5, 6), far=1)
    s.part("skirt_1", (0, 4.4, 0), (0, 0, 0), "skirt_0"); s.box(-4.9, 0, -3.2, 9.8, 4.8, 6.4, over(cloth("crimson", 4, .33, .42), art("front", "........../.......w../........../.......w../..........", K)), px=(10, 5, 6), far=1)
    s.part("skirt_2", (0, 4.5, 0), (0, 0, 0), "skirt_1"); s.box(-5.25, 0, -3.6, 10.5, 4.5, 7.2, over(cloth("crimson", 4, .24, .33), hem, art("front", ".......w.../.........../.......w...", K)), px=(11, 5, 7), far=1)
    for side in (1, -1):
        t = "l" if side > 0 else "r"
        # Where the robe ends: a crimson edge around the shoulder, and a few stitches, only there.
        s.part(f"cava_{t}", (side * 3.55, -.35, 0), (0, 0, side * 5), "body"); s.box(-.7, 0, -2.3, 1.4, 5.6, 4.6, over(cloth("crimson", 4, .34, .66), dots("lip", [(1 if side < 0 else 0, y) for y in (2, 4)], "front", .02), dots("lip", [(0 if side < 0 else 1, y) for y in (2, 4)], "back", .02)), "cava" + t, (2, 6, 5), far=1)
        # Bare arms of a doll: a round shoulder in its socket, a line at each joint and a thin ring at the wrist.
        s.part(f"arm_{t}"); s.box(-1.5, -1.45, -1.5, 3.0, 2.75, 3.0, limb(.7, .56), "ball", (3, 3, 3), far=1); s.box(-1.05, -1.8, -1.05, 2.1, .5, 2.1, limb(.72, .72), "ball_top", (2, 1, 2))
        s.box(-1.33, 1.2, -1.33, 2.66, .22, 2.66, flat("joint", .4, .55, 0), "line", (3, 1, 3)); s.box(-1.2, 1.35, -1.2, 2.4, 2.4, 2.4, limb(.62, .5), "upper", (3, 3, 3), far=1)
        s.part(f"fore_{t}"); s.box(-1.12, -.95, -1.12, 2.24, 1.5, 2.24, limb(.56, .5), "elbow", (2, 2, 2), far=1); s.box(-1.25, .5, -1.25, 2.5, .22, 2.5, flat("joint", .4, .55, 0), "line", (3, 1, 3))
        s.box(-1.1, .65, -1.1, 2.2, 1.7, 2.2, limb(.64, .58), "fore_top", (3, 2, 3), far=1); s.box(-.96, 2.2, -1.0, 1.92, 1.85, 2.0, limb(.58, .5), "fore_low", (3, 2, 3), far=1)
        s.box(-1.08, 3.95, -1.14, 2.16, .3, 2.28, flat("joint", .5, .72, 0), "ring", (2, 1, 2)); s.box(-.85, 4.1, -.95, 1.7, .9, 1.9, flat("joint", .4, .6, 0), "wrist", (2, 1, 2)); s.box(-.95, 4.8, -1.55, 1.9, 2.1, 3.1, flat("porcelain", .4, .62, .02), "palm", (2, 2, 3), far=1)
        inward = -side
        s.part(f"fingers_{t}", (0, 6.85, 0), (0, 0, 0), f"fore_{t}")
        for z in (-1.1, 0, 1.1): s.box(-.42, -.1, z - .4, .84, 1.6, .8, over(flat("porcelain", .42, .66, 0), rows("joint", (0,), .5)), "finger", (1, 2, 1))
        s.part(f"tips_{t}", (0, 1.45, 0), (0, 0, 0), f"fingers_{t}")
        for z in (-1.1, 0, 1.1): s.box(-.38, -.05, z - .35, .76, 1.4, .7, over(flat("porcelain", .42, .66, 0), rows("joint", (0,), .5)), "finger", (1, 2, 1))
        s.part(f"thumb_{t}", (inward * .5, 5.4, -1.5), (-28, 0, -inward * 16), f"fore_{t}"); s.box(-.4, -.1, -.45, .8, 1.9, .8, over(flat("porcelain", .42, .66, 0), rows("joint", (0,), .5)), "finger", (1, 2, 1))
        for i, (w, l, d) in enumerate(((2.1, 9.6, 1.3), (2.0, 9.2, 1.2), (1.7, 7.6, 1.0))): s.part(f"lock_{t}_{i}"); s.box(-w / 2, -.3, -d / 2, w, l + .6, d, tip if i == 2 else hair, f"lock{i}", (2, (10, 10, 8)[i], 1), far=1)
        s.box(-1.1, -.5, -.75, 2.2, .9, 1.5, flat("crimson", .5, .8, 0), "tie", (2, 1, 2))
    for i, (w, l, d) in enumerate(((7.2, 7.5, 1.8), (6.4, 7.5, 1.6), (5.2, 6.5, 1.3))): s.part(f"back_{i}"); s.box(-w / 2, -.5, -d / 2, w, l + .9, d, tip if i == 2 else hair, px=((7, 8, 2), (6, 8, 2), (5, 7, 1))[i], far=1)
    s.part("sword"); s.box(-.45, -1.9, -.55, .9, 4.8, 1.1, over(flat("crimson", .4, .75, 0), rows("ink", (1, 3), .5)), px=(1, 5, 1), far=1); s.box(-.85, -2.5, -1.1, 1.7, .6, 2.2, flat("brass", .45, .75), px=(2, 1, 2))
    s.box(-.17, -11.6, -.52, .34, 9.2, 1.04, flat("steel", .6, .75, .02), px=(1, 9, 1), far=1); s.box(-.17, -18.6, -.5, .34, 7.1, 1.0, flat("steel", .65, .9, .02), px=(1, 7, 1)); s.box(-.14, -19.7, -.1, .28, 1.2, .6, flat("steel", .8, 1, 0), px=(1, 1, 1))
    for i in range(6): s.part(f"thread_{i}"); s.box(-.5, 0, -.5, 1, 1, 1, flat("thread", .5, .75, 0), "thread", (1, 1, 1))
    return s


def num(v): t = f"{v:.3f}".rstrip("0").rstrip("."); return ("0" if t in ("-0", "") else t) + ("F" if "." in t else "")


def java(sheets):
    out = ["package com.bleachmod.client.spirit;", "", "import net.minecraft.client.model.geom.*;", "import net.minecraft.client.model.geom.builders.*;", "import java.util.Map;", "",
           "/** Generated by tools/models/spirits/build_spirits.py together with the textures, so that boxes and pixels always match. Do not edit by hand. */", "final class SpiritGeometry {",
           "    private final MeshDefinition mesh = new MeshDefinition(); private final Map<String, PartDefinition> parts = new java.util.HashMap<>(); private CubeListBuilder cubes; private final java.util.List<float[]> pending = new java.util.ArrayList<>();", "    /** The same boxes for {@link SpiritMesh}. */", "    private final Map<String, float[]> boxes = new java.util.HashMap<>();", "    private SpiritGeometry() { parts.put(\"\", mesh.getRoot()); }",
           "    /** Closes one bone: every box added since the last one belongs to it. */", "    private SpiritGeometry bone(String name, String parent, float x, float y, float z, float rx, float ry, float rz) { parts.put(name, parts.get(parent).addOrReplaceChild(name, cubes == null ? CubeListBuilder.create() : cubes, PartPose.offsetAndRotation(x, y, z, (float) Math.toRadians(rx), (float) Math.toRadians(ry), (float) Math.toRadians(rz)))); cubes = null;",
           "        var all = new float[pending.size() * 17]; for (int i = 0; i < pending.size(); i++) System.arraycopy(pending.get(i), 0, all, i * 17, 17); boxes.put(name, all); pending.clear(); return this;", "    }",
           "    /** Position and size, then the place in the texture and the texels each side takes. */", "    private SpiritGeometry box(float x, float y, float z, float w, float h, float d, int u, int v, int tw, int th, int td, int holes, int far) {", "        if (cubes == null) cubes = CubeListBuilder.create(); float gx = (w - tw) / 2, gy = (h - th) / 2, gz = (d - td) / 2;",
           "        if (far < 2) cubes.texOffs(u, v).addBox(x + gx, y + gy, z + gz, tw, th, td, new CubeDeformation(gx, gy, gz));",
           f"        float a = {SHEET[0]}, b = {SHEET[1]}; pending.add(new float[]{{x, y, z, x + w, y + h, z + d, u / a, (u + td) / a, (u + td + tw) / a, (u + td + 2 * tw) / a, (u + 2 * td + tw) / a, (u + 2 * td + 2 * tw) / a, v / b, (v + td) / b, (v + td + th) / b, holes, far}}); return this;", "    }", ""]
    for s in sheets:
        spots = s.spots; out.append(f"    /** {s.boxes} boxes. */"); out.append(f"    static Map<String, float[]> {s.name}Boxes() {{ return {s.name}Bones().boxes; }}"); out.append(f"    private static SpiritGeometry {s.name}Bones() {{"); out.append("        var g = new SpiritGeometry();")
        for name, parent, at, rot, boxes in s.parts:
            line = "        g" + "".join(f".box({', '.join(num(v) for v in b[:6])}, {spots[b[7]][0]}, {spots[b[7]][1]}, {', '.join(map(str, b[6]))}, {int(s.holes[b[7]])}, {b[8]})" for b in boxes)
            out.append(line + f".bone(\"{name}\", \"{parent or ''}\", {', '.join(num(v) for v in at + rot)});")
        out += ["        return g;", "    }", f"    static LayerDefinition {s.name}() {{ return LayerDefinition.create({s.name}Bones().mesh, {SHEET[0]}, {SHEET[1]}); }}", f"    static SpiritMesh {s.name}Mesh(ModelPart pieces) {{ return new SpiritMesh(pieces, {s.name.upper()}, {s.name}Boxes()); }}", "    /** Every bone, as parent/name. */"]
        names = [f'"{p[1] or ""}/{p[0]}"' for p in s.parts]; out.append(f"    static final String[] {s.name.upper()} = {{"); out += ["        " + ", ".join(names[i:i + 12]) + ("," if i + 12 < len(names) else "") for i in range(0, len(names), 12)]; out.append("    };")
    return "\n".join(out + ["}", ""])


def main():
    TEXTURES.mkdir(parents=True, exist_ok=True); JAVA.parent.mkdir(parents=True, exist_ok=True); sheets = [senbonzakura(), benihime()]
    for s in sheets:
        s.used = set(); s.spots = s.pack(); img = Image.new("RGBA", SHEET)
        s.holes = {key: paint_box(img, *s.spots[key], *px, paint, key) for key, (px, paint) in s.tiles.items()}
        img.save(TEXTURES / f"{s.name}.png", optimize=True)
        print(s.name, s.boxes, "boxes", f"{100 * len(s.used) / SHEET[0] / SHEET[1]:.0f}% of the sheet")
    JAVA.write_text(java(sheets))


if __name__ == "__main__": main()
