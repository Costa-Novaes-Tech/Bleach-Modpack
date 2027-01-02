"""Takes the pieces of the approved drawing (dragao.py, gelo.py, cena.py, next to this file) and packs them for the game: assets/bleachmod/kido/hyorinmaru_shikai.kdm and textures/kido/kido_ice.png.
Local axes of a piece that is laid: x along it, y and z across, each to be stretched on its own. The skull and the jaw keep the axes of the drawing (x right, y ahead, z up), each around its own hinge.
Channels per vertex: heat (coded as (heat + .6) / 2), last (how much of the dry strokes of the manga it takes), flex 0, ink (width of the outline against the widest of its mesh).
Use: python malhas.py <assets/bleachmod>"""
import sys, os, struct, gzip, math
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import dragao as D
from dragao import *
OUT = sys.argv[1]; MESHES = {}; RINGS = 48; TU, TV = 16., 1.25 * math.pi  # the ice picture covers so many units along and across

class Catch:
    """Stands where the picture would be built: every piece the drawing adds is kept with its corners."""
    def __init__(s): s.eyes = []; s.parts = []; s.k_ = 1.
    def light(s, *a, **k): pass
    def add(s, V, F, heat=.6, P=None, torn=0., flash=0., fib=1., ink=.014, halo=0., power=.5, closed=True, smooth=None):
        V = np.asarray(V, float); F = [tuple(f) for f in F]; c = V.mean(0); P = V if P is None else np.asarray(P, float); root = None; G = []
        if isinstance(heat, tuple): heat, root = heat
        for f in F:
            q = V[list(f)]; n = np.cross(q[1] - q[0], q[2] - q[0]) + (np.cross(q[2] - q[0], q[3] - q[0]) if len(f) > 3 else 0); l = np.linalg.norm(n); n = n / l if l > 1e-12 else np.array([0, 0, 1.])
            if closed is True and n @ (q.mean(0) - c) < 0: n = -n; f = f[::-1]
            G.append((f, n))
        S = np.zeros_like(V)
        for f, n in G: S[list(f)] += n
        S = nrm(S) if smooth is None else np.asarray(smooth, float); hv = np.ndim(heat) > 0 and len(heat) == len(V) and len(heat) != len(F); s.parts.append(dict(V=V, F=G, S=S, P=P, fib=fib, ink=0. if closed is False else ink, heat=[(np.asarray(heat, float)[list(f)] if hv else np.full(len(f), heat if np.ndim(heat) == 0 else heat[i])) + (0 if root is None else np.asarray(root, float)[list(f)]) for i, (f, _) in enumerate(G)]))
    shard, crystal = Ice.shard, Ice.crystal
def flat(p):
    """The noise of the drawing has three directions, the picture has two: the first stays, the others are seen aslant."""
    return (p[0], .80 * p[1] + .60 * p[2])
def keep(name, parts, uv=flat, wide=None):
    v, n, t, c, Q = [], [], [], [], []; seen = {}; wide = wide or max([q['ink'] for q in parts] + [1e-6])
    def corner(q, i, h):
        key = (id(q), i, round(float(h), 4))
        if key not in seen: seen[key] = len(v); v.append(q['V'][i]); n.append(q['S'][i]); t.append(q['T'][i]); c.append((min(1, max(0, (h + .6) / 2)), min(1, q['fib']), 0, min(1, q['ink'] / wide)))
        return seen[key]
    for q in parts:
        q['T'] = np.array([uv(p) for p in q['P']], float); q['T'] -= np.floor(q['T'].min(0) / (TU, TV)) * (TU, TV)  # the picture repeats: any whole turn of it is the same
        for (f, _), h in zip(q['F'], q['heat']):
            k = [corner(q, i, a) for i, a in zip(f, h)]
            if len(k) == 3: Q.append((*k, k[2]))
            elif len(k) == 4: Q.append(tuple(k))
            else: Q += [(k[0], k[i], k[i + 1], k[min(i + 2, len(k) - 1)]) for i in range(1, len(k) - 1, 2)]
    MESHES[name] = [np.array(x, float) for x in (v, n, t, c)] + [Q]
def one(name, make, **k): c = Catch(); make(c); keep(name, c.parts, **k)

