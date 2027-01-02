"""The four sealed arts of Ryujin Jakka: an old master who does not hurry. Poses, first person and effects, by tick. +x right, +y ahead, +z up.
Dry brush and stone, on purpose unlike the clean thread of Senbonzakura. No fire and no heat anywhere."""
from util import *
CAL, PAR, OCR, GRA, INK = hx('F6F2EA'), hx('D9CDB6'), hx('A8957A'), hx('4A4238'), hx('171310'); DUS, DUD, DUL = hx('BDB4A6'), hx('7E766C'), hx('E4DDD0')
def dry(fx, P, w, side, k=6, seed=0, A=1., torn=.12, span=.35, inkp=.35, fine=1, tail=None):
    """One stroke of a dry brush: many hairs side by side that start and end each at its own place."""
    P = np.asarray(P, float); n = len(P); T = np.gradient(P, axis=0)
    if side is None: S = np.cross(T, P - fx.cam)
    else: S = np.tile(np.asarray(side, float), (n, 1)) if np.ndim(side) == 1 else np.asarray(side, float)
    S = S / np.maximum(np.linalg.norm(S, axis=1, keepdims=True), 1e-9); w = np.full(n, w) if np.ndim(w) == 0 else np.asarray(w, float); u = np.linspace(0, 1, n)
    for i in some(k, fine):
        o = -1 + 2 * (i + .5) / k + .5 * (rnd(i * 3 + seed) - .5) / k; a = int(n * span * rnd(i * 5 + seed)); b = n - int(n * (span * .45) * rnd(i * 7 + seed))
        if b - a < 4: continue
        c = INK if rnd(i * 11 + seed) < inkp else CAL if rnd(i * 13 + seed) < .7 else PAR; m = b - a; W = (w[a:b] / k * (.55 + .9 * rnd(i * 17 + seed))) * np.sin(np.linspace(.12, math.pi - .08, m)) ** .55 + .0008; t_ = np.full(m, torn) if tail is None else torn + tail * (1 - u[a:b])
        fx.strip(P[a:b] + S[a:b] * (w[a:b] * o)[:, None], W, side if side is None or np.ndim(side) == 1 else S[a:b], c, A, t_, uvs=(1.1, 9), seed=i + seed)
def shard(fx, base, d, L, w, age, life, seed, C=DUL, C2=DUD, bend=.10, A=1.):
    """Earth thrown up by the blow: a big torn blade of dust, white tip, dark foot, ink border. As at his feet in 155."""
    if not 0 <= age <= life: return
    g = 1 - (1 - cl(age / 2.4)) ** 3; f = cl((age - 2.5) / (life - 2.5)); n = 9; s = np.linspace(0, 1, n); d = v3(*d); d /= np.linalg.norm(d); P = v3(*base) + d * (s * L * g)[:, None] - v3(0, 0, 1) * (bend * L * s ** 2 * (g + f * .8))[:, None]; P[:, 2] = np.maximum(P[:, 2], .01)
    W = w * 1.5 * (1 - s) ** 1.15 * (1 + .28 * np.sin(s * 13 + seed) * (1 - s)) + .002; tr = .02 + .85 * f + .10 * (1 - s); far = P + (P - fx.cam) / np.maximum(np.linalg.norm(P - fx.cam, axis=1, keepdims=True), 1e-6) * .03
    fx.strip(far, W + .014 * (1 - f), None, INK, A, tr, uvs=(2, 1.4), seed=seed); cc = np.array([C2 * (1 - q) + C * q for q in np.minimum(1, s * 1.5)]); fx.strip(P, W, None, cc, A, tr, prof=(-1, 0, 1), uvs=(2, 1.4), seed=seed)
def smoke(fx, x, y, z, r, age, life, seed, A=.92):
    """A lump of dust with its ink side."""
    if not 0 <= age <= life: return
    f = age / life; g = 1 - (1 - cl(age / 4)) ** 2; q = r * (.45 + .95 * g); p = (x, y, z + g * r * .7 + f * .25); fx.puff((p[0], p[1] + .02, p[2] - .02), q * 1.05, GRA, A * (1 - f ** 1.5), .02 + .62 * f, seed); fx.puff(p, q, DUS, A * (1 - f ** 2), .0 + .66 * f, seed); fx.puff((p[0], p[1] - .02, p[2] + q * .22), q * .62, DUL, A * (1 - f ** 2), .06 + .72 * f, seed + 5)
def bristle(fx, c, ax, r, age, life, n=26, seed=0, back=.35, A=1.):
    """Burst of a fist: a brush crushed against the paper. Spikes around the axis of the blow, bent back to who strikes."""
    if not 0 <= age <= life: return
    c, ax = v3(*c), v3(*ax); ax /= np.linalg.norm(ax); x = np.cross(ax, (0, 0, 1)); x /= np.linalg.norm(x); y = np.cross(x, ax); g = 1 - (1 - cl(age / 1.4)) ** 3; f = cl((age - 1.) / (life - 1.))
    for i in range(n):
        a = 6.283 * (i + .7 * rnd(i + seed)) / n; L = r * (.45 + .75 * rnd(i * 3 + seed) ** 1.5); d = x * math.cos(a) + y * math.sin(a) - ax * back * (.5 + rnd(i * 7 + seed)); s = np.linspace(.12 + .75 * f ** 1.2, 1, 9); P = c + d * (s * L * g)[:, None]; W = r * .085 * (.5 + rnd(i * 5 + seed)) * np.linspace(1, .02, 9) ** .8 * (1 - .4 * f) + .001
        inked(fx, P, W, None, A, .06 + .7 * f, .013, CAL, PAR, 0, i + seed, (3, 2))
