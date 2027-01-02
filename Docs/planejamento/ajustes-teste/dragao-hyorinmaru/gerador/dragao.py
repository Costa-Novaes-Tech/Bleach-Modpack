"""The dragon: where it is at each tick (the rule of the game), its body, its head and how it breaks."""
from gelo import *
START, SPEED, RUN, LIFE, HIGH = 1.5, .7, 13.5, 23, 1.2         # IceDragonEntity: do not change
ARRIVE = RUN / SPEED                                            # 19.29
STILL, WHITE, BREAK = ARRIVE, 21.4, 22.6                        # it stops, it whitens, it breaks: all image
BIG, HEAD, HZ = 1.85, 2.25, 1.58                                # body and head against a man; height of the head in blocks
LONG = 17.5; LEN = LONG / BIG                                    # blocks; and the same in the units of the drawing
def head_s(t): return min(RUN, SPEED * max(0, t))
# --- the path, in blocks: a wide turn around who casts; it leaves by his left, so he sees where he aims
_K = [(1.2, 3.3, .40), (2.45, 2.3, .48), (2.95, .7, .60), (2.65, -1.1, .80), (1.45, -2.55, 1.02), (-.45, -2.95, 1.22), (-2.15, -2.05, 1.32)]
_KA = [(-2.45, -.55, 1.30), (-1.45, .85, 1.26), (0, 1.5, 1.24)]; _KB = [(-2.85, -.45, 1.32), (-2.55, .55, 1.28), (-2.05, 1.5, 1.24)]
def _catmull(K, n=20):
    out = []; Q = np.vstack([2 * K[0] - K[1], K, K[-1] + (.15, .7, .0)])
    for i in range(1, len(Q) - 2):
        a, b, c, d = Q[i - 1:i + 3]
        for u in np.linspace(0, 1, n, endpoint=False): out.append(.5 * (2 * b + (c - a) * u + (2 * a - 5 * b + 4 * c - d) * u * u + (3 * b - a - 3 * c + d) * u ** 3))
    return np.array(out + [K[-1]])
SIDE = 2.05
JOIN = 4.8                                                       # ticks until the head is on the line of the rule
def head_at(t):
    """Where the head is drawn. From JOIN on it is where the rule is; before that it still comes around him."""
    if t >= JOIN: return np.array((0., START + head_s(t), HZ))
    K = _KEY; n = max(0, min(len(K) - 2, int(np.searchsorted(_KT, t, 'right')) - 1)); m = lambda i: (K[min(i + 1, len(K) - 1)] - K[max(i - 1, 0)]) / (_KT[min(i + 1, len(K) - 1)] - _KT[max(i - 1, 0)]); h = _KT[n + 1] - _KT[n]; u = cl((t - _KT[n]) / h); return (2 * u ** 3 - 3 * u * u + 1) * K[n] + (u ** 3 - 2 * u * u + u) * h * m(n) + (3 * u * u - 2 * u ** 3) * K[n + 1] + (u ** 3 - u * u) * h * m(n + 1)
_KT = np.array([-1.2, 0., 1., 2., 3., 4., JOIN, 7.]); _KEY = np.array([(-1.55, -2.55, 1.35), (-2.45, -1.0, 1.65), (-2.45, .95, 1.90), (-2.0, 2.45, 1.92), (-1.15, 3.55, 1.78), (-.35, 4.35, 1.64), (0., START + SPEED * JOIN, HZ), (0., START + SPEED * 7, HZ)])
_T = np.arange(-1.2, 24, .1); _H = np.array([head_at(q) for q in _T]); _HS = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(_H, axis=0), axis=1))])
def trail(t, b):
    """Point at the distance b behind the head, on the way the head came by; None before its beginning."""
    s_ = np.interp(t, _T, _HS) - b; return s_
