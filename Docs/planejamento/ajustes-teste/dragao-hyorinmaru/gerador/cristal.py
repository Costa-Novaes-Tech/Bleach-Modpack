"""The dragon of the Shikai, sculpted again for the ice of the anime of today (canal da VIZ, m4cmnq86_ho, 44.9 to 47.1 s): assets/bleachmod/kido/hyorinmaru_dragon.kdm.
What was approved stays: body B, its size, the turn around who casts, red eyes, the mane of blades, two thin horns. New: every cut edge is known to the material (it takes a white line), a crown of blades on the brow, plates that run back along the muzzle, a beak, a mouth with a bottom, and leaves that stand out of the body, so that its border is torn.
Axes and channels are those of malhas.py, but the third channel (flex there) is how far across its face a corner is, as in the Bankai: 0 no edge, .1 and 1 on a cut edge, .55 in the middle.
Use: python cristal.py <assets/bleachmod>"""
import os, sys
_src = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'malhas.py')).read(); exec(_src.split('# ---- the body: one tube')[0])  # Catch, flat, one and keep
SHARP = math.cos(math.radians(24))

def cut(part):
    """Which edge of each face is its sharpest one, looking out of the piece: the corners of that one are .1, the others .55, or 1 when the edge across is sharp too."""
    V = part['V']; key = [tuple(np.round(v, 5)) for v in V]; by = {}; faces = part['F']; mid = [V[list(f)].mean(0) for f, _ in faces]; out = []
    for k, (f, _) in enumerate(faces):
        for a, b in zip(f, f[1:] + f[:1]): by.setdefault(frozenset((key[a], key[b])), []).append(k)
    for k, (f, n) in enumerate(faces):
        s = []
        for a, b in zip(f, f[1:] + f[:1]):
            o = [q for q in by[frozenset((key[a], key[b]))] if q != k]; turn = 0
            if o: m = faces[o[0]][1]; turn = (1 - n @ m) * (1 if (mid[o[0]] - V[a]) @ n < 1e-6 else -1)
            s.append(turn)
        best = int(np.argmax(s)); e = [0.] * len(f)
        if s[best] > 1 - SHARP and len(f) < 5:
            e = [.55] * len(f); e[best] = e[(best + 1) % len(f)] = .1
            if len(f) == 4: w = 1. if s[(best + 2) % 4] > 1 - SHARP else .55; e[(best + 2) % 4] = e[(best + 3) % 4] = w
        out.append(e)
    return out
def keep(name, parts, uv=flat, wide=None, edges=True):
    v, n, t, c, Q = [], [], [], [], []; seen = {}; wide = wide or max([q['ink'] for q in parts] + [1e-6])
    def corner(q, i, h, e):
        k = (id(q), i, round(float(h), 4), e)
        if k not in seen: seen[k] = len(v); v.append(q['V'][i]); n.append(q['S'][i]); t.append(q['T'][i]); c.append((min(1, max(0, (h + .6) / 2)), min(1, q['fib']), e, min(1, q['ink'] / wide)))
        return seen[k]
    for q in parts:
        q['T'] = np.array([uv(p) for p in q['P']], float); q['T'] -= np.floor(q['T'].min(0) / (TU, TV)) * (TU, TV); E = cut(q) if edges else [[0.] * len(f) for f, _ in q['F']]
        for (f, _), h, e in zip(q['F'], q['heat'], E):
            k = [corner(q, i, a, b) for i, a, b in zip(f, h, e)]
            if len(k) == 3: Q.append((*k, k[2]))
            elif len(k) == 4: Q.append(tuple(k))
            else: Q += [(k[0], k[i], k[i + 1], k[min(i + 2, len(k) - 1)]) for i in range(1, len(k) - 1, 2)]
    MESHES[name] = [np.array(x, float) for x in (v, n, t, c)] + [Q]
def one(name, make, **k): c = Catch(); make(c); keep(name, c.parts, **k)

# ---- the body: rounder than before, so that the two zones of light run long on it ----
def body_(ice):
    m = 10
    for i in range(RINGS - 1):
        V, N, P = [], [], []
        for e in (i, i + 1):
            b = e / (RINGS - 1) * LEN
            for j in range(m + 1): a = 6.2832 * j / m; k = 1.03 + .06 * rnd(int(b * 4) * 13 + j % m); V.append((e / (RINGS - 1), math.cos(a) * k, math.sin(a) * k)); N.append((0, math.cos(a), math.sin(a))); P.append((b * 1.25, a / 6.2832 * TV, 0))
        h = lambda e, j: .46 + .10 * math.cos(6.2832 * j / m) + .10 * (rnd(e * 5 + j % m) - .5)
        ice.add(V, [(j, j + 1, m + 2 + j, m + 1 + j) for j in range(m)], np.array([h(e, j) for e in (i, i + 1) for j in range(m + 1)]), P, fib=.9, ink=.02, closed=None, smooth=N)