def split(fx, at, age, h=1.86, face=None, seed=0, big=1.):
    """The body opens from head to foot: a black slit with white lips and a few threads across, then it closes. Ep. 226."""
    if not 0 <= age <= 13: return
    x, y = at; d = v3(x, y, 1.) - fx.cam; d[2] = 0; d /= np.linalg.norm(d); c = v3(x, y, 0) - d * .40; sd = np.cross(d, (0, 0, 1)); g = EASE['o'](cl(age / .8)); o = EASE['o'](cl((age - .6) / 1.8)) * (1 - sm(cl((age - 6) / 6))); n = 20; s = np.linspace(0, 1, n); z = h - (h - .04) * s * g; W = (.005 + .040 * big * o * np.sin(np.linspace(.05, math.pi * .80, n)) ** .8)
    P = np.column_stack([np.full(n, c[0]), np.full(n, c[1]), z]); fd = 1 - cl((age - 11) / 2); lip = .022 * fd + .006
    fx.strip(P - d * .0, W + lip + .020, sd, INK, fd, .04); fx.strip(P - d * .012, W + lip, sd, CAL, fd, .02); fx.strip(P - d * .024, np.maximum(W - .006, .001), sd, INK, fd, 0)
    for i in range(3):
        q = .22 + .62 * (i + .9 * rnd(i + seed)) / 3; k = int(q * (n - 1)); w = W[k]
        if w < .015 or age > 5 + 4 * rnd(i + seed): continue
        e = np.linspace(-1, 1, 6); p = P[k] - d * .036 + sd * (e * w)[:, None]; p[:, 2] += e * w * (.9 if i % 2 else -.7) - .05 * (1 - e ** 2) * age * .4; fx.strip(p, .006 * (1.2 - .8 * np.cos(e * 1.4)), None, CAL if i % 3 else PAR)
def streaks(fx, x, y, n, r0, r1, a0, a1, k, f, seed=0, w=.018):
    """Pencil lines of the ground that point to the blow."""
    for i in range(n):
        a = r_(a0 + (a1 - a0) * (i + rnd(i + seed)) / n); p = r0 + (r1 - r0) * .55 * rnd(i * 3 + seed); q = p + (r1 - p) * (.3 + .7 * rnd(i * 5 + seed)) * k; s = np.linspace(p, q, 5); P = np.column_stack([x - np.sin(a) * s, y + np.cos(a) * s, np.full(5, .012 + .0004 * i)]); fx.strip(P, w * (.4 + rnd(i * 7 + seed)) * np.array([.3, 1, .9, .5, .05]), (math.cos(a), math.sin(a), 0), INK if i % 4 else CAL, .9 * (1 - f), .05 + .6 * f, uvs=(2, 5), seed=i)
REST = dict(armR=(.26, .20, -.94), armL=(-.12, .02, -1), blade=(.10, .72, -.68), edge=(0, -.68, -.72), legR=(-.08, .03), legL=(.08, .03), lean=.03, twist=0., side=0., head=(0., 0.), z=0., foot=.12, at=(0., 0.), sheathed=False)
R0 = dict(h=(.60, .80, -.50), b=(-.26, .52, .81), e=(-.1, .85, -.55), l=(-.75, .45, -1.1), sh=0.)
def sb(q): q = dict(q); q['sheathed'] = q.get('sheathed') is True or (not isinstance(q.get('sheathed'), bool) and q.get('sheathed', 0) > .5); return q
# ------------------------------------------------------------------ 1 Nadegiri
def nadpose(t): return keys([(0, REST), (3.4, dict(armR=(.30, .34, .92), armL=(-.16, -.10, -.98), blade=(.06, -.52, .86), edge=(0, .86, .5), lean=-.03, twist=-.10, legR=(.20, .04), legL=(-.22, .04), z=-.02, head=(.02, -.04))), (4.7, dict(blade=(.05, -.60, .80))), (6.3, dict(armR=(-.10, .93, -.36), blade=(-.04, .90, -.42), edge=(0, -.42, -.9), lean=.10, twist=.10, legR=(.20, .04), legL=(-.30, .05), z=-.05, head=(-.04, -.10)), 'i'), (7.2, dict(armR=(-.12, .86, -.50), blade=(-.05, .80, -.60))), (15, dict()), (23, REST)], t)
def nadfp(t): return keys([(0, R0), (3.4, dict(h=(.50, .80, -.16), b=(-.10, -.06, .99), e=(0, .99, .1))), (4.7, dict(h=(.50, .78, -.13), b=(-.10, -.18, .97))), (6.3, dict(h=(.24, .92, -.46), b=(-.10, .92, -.05), e=(0, -.05, -1)), 'i'), (7.2, dict(h=(.22, .90, -.52), b=(-.11, .93, -.16))), (15, dict()), (22, R0)], t)
FOE1 = [(.05, 3.9), (-1.35, 5.4), (4.2, 4.6)]
def nad_fx(fx, t, fine=1, fp=False):
    # the stroke of the blade itself, upright
    if 4.8 < t < 10.5:
        k = ph(t, 4.7, 6.3) ** 2.6; f = ph(t, 7, 10.5); a = r_(np.linspace(118 - 26 * f, 118 - 150 * k, 34)); O = v3(.24, .12, 1.32)
        if abs(a[0] - a[-1]) > .30:
            arc = lambda r: np.column_stack([np.full(34, O[0]), O[1] + np.cos(a) * r, np.maximum(.02, O[2] + np.sin(a) * r)]); rad = np.column_stack([np.zeros(34), np.cos(a), np.sin(a)]); taper = np.linspace(.05, 1, 34)
            dry(fx, arc(1.62), .40 * taper ** .6, rad, 11, 3, 1 - f, .10 + .6 * f, .45, .40, tail=.35); inked(fx, arc(2.05), .055 * taper ** .8 * (1 - f) + .002, rad, 1 - f * .5, .5 * f, .022); inked(fx, arc(2.05), .030 * taper * (1 - f) + .002, (1, 0, 0), 1 - f, .5 * f, .016)
    # the cut goes on in the ground, straight to the end of the reach; the air parts to both sides of it
    k = ph(t, 5.8, 6.8); f = ph(t, 10, 20); Y1 = 1.5 + 4.5 * k
    if k > 0 and f < 1:
        n = 40; y = np.linspace(1.5, Y1, n); x = .05 + .045 * np.sin(y * 5.1) * np.sin(y * 2.3); w = (.050 * np.sin(np.linspace(.25, math.pi - .06, n)) ** .7 + .004) * (1 - f); P = np.column_stack([x, y, np.full(n, .014)]); fx.strip(P, w + .040 * (1 - f), (1, 0, 0), CAL, 1, .20 + .6 * f, uvs=(2, 3), seed=2); fx.strip(P + (0, 0, .006), w, (1, 0, 0), INK, 1, .02 + .7 * f, uvs=(2, 3), seed=3)
        for i in range(14):
            q = 1.7 + 4.0 * rnd(i * 5); s = 1 if i % 2 else -1; L = (.2 + .5 * rnd(i * 3)) * cl((Y1 - q) * 2)
            if L > .05: e = np.linspace(0, 1, 5); P = np.column_stack([.05 + s * L * e, q + L * .5 * e + .05 * np.sin(e * 9 + i), np.full(5, .018)]); fx.strip(P, .016 * (1 - e) * (1 - f) + .001, (.4, -s, 0), INK, 1, .5 * f)
    kk = ph(t, 5.8, 6.9); ff = ph(t, 7.6, 11.5)
    if kk > 0 and ff < 1: # upright sheet of air: thin lines one above the other, seen edge on by who strikes
        for i in some(15, fine):
            z = .12 + 1.9 * (i + .5 * rnd(i)) / 15; a = 1.5 + 1.6 * rnd(i * 3) + 3.2 * ff * rnd(i * 7); b = 1.6 + 4.4 * kk * (.75 + .25 * rnd(i * 5)); 
            if fx.cam[1] > 1: b = min(b, fx.cam[1] - 1.) # nothing right at the eye of who is struck
            if b - a > .3: s = np.linspace(a, b, 14); P = np.column_stack([np.full(14, .05 + .02 * (rnd(i) - .5)), s, z - .10 * (s - 1.5) * (z - .6) * .25]); fx.strip(P, (.016 if i % 3 else .034) * np.sin(np.linspace(.1, 3.0, 14)) + .001, (0, 0, 1), INK if i % 3 == 1 else CAL, 1 - ff, .06 + .6 * ff, uvs=(.8, 6), seed=i)
    for i in some(30, fine):
        s = 1 if i % 2 else -1; y = 1.7 + 4.2 * (i + rnd(i)) / 30; o = .12 + .20 * rnd(i * 3); far = .7 + .35 * y; shard(fx, (.05 + s * o, y, .0), (s * (.55 + .7 * rnd(i)), .25, .8 + .5 * rnd(i * 7)), far * (.22 + .26 * rnd(i * 5)), .07 + .07 * rnd(i * 9), t - 5.9 - (y - 1.5) * .2, 8 + 3 * rnd(i), i)
        if i % 3 == 0: smoke(fx, .05 + s * (.3 + far * .55 * cl((t - 6) / 5)), y, .02, .16 + .05 * far, t - 6.2 - (y - 1.5) * .2, 11, i)
    for i in some(10, fine): s = 1 if i % 2 else -1; stone(fx, .05 + s * .1, 2 + .4 * i, s * .05, .02, .24 + .1 * rnd(i), .05 + .03 * rnd(i * 2), t - 6 - .08 * i, 13, i)