def spine(b, t):
    """Points at the distances b behind the head: on the way the head came by, and before it on the turn around him."""
    tt = min(t, STILL) + .55 * (1 - math.exp(-max(0, t - STILL) / .9)); k = 1 - .05 * sm(ph(t, STILL, STILL + 1.6)); b = np.asarray(b, float) * BIG * k; C = np.vstack([_RING, _H[1:]]); S = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(C, axis=0), axis=1))]); s0 = S[len(_RING) - 1] + np.interp(t, _T, _HS); q = np.maximum(s0 - b, 0); G = np.column_stack([np.interp(q, S, C[:, i]) for i in range(3)])
    ahead = np.maximum(G[:, 1] - START, 0); loose = sm(ph(t, 12.2, 15.5)); near = np.array([sm(x / 4.2) for x in ahead]) * (1 - loose) + loose * np.array([sm((y + 3) / 3) for y in G[:, 1]]); A = np.array([sm(x / 5.0) for x in b]) * near; w = .78 * b - .43 * tt + .9; sag = (HZ - 1.24) * np.array([sm((x - .3) / 2.0) for x in b]) * near; left = SIDE * .55 * np.array([sm(x / 4.5) for x in b]) * np.array([sm(x / 2.) * (1 - sm(x / 7.5)) for x in ahead])
    G[:, 0] += 1.35 * A * np.sin(w) - left; G[:, 2] += A * 1.05 * np.sin(w) ** 2 - sag; return G / BIG
# the turn that is already there when the head shows: from the ground at his right, behind him, up to where the head begins
def _ring():
    """A turn and a bit that ends where the head begins, already in its direction."""
    e = _H[0]; a1 = math.atan2(e[1], e[0]); out = []
    for u in np.linspace(0, 1, 90): a_ = a1 + 6.9 * (1 - u); r_ = np.hypot(e[0], e[1]) + .55 * math.sin(math.pi * u) + .5 * (1 - u); out.append((r_ * math.cos(a_), r_ * math.sin(a_), .36 + (e[2] - .36) * u ** .8))
    return np.array(out)
_RING = _ring()
def length(t): return min(LEN, 2.4 + 2.6 * max(0, t))
def frames(P):
    T = nrm(np.gradient(P, axis=0)); up = np.array([0, 0, 1.]); U = []; u = nrm(up - T[0] * (T[0] @ up))
    for x in T: u = nrm(u - x * (u @ x)); w = up - x * (x @ up); u = nrm(u * .72 + w * .28); U.append(u)
    U = np.array(U); return T, U, np.cross(T, U)
def thick(b, L):
    """Radius along the body: neck, chest, long tail."""
    b = np.asarray(b, float); u = b / LEN; r = np.interp(u, (0, .06, .17, .32, .50, .70, .88, 1.), (.37, .43, .50, .51, .43, .30, .16, .05)); return r * np.clip((L - b) / .8, .06, 1)
class Pose:
    """Everything that moves with one tick, so that pieces only ask where they are."""
    def __init__(s, t, eye=None):
        s.t = t; s.L = length(t); s.b = np.linspace(0, s.L, max(8, int(s.L / .10))); s.P = spine(s.b, t); s.T, s.U, s.R = frames(-s.P[::-1]) if False else frames(s.P); s.r = thick(s.b, s.L) * (.45 + .55 * sm(ph(t, 0, 2.6)))
        s.pinch = np.ones(len(s.b)) if eye is None else np.clip((np.linalg.norm(s.P * BIG - eye, axis=1) - .45) / 2.4, .16, 1)
        s.r = s.r * s.pinch
    def at(s, b): i = lambda X: np.array([np.interp(b, s.b, X[:, k]) for k in range(3)]); s.near = float(np.interp(b, s.b, s.pinch)); return i(s.P), nrm(i(s.T)), nrm(i(s.U)), nrm(i(s.R)), float(np.interp(b, s.b, s.r))
def glow(t, b):
    """The light gathers: it runs from the tail to the head once the head stops, then the whole of it is white for a moment (ep. 104)."""
    if t < STILL: return 0., 0.
    k = ph(t, STILL, WHITE); front = LEN * (1 - k * 1.12); d = abs(b - front); run = .85 * math.exp(-(d / .75) ** 2) * (k < 1); hold = .5 * sm((b - front) / 2.5) * 0; w = sm(ph(t, WHITE, WHITE + .5)); return max(run, .74 * w), -.20 * sm(k * 2) * (1 - w)