one('dr_body', body_, uv=lambda p: (p[0], p[1]), edges=False)
# ---- leaves: longer, and their tip leaves the body ----
for q in range(3):
    j = lambda k: rnd((q + 3) * 17 + k) - .5; lift = (.16, .42, .85)[q]
    V = [(-.24, -.35, 0), (.20, -.12, 1 + .3 * j(1)), (1.28 + .16 * j(2), lift, .5 * j(3)), (.26, -.12, -1 - .3 * j(4)), (.22, .44 + .28 * lift, 0)]
    one(f'dr_leaf{q}', lambda ice: ice.add(V, [(0, 1, 4), (0, 4, 3), (1, 2, 4), (4, 2, 3), (0, 3, 2, 1)], ([.10 + .2 * j(5), -.06 + .2 * j(6), .24 * j(7), -.12 + .24 * j(8), -.2], [-.45, -.10, .26, -.10, .06]), np.array([(0, 0, 0), (.16, .17, .1), (.95, 0, .2), (.16, -.17, .1), (.16, 0, .15)]) * 1.25, fib=.35, ink=.0085))
    if True:  # of a leaf the light takes the two borders of its tip, not its back
        at, _, _, ch, _ = MESHES[f'dr_leaf{q}']; tip = at[:, 0] > 1; side = np.abs(at[:, 2]) > .6; ch[:, 2] = np.where(tip | side, .1, .55)
