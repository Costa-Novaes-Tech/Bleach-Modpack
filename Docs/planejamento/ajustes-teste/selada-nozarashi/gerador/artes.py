"""The four sealed arts of Nozarashi: poses, first person and effects, by tick. Axes: +x right, +y ahead, +z up."""
from base import *
from caveira import skullmap
WHT, PAL, STE, DRK, INK = hx('FBFCFF'), hx('D9E1EC'), hx('9DAABC'), hx('56627A'), hx('171B26'); DUS = hx('BDBBC2'); DUD = hx('8F8E97')
REI = dict(amarelo=('FFFFE4', 'FBE94C', 'CFAE1E', '6E570A', '231C04'), roxo=('F6F0FF', 'BFA4F4', '7C58D0', '43308A', '1A1030')); Y = [hx(q) for q in REI['amarelo']]
def tone(n): Y[:] = [hx(q) for q in REI[n]]
r_ = math.radians
def some(n, f): return [i for i in range(n) if f >= 1 or rnd(i * 97 + 5) < f]
def ang(a, z=0.): return (-math.sin(r_(a)), math.cos(r_(a)), z)
def v3(*a): return np.array(a, float)
def inked(fx, P, W, side, A=1., torn=0., ink=.03, C=WHT, C2=None, hatch=0, seed=0, uvs=(1.3, 1.3)):
    """White steel strip with an ink border behind it and pencil lines on top."""
    P = np.asarray(P, float); W = np.full(len(P), W) if np.ndim(W) == 0 else np.asarray(W, float); far = P + (P - fx.cam) / np.maximum(np.linalg.norm(P - fx.cam, axis=1, keepdims=True), 1e-6) * .02
    fx.strip(far, W + ink * np.minimum(1, W / max(1e-6, W.max()) * 3 + .15), side, INK, A, torn, uvs=uvs, seed=seed)
    cc = np.array([C if C2 is None else C2, C, C if C2 is None else C2]); fx.strip(P, W, side, cc, A, torn, prof=(-1, .25, 1), uvs=uvs, seed=seed)
    near = P - (P - fx.cam) / np.maximum(np.linalg.norm(P - fx.cam, axis=1, keepdims=True), 1e-6) * .01; n = len(P)
    for h in range(hatch):
        a = int(n * (.1 + .5 * rnd(seed * 17 + h))); b = min(n, a + int(n * (.2 + .4 * rnd(seed * 23 + h)))); o = -.75 + 1.5 * (h + .5) / hatch
        if b - a < 3: continue
        T = np.gradient(P, axis=0); S = np.cross(T, P - fx.cam) if side is None else np.tile(np.asarray(side, float), (n, 1)) if np.ndim(side) == 1 else np.asarray(side); S = S / np.maximum(np.linalg.norm(S, axis=1, keepdims=True), 1e-9); q = near + S * (W * o)[:, None]; k = np.sin(np.linspace(0, math.pi, b - a)); fx.strip(q[a:b], .0065 * k + .0012, side if side is None or np.ndim(side) == 1 else np.asarray(side)[a:b], DRK, .85 * A, torn, uvs=uvs, seed=seed)
def jet(fx, o, d, L, w, age, life, seed=0, A=1., bend=0.):
    """One splinter of air: sharp, white, inked; it shoots out, stops and tears."""
    if age < 0 or age > life: return
    o, d = v3(*o), v3(*d); d /= np.linalg.norm(d); g = 1 - (1 - cl(age / 1.6)) ** 3; back = cl((age - 1.4) / (life - 1.4)); s = np.linspace(back ** 1.3 * .92, 1, 12); P = o + d * (s[:, None] * L * g) - v3(0, 0, 1) * (bend * (s * g) ** 2 * (1 + back))[:, None]; W = w * np.linspace(.35, 1, 12) ** .5 * np.minimum(1, np.linspace(1, 0, 12) * 2.6) ** .9 * (1 - back * .5); inked(fx, P, np.maximum(W, .001), None, A, back * .55, .02, WHT, PAL, 1, seed, (2.2, 2.2))
def spike(fx, x, y, h, w, age, life, seed, lean=(0, 0)):
    """Dust pulled up by the wind of the cut: brush strokes, not smoke."""
    if age < 0 or age > life: return
    g = (1 - (1 - cl(age / 3)) ** 3) * h; f = cl(age / life); n = 7; s = np.linspace(0, 1, n); P = np.column_stack([x + lean[0] * s ** 1.5 * h, y + lean[1] * s ** 1.5 * h, s * g + .02]); W = w * (1 - s) ** .7 * (1 + .25 * np.sin(s * 9 + seed)); c = np.array([DUD * (1 - q) + hx('E6E5EA') * q for q in s]); fx.strip(P, W + .002, None, c, .92 * (1 - f ** 3), .12 + f * .8, prof=(-1, 0, 1), uvs=(2.4, 1.2), seed=seed)
def dust(fx, x, y, z, r, age, life, seed, A=.8):
    if 0 <= age <= life: f = age / life; fx.puff((x, y, z + f * .22), r * (.5 + .7 * f ** .5), hx('D2D0D6'), A * (1 - f ** 2), .15 + .6 * f, seed)
def stone(fx, x, y, vx, vy, vz, r, age, life, seed):
    if 0 <= age <= life: z = max(r * .5, vz * age - .055 * age * age + .05); fx.cube((x + vx * min(age, 9), y + vy * min(age, 9), z), r * (1 if age < life - 3 else (life - age) / 3), hx('8E8D95') * (.8 + .3 * rnd(seed)), seed + age * .5)
def body_line(fx, at, z, w, tilt, age, life, yaw=0., face=1):
    """Clean cut on a body: a white line that opens and closes."""
    if not 0 <= age <= life: return
    f = cl(age / 1.2) * (1 - cl((age - life + 4) / 4)); d = v3(*at, z) - fx.cam; d /= np.linalg.norm(d); c = v3(*at, z) - d * .28; x = np.cross(d, (0, 0, 1)); x /= np.linalg.norm(x); s = np.linspace(-1, 1, 9); P = c + (x * math.cos(tilt) + v3(0, 0, 1) * math.sin(tilt)) * (s * w)[:, None]; inked(fx, P, .028 * f * np.cos(s * 1.45) + .001, None, 1, 0, .012)
_strip = FX.strip
def strip2(fx, P, W, side, C, A=1., torn=0., cols=2, prof=None, uvs=(1, 1), seed=0, lit=None):
    C = np.asarray(C, float); n, c = len(P), cols if prof is None else len(prof)
    if C.ndim == 2 and len(C) == n * c and n != 1: m = len(fx.C); _strip(fx, P, W, side, np.zeros(3), A, torn, cols, prof, uvs, seed, lit); fx.C[-1] = lin(np.clip(C, 0, 1)); return fx
    return _strip(fx, P, W, side, C, A, torn, cols, prof, uvs, seed, lit)
FX.strip = strip2
def noise1(x, seed=0): i = np.floor(x).astype(int); f = x - i; f = f * f * (3 - 2 * f); r = np.vectorize(lambda k: rnd(k * 57 + seed * 131)); return r(i) * (1 - f) + r(i + 1) * f
def noise2(x, y, seed=0):
    i, j = np.floor(x).astype(int), np.floor(y).astype(int); f, g = x - i, y - j; f, g = f * f * (3 - 2 * f), g * g * (3 - 2 * g); h = lambda a, b: ((np.sin(a * 127.1 + b * 311.7 + seed * 17.3) * 43758.5453) % 1 + 1) % 1
    return (h(i, j) * (1 - f) + h(i + 1, j) * f) * (1 - g) + (h(i, j + 1) * (1 - f) + h(i + 1, j + 1) * f) * g
def bright(fx, f):
    """Reiatsu has its own light: whatever f draws keeps it at night."""
    l = fx.lit; fx.lit = 1.; f(); fx.lit = l
