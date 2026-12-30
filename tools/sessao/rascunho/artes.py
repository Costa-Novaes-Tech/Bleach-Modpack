"""The four sealed arts of Senbonzakura: poses, first person and effects, by tick. Axes: +x right, +y ahead, +z up."""
from base import *
WHT, PAL, STE, DRK, INK = hx('FBFCFF'), hx('D9E1EC'), hx('9DAABC'), hx('56627A'), hx('171B26'); DUS = hx('BDBBC2'); DUD = hx('8F8E97'); SPA, SPB = hx('FFD27A'), hx('FF8A2E'); SMK, SMW = hx('1E1D27'), hx('E9EDF3')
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
REST = dict(armR=(.26, .20, -.94), armL=(-.12, .02, -1), blade=(.10, .72, -.68), edge=(0, -.68, -.72), legR=(-.10, .03), legL=(.10, .03), lean=0., twist=0., side=0., head=(0., 0.), z=0., foot=.12)
FREST = dict(h=(.60, .80, -.50), b=(-.26, .52, .81), e=(-.1, .85, -.55))
# ------------------------------------------------------------------ 1 Corte Unico
def sweep(t): return -70 + 140 * ph(t, 8, 14)
def cutpose(t):
    if t < 8: return keys([(0, REST), (3.6, dict(armR=(.80, -.38, -.50), armL=(-.22, .10, -.97), blade=(.55, -.80, -.26), edge=(.5, .3, -.8), legR=(-.42, .10), legL=(.46, .06), twist=-.50, lean=.05, z=-.075, head=(.04, 0))), (6.6, dict(twist=-.56)), (8, dict(armR=(.80, .52, -.08), blade=ang(-88, -.06), edge=(-.1, 1, 0), twist=-.42), 'i')], t)
    a = sweep(t); a += 16 * sm(ph(t, 13, 17)); tw = -.42 + 1.02 * sm(ph(t, 8, 15)); w = r_(a) - tw
    q = dict(REST, armR=(-math.sin(w), math.cos(w), -.06), armL=mix((-.22, .10, -.97), (-.62, -.38, -.68), sm(ph(t, 9, 14))), blade=ang(a - 14 * (1 - ph(t, 10, 16)), -.05), edge=ang(a + 90), legR=(-.50, .10), legL=(.52, .06), twist=tw, lean=.07, z=-.10, head=(.10, 0))
    return keys([(21, q), (28, REST)], t) if t > 21 else q
def cutfp(t):
    if t < 8: return keys([(0, FREST), (3.6, dict(h=(.72, .66, -.44), b=(.60, .62, .20), e=(-.5, .5, -.6))), (8, dict(h=(.80, .60, -.36), b=ang(-66, .10), e=(-.6, .6, 0)), 'i')], t)
    a = sweep(t) * .98 + 14 * sm(ph(t, 13, 17)); q = dict(h=(.16 - math.sin(r_(a * .72)) * .62, .40 + .44 * math.cos(r_(a)), -.40), b=ang(a + 42 * math.sin(math.pi * ph(t, 7.4, 15.5)), .16), e=ang(a + 90)); return keys([(20, q), (27, FREST)], t) if t > 20 else q
