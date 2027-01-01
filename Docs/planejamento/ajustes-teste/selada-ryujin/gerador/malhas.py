"""Sculpts the meshes of the sealed Ryujin Jakka in Blender (no window, no render) and packs them in one small file, with the tools of the sealed Senbonzakura: dry brush and stone.
Along a rail: x from 0 to 1, y across the stroke, z out of it. Spikes: x up from the ground, y wide, z thick. Burst: z is the way of the blow.
Channels per vertex: heat (colour), last (0 tears first, 1 tears last), flex (always 0: earth carries the colour of the ground there), ink (width of the outline there).
Use: python malhas.py <assets/bleachmod/kido/ryujin.kdm> [preview.jpg]"""
import os, sys
TOOLS = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../selada-senbonzakura/gerador/malhas.py'); SOURCE = open(TOOLS).read(); HEAD, TAIL = SOURCE.split('# ---- 1. the flat cut')[0], SOURCE.split("keep('blow', r)")[1]
exec(HEAD)
def bump(s, k=.7): return max(0., math.sin(math.pi * min(1, max(0, s)))) ** k

# ---- one hair of the brush, flat: it starts and ends at a point, and is dry in the middle where the paint ran out ----
def hair(name, n, lean=.5):
    r = Raw()
    def at(i, j):
        s = i / (n - 1); y = 2 * j - 1; w = bump(.02 + .96 * s ** (1.25 - .5 * lean), .62); return (s, y * w, 0), (s * 6, y * .035), (1, .30 + .52 * bump(s, .8) - .10 * (.5 + .5 * math.sin(s * 23)), 0, 0)
    r.grid(n, 2, at); keep(name, r)
hair('ry_hair', 10); hair('ry_hair_far', 6)

# ---- the edge of the blade in the air: thin all the way, widest near the point, with a dark border ----
def edge(name, n, sides):
    r = Raw(); ring = [(1, 0), (0, .5), (-1, 0), (0, -.5)] if sides == 4 else [(1, 0), (-.6, .5), (-.6, -.5)]
    def at(i, j):
        s = i / (n - 1); w = (.04 + .96 * s ** .8) * (1 - max(0, (s - .93) / .07) ** 2) + .01; c = ring[j % sides]; return (s, c[0] * w, c[1] * w), (s * 7, j / sides * .5), ((1 if c[0] >= 0 else .5), .12 + .80 * s, 0, .35 + .65 * bump(.1 + .85 * s))
    r.grid(n, sides + 1, at); keep(name, r)
edge('ry_edge', 17, 4); edge('ry_edge_far', 9, 3)

# ---- the opening of a body, from head (0) to foot (1): narrow above, widest over the chest and the belly, and a ragged lip ----
def rift(name, n):
    r = Raw()
    def at(i, j):
        s = i / (n - 1); y = 2 * j - 1; w = bump(.04 + .80 * s, .8) * (1 + .07 * math.sin(s * 31 + 2 * y) * bump(s)); return (s, y * w, 0), (s * 4, y * .05), (1, .5 + .4 * s, 0, 0)
    r.grid(n, 2, at); keep(name, r)
rift('ry_rift', 18)

# ---- earth that stands up for a moment: torn blades, dark at the foot and white at the tip, each one leaning its own way (155) ----
for q in range(3):
    r = Raw(); n = 6; lean = (.22, -.16, .30)[q]; teeth = (.30, .42, .22)[q]
    def at(i, j):
        s = i / (n - 1); w = (1 - s) ** (1.05 + .15 * q) * (1 + teeth * math.sin(s * 9 + q * 2.1) * (1 - s)) + .006; c = [(1, -.12), (-1, -.12), (-.1, .42)][j % 3]; return (s, c[0] * w + lean * s * s, c[1] * w - .10 * s * s), (s * 1.3 + q * .4, c[0] * .12), (.18 + 1.05 * s + (.10 if j % 3 == 2 else 0), .40 + .42 * s, 0, .45 + .55 * (1 - s))
    r.grid(n, 4, at); keep(f'ry_spike{q}', r)