# ---- the body: one tube, a ring for each place of the rail ----
def body_(ice):
    m = 8
    for i in range(RINGS - 1):
        V, N, P, H = [], [], [], []
        for e in (i, i + 1):
            b = e / (RINGS - 1) * LEN
            for j in range(m + 1): a = 6.2832 * j / m; k = 1.04 + .07 * rnd(int(b * 4) * 13 + j % m); V.append((e / (RINGS - 1), math.cos(a) * k, math.sin(a) * k)); N.append((0, math.cos(a), math.sin(a))); P.append((b * 1.25, a / 6.2832 * TV, 0))
        h = lambda e, j: .42 + .14 * math.cos(6.2832 * j / m) + .12 * (rnd(e * 5 + j % m) - .5)
        ice.add(V, [(j, j + 1, m + 2 + j, m + 1 + j) for j in range(m)], [(h(i, j) + h(i, j + 1) + h(i + 1, j) + h(i + 1, j + 1)) / 4 for j in range(m)], P, fib=.9, ink=.02, closed=None, smooth=N)
one('ice_body', body_, uv=lambda p: (p[0], p[1]))
# ---- leaves of ice laid on it: x along, y out of the body, z across; the tip of the third one lifts ----
for q in range(3):
    j = lambda k: rnd((q + 3) * 17 + k) - .5; lift = (.05, .16, .42)[q]
    V = [(-.22, -.35, 0), (.22, -.1, 1 + .3 * j(1)), (1 + .12 * j(2), lift, .4 * j(3)), (.24, -.1, -1 - .3 * j(4)), (.20, .42 + .28 * lift, 0)]
    one(f'ice_leaf{q}', lambda ice: ice.add(V, [(0, 1, 4), (0, 4, 3), (1, 2, 4), (4, 2, 3), (0, 3, 2, 1)], ([.10 + .2 * j(5), -.06 + .2 * j(6), .24 * j(7), -.12 + .24 * j(8), -.2], [-.55, -.16, .22, -.16, .02]), np.array([(0, 0, 0), (.16, .17, .1), (.8, 0, .2), (.16, -.17, .1), (.16, 0, .15)]) * 1.25, fib=.35, ink=.0085))