# ------------------------------------------------------------------ body
ROWS = [(24, .0), (-24, .5), (60, .25), (-60, .75), (97, .5), (-97, 0.), (134, .8), (-134, .3)]
def plate(ice, c, T, U, R, r, th, L, w, lift, heat, fl, seed, b, torn=0.):
    """Leaf of ice laid on the body and lifted at its end: a scale, a feather, a splinter."""
    a = math.radians(th); n = U * math.cos(a) + R * math.sin(a); s = -U * math.sin(a) + R * math.cos(a); B = T; o = c + n * r * .90 # T goes to the tail
    j = lambda q: rnd(seed * 17 + q) - .5
    V = [o - B * L * .22 - n * r * .10, o + B * L * .22 + s * w * (1 + .3 * j(1)) - n * r * .04, o + B * L * (1 + .25 * j(2)) + n * lift + s * w * .4 * j(3), o + B * L * .24 - s * w * (1 + .3 * j(4)) - n * r * .04, o + B * L * .20 + n * (w * .40 + lift * .28)]
    F = [(0, 1, 4), (0, 4, 3), (1, 2, 4), (4, 2, 3), (0, 3, 2, 1)]; h = [heat + .10 + .2 * j(5), heat - .06 + .2 * j(6), heat + .24 * j(7), heat - .12 + .24 * j(8), heat - .2]
    P = [(b, a, 0), (b + .2 * L, a + w, .1), (b + L, a, .2), (b + .2 * L, a - w, .1), (b + .2 * L, a, .15)]; ice.add(V, F, (h, [-.55, -.16, .22, -.16, .02]), np.array(P) + (seed % 7 * .21, 0, 0), torn, fl, .8 if abs(th) > 80 else .15, .0085)
