"""Sculpts the pieces of the body of the Bankai of Hyorinmaru and packs them for the game: assets/bleachmod/kido/hyorinmaru_bankai.kdm. Only numpy: no Blender.
The head of the dragon, its leaves, splinters, blades and crystals are those of the Shikai (hyorinmaru_shikai.kdm) and are not repeated here.
Local axes of a piece that is laid: x along it from 0 to 1, y out of its face, z across it (the leading edge is at +z), each to be stretched on its own.
Channels per vertex: heat (coded as (heat + .6) / 2), last (how much of the dry strokes of the manga it takes), flex (how far across its face a corner is, .1 at one long edge and 1 at the other, so that the edges catch the light; 0 where nobody says), ink (width of the outline against the widest of its mesh).
Use: python malhas.py <assets/bleachmod>"""
import sys, struct, gzip, math
import numpy as np
OUT = sys.argv[1]; MESHES = {}; TU, TV = 16., 1.25 * math.pi  # the ice picture covers so many units along and across
rnd = lambda n: (lambda v: v - math.floor(v))(math.sin(n * 127.1 + 311.7) * 43758.5453)
def nrm(v): v = np.asarray(v, float); return v / np.maximum(np.linalg.norm(v, axis=-1, keepdims=True), 1e-9)

def keep(name, V, F, heat, P, ink=1., last=.5, flat=False, edge=None):
    """V places, F faces of three or four corners that look out, heat of each face or of each corner of each face, P places in the ice (along, across). Faces do not share corners of a different heat: the cuts stay sharp."""
    V, P = np.asarray(V, float), np.asarray(P, float); S = np.zeros_like(V); G = []; volume = sum(V[f[0]] @ np.cross(V[f[i]], V[f[i + 1]]) for f in F for i in range(1, len(f) - 1))
    if volume < 0: F = [f[::-1] for f in F]; heat = [h if np.ndim(h) == 0 else h[::-1] for h in heat]; edge = edge and [e[::-1] for e in edge]  # every face in the same turn: then one sign says whether they look out
    for f in F:
        q = V[list(f)]; n = np.cross(q[1] - q[0], q[2] - q[0]) + (np.cross(q[2] - q[0], q[3] - q[0]) if len(f) > 3 else 0); G.append(nrm(n)); S[list(f)] += n
    S = nrm(S); v, n, t, c, Q, seen = [], [], [], [], [], {}; P = P - np.floor(P.min(0) / (TU, TV)) * (TU, TV)
    for k, f in enumerate(F):
        h = heat[k]; h = [h] * len(f) if np.ndim(h) == 0 else h; i_ = []; across = edge[k] if edge else [0] * len(f)
        for i, a, e in zip(f, h, across):
            key = (i, round(float(a), 3), k if flat else 0)
            if key not in seen: seen[key] = len(v); v.append(V[i]); n.append(S[i]); t.append(P[i]); c.append((min(1, max(0, (a + .6) / 2)), last, e, ink if np.ndim(ink) == 0 else ink[i]))
            i_.append(seen[key])
        Q.append(tuple(i_) if len(i_) == 4 else (*i_, i_[2]))
    MESHES[name] = [np.array(x, float) for x in (v, n, t, c)] + [Q]

