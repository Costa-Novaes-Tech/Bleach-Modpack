"""Writes the item model of the sealed Nozarashi after the boxes of the first drawing (espada.py and base.katana), with the shape of the War: bandaged grip with a loose end, a long ribbed guard, a narrow dark blade with what is left of its edge, bright.
Keeps where each view holds it and the two overrides. Use: python modelo.py <assets/bleachmod/models/item/nozarashi.json>"""
import json, math, sys
P = sys.argv[1]; m = json.load(open(P)); K = .8  # sixteenths of the model for each pixel of the drawing: 1.9 blocks in the hand
HAND = 3.8
T = {'wrap': (0, 0, 4, 16), 'guard': (4, 0, 12, 4), 'dark': (4, 4, 12, 6), 'blade': (12, 0, 16, 16), 'white': (4, 6, 8, 16), 'spine': (8, 6, 12, 16)}  # in sixteenths of the picture
L = [('grip', (-.62, -.62, -5.2), (.62, .62, 3.3), 'wrap'), ('pommel', (-.72, -.72, -5.7), (.72, .72, -5.0), 'wrap'),
     ('loose_end', (-.10, -.18, -7.3), (.26, .18, -5.6), 'wrap'), ('loose_end', (.12, -.17, -9.0), (.48, .17, -7.2), 'wrap'), ('loose_end', (.45, -.16, -10.0), (1.3, .16, -8.8), 'wrap')]
# the guard: a long spindle of canes that run along it, widest nearer the hand, with a dark ring at each end (War, ep. 5)
G0, G1, SLICES = 2.9, 8.3, 15
def belly(z): q = (z - G0) / (G1 - G0); return .60 + .80 * min(q / .36, (1 - q) / .64) ** .92
for k in range(SLICES):
    a, b = G0 + (G1 - G0) * k / SLICES, G0 + (G1 - G0) * (k + 1) / SLICES; r = belly((a + b) / 2); L += [('guard', (-r, -r * .50, a), (r, r * .50, b), 'canes'), ('guard', (-r * .66, -r * .80, a), (r * .66, r * .80, b), 'canes')]
L += [('guard_ring', (-.76, -.60, 2.65), (.76, .60, 2.95), 'dark'), ('guard_ring', (-.76, -.46, 8.2), (.76, .46, 8.65), 'dark')]
# the blade: one curve in many short pieces, dark; only what is left of the edge is bright
B0, B1, PIECES = 8.4, 28.7, 17
def bend(z): return 1.26 * max(0., (z - 7.) / 21.7) ** 1.75
for k in range(PIECES):
    a, b = B0 + (B1 - B0) * k / PIECES, B0 + (B1 - B0) * (k + 1) / PIECES; d = bend((a + b) / 2); L += [('blade', (-.60 + d, -.19, a), (.40 + d, .19, b), 'blade'), ('spine', (.36 + d, -.25, a), (.68 + d, .25, b), 'spine')]
L += [('point', (.84, -.17, 28.6), (1.84, .17, 29.3), 'blade'), ('point', (1.16, -.15, 29.2), (1.90, .15, 29.75), 'blade'), ('tip', (1.50, -.13, 29.65), (1.92, .13, 30.1), 'white')]
# the edge, eaten: pieces of every length and depth, and holes between them down to the dark (War, ep. 9 and 20)
z, k, CHIP = 8.8, 0, (1.5, .55, 1.1, .7, 1.9, .5, .9, 1.35, .6, 1.15, .45, 1.6, .8, 1.0, .5, 1.3, .75, .9); DEEP = (.30, .17, .36, .22, .32, .14, .38, .26, .18, .34); HOLE = (.22, .35, .16, .28, .42, .2)
while z < 28.2:
    e = min(28.5, z + CHIP[k % len(CHIP)]); d = bend((z + e) / 2); L.append(('edge', (-.60 - DEEP[k % len(DEEP)] + d, -.10, z), (-.52 + d, .10, e), 'white')); z = e + HOLE[k % len(HOLE)]; k += 1
def element(i, name, lo, hi, t):
    f = lambda p: (8 + p[0] * K, HAND + p[2] * K, 8 + p[1] * K); a, b = f(lo), f(hi); w, h, d = (b[k] - a[k] for k in range(3)); u0, v0, u1, v1 = T.get(t, T['guard']); off = (i * 2.3) % 3
    def uv(x, y): sx, sy = min(u1 - u0, x * 2), min(v1 - v0, y * 2); oy = min(off, v1 - v0 - sy); return [round(v, 3) for v in (u0, v0 + oy, u0 + sx, v0 + oy + sy)]
    faces = {'north': uv(w, h), 'south': uv(w, h), 'east': uv(d, h), 'west': uv(d, h), 'up': uv(w, d), 'down': uv(w, d)}
    if t == 'canes': lo_, hi_ = (4 * (G1 - v) / (G1 - G0) for v in (hi[2], lo[2])); front, edge_ = [4, lo_, 9, hi_], [9, lo_, 12, hi_]; faces = {k: [round(v, 3) for v in (front if k in ('north', 'south') else edge_)] for k in faces}; faces['up'] = faces['down'] = [4, 4, 6, 5]  # the same canes on every slice, so that they meet at the ends
    if t == 'blade': faces['south'] = [12, faces['south'][1], 15, faces['south'][3]]; faces['north'] = [15, faces['south'][1], 12, faces['south'][3]]  # the whole width of the picture: clear by the edge, dark by the spine
    return {'name': name, 'from': [round(v, 3) for v in a], 'to': [round(v, 3) for v in b], 'rotation': {'angle': -45, 'axis': 'z', 'origin': [8, 8, 8]}, 'faces': {k: {'uv': v, 'texture': '#sealed'} for k, v in faces.items()}}
m['textures'] = {'sealed': 'bleachmod:item/zanpakuto/nozarashi_sealed', 'particle': 'bleachmod:item/zanpakuto/nozarashi_sealed'}; m['elements'] = [element(i, *b) for i, b in enumerate(L)]
out = {k: m[k] for k in ('gui_light', 'textures', 'display', 'elements', 'overrides')}; rows = lambda v: '[\n  ' + ',\n  '.join(json.dumps(e) for e in v) + '\n ]'; open(P, 'w').write('{\n ' + ',\n '.join(json.dumps(k) + ': ' + (rows(v) if k == 'elements' else json.dumps(v)) for k, v in out.items()) + '\n}\n'); print(len(m['elements']), 'boxes; longest', round((30.1 + 10) * K / 16 * 1.15 * .9375, 2), 'blocks with the loose end')
