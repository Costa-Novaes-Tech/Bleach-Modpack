"""Sculpts the meshes of the sealed Hyorinmaru in Blender (no window, no render) and packs them in one small file, with the tools of the sealed Senbonzakura.
On the ground: x ahead of him, z to the side, in blocks, flat. Along a rail: x from 0 (behind) to 1 (ahead), y up, z to the side. On the blade: x from guard to point, y out of its back, z across.
Channels per vertex: heat (colour), last (0 tears first, 1 tears last), flex (how much it trembles), ink (width of the outline there).
Use: python malhas.py <assets/bleachmod/kido/hyorinmaru.kdm> [preview.jpg]"""
import os, sys
TOOLS = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../selada-senbonzakura/gerador/malhas.py'); SOURCE = open(TOOLS).read(); HEAD, TAIL = SOURCE.split('# ---- 1. the flat cut')[0], SOURCE.split("keep('blow', r)")[1]
exec(HEAD)
def bump(s, k=.7): return max(0., math.sin(math.pi * min(1, max(0, s)))) ** k

# ---- frost on the ground: the plume that frost draws on a window, wide and soft. A flat sheet; the material tears it along its own fibres, and here is only where they run (the texture goes out and ahead from the middle)
# and how much of it holds: whole in the middle, only loose fibres at the border. Nothing forks and there is no line to follow, so it is never a bolt. To melt it is to tear it more ----
def half1(y): return (.7 + .35 * y) * .56
def half2(y): return .17 + .105 * y
def plume(name, L, half, n, m, seed, core=.90, lean=1., dens=2.5, soft=.11, swept=False):
    r = Raw()
    def at(i, j):
        y = -.15 + (L + .45) * i / (n - 1); v = 2 * j / (m - 1) - 1; h = half(max(0, y)) * min(1, .4 + max(0, y) / .8) * (1 + .10 * math.sin(y * 2.3 + v + seed) + .07 * math.sin(y * 5.1 + 2 * v)); z = v * h; a = math.sqrt(z * z + soft * soft) - soft
        last = core * (1 - max(0, min(1, (abs(v) - .12) / .88)) ** 1.3) * min(1, max(0, (y + .15) / .5)) * min(1, max(0, (L + .28 - y) / 1.1)) ** .7
        if swept: return (y, 0, z), (y * 1.1 + seed, (z * 1.7 - .16 * y + .05 * math.sin(y * 1.7 + seed)) / dens + seed * .37), (.62, last, 0, 0) # brushed by the wind: every fibre goes the same way, along the sweep, so it has no quill
        return (y, 0, z), (a * 1.6 + y * .35 + seed, (y - lean * a - .22 * a * a) / dens + .10 * math.tanh(z * 4) + seed * .37), (.62, last, 0, 0)
    r.grid(n, m, at); keep(name, r, weld=1e-4)
plume('plume', 4.7, half1, 28, 17, 0); plume('plume_far', 4.7, half1, 13, 7, 0)
for q in range(2): plume(f'comb{q}', 4.75, half2, 23, 13, 1 + q, .92, swept=True)
plume('comb_far', 4.75, half2, 11, 7, 1, .92, swept=True)

# ---- the white bloom under it, that has no border: heat is how much of it there is ----
def film(name, L, half, n, m, seed):
    r = Raw()
    def at(i, j):
        u, v = i / (n - 1), 2 * j / (m - 1) - 1; y = -.12 + (L + .25) * u; h = half(max(0, y)) * .98 * (.86 + .3 * fbm((y * 1.3, v * 2 + seed, 1)))
        return (y, 0, v * h), (y, v * h), (bump(u * .93 + .055, .5) * (1 - abs(v) ** 1.8) ** 1.0, .9, 0, 0)
    r.grid(n, m, at); keep(name, r)
film('bloom', 4.7, half1, 16, 7, 1); film('bloom_comb', 4.75, half2, 13, 5, 2)