# ------------------------------------------------------------------ brushes of Zaraki
def ragged(fx, P, W, side, A=1., torn=0., seed=0, gold=False, ink=.035):
    """Cut of a chipped edge: the band is bitten on one side, never even, with an ink border. Hollow by design: it is a rim, not a sheet."""
    P = np.asarray(P, float); n = len(P); W = np.full(n, W) if np.ndim(W) == 0 else np.asarray(W, float); t = np.linspace(0, 1, n); L = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(P, axis=0), axis=1))]); saw = .42 + .58 * noise1(L * 5.2, seed) + .35 * (noise1(L * 13, seed + 5) - .5); bite = np.where(noise1(L * 3.1, seed + 9) > .80, .30, 1.); W = W * np.clip(saw, .2, 1.2) * bite
    if gold: bright(fx, lambda: inked(fx, P, W, side, A, torn, ink, Y[0], Y[1], 0, seed))
    else: inked(fx, P, W, side, A, torn, ink, WHT, PAL, 0, seed)
def splash(fx, x, y, h, w, age, life, seed, lean=(0, 0), A=1.):
    """White shard of torn ground, as in chapters 112 and 308: a sharp brush stroke, inked, that jumps and tears."""
    if age < 0 or age > life: return
    if fx.near: q = min(1, max(.12, (math.hypot(x - fx.cam[0], y - fx.cam[1]) - .5) / 2.6)); h, w = h * q, w * q
    g = (1 - (1 - cl(age / 2.2)) ** 3); f = cl((age - 2) / (life - 2)); n = 9; s = np.linspace(0, 1, n); b = .9 * f ** 1.5; s2 = b + (1 - b) * s; P = np.column_stack([x + lean[0] * s2 ** 1.4 * h * g, y + lean[1] * s2 ** 1.4 * h * g, s2 * g * h - .5 * f * h * .3 + .02]); W = w * (1 - s) ** .8 * (1 + .35 * np.sin(s * 8 + seed)) * (1 - .4 * f) + .002; c = hx('F1F0F2') if seed % 3 else hx('CFCDD4'); inked(fx, P, W, None, A, .7 * f, .022, c, hx('BDBBC2'), 1, seed, (1.6, 1.4))
def slab(fx, at, sx, sy, sz, yaw, tilt, C=None):
    """Piece of paving lifted by the blow."""
    C = hx('8E8D95') if C is None else C; M = Matrix.Rotation(yaw, 3, 'Z') @ Matrix.Rotation(tilt, 3, 'Y'); V = [tuple(np.array(at) + np.array(M @ Vector((x * sx, y * sy, z * sz)))) for z in (-1, 1) for x, y in ((-1, -1), (1, -1), (1, 1), (-1, 1))]; F = [(0, 1, 2, 3), (4, 5, 6, 7), (0, 1, 5, 4), (1, 2, 6, 5), (2, 3, 7, 6), (3, 0, 4, 7)]; k = [.4, 1.08, .74, .66, .82, .58]
    for f, q in zip(F, k): fx.add([V[i] for i in f], [(0, 1, 2, 3)], C * q)
def crack(fx, P, w, k=1., glow=0., A=1., seed=0):
    """Crack in the ground, thinner to its end. k: how much of it has opened."""
    P = np.asarray(P, float); n = max(3, int(len(P) * k)); P = P[:n]; T = np.gradient(P, axis=0); S = np.column_stack([-T[:, 1], T[:, 0], np.zeros(n)]); S /= np.maximum(np.linalg.norm(S, axis=1, keepdims=True), 1e-9); W = w * np.linspace(1, .12, n) * (.7 + .5 * noise1(np.arange(n) * .9, seed)); z = np.array([0, 0, .012]); fx.strip(P + z, W + .022, S, hx('CFCDD4'), .55 * A, .12, seed=seed); fx.strip(P + z * 1.6, W, S, hx('14131A'), A, 0, seed=seed)
    if glow > .02: bright(fx, lambda: fx.strip(P + z * 2.2, W * .42, S, Y[1], glow * A, 0, seed=seed))
def jag(x0, y0, a, L, seed, n=16, amp=.16):
    s = np.linspace(0, 1, n); o = (noise1(s * n * .55, seed) - .5) * 2 * amp * np.minimum(1, s * 4) * min(1, L / 3); d, p = np.array([math.sin(a), math.cos(a)]), np.array([math.cos(a), -math.sin(a)]); q = np.array([x0, y0]) + d * (s * L)[:, None] + p * o[:, None]; return np.column_stack([q, np.full(n, .004)])
def tongue(fx, base, h, w, t, seed, A=1., lean=(0, 0), sway=.16, low=1., side=None, back=.30):
    """Lick of reiatsu: narrow, it whips, splits and comes off at the point. All the ink is laid behind all the light, so that many licks make one fire with one outline."""
    if h < .02: return
    base = v3(*base); dv = base - fx.cam; dist = np.linalg.norm(dv); rt = np.cross(dv / dist, (0, 0, 1.)); rt /= max(1e-6, np.linalg.norm(rt)); u = t * .62 + seed * 2.39
    for j, (hk, wk, dx, z0) in enumerate(((1., 1., 0., 0.), (.62, .62, .85, .10), (.48, .50, -.95, .22))):
        if j and (rnd(seed * 7 + j) < .25 or low < .7): continue
        n = 13; s = np.linspace(0, 1, n); H = h * hk * (1 + .12 * math.sin(u * 1.7 + j * 2)); sw = .74 * sway * h * (s ** 1.25) * (np.sin(s * 5.2 - u * 1.9 + j * 1.3 + seed) + .5 * np.sin(s * 11 - u * 3.1 + seed * 3))
        P = base + np.outer(s ** 1.35 * H, (lean[0], lean[1], 0.)) + np.outer(s * H + z0 * h, (0, 0, 1.)) + np.outer(sw + dx * w * (1 - .5 * s), rt); W = w * wk * ((1 - s) ** .85 * (.82 + .30 * np.sin(s * 9 - u * 3 + seed + j)) * np.minimum(1, s * 7 + .45)) + .0015
        col = np.array([(Y[0] * .35 + Y[1] * .65) * (1 - q) + Y[1] * q for q in np.minimum(1, s * 2.2)]); k = np.clip((s - .5) / .5, 0, 1)[:, None]; col = col * (1 - k) + (Y[1] * .35 + Y[2] * .65) * k; al = A * np.ones(n); tr = .04 + .30 * s ** 1.5; vw = P - fx.cam; vw /= np.maximum(np.linalg.norm(vw, axis=1, keepdims=True), 1e-6); bk = min(back, dist * .12)
        def go():
            fx.strip(P + vw * bk, (W + (.020 * low + .004) * np.minimum(1, W / (.25 * w))) * (1 + bk / dist), side, Y[4], al * .95, tr * .5, uvs=(1.6, 1.4), seed=seed); fx.strip(P, W, side, col, al, tr, uvs=(1.6, 1.4), seed=seed)
            if j == 0: fx.strip(P[:9] - vw[:9] * .015, W[:9] * .42 * (1 - s[:9]) ** .8, side, Y[0], al[:9], .05, uvs=(1.6, 1.4), seed=seed)
        bright(fx, go)
def ripped(fx, at, z, age, life=11, tilt=-.75, seed=0, big=1., gold=False, clean=False):
    """Wound of the chipped blade: three uneven tears side by side; clean: one, straight. Splinters, never blood."""
    if age < 0 or age > life: return
    x, y = at; c = v3(x, y, z); v = c - fx.cam; v[2] = 0; v /= np.linalg.norm(v); c = c - v * .24; h = np.cross(v, (0, 0, 1)); h /= np.linalg.norm(h); al = h * math.cos(tilt) + v3(0, 0, math.sin(tilt)); no = h * -math.sin(tilt) + v3(0, 0, math.cos(tilt)); g = EASE['o'](cl(age / 1.1)); f = cl((age - 3) / (life - 3)); s = np.linspace(-1, 1, 22)
    for k in ((0,) if clean else (-1, 0, 1)): o = no * (k * .17 * big) + al * (.10 * k); L = big * (.72 if k == 0 else .5); W = big * (.085 if clean else .062 if k == 0 else .036) * np.cos(s * 1.5) ** 1.1 * (1 - f) + .001; ragged(fx, c + o + al * (s * L * g)[:, None], W, None, 1, .5 * f, seed + k, gold, .018)
    for i in range(16): sg = 1 if i % 2 else -1; q = 2 * rnd(i * 3 + seed) - 1; d = no * sg * .55 + al * (1.5 * (1 if q > 0 else -1) * abs(q) ** .5) - v * (.5 * rnd(i * 7 + seed)); lg = big * (.35 + .8 * rnd(i * 5 + seed) ** 1.6); jet(fx, c + al * q * .5 * big, d, lg, big * (.014 + .034 * rnd(i * 11 + seed) ** 2), age - .2 * (i % 4), 7, i + seed, 1, .2 * lg)
