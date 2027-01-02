"""Sculpts the chain and the crescent blade that hang from the grip of the Shikai of Hyorinmaru, the veil of cold air and the ribbon of the release, and packs them for the game: assets/bleachmod/kido/hyorinmaru_crescent.kdm. Only numpy: no Blender.
The form of the crescent is the one approved on paper (ep. 104, ch. 132 and 334): half a moon with a ridge on both faces, a hub of six sides and the ring of the chain. Its ice is that of the dragon and of the Bankai, and is not repeated here.
Channels per vertex as in the script of the Bankai: heat (how light the steel is there; stored as (heat + .6) / 2), last, flex, ink.
Use: python malhas.py <assets/bleachmod>"""
import sys, struct, gzip, math
import numpy as np
OUT = sys.argv[1]; MESHES = {}; TU, TV = 16., 1.25 * math.pi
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

steel = lambda k: 2 * k - .6  # the steel reads the channel as it is: from 0, dark, to 1, white

# ---- one link: an oval ring, 1 long and .64 wide; x along the chain, z across it ----
def link(k=12, m=6, half=(.5, .32), thick=.088, name='cr_link'):
    V, F, H, P = [], [], [], []
    for i in range(k):
        a = 2 * math.pi * i / k; c, s = math.cos(a), math.sin(a); p = np.array((half[0] * math.copysign(abs(c) ** .72, c), 0, half[1] * math.copysign(abs(s) ** .72, s))) * (1 - thick / .5); n = nrm((c * half[1], 0, s * half[0]))
        for j in range(m): b = 2 * math.pi * (j + .5) / m; V.append(p + n * math.cos(b) * thick + np.array((0, math.sin(b) * thick, 0))); P.append((i * .3, j * .5))
    for i in range(k):
        for j in range(m): w, q = (i + 1) % k, (j + 1) % m; F.append((i * m + j, i * m + q, w * m + q, w * m + j)); up = abs(math.sin(2 * math.pi * (j + 1) / m)); H.append(steel(.14 + .34 * up + .26 * (i % 6 in (1, 2))))
    keep(name, V, F, H, P, last=.8, flat=True)
link()
link(8, 4, thick=.098, name='cr_loop')  # the same link for the long chain, from a few blocks on

# ---- the crescent: 1 wide from point to point; the ring of the chain is at the origin and it hangs towards x; y is its thickness, z goes from point to point ----
def crescent(n=24):
    V, F, H, P = [], [], [], []; W = 1.; R = W / 2; span = math.radians(122); c = np.array((.14 + R, 0, 0))
    for i in range(n + 1):
        f = -1 + 2 * i / n; a = f * span; w = W * .235 * max(0., math.cos(f * math.pi / 2)) ** .72 + .003; th = .060 * max(.05, math.cos(f * math.pi / 2)) ** .5; d = np.array((-math.cos(a), 0, math.sin(a))); o = R * (1 + .06 * f * f)
        for q, y in ((o, 0), (o - w * .42, th), (o - w, 0), (o - w * .42, -th)): p = c + d * q; p[1] = y; V.append(p); P.append((f * 2, q * 2))
    for i in range(n):
        for j in range(4): F.append((i * 4 + j, i * 4 + (j + 1) % 4, i * 4 + 4 + (j + 1) % 4, i * 4 + 4 + j)); H.append(steel((.26, .70, .70, .26)[j] + (.30 if (i * 7) % n in (3, 4) and j in (0, 3) else 0)))  # dark on the outer bevel, white on the cutting one
    F += [(3, 2, 1, 0), tuple(n * 4 + j for j in range(4))]; H += [steel(.5)] * 2
    o = len(V)
    for y, k in ((-.100, .72), (-.060, 1.), (.060, 1.), (.100, .72)):  # the hub
        for z, x in ((-.080, .0), (.080, .0), (.127, .10), (.067, .247), (-.067, .247), (-.127, .10)): V.append((.014 + .113 + (x - .113) * k, y, z * k)); P.append((x * 3, z * 3))
    for j in range(3):
        for i in range(6): F.append((o + j * 6 + i, o + j * 6 + (i + 1) % 6, o + j * 6 + 6 + (i + 1) % 6, o + j * 6 + 6 + i)); H.append(steel((.44, (.34, .20, .48, .24, .42, .28)[i], .44)[j]))
    F += [tuple(o + i for i in range(5, -1, -1)), tuple(o + 18 + i for i in range(6))]; H += [steel(.52)] * 2
    F2 = []; H2 = []
    for f, h in zip(F, H):  # faces of six corners become two of four
        if len(f) == 6: F2 += [f[:4], (f[0], f[3], f[4], f[5])]; H2 += [h, h]
        else: F2.append(f); H2.append(h)
    keep('cr_moon', V, F2, H2, P, last=.8, flat=True)
crescent()

