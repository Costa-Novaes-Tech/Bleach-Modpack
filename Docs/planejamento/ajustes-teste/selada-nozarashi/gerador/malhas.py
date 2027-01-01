"""Sculpts the meshes of the sealed Nozarashi in Blender (no window, no render) and packs them in one small file, with the tools of the sealed Senbonzakura.
Along a rail: x from 0 to 1, y across the piece, z towards who looks. The ink of each flat piece is a wider one at z = -1, which the game lays a little behind.
Channels per vertex: heat (colour), last (0 tears first, 1 tears last), flex (0), ink (width of the outline of what is solid).
Use: python malhas.py <assets/bleachmod/kido/nozarashi.kdm>"""
import os, sys
TOOLS = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../selada-senbonzakura/gerador/malhas.py'); SOURCE = open(TOOLS).read(); HEAD, TAIL = SOURCE.split('# ---- 1. the flat cut')[0], SOURCE.split("keep('blow', r)")[1]
exec(HEAD)
def n1(x, seed=0): i = math.floor(x); f = x - i; f = f * f * (3 - 2 * f); return rnd(i, seed) * (1 - f) + rnd(i + 1, seed) * f

def flat(name, n, width, heat, last, across=(-1, .25, 1), uv=(6, .12)):
    """One strip: width(s) gives both sides at each place, heat(s, y) its colour."""
    r = Raw()
    def at(i, j): s = i / (n - 1); y = across[j]; lo, hi = width(s); return (s, hi * y if y > 0 else lo * y, 0), (s * uv[0], y * uv[1]), (heat(s, y), last(s), 0, 0)
    r.grid(n, len(across), at); keep(name, r)
def inkof(name, n, width, last, wider, uv=(6, .12)):
    r = Raw()
    def at(i, j): s = i / (n - 1); y = (-1, 1)[j]; lo, hi = width(s); w = (hi if y > 0 else lo) + wider(s); return (s, y * w, -1), (s * uv[0], y * uv[1]), (0, last(s), 0, 0)
    r.grid(n, 2, at); keep(name, r)

# ---- the rim of the cut: 0 is at the blade. Bitten by the chips of the edge, never even (308) ----
def rim(s, L=6.):
    w = min(1, s * 7 + .12) * (1 - s) ** .55; x = s * L; saw = lambda k: min(1.2, max(.22, .42 + .58 * n1(x * 5.2, k) + .35 * (n1(x * 13, k + 5) - .5))) * (.30 if n1(x * 3.1, k + 9) > .80 else 1)
    return w * (.55 + .45 * saw(3)) + .004, w * saw(8) + .004
for name, n in (('nz_rim', 46), ('nz_rim_far', 16)):
    flat(name, n, rim, lambda s, y: 1 if abs(y) < .5 else .50, lambda s: .96 - .80 * s); inkof(name + '_ink', n, rim, lambda s: .96 - .72 * s, lambda s: .17 * min(1, 3 * min(1, s * 7 + .12) * (1 - s) ** .55 + .1))

# ---- what it leaves on a body ----
def tear(s): e = 2 * s - 1; w = max(0, math.cos(e * 1.5)) ** 1.1; return w * (.55 + .45 * n1(s * 11, 4)) + .01, w * (.40 + .75 * n1(s * 9, 7)) + .01
flat('nz_tear', 20, tear, lambda s, y: 1 if abs(y) < .5 else .55, lambda s: .25 + .6 * math.sin(math.pi * s), uv=(3, .1)); inkof('nz_tear_ink', 20, tear, lambda s: .3 + .6 * math.sin(math.pi * s), lambda s: .34 * max(0, math.cos((2 * s - 1) * 1.5)) ** .5, uv=(3, .1))

# ---- a crack in the floor: widest where it begins ----
def crack(s): w = lerp(1, .12, s) * min(1, .35 + s * 9); return w * (.6 + .6 * n1(s * 13, 2)), w * (.6 + .6 * n1(s * 12, 6))
flat('nz_crack', 18, crack, lambda s, y: 1 if abs(y) < .5 else .6, lambda s: .85 - .5 * s, across=(-1, 0, 1), uv=(4, .1))