# ------------------------------------------------------------------ poses: he carries it on the shoulder, and it leaves from there
REST = dict(armR=(.30, .62, -.42), armL=(-.16, -.02, -1), blade=(.10, -.80, .60), edge=(0, .60, .80), legR=(-.12, .06), legL=(.12, .06), lean=.02, twist=.0, side=0., head=(0., .02), z=-.01, foot=.18, patch=True, two=0., fly=None)
FREST = dict(h=(.66, .82, -.48), b=(-.06, .44, .90), e=(-.1, .87, -.48), h2=(-.62, .30, -1.15), two=0., on2=0., sh=(.44, -.12, -.56))
HIT1 = 5.
def cutpose(t):
    return keys([(0, REST), (3., dict(armR=(.62, -.30, .72), armL=(-.55, .55, -.62), blade=(.42, -.80, .42), edge=(.1, .5, .85), twist=-.62, lean=-.12, side=.10, legR=(-.46, .10), legL=(.50, .08), z=-.08, head=(.12, .10))), (3.7, dict(twist=-.68)),
        (4.7, dict(armR=(.05, .90, .30), blade=(-.05, .80, .60), edge=(-.25, .55, -.80), twist=.05, lean=.20), 'l'), (5.8, dict(armR=(-.62, .72, -.50), armL=(-.75, -.75, .15), blade=(-.66, .52, -.55), edge=(-.35, -.20, -.90), twist=.62, lean=.46, side=-.10, legR=(.62, .10), legL=(-.62, .10), z=-.20, head=(-.20, -.12)), 'l'), (11, dict(armR=(-.66, .68, -.54))), (20, REST)], t)
def cutfp(t):
    return keys([(0, FREST), (3., dict(h=(.62, .55, .02), b=(.30, -.25, .92), e=(-.2, .95, .2))), (3.7, dict(h=(.62, .52, .04))), (4.7, dict(h=(.38, .92, -.08), b=(-.22, .80, .56), e=(-.45, .4, -.8)), 'l'), (5.8, dict(h=(-.16, .82, -.46), b=(-.72, .62, -.32), e=(-.4, -.1, -.9)), 'l'), (11, dict(h=(-.18, .80, -.48))), (19, FREST)], t)
def swing(fx, pts, t, t0, t1, k=1.18, gold=False, seed=3, end=11., wide=1., scr=5, band=2.4, inner=.45):
    """Trail made of where the blade really was. pts(t): guard and tip. Rim bitten by the chips, and one scratch in the air for each chip."""
    a, b = max(t0, min(t, t1) - band), min(t, t1)
    if t > t1: a = t1 - band * (1 - .5 * ph(t, t1, end)); a = max(a, t0)
    if b - a < .15 or t > end: return
    n = 34; ts = np.linspace(b, a, n); Q = [pts(q) for q in ts]; G = np.array([q[0] for q in Q]); T = np.array([q[1] for q in Q]); u = np.linspace(0, 1, n); torn = .8 * ph(t, t1 + 1.5, end); O = G - (T - G) * .12
    rim = O + (T - O) * k; ragged(fx, rim, wide * .150 * np.minimum(1, u * 7 + .12) * (1 - u) ** .55 + .002, None, 1, torn, seed, gold, .03)
    ragged(fx, O + (T - O) * (k * .90), wide * .060 * np.minimum(1, u * 7 + .12) * (1 - u) ** .7 + .001, None, .95, torn, seed + 11, gold, .016)
    for h in range(scr):
        f = inner + (k * .86 - inner) * (h + .5) / scr + .04 * (rnd(h * 7 + seed) - .5); i0 = int(n * .10 * rnd(h * 3 + seed)); i1 = n - int(n * .5 * rnd(h * 5 + seed)); P = (O + (T - O) * f)[i0:i1]; m = len(P); c = (Y[1] if gold else WHT) if h % 2 else INK; fx.strip(P, wide * (.007 + .012 * rnd(h * 11 + seed)) * np.sin(np.linspace(.25, math.pi - .05, m)) + .001, None, c, .9, .15 + torn, seed=h + seed, lit=1. if gold and h % 2 else None)
CONE = [(-.68, 3.6), (-.34, 4.3), (.0, 4.5), (.36, 4.2), (.70, 3.7)]
def torn_ground(fx, t, fine=1., gold=False):
    """The blade ends in the paving and the blow goes on under it: five broken furrows in the 90 degrees of the rule."""
    a = t - HIT1
    if a < 0: return
    out = 1 - ph(t, 34, 44)
    for j, (an, L) in enumerate(CONE):
        k = EASE['o'](cl(a / 2.2)); P = jag(-.15 * (1 - abs(an)), 1.15, an, L - 1.1, j + 40)
        if out > 0: crack(fx, P, .085, k, .9 * (1 - cl(a / 5)) if gold else 0, out, j)
        N = 7
        for i in range(N):
            q = (i + .6) / N; r = q * (L - 1.1); d = np.array([math.sin(an), math.cos(an)]); p = np.array([-.15 * (1 - abs(an)), 1.15]) + d * r; sd = 1 if (i + j) % 2 else -1; nrm = np.array([d[1], -d[0]]) * sd
            for m in some(2, fine): sk = i * 13 + j * 101 + m * 7; splash(fx, p[0] + .18 * (rnd(sk) - .5), p[1] + .18 * (rnd(sk + 1) - .5), (.45 + 1.0 * rnd(sk + 2) ** 1.2) * (1.2 - .45 * q), .085 + .075 * rnd(sk + 3), a - q * 1.9, 8 + 3 * rnd(sk), sk, tuple(nrm * (.25 + .6 * rnd(sk + 4)) + d * .45))
            if out > 0 and a > q * 1.9: up = min(1, (a - q * 1.9) / 1.5) * out; slab(fx, (p[0] + nrm[0] * .17, p[1] + nrm[1] * .17, .03 + .05 * up), .17 + .08 * rnd(i * 5 + j), .15, .06, math.atan2(-d[0], d[1]), -sd * up * (.45 + .35 * rnd(i * 3 + j)))
            if i % 2 == 0: sk = i * 17 + j * 31; stone(fx, p[0], p[1], nrm[0] * .06 + d[0] * .05, nrm[1] * .06 + d[1] * .05, .34 + .2 * rnd(sk), .05 + .055 * rnd(sk + 1), a - q * 1.9, 16, sk)
    for i in some(16, fine): an = -.75 + 1.5 * rnd(i * 13); r = 1.2 + 3 * rnd(i * 7); dust(fx, math.sin(an) * r, math.cos(an) * r, .15, .42, a - r / 3, 15, i + 70, .6)
# ------------------------------------------------------------------ 2 Pressao Espiritual
FOES2 = [(.3, 4.0), (-3.0, 4.2), (2.9, 3.4)]
def presspose(t): return keys([(0, REST), (3.4, dict(armR=(.52, .02, -.86), armL=(-.55, -.08, -.84), blade=(.42, .34, -.84), edge=(.6, .3, -.5), legR=(-.24, .22), legL=(.20, .22), lean=-.02, z=-.05, head=(0, -.16)), 'o'), (6.5, dict(armR=(.60, -.06, -.80), armL=(-.68, -.14, -.74), lean=-.13, head=(0, .10))), (26, dict(lean=-.10)), (38, REST)], t)
def pressfp(t): return keys([(0, FREST), (3.4, dict(h=(.66, .74, -.56), b=(.30, .80, -.42), e=(.3, -.3, -.9)), 'o'), (7, dict(h=(.70, .70, -.54), b=(.36, .82, -.30))), (26, {}), (37, FREST)], t)
def bent(t, seed=0):
    """Held under the weight: bows, sinks and slides half a block; it lasts the 60 ticks of the rule."""
    k = EASE['o'](ph(t, 0, 4)); e = sm(ph(t, 58, 66)); tr = .03 * math.sin(t * 1.9 + seed * 2) * (1 - ph(t, 8, 40)); return (.46 * k + tr) * (1 - e), -.17 * k * (1 - e), .62 * EASE['o'](ph(t, 0, 6))