# ---- blades of the wing: bundles of long straight crystals, pointed and uneven, each with its own faces (the finish of the anime of today; the form is that of ch. 170). A blade is a bundle, not one piece; where two of them meet they cross, and no two are alike ----
class Bundle:
    def __init__(self, seed): self.seed, self.n, self.V, self.F, self.H, self.E, self.P, self.K = seed, 0, [], [], [], [], [], []
    def r(self): self.n += 1; return rnd(self.seed * 57 + self.n)
    def crystal(self, at, to, wide, thick, sides=5, rows=((0, .6), (.44, 1.), (.68, .74)), cold=0.):
        """From a place to a point, both (x, y, z): a prism that swells a little, narrows and ends in a long slanted point. rows: how wide it is at each part of its length. cold: how much deeper its blue is."""
        r, at, to = self.r, np.array(at, float), np.array(to, float); o = len(self.V); turn, k0 = r() * 6.28, int(r() * 6); A = [turn + 6.2832 * (k + .55 * (r() - .5)) / sides for k in range(sides)]; tone = [(.40, -.36, .06, .62, -.18, .22)[(k + k0) % 6] - cold for k in range(sides)]; n = len(rows)
        for i, (t, k) in enumerate(rows):
            for a in A: u = t + (.13 * (r() - .5) if i else 0); c = at + (to - at) * u; self.V.append((c[0], c[1] + math.sin(a) * thick * k, c[2] + math.cos(a) * wide * k)); self.P.append((u * np.linalg.norm(to - at) * 2.3 + self.seed * 1.7 + at[2], a * wide * .62 + at[2])); self.K.append((.35, .75, 1.)[min(i, 2)])
        end = (to[0], to[1], to[2] + wide * .4 * (r() - .5)); glow = [.20, -.14, .10][:n]
        for i in range(n - 1):
            for q in range(sides): w = (q + 1) % sides; self.F.append((o + i * sides + q, o + i * sides + w, o + i * sides + sides + w, o + i * sides + sides + q)); self.H.append((tone[q] + glow[i], tone[q] + glow[i], tone[q] + glow[i + 1], tone[q] + glow[i + 1])); self.E.append((.1, 1., 1., .1))
        b = o + (n - 1) * sides
        for q in range(sides):  # every face has its own end, in the same place: or its stains would all run together there
            w = (q + 1) % sides; h = tone[q] * .75 + .14 + .24 * (r() - .4); self.V.append(end); self.P.append(((self.P[b + q][0] + self.P[b + w][0]) / 2 + .32 * np.linalg.norm(to - at) * 2.3, (self.P[b + q][1] + self.P[b + q][1] + wide * .78) / 2)); self.K.append(1.); self.F.append((b + q, b + w, len(self.V) - 1)); self.H.append((h, h, h + .46)); self.E.append((.1, 1., 1.))
        for f in ([sides - 1, sides - 2, sides - 3, sides - 4], [*range(sides - 4, -1, -1), sides - 1]):
            if len(f) > 2: self.F.append(tuple(o + q for q in f)); self.H.append(.1); self.E.append((0,) * len(f))
    def keep(self, name): keep(name, self.V, self.F, self.H, self.P, ink=self.K, last=.2, flat=True, edge=self.E)
