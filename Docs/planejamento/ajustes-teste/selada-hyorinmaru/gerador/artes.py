"""The four sealed arts of Hyorinmaru: poses, first person and effects, by tick. Axes: +x right, +y ahead, +z up."""
from base import *
WHT, PAL, STE, DRK, INK = hx('FBFDFF'), hx('D5E6F2'), hx('93B0C6'), hx('4A6A86'), hx('14202E'); DUS = hx('C6D3DE'); DUD = hx('8CA3B6'); SPA, SPB = hx('FFD27A'), hx('FF8A2E'); SLV, SLD = hx('4B8F84'), hx('26544F'); COLD = hx('BFE4F7')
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
    g = (1 - (1 - cl(age / 3)) ** 3) * h; f = cl(age / life); n = 7; s = np.linspace(0, 1, n); P = np.column_stack([x + lean[0] * s ** 1.5 * h, y + lean[1] * s ** 1.5 * h, s * g + .02]); W = w * (1 - s) ** .7 * (1 + .25 * np.sin(s * 9 + seed)); c = np.array([DUD * (1 - q) + hx('EEF5FA') * q for q in s]); fx.strip(P, W + .002, None, c, .92 * (1 - f ** 3), .12 + f * .8, prof=(-1, 0, 1), uvs=(2.4, 1.2), seed=seed)
def soft(fx, p, r, C, A, seed=0, flat=1.):
    """Round of cold air with no edge."""
    at = np.array(p, float); v = at - fx.cam; v /= np.linalg.norm(v); x = np.cross(v, (0, 0, 1)); x /= np.linalg.norm(x); y = np.cross(x, v); k = 14; V = [at]; AL = [A]
    for q, al in ((.55, .62), (1., 0.)):
        for i in range(k): a = 6.2832 * i / k; w = r * q * (.86 + .26 * rnd(seed * 31 + i)); V.append(at + (x * math.cos(a) + y * math.sin(a) * flat) * w); AL.append(A * al)
    F = [(0, i + 1, (i + 1) % k + 1) for i in range(k)] + [(i + 1, k + i + 1, k + (i + 1) % k + 1, (i + 1) % k + 1) for i in range(k)]; fx.add(V, F, C, AL)
def dust(fx, x, y, z, r, age, life, seed, A=.8):
    if 0 <= age <= life: f = age / life; soft(fx, (x, y, z + f * .22), r * (.7 + .9 * f ** .5), hx('F2F8FC'), A * (1 - f ** 1.5), seed)
def stone(fx, x, y, vx, vy, vz, r, age, life, seed):
    if 0 <= age <= life: z = max(r * .5, vz * age - .055 * age * age + .05); fx.cube((x + vx * min(age, 9), y + vy * min(age, 9), z), r * (1 if age < life - 3 else (life - age) / 3), hx('8E8D95') * (.8 + .3 * rnd(seed)), seed + age * .5)
def body_line(fx, at, z, w, tilt, age, life, yaw=0., face=1):
    """Clean cut on a body: a white line that opens and closes."""
    if not 0 <= age <= life: return
    f = cl(age / 1.2) * (1 - cl((age - life + 4) / 4)); d = v3(*at, z) - fx.cam; d /= np.linalg.norm(d); c = v3(*at, z) - d * .28; x = np.cross(d, (0, 0, 1)); x /= np.linalg.norm(x); s = np.linspace(-1, 1, 9); P = c + (x * math.cos(tilt) + v3(0, 0, 1) * math.sin(tilt)) * (s * w)[:, None]; inked(fx, P, .028 * f * np.cos(s * 1.45) + .001, None, 1, 0, .012)

# at rest he keeps the long blade low and ahead, knees bent: ready, not still
REST = dict(armR=(.30, .34, -.89), armL=(-.16, .10, -1), blade=(-.10, .86, -.36), edge=(0, -.4, -.9), legR=(-.22, .05), legL=(.20, .05), lean=.05, twist=-.10, side=0., head=(0., 0.), z=-.02, foot=.12, sheathed=False)
FREST = dict(h=(.60, .80, -.44), b=(-.26, .52, .81), e=(-.1, .85, -.55))
# ------------------------------------------------------------------ hoarfrost on the floor: feathers, not rings
def feather(seed, L, half, step=.30, y0=0.):
    """One feather of frost along +y: (points, width, length along the axis where it is born)."""
    out = []; n = int(L / .16) + 2; ys = np.linspace(0, L, n); xs = np.array([.05 * math.sin(i * 1.7 + seed) for i in range(n)]) * np.minimum(1, ys); out.append((np.column_stack([xs, ys]), .034 * (1 - .7 * ys / L), 0., 0))
    k = 0; y = .10
    while y < L - .15:
        for sg in (1, -1):
            h = half(y) * (.55 + .45 * rnd(seed * 31 + k * 7 + (sg > 0))); an = r_(50 + 12 * rnd(seed * 17 + k * 3 + (sg > 0))) ; m = max(4, int(h / .12)); s = np.linspace(0, 1, m); B = np.column_stack([np.interp(y, ys, xs) + sg * math.sin(an) * h * s, y + math.cos(an) * h * s + .10 * h * s * s]); out.append((B, .020 * (1 - .6 * s), y, 1))
            c = int(h / .17)
            for j in range(1, c):
                p = B[min(m - 1, int(j / c * (m - 1)))]; l = h * .30 * (1 - j / c) + .05; 
                for g in (.35, 1.55): a2 = sg * an * g + (0 if g < 1 else -sg * .1); d = np.array([math.sin(a2), math.cos(a2)]); out.append((np.array([p, p + d * l * .55, p + d * l]), np.array([.012, .008, .002]), y + .1 * j, 2))
        k += 1; y += step * (.8 + .5 * rnd(seed + k))
    return out