def skull(fx, c, yaw, W, H, t, t0=1., t1=26., t2=36., A=1., depth=.55, fine=1.):
    """The face his weight takes (chapters 113 and 310): a mask in relief, painted with strokes that run upwards."""
    k = EASE['o'](ph(t, t0, t0 + 5)); e = ph(t, t1, t2)
    if k <= 0 or e >= 1: return
    nx, ny = 190, 220; u, v = np.linspace(-1.12, 1.12, nx), np.linspace(-.04, 1.12, ny); U, V = np.meshgrid(u, v); w = .018 * np.sin(V * 13 - t * .5) + .05 * e * np.sin(V * 9 - t * .6); B, M, sock, dot = skullmap(U + w, V + .010 * np.sin(U * 9 + t * .4)); UL = U * (1 + .25 * (V - .5)); st = noise2(UL * 24, V * 3 - t * .16, 3); st2 = noise2(UL * 60, V * 5 - t * .22, 8); B = np.where(sock, B, np.clip(B * (.50 + .74 * st) + .34 * (st2 - .55), 0, 1)); br = noise2(U * 9, V * 5 - t * .25, 5)
    al = np.clip((M - .32 + .55 * (br - .5)) * 3.2, 0, 1) * np.clip((V + .05) * 6, 0, 1) * np.clip((k * 1.35 - V) * 5, 0, 1); al = np.where(sock & (M > .5), np.maximum(al, .9 * np.clip((k * 1.35 - V) * 5, 0, 1)), al); al = al * np.clip((1.25 * (1 - e) - br * .9 + .12) * 3, 0, 1) * A
    C = np.zeros((ny, nx, 3)); stp = [(0, Y[4] * .7), (.20, Y[3] * .85), (.48, Y[2] * .50 + Y[0] * .20), (.74, Y[1] * .50 + Y[0] * .45), (1.01, Y[0])]
    for (a, p), (b, q) in zip(stp, stp[1:]): m = (B >= a) & (B < b); f = ((B - a) / (b - a))[..., None]; C = np.where(m[..., None], p * (1 - f) + q * f, C)
    C = C + dot[..., None] * (Y[1] - C) * .85; al = np.where(sock, al * .97, al * (.80 + .18 * B)); sk = sock.astype(float)
    for _ in range(7): sk = (sk + np.roll(sk, 1, 0) + np.roll(sk, -1, 0) + np.roll(sk, 1, 1) + np.roll(sk, -1, 1)) / 5
    D = depth * W * (np.sqrt(np.clip(1 - (U * .82) ** 2, 0, 1)) - .5) - .07 * W * sk + .05 * W * np.exp(-((V - .64) / .05) ** 2) - .10 * W * (V < .33) * 0; X = U * W; Zv = V * H; X = X + .06 * W * np.sin(V * 6 + t * .1) * e
    ca, sa = math.cos(yaw), math.sin(yaw); Vx = np.stack([c[0] + X * ca - D * sa, c[1] + X * sa + D * ca, c[2] + Zv], -1).reshape(-1, 3); F = [(i * nx + j, i * nx + j + 1, (i + 1) * nx + j + 1, (i + 1) * nx + j) for i in range(ny - 1) for j in range(nx - 1) if al[i:i + 2, j:j + 2].max() > .02]; bright(fx, lambda: fx.add(Vx, F, C.reshape(-1, 3), al.ravel(), 0, None))
    for i in some(26, fine): # the crown and the cheeks come off as fire
        a = -2.0 + 4.0 * (i + .5) / 26; x, z = math.sin(a * .78) * .90, .62 + .36 * math.cos(a * .78) if abs(a) < 1.9 else .40; q = depth * W * (math.sqrt(max(0, 1 - (x * .82) ** 2)) - .55); hh = H * (.16 + .20 * rnd(i * 3)) * cl((k * 1.35 - z) * 2.6) * (1 - e)
        if hh > .05: tongue(fx, (c[0] + x * W * ca - q * sa, c[1] + x * W * sa + q * ca, c[2] + z * H - .10 * H), hh, .055 * W * (.7 + .6 * rnd(i * 5)), t, i + 90, A * .92, (x * .25 * ca, x * .25 * sa), .18)
def weight(fx, at, t, seed=0, h=3.4, r=.55, fine=1., reach=60):
    """The air falls on the body: strokes that come down and end at the ground. That is the slowness, for as long as it lasts."""
    k = ph(t, .5, 3) * (1 - ph(t, reach - 6, reach)); first = math.exp(-max(0, t - 3) / 6)
    if k <= 0: return
    for i in some(20, fine):
        a = 6.283 * rnd(i * 7 + seed); q = r * (.55 + .7 * rnd(i * 3 + seed)); per = 7 + 5 * rnd(i + seed); u = ((t + per * rnd(i * 5 + seed)) % per) / per; top = h * (1 - u) + .2; L = (.7 + 1.1 * rnd(i * 11 + seed)) * (.5 + .5 * first); z1 = max(.02, top - L); P = np.column_stack([np.full(7, at[0] + math.cos(a) * q), np.full(7, at[1] + math.sin(a) * q), np.linspace(top, z1, 7)]); W = (.013 + .030 * rnd(i * 13 + seed) ** 2) * (.7 + .8 * first) * np.sin(np.linspace(.25, 3.0, 7)) + .001; c = Y[4] if i % 5 < 2 else (Y[1] if i % 5 < 4 else Y[0]); bright(fx, lambda: fx.strip(P, W, None, c, k * (.5 + .4 * first), .1, uvs=(.5, 9), seed=i))
