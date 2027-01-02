"""The four sealed arts of Ryujin Jakka: poses, first person and effects, by tick. Axes: +x right, +y ahead, +z up."""
from base import *
WHT, PAL, STE, DRK, INK = hx('FBFCFF'), hx('D9E1EC'), hx('9DAABC'), hx('56627A'), hx('171B26'); DUS = hx('BDBBC2'); DUD = hx('8F8E97'); SPA, SPB = hx('FFD27A'), hx('FF8A2E'); SMK, SMW = hx('1E1D27'), hx('E9EDF3')
r_ = np.radians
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