FEA = {}
def frost_floor(fx, key, seed, L, half, at, yaw, front, gone, fine=1, step=.30, big=1., sweptto=None):
    """front: how far along it has settled. gone: 0 to 1, melts from the tips to the middle."""
    if front <= 0 or gone >= 1: return
    if key not in FEA: FEA[key] = feather(seed, L, half, step)
    c, s = math.cos(yaw), math.sin(yaw)
    for i, (B, w, born, lv) in enumerate(FEA[key]):
        if lv == 2 and (gone > .35 or fine < 1 and rnd(i) > fine): continue
        g = cl((front - born) / .55) * (1 if lv == 0 else cl(1.5 - gone * 1.7) if lv == 1 else 1)
        if lv == 0: 
            m = B[:, 1] <= front
            if m.sum() < 3: continue
            B = B[m]; w = w[m]; g = 1
        elif g <= .05: continue
        P = B[0] + (B - B[0]) * g
        if sweptto is not None: th = np.array([swept(sweptto, 1.0 + max(0, q)) for q in P[:, 1]]); rr = 1.0 + P[:, 1]; P = np.column_stack([-np.sin(th) * rr + P[:, 0] * np.cos(th), np.cos(th) * rr + P[:, 0] * np.sin(th)])
        P = np.column_stack([at[0] + P[:, 0] * c - P[:, 1] * s, at[1] + P[:, 0] * s + P[:, 1] * c, np.full(len(P), .012 + .001 * lv)]); T = np.gradient(P, axis=0); S_ = np.column_stack([-T[:, 1], T[:, 0], np.zeros(len(P))]); S_ /= np.maximum(np.linalg.norm(S_, axis=1, keepdims=True), 1e-9); W = np.asarray(w) * big * (1 - .75 * gone) + .001
        fx.strip(P, W + (.020 if lv < 2 else .011), S_, hx('2C4862'), .92 * (1 - gone ** 2), .25 * gone, uvs=(2, 2), seed=i); fx.strip(P + (0, 0, .005), W, S_, WHT if lv < 2 else PAL, .98, .30 * gone, uvs=(2, 2), seed=i)
def flake(fx, p, r, C, spin, A=1.):
    """A flake of frost: thin square chip, two tones."""
    q = Quaternion((.3, .8, .5), spin).to_matrix(); V = [tuple(np.array(p) + np.array(q @ Vector((x * r, y * r * .8, 0)))) for x, y in ((-1, -.6), (.7, -1), (1, .7), (-.5, 1))]; fx.add(V, [(0, 1, 2, 3)], np.array([C * .86, C, C, C * .92]), A)
def breath(fx, o, d, age, life=22, seed=0, A=1., big=1.):
    """White breath: three or four soft lumps that leave the mouth, slow down and sink a little."""
    if not 0 <= age <= life: return
    f = age / life
    for i in range(4):
        a = age - i * 1.1
        if a < 0: continue
        r = .30 * (1 - math.exp(-a * .16)) * (.55 + .2 * i); p = v3(*o) + v3(*d) * (r * 1.9) + v3((rnd(i + seed) - .5) * .10, 0, .05 * (rnd(i * 3 + seed) - .5) - .0012 * a * a * .2); rr = (.045 + .085 * f ** .6) * (1.25 - .15 * i) * big; al = A * (1 - f ** 1.6); soft(fx, p + (p - fx.cam) * .01, rr * 1.35, STE, .38 * al, seed + i); soft(fx, p, rr, WHT, .95 * al, seed + i)
def sink(fx, x, y, z, age, life, seed, A=.5, r=.12, out=(0, 0)):
    """Cold air falls: a wisp that leaves the cloth, goes down and spreads by the floor."""
    if 0 <= age <= life: f = age / life; zz = max(.05, z * (1 - f * 1.25)); s = max(0, f - .55); soft(fx, (x + out[0] * (.25 * f + s * 1.3), y + out[1] * (.25 * f + s * 1.3), zz), r * (1.1 + 1.5 * f), hx('F2F8FC'), A * min(1, f * 6) * (1 - f ** 2), seed, .8)
def hoar(fx, a, b, side, n, h, k, seed=0, A=1.):
    """Bristles of frost along an edge from a to b: only up to k of its length."""
    a, b = v3(*a), v3(*b); d = b - a; sd = v3(*side); up = d / np.linalg.norm(d)
    for i in range(n):
        s = (i + .5 + .5 * (rnd(i * 3 + seed) - .5)) / n
        if s > k: continue
        g = cl((k - s) * 6); sg = 1 if rnd(i * 7 + seed) > .32 else -1; p = a + d * s; q = p + (sd * sg + up * (.5 * rnd(i * 11 + seed) - .1)) * h * (.35 + .65 * rnd(i * 5 + seed) ** 1.6) * g; fx.strip(np.array([p, (p + q) / 2, q]), np.array([.011, .007, .001]) * (h / .06) ** .5 + .003, None, DRK, .75 * A); P = np.array([p, (p + q) / 2, q]); fx.strip(P + (fx.cam - P) * .004, np.array([.011, .007, .001]) * (h / .06) ** .5, None, WHT, A)
def blade_rime(fx, E, k, seed=0, dense=30):
    """Frost along the back and the face of the blade. E: guard, tip, direction of the back."""
    if k <= .02: return
    a, b, sd = E; d = b - a; n = 26; s = np.linspace(0, 1, n); s = s[s <= k]
    if len(s) > 2: P = a + d * s[:, None] + sd * .012; W = .020 * (.55 + .45 * np.sin(s * 47 + seed) ** 2) * np.minimum(1, (k - s) * 9 + .12); P = P + (fx.cam - P) * .012; fx.strip(P + (P - fx.cam) * .003, W + .006, None, DRK, .7); fx.strip(P, W, None, WHT, 1, .10, uvs=(9, 9), seed=seed)
    hoar(fx, a + sd * .02, b + sd * .02, sd, dense, .060, k, seed)
def streaks(fx, x, y, k, n=9, h=1.9, r=.55, seed=0, t=0):
    """The columns of pale light that rise around him when he lets it out (ep. 48)."""
    for i in range(n): a = 6.283 * i / n + rnd(i) ; q = r * (.75 + .5 * rnd(i * 3)); u = ((t * .05 + rnd(i * 5)) % 1); z0 = u * .8; P = np.array([(x + math.cos(a) * q, y + math.sin(a) * q, z) for z in np.linspace(z0, z0 + h * (.4 + .6 * rnd(i * 7)), 7)]); fx.strip(P, .022 * k * np.sin(np.linspace(.15, 2.95, 7)), None, COLD if i % 2 else WHT, .75 * k)
def slivers(fx, t, t0, S, n=44, A=1., big=1.):
    """The scabbard comes apart in green slivers (ch. 131). S: matrix of the scabbard."""
    for i in range(n):
        s = rnd(i * 3 + 1); a = t - t0 - .6 * s; L = 11 + 5 * rnd(i * 5)
        if not 0 < a < L: continue
        p = np.array(S @ Vector(((rnd(i * 7) - .5) * .10, .02, s * 24 * PX))); v = v3((rnd(i * 11) - .5) * .30, -.10 - .20 * rnd(i * 13), .10 + .24 * rnd(i * 17)); g = (1 - math.exp(-a * .30)) / .30; p = p + v * g - v3(0, 0, .010 * a * a * .5); p[2] = max(.03, p[2]); ln = (.05 + .10 * rnd(i * 19)) * big; q = Quaternion((rnd(i) - .5, rnd(i * 2) - .5, rnd(i * 4) - .5), a * .55 + i).to_matrix() if i % 9 else Quaternion((0, 0, 1), i).to_matrix(); d = np.array(q @ Vector((0, 0, 1))); c = np.array(q @ Vector((1, 0, 0))); u = np.linspace(-1, 1, 6); P = p + d * (u * ln)[:, None] + c * (.35 * ln * u ** 2)[:, None]; W = .021 * big * np.cos(u * 1.45) * (1 if a < L - 3 else (L - a) / 3) + .001; fx.strip(P + (P - fx.cam) * .004, W + .008 * big, None, INK, .9 * A); fx.strip(P, W, None, SLV if i % 3 else SLD, A)