def arc_cut(fx, t, z=1.2, R=8., fine=1):
    a1 = sweep(t); a0 = max(-70, a1 - 78) if t < 14 else -70 + (62 + 78) * ph(t, 11.6, 19) ** 1.1
    a0 = min(a0, a1); torn = .75 * ph(t, 14.5, 20)
    if t >= 8.05 and a1 - a0 > .5 and t < 20:
        n = 46; u = np.linspace(0, 1, n); th = np.radians(a1 - (a1 - a0) * u); ro = R - .9 * u ** 2; ri = 1.35 + (ro - 1.35) * np.minimum(1, u ** .62 * 1.02); rows = np.linspace(0, 1, 9); O = v3(0, 0, z)
        rad = lambda r, dz=0: np.column_stack([-np.sin(th) * r, np.cos(th) * r, np.full(n, z + dz)])
        V = np.concatenate([rad(ri + (ro - ri) * q)[:, None] for q in rows], 1).reshape(-1, 3); c = len(rows); F = [(i * c + j, i * c + j + 1, (i + 1) * c + j + 1, (i + 1) * c + j) for i in range(n - 1) for j in range(c - 1)]
        col = np.array([STE * (1 - q) + PAL * q if q < .7 else WHT for q in rows]); col = np.tile(col, (n, 1)); al = np.tile(np.array([.22, .34, .44, .52, .60, .70, .82, .95, 1.]), n) * np.repeat(np.minimum(1, (1 - u) * 5 + .15), c)
        fx.add(V, F, col, al, torn, np.column_stack([V[:, 0] * .9, V[:, 1] * .9]))
        # leading edge: the blade itself drawn long; outer rim with its ink; pencil lines
        e = np.linspace(0, 1, 14); lead = np.column_stack([-math.sin(th[0]) * (1.2 + (R - 1.2) * e), math.cos(th[0]) * (1.2 + (R - 1.2) * e), np.full(14, z)])
        if t < 14.6: inked(fx, lead, .055 * np.sin(np.linspace(.5, math.pi - .05, 14)) + .004, (0, 0, 1), 1, torn, .025); inked(fx, lead, .13 * np.sin(np.linspace(.3, math.pi - .02, 14)) + .004, (math.cos(th[0]), math.sin(th[0]), 0), .95, torn, .03)
        rim = rad(ro); inked(fx, rim, .24 * np.sin(np.pi * np.minimum(1, u * .8 + .12)) ** 1.1 * (1 - u) ** .35 + .003, (0, 0, 1), 1, torn, .045, WHT, PAL, 3, 3)
        nr = [rad(q, .05) for q in (.95, 1.35, 1.75, 2.15)]; V = np.concatenate([q[:, None] for q in nr], 1).reshape(-1, 3); F = [(i * 4 + j, i * 4 + j + 1, (i + 1) * 4 + j + 1, (i + 1) * 4 + j) for i in range(n - 1) for j in range(3)]; fx.add(V, F, np.tile(np.array([STE, PAL, WHT, WHT]), (n, 1)), np.tile(np.array([.0, .25, .6, .95]), n) * np.repeat((1 - u) ** 1.6, 4) * (1 - ph(t, 13.5, 17)), torn, V[:, :2] * 2); fx.strip(rad(2.19, .048), .03 * (1 - u) + .001, np.column_stack([-np.sin(th), np.cos(th), np.zeros(n)]), INK, (1 - u) * (1 - ph(t, 13.5, 17)), torn, seed=6); fx.strip(rad(ro + .035, -.004), .045 * (1 - u) ** .4 + .002, np.column_stack([-np.sin(th), np.cos(th), np.zeros(n)]), INK, 1, torn, seed=5)
        for h in some(17, fine):
            f = .12 + .84 * rnd(h * 5 + 1); a = int(n * .55 * rnd(h * 7 + 2)); b = min(n - 1, a + 6 + int(n * .42 * rnd(h * 11 + 3))); P = rad(ri + (ro - ri) * f, .012)[a:b]
            if len(P) > 4: fx.strip(P, .011 * np.sin(np.linspace(.1, math.pi - .1, len(P))) + .001, np.column_stack([-np.sin(th), np.cos(th), np.zeros(n)])[a:b], DRK if h % 3 else INK, .8, torn, seed=h)
    # what stays: one line in the air, then nothing
    k = ph(t, 12.5, 14) * (1 - ph(t, 19, 23))
    if k > 0: th = np.radians(np.linspace(-70, 70, 60)); P = np.column_stack([-np.sin(th) * R, np.cos(th) * R, np.full(60, z)]); w = .030 * k * np.sin(np.linspace(.12, math.pi - .12, 60)); fx.strip(P, w + .012 * k, (0, 0, 1), INK, .9 * k, 0); fx.strip(P * .999, w, (0, 0, 1), WHT, k, 0)
    for i in some(64, fine):
        a = -69 + 138 * (i + .5) / 64 + 3 * rnd(i); b = 8 + 6 * (a + 70) / 140; r = R + .15 - .5 * rnd(i * 3 + 1); spike(fx, -math.sin(r_(a)) * r, math.cos(r_(a)) * r, .34 + .55 * rnd(i * 3) ** 2, .07 + .10 * rnd(i * 5), t - b - .3, 9 + 4 * rnd(i), i, (-math.cos(r_(a)) * .7, -math.sin(r_(a)) * .7))
    for i in some(26, fine):
        a = -66 + 132 * rnd(i * 13 + 4); r = 2.2 + 5 * rnd(i * 17 + 5); b = 8 + 6 * (a + 70) / 140; x, y = -math.sin(r_(a)) * r, math.cos(r_(a)) * r; dust(fx, x, y, .10, .30, t - b, 9, i + 40, .55)
        if i % 3 == 0: stone(fx, x, y, -.05 * math.cos(r_(a)), .03, .30 + .1 * rnd(i), .05 + .04 * rnd(i * 2), t - b, 15, i)
# ------------------------------------------------------------------ 2 Senka
TY, DY = 6.5, 8.55
def senkapose(t, double=False):
    away = dict(REST, at=(.95 if double else .18, DY - (.5 if double else 0)), yaw=0., armR=(.13, .05, -1), armL=(-.13, .04, -1), blade=(0, 1, 0), edge=(0, 0, -1), sheathed=True, legR=(-.05, .02), legL=(.05, .02), lean=-.02, head=(0, -.03), on=True)
    here = keys([(0, dict(REST, at=(0, 0), yaw=0., sheathed=False, on=True)), (4, dict(armR=(.52, -.42, -.74), armL=(-.20, .16, -.95), blade=(.18, .92, -.30), edge=(0, -.3, -1), twist=-.34, lean=.10, legR=(-.24, .04), legL=(.28, .04), z=-.02)), (11, dict(lean=.14, twist=-.38)), (12.4, dict(lean=.34, armR=(.42, .30, -.80), twist=-.05, legR=(-.45, .04), legL=(.5, .04), z=-.06), 'i')], t)
    if double: # nothing of the rule changes: what goes is his image
        if t < 12.4: return here, None
        stay = keys([(12.4, dict(here, armR=(.42, .3, -.8))), (15, dict(REST, at=(0, 0), yaw=0., armR=(.14, .04, -1), armL=(-.13, .04, -1), blade=(0, 1, 0), edge=(0, 0, -1), sheathed=True, on=True)), (40, {}), (41, dict(sheathed=False, armR=(.45, .5, -.7), blade=(.10, .85, -.5))), (49, dict(REST))], t); return stay, dict(away, on=14 <= t < 39)
    if t < 12.4: return here
    if t < 14: return dict(here, on=False)
    return keys([(14, away), (39, away), (44, dict(yaw=math.pi, armR=(-.45, .55, -.70))), (45, dict(sheathed=False, blade=(-.55, .8, .1), armR=(-.4, .6, -.6))), (52, dict(REST, yaw=math.pi))], t)