# ------------------------------------------------------------------ 2 Rechaco
def rec_a(t): return 58 - 136 * ph(t, 4.4, 7.2)
def recpose(t):
    if 4.4 < t < 7.2:
        k = ph(t, 4.4, 7.2); A, B = recpose(4.4), recpose(7.2); q = {n: mix(A[n], B[n], sm(k)) for n in A}; a = r_(rec_a(t)); w = a - q['twist']; el = -.35 + .62 * k; q['armR'] = (-math.sin(w), math.cos(w), el); q['blade'] = (-math.sin(a - .12), math.cos(a - .12), -.2 + .75 * k); return q
    q = keys([(0, REST), (3.4, dict(armR=(-.66, .62, -.42), armL=(-.38, .30, -.88), blade=(-.86, -.30, -.42), edge=(-.3, .8, -.3), twist=.62, lean=.20, legR=(-.34, .10), legL=(.40, .12), z=-.10, head=(-.35, .0))), (4.4, dict(twist=.70)), (7.2, dict(armR=(1., .12, .30), armL=(-.80, .16, -.58), blade=(.80, -.16, .58), edge=(.3, -.8, .3), twist=-.34, lean=.10, side=.10, legR=(.12, .62), legL=(-.16, .58), z=-.22, head=(.26, 0)), 'i'), (8.4, dict(armR=(.99, -.02, .34), blade=(.76, -.30, .58), twist=-.40)), (16, dict()), (24, REST)], t); return q
def recfp(t):
    a = rec_a(t)
    if t < 4.4: return keys([(0, R0), (3.4, dict(h=(-.12, .62, -.50), b=(-.93, .30, .05), e=(-.2, .9, 0))), (4.4, dict(h=(-.20, .58, -.50)))], t)
    if t < 7.2: k = ph(t, 4.4, 7.2); return dict(R0, h=(-.20 + .98 * k, .58 + .34 * math.sin(math.pi * k), -.50 + .24 * k), b=ang(a - 6, .10 + .30 * k), e=(.6, .6, 0))
    return keys([(7.2, dict(R0, h=(.78, .58, -.26), b=ang(-84, .40), e=(.6, .6, 0))), (8.4, dict(h=(.80, .54, -.24), b=ang(-96, .42))), (15, dict()), (23, R0)], t)