# ---- wind: one flat stroke of the brush and the hairs that leave it. y is up to 1 to each side ----
def stroke(r, y, w, a, b, n, sides, flat, heat, last0, rise=0., bend=0., pen=1.):
    ring = [(1, 0), (0, flat), (-1, 0), (0, -flat)] if sides == 4 else [(1, 0), (-.5, flat), (-.5, -flat)]; b0 = len(ring)
    def at(i, j):
        s = i / (n - 1); x = a + (b - a) * s; g = w * (min(1, s / .70) ** .8) * max(0, 1 - max(0, (s - .66) / .34) ** 1.5) ** .85 + .004; c = ring[j % b0]; o = y * (.30 + .70 * s) + rise * s * s + .03 * math.sin(s * 6 + y * 9)
        return (x, o + c[0] * g, bend * math.sin(s * 3.1) + c[1] * g), (x * 7, j / b0 * .5 + y), ((1 if c[0] >= 0 else heat), last0 + .82 * s, .3, pen * (.35 + .65 * bump(.12 + .8 * s)))
    r.grid(n, b0 + 1, at)
def gale(name, main, hairs, n, seed):
    r = Raw()
    for k, (y, w, a, b) in enumerate(main): stroke(r, y, w, a, b, n, 4, .30, .55, .08)
    for k in range(hairs): y = lerp(-.92, .92, (k + .5) / hairs) + .10 * (rnd(k, seed) - .5); a = .08 + .40 * rnd(k, seed, 1); stroke(r, y, .040 + .042 * rnd(k, seed, 2), a, min(1, a + .42 + .36 * rnd(k, seed, 3)), 7, 3, 1, .5 if k % 3 == 1 else .95, .02 + .1 * rnd(k, seed, 4), .10 * (rnd(k, seed, 5) - .5), .12 * (rnd(k, seed, 6) - .5), .42)
    keep(name, r)
gale('gust0', [(.10, .24, 0, 1)], 5, 11, 3); gale('gust1', [(-.12, .20, 0, .97), (.42, .10, .16, .90)], 4, 10, 7); gale('gust_far', [(0, .34, 0, 1)], 0, 7, 1)
gale('gale', [(-.10, .40, 0, 1), (.52, .12, .22, .93)], 8, 18, 5); gale('gale_far', [(0, .5, 0, 1)], 0, 9, 1)

# ---- what the scabbard leaves: curved slivers of lacquered wood, one long, pointed at both ends. The inside is darker ----
for q in range(3):
    r = Raw(); n = 7; curve = (.34, .48, .24)[q]; fat = (.21, .17, .26)[q]
    def at(i, j):
        s = i / (n - 1); u = 2 * s - 1; g = math.cos(u * 1.5) * fat + .004; c = [(1, 0), (0, .42), (-1, 0), (0, -.30)][j % 4]; return (u, curve * u * u + c[0] * g * .8, c[1] * g + .08 * u * (q - 1)), (u, j * .2), ((1 if j % 4 < 2 else .2), .5, .3, .5 + .5 * math.cos(u * 1.4))
    r.grid(n, 5, at); keep(f'sliver{q}', r)
# ---- a flake of frost: a thin chip with uneven corners ----
r = Raw(); C = [(-.95, -.44), (.70, -.72), (1, .48), (-.50, .76)]
r.grid(4, 5, lambda i, j: ((C[j % 4][0] * (i in (1, 2)), C[j % 4][1] * (i in (1, 2)), .10 * (-1 if i < 2 else 1)), (i, j), ((.98, .75, .98, .55)[j % 4], .5, 0, 1)))
keep('flake', r, flat=True)