def senkafp(t, double=False):
    if t < 12.4: return keys([(0, FREST), (4, dict(h=(.62, .60, -.54), b=(-.10, .86, .16), e=(0, .2, -1))), (11, dict(h=(.60, .58, -.55))), (12.4, dict(h=(.34, .86, -.40), b=(-.22, .97, .10)), 'i')], t)
    if t < 42: return None
    return keys([(42, dict(h=(-.42, .5, -.62), b=(.5, .8, .2), e=(0, .2, -1))), (45, dict(h=(.1, .8, -.42), b=(-.3, .9, .4)), 'o'), (50, FREST)], t)
def smear(fx, y0, y1, t, t0, x=.12, A=1., seed=0, dirn=1):
    """The step: strokes of his own colours pulled along the way. Head first, and it tears from behind."""
    g = ph(t, t0, t0 + 1.5); f = ph(t, t0 + 1.7, t0 + 8.5)
    if g <= 0 or f >= 1: return
    bands = [(1.80, SMK, .09), (1.70, SMK, .11), (1.60, hx('4A4854'), .06), (1.50, SMW, .07), (1.42, SMW, .05), (1.32, SMK, .12), (1.20, SMK, .13), (1.08, hx('3A3846'), .10), (.97, SMK, .11), (.86, SMW, .035), (.76, SMK, .13), (.62, SMK, .14), (.46, hx('3A3846'), .12), (.30, SMK, .10), (.17, SMW, .035)]
    for i in range(46):
        z, c, w = bands[i % len(bands)]; k = rnd(i * 7 + seed); z += .06 * (rnd(i * 3 + seed) - .5); a = y0 + (y1 - y0) * (.02 + .30 * k + f * (.72 + .3 * rnd(i * 5 + seed))); b = y0 + (y1 - y0) * g * (.80 + .20 * rnd(i * 11 + seed))
        if (b - a) < .3: continue
        s = np.linspace(0, 1, 16); P = np.column_stack([np.full(16, x + .30 * (rnd(i * 13 + seed) - .5)), a + (b - a) * s, z + .02 * np.sin(s * 5 + i)]); W = w * .52 * np.sin(np.linspace(.10, math.pi - .22, 16)) ** .6; fx.strip(P, W + .001, (0, 0, 1), c, A * (.25 + .7 * s) * (1 - f * .4), .10 + .55 * f, uvs=(.55, 7), seed=i + seed)
def lines_up(fx, x, y, k, seed=0):
    """The vertical streaks the mod already has for Shunpo, at both ends."""
    for i in range(10): 
        a, b = .1 + .5 * rnd(i + seed), 1.3 + .6 * rnd(i * 3 + seed); P = np.array([(x + .76 * (i / 9 - .5), y + .2 * (rnd(i * 5) - .5), z) for z in np.linspace(a, a + (b - a), 6)]); fx.strip(P, .018 * k * np.sin(np.linspace(.2, 2.9, 6)), None, SMK if i % 2 == 0 else WHT, .9 * k)
def opening(fx, at, z, age, big=1., seed=0, tilt=.6):
    """A cut that opens late: the line first, then the air that leaves through it, to both sides."""
    if age < 0 or age > 9: return
    x, y = at; c = v3(x, y, z); al = v3(math.cos(tilt), 0, math.sin(tilt)); no = v3(-math.sin(tilt), 0, math.cos(tilt)); back = 1 if fx.cam[1] > y else -1; c = c + v3(0, back * .20, 0)
    g = EASE['o'](cl(age / .9)); f = cl((age - 2) / 5); s = np.linspace(-1, 1, 24); P = c + al * (s * .78 * big * g)[:, None]; W = (.105 * big * (1 - cl(age / 3.2)) + .020 * (1 - f)) * np.cos(s * 1.5) ** 1.3 + .001; inked(fx, P, W, None, 1, .5 * f, .02 * (1 - f) + .004)
    for i in range(20):
        main = i % 4 != 3; q = (rnd(i * 3 + seed) - .5) * (.9 if main else 1.3); lg = (.35 + 1.15 * rnd(i * 5 + seed) ** 1.8) * (1 if main else .5); d = no * (1 if main else -1) + al * (q * 1.1 + .25) + v3(0, (back if i % 3 else -back) * (.25 + .7 * rnd(i * 13 + seed)), 0)
        jet(fx, c + al * q * .8 * big - v3(0, (0 if i % 3 else back * .40), 0), d, lg * big, (.012 + .040 * rnd(i * 7 + seed) ** 2) * big, age - .3 - .3 * (i % 5), 7, i + seed, 1, .22 * lg)
    for i in range(12): # drops of air ahead of the spray
        a = age - .5; L = 3.5 + 2 * rnd(i); 
        if 0 < a < L: d = no * (1 + .5 * rnd(i * 3 + seed)) + al * (1.2 * (rnd(i * 7 + seed) - .4)) + v3(0, back * (rnd(i * 5 + seed) - .2), 0); p = c + d * big * (.5 + .9 * rnd(i * 11)) * (1 - math.exp(-a * .8)); fx.strip(np.linspace(p - d * .07, p + d * .07, 4), .013 * big * (1 - a / L) * np.array([.1, 1, .7, .1]), None, WHT if i % 3 else INK)
