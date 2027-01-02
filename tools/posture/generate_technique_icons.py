#!/usr/bin/env python3
"""Generates the combat posture technique icons (18x18 RGBA: 16x16 art plus a 1px outline).

Deterministic: every shape is painted on a 128x128 canvas with fixed coordinates and box-reduced.
Usage: python3 tools/posture/generate_technique_icons.py [--sheet contact_sheet.png]
"""
import argparse
import math
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter

OUT = Path(__file__).resolve().parents[2] / 'src/main/resources/assets/bleachmod/textures/gui/technique'
OUTLINE = (12, 8, 20, 255)


def icon(fn):
    c = Image.new('RGBA', (128, 128), (0, 0, 0, 0))
    fn(ImageDraw.Draw(c))
    s = c.resize((16, 16), Image.BOX)
    px = s.load()
    for y in range(16):
        for x in range(16):
            r, g, b, a = px[x, y]
            px[x, y] = tuple(v // 24 * 24 + 12 if v < 240 else 255 for v in (r, g, b)) + (255,) if a > 92 else (0, 0, 0, 0)
    o = Image.new('RGBA', (18, 18), (0, 0, 0, 0))
    m = Image.new('L', (18, 18))
    m.paste(s.getchannel('A'), (1, 1))
    o.paste(OUTLINE, (0, 0), m.filter(ImageFilter.MaxFilter(3)))
    o.alpha_composite(s, (1, 1))
    return o


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


W = rgb('ffffff')
CLEAR = (0, 0, 0, 0)


def poly(d, pts, c):
    d.polygon(pts, fill=c)


def line(d, pts, c, w):
    d.line(pts, fill=c, width=w, joint='curve')


def dot(d, x, y, r, c):
    d.ellipse([x - r, y - r, x + r, y + r], fill=c)


def ring(d, x, y, r, c, w):
    d.ellipse([x - r, y - r, x + r, y + r], outline=c, width=w)


def arc(d, box, a, b, c, w):
    d.arc(box, a, b, fill=c, width=w)


def polar(x, y, r, a):
    return x + math.cos(math.radians(a)) * r, y + math.sin(math.radians(a)) * r


def star(d, x, y, outer, inner, n, c, turn=-90):
    poly(d, [polar(x, y, outer if i % 2 == 0 else inner, turn + i * 180 / n) for i in range(n * 2)], c)


def shard(d, x, y, a, length, width, c):
    poly(d, [polar(x, y, length, a), polar(x, y, width, a + 90), polar(x, y, width, a + 180), polar(x, y, width, a - 90)], c)


def flame(d, x, y, s, c):
    """Teardrop flame; (x, y) is the base centre, s the height."""
    pts = [(0, -1), (.2, -.68), (.26, -.48), (.4, -.66), (.48, -.28), (.34, -.04), (0, .04),
           (-.34, -.04), (-.48, -.3), (-.34, -.54), (-.2, -.4), (-.18, -.72)]
    poly(d, [(x + px * s, y + py * s) for px, py in pts], c)


def sword(d, x0, y0, x1, y1, blade, w=16, hilt=rgb('3a2a30'), guard=rgb('f0cc60')):
    """Hilt at (x0, y0), tip at (x1, y1)."""
    length = math.hypot(x1 - x0, y1 - y0)
    ux, uy = (x1 - x0) / length, (y1 - y0) / length

    def at(t, side=0):
        return x0 + ux * t - uy * side, y0 + uy * t + ux * side

    line(d, [at(0), at(30)], hilt, w)
    poly(d, [at(30, -w / 2), at(length - w, -w / 2), at(length), at(length - w, w / 2), at(30, w / 2)], blade)
    line(d, [at(30, -w), at(30, w)], guard, 10)


# --- Senbonzakura (the eight prototype icons are kept verbatim) ---
P1 = (255, 150, 190, 255)
P2 = (255, 205, 222, 255)
P3 = (214, 70, 130, 255)


def petal(d, x, y, r, an, c=P1):
    pts = [(x + math.cos(an + t) * r * (1 if abs(t) < .1 else .55), y + math.sin(an + t) * r * (1 if abs(t) < .1 else .55))
           for t in (0, .9, 2.2, math.pi, -2.2, -.9)]
    d.polygon(pts, fill=c)


def flower(d, x, y, r, c=P1, m=(255, 232, 120, 255)):
    for i in range(5):
        a = i * 2 * math.pi / 5 - math.pi / 2
        d.ellipse([x + math.cos(a) * r * .6 - r * .42, y + math.sin(a) * r * .6 - r * .42,
                   x + math.cos(a) * r * .6 + r * .42, y + math.sin(a) * r * .6 + r * .42], fill=c)
    d.ellipse([x - r * .24, y - r * .24, x + r * .24, y + r * .24], fill=m)


def petal_cut(d):
    d.arc([6, 10, 150, 140], 150, 265, fill=P2, width=16)
    d.arc([18, 24, 150, 150], 155, 258, fill=P3, width=10)
    [petal(d, *q) for q in ((90, 26, 17, .4), (100, 70, 16, 1.2), (66, 96, 16, 2), (108, 106, 13, .2))]


def petal_stream(d):
    for k, c in ((0, P3), (20, P1), (38, P2)):
        d.line([(x, 64 + k - 19 + math.sin(x / 19) * 20) for x in range(4, 124, 4)], fill=c, width=13)


def petal_convergence(d):
    for i in range(8):
        a = i * math.pi / 4
        petal(d, 64 + math.cos(a) * 42, 64 + math.sin(a) * 42, 20, a + math.pi, P1 if i % 2 else P3)
    d.ellipse([46, 46, 82, 82], fill=P2)


def petal_guard(d):
    d.polygon([(64, 6), (114, 26), (106, 82), (64, 122), (22, 82), (14, 26)], fill=P3)
    d.polygon([(64, 20), (100, 35), (94, 76), (64, 106), (34, 76), (28, 35)], fill=(120, 28, 74, 255))
    flower(d, 64, 60, 36)


def five_cuts(d):
    for i in range(5):
        d.line([(12 + i * 24, 112 - (i % 2) * 12), (34 + i * 18, 12 + (i % 2) * 10)], fill=(P2, P1, W, P1, P2)[i], width=9)


def floral_garden(d):
    flower(d, 64, 56, 48)
    petal(d, 18, 108, 17, .5, P3)
    petal(d, 106, 110, 17, 2.4, P3)
    petal(d, 112, 22, 14, 1, P3)


def senkei(d):
    for i in range(4):
        x = 16 + i * 32
        d.rectangle([x - 6, 14 + (i % 2) * 10, x + 6, 86], fill=(236, 176, 224, 255) if i % 2 else W)
        d.rectangle([x - 12, 84, x + 12, 92], fill=P3)
        d.rectangle([x - 5, 92, x + 5, 116], fill=(90, 40, 90, 255))


def hakuteiken(d):
    d.polygon([(64, 4), (74, 20), (72, 92), (56, 92), (54, 20)], fill=W)
    for s in (-1, 1):
        d.polygon([(64 + s * 12, 70), (64 + s * 58, 18), (64 + s * 54, 52), (64 + s * 46, 76), (64 + s * 30, 94)],
                  fill=(226, 226, 255, 255))
        d.line([(64 + s * 16, 78), (64 + s * 50, 40)], fill=(170, 170, 230, 255), width=6)
    d.rectangle([44, 92, 84, 100], fill=(240, 204, 96, 255))
    d.rectangle([58, 100, 70, 124], fill=(150, 130, 190, 255))


def floral_bloom(d):
    # a bud bursting open: big petals thrown outwards
    for i in range(6):
        a = i * math.pi / 3 - math.pi / 2
        petal(d, 64 + math.cos(a) * 36, 64 + math.sin(a) * 36, 30, a, P2 if i % 2 else P1)
    star(d, 64, 64, 28, 12, 4, W)


def ikka_senjinka(d):
    # a dome of blades closing in on a single target below
    for a in (-168, -129, -90, -51, -12):
        shard(d, *polar(64, 102, 70, a), a + 180, 40, 11, W if a in (-168, -90, -12) else P1)
    dot(d, 64, 104, 18, P3)


# --- Ryujin Jakka: fire orange/red ---
F1, F2, F3 = rgb('ffdc5a'), rgb('ff8a20'), rgb('d22a18')
STEEL = rgb('e8e4e0')
ASH, BONE = rgb('6a5a5a'), rgb('f0e6d2')


def sealed_cut(d):
    # quick draw: blade leaving the scabbard with a short ember trail
    line(d, [(8, 120), (52, 76)], rgb('5a3424'), 26)
    sword(d, 40, 88, 122, 6, STEEL, 16)
    flame(d, 96, 112, 44, F2)


def sealed_sweep(d):
    arc(d, [6, 26, 122, 142], 185, 355, F2, 24)
    arc(d, [24, 46, 104, 126], 190, 350, F1, 10)
    sword(d, 64, 120, 116, 56, STEEL, 14)


def flame_dash(d):
    for y, x0 in ((36, 6), (64, 18), (92, 6)):
        line(d, [(x0, y), (58, y)], F3 if y != 64 else F2, 13)
    poly(d, [(52, 16), (122, 64), (52, 112), (72, 64)], F2)
    poly(d, [(76, 46), (108, 64), (76, 82), (86, 64)], F1)


def flame_barrage(d):
    for x, y in ((92, 30), (104, 72), (60, 96)):
        line(d, [(x - 52, y + 24), (x, y)], F3, 14)
        dot(d, x, y, 19, F2)
        dot(d, x + 3, y - 2, 9, F1)


def flame_fan(d):
    for a, c in ((-150, F3), (-120, F2), (-90, F1), (-60, F2), (-30, F3)):
        poly(d, [(64, 118), polar(64, 118, 100, a - 12), polar(64, 118, 112, a), polar(64, 118, 100, a + 12)], c)
    dot(d, 64, 112, 14, W)


def flame_tornado(d):
    for y, rx, c, off in ((18, 56, F1, 0), (44, 44, F2, 8), (70, 31, F1, -6), (94, 20, F2, 6), (114, 9, F3, 0)):
        d.ellipse([64 + off - rx, y - 11, 64 + off + rx, y + 11], fill=c)


def jokaku(d):
    # prison of flames: burning bars around a caged core
    for x in (18, 49, 79, 110):
        line(d, [(x, 116), (x, 38)], F2, 13)
        flame(d, x, 44, 38, F1)
    line(d, [(8, 116), (120, 116)], F3, 16)
    line(d, [(8, 72), (120, 72)], F3, 12)


def higashi(d):
    # annihilation edge: a charred blade with a single white-hot cutting line
    poly(d, [(8, 104), (96, 16), (122, 6), (112, 32), (24, 120)], rgb('3a2226'))
    line(d, [(8, 102), (118, 6)], F1, 14)
    line(d, [(24, 88), (112, 10)], W, 7)
    star(d, 98, 90, 30, 9, 4, F2)


def minami(d):
    # army of ash: a burnt skull rising out of embers
    dot(d, 64, 48, 44, BONE)
    d.rectangle([40, 68, 88, 102], fill=BONE)
    for x in (46, 82):
        dot(d, x, 52, 14, rgb('5a1810'))
    poly(d, [(64, 62), (74, 80), (54, 80)], rgb('5a1810'))
    for x in (52, 72):
        d.rectangle([x, 88, x + 8, 102], fill=ASH)
    for x, h in ((16, 52), (112, 52)):
        flame(d, x, 122, h, F2)
    line(d, [(24, 118), (104, 118)], F3, 14)


def steam_cut(d):
    for x, y, r in ((30, 34, 20), (52, 22, 18), (92, 96, 22), (108, 74, 16)):
        dot(d, x, y, r, rgb('d8d0d0'))
    line(d, [(8, 120), (120, 8)], F3, 26)
    line(d, [(8, 120), (120, 8)], F1, 10)


# --- Hyorinmaru: ice cyan ---
I1, I2, I3 = rgb('c8f6ff'), rgb('54d0f0'), rgb('2474c4')


def front_cut(d):
    # single straight vertical cut
    poly(d, [(64, 2), (82, 40), (68, 126), (60, 126), (46, 40)], I2)
    line(d, [(64, 12), (64, 112)], W, 10)
    shard(d, 24, 92, -120, 26, 10, I1)
    shard(d, 104, 92, -60, 26, 10, I1)


def wide_cut(d):
    # horizontal crescent across the whole icon
    poly(d, [(2, 92), (26, 48), (64, 32), (102, 48), (126, 92), (96, 70), (64, 62), (32, 70)], I2)
    line(d, [(14, 72), (38, 52), (64, 46), (90, 52), (114, 72)], W, 9)
    for x in (34, 64, 94):
        shard(d, x, 98, 90, 24, 9, I1)


def frost_armor(d):
    # ice breastplate with pauldrons
    poly(d, [(8, 28), (38, 12), (50, 30), (78, 30), (90, 12), (120, 28), (110, 58), (94, 52), (94, 100), (64, 122),
             (34, 100), (34, 52), (18, 58)], I2)
    poly(d, [(46, 44), (82, 44), (80, 90), (64, 102), (48, 90)], I3)
    shard(d, 64, 68, -90, 24, 11, W)
    shard(d, 64, 68, 90, 24, 11, W)


def duel_control(d):
    # two blades clashing, frost burst at the contact
    sword(d, 14, 118, 108, 14, I1, 14, I3, I2)
    sword(d, 114, 118, 20, 14, I2, 14, I3, I2)
    star(d, 64, 62, 36, 12, 6, W)


def ice_dragon(d):
    # dragon head in profile, jaws open, facing right
    line(d, [(14, 122), (20, 86), (40, 62)], I3, 30)
    poly(d, [(26, 40), (62, 24), (122, 46), (116, 62), (74, 60), (58, 74), (112, 92), (98, 108), (48, 100), (28, 74)], I2)
    poly(d, [(46, 36), (6, 6), (36, 52)], I1)
    poly(d, [(68, 28), (44, 2), (50, 36)], I1)
    for x in (84, 100):
        poly(d, [(x, 60), (x + 12, 61), (x + 5, 76)], W)
    dot(d, 62, 44, 9, rgb('ff5060'))


def crescent_chain(d):
    # chain links ending in a crescent blade
    for x, y in ((24, 104), (46, 82)):
        ring(d, x, y, 19, I1, 10)
    line(d, [(58, 70), (74, 54)], I1, 12)
    poly(d, [(46, 14), (94, 8), (120, 34), (114, 82), (100, 52), (78, 32)], I2)
    line(d, [(58, 16), (94, 16), (112, 38), (112, 66)], W, 8)


def ryusenka(d):
    # sword thrust blooming into an ice flower
    for i in range(6):
        shard(d, *polar(78, 50, 20, i * 60), i * 60, 30, 13, I2 if i % 2 else I1)
    dot(d, 78, 50, 17, I3)
    line(d, [(6, 122), (78, 50)], W, 13)


def hydra_assault(d):
    # three ice serpent heads
    for x, y, bx in ((24, 36, 46), (64, 16, 64), (104, 36, 82)):
        line(d, [(64, 122), (bx, 82), (x, y + 18)], I3, 17)
        poly(d, [(x - 19, y + 26), (x - 15, y - 2), (x, y - 14), (x + 15, y - 2), (x + 19, y + 26), (x, y + 14)], I1)
        dot(d, x, y + 4, 6, rgb('ff5060'))


def ice_eruption(d):
    # spikes bursting from the ground
    for base, tx, ty, w in ((30, 8, 40, 16), (98, 120, 40, 16), (64, 64, 4, 22), (44, 34, 24, 10), (86, 96, 24, 10)):
        poly(d, [(base - w, 108), (tx, ty), (base + w, 108)], I2)
    poly(d, [(54, 108), (64, 24), (68, 108)], W)
    line(d, [(6, 116), (122, 116)], I3, 18)


def glacial_zone(d):
    # snowflake: persistent frost field
    for i in range(6):
        a = i * 60 - 90
        line(d, [(64, 64), polar(64, 64, 58, a)], I1, 12)
        for s in (-48, 48):
            line(d, [polar(64, 64, 36, a), polar(*polar(64, 64, 36, a), 22, a + s)], I2, 10)
    dot(d, 64, 64, 15, W)


def sennen(d):
    # thousand-year prison: ice pillars closing around a dark victim
    for x, y in ((22, 30), (106, 30)):
        poly(d, [(x - 17, 122), (x - 17, y), (x, y - 26), (x + 17, y), (x + 17, 122)], I2)
        line(d, [(x - 4, y), (x - 4, 108)], I1, 8)
    dot(d, 64, 52, 15, rgb('2a2438'))
    poly(d, [(46, 118), (50, 72), (78, 72), (82, 118)], rgb('2a2438'))
    line(d, [(28, 62), (100, 92)], I1, 9)
    line(d, [(100, 62), (28, 92)], I1, 9)


# --- Benihime: carmine/black (sealed techniques are Kido) ---
C1, C2, C3 = rgb('ff5a72'), rgb('c4123c'), rgb('640c28')
BLACK, WOOD, SKIN = rgb('241820'), rgb('a8743c'), rgb('f0c098')


def cane_draw(d):
    line(d, [(10, 118), (66, 62)], WOOD, 18)
    line(d, [(70, 58), (122, 6)], STEEL, 13)
    line(d, [(56, 48), (80, 72)], C2, 12)
    arc(d, [2, 92, 34, 128], 45, 285, WOOD, 13)


def byakurai(d):
    pts = [(6, 96), (44, 66), (54, 82), (122, 24)]
    line(d, pts, rgb('46a0e6'), 20)
    line(d, pts, W, 9)


def six_rods(d):
    for i in range(6):
        a = i * 60 + 30
        line(d, [polar(64, 64, 14, a), polar(64, 64, 60, a)], rgb('ffdc50'), 14)
    dot(d, 64, 64, 12, W)


def senju_koten_taiho(d):
    # volley of pink light arrows falling together
    for x, y in ((28, 66), (66, 114), (110, 82), (70, 52), (30, 120)):
        line(d, [(x + 16, y - 52), (x, y - 8)], rgb('ff9cd8'), 10)
        shard(d, x + 1, y - 11, 108, 18, 10, W)


def nake(d):
    # crimson crescent wave
    poly(d, [(40, 4), (90, 20), (118, 64), (90, 108), (40, 124), (68, 94), (78, 64), (68, 34)], C2)
    line(d, [(56, 16), (92, 32), (106, 64), (92, 96), (56, 112)], C1, 11)
    for y in (42, 64, 86):
        line(d, [(6, y), (46 if y == 64 else 36, y)], C1, 10)


def shield(d):
    # blood mist shield
    for i in range(10):
        dot(d, *polar(64, 64, 42, i * 36), 18, C2 if i % 2 else C3)
    dot(d, 64, 64, 46, C2)
    ring(d, 64, 64, 30, C1, 12)
    dot(d, 64, 64, 12, W)


def shibari(d):
    # binding net
    for k in (-44, 0, 44):
        line(d, [(64 + k - 56, 8), (64 + k + 56, 120)], C1, 9)
        line(d, [(64 + k + 56, 8), (64 + k - 56, 120)], C1, 9)
    ring(d, 64, 64, 56, C2, 13)


def hiasobi(d):
    # string of explosive beads
    line(d, [(12, 110), (44, 92), (60, 60), (96, 40)], BLACK, 10)
    dot(d, 20, 106, 17, C2)
    dot(d, 52, 76, 20, C2)
    star(d, 92, 38, 40, 19, 8, rgb('ff7a30'))
    dot(d, 92, 38, 13, rgb('ffe08a'))


def dissection(d):
    # scalpel opening a long cut
    line(d, [(10, 98), (42, 116), (118, 100)], C2, 16)
    line(d, [(114, 8), (82, 40)], BLACK, 20)
    poly(d, [(92, 24), (102, 46), (52, 98), (30, 104), (48, 62)], STEEL)


def reconstruction(d):
    # healing cross held by stitches
    poly(d, [(46, 10), (82, 10), (82, 46), (118, 46), (118, 82), (82, 82), (82, 118), (46, 118), (46, 82), (10, 82),
             (10, 46), (46, 46)], C1)
    line(d, [(64, 24), (64, 104)], W, 9)
    for y in (36, 64, 92):
        line(d, [(48, y), (80, y)], W, 9)


def path(d):
    # the ground splits open into a corridor
    poly(d, [(4, 122), (44, 6), (60, 6), (38, 122)], C2)
    poly(d, [(124, 122), (84, 6), (68, 6), (90, 122)], C2)
    for y in (96, 62, 34):
        h = 8 + y * .14
        line(d, [(64 - h, y + h * .7), (64, y - h * .5), (64 + h, y + h * .7)], W, 10)


def final_stitch(d):
    # curved needle pulling crimson thread in a cross stitch
    for x in (18, 52):
        line(d, [(x, 80), (x + 30, 118)], C1, 11)
        line(d, [(x + 30, 80), (x, 118)], C1, 11)
    line(d, [(84, 98), (110, 74), (112, 44)], C2, 10)
    arc(d, [28, 10, 116, 98], 180, 20, STEEL, 15)
    poly(d, [(20, 52), (38, 52), (28, 76)], STEEL)


# --- Nozarashi: raw yellow/black ---
Y1, Y2, Y3 = rgb('fff0a0'), rgb('f8c418'), rgb('a86c08')
INK, IRON = rgb('28222a'), rgb('b0a8a0')


def brutal_cut(d):
    # jagged heavy slash
    poly(d, [(112, 4), (124, 16), (84, 58), (96, 66), (52, 90), (62, 98), (6, 124), (40, 78), (30, 72), (70, 48),
             (62, 40)], Y2)
    line(d, [(114, 14), (20, 112)], W, 8)


def spiritual_pressure(d):
    # jagged aura blasting upwards around a dark silhouette
    poly(d, [(14, 124), (2, 52), (28, 70), (24, 14), (50, 42), (64, 0), (78, 42), (104, 14), (100, 70), (126, 52),
             (114, 124)], Y2)
    dot(d, 64, 62, 15, INK)
    poly(d, [(40, 124), (44, 86), (64, 78), (84, 86), (88, 124)], INK)


def eyepatch(d):
    # torn-off eyepatch over a burst of power
    star(d, 64, 76, 56, 24, 8, Y2)
    line(d, [(4, 6), (50, 38)], IRON, 9)
    line(d, [(124, 46), (90, 44)], IRON, 9)
    poly(d, [(40, 22), (96, 26), (92, 62), (68, 76), (42, 58)], INK)
    dot(d, 66, 44, 8, IRON)


def kendo(d):
    # two fists stacked on a long grip
    poly(d, [(64, 0), (76, 14), (74, 40), (54, 40), (52, 14)], STEEL)
    line(d, [(30, 44), (98, 44)], Y2, 12)
    line(d, [(64, 48), (64, 126)], INK, 18)
    for y in (56, 90):
        d.rounded_rectangle([30, y, 98, y + 26], 10, fill=SKIN)
        for x in (52, 72):
            line(d, [(x, y + 4), (x, y + 22)], rgb('8a5030'), 7)


def cleaver(d, x, y):
    """Nozarashi: huge squared axe blade on a long grip, head centred around (x, y)."""
    line(d, [(x - 58, y + 58), (x, y)], rgb('6a4420'), 14)
    poly(d, [(x - 34, y - 8), (x + 8, y - 46), (x + 46, y - 30), (x + 44, y + 18), (x + 8, y + 36)], IRON)
    line(d, [(x + 10, y - 40), (x + 40, y - 26), (x + 38, y + 14), (x + 10, y + 28)], W, 9)
    line(d, [(x - 34, y - 8), (x + 8, y + 36)], INK, 11)


def nozarashi_cut(d):
    arc(d, [-50, -10, 124, 164], 275, 10, Y2, 16)
    cleaver(d, 66, 58)


def crushing_leap(d):
    # downward impact cracking the ground
    poly(d, [(46, 4), (82, 4), (82, 48), (106, 48), (64, 92), (22, 48), (46, 48)], Y2)
    line(d, [(4, 100), (34, 96), (52, 112), (64, 98), (78, 114), (96, 96), (124, 102)], IRON, 14)
    for x in (12, 116):
        shard(d, x, 74, -90, 22, 9, Y1)


def battle_thirst(d):
    # fanged grin
    d.chord([6, 6, 122, 118], 0, 180, fill=rgb('8a1010'))
    d.rectangle([6, 44, 122, 64], fill=rgb('8a1010'))
    for x in (8, 38, 68, 98):
        poly(d, [(x, 44), (x + 24, 44), (x + 12, 74)], W)
    for x in (30, 68):
        poly(d, [(x, 114), (x + 28, 114), (x + 14, 90)], W)
    line(d, [(8, 14), (48, 32)], Y2, 12)
    line(d, [(120, 14), (80, 32)], Y2, 12)


def drink_nozarashi(d):
    # the blade drinking: a huge red drop falling onto a cleaver edge
    poly(d, [(64, 2), (96, 50), (32, 50)], rgb('e02828'))
    dot(d, 64, 56, 33, rgb('e02828'))
    dot(d, 50, 56, 9, W)
    poly(d, [(8, 92), (30, 108), (64, 96), (98, 108), (120, 92), (110, 124), (18, 124)], Y2)


def berserk_charge(d):
    # horned head rushing sideways
    for y in (34, 66, 98):
        line(d, [(4, y), (38, y)], Y2, 12)
    poly(d, [(46, 34), (88, 26), (116, 60), (108, 100), (74, 114), (46, 86)], rgb('c02418'))
    poly(d, [(60, 36), (46, 2), (82, 28)], Y1)
    poly(d, [(92, 30), (126, 6), (110, 50)], Y1)
    poly(d, [(72, 60), (96, 68), (74, 76)], Y1)
    line(d, [(82, 96), (110, 88)], INK, 10)


def fury(d):
    # raging fist wrapped in red
    star(d, 64, 64, 62, 34, 9, rgb('d82818'))
    d.rounded_rectangle([32, 40, 96, 100], 12, fill=SKIN)
    for x in (48, 64, 80):
        line(d, [(x, 42), (x, 66)], rgb('8a5030'), 7)
    line(d, [(36, 72), (80, 72)], rgb('8a5030'), 8)


def roar(d):
    # shockwaves from an open mouth
    d.ellipse([4, 30, 56, 98], fill=rgb('c02418'))
    d.ellipse([16, 46, 44, 82], fill=INK)
    for x, c in ((64, Y1), (88, Y2), (112, Y3)):
        r = x - 30
        arc(d, [30 - r, 64 - r, 30 + r, 64 + r], 312, 48, c, 12)


def world_cleaver(d):
    # the world split in two by one stroke
    d.pieslice([2, 8, 114, 120], 100, 280, fill=rgb('3870c0'))
    d.pieslice([16, 8, 128, 120], 280, 100, fill=rgb('3870c0'))
    for x, y in ((28, 50), (104, 80)):
        dot(d, x, y, 14, rgb('50b050'))
    line(d, [(84, 2), (58, 56), (72, 70), (44, 126)], INK, 26)
    line(d, [(84, 2), (58, 56), (72, 70), (44, 126)], Y2, 12)


# --- Quincy: blue-white ---
Q1, Q2, Q3 = rgb('d8ecff'), rgb('5aa8ff'), rgb('2452c8')


def arrow(d, x0, y0, x1, y1, c, w=12, head=28):
    a = math.degrees(math.atan2(y1 - y0, x1 - x0))
    line(d, [(x0, y0), polar(x1, y1, head * .7, a + 180)], c, w)
    poly(d, [(x1, y1), polar(x1, y1, head, a + 145), polar(x1, y1, head, a - 145)], W)


def seele_schneider(d):
    # vibrating reishi blade with a short grip
    pts = [(46, 76), (58, 56), (60, 60), (76, 36), (78, 40), (118, 6), (96, 48), (92, 46), (80, 70), (76, 66), (58, 90)]
    poly(d, pts, Q2)
    line(d, [(56, 78), (108, 18)], W, 9)
    line(d, [(14, 116), (46, 84)], Q3, 17)
    line(d, [(36, 62), (68, 96)], Q1, 11)


def licht_regen(d):
    # rain of arrows
    for x, y in ((8, 74), (44, 118), (78, 70)):
        arrow(d, x + 36, y - 66, x, y, Q2, 10, 26)


def hirenkyaku(d):
    # one swift step: winged foot
    poly(d, [(58, 24), (84, 24), (84, 76), (118, 88), (118, 108), (58, 108)], Q1)
    for y, x in ((30, 4), (54, 14), (78, 26)):
        poly(d, [(x, y - 10), (60, y + 4), (60, y + 18), (x + 16, y + 8)], Q2)
    line(d, [(40, 118), (118, 118)], Q3, 12)


def sprenger(d):
    # five-point seal detonating
    pts = [polar(64, 66, 56, -90 + i * 72) for i in range(5)]
    for i in range(5):
        line(d, [pts[i], pts[(i + 2) % 5]], Q2, 9)
    for x, y in pts:
        dot(d, x, y, 12, Q1)
    star(d, 64, 66, 24, 11, 4, W, -45)


def reishi_piercer(d):
    # one long arrow punching through a barrier
    line(d, [(70, 6), (78, 50)], Q3, 18)
    line(d, [(86, 80), (94, 122)], Q3, 18)
    arrow(d, 2, 66, 126, 66, Q2, 18, 42)
    line(d, [(8, 40), (44, 46)], Q1, 9)
    line(d, [(8, 92), (44, 86)], Q1, 9)


def reishi_arsenal(d):
    # bow with a fan of three arrows
    arc(d, [-70, 4, 56, 124], 290, 70, Q3, 15)
    for y in (20, 64, 108):
        arrow(d, 30, 64, 124, y, Q2, 10, 28)


def hirenkyaku_advanced(d):
    # three chained steps (three charges)
    for x, c in ((4, Q3), (44, Q2), (84, Q1)):
        poly(d, [(x, 20), (x + 18, 20), (x + 42, 64), (x + 18, 108), (x, 108), (x + 24, 64)], c)


def reishi_convergence(d):
    # reishi drawn inwards into a core
    for i in range(4):
        a = i * 90 + 45
        poly(d, [polar(64, 64, 30, a), polar(64, 64, 68, a - 20), polar(64, 64, 68, a + 20)], Q2)
    dot(d, 64, 64, 24, Q1)
    dot(d, 64, 64, 12, W)
    for i in range(4):
        dot(d, *polar(64, 64, 48, i * 90), 9, Q3)


ICONS = {
    'ryujin_jakka': [sealed_cut, sealed_sweep, flame_dash, flame_barrage, flame_fan, flame_tornado, jokaku, higashi,
                     minami, steam_cut],
    'hyorinmaru': [front_cut, wide_cut, frost_armor, duel_control, ice_dragon, crescent_chain, sennen, ryusenka,
                   hydra_assault, ice_eruption, glacial_zone],
    'senbonzakura': [petal_cut, petal_stream, petal_convergence, petal_guard, five_cuts, floral_garden, floral_bloom,
                     senkei, ikka_senjinka, hakuteiken],
    'benihime': [cane_draw, byakurai, six_rods, senju_koten_taiho, nake, shield, shibari, hiasobi, dissection,
                 reconstruction, path, final_stitch],
    'nozarashi': [brutal_cut, spiritual_pressure, eyepatch, kendo, nozarashi_cut, crushing_leap, battle_thirst,
                  drink_nozarashi, berserk_charge, fury, roar, world_cleaver],
    'quincy': [seele_schneider, licht_regen, hirenkyaku, sprenger, reishi_piercer, reishi_arsenal, hirenkyaku_advanced,
               reishi_convergence],
}


def contact_sheet(images, target):
    cols = max(len(v) for v in images.values())
    sheet = Image.new('RGBA', (cols * 120 + 8, len(images) * 184), (40, 44, 56, 255))
    d = ImageDraw.Draw(sheet)
    for row, (identity, entries) in enumerate(images.items()):
        d.text((8, row * 184 + 4), identity, fill=W)
        for col, (name, im) in enumerate(entries):
            x, y = col * 120 + 8, row * 184 + 18
            sheet.alpha_composite(im.resize((108, 108), Image.NEAREST), (x, y))
            d.text((x, y + 108), name[:19], fill=W)
            sheet.alpha_composite(im.resize((36, 36), Image.NEAREST), (x + 36, y + 122))  # in-game size check
    sheet.save(target)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--sheet', type=Path, help='also write an enlarged contact sheet to this path')
    args = parser.parse_args()
    images = {}
    for identity, painters in ICONS.items():
        folder = OUT / identity
        folder.mkdir(parents=True, exist_ok=True)
        images[identity] = [(fn.__name__, icon(fn)) for fn in painters]
        for name, im in images[identity]:
            im.save(folder / f'{name}.png')
    if args.sheet:
        contact_sheet(images, args.sheet)
    print(sum(len(v) for v in images.values()), 'icons')


if __name__ == '__main__':
    main()