SHORT = ((0, .62), (.56, 1.))
def plume(name, seed, many):
    b = Bundle(seed); r = b.r; b.crystal((0, 0, .1 * (r() - .5)), (1, .3 * (r() - .5), .5 * (r() - .5)), .42 + .14 * r(), .95, 6 if seed % 3 == 0 else 5)
    for k in range(many - 1):
        s = 1 if k % 2 == 0 else -1; z = s * (.30 + .36 * r() + .08 * (k // 2)); l = (.88, .74, .58, .46, .38, .34)[k % 6] * (.86 + .28 * r()); big = k < 2
        b.crystal((.01 + .16 * r() * (k > 1), .7 * (r() - .5), z * .75), (l, 1.5 * (r() - .5), z * (1.05 + .55 * r()) + .26 * (r() - .5)), (.21 if big else .10) + .10 * r(), (.50 if big else .34) + .25 * r(), 5 if big else 4, ((0, .6), (.42, 1.), (.66, .72)) if k == 0 else SHORT, cold=.30 * (r() - .35))
    b.keep(name)
for q in range(7): plume(f'bk_plume{q}', q + 1, (5, 6, 5, 6, 5, 6, 5)[q])
def cover(name, seed, many):
    b = Bundle(seed); r = b.r
    for k in range(many): z = (k - (many - 1) / 2) * (1.5 / many) + .24 * (r() - .5); l = .46 + .54 * (k == seed % many) + .34 * r() * (k != seed % many); b.crystal((.10 * r(), .5 * (r() - .5), z * .8), (min(1, l), .4 + .9 * r(), z * 1.45 + .34 * (r() - .5)), (.34 if k == seed % many else .15) + .12 * r(), .42 + .34 * r(), 5 if k == seed % many else 4, SHORT, cold=.24 * (r() - .5))
    b.keep(name)
for q in range(5): cover(f'bk_cover{q}', q + 21, (4, 5, 4, 5, 4)[q])
# ---- a loose crystal, big or small, that floats around him: short, heavy, with a point at each end; 1 is its length ----
def shard(name, seed):
    b = Bundle(seed); r = b.r; m = 6; A = [6.2832 * (k + .5 * (r() - .5)) / m for k in range(m)]; V, F, H, E, P = [(-.5, .05 * (r() - .5), .05 * (r() - .5))], [], [], [], [(0, 0)]; tone = [(.5, -.4, .0, .7, -.25, .2)[(k + seed) % 6] for k in range(m)]
    for x, k in ((-.20 + .08 * r(), .20), (.16 + .08 * r(), .24)):
        for a in A: V.append((x + .10 * (r() - .5), math.sin(a) * k * (.85 + .3 * r()), math.cos(a) * k * (.85 + .3 * r()))); P.append((x * 2 + seed % 7, a * .4))
    V.append((.5, .08 * (r() - .5), .08 * (r() - .5))); P.append((1 + seed % 7, 0)); z = len(V) - 1
    for q in range(m): w = (q + 1) % m; F += [(0, 1 + w, 1 + q), (1 + q, 1 + w, 1 + m + w, 1 + m + q), (1 + m + q, 1 + m + w, z)]; H += [tone[q] - .15, tone[q], tone[(q + 2) % m] + .25]; E += [(.5, 1., .1), (.1, 1., 1., .1), (.1, 1., 1.)]
    keep(name, V, F, H, P, last=.2, flat=True, edge=E)
for q in range(3): shard(f'bk_shard{q}', q + 41)

# ---- the bone of the wing: thick, knotted, cut in long facets; x along, y up, z to the side, both in radii ----
def bone(rings=13, m=6):
    V, P = [], []
    for i in range(rings):
        for j in range(m + 1): a = 2 * math.pi * j / m; k = 1 + .34 * (rnd(i * 5 + j % m) - .5) + .12 * (i % 3 == 1); V.append((i / (rings - 1) + .020 * (rnd(i * 9 + j % m) - .5) * (0 < i < rings - 1), math.cos(a) * k, math.sin(a) * k)); P.append((i * .42, j / m * TV))
    w = m + 1; F = [(i * w + j, i * w + w + j, i * w + w + j + 1, i * w + j + 1) for i in range(rings - 1) for j in range(m)]; keep('bk_bone', V, F, [.24 + .30 * math.cos(2 * math.pi * (j + .5) / m) + .60 * (rnd(i * 11 + j) - .5) for i in range(rings - 1) for j in range(m)], P, last=.2, flat=True, edge=[(.1, .1, 1., 1.)] * ((rings - 1) * m))
bone()

# ---- petal: a block of crystal cut in six, loose, with a slit in its middle (ep. 120). x out of the flower, y out of its face, z across; 1 is its reach ----
def petal():
    O = [(.19, .05), (.36, .215), (.66, .275), (.90, .175)]; O = O + [(.985, .0)] + [(a, -b) for a, b in O[::-1]]; m = len(O); top = [(.34, .05), (.62, .145), (.84, .03), (.62, -.145), (.34, -.05)]; n = len(top); V = [(a, 0, b) for a, b in O]
    for s in (1, -1): V += [(a, s * (.085 + .03 * (a > .5)), b) for a, b in top]
    F, H = [], []; ring = [(0, 1, 0), (1, 2, 1), (2, 3, 1), (3, 4, 2), (4, 5, 2), (5, 6, 3), (6, 7, 3), (7, 8, 4), (8, 0, 4)]; tone = [.62, .96, .50, .84, .30, .14, .40, .26, .46]
    for s, o in ((1, m), (-1, m + n)):
        for k, (a, b, t) in enumerate(ring):
            t2 = (1, 1, 2, 2, 3, 3, 4, 4, 0)[k]; f = (a, b, o + t2, o + t) if t2 != t else (a, b, o + t); F.append(f if s > 0 else f[::-1]); H.append(tone[k] - (.06 if s < 0 else 0))
        f = (o, o + 1, o + 2, o + 3); F.append(f if s > 0 else f[::-1]); H.append(.66); f = (o, o + 3, o + 4); F.append(f if s > 0 else f[::-1]); H.append(.52)
    keep('bk_petal', V, F, H, np.array(V)[:, [0, 2]] * 1.3, last=.1, flat=True)
    V, F = [], []
    for s in (1, -1): o = len(V); V += [(.40, s * .118, 0), (.53, s * .121, .026), (.74, s * .121, 0), (.53, s * .121, -.026)]; F.append((o, o + 1, o + 2, o + 3) if s > 0 else (o + 3, o + 2, o + 1, o))
    keep('bk_slit', V, F, [-.5, -.5], np.array(V)[:, [0, 2]], ink=0)
petal()

# ---- the last blade of the tail: a flower of ice closed like a spear, three blades on one stem; x ahead ----
def spear():
    V, F, H, P = [], [], [], []
    for b in range(3):
        an = 2 * math.pi * b / 3 + .5; c, s = math.cos(an), math.sin(an); o = len(V)
        for x, r, w in ((0, .10, .10), (.30, .34, .17), (.58, .26, .13)): V += [(x, c * r, s * r), (x + .02, c * r * .45 - s * w, s * r * .45 + c * w), (x, 0, 0), (x + .02, c * r * .45 + s * w, s * r * .45 - c * w)]; P += [(x, b * .5), (x, b * .5 + .2), (x, b * .5 + .3), (x, b * .5 - .2)]
        V.append((1 - .07 * b, c * .05, s * .05)); P.append((1, b * .5))
        for i in range(2):
            for k in range(4): F.append((o + i * 4 + k, o + i * 4 + (k + 1) % 4, o + i * 4 + 4 + (k + 1) % 4, o + i * 4 + 4 + k)); H.append((.80, .10, .0, .66)[k] + .2 * (rnd(b * 9 + i * 4 + k) - .5))
        for k in range(4): F.append((o + 8 + k, o + 8 + (k + 1) % 4, o + 12)); H.append((.95, .4, .3, .85)[k])
        F.append((o + 3, o + 2, o + 1, o)); H.append(-.2)
    keep('bk_spear', V, F, H, np.array(P) * 1.2, last=.3)
spear()

names = list(MESHES); data = struct.pack('>4sH', b'KDM1', len(names)); total = 0
for n in names:
    P, N, U, C, Q_ = MESHES[n]; assert len(P) < 65536 and np.abs(U).max() < 32, n; lo = P.min(0); size = np.maximum(P.max(0) - lo, 1e-6); b = n.encode(); total += len(Q_)
    data += struct.pack('>B', len(b)) + b + struct.pack('>HH6f', len(P), len(Q_), *lo, *size) + np.round((P - lo) / size * 65535).astype('>u2').tobytes() + np.round(U * 1024).astype('>i2').tobytes() + np.round(np.clip(N, -1, 1) * 127).astype('>i1').tobytes() + np.round(np.clip(C, 0, 1) * 255).astype('u1').tobytes() + np.array(Q_, '>u2').tobytes(); print(n, len(P), len(Q_))
open(OUT + '/kido/hyorinmaru_bankai.kdm', 'wb').write(gzip.compress(data, 9, mtime=0)); print('quads', total, 'bytes', len(data))
# a closed shape has every edge twice, once each way: what does not would show a hole, or be drawn inside out
for n, (P, N, U, C, Q_) in MESHES.items():
    if n in ('bk_slit', 'bk_bone'): continue
    key = lambda i: tuple(np.round(P[i], 5)); E = {}
    for q in Q_:
        c = [key(i) for i in q]; c = [a for k, a in enumerate(c) if a != c[k - 1]]
        for a, b in zip(c, c[1:] + c[:1]): E[(a, b)] = E.get((a, b), 0) + 1
    bad = sum(1 for (a, b), k in E.items() if E.get((b, a), 0) != k); vol = sum(np.dot(P[q[0]], np.cross(P[q[1]], P[q[2]])) + np.dot(P[q[0]], np.cross(P[q[2]], P[q[3]])) for q in Q_) / 6; print('closed' if not bad else f'OPEN {bad}', n, 'volume', round(vol, 4))