def senka_fx(fx, t, double=False, reduced=False, fp=False):
    smear(fx, .75, DY - (1. if fp and not double else .1), t, 12.4, .62 if fp and not double else .80 if double else .15, .7 if fp else 1.)
    if not fp: lines_up(fx, 0, .1, math.sin(math.pi * ph(t, 11.8, 15.5)), 1)
    GX, GY = (.95, DY - .5) if double else (.18, DY); lines_up(fx, GX, GY, math.sin(math.pi * ph(t, 13.2, 16.5)), 5)
    k = ph(t, 13, 14) * (1 - ph(t, 16.5, 20))
    if k > 0: # the blade that passed
        a = .9 + (TY + 1.2 - .9) * ph(t, 15, 20) ** 2; s = np.linspace(0, 1, 22); P = np.column_stack([np.full(22, .30), a + (DY - .3 - a) * s * ph(t, 12.8, 14), 1.22 + .05 * s]); inked(fx, P, .032 * k * np.sin(np.linspace(.15, math.pi - .1, 22)) + .001, (0, 0, 1), 1, 0, .014)
    body_line(fx, (0, TY), 1.18, .44, .10, t - 14, 14)
    for i in range(9): dust(fx, (rnd(i) - .5) * .9, .2 + .3 * rnd(i * 3), .1, .3, t - 12.4, 10, i + 3, .7); dust(fx, .18 + (rnd(i * 5) - .5) * 1.1, DY + .25 * rnd(i), .1, .32, t - 14, 11, i + 23, .7)
    B = 1.35 if double else 1.; opening(fx, (0, TY), .95, t - 25, .80 * B, 3, -.62); opening(fx, (0, TY - .1), 1.26, t - 36, 1.08 * B, 11, .72)
    if double: smear(fx, DY, .6, t, 38.4, .7, .75, 90); lines_up(fx, GX, GY, math.sin(math.pi * ph(t, 37.8, 41)), 5)
# ------------------------------------------------------------------ 3 Corte do Tendao
CY, CR = 7.5, 5.
FOES3 = [(0., 7.3), (-2.7, 8.7), (2.5, 6.3)]
def tenpose(t): return keys([(0, REST), (4.6, dict(armR=(.62, -.10, .78), armL=(-.30, .22, -.92), blade=(.62, -.55, .56), edge=(.2, .8, .5), twist=-.55, lean=-.06, legR=(-.30, .06), legL=(.34, .06), z=-.04, head=(0, .06))), (6.4, dict(blade=(.70, -.60, .40))), (9.0, dict(armR=(-.10, 1., -.16), armL=(-.78, -.42, -.46), blade=(-.10, .84, -.54), edge=(-.35, -.45, -.85), twist=.30, lean=.20, side=.05, legR=(.62, .10), legL=(-.70, .10), z=-.19, head=(0, -.08)), 'i'), (10, dict(armR=(-.18, 1., -.26), blade=(-.22, .80, -.58))), (17, dict(armR=(-.16, 1., -.24))), (27, dict(REST))], t)
def tenfp(t): return keys([(0, FREST), (4.6, dict(h=(.56, .80, -.10), b=(.16, .22, .95), e=(-.3, .9, -.1))), (6.4, dict(h=(.60, .78, -.06), b=(.30, .10, .93))), (9, dict(h=(.20, .92, -.44), b=(-.34, .84, -.42), e=(-.4, -.3, -.85)), 'i'), (10, dict(h=(.14, .90, -.48), b=(-.44, .80, -.36))), (17, dict(h=(.15, .90, -.47))), (26, dict(FREST))], t)
def low_ring(fx, t, fine=1):
    # from the tip to the near edge, around both sides, then in
    k0 = ph(t, 8.3, 9.4); arr = ph(t, 9.2, 11.1); con = ph(t, 11.1, 12.3); z = .26
    if 0 < k0 and t < 11.4: s = np.linspace(max(0, ph(t, 9.2, 10.6)), k0, 12); P = np.column_stack([-.25 + .25 * s, 1.35 + (CY - CR - 1.35) * s, .16 + .10 * s]); inked(fx, P, .10 * np.sin(np.linspace(.15, math.pi - .1, 12)) + .002, (1, 0, 0), 1, 0, .028)
    if arr > 0 and con <= 0:
        for sg in (1, -1):
            a1 = 180 * arr; a0 = max(0, a1 - 120) * (1 if arr < 1 else 1); u = np.linspace(0, 1, 40); th = np.radians(180 - (a0 + (a1 - a0) * u)) * sg; x, y = np.sin(th), np.cos(th); w = .20 * np.sin(np.linspace(.05, math.pi * .93, 40)) ** .7; rd = np.column_stack([x, y, np.full(40, .75)]); P = np.column_stack([x * CR, CY + y * CR, np.full(40, z)]); inked(fx, P, w + .002, rd / 1.25, 1, 0, .035, hatch=3, seed=4 + sg)
    if 0 < con and t < 14.5:
        r = CR * (1 - con ** 1.6) + .05; f = ph(t, 12.2, 14.5); n = 72; th = np.linspace(0, 2 * math.pi, n); 
        for j, (q, al) in enumerate(((0, 1), (.55, .55), (1.25, .3))):
            rr = min(CR, r + q * (1 - f) * (.4 + con)); ww = (.15 - .035 * j) * (1 - f) + .002; P = np.column_stack([np.sin(th) * rr, CY + np.cos(th) * rr, np.full(n, z - .03 * j)]); S_ = np.column_stack([np.sin(th), np.cos(th), np.full(n, .7)]) / 1.22
            if j == 0: inked(fx, P, ww, S_, 1 - f, .3 * f, .03, seed=8)
            else: fx.strip(P, ww * .55, S_, PAL if j == 1 else STE, al * (1 - f), .15 * j, seed=j)
        for i in some(46, fine): a = 6.283 * i / 46 + .1 * rnd(i); r0 = min(CR, r + .2 + 2.6 * rnd(i * 3) * con); r1 = min(CR, r0 + .5 + 1.1 * rnd(i * 5)); P = np.array([(math.sin(a) * q, CY + math.cos(a) * q, .10 + .2 * rnd(i * 7)) for q in np.linspace(r0, r1, 5)]); fx.strip(P, .014 * np.sin(np.linspace(.1, 3, 5)), None, WHT if i % 3 else DRK, .8 * (1 - f))
    # scratch on the floor: it shows the area and how long the hold still lasts
    k = ph(t, 9.2, 11.1); e = ph(t, 12, 72)
    if k > 0 and e < 1:
        for sg in (1, -1):
            n = 60; th = np.radians(180 - np.linspace(180 * e, 180 * k, n)) * sg; w = .030 * (1 + .5 * np.sin(np.arange(n) * 1.9)); P = np.column_stack([np.sin(th) * CR, CY + np.cos(th) * CR, np.full(n, .012)]); S_ = np.column_stack([np.sin(th), np.cos(th), np.zeros(n)]); fx.strip(P, w + .028, S_, INK, .92, .12, uvs=(1.2, 3), seed=sg); fx.strip(P + (0, 0, .006), w, S_, WHT, .96, .06, uvs=(1.2, 3), seed=sg)
    for i in some(70, fine): 
        a = 360 * (i + .5) / 70; b = 9.2 + 1.9 * abs(((a + 180) % 360) - 180) / 180; b = 9.2 + 1.9 * (1 - abs(((a + 180) % 360) - 180) / 180); spike(fx, math.sin(r_(a)) * CR, CY + math.cos(r_(a)) * CR, .20 + .34 * rnd(i * 3) ** 2, .05 + .07 * rnd(i), t - b, 8 + 3 * rnd(i), i + 200)
