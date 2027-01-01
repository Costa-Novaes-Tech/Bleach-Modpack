"""Writes the sword of the Bankai of Hyorinmaru: models/item/hyorinmaru_bankai.json and textures/item/zanpakuto/hyorinmaru_bankai.png. Needs Pillow.
The grip is that of the sealed sword, dot by dot, and the guard is its star of four rays, as big as in ch. 170 (as wide as his head) and with four more between them: in the Bankai it has eight (ch. 170, 208, 234; the anime of today). Bronze gone dark, with a ridge on each ray; the blade is pale steel, not blue.
A model of the game turns each box around one axis only, and that one is taken by the slope of the sword: the rays between the others are steps.
Use: python espada.py <assets/bleachmod>"""
import json, sys
from PIL import Image
A = sys.argv[1]; C = 7.3; E = []  # the height of the guard along the sword
rnd = lambda n: (lambda v: v - int(v))(abs(__import__('math').sin(n * 127.1 + 311.7)) * 43758.5453)

# ---- the picture, 32 x 32: what is not written here is that of the sealed sword ----
old = Image.open(A + '/textures/item/zanpakuto/hyorinmaru_sealed.png').convert('RGBA'); im = old.copy(); put = lambda x, y, c: im.putpixel((x, y), (*[max(0, min(255, round(v))) for v in c], 255)); mix = lambda a, b, k: tuple(p + (q - p) * k for p, q in zip(a, b))
DARK, BRONZE, LIT = (70, 66, 46), (118, 109, 76), (206, 194, 146); STEEL, PALE, SHADE = (204, 216, 230), (246, 250, 255), (162, 177, 198)
for y in range(8):
    for x in range(8):
        put(8 + x, y, mix(BRONZE, DARK if (x + y) % 3 == 0 else LIT, .30 * rnd(x * 7 + y * 31) + (.18 if y < 2 else 0))); put(16 + x, y, mix(LIT, BRONZE, .35 * rnd(x * 5 + y * 17)))  # the bronze, and its ridge
        d = abs(abs(x - 3.5) - abs(y - 3.5)); put(24 + x, y, mix(LIT, BRONZE, min(1, d * .9)) if d < 1.2 else mix(BRONZE, DARK, .25 + .3 * rnd(x * 3 + y * 11)))  # the same with the ridge across: for the rays between the others
        put(8 + x, 8 + y, mix(STEEL, PALE, .4 * rnd(x + y * 9))); put(16 + x, 8 + y, mix(PALE, (255, 255, 255), rnd(x * 3 + y))); put(24 + x, 8 + y, mix(SHADE, (112, 126, 148), rnd(x * 9 + y * 2)))
for k in range(4):  # the blade, in four lengths side by side: the back darker, a wavy line of temper by the edge, and light that crosses it aslant
    for y in range(16):
        for x in range(4):
            l = k * 16 + y; c = (SHADE, STEEL, STEEL, PALE)[x]; c = mix(c, PALE, .55) if x == 2 and (l // 3) % 2 == 0 else c; c = mix(c, (255, 255, 255), .75) if (l + x * 2) % 23 in (3, 4) else c; put(8 + k * 4 + x, 31 - y, mix(c, STEEL, .15 * rnd(l * 5 + x)))
im.save(A + '/textures/item/zanpakuto/hyorinmaru_bankai.png', optimize=True)

# ---- the boxes ----
BR, RIB, DIAG, WRAP, SPINE, EDGE = [4, 0, 8, 4], [8, 0, 12, 4], [12, 0, 16, 4], [0, 0, 4, 14], [12.5, 4.5, 15.5, 7.5], [8.5, 4.5, 11.5, 7.5]
def box(name, a, b, uv, flat=None, uvs=None):
    E.append({'name': name, 'from': [round(v, 3) for v in a], 'to': [round(v, 3) for v in b], 'rotation': {'origin': [8, 8, 8], 'axis': 'z', 'angle': -45}, 'faces': {f: {'uv': (uvs or {}).get(f, flat if flat and f in ('up', 'down') else uv), 'texture': '#s'} for f in ('north', 'east', 'south', 'west', 'up', 'down')}})
box('wrapped_handle', (7.35, .5, 7.35), (8.65, 7, 8.65), WRAP, BR); box('pommel', (7.2, 0, 7.2), (8.8, .7, 8.8), BR)
box('four_point_tsuba_heart', (6.75, C - .34, 6.75), (9.25, C + .34, 9.25), BR)
RAY = ((1.25, 2.15, .66, .27), (2.15, 3.05, .46, .23), (3.05, 3.9, .28, .18), (3.9, 4.7, .12, .13))  # from, to, half the width, half the height
for s, along in ((1, 0), (-1, 0), (1, 2), (-1, 2)):
    def ray(name, a, b, w, h, uv, lift=0.):
        lo, hi = [0, C - h + lift, 0], [0, C + h + lift, 0]; lo[along], hi[along] = (8 + a, 8 + b) if s > 0 else (8 - b, 8 - a); lo[2 - along], hi[2 - along] = 8 - w, 8 + w; box(name, lo, hi, uv)
    for i, (a, b, w, h) in enumerate(RAY): ray('four_point_tsuba_' + ('point' if i == 3 else 'ray'), a, b, w, h, BR)
    ray('four_point_tsuba_rib', .95, 4.1, .10, .40, RIB)
for sx in (1, -1):
    for sz in (1, -1):
        for i, (c, w, h) in enumerate(((1.35, .46, .21), (1.78, .34, .18), (2.14, .23, .14), (2.42, .13, .11))): x, z = 8 + sx * c, 8 + sz * c; box('second_star_tsuba_' + ('point' if i == 3 else 'ray'), (x - w, C - .10 - h, z - w), (x + w, C - .10 + h, z + w), BR, DIAG)
box('collar_of_the_blade', (7.38, C + .34, 7.62), (8.52, 8.55, 8.38), BR)
CUTS = ((7.7, 13, 7.47), (13, 18, 7.57), (18, 23, 7.77), (23, 26.5, 8.12))  # the curve of before: same length, same point
for k, (a, b, x) in enumerate(CUTS):
    u = 4 + 2 * k; face = [u + 2, 8, u, 16]; box('blade_surface', (x, a, 7.8), (x + .96, b, 8.2), [4.5, 4.5, 7.5, 7.5], uvs={'north': [u, 8, u + 2, 16], 'south': face}); box('single_cutting_edge', (x - .12, a, 7.97), (x + .02, b, 8.03), EDGE); box('blunt_spine', (x + .94, a, 7.75), (x + 1.08, b, 8.25), SPINE)
P = [4.5, 4.5, 7.5, 7.5]; box('asymmetric_kissaki', (8.28, 26.5, 7.8), (9.2, 27.2, 8.2), P); box('asymmetric_kissaki', (8.56, 27.2, 7.84), (9.2, 27.75, 8.16), P); box('spine_tip', (8.86, 27.75, 7.88), (9.2, 28.2, 8.12), EDGE)
out = '{\n  "parent": "bleachmod:item/ryujin_katana_handheld",\n  "textures": ' + json.dumps({'s': 'bleachmod:item/zanpakuto/hyorinmaru_bankai', 'particle': 'bleachmod:item/zanpakuto/hyorinmaru_bankai'}) + ',\n  "elements": [\n' + ',\n'.join('    ' + json.dumps(e) for e in E) + '\n  ]\n}\n'
open(A + '/models/item/hyorinmaru_bankai.json', 'w').write(out); print(len(E), 'boxes')