def crescent(fx, pts, w, t0, t1, t, A=1., fill=.0):
    """What the blade leaves: only its thread, near the body. pts: function tick -> (guard, tip)."""
    a, b = max(t0, t - .95), min(t, t1)
    if b - a < .08: return
    ts = np.linspace(a, b, 22); G = np.array([pts(q)[0] for q in ts]); T_ = np.array([pts(q)[1] for q in ts]); u = np.linspace(0, 1, 22); al = A * (1 - cl((t - t1) / 3))
    W = w * u ** 1.4 * np.minimum(1, (1 - u) * 6 + .3); inked(fx, T_, W + .002, (T_ - G) / np.maximum(np.linalg.norm(T_ - G, axis=1, keepdims=True), 1e-6), al, .15 + .7 * cl((t - t1) / 3), .024, WHT, PAL, 2, 3)
def gust(fx, o, yaw, L, w, age, life, seed=0, A=1., tilt=0., z0=0., curl=0.):
    """One sheet of cold air: flat and torn like a brush stroke, narrow where it is born, split at the end (ch. 593)."""
    if not 0 <= age <= life: return
    g = EASE['o'](cl(age / 2.6)); f = cl((age - 2.0) / (life - 2.0)); d = v3(-math.sin(yaw), math.cos(yaw), 0); sd = v3(math.cos(yaw) * math.sin(tilt), math.sin(yaw) * math.sin(tilt), math.cos(tilt)); n = 26; s0 = f ** 1.2 * .80; s = np.linspace(s0, 1, n); P = v3(*o) + d * (s * L * g)[:, None] + v3(0, 0, 1) * (z0 * np.sin(s * 2.4))[:, None]
    if curl: # swept, not shot: the stroke turns with the blade that pushed it. o is then (radius it leaves from, 0, height), yaw where it ends
        th = yaw + curl * (1 - s * g) ** 1.25; rr = o[0] + (L - o[0]) * (s * g); P = np.column_stack([-np.sin(th) * rr, np.cos(th) * rr, o[2] + z0 * np.sin(s * 2.6)]); T = np.gradient(P, axis=0); T /= np.maximum(np.linalg.norm(T, axis=1, keepdims=True), 1e-9); sd = np.column_stack([T[:, 1] * math.sin(tilt), -T[:, 0] * math.sin(tilt), np.full(n, math.cos(tilt))])
    for k, (lo, hi, sh) in enumerate(((-.05, 1, .92), (.12, .98, .55), (-.55, .82, .8), (.55, .70, .6))): # main sheet and the tongues beside it
        m = (s <= hi) & (s >= max(s0, lo + .05 * k)); q = P[m]
        if len(q) < 5: continue
        e = np.linspace(0, 1, len(q)); W = w * sh * (.30 if k else .62) * e ** .55 * np.minimum(1, (1 - e) * 2.4) ** .8 * (1 - .55 * f) + .002; off = 0 if k == 0 else w * (.62 if k == 1 else .52 if k == 3 else -.60); sq = sd[m] if curl else sd; q = q + sq * (off * e ** .8)[:, None]
        inked(fx, q, W, sq, A * (.92 - .10 * k), .24 + .56 * f + .10 * (k > 1), .020, WHT if k < 2 else PAL, PAL if k < 2 else STE, 2 if k == 0 else 1, seed * 7 + k, (.9, 2.2))
def frostburst(fx, c, age, n=26, seed=0, d=(0, 1, 0), big=1., A=1.):
    """Frost torn from a body: chips and white powder."""
    if age < 0 or age > 14: return
    for i in range(n):
        L = 6 + 7 * rnd(i * 3 + seed); 
        if age > L: continue
        v = v3((rnd(i * 5 + seed) - .5) * .30, (rnd(i * 7 + seed) - .5) * .22, .02 + .20 * rnd(i * 11 + seed)) + v3(*d) * .10; g = (1 - math.exp(-age * .28)) / .28; p = v3(*c) + v * g * big - v3(0, 0, .010 * age * age * .55); p[2] = max(.02, p[2]); flake(fx, p, (.018 + .028 * rnd(i * 13 + seed)) * big * (1 if age < L - 2 else (L - age) / 2), WHT if i % 4 else STE, age * .8 + i, A)
    for i in range(5): dust(fx, c[0] + (rnd(i + seed) - .5) * .5, c[1] + d[1] * .2, c[2] + (rnd(i * 3 + seed) - .5) * .5, .22 * big, age, 9, i + seed + 60, .55 * A)
# ------------------------------------------------------------------ 1 Saque das Costas
HIT = 6.
def arcdir(p, x=0.): return (x, math.cos(p), math.sin(p))
def drawpose(t):
    q = keys([(0, REST), (1.9, dict(armR=(.22, -.46, .86), armL=(-.62, .52, -.60), blade=(-.60, -.12, -.79), edge=(.3, -.9, 0), twist=-.36, lean=.20, legR=(-.55, .16), legL=(.52, .14), z=-.15, head=(.12, -.06)), 'o'), (4.4, dict(twist=-.50, lean=.26, z=-.18)), (6.3, dict(armL=(-.86, -.40, -.30), twist=.34, lean=.42, legR=(-.86, .10), legL=(.62, .12), z=-.27, head=(-.05, .12)), 'i'), (12.5, dict(lean=.38)), (18, dict(REST))], t)
    k = ph(t, 4.4, 6.3); k = k * k * (2.2 - 1.2 * k)
    if 4.4 <= t < 12.5: b = r_(244 - 270 * k - 5 * sm(ph(t, 6.3, 7.2))); a = r_(118 - 146 * k - 5 * sm(ph(t, 6.3, 7.2))); q.update(armR=arcdir(a, .22 - .42 * k), blade=arcdir(b, -.45 * (1 - k) ** 2 - .10 * k), edge=arcdir(b - math.pi / 2))
    elif t >= 12.5: e = r_(-31); q0 = dict(armR=arcdir(e, -.20), blade=arcdir(e, -.10), edge=arcdir(e - math.pi / 2)); z = sm(ph(t, 12.5, 18)); q.update({n: mix(q0[n], REST[n], z) for n in q0})
    return dict(q, sheathed=1.7 <= t < 4.5)