# ---- what a fist leaves in the air: a brush crushed on the paper. Spikes around the way of the blow, bent back to who strikes; the inside goes first ----
def burst(name, many, seed, back):
    r = Raw()
    for k in range(many):
        a = TAU * (k + .7 * rnd(k, seed)) / many; L = .45 + .55 * rnd(k * 3, seed) ** 1.3; w = .075 * (.5 + .8 * rnd(k * 5, seed)); b = back * (.5 + rnd(k * 7, seed)); out_ = Vector((math.cos(a), math.sin(a), -b)).normalized(); side = Vector((-math.sin(a), math.cos(a), 0)); up = out_.cross(side)
        def at(i, j):
            s = (.13, .45, 1)[i]; g = (w * .55, w, .002)[i]; c = [(1, 0), (-.5, .8), (-.5, -.8)][j % 3]; p = out_ * (s * L) + side * (c[0] * g) + up * (c[1] * g); return tuple(p), (s * 2 + k * .3, c[0] * .1), ((1 if j % 3 != 1 else .5), .04 + .92 * s * L, 0, (.6, 1, .25)[i])
        r.grid(3, 4, at)
    keep(name, r)
burst('ry_burst', 22, 3, .34); burst('ry_burst_far', 10, 5, .34)

# ---- what breaks: slabs with uneven corners, thin, some of them ink ----
SHAPES = [[(-1.0, -.17), (.07, -.50), (1.0, .04), (-.18, .36)], [(-.90, -.34), (.55, -.44), (.96, .30), (-.55, .42)], [(-.72, -.50), (.30, -.62), (.80, .10), (-.10, .60)]]
for q, C in enumerate(SHAPES):
    r = Raw(); r.grid(4, 5, lambda i, j: ((C[j % 4][0] * (i in (1, 2)), C[j % 4][1] * (i in (1, 2)), .07 * (-1 if i < 2 else 1)), (i * .5 + q, j * .3), ((1, .80, 1, .55)[j % 4], .5, 0, 1))); keep(f'ry_chip{q}', r, flat=True)
# ---- a bit of the floor ----
r = Raw(); S = [(-1, -.8), (.9, -1), (1, .85), (-.85, 1)]
r.grid(4, 5, lambda i, j: ((S[j % 4][0] * (i in (1, 2)), S[j % 4][1] * (i in (1, 2)), .85 * (-1 if i < 2 else 1)), (i, j), ((.9, .5, .25, .7)[j % 4], .5, 0, 1))); keep('ry_stone', r, flat=True)

if len(sys.argv) > 2:  # what each one looks like, to correct before the game opens
    from PIL import Image, ImageDraw
    im = Image.new('RGB', (1500, 620), (116, 116, 124)); d = ImageDraw.Draw(im)
    def show(name, ox, oy, kx, ky, axes=(0, 1)):
        P, N, U, C, Q = MESHES[name]
        for q in sorted(Q, key=lambda q: P[list(q), 2].mean()): h = C[list(q), 0].mean(); d.polygon([(ox + P[i][axes[0]] * kx, oy - P[i][axes[1]] * ky) for i in q], fill=(246, 242, 234) if h > .62 else (217, 205, 182) if h > .36 else (168, 149, 122), outline=(23, 19, 16))
    for i, n in enumerate(('ry_hair', 'ry_edge', 'ry_rift')): show(n, 20, 40 + i * 70, 620, 22)
    for i in range(3): show(f'ry_spike{i}', 740 + i * 130, 200, 40, 160, (1, 0)); show(f'ry_chip{i}', 1160 + i * 120, 90, 50, 50)
    show('ry_burst', 640, 430, 150, 150); show('ry_burst_far', 980, 430, 150, 150); show('ry_stone', 1260, 430, 50, 50); im.save(sys.argv[2], quality=92)
sys.argv = sys.argv[:2]; exec(TAIL)