# ---- a ribbon of cold air, laid along a line: x along it, z across; thick in its middle and nothing at its border ----
def veil(n=14, m=6):
    V, F, H, P = [], [], [], []; dense = lambda i, j: max(0., 1 - abs(2 * j / m - 1) ** 1.6) * min(1., i / n * 5) * min(1., (1 - i / n) * 2.2)
    for i in range(n + 1):
        for j in range(m + 1): V.append((i / n, 0, 2 * j / m - 1)); P.append((i / n * 2.2, j / m * .7))
    for i in range(n):
        for j in range(m): q = ((i, j), (i, j + 1), (i + 1, j + 1), (i + 1, j)); F.append(tuple(a * (m + 1) + b for a, b in q)); H.append(tuple(steel(dense(a, b)) for a, b in q))
    keep('cr_veil', V, F, H, P)
veil()

# ---- one ring of the release: a ribbon of ice in one piece (the form is of ep. 48, 305 s), whose border is cut in teeth that are born of it and sweep back; x along it from its head, y outward from him, z up; 1 is half its height without the teeth ----
def band(n=150):
    V, F, H, E, P = [], [], [], [], []; r = lambda k: rnd(k * 3.7 + 11)
    def teeth(seed, least, most, calm):  # for each cut, how far the border stands out and how far back it leans: every tooth has its own length and size, climbs slowly and falls at once. It never folds over the next one: its outline would show through
        out, back, i, k = [0.] * (n + 1), [0.] * (n + 1), 1, 0
        while i < n:
            long_ = least + int((most - least + 1) * r(seed + k)); size = 0 if r(seed + k + 50) < calm else .45 + 1.05 * r(seed + k + 90) ** 1.3
            for j in range(long_):
                if i + j < n: t = (j + 1) / long_; out[i + j] = size * t ** 1.35; back[i + j] = min(.94, size * 1.6 * t ** 2)
            i += long_; k += 1
        return out, back
    edge = (teeth(100, 4, 10, .04), teeth(300, 4, 8, .30), teeth(500, 4, 9, .46), ([0.] * (n + 1),) * 2); tall = (1.45, .50, .80, 0)
    for i in range(n + 1):
        for a, (y, z) in enumerate(((0, 1), (.62, .10), (0, -1), (-.52, .05))):  # above, outward, below and the smooth side that looks at him
            out, back = edge[a][0][i] * tall[a], edge[a][1][i] * (a != 1); V.append((min(1, (i + back) / n), y * (1 + (out if a == 1 else 0)) + (.20 * out if a in (0, 2) else 0), z * (1 + (out if a != 1 else 0)))); P.append((i / n * 9.5, (.0, .8, 1.6, 2.4)[a]))
    tone = (.98, .36, -.56, .30)  # at each of the four edges: almost white above, pale to the side, deep and mottled below, as the ice on his arm in the anime of today (RET, 32 s)
    for i in range(n):
        for a in range(4):
            b = (a + 1) % 4; F.append((i * 4 + a, i * 4 + b, i * 4 + 4 + b, i * 4 + 4 + a)); q = .26 * (r(i // 5 * 5 + a) - .5); up = lambda e, k: tone[e] + q + (.34 * (edge[0][0][k] - .5) if e == 0 else 0); H.append((up(a, i), up(b, i), up(b, i + 1), up(a, i + 1))); E.append((.1, .55, .55, .1) if a in (0, 2) else (.55, 1., 1., .55))
    F += [(3, 2, 1, 0), tuple(n * 4 + a for a in range(4))]; H += [.3] * 2; E += [(0,) * 4] * 2
    keep('cr_band', V, F, H, P, last=.3, flat=True, edge=E)
band()

names = list(MESHES); data = struct.pack('>4sH', b'KDM1', len(names)); total = 0
for n in names:
    P, N, U, C, Q_ = MESHES[n]; assert len(P) < 65536 and np.abs(U).max() < 32, n; lo = P.min(0); size = np.maximum(P.max(0) - lo, 1e-6); b = n.encode(); total += len(Q_)
    data += struct.pack('>B', len(b)) + b + struct.pack('>HH6f', len(P), len(Q_), *lo, *size) + np.round((P - lo) / size * 65535).astype('>u2').tobytes() + np.round(U * 1024).astype('>i2').tobytes() + np.round(np.clip(N, -1, 1) * 127).astype('>i1').tobytes() + np.round(np.clip(C, 0, 1) * 255).astype('u1').tobytes() + np.array(Q_, '>u2').tobytes(); print(n, len(P), len(Q_))
open(OUT + '/kido/hyorinmaru_crescent.kdm', 'wb').write(gzip.compress(data, 9, mtime=0)); print('quads', total, 'bytes', len(data))
# a closed shape has every edge twice, once each way: what does not would show a hole, or be drawn inside out
for n, (P, N, U, C, Q_) in MESHES.items():
    if n == 'cr_veil': continue
    key = lambda i: tuple(np.round(P[i], 5)); E = {}
    for q in Q_:
        c = [key(i) for i in q]; c = [a for k, a in enumerate(c) if a != c[k - 1]]
        for a, b in zip(c, c[1:] + c[:1]): E[(a, b)] = E.get((a, b), 0) + 1
    bad = sum(1 for (a, b), k in E.items() if E.get((b, a), 0) != k); vol = sum(np.dot(P[q[0]], np.cross(P[q[1]], P[q[2]])) + np.dot(P[q[0]], np.cross(P[q[2]], P[q[3]])) for q in Q_) / 6; print('closed' if not bad else f'OPEN {bad}', n, 'volume', round(vol, 4))