def press(fx, t, fine=1):
    """The other way to hold: the still blade upright, and the white weight of his reiatsu over the area."""
    k = EASE['o'](ph(t, 8, 12)); e = ph(t, 64, 72)
    if k <= 0 or e >= 1: return
    pulse = max(math.exp(-max(0, t - b) / 3) * (t >= b) for b in (12, 32, 52))
    for i in range(120):
        r = CR * rnd(i * 3 + 1) ** .5 * .98; a = 6.283 * rnd(i * 7 + 2); per = 9 + 6 * rnd(i); u = ((t + per * rnd(i * 5)) % per) / per; top = 5.2 * (1 - u) + .3; L = 1.2 + 2.2 * rnd(i * 11); z1 = max(.03, top - L) ; 
        if t < 12 and rnd(i) > k: continue
        P = np.column_stack([np.full(8, math.sin(a) * r), np.full(8, CY + math.cos(a) * r), np.linspace(top, z1, 8)]); W = (.018 + .055 * rnd(i * 13) ** 2) * np.sin(np.linspace(.15, 2.9, 8)); fx.strip(P, W, None, WHT if i % 4 else STE, (.50 + .35 * pulse) * (1 - e), .1, uvs=(.4, 9), seed=i)
    n = 72; th = np.linspace(0, 6.2832, n); P = np.column_stack([np.sin(th) * CR, CY + np.cos(th) * CR, np.full(n, .014)]); S_ = np.column_stack([np.sin(th), np.cos(th), np.zeros(n)]); fx.strip(P, .07 * k, S_, INK, .9 * (1 - e), .12); fx.strip(P + (0, 0, .006), .035 * k, S_, WHT, 1 - e, .06)
    for i in some(26, fine):
        a = 6.283 * (i + .5 * rnd(i)) / 26; r0 = 1.2 + 2 * rnd(i * 3); m = 9; q = np.linspace(r0, CR * (.7 + .28 * rnd(i * 5)), m); an = a + .10 * np.sin(np.arange(m) * 2.1 + i) * np.linspace(0, 1, m); P = np.column_stack([np.sin(an) * q, CY + np.cos(an) * q, np.full(m, .010)]); fx.strip(P, .030 * k * np.linspace(1, .1, m), np.column_stack([np.cos(an), -np.sin(an), np.zeros(m)]), INK, .85 * (1 - e))
    for i in some(60, fine): a = 6.283 * i / 60; b = 12 + 20 * (i % 3) + rnd(i); spike(fx, math.sin(a) * CR, CY + math.cos(a) * CR, .15 + .3 * rnd(i * 3) ** 2, .05 + .07 * rnd(i), t - b, 9, i + 300, (math.sin(a) * .8, math.cos(a) * .8))
def legs_cut(fx, at, t, seed):
    for b, k in ((12, 1.), (32, .8), (52, .8)):
        a = t - b
        if 0 <= a < 7:
            body_line(fx, at, .24, .34, .12 * (1 if seed % 2 else -1), a, 7)
            for i in range(6): s = 1 if i % 2 else -1; jet(fx, (at[0] + s * .1, at[1], .24), (s * (.7 + .4 * rnd(i + seed)), (rnd(i * 3 + seed) - .5) * 1.4, .25 + .5 * rnd(i * 5 + seed)), (.45 + .45 * rnd(i * 7 + seed)) * k, .032, a - .1 * i, 6, i + seed)