def drawfp(t): return keys([(0, FREST), (1.9, dict(h=(.68, .74, .16), b=(-.30, -.55, -.62), e=(0, -1, 0)), 'o'), (4.4, dict(h=(.69, .72, .21))), (5.1, dict(h=(.46, .70, .30), b=(-.05, .30, .95), e=(0, 1, -.2)), 'i'), (5.65, dict(h=(.32, .82, .0), b=(-.08, .85, .50), e=(0, .4, -.9)), 'l'), (6.3, dict(h=(.26, .84, -.35), b=(-.16, .90, -.10), e=(0, -.1, -1)), 'l'), (7, dict(h=(.25, .84, -.38), b=(-.18, .90, -.14))), (12.5, dict(h=(.26, .84, -.37))), (18, FREST)], t)
def half1(y): return (.7 + .35 * y) * .55
def draw_fx(fx, t, S, tip, view, ice='A', fine=1, reduced=False):
    if view != 'fp': slivers(fx, t, 4.5, S, 44 if not reduced else 16)
    else: # beside the shoulder, for who draws
        M = Matrix.Translation((.74, .75, 1.95)) @ frame((.05, .15, -.6), (1, 0, 0)); slivers(fx, t, 4.4, M, 20 if not reduced else 7, big=.42)
    crescent(fx, tip, .13, 4.7, 6.4, t)
    # the cut goes on: one line of cold wind down to the floor, straight ahead
    a = t - 5.7
    if 0 < a < 9:
        g = EASE['o'](cl(a / 1.9)); f = cl((a - 2.2) / 6); s = np.linspace(min(.93, f ** 1.1 * .9), 1, 30); y = 1.35 + (6.0 - 1.35) * g * s; P = np.column_stack([np.zeros(30), y, .13 + .10 * np.sin(s * 3)]); W = .16 * np.sin(np.clip(s, .02, 1) * 2.9) ** .8 * (1 - .5 * f) + .003; inked(fx, P, W, (0, 0, 1), 1, .10 + .7 * f, .028, WHT, PAL, 2, 5, (1.2, 2.2))
        inked(fx, P + (0, 0, -.10), W * .7, (1, 0, 0), .9, .10 + .7 * f, .020, WHT, STE, 1, 9, (1.2, 2.2))
    for i in some(40, fine):
        y = 1.4 + 4.6 * (i + .5) / 40; b = 5.8 + 1.7 * (y - 1.4) / 4.6; sg = 1 if i % 2 else -1; spike(fx, sg * .06, y, .12 + .34 * rnd(i * 3) ** 2, .03 + .04 * rnd(i * 5), t - b, 5 + 3 * rnd(i), i, (sg * (.7 + .7 * rnd(i * 7)), .8))
    if ice == 'A': frost_floor(fx, 'f1', 5, 4.7, half1, (0, 1.3), 0, 4.9 * EASE['o'](ph(t, 6.0, 9.5)), ph(t, 26, 46), fine if fine < 1 else 1, .27)
    if ice == 'C': crystals(fx, t)
    for i in some(26, fine): dust(fx, (rnd(i) - .5) * .7, 1.6 + 4.2 * rnd(i * 3), .10 + .16 * rnd(i * 7), .15 + .14 * rnd(i * 5), t - 6.0 - 1.4 * rnd(i * 3), 10 + 5 * rnd(i), i + 30, .60)
def crystals(fx, t):
    """What crosses the line: solid ice out of the floor. Drawn only to compare."""
    for i in range(26):
        y = 1.6 + 4.2 * (i + .5) / 26; b = 6 + 1.6 * (y - 1.6) / 4.2; g = EASE['o'](ph(t, b, b + 2)); 
        if g <= 0: continue
        x = (rnd(i * 3) - .5) * (.5 + .22 * y); h = (.30 + .75 * rnd(i * 5) ** 1.3) * g; r = .07 + .09 * rnd(i * 7); lx, ly = (rnd(i * 11) - .5) * .7 * h, .35 * h; V = [(x + r * math.cos(k * 1.2566), y + r * math.sin(k * 1.2566), 0) for k in range(5)] + [(x + lx * .6 + r * .85 * math.cos(k * 1.2566), y + ly * .6 + r * .85 * math.sin(k * 1.2566), h * .62) for k in range(5)] + [(x + lx, y + ly, h)]; Fc = [(k, (k + 1) % 5, 5 + (k + 1) % 5, 5 + k) for k in range(5)] + [(5 + k, 5 + (k + 1) % 5, 10) for k in range(5)]
        for k, q in enumerate(Fc): c = (hx('9FD4EE'), hx('E8F8FF'), hx('6FB4DC'), hx('BCE6F7'), hx('57A0CC'))[k % 5]; fx.add([V[j] for j in q], [tuple(range(len(q)))], c, .93)
# ------------------------------------------------------------------ 2 Corte Amplo
FAN = [-37, -25, -12.5, 0, 12.5, 25, 37]
def sweep(t): return 82 - 172 * sm(ph(t, 3.9, 6.7))
def widepose(t):
    if t < 3.9: return keys([(0, REST), (2.9, dict(armR=(-.66, .52, -.54), armL=(-.02, .42, -.90), blade=(-.56, -.80, -.22), edge=(-.5, .4, -.6), twist=.62, lean=.24, side=0., legR=(.50, .12), legL=(-.42, .14), z=-.19, head=(-.12, -.05)), 'o'), (3.9, dict(twist=.74, lean=.27, z=-.21))], t)
    a = sweep(t); tw = .74 - 1.36 * sm(ph(t, 4.0, 7.6)); w = r_(a) - tw; k = sm(ph(t, 4.8, 7.0))
    q = dict(REST, armR=(-math.sin(w), math.cos(w), -.34 + .28 * k), armL=mix((-.02, .42, -.90), (-.78, -.30, -.55), k), blade=ang(a - 16 * math.sin(math.pi * ph(t, 3.9, 7.4)) + 6, -.22 + .34 * k), edge=ang(a - 90), legR=mix((.50, .12), (-.64, .14), sm(ph(t, 3.9, 6.5))), legL=mix((-.42, .14), (.66, .10), sm(ph(t, 3.9, 6.5))), twist=tw, lean=.27 - .06 * k, z=-.21 + .02 * k, head=(-.05, 0))
    return keys([(12, q), (18, REST)], t) if t > 12 else q