FOE2 = [(-.5, 4.0), (-2.6, 4.9), (2.3, 4.5)]
def rec_fx(fx, t, fine=1, fp=False):
    a1 = rec_a(t); f = ph(t, 7.6, 13.5); k = ph(t, 4.4, 7.2)
    if k > .02 and f < 1:
        Z = lambda th, r: .72 + (.30 + .20 * r) * np.clip((58 - np.degrees(th)) / 136, 0, 1) ** 1.2 * 1.05
        def arc(r, b0, b1, n=30): th = np.radians(np.linspace(b0, b1, n)); return np.column_stack([-np.sin(th) * r, np.cos(th) * r, Z(th, r)]), np.column_stack([-np.sin(th), np.cos(th), np.full(n, .2)])
        few, thin = (0.746, .6) if fp else (1, 1) # from the eye: a third fewer (31 of 46) and thinner, so the foes stay in sight
        for i in some(46, fine * few): # the page of the manga: bare pencil lines that follow the blade, none of them whole
            r = 1.5 + 4.5 * ((i * .618) % 1) ** .85; b1 = a1 + 3 * rnd(i); L = (34 + 66 * rnd(i * 3)) * (1 - .3 * f); b0 = min(58 - 8 * rnd(i), b1 + L + 30 * f); b1 += 46 * f * rnd(i * 5)
            if b0 - b1 < 5: continue
            P, S = arc(r, b0, b1); thick = i % 7 == 0; fx.strip(P, thin * ((.045 if thick else .012) + .010 * rnd(i * 7)) * np.sin(np.linspace(.08, math.pi - .25, 30)) ** .7 * (1 - .5 * f) + .001, (0, 0, 1), CAL if thick or i % 3 == 0 else INK if i % 3 == 1 else GRA, 1 - f ** 2, (.30 if thick else .05) + .6 * f, uvs=(.8, 8), seed=i)
            if not thick and i % 3 == 1: fx.strip(P + (0, 0, .03), thin * .008 * np.sin(np.linspace(.08, math.pi - .25, 30)) + .001, (0, 0, 1), CAL, .9 * (1 - f), .1 + .6 * f, uvs=(.8, 8), seed=i + 90)
        b0 = min(58, a1 + 74); P, S = arc(1.62, b0, a1); u = np.linspace(.02, 1, 30); dry(fx, P, .42 * u ** .6, S, 12, 8, 1 - f, .12 + .6 * f, .5, .42, tail=.4)
        P, S = arc(2.04, b0, a1); inked(fx, P, .055 * u ** .8 * (1 - f) + .002, S, 1 - .4 * f, .5 * f, .022)
    q = ph(t, 5.4, 7.2)
    if q > 0 and not fp: # from the eye they would stand up like bars
        for sg in (1, -1): streaks(fx, 0, 0, int(15 * (fine if fine == 1 else .5)), 1.3, 7.5, sg * (34 if fp else 8), sg * 76, q, ph(t, 9, 17), 5 + sg, .012)
    for i in some(22, fine): # earth opens at both sides of his feet
        s = 1 if i % 2 else -1; b = r_(62 + 40 * rnd(i * 3)) * s; r = .85 + .8 * rnd(i * 5); shard(fx, (-math.sin(b) * r, math.cos(b) * r - .1, .01), (-math.sin(b) * 1., math.cos(b) * .4 + .15, 1.15 + .7 * rnd(i)), .55 + 1.0 * rnd(i * 7) ** 1.3, .085 + .075 * rnd(i * 9), t - 5.3 - .5 * rnd(i) - (.9 if s < 0 else 0), 11 + 3 * rnd(i), i + 30)
    for i in some(30, fine): # and where the air stops
        a = 46 - 92 * (i + rnd(i)) / 30; r = 4.6 + 1.3 * rnd(i * 3); shard(fx, (-math.sin(r_(a)) * r, math.cos(r_(a)) * r, .01), (-math.sin(r_(a)) - .35, math.cos(r_(a)), .5 + .4 * rnd(i)), .35 + .55 * rnd(i * 7), .08 + .08 * rnd(i * 9), t - 5.6 - 1.4 * (46 - a) / 92, 9 + 3 * rnd(i), i + 60)
    for i in some(14, fine): a = r_(50 - 100 * rnd(i * 3)); r = 1.6 + 3 * rnd(i * 7); stone(fx, -math.sin(a) * r, math.cos(a) * r, -math.sin(a) * .09 + .03, math.cos(a) * .10, .26 + .14 * rnd(i), .05 + .05 * rnd(i * 2), t - 5.8 - rnd(i), 15, i + 9)
# ------------------------------------------------------------------ 3 Ikkotsu
FY, ST = 3.1, 1.80 # foe, and where the step ends
def step3(t): return ST * EASE['o'](ph(t, 5.6, 8)) if t < 8 else ST
def ikpose(t):
    q = keys([(0, dict(REST, sheathed=0.)), (2.2, dict(armR=(-.55, .42, -.72), blade=(-.7, .5, -.5), twist=.34, lean=.06, sheathed=0.)), (2.4, dict(sheathed=1.)), (5.4, dict(armR=(.50, -.74, -.44), armL=(-.20, .88, -.30), twist=-.72, lean=.10, legR=(-.44, .10), legL=(.50, .08), z=-.09, head=(.52, 0))), (6, dict(twist=-.76)), (8, dict(armR=(-.50, .86, .04), armL=(-.42, -.62, -.66), twist=.62, lean=.14, legR=(-.62, .08), legL=(.58, .08), z=-.12, head=(-.52, -.04)), 'i'), (18, dict()), (22, dict(armR=(-.5, .4, -.75), twist=.3, sheathed=1.)), (22.2, dict(sheathed=0., blade=(-.6, .75, -.2))), (30, dict(REST, sheathed=0.))], t); q['at'] = (0, step3(t)); return sb(q)
def ikfp(t): return keys([(0, R0), (2.2, dict(h=(-.10, .50, -.66), b=(-.8, .5, -.3), sh=0.)), (2.4, dict(sh=1.)), (5.4, dict(h=(.52, .42, -.46), l=(-.26, .74, -.46))), (6, dict(h=(.53, .39, -.46))), (8, dict(h=(.145, 1.06, -.235), l=(-.75, .45, -1.1)), 'i'), (18, dict()), (22, dict(h=(-.05, .5, -.75), sh=1.)), (22.2, dict(sh=0.)), (29, dict(R0))], t)
def fist3(): return v3(.02, ST + .86, 1.24)
def flight(t):
    """The one who is struck: y, z and tilt."""
    if t < 8: return FY, 0., 0.
    if t < 8.7: return FY + .10 * (t - 8), 0., -.10 * (t - 8) / .7
    k = cl((t - 8.7) / 7.3); y = FY + .07 + 6.0 * (1 - (1 - k) ** 1.7); z = 1.15 * math.sin(math.pi * min(1, k * 1.12)) if k * 1.12 < 1 else 0; e = sm(ph(t, 26, 34)); return y, max(0, z) + .14 * k * (1 - e), -(.10 + 1.42 * sm(cl(k * 1.15))) * (1 - e)