def held(t, seed=0):
    """Held body: tries to stand, the cut opens, falls again."""
    f = .30 * EASE['o'](ph(t, 12, 14.5)); z = -.13 * ph(t, 12, 14)
    for b in (32, 52): u = sm(ph(t, b - 5, b - .5)) * (1 - EASE['o'](ph(t, b, b + 2.5))); f -= .20 * u; z += .09 * u
    e = sm(ph(t, 72, 77)); return f * (1 - e), z * (1 - e)
# ------------------------------------------------------------------ 4 Lamina Imovel
HIT4 = 24
def guardpose(t, over=False):
    j = .18 * math.exp(-((t - HIT4 - .4) / 1.0) ** 2) * (1 if t > HIT4 - .6 else 0)
    up = dict(armR=(-.62, .76, -.20), armL=(-.10, -.10, -1), blade=(.03 + j, .08 - j * 1.6, 1), edge=(0, 1, 0), twist=.10, lean=-.02 - j * .25, legR=(-.07, .03), legL=(.07, .03), head=(0, -.02))
    if over: up = dict(armR=(.10, .62, .74), armL=(-.52, .66, .62), blade=(-.98, .16, .07 - j * .3), edge=(0, .45, .9), twist=.0, lean=.02 + j * .2, legR=(-.36, .08), legL=(.36, .08), z=-.06, head=(0, .10))
    return keys([(0, REST), (2.4, up, 'o'), (58, up), (65, REST)], t)
def guardfp(t, over=False):
    j = .16 * math.exp(-((t - HIT4 - .4) / 1.0) ** 2) * (1 if t > HIT4 - .6 else 0); up = dict(h=(.27, .72 - j * .5, -.46), b=(-.05 + j * .6, .12 - j, 1), e=(0, 1, .1))
    if over: up = dict(h=(.62, .74 - j * .4, .16), b=(-1, .10, .10 - j * .3), e=(0, .5, .87))
    return keys([(0, FREST), (2.4, up, 'o'), (58, up), (65, FREST)], t)
EY = .86
def flow_line(x0, ys, r=.62):
    """Thread of air around a still body of radius r: how far to the side it is at each y."""
    out = []
    for y in ys:
        a, b = math.sqrt(max(0., r * r - y * y)), 5.
        for _ in range(26):
            m = (a + b) / 2
            if m * (1 - r * r / max(1e-6, m * m + y * y)) < x0: a = m
            else: b = m
        out.append(b)
    return np.array(out)
def panes(fx, t, over=False, fine=1, A=1., edge=None):
    """The edge parts the air: threads come from ahead, open on the blade and go by on both sides. On the floor, a scratch of the 120 degrees that are protected."""
    k = EASE['o'](ph(t, 1.6, 5)); e = ph(t, 57, 62)
    if k <= 0 or e >= 1: return
    hit = math.exp(-max(0, t - HIT4) / 3) if t >= HIT4 else 0; vis = k * (1 - e)
    a, b = (np.array(q, float) for q in edge); d = b - a; q = np.linspace(-.02, 1.22, 24); P = a + d * q[:, None]; w = (.0075 + .012 * hit) * vis * np.minimum(1, (1.22 - q) * 2.2) ** .8; fx.strip(P + (P - fx.cam) * .004, w + .007 * vis, None, INK, .8 * vis); fx.strip(P + (fx.cam - P) * .03, w, None, WHT, vis, lit=1.15)
    N = int(26 * fine)
    for h in range(N):
        sg = 1 if h % 2 else -1; z = (.18 + 2.0 * ((h * .618) % 1)) if not over else (1.5 + .75 * ((h * .618) % 1)); x0 = .02 + .34 * rnd(h * 7) ** 1.4; L = .75 + .9 * rnd(h * 3); per = 26 + 8 * rnd(h); u = ((t + per * rnd(h * 11)) % per) / per; y1 = 2.9 - 4.2 * u; y0 = y1 + L; ys = np.linspace(y0, y1, 44); ys = ys[ys < 2.9]
        if len(ys) < 9: continue
        x = flow_line(x0, ys); P = np.column_stack([sg * x, ys, z + .10 * (1 - np.clip(ys, 0, 1)) * (z - 1.1) * .4]); n = len(ys); fade = np.clip((ys + 1.2) / .8, 0, 1) * np.clip((2.9 - ys) / .7, 0, 1); W = (.0075 + .009 * hit + .006 * rnd(h * 5)) * np.sin(np.linspace(.12, math.pi - .12, n)) + .001
        if h % 3 != 1: fx.strip(P + (P - fx.cam) * .006, W + .006, None, INK, .55 * fade * vis * A)
        fx.strip(P, W, None, DRK if h % 3 == 1 else WHT, .9 * fade * vis * A)
    for sg in (1, -1): # floor: arc of the protection, open in the middle, and its two ends
        an = np.radians(np.linspace(7, 7 + 53 * k, 30)) * sg; P = np.column_stack([-np.sin(an) * 1.62, np.cos(an) * 1.62, np.full(30, .012)]); S_ = np.column_stack([-np.sin(an), np.cos(an), np.zeros(30)]); w = .017 * (1 + .4 * np.sin(np.arange(30) * 1.7)); fx.strip(P, w + .016, S_, INK, .85, .12 + .8 * e, uvs=(1.4, 3), seed=sg); fx.strip(P + (0, 0, .006), w, S_, WHT, .95, .06 + .9 * e, uvs=(1.4, 3), seed=sg)
        q = np.linspace(1.05, 1.62, 8); a = r_(60) * sg; P = np.column_stack([-math.sin(a) * q, math.cos(a) * q, np.full(8, .012)]); S2 = (math.cos(a), math.sin(a), 0); fx.strip(P, .028, S2, INK, .85 * k, .12 + .8 * e, seed=3); fx.strip(P + (0, 0, .006), .013, S2, WHT, .95 * k, .06 + .9 * e, seed=3)
        for i in some(7, fine): b = 3 + i * 7.5 + 2 * sg; aa = r_(12 + 44 * rnd(i * 3 + (sg > 0))) * sg; dust(fx, -math.sin(aa) * 1.55, math.cos(aa) * 1.55, .06, .17, t - b, 12, i + 60, .5)