# ---- belly: plates in V. x to the tail, y up, z to the side; y and z in radii ----
def scute(ice):
    A = (-44, -20, 0, 20, 44); sp = .34; ring = lambda a, k: (k * math.cos(math.radians(180 + a)), k * math.sin(math.radians(180 + a)))
    V = [(bk + .16 * (1 - abs(a) / 44), *ring(a, k)) for k, bk in ((1.02, 0), (1.15, sp * 1.12)) for a in A] + [(sp * 1.05, *ring(a, .9)) for a in A]
    ice.add(V, [(j, j + 1, j + 6, j + 5) for j in range(4)] + [(j + 5, j + 6, j + 11, j + 10) for j in range(4)], [.74, .84, .86, .70] + [.10] * 4, np.array([(.3 * (j // 5), j % 5 * .3, 2) for j in range(15)]) * 1.25, fib=.5, ink=.010)
one('ice_scute', scute)
# ---- splinters and blades: x along, from the tail end at 0 to the point at 1. The blade has its belly near the root and a dark foot ----
X, O = np.array([1., 0, 0]), np.zeros(3)
def lay(back, seed, root=0., thick=.5, fib=.3):
    def make(ice):
        V = [(0, 0, 0)]; m = 5
        for i in range(m): a = 6.2832 * i / m + .5 * rnd(seed * 7 + i); q = .72 + .5 * rnd(seed * 3 + i); V.append((back + .12 * (rnd(seed * 5 + i) - .5), math.cos(a) * q, math.sin(a) * q * thick))
        V.append((1, 0, 0)); F = [(0, i + 1, (i + 1) % m + 1) for i in range(m)] + [(m + 1, i + 1, (i + 1) % m + 1) for i in range(m)]; h = np.array([.30 * (rnd(seed * 11 + i) - .5) for i in range(len(F))]); V = np.array(V)
        ice.add(V, F, (h, [-root] + [-root * .35] * m + [root * .4]), V * (1, .1, .1) + (0, seed * .37, 0), fib=fib, ink=.012)
    return make
for q in range(4): one(f'ice_splint{q}', lay(.36 + .06 * (q % 2), q + 3))
for q in range(2): one(f'ice_blade{q}', lay(.12, q + 11, .50, .42, .15))
# ---- crystals that stand: x from the foot to the point, y and z in widths of the foot; whole, and what is left of one when it broke ----
def stand(seed, sides, sharp, cut=None):
    def make(ice):
        V = []; R = [(0., 1.), (.45, .92), (1 - sharp, .74)] if cut is None else [(0., 1.), (cut * .6, .95), (cut, .84)]
        for j, (h, q) in enumerate(R):
            for i in range(sides): a = 6.2832 * (i + .35 * rnd(seed * 7 + i)) / sides; u = q * (.74 + .5 * rnd(seed * 3 + i)); V.append((h + (.10 * (rnd(seed * 5 + i + j * 9) - .5) if j else 0), math.cos(a) * u, math.sin(a) * u))
        V.append((1. if cut is None else cut + .02, .3 * (rnd(seed) - .5), 0)); n = sides; V = np.array(V); F = [(j * n + i, j * n + (i + 1) % n, (j + 1) * n + (i + 1) % n, (j + 1) * n + i) for j in (0, 1) for i in range(n)] + [(2 * n + i, 2 * n + (i + 1) % n, 3 * n) for i in range(n)] + [tuple(range(n))]
        ice.add(V, F, np.array([(.10 if j == 2 else -.12 * (j == 0)) + .34 * (rnd(seed * 13 + i * 3) - .5) for j in range(3) for i in range(n)] + [0]), V * (2.6, .28, .28) + (seed * 1.3, seed * .7, 0), fib=1., ink=.014)
    return make
for q in range(4): one(f'ice_crystal{q}', stand((41, 46, 303, 311)[q], 5 if q < 2 else 6, .33))
for q in range(2): one(f'ice_stump{q}', stand((303, 311)[q], 6, .32, .48))
# ---- plates of the ground: x ahead, y up, z to the side; 1 is their size and their height ----
for q in range(5):
    m = 6; i = q * 7 + 5; V = []; tl = (rnd(i * 13) - .5) * .8, (rnd(i * 15) - .5) * .8
    for z, k in ((0, 1.12), (1, .84)):
        for j in range(m): an = 6.2832 * j / m + .8 * rnd(i * 17 + j); u = k * (.62 + .66 * rnd(i * 19 + j)); px, py = math.cos(an) * u, math.sin(an) * u * 1.45; V.append((py, z * max(.25, 1 + px * tl[0] + py * tl[1]), px))
    V.append((0, 1.15, 0)); V = np.array(V)
    one(f'ice_floe{q}', lambda ice: ice.add(V, [(j, (j + 1) % m, m + (j + 1) % m, m + j) for j in range(m)] + [(m + j, m + (j + 1) % m, 2 * m) for j in range(m)], [.62] * m + [(-.10 if rnd(i * 29 + j // 3) > .45 else .14) + .30 * rnd(i * 21 + j) for j in range(m)], np.column_stack([V[:, 2], V[:, 0], V[:, 1] * .1]) * .45 + (q * 2.1, q * .9, 0), fib=0., ink=.010))

# ---- the head: the drawing itself, taken once with the mouth closed and once open, so that each piece tells whether it goes with the skull or with the jaw ----
D.headframe = lambda q: Matrix.Identity(4); D.MANE = []
class Q: t = 5.
def taken(j): c = Catch(); D.head(c, Q, (), 1., 1., None, j); return c
UP = lambda j: Matrix.Translation((0, -.45, -.05)) @ Matrix.Rotation(.27 * j, 4, 'X') @ Matrix.Translation((0, .45, .05)); LO = lambda j: Matrix.Translation((0, -.34, -.14)) @ Matrix.Rotation(-.06 - .46 * j, 4, 'X') @ Matrix.Translation((0, .34, .0))
def turned(M, V): return np.array([M @ Vector(v) for v in V])
shut, wide_ = taken(0.), taken(1.); skull, jaw_ = [], []; assert len(shut.parts) == len(wide_.parts)
for a, b in zip(shut.parts, wide_.parts):
    back = turned(LO(0).inverted(), a['V']); ends = [0, -1] if len(a['V']) == 7 else slice(None)  # a splinter chooses its sides again when it turns: only its two points tell
    if np.abs(turned(UP(1), a['V'])[ends] - b['V'][ends]).max() < 1e-5: skull.append(a)
    elif np.abs(turned(LO(1), back)[ends] - b['V'][ends]).max() < 1e-5: R = LO(0).inverted().to_3x3(); jaw_.append(dict(a, V=back, S=np.array([R @ Vector(s) for s in a['S']])))
    else: assert len(a['V']) == 4; print('gullet: between the two, drawn in the game')
keep('ice_skull', skull); keep('ice_jaw', jaw_, wide=max(q['ink'] for q in skull)); print('skull', len(skull), 'jaw', len(jaw_))
def plate_of(rings, colour):
    c = Catch()
    for ring, col, a in rings:
        if tuple(col) == tuple(colour): r = np.array(ring, float); c.add(r, [tuple(range(len(r)))], .5, closed=False)
    return c.parts
for nm, col in (('ice_eye_ink', INKB), ('ice_eye', EYE), ('ice_eye_hot', EYE_HOT)): keep(nm, plate_of(shut.eyes, col))
one('ice_gullet', lambda ice: ice.add([(-1, 0, 0), (1, 0, 0), (.92, 1, 0), (-.92, 1, 0)], [(0, 1, 2, 3)], -.3, None, closed=False))
# ---- light: a stain that dies before its border, and a small cross. heat is how strong it is, before it is squared; both lie in x and y ----
def disc(ice, k=18):
    V, al = [(0, 0, 0)], [1.]
    for q, a in ((.2, .88), (.42, .60), (.70, .24), (1., 0.)): V += [(math.cos(6.2832 * i / k) * q, math.sin(6.2832 * i / k) * q, 0) for i in range(k)]; al += [a] * k
    ice.add(V, [(0, i + 1, (i + 1) % k + 1) for i in range(k)] + [(j * k + i + 1, (j + 1) * k + i + 1, (j + 1) * k + (i + 1) % k + 1, j * k + (i + 1) % k + 1) for j in range(3) for i in range(k)], np.sqrt(np.array(al)) * 2 - .6, closed=False)
one('ice_stain', disc)
def cross(ice): V = [(0, 0, 0)] + [(math.cos(math.pi * i / 4) * (1 if i % 2 == 0 else .12), math.sin(math.pi * i / 4) * (1 if i % 2 == 0 else .12), 0) for i in range(8)]; ice.add(V, [(0, i + 1, (i + 1) % 8 + 1) for i in range(8)], np.array([1.] + [0.] * 8) * 2 - .6, closed=False)
one('ice_spark', cross)

names = list(MESHES); data = struct.pack('>4sH', b'KDM1', len(names)); total = 0
for n in names:
    P, N, U, C, Q_ = MESHES[n]; assert len(P) < 65536 and np.abs(U).max() < 32, n; lo = P.min(0); size = np.maximum(P.max(0) - lo, 1e-6); b = n.encode(); total += len(Q_)
    data += struct.pack('>B', len(b)) + b + struct.pack('>HH6f', len(P), len(Q_), *lo, *size) + np.round((P - lo) / size * 65535).astype('>u2').tobytes() + np.round(U * 1024).astype('>i2').tobytes() + np.round(np.clip(N, -1, 1) * 127).astype('>i1').tobytes() + np.round(np.clip(C, 0, 1) * 255).astype('u1').tobytes() + np.array(Q_, '>u2').tobytes(); print(n, len(P), len(Q_))
open(OUT + '/kido/hyorinmaru_shikai.kdm', 'wb').write(gzip.compress(data, 9, mtime=0)); print('quads', total, 'bytes', len(data))

# ---- the noise of the ice: four of them in one picture that repeats, each already long in the direction it runs. red: bands, green: veins, blue: strokes, alpha: dry strokes ----
def perlin(cx, cy, w, h, seed):
    r = np.random.default_rng(seed); a = r.random((cy, cx)) * 6.2832; gx, gy = np.cos(a), np.sin(a); x = np.arange(w) / w * cx; y = (np.arange(h) / h * cy)[:, None]; xi, yi = np.floor(x).astype(int), np.floor(y).astype(int); u, v = x - xi, y - yi; f = lambda t: t ** 3 * (t * (t * 6 - 15) + 10); g = lambda i, j: gx[(yi + j) % cy, (xi + i) % cx] * (u - i) + gy[(yi + j) % cy, (xi + i) % cx] * (v - j); return (g(0, 0) * (1 - f(u)) + g(1, 0) * f(u)) * (1 - f(v)) + (g(0, 1) * (1 - f(u)) + g(1, 1) * f(u)) * f(v)
def fractal(cx, cy, octaves, sd, seed, w=512, h=512):
    n = sum(perlin(cx * 2 ** o, cy * 2 ** o, w, h, seed + o) * .5 ** o * k for o, k in enumerate(octaves)); n = (n - n.mean()) / n.std() * sd; return np.clip(.5 + n * 1.6, 0, 1) # 1.6: more steps where it matters; the shader takes it back
from PIL import Image
Image.fromarray((np.stack([fractal(4, 10, (1, 1, .6), .118, 11), fractal(4, 9, (1, 1), .118, 23), fractal(5, 16, (1, .5), .112, 37), fractal(9, 58, (1, .6), .118, 51)], -1) * 255).round().astype('uint8'), 'RGBA').save(OUT + '/textures/kido/kido_ice.png', optimize=True)
