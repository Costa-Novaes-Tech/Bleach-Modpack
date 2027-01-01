"""Writes the item model of the sealed Nozarashi from the boxes of the approved drawing (espada.py and base.katana): bandaged grip with a loose end, a long ribbed guard, a narrow pale blade with a dark spine and what is left of its edge.
Keeps where each view holds it and the two overrides. Use: python modelo.py <assets/bleachmod/models/item/nozarashi.json>"""
import json, sys
P = sys.argv[1]; m = json.load(open(P)); K = .8  # sixteenths of the model for each pixel of the drawing: 1.9 blocks in the hand
HAND = 3.8
T = {'wrap': (0, 0, 4, 16), 'guard': (4, 0, 12, 4), 'dark': (4, 4, 12, 6), 'blade': (12, 0, 16, 16), 'white': (4, 6, 8, 16), 'spine': (8, 6, 12, 16)}  # in sixteenths of the picture
L = [('grip', (-.62, -.62, -5.2), (.62, .62, 3.3), 'wrap'), ('pommel', (-.72, -.72, -5.7), (.72, .72, -5.0), 'wrap'),
     ('loose_end', (-.10, -.18, -7.3), (.26, .18, -5.6), 'wrap'), ('loose_end', (.12, -.17, -9.0), (.48, .17, -7.2), 'wrap'), ('loose_end', (.45, -.16, -10.0), (1.3, .16, -8.8), 'wrap')]
L += [('guard', (-r, -r * .8, a), (r, r * .8, b), 'guard') for a, b, r in ((3.2, 3.8, .85), (3.8, 4.5, 1.25), (4.5, 5.3, 1.55), (5.3, 6.0, 1.25), (6.0, 6.6, .85))] + [('guard_ring', (-1.45, -1.17, z - .07), (1.45, 1.17, z + .07), 'dark') for z in (4.5, 5.3)]
S = [(6.5, 11, 0.), (11, 15.5, .10), (15.5, 19.5, .28), (19.5, 23.2, .54), (23.2, 26.4, .88), (26.4, 28.6, 1.24)]
for a, b, d in S: L += [('blade', (-.62 + d, -.20, a), (.36 + d, .20, b), 'blade'), ('spine', (.30 + d, -.26, a), (.66 + d, .26, b), 'spine')]
L += [('point', (.90, -.18, 28.5), (1.75, .18, 29.4), 'blade'), ('tip', (1.25, -.14, 29.3), (1.80, .14, 30.1), 'white')]
for a, b in ((6.9, 8.6), (9.2, 10.9), (11.3, 13.7), (14.5, 15.4), (15.8, 18.1), (18.6, 19.4), (20.2, 22.9), (23.4, 24.3), (25.0, 26.3), (26.7, 28.3)): d = [q[2] for q in S if q[0] <= a + .01][-1]; L.append(('edge', (-.98 + d, -.10, a), (-.58 + d, .10, b), 'white'))
def element(i, name, lo, hi, t):
    f = lambda p: (8 + p[0] * K, HAND + p[2] * K, 8 + p[1] * K); a, b = f(lo), f(hi); w, h, d = (b[k] - a[k] for k in range(3)); u0, v0, u1, v1 = T[t]; off = (i * 2.3) % 3
    def uv(x, y): sx, sy = min(u1 - u0, x * 2), min(v1 - v0, y * 2); oy = min(off, v1 - v0 - sy); return [round(v, 3) for v in (u0, v0 + oy, u0 + sx, v0 + oy + sy)]
    faces = {'north': uv(w, h), 'south': uv(w, h), 'east': uv(d, h), 'west': uv(d, h), 'up': uv(w, d), 'down': uv(w, d)}
    return {'name': name, 'from': [round(v, 3) for v in a], 'to': [round(v, 3) for v in b], 'rotation': {'angle': -45, 'axis': 'z', 'origin': [8, 8, 8]}, 'faces': {k: {'uv': v, 'texture': '#sealed'} for k, v in faces.items()}}
m['textures'] = {'sealed': 'bleachmod:item/zanpakuto/nozarashi_sealed', 'particle': 'bleachmod:item/zanpakuto/nozarashi_sealed'}; m['elements'] = [element(i, *b) for i, b in enumerate(L)]
out = {k: m[k] for k in ('gui_light', 'textures', 'display', 'elements', 'overrides')}; open(P, 'w').write(json.dumps(out, indent=1) + '\n'); print(len(m['elements']), 'boxes; longest', round((30.1 + 10) * K / 16 * 1.15 * .9375, 2), 'blocks with the loose end')