def blow(fx, t, at=(0., 1.2, 1.32), over=False):
    """The enemy blow: it comes as one, meets the edge and goes on as two thinner ones."""
    a = t - HIT4; x0, y0, z0 = at
    if over: z0 = 1.95
    CL = hx('57564A')
    if -3 < a < 3:
        for i in range(3):
            o = (i - 1) * .17; s = np.linspace(0, 1, 14); q = cl((a + 3) / 3); f = cl(a / 3); p = np.array([(1.05 * math.sin(w), y0 + .95 - .95 * math.sin(w * 1.35 + .1) ** 1 * 1, z0 + 1.0 * math.cos(w * 1.0) - .55 + o) for w in np.linspace(1.35, .02, 14)]); m = (s <= q) & (s >= f); 
            if m.sum() > 2: k = int(m.sum()); inked(fx, p[m], .042 * np.sin(np.linspace(.2, math.pi - .1, k)) + .002, None, 1, .25 * f, .018, hx('F1EFE4'), CL)
    if 0 <= a < 6:
        k = math.sin(math.pi * cl(a / 2.4) * .8 + .35) if a < 2.4 else 0; c = (.02, EY + .02, z0)
        if k > 0: fx.star(c, .27 * k, INK, 1, 4, .08, .5, -.02, .6); fx.star(c, .26 * k, hx('FFF3D6'), 1, 4, .055, .5, -.04, .6)
        for i in range(26): # sparks of steel on steel
            d = v3(rnd(i) - .5, .5 * rnd(i * 3) - .35, .25 + rnd(i * 5) * .9); d[0] *= 2.2; d /= np.linalg.norm(d); v = .16 + .30 * rnd(i * 7); p = v3(*c) + d * v * a - v3(0, 0, .022 * a * a); q = v3(*c) + d * v * max(0, a - .7) - v3(0, 0, .022 * max(0, a - .7) ** 2); L = 3 + 3 * rnd(i * 11)
            if a < L: fx.strip(np.linspace(q, p, 5), .0065 * (1 - a / L) * np.array([.1, .6, 1, .8, .2]) + .0008, None, SPA if i % 3 else SPB, 1, lit=1.5)
        for sg in (1, -1): # the two halves go by with the air, thinner
            for i in range(3):
                y1 = .95 - 1.9 * EASE['o'](cl(a / 4.5)); y0 = .95 - 1.9 * EASE['o'](cl((a - 1.6) / 4.4)); 
                if y0 - y1 < .05: continue
                ys = np.linspace(y0, y1, 14); P = np.column_stack([sg * flow_line(.03 + .02 * i, ys, .66), ys, np.full(14, z0 + (i - 1) * .13)]); inked(fx, P, .026 * np.sin(np.linspace(.1, math.pi - .1, 14)) * (1 - cl(a / 6)) + .001, None, 1, .35 * cl(a / 6), .012, hx('F1EFE4'), CL)