def scute(ice):
    A = (-44, -20, 0, 20, 44); sp = .34; ring = lambda a, k: (k * math.cos(math.radians(180 + a)), k * math.sin(math.radians(180 + a)))
    V = [(bk + .16 * (1 - abs(a) / 44), *ring(a, k)) for k, bk in ((1.02, 0), (1.17, sp * 1.12)) for a in A] + [(sp * 1.05, *ring(a, .9)) for a in A]
    ice.add(V, [(j, j + 1, j + 6, j + 5) for j in range(4)] + [(j + 5, j + 6, j + 11, j + 10) for j in range(4)], [.74, .84, .86, .70] + [.10] * 4, np.array([(.3 * (j // 5), j % 5 * .3, 2) for j in range(15)]) * 1.25, fib=.5, ink=.010)
one('dr_scute', scute)
X, O = np.array([1., 0, 0]), np.zeros(3)
def lay(back, seed, root=0., thick=.5, fib=.3):
    def make(ice):
        V = [(0, 0, 0)]; m = 5
        for i in range(m): a = 6.2832 * i / m + .5 * rnd(seed * 7 + i); q = .72 + .5 * rnd(seed * 3 + i); V.append((back + .12 * (rnd(seed * 5 + i) - .5), math.cos(a) * q, math.sin(a) * q * thick))
        V.append((1, 0, 0)); F = [(0, i + 1, (i + 1) % m + 1) for i in range(m)] + [(m + 1, i + 1, (i + 1) % m + 1) for i in range(m)]; h = np.array([.30 * (rnd(seed * 11 + i) - .5) for i in range(len(F))]); V = np.array(V)
        ice.add(V, F, (h, [-root] + [-root * .35] * m + [root * .4]), V * (1, .1, .1) + (0, seed * .37, 0), fib=fib, ink=.012)
    return make
for q in range(4): one(f'dr_splint{q}', lay(.36 + .06 * (q % 2), q + 3))
for q in range(2): one(f'dr_blade{q}', lay(.14, q + 11, .42, .34, .15))

# ---- the head. Skull and jaw in their own axes: x right, y ahead, z up, each around its own hinge ----
SK = [(-.80, .31, .23, -.31), (-.50, .41, .35, -.25), (-.22, .42, .385, -.15), (.04, .325, .290, -.11), (.26, .245, .205, -.09), (.50, .195, .160, -.085), (.72, .165, .150, -.085), (.86, .105, .090, -.070), (.97, .030, .022, -.040)]
def fang(ice, p, d, L, w, seed): D.tooth(ice, Matrix.Identity(4), p, d, L, w, 0., seed)
def horn(ice, K, w, sd):
    K = D._catmull(np.array(K, float), 4); n = len(K); T = nrm(np.gradient(K, axis=0)); A = nrm(np.cross(T, (1, 0, .2))); B = np.cross(T, A); V = []
    for i in range(n): q_ = w * (1 - i / (n - 1)) ** .8 * (1 + .16 * (rnd(sd + i) - .5)) + .004; V += [K[i] + (A[i] * math.cos(a_) * 1.35 + B[i] * math.sin(a_) * .75) * q_ for a_ in (0, 1.571, 3.1416, 4.712)]
    V = np.array(V); ice.add(V, [(i * 4 + j, i * 4 + (j + 1) % 4, (i + 1) * 4 + (j + 1) % 4, (i + 1) * 4 + j) for i in range(n - 1) for j in range(4)], [.50 + .45 * (i // 4) / n + .2 * (rnd(sd * 3 + i) - .5) for i in range((n - 1) * 4)], V + (0, sd, 0), fib=.2, ink=.012, closed=None)
    part = ice.parts[-1]; c = V.reshape(n, 4, 3).mean(1)  # a tube that bends has no one middle: each ring has its own
    part['F'] = [(f, m) if (V[list(f)].mean(0) - c[f[0] // 4]) @ m > 0 else (f[::-1], -m) for f, m in part['F']]; part['heat'] = [np.full(4, h[0]) for h in part['heat']]; part['S'] = nrm(V - np.repeat(c, 4, 0))
def plate(ice, p, d, L, w, h, sd, th=.5, bk=.15, root=.25, a=0.):
    """a: where it stands around the head, 0 on top, in radians: its flat side looks that way."""
    ice.shard(np.array(p, float), np.array(d, float), L, w, h, sd, th, 3, bk, roll=-a, root=root, fib=0)
def inner(ice, rows, cold):
    """The inside of the mouth: a floor with ridges that gets darker toward the throat."""
    V, H = [], []
    for k, (y, w, z) in enumerate(rows): V += [(-w, y, z), (0, y - .05, z + (.018 if k % 2 else -.004) * cold), (w, y, z)]; H += [-.60 + (.55 if cold < 0 else .30) * k / (len(rows) - 1)] * 3
    ice.add(V, [(i * 3 + j, i * 3 + j + 1, i * 3 + j + 4, i * 3 + j + 3) for i in range(len(rows) - 1) for j in (0, 1)], np.array(H), np.array(V) * 2, closed=False)
def skull(ice):
    V, F = D.loft(SK, True); ice.add(V, F, [(.80 if (i % 9) in (0, 8) else .64 if (i % 9) in (1, 7) else .50 if (i % 9) in (2, 6) else .34) + .16 * (rnd(i * 3 + 7) - .5) for i in range(len(F))], V * (1, .9, .9) + (3, 0, 0), fib=.35, ink=.024)
    inner(ice, [(-.42, .26, -.13), (-.20, .25, -.125), (.02, .235, -.118), (.22, .215, -.108), (.42, .19, -.10), (.60, .165, -.088)], -1)
    fang(ice, (0, .93, -.02), (0, .12, -1), .11, .042, 7)  # the beak
    for z_, y_, l_ in ((.13, .74, .36), (.175, .46, .50), (.25, .14, .66), (.33, -.12, .74)): plate(ice, (0, y_, z_), (0, -1, .36), l_, .062, .95, 76 + int(y_ * 10), .8, .2)
    for sx in (-1, 1):
        fang(ice, (sx * .135, .70, -.07), (sx * .17, .08, -1), .40, .054, 1); fang(ice, (sx * .175, .50, -.07), (sx * .12, 0, -1), .23, .040, 2)
        for i in range(6): fang(ice, (sx * (.195 + .024 * i), .34 - i * .11, -.075), (sx * .1, -.1, -1), .11 + .03 * (i % 2), .026, 10 + i)
        # plates that run back along the muzzle and the cheek, each over the next
        for i, (p, d, L, w, h) in enumerate((((.095, .80, .045), (.16, -1, .10), .42, .050, .88), ((.140, .62, .070), (.24, -1, .16), .50, .060, .40), ((.170, .58, -.030), (.24, -1, .00), .46, .050, .84), ((.195, .36, .010), (.34, -1, .02), .52, .062, .36), ((.240, .16, -.040), (.50, -1, -.06), .60, .070, .84))): plate(ice, (sx * p[0], p[1], p[2]), (sx * d[0], d[1], d[2]), L, w * 1.15, h, 60 + i * 2 + sx, .45, a=sx * 1.25)
        # the brow, a blade that covers the eye and gives the anger, and one under it
        plate(ice, (sx * .170, .32, .185), (sx * .50, -1, .25), 1.02, .108, 1.0, 61 + sx, .50, .10); plate(ice, (sx * .30, -.10, .10), (sx * .50, -1, .16), .66, .068, .80, 64 + sx, .5, .1)
        # the crown: short blades that stand back from the brow, longest by the horns
        for i, (a, L) in enumerate(((.16, .62), (.52, .88), (.92, .96), (1.28, .80), (1.60, .88))): plate(ice, (sx * .33 * math.sin(a), -.08 - .10 * a, .10 + .26 * math.cos(a)), (sx * .62 * math.sin(a), -1, .62 * math.cos(a) + .06), L, .135, .46 if i % 2 else .96, 120 + i * 2 + sx, .30, .16, .40, a=sx * a)
        # cheeks: torn, out to the sides, as the old drawing has them
        for i, (p, d, L) in enumerate((((.30, -.10, -.02), (.95, -1, .02), .58), ((.31, -.20, -.10), (.85, -1, -.14), .72), ((.32, -.36, -.18), (.74, -1, -.34), .80), ((.30, -.52, -.26), (.55, -1, -.55), .68))): plate(ice, (sx * p[0], p[1], p[2]), (sx * d[0], d[1], d[2]), L, .140, (.92, .48, .84, .40)[i], 80 + i * 2 + sx, .30, .18, .40, a=sx * (1.5 + .22 * i))
        horn(ice, [(sx * .18, -.12, .26), (sx * .29, -.46, .54), (sx * .39, -.94, .76), (sx * .46, -1.50, .88)], .070, 100 + sx); horn(ice, [(sx * .31, -.58, .60), (sx * .42, -.78, .80), (sx * .50, -1.06, .96)], .038, 110 + sx)
def jaw(ice):
    V, F = D.loft(D.JW, False); ice.add(V, F, [.50 + .18 * (rnd(i * 5) - .5) - .18 * ((i % 7) == 6) for i in range(len(F))], V + (5, 0, 0), fib=.5, ink=.022)
    inner(ice, [(-.30, .235, .030), (-.10, .225, .030), (.10, .190, .032), (.28, .160, .034), (.46, .135, .034), (.62, .105, .036)], 1)
    for sx in (-1, 1):
        fang(ice, (sx * .110, .64, .02), (sx * .20, .04, 1), .36, .046, 3); fang(ice, (sx * .150, .46, .0), (sx * .14, 0, 1), .20, .034, 4)
        for i in range(6): fang(ice, (sx * (.17 + .026 * i), .32 - i * .11, .0), (sx * .1, -.1, 1), .10 + .03 * (i % 2), .024, 20 + i)
        for i, (p, d, L) in enumerate((((.21, .02, -.08), (.50, -1, -.22), .56), ((.17, .24, -.08), (.36, -1, -.30), .48), ((.13, .44, -.10), (.28, -1, -.45), .40), ((.05, .66, -.10), (.10, -.9, -.8), .32))): plate(ice, (sx * p[0], p[1], p[2]), (sx * d[0], d[1], d[2]), L, .078, .80 - .1 * (i % 2), 90 + i * 2 + sx, .40, .18, a=sx * 1.7)
def head_of(make): c = Catch(); make(c); return c.parts
up_, low_ = head_of(skull), head_of(jaw); w_ = max(q['ink'] for q in up_); keep('dr_skull', up_, wide=w_); keep('dr_jaw', low_, wide=w_)

# ---- the eye: long and narrow, under the brow, with a thin border ----
def eye(name, k, lift):
    c_ = Catch()
    for sx in (-1, 1):
        c = np.array((sx * .276, .105, .150)); a, b, n_ = (nrm(q) for q in ((-sx * .58, .80, -.34), (sx * .10, .30, 1.0), (sx * .78, .58, .24))); ring = [c + n_ * lift + a * .130 * k * x + b * .040 * k * y for x, y in ((1.05, -.35), (.35, .55), (-.45, .72), (-1, .42), (-.45, -.55), (.45, -.72))]
        c_.add(np.array(ring), [tuple(range(6))], .5, closed=False)
    if name == 'dr_eye_ink':
        for sx in (-1, 1): c_.add(np.array([(sx * .062, .895, .062), (sx * .108, .845, .086), (sx * .132, .790, .066), (sx * .104, .860, .038)], float), [(0, 1, 2, 3)], .5, closed=False)  # the nostril
    keep(name, c_.parts, edges=False)
eye('dr_eye_ink', 1.42, .014); eye('dr_eye', 1., .026); eye('dr_eye_hot', .42, .032)

names = list(MESHES); data = struct.pack('>4sH', b'KDM1', len(names)); total = 0
for n in names:
    P, N, U, C, Q_ = MESHES[n]; assert len(P) < 65536 and np.abs(U).max() < 32, n; lo = P.min(0); size = np.maximum(P.max(0) - lo, 1e-6); b = n.encode(); total += len(Q_)
    data += struct.pack('>B', len(b)) + b + struct.pack('>HH6f', len(P), len(Q_), *lo, *size) + np.round((P - lo) / size * 65535).astype('>u2').tobytes() + np.round(U * 1024).astype('>i2').tobytes() + np.round(np.clip(N, -1, 1) * 127).astype('>i1').tobytes() + np.round(np.clip(C, 0, 1) * 255).astype('u1').tobytes() + np.array(Q_, '>u2').tobytes(); print(n, len(P), len(Q_))
open(OUT + '/kido/hyorinmaru_dragon.kdm', 'wb').write(gzip.compress(data, 9, mtime=0)); print('quads', total, 'bytes', len(data))