# ---- licks of reiatsu: narrow, split, hottest in the middle of the foot; the smaller ones come out of the side (113, 310) ----
LOBES = ((1., 1., 0., 0.), (.62, .62, .85, .10), (.48, .50, -.95, .22))
def lick(name, n, lobes, seed, core):
    ink, r = Raw(), Raw()
    for j, (hk, wk, dx, z0) in enumerate(lobes):
        def body(s): return wk * ((1 - s) ** .85 * (.82 + .30 * math.sin(s * 9 + seed * 2 + j)) * min(1, s * 7 + .45)) + .012
        mid = lambda s: dx * (1 - .5 * s); up = lambda s: min(1, z0 + s * hk * (1 - z0 * .4))
        r.grid(n, 3, lambda i, k: ((up(i / (n - 1)), mid(i / (n - 1)) + (-1, .1, 1)[k] * body(i / (n - 1)), .02 * j), (i / (n - 1) * 2.2 + j * .7 + seed, (k - 1) * .14 + j * .3), ((.44 if k != 1 else .80) - .26 * max(0, i / (n - 1) - .35), .98 - .66 * (i / (n - 1)) ** 1.4, 0, 0)))
        ink.grid(n, 2, lambda i, k: ((min(1, up(i / (n - 1)) * 1.015), mid(i / (n - 1)) + (-1, 1)[k] * (body(i / (n - 1)) + .24 * min(1, body(i / (n - 1)) / (.25 * wk))), -1), (i / (n - 1) * 2.2 + j * .7 + seed, (k * 2 - 1) * .18 + j * .3), (0, 1 - .52 * (i / (n - 1)) ** 1.4, 0, 0)))
    if core: m = max(4, n // 2 + 1); r.grid(m, 2, lambda i, k: ((.03 + .55 * i / (m - 1), (-1, 1)[k] * .40 * (1 - i / (m - 1)) ** .8, .30), (i / (m - 1) * 1.4 + seed, (k * 2 - 1) * .05), (1, .9 - .3 * i / (m - 1), 0, 0)))
    keep(name, r); keep(name.replace('tongue', 'tongue_ink').replace('lick', 'lick_ink'), ink)
for q in range(3): lick(f'nz_tongue{q}', 9, [(a, b, c * (-1 if q == 1 else 1), d) for a, b, c, d in LOBES[:3 - (q == 2)]], q, True)
for q in range(2): lick(f'nz_lick{q}', 5, [(a, b, c * (-1 if q else 1), d) for a, b, c, d in LOBES[:2]], q + 3, False)

# ---- the beam: a pale heart, a wide yellow body, a dark border; its sides are never still ----
def side(s, k): return 1 + .42 * (n1(s * 17, k) - .5) + .26 * (n1(s * 46, k + 5) - .5) + .5 * math.exp(-s * 24)
ACROSS = (-1, -.86, -.62, -.34, -.24, 0, .24, .34, .62, .86, 1); HEATS = (.20, .36, .46, .62, .96, 1, .96, .62, .46, .36, .20)
r = Raw(); r.grid(24, len(ACROSS), lambda i, j: ((i / 23, ACROSS[j] * (side(i / 23, 3) if ACROSS[j] < 0 else side(i / 23, 8)), 0), (i / 23 * 15 * .8, ACROSS[j] * .5), (HEATS[j], (.95 - .25 * abs(ACROSS[j])) * (1 if i < 20 else max(0, (23 - i) / 3)), 0, 0))); keep('nz_beam', r)
r = Raw(); r.grid(24, 2, lambda i, j: ((i / 23, (-1, 1)[j] * (side(i / 23, (3, 8)[j]) + .13), -1), (i / 23 * 12, j), (0, .62 * (1 if i < 20 else max(0, (23 - i) / 3)), 0, 0))); keep('nz_beam_ink', r)

# ---- a long hair: for what goes around him, where one of few pieces would have corners ----
def strand(s): return max(0, math.sin(math.pi * (.02 + .96 * s ** 1.1))) ** .62
flat('nz_hair', 30, lambda s: (strand(s), strand(s)), lambda s, y: 1, lambda s: .30 + .52 * math.sin(math.pi * s) ** .8 if 0 < s < 1 else .3, across=(-1, 1), uv=(9, .035))

# ---- a slab of the floor, with uneven corners: light on top, dark under ----
for q, C in enumerate((((-1, -.9), (.95, -1), (1, .86), (-.82, 1)), ((-.9, -1), (1, -.82), (.86, 1), (-1, .9)))):
    r = Raw()
    def at(i, j): inner = i in (1, 2); c = C[j % 4]; return ((c[0] * inner, (-1 if i < 2 else 1) * (1 + .12 * (j % 2)), c[1] * inner), (c[0] * .5 + i, c[1] * .5), ((.12, .35, .78, .96)[i], .5, 0, 1))
    r.grid(4, 5, at); keep(f'nz_slab{q}', r, flat=True)
sys.argv = sys.argv[:2]; exec(TAIL)