def widefp(t):
    if t < 3.9: return keys([(0, FREST), (2.9, dict(h=(-.02, .66, -.40), b=(-.86, .10, .16), e=(-.3, .8, -.3)), 'o'), (3.9, dict(h=(-.08, .64, -.40), b=(-.92, -.06, .14)))], t)
    a = sweep(t); q = dict(h=(.20 - .36 * math.sin(r_(a * .72)), .44 + .38 * math.cos(r_(a * .8)), -.36 + .07 * sm(ph(t, 5, 7))), b=ang(a + 34 * math.cos(math.pi * ph(t, 3.9, 8.0)), .14), e=ang(a - 90)); return keys([(12, q), (18, FREST)], t) if t > 12 else q
ENDS = [39, 26, 13, 0, -13, -27, -40]; curl_of = lambda an: r_(62 - 32 * (an + 40) / 79) # the first ones turn less: nothing touches who is beside him, out of the rule
def swept(an, r): u = min(1, (r - 1.0) / 5.0); return r_(an) + curl_of(an) * (1 - u) ** 1.25
def wide_fx(fx, t, tip, view, fine=1, reduced=False):
    crescent(fx, tip, .08 if view != 'fp' else .035, 4.0, 6.9, t)
    for i, an in enumerate(ENDS):
        b = 4.4 + .9 * i / 6; gust(fx, (1.0, 0, .30 + .16 * (rnd(i * 3) - .5)), r_(an), 6.0 * (.92 + .08 * rnd(i * 7)), .155 + .06 * (i % 2), t - b, 7.5, i + 3, .74, 1.15 + .35 * (rnd(i * 5) - .5), .16, curl_of(an))
        for k in some(7, fine): u = rnd(i * 13 + k * 5); q = 1.6 + 4.2 * u; a = swept(an + 4 * (rnd(k * 3 + i) - .5), q); spike(fx, -math.sin(a) * q, math.cos(a) * q, .08 + .22 * rnd(i + k * 3) ** 1.6, .025 + .03 * rnd(k * 5 + i), t - b - .4 - 1.6 * u, 6, i * 9 + k, (.9, .7))
        for k in some(4, fine): u = rnd(i * 17 + k * 7 + 2); q = 1.6 + 4.2 * u; a = swept(an, q); dust(fx, -math.sin(a) * q, math.cos(a) * q, .10 + .1 * rnd(k), .16 + .12 * rnd(i + k), t - b - .3 - 1.6 * u, 11, i * 5 + k, .55)
        if i in (0, 2, 4, 6): frost_floor(fx, f'f2{i}', 11 + i, 4.9, lambda y: .16 + .12 * y, (0, 0), 0, 5.2 * EASE['o'](ph(t, b + .8, b + 4.6)), ph(t, 24 + i % 3, 42), fine if fine < 1 else .7, .34, .58, an)
# ------------------------------------------------------------------ 3 Revestimento de Geada
END = 120.; HIT3 = 44.
def coatk(t):
    """(part -> how white), blade."""
    g = lambda a, b: sm(ph(t, a, b)); f = 1 - .30 * ph(t, 30, 112); e = 1 - EASE['i'](ph(t, 113, 119)); h = .22 * (math.exp(-(t - HIT3) / 7) if t >= HIT3 else 0)
    k = {'armR': .56 * g(1, 5), 'armRs': .58 * g(1, 6), 'body': .50 * g(3.5, 10), 'head': .16 * g(6, 12), 'hair': .52 * g(5, 12), 'armL': .46 * g(5, 11), 'armLs': .52 * g(5, 12), 'legR': .34 * g(7, 13), 'legL': .34 * g(7, 13), 'legRs': .38 * g(7, 13), 'legLs': .38 * g(7, 13)}
    return {n: max(0, v * f * e - (h if n in ('body', 'armL', 'armLs') else 0)) for n, v in k.items()}, g(.6, 5) * (1 - ph(t, 22, 116) * .94) * (1 if t < 117 else max(0, (119.5 - t) / 2.5))
def coatpose(t):
    j = .14 * math.exp(-((t - HIT3 - .7) / 1.3) ** 2) if t > HIT3 - 1 else 0
    q = keys([(0, REST), (2.6, dict(armR=(1, .10, -.10), armL=(-.34, .06, -.94), blade=(.98, .10, .10), edge=(0, -.3, -1), twist=-.08, lean=.10, legR=(-.16, .16), legL=(.16, .16), z=-.05, head=(0, -.20)), 'o'), (10, dict(head=(0, -.14))), (13, dict(head=(0, .02))), (19, dict(REST))], t); return dict(q, lean=q['lean'] - j, twist=q['twist'] + j)
def coatfp(t):
    b = .012 * math.sin(t * .10); return keys([(0, FREST), (2.6, dict(h=(.48, .78, -.33), b=(.70, .46, .50), e=(.3, .8, -.5)), 'o'), (11, dict(h=(.48, .78, -.32))), (18, dict(FREST, h=(.58, .80, -.42 + b)))], t)
def coat_fx(fx, t, E, view, hand=None, mouth=None, fine=1, reduced=False, light=False):
    k, bl = coatk(t); 
    if light: bl = 0
    first = math.sin(math.pi * cl(t / 11)) if t < 11 else 0
    streaks(fx, 0, 0, first * (1 if view != 'fp' else .8) if not light else max(first, .55 * (1 - ph(t, 112, 120))), 10 if not light else 18, 2.0, .60 if view != 'fp' else 1.5, 0, t)
    if first > 0 or light: a, b, sd = E; P = a + (b - a) * np.linspace(-.05, 1.05, 14)[:, None]; W = .055 * (first if not light else .8) * np.sin(np.linspace(.2, 2.95, 14)); fx.strip(P + (P - fx.cam) * .004, W, None, COLD, .45); fx.strip(P + (P - fx.cam) * .002, W * .5, None, WHT, .6)
    blade_rime(fx, E, bl, 3, 34 if view == 'fp' else 26)
    # breath: at the start, and then every 26 ticks
    if mouth is not None:
        for b in (3, 26, 52, 78, 104): breath(fx, mouth[0], mouth[1], t - b, 22, b, .85 if view != 'fp' else .50, 1.25 if view != 'fp' else .62)
    if light: return
    # cold air falls from the sleeves and the blade
    if view != 'fp':
        for i in some(34, fine): per = 30 + 14 * rnd(i); a = (t - 2 + per * rnd(i * 5)) % per; an = 6.283 * rnd(i * 7); z = .5 + .9 * rnd(i * 3); b0 = t - a; vis = (.55 if 2 < b0 < 112 else 0) * (1.3 if b0 < 24 else .75); sink(fx, math.cos(an) * .30, math.sin(an) * .24, z, a, 26, i, vis, .10, (math.cos(an), math.sin(an)))
    a, b, sd = E
    for i in some(12, fine): per = 24 + 10 * rnd(i); q = (t - 3 + per * rnd(i * 5)) % per; s = rnd(i * 9 + int((t - q) / per)); 
    if 113 <= t <= 126:
        for i in range(40): p = (a + (b - a) * rnd(i * 3) if i < 14 else v3((rnd(i * 5) - .5) * .62, (rnd(i * 7) - .5) * .34, .5 + 1.25 * rnd(i * 11))); q = t - 113 - 4 * rnd(i * 13); (flake(fx, p + v3((rnd(i) - .5) * .02 * q, (rnd(i * 2) - .5) * .02 * q, -.012 * q * q), .030 if view != 'fp' or i >= 14 else .014, WHT if i % 3 else STE, q * .6 + i, 1 - cl((q - 6) / 4)) if 0 < q < 10 and (view != 'fp' or i < 14) else None)