# ------------------------------------------------------------------ one frame
class Stage:
    def __init__(s, night=False): reset(); world(night); s.night = night; s.P = shinigami('a'); s.G = shinigami('g'); s.E = [hollow(f'e{i}') for i in range(3)]; s.fx = fxobject(); s.cam = camera()
    def viewmodel(s, q):
        P = s.P; show(P, False)
        if not q: return
        M = s.cam.matrix_world @ Matrix.Rotation(-math.pi / 2, 4, 'X'); h = Vector(q['h']); sh = Vector((.40, -.12, -.52)); d = (h - sh).normalized(); A = M @ Matrix.Translation(h - d * (9.5 * PX)) @ armframe(d, (1, 0, 0)); K = M @ Matrix.Translation(h) @ frame(q['b'], -Vector(q['e']))
        # M: camera space to right/ahead/up
        for n in ('armR', 'armRs'): P[n].matrix_world = A @ Matrix.Translation((0, 0, 0)); P[n].hide_render = False
        P['katana'].matrix_world = K
        for o in P['katana'].children: o.hide_render = False
    def draw(s, te, t, view, path, w=760, h=480, spp=12, opt='', reduced=False, eye=None, at=None, fov=None, den=True):
        double, over = opt == 'double', opt == 'over'; lit = 1. if not s.night else .34; show(s.G, False); foes = []; hr = math.pi
        if te == 1:
            q = cutpose(t); f = cutfp(t); hitt = {0: 11, 1: 12.4, 2: 9.7}
            for i, (x, y) in enumerate(((.1, 5.2), (-2.9, 4.6), (2.8, 5.6))): a = t - hitt[i]; k = .20 * math.exp(-max(0, a) / 4) * (a > 0); foes.append(dict(at=(x, y), yaw=hr + 0 + math.atan2(x, -y) - math.pi, fall=-k, side=.06 * k * 10 * (-1), head=(0, 0)))
        elif te == 2:
            q = senkapose(t, double); f = senkafp(t, double); d = None
            if double: q, d = q
            k = .10 * math.exp(-max(0, t - 14) / 3) * (t > 14); b1 = EASE['o'](ph(t, 25, 27)); b2 = EASE['o'](ph(t, 36, 38.5)); foes.append(dict(at=(0, TY), yaw=hr, fall=k + .14 * b1 + .26 * b2, z=-.05 * b1 - .08 * b2, head=(0, -.15 * b1 - .35 * b2), armR=mix((.1, .75, -.5), (.12, .3, -1), b1), armL=mix((-.1, .75, -.5), (-.12, .3, -1), b1)))
            if d: pose(s.G, d)
        elif te == 3:
            q, f = (guardpose(max(0, t - 1)), guardfp(max(0, t - 1))) if opt == 'press' else (tenpose(t), tenfp(t))
            for i, (x, y) in enumerate(FOES3): k, z = held(t - .25 * i if t < 12.6 else t); foes.append(dict(at=(x, y), yaw=hr, fall=k, z=z, legR=(-.5 * k, .02), legL=(1.6 * k, .02), head=(0, k * .8), armR=mix((.1, .75, -.5), (.2, .55, -.85), cl(k * 3)), armL=mix((-.1, .75, -.5), (-.2, .55, -.85), cl(k * 3))))
        elif te == 4:
            q = guardpose(t, over); f = guardfp(t, over); u = EASE['i'](ph(t, 17, HIT4)); v = sm(ph(t, HIT4 + 1, HIT4 + 7)); foes.append(dict(at=(.1, 2.75 - .15 * u * (1 - v)), yaw=hr, fall=.16 * u * (1 - v) - .08 * v * (1 - ph(t, 32, 40)), armR=mix((.15, .6, -.6), mix((.55, .1, .85), (-.35, 1, .05), u), sm(ph(t, 14, 18)) * (1 - v)), armL=(-.15, .5, -.8)))
        for i, E in enumerate(s.E): pose(E, dict(dict(armR=(.1, .75, -.5), armL=(-.1, .75, -.5)), **foes[i])) if i < len(foes) else show(E, False)
        W = {1: ((-9.6, -2.6, 4.3), (-1.0, 3.1, .55), 45), 2: ((-7.5, 3.1, 2.3), (0, 4.05, .95), 48), 3: ((-9.2, 1.2, 4.3), (.2, 5.4, .3), 48), 4: ((-3.9, -.15, 2.0), (0, 1.0, 1.24), 51)}
        if view == 'fp':
            e, yaw, pit, fv = Vector((0, 0, 1.62)), 0., -.03, 70.
            if te == 3: pit = -.16
            if te == 2 and not double:
                g = sm(ph(t, 12.4, 14)); e.y = DY * g; e.x = .18 * g; yaw = 0 if reduced else math.pi * sm(ph(t, 13.2, 15.2)); fv += 14 * math.sin(math.pi * ph(t, 12, 15)); pit = -.10 * g - .03
            elif te == 2: fv = 70
            d = Vector((-math.sin(yaw) * math.cos(pit), math.cos(yaw) * math.cos(pit), math.sin(pit))); look(s.cam, e, e + d, fv); pose(s.P, dict(q, on=False)) if False else None; s.viewmodel(f)
        else:
            pose(s.P, q)
            if view == 'alvo': 
                y = {1: 5.2, 2: TY, 3: 7.3, 4: 2.75}[te]; E = s.E[0]; show(E, False); look(s.cam, (0, y - .1, 1.6), (0, 0, 1.25), 70)
            elif view == 'longe': look(s.cam, (-22, -8, 3.2), (0, 4, 1.), 14)
            else:
                e, a, fv = W[te]
                if te == 2 and not double: z = sm(ph(t, 15.5, 21)); e, a = mix(e, (-4.5, 6.0, 2.05), z), mix(a, (0, 7.35, 1.0), z)
                look(s.cam, eye or e, at or a, fov or fv)
        K = s.P['katana'].matrix_world; s.edge = (K @ Vector((-.03, 0, 4.2 * PX)), K @ Vector((.0, 0, 23.5 * PX * .907))); fx = FX(np.array(s.cam.matrix_world.translation), lit, 2.4 if view in ('fp', 'alvo') else 0)
        if te == 1:
            arc_cut(fx, t, fine=.4 if view == 'longe' or reduced else 1)
            if view != 'alvo': [body_line(fx, foes[i]['at'], 1.2, .42, 0, t - b, 12) for i, b in ((0, 11), (1, 12.4), (2, 9.7))]
        elif te == 2: senka_fx(fx, t, double, reduced, view == 'fp')
        elif te == 3 and opt == 'press': press(fx, t)
        elif te == 3: low_ring(fx, t, .45 if reduced else 1); [legs_cut(fx, p, t - 0, i * 9 + 2) for i, p in enumerate(FOES3) if not (view == 'alvo' and i == 0)]
        elif te == 4: panes(fx, t, over, .4 if reduced else 1, .8 if view == 'fp' else 1, s.edge); blow(fx, t, over=over)
        fx.build(s.fx); s.faces = len(fx.F); render(path, w, h, spp, den); return s