def pressure(fx, t, view, opt='', fine=1., foes=()):
    fp = view == 'fp'; k = EASE['o'](ph(t, 0, 4)); e = ph(t, 26, 36); big = 1 - .55 * ph(t, 8, 26)
    # ground: cracks that end where the rule ends, and what is loose rises
    out = 1 - ph(t, 56, 66)
    if out > 0:
        for i in range(13): a = 6.283 * (i + .55 * rnd(i * 3)) / 13; L = 6. if i % 3 == 0 else 3.6 + 2 * rnd(i * 7); crack(fx, jag(.35 * math.sin(a), .35 * math.cos(a), a, L - .4, i + 60, 22, .30), .075, EASE['o'](ph(t, .3, 4.5)), .85 * (1 - ph(t, 4, 30)), out, i)
    for i in some(64, fine):
        a = 6.283 * rnd(i * 5 + 3); r = .8 + 5.1 * rnd(i * 11) ** .6; b = .4 + r * .55; g = EASE['o'](ph(t, b, b + 9)) - .10 * math.sin(t * .4 + i) * ph(t, b, b + 9); fall = 1 - ph(t, 28 + 3 * rnd(i), 32 + 3 * rnd(i)) ** 2; z = (.25 + 1.5 * rnd(i * 3) ** 1.6) * g * fall
        if g > 0 and out > 0: fx.cube((math.sin(a) * r, math.cos(a) * r, z + .04), (.035 + .06 * rnd(i * 7)) * min(1, out * 2), hx('8E8D95') * (.75 + .35 * rnd(i)), i + t * .06 * g)
    for i in some(40, fine): a = 6.283 * (i + rnd(i)) / 40; r = .8 + 4.6 * cl((t - .3 * rnd(i)) / 7) * (.75 + .25 * rnd(i * 3)); dust(fx, math.sin(a) * r, math.cos(a) * r, .12, .50, t - .4 - .8 * rnd(i * 5), 11, i + 200, .5)
    # reiatsu off the body, low and wide: it opens outwards, it does not climb as in the third
    N = 26
    for i in some(N, max(fine, .6)):
        a = 6.283 * (i + .5 * rnd(i)) / N; r = .40 + .55 * rnd(i * 3)
        if fp and math.cos(a) > .10: continue
        hh = (1.0 + 1.5 * rnd(i * 5)) * k * big * (1 - e)
        if hh > .06: tongue(fx, (math.sin(a) * r, math.cos(a) * r - (.05 if fp else 0), .02), hh, .10 + .09 * rnd(i * 7), t, i, .92, (math.sin(a) * .55, math.cos(a) * .55), .16)
    if fp: # what of him the player sees: fire that leaves by both lower corners
        for i in some(12, max(fine, .6)): sg = 1 if i % 2 else -1; x = sg * (.62 + .10 * (i // 2) + .05 * rnd(i)); y = .85 + .16 * (i // 2); hh = (.30 + .32 * rnd(i * 3)) * k * big * (1 - e); hh > .03 and tongue(fx, (x, y, .92 + .02 * (i // 2)), hh * .84, .050 + .026 * rnd(i), t, i + 30, .9, (sg * .55, .25), .14)
    if opt != 'peso':
        cy, sg0, cw = (10.9, 1, 1.45) if fp else (-2.3, 1, 1.)
        for i in some(22, max(.6, fine)): u = (i + .5 * rnd(i)) / 22 * 2 - 1; hh = (2.2 + 3.4 * rnd(i * 3) * (1 - .5 * abs(u))) * cw * k * (1 - e); hh > .1 and tongue(fx, (u * 3.0 * cw, cy - (.6 * abs(u) if not fp else 0), .0 if not fp else .2), hh, (.20 + .16 * rnd(i * 5)) * cw, t * .7, i + 400, .62, (u * .20, 0), .12)
        if fp: skull(fx, (0, 10.6, 1.0), math.pi, 3.3, 6.0, t, fine=fine, A=.96)
        else: skull(fx, (0, -1.9, .75), 0., 2.6, 5.5, t, fine=fine)
    for i, p in enumerate(foes): weight(fx, p, t, i * 17 + 3, 3.6 if opt != 'peso' else 5., .55, fine)
    if opt == 'peso':
        for i in some(90, fine): a = 6.283 * rnd(i * 7 + 2); r = 1.4 + 4.4 * rnd(i * 3) ** .6; per = 8 + 5 * rnd(i); u = ((t + per * rnd(i * 5)) % per) / per; top = 4.6 * (1 - u) + .2; L = 1.2 + 2 * rnd(i * 11); P = np.column_stack([np.full(6, math.sin(a) * r), np.full(6, math.cos(a) * r), np.linspace(top, max(.02, top - L), 6)]); bright(fx, lambda: fx.strip(P, (.012 + .03 * rnd(i * 13) ** 2) * np.sin(np.linspace(.25, 2.9, 6)), None, Y[1] if i % 3 else Y[4], .75 * k * (1 - ph(t, 26, 36)), .1, seed=i))
# ------------------------------------------------------------------ 3 Remover o Tapa-olho
RIP = 4.4
def patchpose(t):
    q = keys([(0, REST), (2.6, dict(armL=(.52, .40, .74), head=(-.12, -.22), lean=.12, twist=.08, legR=(-.16, .16), legL=(.16, .16))), (3.6, dict(head=(-.16, -.26))), (5.2, dict(armL=(-.86, .30, .34), head=(.10, .10), lean=-.06, twist=.20, patch=False), 'o'), (8.5, dict(armL=(-.80, -.10, -.42), armR=(.72, .10, -.62), blade=(.62, .30, -.66), edge=(.5, .3, -.6), head=(0, .42), lean=-.20, twist=0., legR=(-.18, .20), legL=(.18, .20), z=-.03)), (17, dict(head=(0, .36), lean=-.17)), (25, dict(REST, patch=False))], t)
    q['patch'] = t < RIP - .3
    if RIP - .3 <= t < 5.4: q['fly'] = 'hand'
    return q
def backpose(t):
    q = keys([(0, dict(REST, patch=False)), (3.4, dict(armL=(.52, .40, .74), head=(-.12, -.20), lean=.08, twist=.06)), (5., {}), (10, dict(REST, patch=False))], t); q['patch'] = t >= 3.4; q['fly'] = 'hand' if t < 3.4 else None; return q
def backfp(t): q = keys([(0, FREST), (.1, dict(on2=1., h2=(-.70, .5, -.9))), (3.4, dict(h2=(.18, .48, -.08)), 'o'), (5., {}), (9, dict(h2=(-.70, .4, -1.1))), (9.1, dict(on2=0.))], t); q['fly'] = 'hand' if .1 < t < 5 else None; return q
def patchfp(t):
    q = keys([(0, dict(FREST)), (2.4, dict(h2=(.16, .52, -.10), on2=1.), 'o'), (3.6, dict(h2=(.18, .48, -.08))), (5.2, dict(h2=(-.42, .66, -.10)), 'o'), (6.4, dict(h2=(-.74, .74, -.34))), (8, dict(h2=(-.75, .4, -1.1))), (8.1, dict(on2=0.)), (12, dict(h=(.62, .78, -.48), b=(-.20, .50, .84))), (22, FREST)], t); q['fly'] = 'hand' if RIP - 1.4 <= t < 5.6 else None; return q
def aura(fx, t, level=1., fine=1., blade=None, body=True, fp=False, edgeonly=False):
    """What stays while the patch is off. level: how much reiatsu is left; every 20 ticks one shred comes off: the price of the second."""
    if level <= 0: return
    flick = 1. if level > .25 else (.55 + .45 * (math.sin(t * 2.3) > -.2)); br = 1 + .10 * math.sin(t * .31); lv = (.45 + .55 * level) * flick * br
    if body and not fp:
        ey = fx.cam.copy(); ey[2] = 1.; dr = -ey / np.linalg.norm(ey); dr[2] = 0; dr /= np.linalg.norm(dr); rt = v3(dr[1], -dr[0], 0)
        for i in some(26, max(.6, fine)):
            z, xw, wd = ((.0, .52, .11), (.55, .50, .10), (1.05, .54, .10), (1.50, .30, .10), (1.62, .16, .09))[i % 5]; sg = 1 if (i // 5) % 2 else -1; x = sg * xw * (.62 + .5 * rnd(i * 3)); hh = (.62 + .50 * rnd(i * 7)) * lv * (1.25 if i % 5 >= 3 else 1.); p = rt * x + dr * (.34 + .1 * rnd(i)); tongue(fx, (p[0], p[1], z), hh, wd * (.7 + .5 * rnd(i * 5)), t, i + 7, .92, tuple(rt[:2] * sg * .16), .13)
        for i in some(8, fine): x = -.50 + 1. * i / 7 + .16 * (rnd(i * 5) - .5); p = rt * x - dr * (.18 + .24 * rnd(i * 7)); tongue(fx, (p[0], p[1], .0), (.10 + .52 * rnd(i * 3 + 1) ** 1.6) * lv * (lv > .5), .035 + .04 * rnd(i * 11), t, i + 77, .9, (0, 0), .15)
    if blade is not None:
        g, p = (np.array(q, float) for q in blade); d = p - g; L = np.linalg.norm(d); upk = (1 - abs(d[2] / L)) ; n = 13 if not fp else 11
        for i in some(n, max(.6, fine)):
            q = (i + .3 + .4 * rnd(i)) / n; b = g + d * q; hh = (.26 + .28 * rnd(i * 3)) * lv * (1 if not fp else .80) * (1 - .3 * q); tongue(fx, b - v3(0, 0, .03), hh, (.044 + .024 * rnd(i * 7)) * (1 if not fp else .62), t, i + 50, .92, tuple(d[:2] / L * .25), .16, low=.8 if not fp else .45)
        q = np.linspace(.02, 1.03, 26); P = g + d * q[:, None]; P = P - (P - fx.cam) * .012; W = (.016 if not fp else .010) * (.6 + .8 * noise1(q * 17 - t * .8, 3)) * (.45 + .55 * lv) * np.minimum(1, (1.04 - q) * 9); bright(fx, lambda: (fx.strip(P + (P - fx.cam) * .006, W * 2.0 + .004, None, Y[2], .85, .10), fx.strip(P, W, None, Y[0], 1, 0)))
        if fp:
            for i in some(4, max(.6, fine)): b = g - d * (.08 + .07 * i) + v3(.05 * (rnd(i) - .5), 0, 0); tongue(fx, b, (.16 + .14 * rnd(i * 3)) * lv, .024, t, i + 90, .95, (.15, .1), .16, low=.75)
        c = (t % 20) / 9; i0 = int(t // 20)
        if t > 12 and c < 1: b = g + d * (.55 + .4 * rnd(i0 * 3)); s = v3(.12 * math.sin(c * 5 + i0), .05, .10 + (1.1 if not fp else .55) * c); tongue(fx, b + s, (.42 if not fp else .22) * (1 - c * .6), (.055 if not fp else .024) * (1 - c * .7), t, i0 + 200, 1 - c ** 2, (.2, .1), .3, low=.6)
def column(fx, t, fp=False, fine=1., t0=4.6):
    """The first burst: a narrow beam with threads round it (chapter 113), out of a crown of fire on the ground."""
    k = EASE['o'](ph(t, t0, t0 + 1.6)); e = ph(t, 13, 20); H = 15 * k
    if k <= 0 or e >= 1: return
    A = 1 - e; n = 70; z = np.linspace(.0, H, n)
    if not fp:
        def go():
            for j, (w, c, a) in enumerate(((.60, Y[4], .55), (.54, Y[2], .85), (.42, Y[1], .95), (.17, Y[0], 1.))): W = w * (1 - .62 * e) * (1 + .55 * (noise1(z * 1.5 - t * 2.6 + 40, j) - .5) + .35 * (noise1(z * 4.5 - t * 6 + 90, j + 5) - .5)) * (1 + .5 * np.exp(-z * 1.6)); P = np.column_stack([np.zeros(n), np.full(n, .05), z]); fx.strip(P + (P - fx.cam) / np.linalg.norm(P - fx.cam, axis=1, keepdims=True) * (.5 - .03 * j), W, None, c, a * A * np.minimum(1, (H - z) / 2.5 + .02), .0 + (.04 if j == 0 else 0) + .55 * e + .12 * (z / 15), uvs=(.35, 2.2), seed=j + int(t))
        bright(fx, go)
        for j in range(4):
            m = 60; s = np.linspace(0, 1, m); a = s * (7.5 + 2 * rnd(j)) + j * 1.7 - t * .42; r = .66 + .34 * np.sin(s * 9 + j * 2) ** 2; r = r * (1 - .3 * s); P = np.column_stack([np.cos(a) * r, np.sin(a) * r * .8, s * min(H, 7.5 + 2 * rnd(j * 3)) + .1]); W = .034 * np.sin(np.linspace(.35, math.pi - .05, m)) * (.6 + .7 * noise1(s * 14, j)) * A + .002
            bright(fx, lambda: (fx.strip(P + (P - fx.cam) * .004, W + .014, None, Y[4], .85 * A, .1 + .5 * e, seed=j), fx.strip(P, W, None, Y[0] if j % 2 else Y[1], A, .1 + .5 * e, seed=j)))
        for i in some(30, max(.6, fine)): a = 6.283 * (i + .5 * rnd(i)) / 30; r = .5 + .75 * rnd(i * 3); hh = (.7 + 1.5 * rnd(i * 5)) * k * A; hh > .05 and tongue(fx, (math.sin(a) * r, math.cos(a) * r, 0), hh, .10 + .10 * rnd(i * 7), t, i + 120, .92, (math.sin(a) * .45, math.cos(a) * .45), .16)
    else: # from inside: it rises on both sides of the view, the middle stays clear
        for i in some(34, max(.6, fine)):
            sg = 1 if i % 2 else -1; x = sg * (.62 + .85 * rnd(i * 3)); y = .75 + .7 * rnd(i * 5); per = 5 + 3 * rnd(i); u = ((t + per * rnd(i * 7)) % per) / per; z0 = .7 + 2.0 * u; L = .5 + .7 * rnd(i * 11); P = np.column_stack([x + .03 * np.sin(np.linspace(0, 3, 9) + t + i), np.full(9, y), np.linspace(z0, z0 + L, 9)]); W = (.006 + .017 * rnd(i * 13)) * np.sin(np.linspace(.15, 3., 9)) * A * k; bright(fx, lambda: (fx.strip(P + (P - fx.cam) * .02, W + .005, None, Y[4], .8 * A, .12, seed=i), fx.strip(P, W, None, Y[1] if i % 3 else Y[0], .95 * A, .12, seed=i)))
        for i in some(14, max(.6, fine)): sg = 1 if i % 2 else -1; x = sg * (.50 + .11 * (i // 2)); hh = (.34 + .34 * rnd(i * 3)) * k * A; hh > .03 and tongue(fx, (x, .85 + .1 * (i // 2), .90), hh * 1.3, .06 + .03 * rnd(i), t, i + 150, .92, (sg * .25, .1), .14)
    for i in some(12, fine): a = 6.283 * i / 12 + rnd(i); k2 = EASE['o'](ph(t, t0, t0 + 3)); crack(fx, jag(.3 * math.sin(a), .3 * math.cos(a), a, 1.3 + 1.4 * rnd(i * 3), i + 90, 12, .2), .05, k2, .8 * A, 1 - ph(t, 40, 50), i)
    for i in some(30, fine): a = 6.283 * rnd(i * 5 + 3); r = .7 + 1.9 * rnd(i * 11); stone(fx, math.sin(a) * r * .6, math.cos(a) * r * .6, math.sin(a) * .07, math.cos(a) * .07, .55 + .35 * rnd(i), .035 + .05 * rnd(i * 7), t - t0, 20, i + 9); i % 2 and splash(fx, math.sin(a) * r, math.cos(a) * r, .4 + .6 * rnd(i * 3), .07, t - t0 - .3, 9, i + 300, (math.sin(a) * .7, math.cos(a) * .7))
def leak(fx, t, eye):
    """Before the patch is out, the eye already lets some through."""
    k = ph(t, 2.6, 4.6) * (1 - ph(t, 6, 9))
    if k <= 0: return
    e = v3(*eye)
    for i in range(2): tongue(fx, e + v3(.03 * i - .02, .03, -.02 + .02 * i), (.22 + .16 * i) * k * (1.7 if t > RIP else 1), .020 * k + .006, t, i + 260, .95, (.45, -.55), .25, low=.6)
# ------------------------------------------------------------------ 4 Kendo a Duas Maos
HIT4 = 12.
def kendopose(t):
    hi = dict(armR=(-.58, .10, .82), blade=(.0, -.93, .30), edge=(0, .32, .95), two=1., twist=0., lean=-.13, side=0., legR=(.30, .05), legL=(-.40, .05), z=-.05, head=(0, .02), foot=.05); lo = dict(armR=(-.55, .80, -.46), blade=(0, .74, -.67), edge=(0, -.67, -.74), lean=.42, legR=(.66, .06), legL=(-.72, .06), z=-.22, head=(0, -.16))
    return keys([(0, REST), (3.4, dict(armR=(-.52, .78, -.36), armL=(.5, .7, -.4), blade=(0, .70, .71), edge=(0, .70, -.70), two=1., twist=0., legR=(.22, .05), legL=(-.26, .05), foot=.05)), (7.4, hi), (10.8, dict(hi, lean=-.17)), (11.5, dict(armR=(-.55, .72, .42), blade=(0, .62, .78), edge=(0, .78, -.62), lean=.08), 'i'), (12.5, lo, 'l'), (22, dict(lo, lean=.46, z=-.25)), (25, dict(lean=.40, z=-.22)), (28, dict(lean=.44, z=-.24)), (30, dict(two=0.)), (38, REST)], t)
def kendofp(t):
    hi = dict(h=(.0, 1.06, .78), b=(0, -.42, .91), e=(0, .91, .42), two=1., on2=1., sh=(1.0, .60, .74)); lo = dict(h=(.02, .82, -.50), b=(0, .93, -.30), e=(0, -.30, -.95), sh=(.44, -.12, -.56))
    return keys([(0, FREST), (3.4, dict(h=(.05, .76, -.44), b=(-.02, .42, .90), e=(0, .90, -.42), two=1., on2=1.)), (7.4, hi), (10.8, dict(h=(.0, 1.03, .80))), (11.5, dict(h=(.02, .92, .14), b=(0, .62, .78), e=(0, .78, -.62), sh=(.5, .1, -.45)), 'i'), (12.5, lo, 'l'), (22, dict(h=(.02, .77, -.53))), (25, dict(h=(.02, .77, -.50))), (28, dict(h=(.02, .77, -.53))), (31, dict(two=0., on2=0.)), (37, FREST)], t)
def ryodan(fx, t, fine=1., gold=False, power=1., fp=False):
    """One straight line from the sky to the ground. It passes, and what was one is two: the line opens to both sides, and so does the paving."""
    a = t - HIT4; R = 3.35 * (.72 + .28 * power); O = v3(0, .35, 1.25)
    arc = lambda th, r, x=0.: np.column_stack([np.full(len(th), x) if np.ndim(x) == 0 else x, O[1] + np.cos(th) * r, np.maximum(.03, O[2] + np.sin(th) * r)])
    k = ph(t, 11.1, 12.3); gone = ph(t, 14, 20)
    if k > 0 and gone < 1:
        head = r_(125 - 158 * k); tail = r_(125 - 158 * k + 118 * min(1, k * 1.6) * (1 - .35 * gone)); th = np.linspace(head, min(tail, r_(125)), 46); n = 46; u = np.linspace(0, 1, n); op = EASE['o'](ph(t, 12.4, 16)) ; body = np.minimum(1, u * 6 + .15) * (1 - u) ** .5
        for sg in (1, -1): # after the hit, two halves
            x = sg * (.02 + .62 * op) * (1 - .5 * u) if op > 0 else 0.
            if op <= 0 and sg < 0: continue
            ragged_ = lambda P, W, A=1.: bright(fx, lambda: inked(fx, P, W, None, A, .75 * gone, .035, Y[0], Y[1], 0, 3)) if gold else inked(fx, P, W, None, A, .75 * gone, .035, WHT, PAL, 2, 3)
            ragged_(arc(th, R, x), (.21 if op <= 0 else .11 * (1 - op * .6)) * (.75 + .25 * power) * body + .002)
        for h in some(20, max(.5, fine)):
            r = R * (.62 + .44 * rnd(h * 3)); sg = 1 if h % 2 else -1; x = sg * (.03 + .30 * rnd(h * 5)) * (1 + 2.4 * op); i0, i1 = int(n * .25 * rnd(h * 7)), n - int(n * .5 * rnd(h * 11)); q = arc(th[i0:i1], r, x); fx.strip(q, (.006 + .016 * rnd(h * 13)) * np.sin(np.linspace(.2, 3.0, len(q))) * (1 - gone * .6), None, (Y[1] if gold else WHT) if h % 3 else INK, .9, .1 + .7 * gone, seed=h, lit=1. if gold and h % 3 else None)
    if a < 0: return
    L = 1.2 + 3.5 * power; g = EASE['o'](cl(a / 2)); out = 1 - ph(t, 58, 70)
    if out > 0:
        P = np.column_stack([.05 * (noise1(np.arange(26) * .8, 4) - .5), .75 + np.linspace(0, L, 26), np.full(26, .004)]); crack(fx, P, .20 * (.6 + .4 * power), g, .9 * (1 - cl(a / 9)) if gold else 0, out, 2)
        for i in range(11):
            q = (i + .5) / 11
            for sg in (1, -1):
                b = a - q * 1.6; 
                if q * L > L * g + .1 or b < 0: continue
                up = EASE['o'](cl(b / 2)) * out; s = .5 + .5 * rnd(i * 3 + (sg > 0)); w = .26 * (1 - .35 * q) * (.7 + .3 * power); slab(fx, (sg * (.20 + w * .80), .78 + q * L, .02 + .12 * up * s), w, L / 24, .07, .10 * (rnd(i * 7) - .5), -sg * up * (.34 + .30 * s), hx('8E8D95') * (.86 + .2 * rnd(i * 5)))
    for i in some(44, fine): q = rnd(i * 3); sg = 1 if i % 2 else -1; b = a - q * 1.8; splash(fx, sg * (.12 + .2 * rnd(i)), .8 + q * L, (.55 + 1.05 * rnd(i * 5) ** 1.3) * (.6 + .4 * power) * (1.1 - .4 * q), .085 + .07 * rnd(i * 7), b, 9 + 3 * rnd(i), i + 500, (sg * (.45 + .7 * rnd(i * 11)), .15)); i % 2 == 0 and stone(fx, sg * .2, .8 + q * L, sg * (.05 + .10 * rnd(i)), .02, .34 + .25 * rnd(i * 3), .05 + .06 * rnd(i * 7), b, 18, i + 40)
    for i in some(18, fine): q = rnd(i * 7); sg = 1 if i % 2 else -1; dust(fx, sg * (.5 + .8 * rnd(i) + .05 * a), .9 + q * L, .22, .55, a - q * 2, 18, i + 600, .55)
def breath(fx, t, at, fp=False):
    """All his wind went into it: two breaths, seen."""
    for b in (20.5, 26.5):
        for i in range(5):
            a = t - b - i * .5
            if 0 <= a < 9: f = a / 9; p = v3(*at) + v3(.05 * (rnd(i) - .5) * (1 + 4 * f), (.10 + .5 * f) * (1 if not fp else .6), .05 - .10 * f + .10 * f * f); fx.puff(p, (.05 + .13 * f) * (1 if not fp else .35), hx('F2F3F6'), .75 * (1 - f), .15 + .6 * f, i + int(b))
# ------------------------------------------------------------------ one frame
FOES1 = [(.25, 3.5), (-1.9, 3.3), (2.0, 3.7)]
VIEW = {1: ((-6.0, -.9, 2.7), (.0, 2.1, .95), 45), 2: ((-6.6, 8.8, 3.1), (-.3, .9, 2.2), 50), 3: ((-3.6, 5.0, 1.9), (0, 0, 1.95), 50), 4: ((-6.3, .3, 2.5), (.1, 2.0, 1.55), 50)}
class Stage:
    def __init__(s, night=False, snow=False): reset(); world(night, snow); s.night, s.snow = night, snow; s.P = shinigami('a'); s.E = [hollow(f'e{i}') for i in range(3)]; s.old = olditem('o'); s.fx = fxobject(); s.cam = camera()
    def vm(s, q):
        """Where the hand and the blade are in first person."""
        M = s.cam.matrix_world @ Matrix.Rotation(-math.pi / 2, 4, 'X'); h = Vector(q['h']); K = M @ Matrix.Translation(h) @ frame(q['b'], -Vector(q['e'])); return M, h, K
    def viewmodel(s, q):
        P = s.P; show(P, False); M, h, K = s.vm(q); sh = Vector(q['sh']); d = (h - sh).normalized(); A = M @ Matrix.Translation(h - d * (9.4 * PX)) @ armframe(d, (1, 0, 0))
        for n in ('armR', 'armRs'): P[n].matrix_world = A; P[n].hide_render = False
        P['katana'].matrix_world = K
        for o in P['katana'].children: o.hide_render = False
        if q.get('on2', 0) > 0:
            h2 = Vector(q['h2']); g = M.inverted() @ (K @ Vector((0, 0, -4.2 * PX * SC))); h2 = h2.lerp(g, q.get('two', 0.)); sh = Vector((-q['sh'][0] + .10 * (1 - q.get('two', 0.)), q['sh'][1], q['sh'][2] - .62 * (1 - q.get('two', 0.)))); d = (h2 - sh).normalized(); A = M @ Matrix.Translation(h2 - d * (9.4 * PX)) @ armframe(d, (1, 0, 0))
            for n in ('armL', 'armLs'): P[n].matrix_world = A; P[n].hide_render = False
            if q.get('fly') == 'hand': P['fly'].matrix_world = A @ Matrix.Translation((.5 * PX, 1. * PX, -13 * PX)) @ Matrix.Rotation(1.25, 4, 'X') @ Matrix.Rotation(.3, 4, 'Z'); [setattr(o, 'hide_render', False) for o in P['fly'].children]
    def draw(s, te, t, view, path, w=760, h=480, spp=12, opt='', reduced=False, eye=None, at=None, fov=None, den=True, level=1., power=1.):
        tone('roxo' if opt == 'roxo' else 'amarelo'); lit = 1. if not s.night else .34; hr = math.pi; foes = []; gold = opt == 'solto'; fp = view == 'fp'; fine = .4 if reduced else .5 if view == 'longe' else 1.
        pf, ff = {1: (cutpose, cutfp), 2: (presspose, pressfp), 3: (patchpose, patchfp), 4: (kendopose, kendofp)}[te]; pf, ff = (backpose, backfp) if opt == 'volta' else (pf, ff); q, f = pf(t), ff(t)
        if gold: q['patch'] = False
        if te == 1:
            for i, (x, y) in enumerate(FOES1): a = t - HIT1; k = EASE['o'](cl(a / 5)); foes.append(dict(at=(x * (1 + .16 * k), y + .6 * k), z=.35 * math.sin(math.pi * cl(a / 7)), yaw=hr + math.atan2(-x, y) * -1 * .6, fall=-.42 * k * (1 - .6 * ph(t, 14, 24)), side=.12 * k, legR=(.4 * k, .05), legL=(-.3 * k, .05), head=(0, -.2 * k)))
        elif te == 2:
            for i, (x, y) in enumerate(FOES2): k, z, sl = bent(t, i); r = math.hypot(x, y); foes.append(dict(at=(x + x / r * sl, y + y / r * sl), yaw=hr + math.atan2(-x, y) * -1, fall=k, z=z, legR=(-1.0 * k, .10), legL=(1.5 * k, .10), head=(0, -k * .9), armR=mix((.1, .75, -.5), (.30, .35, -.9), cl(k * 2.4)), armL=mix((-.1, .75, -.5), (-.30, .35, -.9), cl(k * 2.4))))
        elif te == 3:
            foes = [dict(at=(.3, 4.6), yaw=hr, fall=-.10 * ph(t, 5, 7)), dict(at=(-2.4, 5.4), yaw=hr + .3), dict(at=(2.6, 5.2), yaw=hr - .3)]
            if not fp: foes = []
        elif te == 4: a = t - HIT4; k = EASE['o'](cl(a / 6)) * (.4 + .6 * power); foes.append(dict(at=(0, 3.4 + 1.2 * k), z=.45 * k * math.sin(math.pi * cl(a / 9)), yaw=hr, fall=-.62 * k * (1 - .4 * ph(t, 22, 32)), legR=(.7 * k, .12), legL=(.4 * k, .12), armR=mix((.1, .75, -.5), (.8, .5, .3), k), armL=mix((-.1, .75, -.5), (-.8, .5, .3), k), head=(0, .3 * k)))
        for i, E in enumerate(s.E): pose(E, dict(dict(armR=(.1, .75, -.5), armL=(-.1, .75, -.5)), **foes[i])) if i < len(foes) else show(E, False)
        for o in s.old.children: o.hide_render = True
        if fp:
            pit = {1: -.13, 2: .08, 3: -.02, 4: -.10}[te]; sk = 0
            if te == 4 and not reduced and t > HIT4: sk = .018 * math.exp(-(t - HIT4) / 2.5) * math.sin((t - HIT4) * 3.1)
            if te == 1 and not reduced and t > HIT1: sk = .010 * math.exp(-(t - HIT1) / 2) * math.sin((t - HIT1) * 3.1)
            d = Vector((0, math.cos(pit + sk), math.sin(pit + sk))); look(s.cam, Vector((0, 0, 1.62)), Vector((0, 0, 1.62)) + d, 70); pts = lambda u: (lambda K: (np.array(K @ Vector((0, 0, GUARDZ))), np.array(K @ Vector((0, 0, TIPZ)))))(s.vm(ff(u))[2]); s.viewmodel(f)
        else:
            def pts(u): g = pf(u); pose(s.P, g); return np.array(g['_guard']), np.array(g['_tip'])
            pose(s.P, q)
            if view == 'alvo':
                p = {1: FOES1[0], 2: FOES2[0], 3: (.3, 4.6), 4: (0, 3.4)}[te]; show(s.E[0], False); dn = .28 * EASE['o'](ph(t, 0, 4)) if te == 2 else 0; bk = 1.2 * EASE['o'](cl((t - HIT4) / 6)) if te == 4 else .6 * EASE['o'](cl((t - HIT1) / 5)) if te == 1 else .6 * EASE['o'](cl(t / 6)) if te == 2 else 0; look(s.cam, (p[0], p[1] - .1 + bk, 1.6 - dn), (0, 0, {1: 1.2, 2: 2.35, 3: 1.6, 4: 1.7}[te]), 70)
            elif view == 'longe': look(s.cam, (-12, 20.5, 3.6) if te in (2, 3) else (-22, -8, 3.2), (0, 1.6, 2.7 if te in (2, 3) else 2.0), 20 if te in (2, 3) else 17)
            else: e, a, fv = VIEW[te]; look(s.cam, eye or e, at or a, fov or fv)
        fx = FX(np.array(s.cam.matrix_world.translation), lit, 1.6 if view in ('fp', 'alvo') else 0); K = s.P['katana'].matrix_world.copy(); edge = (K @ Vector((0, 0, GUARDZ)), K @ Vector((0, 0, TIPZ)))
        if te == 1: swing(fx, pts, t, 3.7, 5.8, 1.32 if not fp else 1.12, gold, wide=1.5 if not fp else .62, scr=6); torn_ground(fx, t, fine, gold); [ripped(fx, foes[i]['at'], 1.15 + foes[i]['z'], t - HIT1, 11, -.75, i * 9 + 2, 1., gold) for i in range(3) if not (view == 'alvo' and i == 0)]
        elif te == 2: pressure(fx, t, view, 'peso' if opt == 'peso' else '', fine, [foes[i]['at'] for i in range(3) if not (view == 'alvo' and i == 0)])
        elif te == 3:
            if opt == 'volta': aura(fx, 100 + t, level * (1 - ph(t, 2.6, 6.5)), fine, edge, True, fp)
            elif not fp: leak(fx, t, s.P['head'].matrix_world @ Vector((2.4 * PX, 4.3 * PX, 3.6 * PX)))
            if opt != 'volta': column(fx, t, fp, fine)
            lv = level * ph(t, 6, 10) * (opt != 'volta')
            if opt == 'borda' and fp:
                M = s.cam.matrix_world
                for i in range(30): u = i / 29; x = -.92 + 1.84 * u; z = -.62 - .02 * rnd(i); p = M @ Vector((x, z + .30 * abs(2 * u - 1) ** 5, -.95)); tongue(fx, p, (.16 + .20 * rnd(i * 3)) * (1 + 1.5 * abs(2 * u - 1) ** 3) * lv, .05, t, i, .85, (0, 0), .15)
                for i in range(14): sg = 1 if i % 2 else -1; p = M @ Vector((sg * .90, -.5 + 1.0 * (i // 2) / 7, -.95)); tongue(fx, p, .30 * lv, .05, t, i + 60, .85, (-sg * .1, 0), .15)
            else: aura(fx, t, lv, fine, edge, True, fp)
            if 5.4 <= t < 12 and not fp and opt != 'volta': a = t - 5.4; g = Matrix.Translation((-1.0 - .32 * a, .5 + .10 * a, 1.75 + .16 * a - .030 * a * a)) @ Matrix.Rotation(a * .9, 4, 'Y') @ Matrix.Rotation(a * .6, 4, 'X'); s.P['fly'].matrix_world = g; [setattr(o, 'hide_render', False) for o in s.P['fly'].children]
        elif te == 4: ryodan(fx, t, fine, gold, power, fp); [ripped(fx, (foes[0]['at'][0], foes[0]['at'][1]), 1.15 + foes[0]['z'], t - HIT4, 12, 1.52, 5, 1.35, gold, True)] if view != 'alvo' else None; breath(fx, t, (0, .62, 1.30) if fp else tuple(s.P['head'].matrix_world @ Vector((0, 5 * PX, 1.5 * PX))), fp)
        if gold: aura(fx, 60 + t, 1., fine, edge, True, fp)
        if not fp: pose(s.P, dict(q, fly=s.P['fly'].matrix_world.copy() if te == 3 and opt != 'volta' and 5.4 <= t < 12 else q.get('fly')))
        fx.build(s.fx); s.faces = len(fx.F); render(path, w, h, spp, den); return s