# ------------------------------------------------------------------ 4 Choque Frio
FOE4 = 3.9
def shovepose(t, thrust=False):
    if thrust: return keys([(0, REST), (3.4, dict(armR=(.60, -.55, -.30), armL=(-.30, .90, -.10), blade=(-.05, .99, .06), edge=(0, 0, -1), twist=-.75, lean=.08, legR=(-.50, .10), legL=(.50, .08), z=-.14, head=(.10, 0)), 'o'), (4.6, dict(twist=-.80)), (5.8, dict(armR=(.0, 1., .02), armL=(-.80, -.55, -.10), blade=(-.02, 1, .02), twist=.58, lean=.30, legR=(-.95, .08), legL=(.72, .08), z=-.27, head=(0, 0)), 'i'), (12, dict(lean=.27)), (18, REST)], t)
    return keys([(0, REST), (3.2, dict(armR=(.14, .60, -.60), armL=(.30, .80, .16), blade=(-.86, .12, .50), edge=(0, 1, .1), twist=-.20, lean=-.04, legR=(-.46, .12), legL=(.40, .12), z=-.14, head=(.0, -.04)), 'o'), (4.6, dict(lean=-.10, twist=-.26, z=-.16)), (6.0, dict(armR=(-.08, .97, -.16), armL=(.26, .96, .22), blade=(-.86, .16, .48), twist=.16, lean=.36, legR=(-.92, .10), legL=(.66, .10), z=-.25, head=(0, .08)), 'i'), (11.5, dict(lean=.32)), (18, REST)], t)
def shovefp(t, thrust=False):
    if thrust: return keys([(0, FREST), (3.4, dict(h=(.62, .42, -.30), b=(-.20, .97, .06), e=(0, 0, -1)), 'o'), (5.8, dict(h=(.14, 1.02, -.28), b=(-.05, .99, .10)), 'i'), (12, dict(h=(.16, .98, -.29))), (18, FREST)], t)
    return keys([(0, FREST), (3.2, dict(h=(.46, .60, -.42), b=(-.97, .06, .26), e=(0, 1, 0), h2=(-.22, .66, -.40)), 'o'), (4.6, dict(h=(.47, .55, -.43), h2=(-.20, .61, -.41))), (6.0, dict(h=(.40, .86, -.34), b=(-.97, .06, .22), h2=(-.24, .92, -.32)), 'i'), (11.5, dict(h=(.41, .84, -.35), h2=(-.23, .90, -.33))), (14, dict(h2=(-.45, .5, -.9))), (18, dict(FREST, h2=(-.45, .5, -1.1)))], t)
def chillk(t):
    """How white the struck one is: from the chest outwards, then it thaws from the ends back."""
    g = lambda a, b: sm(ph(t, a, b)); o = lambda a, b: 1 - sm(ph(t, a, b)); return {'body': .62 * g(6, 8) * o(44, 67), 'armR': .56 * g(6.6, 9.5) * o(34, 56), 'armL': .56 * g(6.6, 9.5) * o(34, 58), 'legR': .46 * g(7.5, 11) * o(40, 62), 'legL': .46 * g(7.5, 11) * o(40, 64), 'head': .30 * g(7, 10) * o(32, 52)}
def slide(t): return .55 * EASE['o'](ph(t, 6, 13))
def shove_fx(fx, t, view, E, thrust=False, fine=1, reduced=False):
    a0 = .95; y1 = FOE4 - .22
    for i in range(3): # bows of cold air, laid like the blade that pushed them
        a = t - 5.2 - .45 * i
        if not 0 < a < 6: continue
        g = EASE['o'](cl(a / 1.5)); f = cl((a - 1.3) / 4.4); y = a0 + (y1 - a0) * g - .30 * i * g; w = (.72 + .34 * g) * (1 - .16 * i); u = np.linspace(-1, 1, 26); z = 1.22
        if thrust: rr = (.10 + .30 * g) * (1 - .2 * i); th = u * math.pi; P = np.column_stack([np.cos(th) * rr, np.full(26, y - .15 * i), z + np.sin(th) * rr]); W = .045 * (1 - f) + .002; S_ = np.column_stack([np.cos(th), np.zeros(26), np.sin(th)]); inked(fx, P, W, S_, .95, .10 + .6 * f, .022, WHT, PAL, 0, i)
        else: P = np.column_stack([u * w * .86, y - .42 * u ** 2 * (.6 + .4 * g), z - u * w * .46]); W = (.150 - .035 * i) * (1 - u ** 2) ** .8 * (1 - .6 * f) + .003; inked(fx, P, W, (.35, .25, .88), .96, .06 + .68 * f, .028, WHT, PAL if i == 0 else STE, 2, i + 21, (1.5, 2.2))
    for i in range(16): # lines of speed along the way
        a = t - 5.2 - .8 * rnd(i); 
        if not 0 < a < 5: continue
        g = EASE['o'](cl(a / 1.6)); f = cl((a - 1.2) / 3.4); x, z = (rnd(i * 3) - .5) * 1.1, 1.2 + (rnd(i * 5) - .5) * .9; yy = np.linspace(a0 + (y1 - a0) * max(0, g - .45) , a0 + (y1 - a0) * g, 8); P = np.column_stack([np.full(8, x), yy, np.full(8, z)]); fx.strip(P, .012 * (1 - f) * np.sin(np.linspace(.2, 3, 8)) + .001, None, WHT if i % 3 else DRK, .9 * (1 - f))
    if thrust: a = t - 5.4; g = EASE['o'](cl(a / 1.2)); f = cl((a - 1.5) / 5); P = np.column_stack([np.zeros(18), np.linspace(1.2 + 2.2 * f, 1.2 + (y1 - 1.2) * g, 18), np.full(18, 1.22)]) if a > 0 and f < 1 else None; (inked(fx, P, .055 * np.sin(np.linspace(.1, 3.0, 18)) * (1 - f) + .002, (0, 0, 1), 1, .5 * f, .022, WHT, PAL, 1, 4) if P is not None else None)
    c = (0, y1 + slide(t), 1.18); age = t - 6.2; frostburst(fx, c, age, 30 if not reduced else 12, 5, (0, .7, 0), 1.25)
    if 0 <= age < 5: # the blow itself: a short splash of white
        for i in range(12): an = 6.283 * i / 12 + .2 * rnd(i); jet(fx, c, (math.cos(an), -.25, math.sin(an) * .9), .34 + .45 * rnd(i * 3), .030, age - .06 * i, 5, i + 40)
    y = FOE4 + slide(t)
    for i in some(26, fine): # and the cold falls from the frozen one until it thaws
        per = 26 + 12 * rnd(i); a = (t - 8 + per * rnd(i * 5)) % per; b0 = t - a; an = 6.283 * rnd(i * 7); sink(fx, math.cos(an) * .30, y + math.sin(an) * .24, .4 + .9 * rnd(i * 3), a, 26, i + 80, .55 if 8 < b0 < 56 else 0, .10, (math.cos(an), math.sin(an)))