# ---- frost on the blade: thirty bristles on its back, leaning to the point, and a crust that comes down its faces in teeth. y of 1 is the longest bristle; last is where along the blade each piece begins, for the clock ----
r = Raw()
for k in range(30):
    s = (k + .5 + .5 * (rnd(k, 3) - .5)) / 30; h = .22 + .78 * rnd(k, 5) ** 1.7; lean = .012 + .034 * rnd(k, 11); z = (rnd(k, 7) - .5) * .6; w = .0042 + .0026 * rnd(k, 8); b = len(r.v)
    r.v += [(s - w, -.10, z - .20), (s + w, -.10, z - .20), (s + w, -.10, z + .20), (s - w, -.10, z + .20), (s + lean, h, z * 1.5)]; r.uv += [(s, 0)] * 5; r.c += [(.9, s, 0, 1)] * 4 + [(1, s, 0, .25)]
    r.f += [(b, b + 4, b + 1), (b + 1, b + 4, b + 2), (b + 2, b + 4, b + 3), (b + 3, b + 4, b)]
keep('rime', r)
r = Raw(); n = 52  # the crust: y of -1 is the edge of the steel, z of 1 its face
for face in (-1, 1):
    for i in range(n):
        a, c = i / n, (i + 1) / n; d0, d1 = (-.14 - .34 * (.5 + .5 * math.sin((i + k_) * .55 + face * 2)) - .34 * rnd(i + k_, 21, face) ** 2 for k_ in (0, 1)); b = len(r.v); r.v += [(a, .10, face), (c + .002, .10, face), (c + .002, d1, face), (a, d0, face)]; r.uv += [(a, 0)] * 4; r.c += [((1 if rnd(i, 22, face) > .3 else .55), a, 0, 0)] * 4; r.f.append((b, b + 1, b + 2, b + 3) if face > 0 else (b + 3, b + 2, b + 1, b))
keep('crust', r)
# ---- bristles on what they stand on: x along the edge, from 0 to 1, y up ----
r = Raw()
for k in range(8):
    s = (k + .5 + .6 * (rnd(k, 31) - .5)) / 8; h = .30 + .70 * rnd(k, 32) ** 1.4; w = .024; b = len(r.v); lean = .10 * (rnd(k, 33) - .5); z = .5 * (rnd(k, 34) - .5)
    r.v += [(s - w, -.1, z - .20), (s + w, -.1, z - .20), (s, -.1, z + .22), (s + lean, h, z + .3 * (rnd(k, 35) - .5))]; r.uv += [(s, 0)] * 4; r.c += [(.9, s, 0, 1)] * 3 + [(1, s, 0, .3)]; r.f += [(b, b + 3, b + 1), (b + 1, b + 3, b + 2), (b + 2, b + 3, b)]
keep('tuft', r)

if len(sys.argv) > 2:  # what each one looks like from above or from the side, to correct before the game opens
    from PIL import Image, ImageDraw
    im = Image.new('RGB', (1500, 640), (116, 116, 124)); d = ImageDraw.Draw(im)
    def show(name, ox, oy, k, axes, tint=None):
        P, N, U, C, Q = MESHES[name]
        for q in Q:
            h = C[list(q), 0].mean(); c = tint or ((251, 253, 255) if h > .66 else (213, 230, 242) if h > .3 else (147, 176, 198)); d.polygon([(ox + P[i][axes[0]] * k, oy - P[i][axes[1]] * k) for i in q], fill=c)
    for i, n in enumerate(('gust0', 'gust1', 'gale')): [d.polygon([(20 + MESHES[n][0][j][0] * 700, 150 + i * 160 - MESHES[n][0][j][1] * 60) for j in q], fill=(251, 253, 255)) for q in MESHES[n][4]]
    for i in range(3): show(f'sliver{i}', 860 + i * 200, 150, 90, (0, 1), (75, 143, 132))
    show('flake', 900, 300, 40, (0, 1)); [d.polygon([(760 + MESHES[n][0][j][0] * 700, 450 - MESHES[n][0][j][1] * 40) for j in q], fill=c) for n, c in (('crust', (213, 230, 242)), ('rime', (251, 253, 255))) for q in MESHES[n][4]]; show('tuft', 800, 580, 200, (0, 1)); im.save(sys.argv[2], quality=92)
sys.argv = sys.argv[:2]; exec(TAIL)