def ik_fx(fx, t, fine=1, fp=False):
    F = fist3(); a = t - 8
    for i in some(7, fine): smoke(fx, .3 * (rnd(i) - .5), -.2 + .35 * rnd(i * 3) + step3(t) * 0, .04, .16 + .10 * rnd(i), t - 5.8 - .2 * i, 9, i + 2)
    if 6.4 < t < 11 and not fp: f = ph(t, 8.2, 11); s = np.linspace(0, 1, 18); y0 = .55 + ph(t, 7.4, 9.5) * 1.1; P = np.column_stack([.16 - .12 * s, y0 + (F[1] - y0) * s * ph(t, 6.2, 8), 1.20 + .05 * s]); dry(fx, P, .15 * np.linspace(.4, 1, 18), None, 9, 4, 1 - f, .12 + .6 * f, .5, .4)
    bristle(fx, F + v3(0, .06, 0), (0, 1, 0), .60 if not fp else .30, a, 3.6 if not fp else 2.4, 22, 3, .30)
    # the blow goes through and carries him: straight lines along the way, and the ground answers behind him, as the city did
    k = ph(t, 8, 13.5); f = ph(t, 10.5, 17)
    if t > 8.6 and f < 1:
        y1 = max(flight(t)[0] + .3, FY + 5.4 * k ** .7)
        for i in some(34, fine):
            an = 6.283 * ((i * .618) % 1); r = .26 + .62 * rnd(i * 3) ** .7; g = rnd(i * 5); s = np.linspace(0, 1, 14); ya = FY + .15 + (y1 - FY) * (.45 * g + .5 * f * rnd(i * 7)); yb = ya + (y1 - ya) * (.35 + .65 * rnd(i * 11))
            if yb - ya < .6: continue
            P = np.column_stack([math.cos(an) * r * (1 + .5 * s), ya + (yb - ya) * s, np.maximum(.05, 1.18 + math.sin(an) * r * (1 + .4 * s))]); W = (.012 if i % 4 or fp else .040) * np.sin(np.linspace(.1, math.pi - .1, 14)) ** .7 + .001; fx.strip(P, W, None, INK if i % 4 in (1, 2) else CAL, 1 - f ** 2, (.06 if i % 4 else .28) + .6 * f, uvs=(.7, 8), seed=i)
    for i in some(26, fine):
        y = FY + .5 + 5.6 * (i // 2 + rnd(i)) / 13; s = 1 if i % 2 else -1; b = 8.7 + 7.3 * (1 - (1 - cl((y - FY) / 6.1)) ** (1 / 1.7)); smoke(fx, s * (.42 + .35 * rnd(i * 3)), y, .05, (.24 + .26 * (y - FY) / 6) * (.8 + .5 * rnd(i * 5)), t - b, 15 + 5 * rnd(i), i + 20)
        if i % 2 == 0: shard(fx, (s * .3, y, .01), (s * .8, .5, .8), .35 + .4 * rnd(i), .06, t - b, 8, i + 3)
    if t > 14.5: # where he lands
        for i in some(12, fine): an = 6.283 * i / 12; shard(fx, (.35 * math.cos(an), 9.0 + .5 * math.sin(an), .01), (math.cos(an), .4 + math.sin(an) * .7, .9), .5 + .4 * rnd(i), .09, t - 15.2, 9, i + 80); stone(fx, .2 * math.cos(an), 9.1, .05 * math.cos(an), .05, .22 + .1 * rnd(i), .06, t - 15.2, 14, i + 4)
# ------------------------------------------------------------------ 4 Sokotsu
GY, SU = 2.9, 1.78
def step4(t): return SU * EASE['o'](ph(t, 7.6, 10))
def sopose(t):
    q = keys([(0, dict(REST, sheathed=0.)), (2.2, dict(armR=(-.55, .42, -.72), blade=(-.7, .5, -.5), twist=.30, lean=.06, sheathed=0.)), (2.4, dict(sheathed=1.)), (6, dict(armR=(.72, -.68, .12), armL=(-.45, -.20, -.87), twist=-.46, lean=-.04, legR=(-.38, .10), legL=(.42, .10), z=-.09, head=(.38, 0))), (7.8, dict(twist=-.52, armR=(.72, -.70, .20))), (10, dict(armR=(-.10, .97, .17), armL=(.12, .95, -.30), twist=.0, lean=.26, legR=(-.50, .10), legL=(.46, .10), z=-.09, head=(0, .06)), 'i'), (13.9, dict(lean=.28)), (14.6, dict(lean=.32, z=-.12), 'o'), (24, dict()), (28, dict(armR=(-.5, .4, -.75), armL=(-.12, .02, -1), twist=.3, lean=.08, sheathed=1.)), (28.2, dict(sheathed=0., blade=(-.6, .75, -.2))), (36, dict(REST, sheathed=0.))], t); q['at'] = (0, step4(t)); return sb(q)
def sofp(t): return keys([(0, R0), (2.2, dict(h=(-.10, .50, -.66), b=(-.8, .5, -.3), sh=0.)), (2.4, dict(sh=1.)), (6, dict(h=(.52, .56, -.26), l=(-.40, .60, -.46))), (7.8, dict(h=(.54, .50, -.24), l=(-.43, .55, -.49))), (10, dict(h=(.215, .93, -.20), l=(-.175, .93, -.40)), 'i'), (13.9, dict()), (14.5, dict(h=(.21, .99, -.19), l=(-.17, .99, -.39)), 'o'), (24, dict()), (28, dict(h=(-.05, .5, -.75), l=(-.75, .45, -1.1), sh=1.)), (28.2, dict(sh=0.)), (35, dict(R0))], t)
FR, FL = v3(.10, GY - .27, 1.36), v3(-.10, GY - .27, 1.02)
def wrapcrack(seed):
    """One crack over the box of the body: from a fist over the chest, round the corner, along the side."""
    F = FR if seed % 2 else FL; a = 6.283 * ((seed * .618 + .1 * rnd(seed)) % 1); n = 12; L = .55 + .65 * rnd(seed * 3); out = []; hw, dp = .27, .14
    for i in range(n):
        s = i / (n - 1) * L; j = .055 * (rnd(seed * 31 + i // 2) - .5) * 2 * (i > 0); u = F[0] + math.cos(a) * s + j; z = F[2] + math.sin(a) * s * .95 + .05 * (rnd(seed * 17 + i) - .5) * (i > 0); y = GY - dp - .012
        if abs(u) > hw: y = GY - dp + (abs(u) - hw); u = math.copysign(hw + .012, u)
        if y > GY + dp or not .12 < z < 1.95: break
        out.append((u, y, z))
    return np.array(out)
CR = [c for c in (wrapcrack(i) for i in range(34)) if len(c) > 3]
def body4(t):
    """Still while the cracks run; then it gives way."""
    if t < 10: return 0., 0., 0.
    j = .014 * math.sin(t * 9) * (1 - ph(t, 13.6, 14)) * ph(t, 10, 11); b = EASE['o'](ph(t, 14, 15.6)); e = sm(ph(t, 24, 34)); return j + .28 * b, -.05 * b * (1 - e), -.40 * b * (1 - e)
def so_fx(fx, t, fine=1, fp=False):
    k = ph(t, 10, 13.7); f = ph(t, 13.95, 14.7)
    for i in some(6, fine): smoke(fx, .3 * (rnd(i) - .5), -.1 + .4 * rnd(i * 3), .04, .16 + .08 * rnd(i), t - 7.8 - .2 * i, 9, i + 2)
    if 8.2 < t < 12:
        for o in (0, 1):
            P1 = (FR, FL)[o]; q = ph(t, 10, 12); s = np.linspace(0, 1, 14); y0 = P1[1] - 1.5 + q; P = np.column_stack([np.full(14, P1[0]), y0 + (P1[1] - y0) * s * ph(t, 8, 10), np.full(14, P1[2])]); dry(fx, P, .10 * np.linspace(.3, 1, 14), None, 6, 4 + o, (1 - q) * (.0 if fp else 1), .15 + .5 * q, .5, .4)
    if 10 <= t < 11.6:
        for P1 in (FR, FL): bristle(fx, P1, (0, 1, 0), .20, t - 10, 2.2, 14, 5, .2)
    if k > 0 and f < 1 and fx.cam[1] < GY - .2: # nothing moves but the cracks; who is struck does not see his own
        for i, c in enumerate(CR):
            n = max(2, int(math.ceil(len(c) * cl(k * 1.25 - .25 * rnd(i))))); P = c[:n]; w = (.022 if i % 3 == 0 else .012) * np.linspace(1, .25, n) * (1 + .5 * ph(t, 13, 14)); off = (P - fx.cam) / np.linalg.norm(P - fx.cam, axis=1, keepdims=True); fx.strip(P + off * .010, w + .013, None, INK, 1 - f, .7 * f); fx.strip(P - off * .010, w, None, CAL, 1 - f, .7 * f, lit=1.0)
    a = t - 14
    if a >= 0:
        for j, P1 in enumerate((FR, FL)): bristle(fx, P1 + v3(0, .02, 0), (0, 1, 0), .30 if fp else .62, a, 5, 22, 11 + j * 40, .45)
        B = v3(0, GY + .16, 1.2) # what was inside goes out behind, in slabs and long dry strokes
        for i in some(60, fine):
            an = 6.283 * ((i * .618) % 1); r = .75 * rnd(i * 3) ** .5; d = v3(math.cos(an) * r, 1, math.sin(an) * r + .12); d /= np.linalg.norm(d); v = .75 + .95 * rnd(i * 5); L = 7 + 6 * rnd(i * 7); age = a - .25 * rnd(i)
            if not 0 < age < L: continue
            p = B + d * v * 3.0 * (1 - math.exp(-age * .42)) - v3(0, 0, .010 * age * age); p[2] = max(p[2], .05); s = (.07 + .15 * rnd(i * 11) ** 2) * (1 - (age / L) ** 3); q = Quaternion((rnd(i) - .5, rnd(i * 3) - .5, rnd(i * 5) - .5), age * .55 + i).to_matrix(); o = [(-1.5, -.25 - .3 * rnd(i * 23)), (.1, -.75), (1.3 + .5 * rnd(i * 29), .05), (-.3, .35 + .4 * rnd(i * 31)), (-1.0, .3)]; V = [p + np.array(q @ Vector((x * s * 1.15, y * s * 1.15, 0))) + (p - fx.cam) / np.linalg.norm(p - fx.cam) * .02 for x, y in o]; fx.add(np.array(V) + (np.array(V) - p) * (.011 / s), [(0, 1, 2, 3, 4)], INK if i % 3 else CAL); V = [p + np.array(q @ Vector((x * s, y * s, 0))) for x, y in o]; fx.add(V, [(0, 1, 2, 3, 4)], CAL if i % 3 else INK)
        g, ff = EASE['o'](cl(a / 2.2)), ph(a, 2, 7)
        for i in some(30, fine):
            an = 6.283 * ((i * .618 + .2) % 1); r = .7 * rnd(i * 3 + 7) ** .6; L = (1.4 + 2.0 * rnd(i * 5)) * g; s = np.linspace(.05 + .6 * ff * rnd(i), 1, 12); P = B + np.column_stack([math.cos(an) * r * s * 1.2, s * L, math.sin(an) * r * s * 1.1 + .1 * s]); P[:, 2] = np.maximum(P[:, 2], .04); inkd = i % 3 == 1; fx.strip(P, (.05 if i % 5 == 0 else .018) * np.sin(np.linspace(.15, math.pi - .05, 12)) ** .7 + .001, None, INK if inkd else CAL, 1 - ff ** 2, (.3 if i % 5 == 0 else .06) + .65 * ff, uvs=(.9, 7), seed=i)
        for i in some(18, fine): s = 1 if i % 2 else -1; shard(fx, (s * (.3 + .25 * rnd(i)), GY + .2 + 1.6 * rnd(i * 3), .01), (s * .8, .9, .7 + .5 * rnd(i)), .5 + .6 * rnd(i * 7), .08 + .08 * rnd(i * 9), a - .8 * rnd(i * 3), 10 + 3 * rnd(i), i + 30)
        for i in some(8, fine): s = 1 if i % 2 else -1; smoke(fx, s * (.4 + .5 * rnd(i)), GY + .4 + 1.6 * rnd(i * 3), .05, .24 + .14 * rnd(i), a - .5 - rnd(i), 13, i + 50)
    if t > 10: streaks(fx, 0, SU - .1, 22, .5, 1.5, 110, 250, ph(t, 10, 11.5), ph(t, 17, 23), 9)
# ------------------------------------------------------------------ 3 B, the weight of the commander; 4 B, the iron hand
def pesopose(t): return keys([(0, REST), (4, dict(armR=(-.36, .78, -.50), armL=(.36, .78, -.50), blade=(0, .06, -1), edge=(0, 1, .06), lean=.03, legR=(.0, .14), legL=(.0, .14), head=(0, .03))), (6, dict(armR=(-.36, .74, -.56), armL=(.36, .74, -.56))), (40, dict()), (48, REST)], t)
def pesofp(t): return keys([(0, R0), (4, dict(h=(.02, .72, -.50), b=(0, .10, -1), e=(0, 1, 0), l=(-.03, .70, -.46))), (6, dict(h=(.02, .72, -.55), l=(-.03, .70, -.51))), (40, dict()), (48, R0)], t)
FOE3B = [(.2, 4.4), (-2.3, 5.0), (2.5, 5.4)]
def peso_fx(fx, t, fine=1):
    k = EASE['o'](ph(t, 7, 10)); e = ph(t, 32, 40)
    if k <= 0 or e >= 1: return
    for i in range(210): # dark hatching that falls from above on those ahead: the page darkens around them
        a = r_(-56 + 112 * rnd(i * 7 + 2)); r = 1.8 + 5.2 * rnd(i * 3 + 1) ** .7; per = 8 + 6 * rnd(i); u = ((t + per * rnd(i * 5)) % per) / per; top = 4.6 * (1 - u) + .9; L = 1.0 + 2.2 * rnd(i * 11); z0 = max(.02, top - L); P = np.column_stack([np.full(8, -math.sin(a) * r), np.full(8, math.cos(a) * r), np.linspace(top, z0, 8)]); fx.strip(P, (.010 + .030 * rnd(i * 13) ** 2) * np.sin(np.linspace(.12, 2.9, 8)), None, INK if i % 5 else CAL, (.85 if i % 5 else .7) * k * (1 - e), .10, uvs=(.5, 9), seed=i)
    streaks(fx, 0, .5, 40, 1.0, 7.0, -58, 58, k, e, 21, .022)
    for x, y in FOE3B:
        for i in range(8): an = 6.283 * i / 8; shard(fx, (x + .4 * math.cos(an), y + .4 * math.sin(an), .01), (math.cos(an), math.sin(an), .5), .4 + .3 * rnd(i), .07, t - 9.5, 9, i)
def grabpose(t):
    return keys([(0, dict(REST, sheathed=0.)), (2.2, dict(armR=(-.55, .42, -.72), sheathed=0.)), (2.4, dict(sheathed=1.)), (6, dict(armR=(.0, .97, .22), twist=.14, lean=.04, legR=(-.16, .08), legL=(.2, .08))), (16, dict(armR=(.0, .92, .40))), (20, dict(armR=(-.12, .86, -.50), lean=.34, twist=.26, legR=(-.5, .1), legL=(.6, .1), z=-.16), 'i'), (28, dict()), (36, dict(REST, sheathed=0.))], t)
def grabfp(t): return keys([(0, R0), (2.4, dict(h=(-.1, .5, -.66), sh=1.)), (6, dict(h=(.16, .92, -.12))), (16, dict(h=(.16, .90, .0))), (20, dict(h=(.10, .86, -.50)), 'i'), (28, dict()), (36, dict(R0, sh=0.))], t)
def grab_fx(fx, t, fine=1):
    a = t - 20
    for i in range(10): shard(fx, (.05 + .2 * (rnd(i) - .5), .82, 1.55), (rnd(i * 3) - .5, .2, .2 + .5 * rnd(i)), .22, .02, t - 6 - .1 * i, 5, i)
    for i in range(22): an = 6.283 * (i + .8 * rnd(i)) / 22; ro = .7 + .5 * rnd(i * 19); shard(fx, (.7 * ro * math.cos(an), 1.75 + ro * math.sin(an), .01), (math.cos(an), math.sin(an), .5 + .6 * rnd(i)), .25 + .75 * rnd(i * 3), .05 + .09 * rnd(i * 5), a - .3 * rnd(i), 11, i + 7); stone(fx, ro * .5 * math.cos(an), 1.75 + ro * .6 * math.sin(an), .16 * (rnd(i * 41) - .5), .16 * (rnd(i * 43) - .5), .14 + .24 * rnd(i), .04 + .05 * rnd(i * 5), a, 15, i) if i % 2 else None
    if a > 0: streaks(fx, 0, 1.75, 30, .6, 2.2, 0, 360, cl(a / 1.2), ph(a, 4, 12), 3, .03)
# ------------------------------------------------------------------ the staff, for the question of the sheathed sword
def staffpose(t): return dict(REST, armR=(-.36, .72, -.60), armL=(.36, .72, -.60), sheathed=True, nosword=True, nosheath=True, cane=(.0, .50, 16.9 * PX), lean=.10, head=(0, .10), legR=(0, .10), legL=(0, .10))
def peel(fx, c, age):
    """The wood comes off in long curved chips, as in 155."""
    if age <= 0: return
    for i in range(22):
        z = c[2] - .75 + 1.15 * rnd(i * 3); a0 = 6.283 * rnd(i * 5) + age * .25; r = .10 + (.10 + .055 * age) * (.4 + rnd(i * 7)); n = 12; s = np.linspace(0, 1, n); an = a0 + s * (1.1 + rnd(i)); P = np.column_stack([c[0] + np.cos(an) * r * (1 + .4 * s), c[1] + np.sin(an) * r * (1 + .4 * s), z + .30 * s * (.3 + rnd(i * 9)) + .02 * age]); W = .026 * np.sin(np.linspace(.1, math.pi - .05, n)) * (.6 + rnd(i * 11)); fx.strip(P + (P - fx.cam) * .004, W + .008, None, INK); fx.strip(P, W, None, hx('A0713F') if i % 3 else hx('C08F57'))
# ------------------------------------------------------------------ one frame
class Stage:
    def __init__(s, night=False, snow=False): reset(); world(night, snow); s.night = night; s.P = shinigami('a'); s.E = [hollow(f'e{i}') for i in range(3)]; s.fx = fxobject(); s.cam = camera()
    def viewmodel(s, q):
        P = s.P; show(P, False); M = s.cam.matrix_world @ Matrix.Rotation(-math.pi / 2, 4, 'X')
        for n, sg, h in (('armR', 1, q['h']), ('armL', -1, q['l'])):
            h = Vector(h); sh = Vector((sg * .40, -.12, -.52)); d = (h - sh).normalized(); A = M @ Matrix.Translation(h - d * (9.5 * PX)) @ armframe(d, (1, 0, 0))
            for k in (n, n + 's'): P[k].matrix_world = A; P[k].hide_render = sg < 0 and q['l'][2] < -.95
        P['katana'].matrix_world = M @ Matrix.Translation(Vector(q['h'])) @ frame(q['b'], -Vector(q['e']))
        for o in P['katana'].children: o.hide_render = q.get('sh', 0) > .5
    def draw(s, te, t, view, path, w=760, h=480, spp=12, opt='', reduced=False, eye=None, at=None, fov=None, den=True, push=False, yaw=0.):
        lit = 1. if not s.night else .36; foes = []; hr = math.pi; ey = 0.; fine = .45 if reduced else .5 if view == 'longe' else 1; fp = view == 'fp'
        low = dict(armR=(.12, .5, -.85), armL=(-.12, .5, -.85))
        if te == 1:
            q, f = nadpose(t), nadfp(t)
            for i, (x, y) in enumerate(FOE1): a = t - 6.1 - .15 * i; k = (.16 * math.exp(-max(0, a - 1) / 4) * sm(cl(a / 1.2)) if a > 0 and i < 2 else 0); foes.append(dict(at=(x, y), yaw=hr + math.atan2(x, -y) - math.pi, fall=-k))
        elif te == 2:
            q, f = recpose(t), recfp(t)
            for i, (x, y) in enumerate(FOE2):
                a = t - (6, 5.6, 6.5)[i]; k = .34 * sm(cl(a / 1.4)) * math.exp(-max(0, a - 2) / 4.5) if a > 0 else 0; g = EASE['o'](cl(a / 5)) * (1.6 if push else .22) * (a > 0); r = math.hypot(x, y); hop = .35 * math.sin(math.pi * cl(a / 5)) if push else 0; foes.append(dict(at=(x + x / r * g, y + y / r * g), z=hop, yaw=hr + math.atan2(x, -y) - math.pi, fall=-k * (1.5 if push else 1), armR=mix((.1, .75, -.5), (.6, .6, .2), cl(k * 3)), armL=mix((-.1, .75, -.5), (-.6, .6, .2), cl(k * 3))))
        elif te == 3 and opt == 'peso':
            q, f = pesopose(t), pesofp(t)
            for i, (x, y) in enumerate(FOE3B): k = EASE['o'](ph(t, 8 + .4 * i, 10.5 + .4 * i)); foes.append(dict(at=(x, y), yaw=hr + math.atan2(x, -y) - math.pi, z=-.30 * k, fall=.0, lean=.62 * k, head=(0, .45 * k), legR=(.95 * k, .1), legL=(-1.15 * k, .1), armR=mix((.1, .75, -.5), (.25, .35, -.9), k), armL=mix((-.1, .75, -.5), (-.25, .35, -.9), k)))
        elif te == 3:
            q, f = ikpose(t), ikfp(t); ey = step3(t); y, z, fa = flight(t); u = cl(-fa * 1.2); foes.append(dict(at=(0, y), z=z, yaw=hr, fall=fa, armR=mix((.1, .75, -.5), (.5, .85, .1), u), armL=mix((-.1, .75, -.5), (-.5, .8, .2), u), legR=(.35 * u, .1), legL=(.15 * u, .1), head=(0, .3 * u)))
        elif te == 4 and opt == 'mao':
            q, f = sb(grabpose(t)), grabfp(t); k = sm(ph(t, 6, 10)); d = EASE['i'](ph(t, 16, 20)); foes.append(dict(at=(-.0, 1.18 + .1 * k + .15 * d), yaw=hr, z=.16 * k * (1 - d) + .12 * d, fall=-1.45 * d - .06 * k, armR=mix((.1, .75, -.5), (.2, .9, .2), k), armL=mix((-.1, .75, -.5), (-.2, .9, .2), k), legR=(.2 * k, .05), legL=(-.1 * k, .05)))
        elif te == 4:
            q, f = sopose(t), sofp(t); ey = step4(t); y, z, fa = body4(t); u = cl((t - 14) / 2) * (1 - sm(ph(t, 34, 42))); g = cl((t - 14) / 2) * (1 - sm(ph(t, 24, 34))); foes.append(dict(at=(0, GY + abs(y) if t > 13.9 else GY), z=z, yaw=hr, fall=fa, side=0, armR=mix((.1, .75, -.5), (.35, .3, -.9), u), armL=mix((-.1, .75, -.5), (-.35, .3, -.9), u), legR=(.35 * g, .05), legL=(.1 * g, .05), head=(0, .5 * g)))
            if t < 13.9: foes[-1]['at'] = (y, GY)
        elif te == 5: q, f = staffpose(t), None; q.update(dict(nosword=False, nosheath=False, stand=(0, .50, 1.06)) if opt == 'peel' else {})
        elif te == 6: q, f = dict(REST), None
        for i, E in enumerate(s.E): pose(E, dict(dict(armR=(.1, .75, -.5), armL=(-.1, .75, -.5)), **foes[i])) if i < len(foes) else show(E, False)
        W = {1: ((-6.8, 1.4, 2.5), (0, 2.75, .85), 47), 2: ((-7.4, .3, 3.5), (-.2, 2.75, .55), 50), 3: ((-7.6, 3.4, 2.5), (0, 4.5, .85), 53), 4: ((-4.9, 1.2, 1.95), (0, 2.45, 1.0), 48)}
        if fp:
            e = Vector((0, ey, 1.62 - .10 * (ph(t, 5.6, 8) * (1 - ph(t, 18, 24)) if te in (3, 4) and not opt else 0))); pit = {1: -.10, 2: -.06, 3: -.09, 4: -.10}[te]; look(s.cam, e, e + Vector((0, math.cos(pit), math.sin(pit))), 70.); s.viewmodel(f)
        else:
            q['yaw'] = yaw; pose(s.P, q)
            if view == 'alvo': y = {1: 3.9, 2: 4.0, 3: FY, 4: GY}[te]; show(s.E[0], False); look(s.cam, ({2: -.5}.get(te, .05), y - .1, 1.6), (0, ey, 1.25), 70)
            elif view == 'longe': look(s.cam, (-22, -7, 3.2), (0, 3.6, 1.), 13)
            else: e, a, fv = W.get(te, W[4]); look(s.cam, eye or e, at or a, fov or fv)
        fx = FX(np.array(s.cam.matrix_world.translation), lit, 2.4 if view in ('fp', 'alvo') else 0)
        if te == 1: nad_fx(fx, t, fine, fp); [split(fx, foes[i]['at'], t - 6.1 - .3 * i, 1.86, seed=i * 7) for i in (0, 1) if view != 'alvo']
        elif te == 2: rec_fx(fx, t, fine, fp); [body_line(fx, foes[i]['at'], 1.2, .40, (.22, .16, .28)[i], t - (6, 5.6, 6.5)[i], 9) for i in range(3) if not (view == 'alvo' and i == 0)]
        elif te == 3 and opt == 'peso': peso_fx(fx, t)
        elif te == 3: ik_fx(fx, t, fine, fp)
        elif te == 4 and opt == 'mao': grab_fx(fx, t)
        elif te == 4: so_fx(fx, t, fine, fp)
        elif te == 5 and opt == 'peel': peel(fx, (0, .50, 1.0), t)
        fx.build(s.fx); s.faces = len(fx.F); render(path, w, h, spp, den); return s