# ------------------------------------------------------------------ one frame
FOES = {1: [(.05, 4.5), (-2.75, 4.2), (2.65, 4.9)], 2: [(.05, 4.5), (-2.75, 4.2), (2.65, 4.9)], 3: [(.1, 2.6)], 4: [(0, FOE4), (-2.4, 5.0), (2.3, 5.4)]}
class Stage:
    def __init__(s, night=False, snow=False, back=True):
        BACK[0] = back; reset(); world(night, snow); s.night = night; s.snow = snow; s.P = shinigami('a'); s.E = [hollow(f'e{i}') for i in range(3)]; coat(s.P, ['head', 'hair', 'body', 'armR', 'armL', 'armRs', 'armLs', 'legR', 'legL', 'legRs', 'legLs']); [coat(E, ['head', 'body', 'armR', 'armL', 'legR', 'legL']) for E in s.E]; s.fx = fxobject(); s.cam = camera()
    def viewmodel(s, q):
        P = s.P; show(P, False); M = s.cam.matrix_world @ Matrix.Rotation(-math.pi / 2, 4, 'X')
        def arm(h, sh, ns): h = Vector(h); d = (h - Vector(sh)).normalized(); A = M @ Matrix.Translation(h - d * (9.5 * PX)) @ armframe(d, (1, 0, 0)); [(setattr(P[n], 'matrix_world', A), setattr(P[n], 'hide_render', False)) for n in ns]
        arm(q['h'], (.40, -.12, -.52), ('armR', 'armRs'))
        if q.get('h2'): arm(q['h2'], (-.42, -.10, -.56), ('armL', 'armLs'))
        P['katana'].matrix_world = M @ Matrix.Translation(q['h']) @ frame(q['b'], -Vector(q['e']))
        for o in P['katana'].children: o.hide_render = False
    def ends(s, te, t, view, opt):
        """Guard and tip of the blade at another tick, for the trail."""
        q = {1: drawpose, 2: widepose}[te](t) if view != 'fp' else None
        if view == 'fp':
            f = {1: drawfp, 2: widefp}[te](t); M = s.cam.matrix_world @ Matrix.Rotation(-math.pi / 2, 4, 'X'); K = M @ Matrix.Translation(f['h']) @ frame(f['b'], -Vector(f['e']))
        else: K = blade_of(q)
        return np.array(K @ Vector((0, 0, 4 * PX))), np.array(K @ Vector((.03, 0, TIP * PX)))
    def draw(s, te, t, view, path, w=760, h=480, spp=12, opt='', reduced=False, eye=None, at=None, fov=None, den=True):
        lit = 1. if not s.night else .36; foes = []; hr = math.pi; thrust = opt == 'thrust'
        for i, (x, y) in enumerate(FOES[te]):
            b = dict(at=(x, y), yaw=hr + (math.atan2(x, -y) - math.pi) * .6, fall=0.); hit = {1: i == 0, 2: True, 3: True, 4: i == 0}[te]
            if te in (1, 2) and hit: a = t - 6.0; k = .24 * math.exp(-max(0, a) / 4.5) * (a > 0); b.update(fall=-k, side=.10 * k * 10 * (0 if te == 1 else .4))
            if te == 3: u = EASE['i'](ph(t, 38, HIT3)); v = sm(ph(t, HIT3 + 1, HIT3 + 8)); near = sm(ph(t, 26, 40)) * (1 - sm(ph(t, 58, 76))); b.update(at=(x, 4.6 - 2.95 * near), fall=.18 * u * (1 - v), armR=mix((.15, .6, -.6), mix((.55, .1, .85), (-.35, 1, .05), u), sm(ph(t, 32, 38)) * (1 - v)))
            if te == 4 and hit: k = chillk(t); a = t - 6; c = cl(k['body'] * 1.3); j = (.012 * math.sin(t * 2.9) if 9 < t < 60 else 0); b.update(at=(x + j, y + slide(t)), fall=-.26 * math.exp(-max(0, a) / 6) * (a > 0) - .05 * c, armR=mix((.1, .75, -.5), (.22, .42, -.88), c), armL=mix((-.1, .75, -.5), (-.22, .42, -.88), c), head=(0, -.22 * c), legR=(-.12 * c, .02), legL=(.12 * c, .02))
            foes.append(b)
        for i, E in enumerate(s.E): pose(E, dict(dict(armR=(.1, .75, -.5), armL=(-.1, .75, -.5)), **foes[i])) if i < len(foes) else show(E, False)
        q = {1: drawpose, 2: widepose, 3: coatpose, 4: lambda z: shovepose(z, thrust)}[te](t); f = {1: drawfp, 2: widefp, 3: coatfp, 4: lambda z: shovefp(z, thrust)}[te](t)
        if te == 1: q['nosheath'] = 4.6 < t < 30
        if opt == 'carry': q = dict(q, sheathed=True, armR=(.13, .06, -1), armL=(-.13, .04, -1), lean=0, twist=0, legR=(-.04, .03), legL=(.04, .03), z=0)
        W = {1: ((-7.2, -1.9, 3.1), (-.3, 2.35, .72), 46), 2: ((-7.6, -2.6, 4.4), (-.2, 2.5, .45), 47), 3: ((3.1, 2.7, 1.85), (.05, .75, .98), 50), 4: ((-5.8, .4, 2.2), (0, 2.1, .92), 47)}
        if view == 'fp': e, pit = Vector((0, 0, 1.62)), {1: -.13, 2: -.13, 3: -.05, 4: -.06}[te]; look(s.cam, e, e + Vector((0, math.cos(pit), math.sin(pit))), 70.); s.viewmodel(f)
        else:
            pose(s.P, q)
            if view == 'alvo': y = {1: 4.5, 2: 4.5, 3: 1.65, 4: FOE4 + slide(t)}[te]; show(s.E[0], False); look(s.cam, (0, y - .1, 1.6), (0, 0, 1.15), 70)
            elif view == 'longe': look(s.cam, (-22, -8, 3.2), (0, 2.6, .9), 13)
            else: a, b, c = W[te]; look(s.cam, eye or a, at or b, fov or c)
        K = s.P['katana'].matrix_world; sd = np.array(K.to_3x3() @ Vector((1, 0, 0))); E = (np.array(K @ Vector((0, 0, 4.4 * PX))), np.array(K @ Vector((.02, 0, (TIP - .6) * PX))), sd / np.linalg.norm(sd)); s.edge = E
        rime(s.P, coatk(t)[0] if te == 3 and opt != 'light' else 0)
        for i, F_ in enumerate(s.E): a = t - 6.4; rime(F_, chillk(t) if te == 4 and i == 0 else ({'body': .46, 'armR': .3, 'armL': .3, 'legR': .36, 'legL': .36} if False else {n: (v * sm(cl(a / 2)) * (1 - ph(t, 20, 34))) for n, v in ({'body': .42, 'legR': .46, 'legL': .46} if te == 1 else {'body': .44, 'armR': .3, 'armL': .3}).items()}) if te in (1, 2) and i < len(foes) and (te == 2 or i == 0) and opt != 'B' else 0)
        fx = FX(np.array(s.cam.matrix_world.translation), lit, 2.2 if view in ('fp', 'alvo') else 0); fine = .4 if view == 'longe' or reduced else 1
        tip = lambda z: s.ends(te, z, view, opt)
        if te == 1:
            draw_fx(fx, t, s.P['sheath'].matrix_world, tip, view, opt or 'A', fine, reduced)
            if view != 'alvo': body_line(fx, foes[0]['at'], 1.12, .60, 1.45, t - 6, 12)
            frostburst(fx, (.05, 4.2, 1.1), t - 6.3, 22 if not reduced else 8, 3, (0, .4, .3)) if opt != 'B' else None
        elif te == 2:
            wide_fx(fx, t, tip, view, fine, reduced)
            for i, b in enumerate(foes):
                if view == 'alvo' and i == 0: continue
                x, y = b['at']; body_line(fx, (x, y), .92, .50, -.22, t - 6, 12); frostburst(fx, (x * .93, y * .93, 1.05), t - 6.3, 16 if not reduced else 6, i * 9 + 3, (x * .15, .4, .2))
        elif te == 3:
            if view == 'fp': M = s.cam.matrix_world @ Matrix.Rotation(-math.pi / 2, 4, 'X'); mo = (np.array(M @ Vector((-.02, .55, -.37))), np.array(M.to_3x3() @ Vector((-.10, .95, .02))))
            else: H = s.P['head'].matrix_world; mo = (np.array(H @ Vector((0, 4.6 * PX, 1.8 * PX))), np.array(H.to_3x3() @ Vector((0, .97, -.06))))
            coat_fx(fx, t, E, view, None, mo, fine, reduced, opt == 'light')
            if view == 'fp' and opt != 'light': # bristles on the sleeve and on the back of the hand
                k = coatk(t)[0]['armRs']; A_ = s.P['armRs'].matrix_world; [hoar(fx, np.array(A_ @ Vector((sx * 2.5 * PX, 2.6 * PX, 1.5 * PX))), np.array(A_ @ Vector((sx * 2.5 * PX, 2.6 * PX, -6 * PX))), np.array(A_.to_3x3() @ Vector((sx * .5, .85, 0))), 14, .030, 1.1 if k > .3 else k * 3, int(sx * 5) + 9) for sx in (-1, 0, 1)]
            elif opt != 'light' and coatk(t)[0]['body'] > .1: # what changes the outline: shoulders, hair
                T_ = s.P['body'].matrix_world; k = min(1, coatk(t)[0]['body'] * 2.4); [hoar(fx, np.array(T_ @ Vector((sx * 2 * PX, y * PX, 12.4 * PX))), np.array(T_ @ Vector((sx * 8 * PX, y * PX, 12.5 * PX))), (0, 0, 1), 7, .060, k, int(sx * 7 + y)) for sx in (-1, 1) for y in (-1.6, 1.6)]; H = s.P['head'].matrix_world; [hoar(fx, np.array(H @ Vector((-4.3 * PX, y * PX, 8.6 * PX))), np.array(H @ Vector((4.3 * PX, y * PX, 8.6 * PX))), np.array(H.to_3x3() @ Vector((0, 0, 1))), 7, .045, k, y + 20) for y in (-4, 0, 4)]
            (frostburst(fx, (-.05, .30, 1.25), t - HIT3, 34 if not reduced else 14, 2, (0, .5, .2), 1.1) if view != 'fp' else frostburst(fx, (-.10, .95, 1.22), t - HIT3, 16 if not reduced else 7, 2, (0, .5, .2), .55, .95)) if opt != 'light' else None
        elif te == 4: shove_fx(fx, t, view, E, thrust, fine, reduced)
        fx.build(s.fx); s.faces = len(fx.F); render(path, w, h, spp, den); return s
def blade_of(q):
    """Where the blade is for a pose, without moving any object."""
    base = Matrix.Translation((*q.get('at', (0, 0)), q.get('z', 0))) @ Matrix.Rotation(q.get('yaw', 0), 4, 'Z'); hip = base @ Matrix.Translation((0, 0, 12 * PX)); tor = hip @ euler(-q.get('lean', 0), q.get('twist', 0), q.get('side', 0)); A = tor @ Matrix.Translation((6 * PX, 0, 10 * PX)) @ armframe(Vector(q['armR']), (1, 0, 0)); m3 = hip.to_3x3(); return Matrix.Translation(A @ Vector((0, 0, -9 * PX))) @ frame(m3 @ Vector(q['blade']), m3 @ -Vector(q['edge']))