def body(ice, q, fine=1.):
    t, L = q.t, q.L; n = max(5, int(L / (.26 if fine >= 1 else .40))); bs = np.linspace(.02, L, n); m = 8; V, P, H, F, N = [], [], [], [], []
    for i, b in enumerate(bs):
        c, T, U, R, r = q.at(b); fl, dk = glow(t, b)
        for j in range(m): a = 6.2832 * j / m; k = r * (1.04 + .07 * rnd(int(b * 4) * 13 + j)); nn = U * math.cos(a) + R * math.sin(a); V.append(c + nn * k); N.append(nn); P.append((b, math.cos(a) * .5, math.sin(a) * .5)); H.append(.42 + .14 * math.cos(a) + .12 * (rnd(i * 5 + j) - .5) + dk)
    F = [(i * m + j, i * m + (j + 1) % m, (i + 1) * m + (j + 1) % m, (i + 1) * m + j) for i in range(n - 1) for j in range(m)] + [tuple(range((n - 1) * m, n * m))[::-1]]; P = np.array(P); V = np.array(V); N = np.array(N)
    fl = [glow(t, bs[i])[0] for i in range(n - 1) for j in range(m)] + [0]; hh = [(H[f[0]] + H[f[1]] + H[f[2]] + H[f[3]]) / 4 for f in F]
    for lo in range(0, n - 1): # by ring, so the wave of light can pass
        i0 = lo * m; ice.add(V[i0:i0 + 2 * m], [(j, (j + 1) % m, m + (j + 1) % m, m + j) for j in range(m)], hh[lo * m:lo * m + m], P[i0:i0 + 2 * m], 0, fl[lo * m], q.near and .9, .020, .17, .46 + .5 * fl[lo * m], closed=True, smooth=N[i0:i0 + 2 * m])
    # plates, from tail to head
    st = .44 if fine >= 1 else .70
    for k, (th, off) in enumerate(ROWS):
        for i in range(int(LEN / st)):
            b = .10 + (i + off) * st; sd = k * 100 + i
            if b > L - .15: break
            if rnd(sd * 11) < .30: continue
            c, T, U, R, r = q.at(b); fl, dk = glow(t, b); g = (.62 + .5 * rnd(sd * 3)) * min(1.06, r / .46 + .18); side = abs(th) > 80; g *= .30 + .70 * q.near; plate(ice, c, T, U, R, r, th + 9 * (rnd(sd) - .5), 0.80 * g / (.7 if fine < 1 else 1), .170 * g / (.7 if fine < 1 else 1), (.006 + .035 * rnd(sd * 5) ** 2.6) * g, (.93 if rnd(sd * 9) > .40 else .44) - .14 * side + dk, fl, sd, b)
    # crest
    for i in range(int(LEN / (st * 1.0))):
        b = .25 + i * st * 1.0
        if b > L - .2: break
        c, T, U, R, r = q.at(b); fl, dk = glow(t, b); h = (.15 + .10 * rnd(i * 7) ** 1.5) * min(1.1, r / .44 + .12); o = c + U * r * .8 + R * r * .10 * (rnd(i) - .5); d = nrm(T * 1.5 + U * .72 + R * .3 * (rnd(i * 3) - .5)); ice.shard(o, d, h * 2.3 * q.near, .075 * min(1, r / .3), .78 + dk, i + 500, .42, b, .22, flash=fl, ink=.010)
    # belly: plates in V, as in the portrait of the manga (ch. -16)
    sp = .34 if fine >= 1 else .6
    for i in range(int(LEN * .82 / sp)):
        b = .30 + i * sp
        if b > L - .3: break
        c, T, U, R, r = q.at(b); fl, dk = glow(t, b); A = (-44, -20, 0, 20, 44); V = []
        for e, (k0, bk) in enumerate(((1.00, .0), (1.13, sp * 1.12))):
            for a in A: q_ = math.radians(180 + a); V.append(c + (U * math.cos(q_) + R * math.sin(q_)) * r * k0 + T * (bk + .16 * (1 - abs(a) / 44)) * min(1, r / .3))
        V += [c + (U * math.cos(math.radians(180 + a)) + R * math.sin(math.radians(180 + a))) * r * .9 + T * sp * 1.05 for a in A]
        ice.add(V, [(j, j + 1, j + 6, j + 5) for j in range(4)] + [(j + 5, j + 6, j + 11, j + 10) for j in range(4)], [.74, .84, .86, .70] + [.10] * 4, np.array([(b + .3 * (j // 5), j % 5 * .3, 2) for j in range(15)]), 0, fl, .5, .010)
    # blocks of ice caught in the stream (ch. 132, ep. 48)
    for i in range(11):
        b = 1.0 + i * .74 + .3 * rnd(i)
        if b > L - .8: break
        c, T, U, R, r = q.at(b); fl, dk = glow(t, b); a = math.radians((rnd(i * 7) - .5) * 210); nn = U * math.cos(a) + R * math.sin(a); q.near > .75 and ice.crystal(c + nn * r * .72 - T * .1, nrm(nn * .75 + T * (rnd(i * 5) - .2)), .34 + .22 * rnd(i * 3), .12 * min(1, r / .3), 1.0, i + 40, 5, .34, .012, flash=fl, fib=0)
def filament(ice, q, side, light=1.):
    """The two threads of light that leave the muzzle and follow the body (ep. 48)."""
    if q.t > BREAK or q.L < 2.4: return
    M = headframe(q); a = np.array(M @ Vector((side * .17, .60, -.02))); n = 22; u = np.linspace(0, 1, n); b = u * min(3.4, q.L - .6); pts = []
    for k, x in zip(u, b): c, T, U, R, r = q.at(x); th = side * (1.25 + .55 * math.sin(x * 1.9 - q.t * .9)); pts.append(c + (U * math.cos(th) + R * math.sin(th)) * (r + .16 + .20 * math.sin(k * 3.1)))
    pts = np.array(pts); w = np.exp(-u * 7)[:, None]; pts = pts * (1 - w) + (a + np.column_stack([u * side * .5, -u * 1.0, u * .2])) * w; ice.thread(pts, .020 * np.sin(np.linspace(.35, 3.1, n)), SNOW, .95 * light); ice.thread(pts, .075 * np.sin(np.linspace(.35, 3.1, n)), GLOW, .40 * light)
# ------------------------------------------------------------------ head
def headframe(q):
    """The muzzle goes along the line of the rule; only a little of the sway reaches it."""
    t = min(q.t, STILL + .4); k = sm(ph(q.t, 0, 2.6)); s = (.30 + .70 * k + .08 * math.sin(math.pi * ph(q.t, 1.2, 4.2))) * HEAD / BIG; h_ = head_at(q.t); d_ = head_at(min(q.t, STILL) + .15) - head_at(min(q.t, STILL) - .15); yaw_ = -math.atan2(d_[0], d_[1]); pit_ = math.atan2(d_[2], math.hypot(d_[0], d_[1])) * (q.t < JOIN + .3); return Matrix.Translation(tuple(h_ / BIG)) @ Matrix.Rotation(yaw_, 4, 'Z') @ Matrix.Rotation(pit_, 4, 'X') @ Matrix.Rotation(.055 * math.sin(t * .60 + .6), 4, 'Z') @ Matrix.Rotation(.045 * math.cos(t * .5), 4, 'X') @ Matrix.Rotation(.10 * math.sin(t * .60 + 1.4), 4, 'Y') @ Matrix.Scale(s, 4)
def jaw(t, hits=()):
    """Opens as it is born, stays wide, snaps on whoever it meets."""
    j = .12 + .88 * sm(ph(t, .4, 3.2)); j += .10 * math.sin(t * 1.1) * (t < STILL)
    for h in hits: j *= 1 - .80 * math.exp(-((t - h - .4) / .8) ** 2)
    return max(.04, j * (1 - .85 * sm(ph(t, STILL + .3, STILL + 1.6))))
SK = [(-.80, .32, .22, -.32), (-.50, .41, .33, -.25), (-.22, .41, .37, -.15), (.04, .32, .285, -.11), (.28, .250, .215, -.09), (.52, .205, .175, -.085), (.72, .165, .150, -.085), (.86, .105, .090, -.070), (.97, .030, .022, -.040)]
JW = [(-.36, .34, .02, -.18), (-.10, .285, .0, -.16), (.16, .220, -.01, -.13), (.42, .180, .0, -.12), (.62, .150, .02, -.13), (.77, .07, .03, -.06)]
def loft(ST, upper):
    V, F = [], []; n = 9 if upper else 7
    for y, w, t, b in ST:
        V += [(0, y, t), (w * .46, y, t * .90 if t > 0 else t), (w * .86, y, t * .42 + b * .25), (w, y, b * .60), (w * .74, y, b), (-w * .74, y, b), (-w, y, b * .60), (-w * .86, y, t * .42 + b * .25), (-w * .46, y, t * .90)] if upper else [(w * .62, y, t), (w, y, t * .7 + b * .2), (w * .72, y, b * .8), (0, y, b), (-w * .72, y, b * .8), (-w, y, t * .7 + b * .2), (-w * .62, y, t)]
    m = len(ST); F = [(i * n + j, i * n + (j + 1) % n, (i + 1) * n + (j + 1) % n, (i + 1) * n + j) for i in range(m - 1) for j in range(n)] + [tuple(range(n)), tuple(range((m - 1) * n, m * n))]; return np.array(V, float), F
def tooth(ice, M, p, d, L, w, fl, seed):
    p, d = np.array(p, float), np.array(d, float); V = []; d /= np.linalg.norm(d); x = nrm(np.cross(d, (0, 1, .01)) if abs(d[1]) < .9 else np.array([1., 0, 0])); y = np.cross(d, x); bend = np.array([0, -1., 0]) * L * .28
    for h, r in ((0, 1.), (.55, .66)): V += [p + d * L * h + bend * h * h * .4 + (x * a + y * b) * w * r for a, b in ((1, 0), (0, 1), (-1, 0), (0, -1))]
    V.append(p + d * L + bend); F = [(i, (i + 1) % 4, 4 + (i + 1) % 4, 4 + i) for i in range(4)] + [(4 + i, 4 + (i + 1) % 4, 8) for i in range(4)] + [(0, 1, 2, 3)]; ice.add([M @ Vector(v) for v in V], F, [1.05, .85, 1.0, .8, 1.1, .95, 1.05, .85, .5], np.array(V) + (0, seed, 0), 0, fl, 0, .010)
def mane():
    """Blades of the mane: they leave a gap in the middle, so the sight of who casts passes between them."""
    out = []
    for ring, (n, y, w, z, L) in enumerate(((11, -.26, .36, .02, .62), (13, -.50, .40, .0, .92), (13, -.76, .42, -.02, 1.22), (12, -1.02, .40, -.05, 1.18))):
        for i in range(n):
            a = -2.75 + 5.50 * i / (n - 1); a += .10 * (rnd(ring * 50 + i) - .5); sx, cz = math.sin(a), math.cos(a); rise = (.44 - .07 * ring) * min(1, abs(sx) * 1.1 + .30) if cz > 0 else .45; l = L * (.70 + .55 * rnd(ring * 31 + i * 3)) * (1.10 if .45 < abs(sx) and cz > .1 else .85); d = (sx * (.52 - .10 * ring), -1.0, cz * rise if cz > 0 else cz * .42); out.append(((sx * w * .92, y, z + cz * (.31 if cz > 0 else .24)), d, l, .105 + .055 * rnd(ring * 7 + i), .92 if (i + ring) % 3 else .55, ring * 100 + i))
    return out
MANE = mane()
def head(ice, q, hits=(), fine=1., light=1., only=None, jw=None, short=1.):
    M = headframe(q); t = q.t; fl, dk = glow(t, 0); fl = fl if t < WHITE else .74 * sm(ph(t, WHITE, WHITE + .5)); j = jaw(t, hits) if jw is None else jw; W = lambda V: np.array([M @ Vector(v) for v in V]); up = Matrix.Translation((0, -.45, -.05)) @ Matrix.Rotation(.27 * j, 4, 'X') @ Matrix.Translation((0, .45, .05)); lo = Matrix.Translation((0, -.34, -.14)) @ Matrix.Rotation(-.06 - .46 * j, 4, 'X') @ Matrix.Translation((0, .34, .0)); MU, ML = M @ up, M @ lo
    V, F = loft(SK, True); hh = [(.88 if (i % 9) in (0, 8) else .70 if (i % 9) in (1, 7) else .52 if (i % 9) in (2, 6) else .42) + .20 * (rnd(i * 3 + 7) - .5) + dk for i in range(len(F))]
    ice.add([MU @ Vector(v) for v in V], F, hh, V * (1, .9, .9) + (3, 0, 0), 0, fl, .35, .024, .15, .52 + .4 * fl)
    V, F = loft(JW, False); ice.add([ML @ Vector(v) for v in V], F, [.62 + .22 * (rnd(i * 5) - .5) - .28 * ((i % 7) == 6) + dk for i in range(len(F))], V + (5, 0, 0), 0, fl, .5, .022, .12, .45 + .4 * fl)
    # throat: dark, so the open mouth reads from afar
    ice.add([MU @ Vector(v) for v in ((-.26, -.42, -.13), (.26, -.42, -.13), (.165, .60, -.088), (-.165, .60, -.088))], [(0, 1, 2, 3)], -.2, None, 0, fl * .6, 0, 0, closed=False); ice.add([ML @ Vector(v) for v in ((-.23, -.30, .030), (.23, -.30, .030), (.105, .62, .034), (-.105, .62, .034))], [(0, 1, 2, 3)], -.2, None, 0, fl * .6, 0, 0, closed=False)
    ice.add([MU @ Vector((-.24, -.40, -.12)), MU @ Vector((.24, -.40, -.12)), ML @ Vector((.22, -.24, .02)), ML @ Vector((-.22, -.24, .02))], [(0, 1, 2, 3)], -.3, None, 0, fl * .5, 0, 0, closed=False)
    for sx in (-1, 1):
        # teeth: two long curved ones above and below, a saw behind them (eps. 104 and 136)
        tooth(ice, MU, (sx * .135, .70, -.07), (sx * .16, .06, -1), .36, .050, fl, 1); tooth(ice, MU, (sx * .175, .50, -.07), (sx * .12, 0, -1), .21, .036, fl, 2); tooth(ice, ML, (sx * .110, .64, .02), (sx * .20, .04, 1), .33, .042, fl, 3); tooth(ice, ML, (sx * .150, .46, .0), (sx * .14, 0, 1), .18, .032, fl, 4)
        if fine >= 1:
            for i in range(6): y = .34 - i * .11; tooth(ice, MU, (sx * (.195 + .024 * i), y, -.075), (sx * .1, -.1, -1), .10 + .02 * (i % 2), .024, fl, 10 + i); tooth(ice, ML, (sx * (.17 + .026 * i), y - .02, .0), (sx * .1, -.1, 1), .09 + .02 * (i % 2), .022, fl, 20 + i)
        # brow: a blade that covers the eye and gives the anger
        S = lambda p, d, L, w, h, sd, th=.5, bk=.15, m=MU: ice.shard(np.array(m @ Vector(p)), np.array(m.to_3x3() @ Vector(d)), L * M.to_scale()[0], w * M.to_scale()[0], h + dk, sd, th, 3, bk, flash=fl, fib=0)
        S((sx * .185, .30, .225), (sx * .52, -1, .26), .92, .100, 1.0, 61 + sx, .55, .10); S((sx * .30, -.10, .10), (sx * .50, -1, .16), .60, .062, .80, 64 + sx, .5, .1)
        # eye
        c = np.array((sx * .272, .100, .150)); a, b, n_ = np.array((-sx * .58, .80, -.30)), np.array((sx * .10, .30, 1.0)), np.array((sx * .78, .58, .24)); a = a / np.linalg.norm(a) * .125; b = b / np.linalg.norm(b) * .052; n_ = n_ / np.linalg.norm(n_)
        for e, (k, col, o, A) in enumerate(((1.45, INKB, .012, 0), (1., EYE, .024, 1), (.45, EYE_HOT, .030, 1))): ring = [MU @ Vector(c + n_ * o + a * k * x + b * k * y) for x, y in ((1, -.25), (.35, .75), (-.5, .8), (-1, .30), (-.35, -.75), (.5, -.8))]; ice.eyes.append((ring, col, A))
        ice.light([MU @ Vector(c + n_ * .035)] + [MU @ Vector(c + n_ * .035 + a * 1.7 * math.cos(x) + b * 2.6 * math.sin(x)) for x in np.linspace(0, 6.2832, 11)[:-1]], [(0, i + 1, (i + 1) % 10 + 1) for i in range(10)], EYE, np.array([.55 * light] + [0] * 10))
        # nostril
        ice.eyes.append(([MU @ Vector(p) for p in ((sx * .062, .895, .062), (sx * .108, .845, .086), (sx * .132, .790, .066), (sx * .104, .860, .038))], INKB, 0)); S((sx * .10, .70, .125), (sx * .26, -1, .34), .34, .055, .95, 70 + sx, .6, .2); S((sx * .13, .42, .160), (sx * .34, -1, .30), .44, .060, .80, 74 + sx, .6, .2); sx > 0 and [S((0, y_, z_), (0, -1, .34), l_, .055, 1.0, 76 + int(y_ * 10), .8, .2) for y_, z_, l_ in ((.74, .13, .34), (.44, .19, .46), (.12, .26, .60))]
        # cheek and chin
        for i, (p, d, L) in enumerate((((.29, -.18, -.10), (.75, -1, -.10), .52), ((.32, -.34, -.18), (.72, -1, -.34), .70), ((.30, -.50, -.26), (.55, -1, -.55), .62))): S((sx * p[0], p[1], p[2]), (sx * d[0], d[1], d[2]), L, .062, .78 - .14 * i, 80 + i * 2 + sx)
        for i, (p, d, L) in enumerate((((.20, .02, -.10), (.45, -1, -.35), .42), ((.13, .34, -.11), (.30, -1, -.55), .34), ((.05, .66, -.10), (.10, -.9, -.8), .30))): S((sx * p[0], p[1], p[2]), (sx * d[0], d[1], d[2]), L, .046, .80, 90 + i * 2 + sx, .5, .15, ML)
        # horns: thin, forked, swept back (ep. 104)
        def horn(K, w, sd):
            K = _catmull(np.array(K, float), 4); n = len(K); T = nrm(np.gradient(K, axis=0)); X = nrm(np.cross(T, (1, 0, .2))); Y = np.cross(T, X); V = []
            for i in range(n): q_ = w * (1 - i / (n - 1)) ** .8 * (1 + .16 * (rnd(sd + i) - .5)) + .004; V += [K[i] + (X[i] * math.cos(a_) + Y[i] * math.sin(a_)) * q_ for a_ in (0, 1.257, 2.513, 3.770, 5.027)]
            F_ = [(i * 5 + j_, i * 5 + (j_ + 1) % 5, (i + 1) * 5 + (j_ + 1) % 5, (i + 1) * 5 + j_) for i in range(n - 1) for j_ in range(5)]; V = np.array(V); ice.add([MU @ Vector(v) for v in V], F_, [(.62 + .5 * (i // 5) / n + .3 * (rnd(sd * 3 + i) - .5) + dk) for i in range(len(F_))], V + (0, sd, 0), 0, fl, .2, .012, closed=None)
        horn([(sx * .20, -.10, .24), (sx * .33, -.42, .56), (sx * .45, -.88, .84), (sx * .52, -1.48, 1.04)], .072, 100 + sx); horn([(sx * .37, -.55, .64), (sx * .52, -.72, .88), (sx * .62, -1.00, 1.10)], .042, 110 + sx)
    for p, d, L, w, h, sd in MANE:
        if fine < 1 and sd % 2: continue
        sw = .10 * math.sin(t * .9 + sd * .7) * (t < STILL); s = M.to_scale()[0]; ice.shard(np.array(M @ Vector(p)), np.array(M.to_3x3() @ Vector((d[0] + sw, d[1], d[2] + sw * .5))), L * s * short, w * s * (.4 + .6 * short) * (1.5 if fine < 1 else 1), h + dk, sd + 200, .42, 1 + L, .10, flash=fl, fib=.15, ink=.010, root=.50)
# ------------------------------------------------------------------ breaking
def pieces():
    """What the dragon turns into: long splinters that still draw its body for a moment (ep. 104, 124.9 s)."""
    q = Pose(BREAK - .01); out = []; i = 0
    for b in np.arange(.0, LEN, .16):
        c, T, U, R, r = q.at(b)
        for k in range(4 if r > .3 else 2): a = 6.2832 * rnd(i * 3 + 1); n = U * math.cos(a) + R * math.sin(a); out.append((c + n * r * (.35 + .65 * rnd(i * 5)), nrm(-T + n * .25 * (rnd(i * 7) - .2)), n, (.34 + .75 * rnd(i * 11) ** 1.5) * min(1, r / .4 + .25), (.050 + .075 * rnd(i * 13)) * min(1, r / .4 + .2), b, i)); i += 1
    M = headframe(q)
    for p, d, L, w, h, sd in MANE: out.append((np.array(M @ Vector(p)) - (0, .3, 0), nrm(d), nrm(np.array((d[0], .1, d[2]))), L * .8, w, 0., i)); i += 1
    for k in range(26): p = np.array(((rnd(k) - .5) * .6, (rnd(k * 3) - .4) * 1.1, (rnd(k * 5) - .5) * .7)); out.append((np.array(M @ Vector(p)), nrm(p + (0, .3, .1)), nrm(p + (0, 0, .01)), .28 + .4 * rnd(k * 7), .09, 0., i)); i += 1
    return out
PIECES = []
def shatter(ice, t, keep=1.):
    if t < BREAK: return
    if not PIECES: PIECES.extend(pieces())
    for c, d, n, L, w, b, i in PIECES:
        if keep < 1 and rnd(i * 19) > keep: continue
        a = t - BREAK - .10 * b * (b > .5) * 0; life = 15 + 21 * rnd(i * 23) + b * .5
        if a > life: continue
        push = (1 - math.exp(-a * .34)) / .34; near = math.exp(-b / 1.6); v = n * (.055 + .10 * rnd(i * 29)) * (1 + 1.3 * near) + np.array((0, .05 + .10 * near, .030 * rnd(i * 31))); fall = max(0, a - 2.2 - 3 * rnd(i * 37)); p = c + v * push - (0, 0, .0125 * fall * fall); floor = p[2] < .03
        if floor: p[2] = .03
        k = (rnd(i * 41) - .5) * .42; ang_ = k * (a if not floor else min(a, 9)); d2 = np.array(Quaternion(Vector(nrm(np.cross(n, d) + (.01, .02, .03))), ang_) @ Vector(d)); 
        if floor: d2[2] *= .15
        g = 1 - sm(ph(a, life - 7, life)); fl = .90 * math.exp(-a / 1.5); ice.shard(p, d2, L * (.45 + .55 * g), w * g + .001, .62 + .42 * rnd(i * 43), i, .5, b, .4, i + a * .06, torn=.55 * (1 - g), flash=fl, fib=.3)
